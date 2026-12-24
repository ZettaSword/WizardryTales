package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.packets.PacketFrostCoating;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.WorldVertexBufferUploader;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;

import java.util.ArrayList;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Adds frost quads in a separate world-last pass. This renderer never submits a
 * replacement block model and never writes to the world or its chunk renderer.
 */
public final class FrostCoatingRenderer {
    private static final Logger LOGGER = LogManager.getLogger(WizardryTales.MODID);
    private static final ResourceLocation FROST_TEXTURE = new ResourceLocation(WizardryTales.MODID,
            "misc/frost_coating");
    private static final float SURFACE_OFFSET = 0.0015F;
    private static final Map<Integer, Map<Long, CachedGeometry>> GEOMETRY = new HashMap<>();
    private static final Map<String, Boolean> WARNED_BLOCKS = new HashMap<>();
    private static final BufferBuilder BUFFER = new BufferBuilder(262144);
    private static final WorldVertexBufferUploader UPLOADER = new WorldVertexBufferUploader();
    private static TextureAtlasSprite frostSprite;
    private static boolean warnedStateCaptureFailure;
    private static boolean warnedStateRestoreFailure;
    private static boolean warnedStaleBuffer;
    private static boolean warnedRenderFailure;
    private static boolean bufferOpen;

    @SubscribeEvent
    public void onTextureStitchPre(TextureStitchEvent.Pre event) {
        event.getMap().registerSprite(FROST_TEXTURE);
    }

    @SubscribeEvent
    public void onTextureStitchPost(TextureStitchEvent.Post event) {
        if (event.getMap() instanceof TextureMap) {
            frostSprite = ((TextureMap) event.getMap()).getAtlasSprite(FROST_TEXTURE.toString());
            clearAll();
        }
    }

