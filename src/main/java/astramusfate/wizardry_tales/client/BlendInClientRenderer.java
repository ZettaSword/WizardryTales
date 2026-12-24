package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.data.packets.PacketBlendInState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Renders players as the block state supplied by the server while Blend In is active. */
public final class BlendInClientRenderer {
    private static final Map<Long, State> ACTIVE = new HashMap<>();

    public static void receive(PacketBlendInState packet) {
        if (packet == null) return;
        long key = key(packet.getDimension(), packet.getEntityId());
        Minecraft mc = Minecraft.getMinecraft();
        IBlockState blockState = packet.getBlockStateTag() == null
                ? null : NBTUtil.readBlockState(packet.getBlockStateTag());
        if (!packet.isActive() || packet.getRemainingTicks() <= 0 || blockState == null
                || blockState.getRenderType() != net.minecraft.util.EnumBlockRenderType.MODEL) {
            ACTIVE.remove(key);
            return;
        }
        long now = mc.world != null && mc.world.provider.getDimension() == packet.getDimension()
                ? mc.world.getTotalWorldTime() : 0L;
        ACTIVE.put(key, new State(blockState, BlockPos.fromLong(packet.getSourcePosition()),
                now + packet.getRemainingTicks()));
    }

    @SubscribeEvent public void onPlayerRender(RenderPlayerEvent.Pre event) {
        if (active(event.getEntityPlayer()) != null) event.setCanceled(true);
    }

    @SubscribeEvent public void onHandRender(RenderHandEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player != null && active(mc.player) != null) event.setCanceled(true);
    }

    @SubscribeEvent public void onWorldRender(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        World world = mc.world;
        if (world == null || ACTIVE.isEmpty()) return;
        int dimension = world.provider.getDimension();
        long now = world.getTotalWorldTime();
        Iterator<Map.Entry<Long, State>> iterator = ACTIVE.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Long, State> entry = iterator.next();
            if ((int) (entry.getKey() >> 32) != dimension || now >= entry.getValue().expiresAt) {
                iterator.remove();
                continue;
            }
            Entity entity = world.getEntityByID((int) (long) entry.getKey());
            IBlockState blockState = entry.getValue().blockState;
            if (!(entity instanceof EntityPlayer) || blockState == null
                    || blockState.getRenderType() != net.minecraft.util.EnumBlockRenderType.MODEL) continue;

            double x = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * event.getPartialTicks();
            double y = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * event.getPartialTicks();
            double z = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * event.getPartialTicks();
            renderBlock(world, blockState, entry.getValue().sourcePosition, new BlockPos(x, y, z), mc);
        }
    }

    @SubscribeEvent public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            ACTIVE.clear();
            return;
        }
        long now = mc.world.getTotalWorldTime();
        int dimension = mc.world.provider.getDimension();
        Iterator<Map.Entry<Long, State>> iterator = ACTIVE.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Long, State> entry = iterator.next();
            if ((int) (entry.getKey() >> 32) != dimension || now >= entry.getValue().expiresAt) iterator.remove();
        }
    }

    private static State active(EntityPlayer player) {
        if (player == null || player.world == null || player.world.isRemote == false) return null;
        State state = ACTIVE.get(key(player.dimension, player.getEntityId()));
        return state != null && player.world.getTotalWorldTime() < state.expiresAt ? state : null;
    }

    private static void renderBlock(World world, IBlockState state, BlockPos sourcePosition,
                                    BlockPos renderPosition, Minecraft mc) {
        BlockRendererDispatcher dispatcher = mc.getBlockRendererDispatcher();
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        boolean translucent = state.getBlock().getBlockLayer() == BlockRenderLayer.TRANSLUCENT;
        boolean drawing = false;
        boolean lightmapEnabled = false;
        boolean lightingWasEnabled = GL11.glIsEnabled(GL11.GL_LIGHTING);
        GlStateManager.pushMatrix();
        try {
            mc.entityRenderer.enableLightmap();
            lightmapEnabled = true;
            GlStateManager.enableDepth();
            GlStateManager.depthMask(true);
            GlStateManager.enableTexture2D();
            // Block-model colors and brightness are carried in vertex data/lightmap.
            // Fixed-function lighting here washes biome tint out of tinted block textures.
            GlStateManager.disableLighting();
            GlStateManager.enableAlpha();
            GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
            if (translucent) {
                GlStateManager.enableBlend();
                GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                        GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            } else {
                GlStateManager.disableBlend();
            }
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.BLOCK);
            drawing = true;
            // Resolve neighbor-dependent state at the sampled block, then render the model
            // at the player so its light and ambient occlusion match the disguise location.
            buffer.setTranslation(-mc.getRenderManager().viewerPosX,
                    -mc.getRenderManager().viewerPosY, -mc.getRenderManager().viewerPosZ);
            IBlockState modelState = state;
            try {
                modelState = state.getActualState(world, sourcePosition);
            } catch (RuntimeException ignored) {
                // Some modded blocks only have a usable base state outside their original world context.
            }
            IBakedModel model = dispatcher.getModelForState(modelState);
            try {
                modelState = modelState.getBlock().getExtendedState(modelState, world, sourcePosition);
            } catch (RuntimeException ignored) {
                // Fall back to the regular state for blocks without extended render data.
            }
            // Deliberately skip side culling: the disguise is a freestanding copy, so
            // terrain around the sampled block must not hide its side faces.
            dispatcher.getBlockModelRenderer().renderModel(world, model, modelState,
                    renderPosition, buffer, false);
            buffer.setTranslation(0.0D, 0.0D, 0.0D);
            try { tessellator.draw(); } finally { drawing = false; }
        } catch (RuntimeException exception) {
            buffer.setTranslation(0.0D, 0.0D, 0.0D);
            // A broken modded block model should not interrupt the world render.
            if (drawing) {
                try { buffer.finishDrawing(); buffer.reset(); } catch (RuntimeException ignored) { }
            }
        } finally {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.disableBlend();
            if (lightingWasEnabled) GlStateManager.enableLighting();
            else GlStateManager.disableLighting();
            if (lightmapEnabled) mc.entityRenderer.disableLightmap();
            GlStateManager.popMatrix();
        }
    }

    private static long key(int dimension, int entityId) {
        return ((long) dimension << 32) ^ (entityId & 0xFFFFFFFFL);
    }

    private static final class State {
        final IBlockState blockState;
        final BlockPos sourcePosition;
        final long expiresAt;
        State(IBlockState blockState, BlockPos sourcePosition, long expiresAt) {
            this.blockState = blockState;
            this.sourcePosition = sourcePosition;
            this.expiresAt = expiresAt;
        }
    }
}