    public static void render(World world, List<PacketFrostCoating.Entry> records,
                              double cameraX, double cameraY, double cameraZ, double partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        TextureAtlasSprite sprite = frostSprite;
        if (world == null || sprite == null) return;
        if (records == null) records = java.util.Collections.emptyList();

        BufferBuilder buffer = BUFFER;
        // Recover defensively if a previous frame or renderer error left our
        // private builder open. reset() clears vertex data, while finishDrawing()
        // is the call that actually clears BufferBuilder's private drawing flag.
        if (bufferOpen) {
            try {
                buffer.finishDrawing();
                buffer.reset();
                buffer.setTranslation(0.0D, 0.0D, 0.0D);
                bufferOpen = false;
                if (!warnedStaleBuffer) {
                    warnedStaleBuffer = true;
                    LOGGER.warn("Discarded an unfinished Frost Coating render batch.");
                }
            } catch (RuntimeException exception) {
                if (!warnedStaleBuffer) {
                    warnedStaleBuffer = true;
                    LOGGER.warn("Could not recover the Frost Coating render batch; skipping this pass.", exception);
                }
                return;
            }
        }
        final GLState glState;
        try {
            glState = new GLState();
        } catch (RuntimeException exception) {
            // Frost is cosmetic. A graphics-driver or GL-state query failure
            // must never prevent a world from rendering or being entered.
            if (!warnedStateCaptureFailure) {
                warnedStateCaptureFailure = true;
                LOGGER.warn("Could not capture OpenGL state for Frost Coating; skipping its overlay pass.", exception);
            }
            return;
        }
        boolean began = false;
        boolean drew = false;
        try {
            GlStateManager.enableTexture2D();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                    GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GlStateManager.enableDepth();
            GlStateManager.depthFunc(GL11.GL_LEQUAL);
            GlStateManager.depthMask(false);
            GlStateManager.disableCull();
            GlStateManager.disableAlpha();
            GlStateManager.disableLighting();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);

            try {
                buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
            } catch (IllegalStateException staleBatch) {
                // Last-resort recovery for a stale BufferBuilder flag. Retry
                // once after finishing and resetting our renderer-owned buffer.
                buffer.finishDrawing();
                buffer.reset();
                buffer.setTranslation(0.0D, 0.0D, 0.0D);
                try {
                    buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
                } catch (RuntimeException retryFailure) {
                    if (!warnedRenderFailure) {
                        warnedRenderFailure = true;
                        LOGGER.warn("Frost Coating could not begin its render batch; skipping the overlay pass.",
                                retryFailure);
                    }
                    return;
                }
            }
            bufferOpen = true;
            began = true;
            buffer.setTranslation(-cameraX, -cameraY, -cameraZ);
            double now = world.getTotalWorldTime() + partialTicks;
            int dimension = world.provider.getDimension();
            for (PacketFrostCoating.Entry record : records) {
                try {
                    if (record == null || record.removed || record.expiresAt <= world.getTotalWorldTime()) continue;
                    BlockPos pos = record.position;
                    if (pos == null || !world.isBlockLoaded(pos)) continue;
                    IBlockState state = world.getBlockState(pos);
                    if (!matches(state, record)) {
                        invalidate(dimension, pos);
                        continue;
                    }
                    float alpha = renderAlpha(record, now);
                    if (alpha <= 0.005F) continue;
                    CachedGeometry geometry = geometry(world, pos, state);
                    if (geometry == null) continue;
                    int alphaByte = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
                    for (OverlayQuad quad : geometry.quads) {
                        if (quad.cullFace != null && !geometry.actualState.shouldSideBeRendered(world, pos, quad.cullFace)) {
                            continue;
                        }
                        emit(buffer, quad, pos, sprite, alphaByte);
                    }
                } catch (RuntimeException exception) {
                    String blockId = record == null || record.blockId == null ? "unknown" : record.blockId;
                    if (!WARNED_BLOCKS.containsKey(blockId)) {
                        WARNED_BLOCKS.put(blockId, Boolean.TRUE);
                        LOGGER.warn("Could not build independent Frost Coating geometry for {}. "
                                + "The original block rendering is left untouched.", blockId, exception);
                    }
                }
            }
            buffer.setTranslation(0.0D, 0.0D, 0.0D);
            // The uploader assumes its BufferBuilder has already been
            // finalized; it only submits vertices and does not call
            // finishDrawing() itself.
            buffer.finishDrawing();
            bufferOpen = false;
            if (buffer.getVertexCount() > 0) {
                UPLOADER.draw(buffer);
            }
            buffer.reset();
            drew = true;
            began = false;
        } catch (RuntimeException exception) {
            // Rendering an optional overlay must not crash the client world.
            if (!warnedRenderFailure) {
                warnedRenderFailure = true;
                LOGGER.warn("Frost Coating overlay rendering failed; skipping the overlay pass.", exception);
            }
        } finally {
            // If a model provider failed while quads were being appended, close
            // and discard that partial batch before another frame reuses it.
            if (began && !drew && bufferOpen) {
                try {
                    buffer.setTranslation(0.0D, 0.0D, 0.0D);
                    buffer.finishDrawing();
                    buffer.reset();
                    bufferOpen = false;
                } catch (RuntimeException ignored) {
                    // The drawing pass is cosmetic; do not let it break world rendering.
                }
            }
            try {
                glState.restore();
            } catch (RuntimeException exception) {
                if (!warnedStateRestoreFailure) {
                    warnedStateRestoreFailure = true;
                    LOGGER.warn("Could not restore OpenGL state after Frost Coating rendering.", exception);
                }
            }
        }
    }

    private static CachedGeometry geometry(World world, BlockPos pos, IBlockState state) {
        Minecraft mc = Minecraft.getMinecraft();
        IBlockState actual = state.getActualState(world, pos);
        actual = state.getBlock().getExtendedState(actual, world, pos);
        IBakedModel model = mc.getBlockRendererDispatcher().getModelForState(actual);
        Map<Long, CachedGeometry> byPosition = GEOMETRY.computeIfAbsent(world.provider.getDimension(),
                ignored -> new HashMap<Long, CachedGeometry>());
        long key = pos.toLong();
        CachedGeometry cached = byPosition.get(key);
        if (cached != null && cached.blockState.equals(state) && cached.actualState.equals(actual)
                && cached.model == model) return cached;

        List<OverlayQuad> quads = new ArrayList<>();
        long seed = pos.toLong();
        for (EnumFacing face : EnumFacing.values()) {
            List<BakedQuad> faceQuads = model.getQuads(actual, face, seed);
            addQuads(quads, faceQuads, face);
        }
        addQuads(quads, model.getQuads(actual, null, seed), null);

        // Some TileEntity-backed/custom-rendered blocks expose no baked model.
        // Coat their declared selection/collision bounds as a conservative visual fallback.
        if (quads.isEmpty()) addBoundsFallback(quads, state, world, pos);

        cached = new CachedGeometry(state, actual, model, quads);
        byPosition.put(key, cached);
        return cached;
    }

    private static void addQuads(List<OverlayQuad> destination, List<BakedQuad> source, EnumFacing cullFace) {
        if (source == null) return;
        for (BakedQuad quad : source) {
            OverlayQuad converted = OverlayQuad.from(quad, cullFace);
            if (converted != null) destination.add(converted);
        }
    }

    private static void addBoundsFallback(List<OverlayQuad> quads, IBlockState state, World world, BlockPos pos) {
        AxisAlignedBB box = state.getBoundingBox(world, pos);
        if (box == null || box.getAverageEdgeLength() <= 0.0001D
                || box.getAverageEdgeLength() > 2.0D) return;
        double x0 = box.minX, y0 = box.minY, z0 = box.minZ;
        double x1 = box.maxX, y1 = box.maxY, z1 = box.maxZ;
        addFallbackFace(quads, EnumFacing.UP,     x0,y1,z0, x1,y1,z0, x1,y1,z1, x0,y1,z1);
        addFallbackFace(quads, EnumFacing.DOWN,   x0,y0,z1, x1,y0,z1, x1,y0,z0, x0,y0,z0);
        addFallbackFace(quads, EnumFacing.NORTH,  x1,y0,z0, x0,y0,z0, x0,y1,z0, x1,y1,z0);
        addFallbackFace(quads, EnumFacing.SOUTH,  x0,y0,z1, x1,y0,z1, x1,y1,z1, x0,y1,z1);
        addFallbackFace(quads, EnumFacing.WEST,   x0,y0,z0, x0,y0,z1, x0,y1,z1, x0,y1,z0);
        addFallbackFace(quads, EnumFacing.EAST,   x1,y0,z1, x1,y0,z0, x1,y1,z0, x1,y1,z1);
    }

    private static void addFallbackFace(List<OverlayQuad> quads, EnumFacing face,
                                        double... coordinates) {
        OverlayVertex[] vertices = new OverlayVertex[4];
        for (int i = 0; i < 4; i++) {
            float x = (float) coordinates[i * 3];
            float y = (float) coordinates[i * 3 + 1];
            float z = (float) coordinates[i * 3 + 2];
            float u = face == EnumFacing.UP || face == EnumFacing.DOWN ? x :
                    face.getAxis() == EnumFacing.Axis.X ? z : x;
            float v = face == EnumFacing.UP || face == EnumFacing.DOWN ? z : y;
            vertices[i] = new OverlayVertex(x, y, z, clamp01(u), clamp01(v));
        }
        quads.add(new OverlayQuad(vertices, face, face));
    }

    private static void emit(BufferBuilder buffer, OverlayQuad quad, BlockPos pos,
                             TextureAtlasSprite sprite, int alpha) {
        for (OverlayVertex vertex : quad.vertices) {
            float x = vertex.x + (quad.face == null ? 0.0F : quad.face.getFrontOffsetX() * SURFACE_OFFSET);
            float y = vertex.y + (quad.face == null ? 0.0F : quad.face.getFrontOffsetY() * SURFACE_OFFSET);
            float z = vertex.z + (quad.face == null ? 0.0F : quad.face.getFrontOffsetZ() * SURFACE_OFFSET);
            double u = sprite.getInterpolatedU(vertex.u * 16.0D);
            double v = sprite.getInterpolatedV(vertex.v * 16.0D);
            buffer.pos(pos.getX() + x, pos.getY() + y, pos.getZ() + z)
                    .tex(u, v).color(255, 255, 255, alpha).endVertex();
        }
    }

    private static float renderAlpha(PacketFrostCoating.Entry record, double now) {
        long total = Math.max(1L, record.expiresAt - record.appliedAt);
        double remaining = Math.max(0.0D, record.expiresAt - now);
        double fadeWindow = Math.max(1.0D, Math.min(40.0D, total * 0.20D));
        double fade = remaining < fadeWindow ? remaining / fadeWindow : 1.0D;
        double elapsed = Math.max(0.0D, now - record.appliedAt);
        double progress = Math.max(0.0D, Math.min(1.0D, elapsed / 12.0D));
        double reveal = progress * progress * (3.0D - 2.0D * progress);
        double raw = Math.max(0.0D, Math.min(1.0D, record.visualIntensity * fade * reveal));
        return (float) raw;
    }

    private static boolean matches(IBlockState state, PacketFrostCoating.Entry record) {
        ResourceLocation id = state.getBlock().getRegistryName();
        return id != null && id.toString().equals(record.blockId);
    }

    public static void invalidate(int dimension, BlockPos pos) {
        Map<Long, CachedGeometry> byPosition = GEOMETRY.get(dimension);
        if (byPosition == null || pos == null) return;
        byPosition.remove(pos.toLong());
        if (byPosition.isEmpty()) GEOMETRY.remove(dimension);
    }

    public static void clearDimension(int dimension) {
        GEOMETRY.remove(dimension);
        astramusfate.wizardry_tales.renderers.layers.LayerFrozenCoating.clearDimension(dimension);
    }

    private static void clearAll() { GEOMETRY.clear(); }

    private static float clamp01(float value) { return Math.max(0.0F, Math.min(1.0F, value)); }

    private static final class CachedGeometry {
        final IBlockState blockState;
        final IBlockState actualState;
        final IBakedModel model;
        final List<OverlayQuad> quads;
        CachedGeometry(IBlockState blockState, IBlockState actualState, IBakedModel model, List<OverlayQuad> quads) {
            this.blockState = blockState;
            this.actualState = actualState;
            this.model = model;
            this.quads = quads;
        }
    }

    private static final class OverlayQuad {
        final OverlayVertex[] vertices;
        final EnumFacing face;
        final EnumFacing cullFace;
        OverlayQuad(OverlayVertex[] vertices, EnumFacing face, EnumFacing cullFace) {
            this.vertices = vertices;
            this.face = face;
            this.cullFace = cullFace;
        }

        static OverlayQuad from(BakedQuad quad, EnumFacing cullFace) {
            VertexFormat format = quad.getFormat();
            int position = find(format, VertexFormatElement.EnumUsage.POSITION, 0);
            if (position < 0) return null;
            int stride = format.getIntegerSize();
            int[] data = quad.getVertexData();
            if (data == null || data.length < stride * 4) return null;
            EnumFacing face = quad.getFace();
            OverlayVertex[] vertices = new OverlayVertex[4];
            for (int i = 0; i < 4; i++) {
                int base = i * stride + position;
                float x = Float.intBitsToFloat(data[base]);
                float y = Float.intBitsToFloat(data[base + 1]);
                float z = Float.intBitsToFloat(data[base + 2]);
                float u = face == EnumFacing.UP || face == EnumFacing.DOWN ? x :
                        face.getAxis() == EnumFacing.Axis.X ? z : x;
                float v = face == EnumFacing.UP || face == EnumFacing.DOWN ? z : y;
                vertices[i] = new OverlayVertex(x, y, z, clamp01(u), clamp01(v));
            }
            return new OverlayQuad(vertices, face, cullFace);
        }
    }

    private static final class OverlayVertex {
        final float x, y, z, u, v;
        OverlayVertex(float x, float y, float z, float u, float v) {
            this.x = x; this.y = y; this.z = z; this.u = u; this.v = v;
        }
    }

    private static int find(VertexFormat format, VertexFormatElement.EnumUsage usage, int index) {
        for (int i = 0; i < format.getElementCount(); i++) {
            VertexFormatElement element = format.getElement(i);
            if (element.getUsage() == usage && element.getIndex() == index) return format.getOffset(i) / 4;
        }
        return -1;
    }

    private static final class GLState {
        final boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        final boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        final boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        final boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final boolean alpha = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        final boolean texture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        final boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        final int depthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
        final int alphaFunc = GL11.glGetInteger(GL11.GL_ALPHA_TEST_FUNC);
        final float alphaRef = GL11.glGetFloat(GL11.GL_ALPHA_TEST_REF);
        // LWJGL 2's glGetFloat buffer check requires room for 16 floats even
        // when GL_CURRENT_COLOR writes only four values.
        final FloatBuffer currentColor = BufferUtils.createFloatBuffer(16);
        final int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        final int dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        final int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        final int dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        final int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        final int textureBinding;
        GLState() {
            GL11.glGetFloat(GL11.GL_CURRENT_COLOR, currentColor);
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
            int binding;
            try {
                binding = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            } finally {
                GlStateManager.setActiveTexture(activeTexture);
            }
            textureBinding = binding;
        }
        void restore() {
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GlStateManager.bindTexture(textureBinding);
            GlStateManager.setActiveTexture(activeTexture);
            GlStateManager.depthFunc(depthFunc);
            GlStateManager.depthMask(depthMask);
            GlStateManager.alphaFunc(alphaFunc, alphaRef);
            GlStateManager.tryBlendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            if (blend) GlStateManager.enableBlend(); else GlStateManager.disableBlend();
            if (depth) GlStateManager.enableDepth(); else GlStateManager.disableDepth();
            if (lighting) GlStateManager.enableLighting(); else GlStateManager.disableLighting();
            if (cull) GlStateManager.enableCull(); else GlStateManager.disableCull();
            if (alpha) GlStateManager.enableAlpha(); else GlStateManager.disableAlpha();
            if (texture) GlStateManager.enableTexture2D(); else GlStateManager.disableTexture2D();
            GlStateManager.color(currentColor.get(0), currentColor.get(1), currentColor.get(2), currentColor.get(3));
        }
    }
}
