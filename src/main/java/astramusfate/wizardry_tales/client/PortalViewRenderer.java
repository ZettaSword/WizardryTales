package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.chanting.PortalTransform;
import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketPortalViewChunks;
import astramusfate.wizardry_tales.data.packets.PacketPortalViewBlockUpdate;
import astramusfate.wizardry_tales.data.packets.PacketPortalViewEntitySync;
import astramusfate.wizardry_tales.data.packets.PacketPortalViewState;
import astramusfate.wizardry_tales.data.packets.PortalEntitySnapshot;
import astramusfate.wizardry_tales.entity.construct.EntityChantPortal;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.SPacketChunkData;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldSettings;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import io.netty.buffer.ByteBuf;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import java.util.HashSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Renders one nearby portal destination into a small secondary view. Distant and
 * cross-dimension destination chunks are kept in a separate client world so their
 * data never replaces the player's actual dimension.
 */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID, value = Side.CLIENT)
public final class PortalViewRenderer {
    // Keep the portal destination camera within the same 128-block range accepted
    // by the server's bounded preview-chunk lease.
    private static final int MAX_PORTAL_RENDER_DISTANCE = 8;
    // The preview world receives a 7x7 render area; a surrounding chunk ring is
    // streamed as a movement buffer so the view remains complete as the camera moves.
    private static final int PORTAL_VIEW_RENDER_DISTANCE = 3;
    private static final int MAX_FRAMEBUFFER_WIDTH = 960;
    private static final Field MINECRAFT_FRAMEBUFFER = findFramebufferField();
    private static final Field NETWORK_CLIENT_WORLD = findNetworkWorldField();
    private static final Field LIGHTMAP_UPDATE_NEEDED = findLightmapUpdateNeededField();
    private static final Method UPDATE_LIGHTMAP = findUpdateLightmapMethod();
    private static boolean renderingPortalView;
    private static boolean renderingCrossingFrame;
    private static EntityChantPortal activePortalView;
    private static EntityChantPortal deferredOpeningPortal;
    private static double deferredOpeningX, deferredOpeningY, deferredOpeningZ;
    private static double deferredOpeningRadiusX, deferredOpeningRadiusY;
    private static float deferredOpeningPartialTicks;
    private static PortalTextureMapping portalTextureMapping;
    private static UUID renderedPortal;
    private static Framebuffer framebuffer;
    private static Framebuffer renderFramebuffer;
    private static Framebuffer traversalWarmupFramebuffer;
    private static Framebuffer activePortalFramebuffer;
    private static WorldClient traversalWarmupWorld;
    private static UUID traversalWarmupPortal;
    private static long traversalWarmupStartedNanos;
    private static long traversalWarmupLastPassNanos;
    private static long traversalWarmupLastReadyNanos;
    private static int traversalWarmupPasses;
    private static double traversalWarmupX, traversalWarmupY, traversalWarmupZ;
    private static float traversalWarmupYaw, traversalWarmupPitch;
    private static RenderGlobal portalRenderGlobal;
    private static final Map<WorldClient, RenderGlobal> PORTAL_RENDER_GLOBALS = new IdentityHashMap<>();
    private static final Map<WorldClient, Integer> PORTAL_RENDER_DISTANCES = new IdentityHashMap<>();
    private static final Set<Integer> PORTAL_RENDER_CALLBACKS_THIS_FRAME = new HashSet<>();
    private static WorldClient rendererWorld;
    private static WorldClient remoteDestinationWorld;
    private static WorldClient transitionSourceWorld;
    private static WorldClient promotedDestinationWorld;
    private static int transitionSourceWorldDimension = Integer.MIN_VALUE;
    private static int remoteDestinationDimension = Integer.MIN_VALUE;
    private static int remoteDestinationPortalId = -1;
    private static int promotedDestinationDimension = Integer.MIN_VALUE;
    private static int promotedDestinationPortalId = -1;
    private static long promotedDestinationExpiresAtMillis;
    private static WorldClient pendingRendererPromotionSource;
    private static WorldClient pendingRendererPromotionDestination;
    private static long pendingRendererPromotionTransitionId;
    // Fingerprints are scoped to one world and its actual chunk objects.
    private static final Map<WorldClient, Map<Long, PreparedChunk>> PREPARED_CHUNKS = new IdentityHashMap<>();
    private static final Map<WorldClient, Integer> RENDERED_PREVIEWS = new IdentityHashMap<>();

    private static final class PreparedChunk {
        final net.minecraft.world.chunk.Chunk chunk;
        final long hash;
        PreparedChunk(net.minecraft.world.chunk.Chunk chunk, long hash) {
            this.chunk = chunk;
            this.hash = hash;
        }
    }

    private static Map<Long, PreparedChunk> snapshots(WorldClient world) {
        return PREPARED_CHUNKS.computeIfAbsent(world, ignored -> new HashMap<>());
    }
    private static int rendererDistance = -1;
    private static int requestedPortalEntityId = -1;
    private static PortalRemoteView remoteView;
    private static long latestLease;
    private static long lastPortalChunkRequestMillis;
    private static boolean warnedFailure;
    private static boolean warnedLightmapFailure;
    private static boolean transitionFrameHeld;
    private static boolean transitionFrameAvailable;
    private static PortalTextureMapping pendingPortalTextureMapping;
    private static boolean fallbackPortalRenderInProgress;
    private static boolean warnedPortalFallbackFailure;
    private static boolean warnedStateCacheSyncFailure;
    private static UUID clampedPreviewPortal;
    private static WorldClient clampedPreviewWorld;
    private static Vec3d lastClampedPreviewRequest;
    private static Vec3d lastClampedPreviewCamera;

    private PortalViewRenderer() { }

    private static Field findFramebufferField() {
        try {
            return ReflectionHelper.findField(Minecraft.class, "framebufferMc", "field_147124_at");
        } catch (RuntimeException exception) {
            WizardryTales.log.warn("Could not access Minecraft's framebuffer for Chanting portal views.", exception);
            return null;
        }
    }

    private static Field findNetworkWorldField() {
        try {
            return ReflectionHelper.findField(NetHandlerPlayClient.class,
                    "clientWorldController", "field_147300_g");
        } catch (RuntimeException exception) {
            WizardryTales.log.warn("Could not access the network client's world for isolated portal chunk loading.", exception);
            return null;
        }
    }

    private static Field findLightmapUpdateNeededField() {
        try {
            return ReflectionHelper.findField(EntityRenderer.class,
                    "lightmapUpdateNeeded", "field_78536_aa");
        } catch (RuntimeException exception) {
            WizardryTales.log.warn("Could not access the lightmap update flag for Chanting portal views.", exception);
            return null;
        }
    }

    private static Method findUpdateLightmapMethod() {
        try {
            return ReflectionHelper.findMethod(EntityRenderer.class,
                    "updateLightmap", "func_78472_g", float.class);
        } catch (RuntimeException exception) {
            WizardryTales.log.warn("Could not access lightmap refresh for Chanting portal views.", exception);
            return null;
        }
    }

    public static boolean isRenderingPortalView() {
        return renderingPortalView;
    }

    /** True only for the destination scene rendered into the main display during an authorized crossing. */
    public static boolean isRenderingCrossingFrame() {
        return renderingCrossingFrame;
    }

    /** Records the normal world-entity pass so a portal is never drawn twice in one frame. */
    public static void markPortalRendererCallback(EntityChantPortal portal) {
        if (portal == null || renderingPortalView) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == portal.world) PORTAL_RENDER_CALLBACKS_THIS_FRAME.add(portal.getEntityId());
    }

    /** The nested world render is a view through the portal, not another first-person screen. */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (renderingPortalView && activePortalView != null) event.setCanceled(true);
    }

    public static boolean hasView(EntityChantPortal portal) {
        return !renderingPortalView && portal != null && renderedPortal != null && renderedPortal.equals(portal.getUniqueID())
                && framebuffer != null;
    }

    /** True only when the normal renderer has finished its currently queued destination chunk builds. */
    public static boolean isDestinationRendererIdle(WorldClient destinationWorld) {
        Minecraft mc = Minecraft.getMinecraft();
        return destinationWorld != null && mc.world == destinationWorld && mc.renderGlobal != null
                && mc.renderGlobal.hasNoChunkUpdates();
    }

    /** True when Respawn activated the same already prepared renderer used by the portal preview. */
    public static boolean isPreparedRendererActive(WorldClient destinationWorld) {
        Minecraft mc = Minecraft.getMinecraft();
        return destinationWorld != null && mc != null && mc.world == destinationWorld
                && rendererWorld == destinationWorld && mc.renderGlobal != null
                && PORTAL_RENDER_GLOBALS.get(destinationWorld) == mc.renderGlobal;
    }

    /** Draws the last valid portal destination behind the portal-only respawn handoff. */
    public static boolean drawTransitionSnapshot(int width, int height) {
        Framebuffer held = framebuffer;
        if (!transitionFrameHeld || !transitionFrameAvailable || held == null
                || held.framebufferTexture <= 0 || held.framebufferTextureWidth <= 0
                || held.framebufferTextureHeight <= 0) return false;

        float u = (float) held.framebufferWidth / held.framebufferTextureWidth;
        float v = (float) held.framebufferHeight / held.framebufferTextureHeight;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GlStateManager.disableDepth();
            GlStateManager.depthMask(false);
            GlStateManager.disableBlend();
            GlStateManager.enableTexture2D();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.bindTexture(held.framebufferTexture);

            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder buffer = tessellator.getBuffer();
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
            // Framebuffer textures use a bottom-left origin; the GUI uses a top-left origin.
            buffer.pos(0.0D, 0.0D, 0.0D).tex(0.0D, v).endVertex();
            buffer.pos(width, 0.0D, 0.0D).tex(u, v).endVertex();
            buffer.pos(width, height, 0.0D).tex(u, 0.0D).endVertex();
            buffer.pos(0.0D, height, 0.0D).tex(0.0D, 0.0D).endVertex();
            tessellator.draw();
            return true;
        } finally {
            GL11.glPopAttrib();
            synchronizeGlStateManager();
        }
    }

    /** Captures the already rendered destination as an independent handoff frame. */
    public static boolean preserveForDimensionTransition(long transitionId) {
        if (!transitionFrameHeld) holdTransitionFrame();
        return transitionFrameAvailable;
    }

    /** Checks that the candidate is this portal's own streamed preview, not a retained source-world alias. */
    public static boolean isPreparedWorldForPromotion(WorldClient world, int dimension, int portalEntityId, BlockPos exit) {
        return remoteView != null && remoteView.freshAt(world, exit)
                && remoteDestinationWorld == world
                && remoteDestinationDimension == dimension
                && remoteDestinationPortalId == portalEntityId
                && Integer.valueOf(portalEntityId).equals(RENDERED_PREVIEWS.get(world));
    }

    /** Starts routing later authoritative chunk packets to the promoted client world. */
    public static void markPreparedWorldPromoted(WorldClient world, int dimension, int portalEntityId) {
        if (world == null || world.provider.getDimension() != dimension) return;
        RENDERED_PREVIEWS.remove(world);
        remoteDestinationWorld = world;
        remoteDestinationDimension = dimension;
        remoteDestinationPortalId = portalEntityId;
        promotedDestinationWorld = world;
        promotedDestinationDimension = dimension;
        promotedDestinationPortalId = portalEntityId;
        promotedDestinationExpiresAtMillis = System.currentTimeMillis() + 5000L;
    }

    /** Saves the active renderer and arms a one-use swap to an already built portal renderer. */
    public static boolean preparePreparedRendererPromotion(Minecraft mc, WorldClient destination,
                                                            long transitionId) {
        if (mc == null || destination == null || transitionId <= 0L
                || !mc.isCallingFromMinecraftThread() || mc.world == null || mc.world == destination
                || mc.renderGlobal == null || !GuiDimensionTransition.isPortalTransitionArmed()) return false;
        RenderGlobal destinationRenderer = PORTAL_RENDER_GLOBALS.get(destination);
        if (destinationRenderer == null) return false;

        WorldClient source = mc.world;
        RenderGlobal existingSourceRenderer = PORTAL_RENDER_GLOBALS.get(source);
        // A separate renderer may already be serving another retained preview of the source.
        // Keep vanilla's safe rebuild path rather than orphaning either renderer's GL resources.
        if (existingSourceRenderer != null && existingSourceRenderer != mc.renderGlobal) return false;

        PORTAL_RENDER_GLOBALS.put(source, mc.renderGlobal);
        PORTAL_RENDER_DISTANCES.put(source, Math.max(2, mc.gameSettings.renderDistanceChunks));
        pendingRendererPromotionSource = source;
        pendingRendererPromotionDestination = destination;
        pendingRendererPromotionTransitionId = transitionId;
        return true;
    }

    static RenderGlobal rendererFor(WorldClient world) {
        return PORTAL_RENDER_GLOBALS.get(world);
    }

    static void retainDepartingWorld(WorldClient source) {
        PREPARED_CHUNKS.remove(source);
        RENDERED_PREVIEWS.remove(source);
        transitionSourceWorld = source;
        transitionSourceWorldDimension = source.provider.getDimension();
        holdTransitionFrame();
        markLightmapDirty(Minecraft.getMinecraft());
    }

    /** Claims the cached renderer once during a validated Respawn. */
    public static boolean activatePreparedRendererForWorld(WorldClient destination) {
        Minecraft mc = Minecraft.getMinecraft();
        if (destination == null || mc == null || !mc.isCallingFromMinecraftThread()
                || destination != pendingRendererPromotionDestination
                || pendingRendererPromotionSource == null
                || pendingRendererPromotionTransitionId <= 0L
                || destination != promotedDestinationWorld
                || destination.provider.getDimension() != promotedDestinationDimension
                || !GuiDimensionTransition.isPortalTransitionArmed()) return false;

        RenderGlobal renderer = PORTAL_RENDER_GLOBALS.get(destination);
        if (renderer == null) return false;
        mc.renderGlobal = renderer;
        portalRenderGlobal = renderer;
        rendererWorld = destination;
        rendererDistance = PORTAL_RENDER_DISTANCES.getOrDefault(destination,
                Math.max(2, mc.gameSettings.renderDistanceChunks));
        long transitionId = pendingRendererPromotionTransitionId;
        pendingRendererPromotionSource = null;
        pendingRendererPromotionDestination = null;
        pendingRendererPromotionTransitionId = 0L;
        return true;
    }

    /** Releases the held preview once normal destination terrain is ready or the transition fails. */
    public static void finishDimensionTransition(int sourceDimension, int destinationDimension) {
        transitionFrameHeld = false;
        transitionFrameAvailable = false;
        renderedPortal = null;
        renderingPortalView = false;
        activePortalView = null;
        portalTextureMapping = null;
        pendingPortalTextureMapping = null;
        requestedPortalEntityId = -1;
        remoteView = null;
        lastPortalChunkRequestMillis = 0L;
        pendingRendererPromotionSource = null;
        pendingRendererPromotionDestination = null;
        pendingRendererPromotionTransitionId = 0L;
        if (portalRenderGlobal != null) {
            portalRenderGlobal = null;
        }
        rendererWorld = null;
        rendererDistance = -1;

        WorldClient previousSourceWorld = transitionSourceWorld;
        int previousSourceDimension = transitionSourceWorldDimension;
        transitionSourceWorld = null;
        transitionSourceWorldDimension = Integer.MIN_VALUE;
        if (remoteDestinationWorld != previousSourceWorld) {
            if (remoteDestinationWorld == promotedDestinationWorld) {
                // The network handler exclusively owns subsequent updates to this world.
                remoteDestinationWorld = null;
                remoteDestinationDimension = Integer.MIN_VALUE;
                remoteDestinationPortalId = -1;
            } else {
                discardRemoteDestinationWorld();
            }
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (previousSourceWorld != null && previousSourceDimension == sourceDimension
                && sourceDimension != destinationDimension && mc.world != null
                && mc.world.provider.getDimension() == destinationDimension) {
            // The retained gameplay world already contains the area around the
            // return portal. Reuse those chunks as its first preview instead of showing
            // an empty ring while the reverse-direction portal request is in flight.
            remoteDestinationWorld = previousSourceWorld;
            remoteDestinationDimension = previousSourceDimension;
            remoteDestinationPortalId = -1;
        } else if (remoteDestinationWorld == previousSourceWorld) {
            discardRemoteDestinationWorld();
        }

        PortalClientWorldManager.finishDimensionTransition(sourceDimension, previousSourceWorld,
                destinationDimension, mc.world instanceof WorldClient ? (WorldClient) mc.world : null);

        // The FBO pair is shared by portal views and can be reused by the return portal.
    }

    /** Applies a server-issued view header before any of the associated chunk data. */
    public static void receiveViewState(PacketPortalViewState state) {
        Minecraft mc = Minecraft.getMinecraft();
        if (state == null || mc.world == null || mc.getConnection() == null || !mc.isCallingFromMinecraftThread()
                || state.portalId != requestedPortalEntityId || transitionFrameHeld
                || mc.world.provider.getDimension() != state.source) return;
        Entity entity = mc.world.getEntityByID(state.portalId);
        if (!(entity instanceof EntityChantPortal) || entity.isDead || !entity.getUniqueID().equals(state.portalUuid)) return;
        EntityChantPortal portal = (EntityChantPortal) entity;
        if (portal.isClosing() || portal.getDestinationDimension() != state.destination
                || !portal.getDestinationPosition().equals(state.exit)) return;
        if (remoteView == null || remoteView.lease != state.lease) {
            if (state.region.length == 0 || state.lease <= latestLease) return;
            WorldClient target = null;
            try {
                target = PortalClientWorldManager.getOrCreatePreviewWorld(mc, state.destination, state.portalId);
                if (target == null || target == mc.world) return;
                remoteView = new PortalRemoteView(mc.world, target, state);
                latestLease = state.lease;
                RENDERED_PREVIEWS.remove(target);
                snapshots(target).entrySet().removeIf(entry -> !remoteView.includes(
                        entry.getValue().chunk.x, entry.getValue().chunk.z));
            } catch (RuntimeException incompatible) {
                remoteView = null;
                if (target != null) PortalClientWorldManager.discardWorld(target);
                WizardryTales.log.warn("Could not initialize a Chanting portal preview", incompatible);
                return;
            }
        }
        remoteView.update(state);
    }

    static PortalRemoteView currentView() { return remoteView; }

    /** Loads a destination-dimension chunk into a separate client world, never the active gameplay world. */
    public static void receiveDestinationChunk(long lease, int portalEntityId, int dimension, SPacketChunkData packet) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.getConnection() == null || !mc.isCallingFromMinecraftThread()
                || packet == null || !packet.isFullChunk() || portalEntityId != requestedPortalEntityId
                || transitionFrameHeld || remoteView == null || !remoteView.accepts(mc, lease, portalEntityId, dimension)
                || !remoteView.includes(packet.getChunkX(), packet.getChunkZ())) return;
        Entity owner = mc.world.getEntityByID(portalEntityId);
        if (!(owner instanceof EntityChantPortal) || owner.isDead
                || ((EntityChantPortal) owner).isClosing()
                || ((EntityChantPortal) owner).getDestinationDimension() != dimension) return;
        try {
            WorldClient chunkWorld = remoteView.world;
            remoteDestinationWorld = chunkWorld;
            remoteDestinationDimension = dimension;
            remoteDestinationPortalId = portalEntityId;
            int x = packet.getChunkX(), z = packet.getChunkZ();
            long key = chunkKey(x, z);
            long packetHash = fingerprintChunkPacket(packet);
            net.minecraft.world.chunk.Chunk chunk = chunkWorld.getChunkProvider().getLoadedChunk(x, z);
            Map<Long, PreparedChunk> cache = snapshots(chunkWorld);
            PreparedChunk previous = cache.get(key);
            if (previous != null && previous.chunk == chunk && previous.hash == packetHash) {
                remoteView.received(x, z);
                return;
            }

            // Decode into the targeted provider directly. Never point the real network
            // handler at a preview or replace the chunk beneath a retained render mesh.
            if (chunk == null) chunk = chunkWorld.getChunkProvider().loadChunk(x, z);
            PacketBuffer payload = packet.getReadBuffer();
            try {
                chunk.read(payload, packet.getExtractedSize(), true);
            } finally {
                payload.release();
            }
            if (chunkWorld.provider.shouldClientCheckLighting()) chunk.resetRelightChecks();
            for (NBTTagCompound tag : packet.getTileEntityTags()) {
                BlockPos pos = new BlockPos(tag.getInteger("x"), tag.getInteger("y"), tag.getInteger("z"));
                if ((pos.getX() >> 4) != x || (pos.getZ() >> 4) != z) continue;
                TileEntity tile = chunkWorld.getTileEntity(pos);
                if (tile != null) tile.handleUpdateTag(tag);
            }
            chunkWorld.markBlockRangeForRenderUpdate(x << 4, 0, z << 4, (x << 4) + 15, 255, (z << 4) + 15);
            if (packetHash != Long.MIN_VALUE) cache.put(key, new PreparedChunk(chunk, packetHash));
            else cache.remove(key);
            remoteView.received(x, z);
        } catch (Throwable throwable) {
            WorldClient failedWorld = remoteDestinationWorld;
            remoteDestinationWorld = null;
            remoteDestinationDimension = Integer.MIN_VALUE;
            remoteDestinationPortalId = -1;
            PortalClientWorldManager.discardWorld(failedWorld);
            if (!warnedFailure) {
                warnedFailure = true;
                WizardryTales.log.warn("Could not load a cross-dimension portal destination chunk.", throwable);
            }
        }
    }

    /** Applies a server-authoritative incremental update to the matching isolated destination context. */
    public static void applyDestinationBlockUpdate(PacketPortalViewBlockUpdate update) {
        Minecraft mc = Minecraft.getMinecraft();
        if (update == null || mc == null || !mc.isCallingFromMinecraftThread()
                || mc.world == null || mc.getConnection() == null) return;

        int dimension = update.getDimension();
        int portalId = update.getPortalEntityId();
        if (portalId != requestedPortalEntityId || transitionFrameHeld || remoteView == null
                || !remoteView.accepts(mc, update.getLease(), portalId, dimension)) return;
        WorldClient target = PortalClientWorldManager.findPreviewWorld(mc, dimension, portalId);
        if (target == null || target == mc.world || target.provider.getDimension() != dimension) return;

        BlockPos pos = update.getPosition();
        if (pos.getY() < 0 || pos.getY() >= target.getActualHeight()
                || !remoteView.hasReceived(pos.getX() >> 4, pos.getZ() >> 4)
                || !target.getWorldBorder().contains(pos) || !PortalClientWorldManager.hasChunk(target, pos)) return;
        snapshots(target).remove(chunkKey(pos.getX() >> 4, pos.getZ() >> 4));
        IBlockState state = update.getState();
        if (state == null || state.getBlock() == null) return;

        IBlockState previous = target.getBlockState(pos);
        if (previous != state) target.setBlockState(pos, state, 2);

        NBTTagCompound tileData = update.getTileData();
        TileEntity tile = target.getTileEntity(pos);
        if (tileData != null) {
            if (tile == null || tile.isInvalid()) {
                if (!state.getBlock().hasTileEntity(state)) return;
                tile = state.getBlock().createTileEntity(target, state);
                if (tile == null) return;
                target.setTileEntity(pos, tile);
            }
            try {
                tile.handleUpdateTag(tileData);
                tile.markDirty();
            } catch (RuntimeException exception) {
                WizardryTales.log.warn("Could not apply portal-view tile update at {} in dimension {}.",
                        pos, dimension, exception);
                return;
            }
        }
        target.markBlockRangeForRenderUpdate(pos, pos);
    }

    /** Applies a bounded remote entity update to its dimension/portal-scoped client world. */
    public static void applyDestinationEntitySync(PacketPortalViewEntitySync update) {
        Minecraft mc = Minecraft.getMinecraft();
        if (update == null || mc == null || !mc.isCallingFromMinecraftThread()
                || mc.world == null || mc.getConnection() == null) return;
        int dimension = update.getDimension();
        int portalId = update.getPortalEntityId();
        if (portalId != requestedPortalEntityId || transitionFrameHeld || mc.player == null || remoteView == null
                || !remoteView.accepts(mc, update.getLease(), portalId, dimension)) return;
        WorldClient target = PortalClientWorldManager.findPreviewWorld(mc, dimension, portalId);
        if (target == null || target == mc.world || target.provider.getDimension() != dimension) return;

        int entityId = update.getRemoteEntityId();
        if (entityId == mc.player.getEntityId()) return;
        if (update.getAction() == PacketPortalViewEntitySync.REMOVE) {
            target.removeEntityFromWorld(entityId);
            return;
        }
        if (!Double.isFinite(update.getX()) || !Double.isFinite(update.getY()) || !Double.isFinite(update.getZ())
                || !Double.isFinite(update.getMotionX()) || !Double.isFinite(update.getMotionY())
                || !Double.isFinite(update.getMotionZ()) || !Float.isFinite(update.getYaw())
                || !Float.isFinite(update.getPitch()) || !Float.isFinite(update.getHeadYaw())) return;
        BlockPos entityPos = new BlockPos(update.getX(), update.getY(), update.getZ());
        if (!PortalClientWorldManager.hasChunk(target, entityPos)
                || !remoteView.hasReceived(entityPos.getX() >> 4, entityPos.getZ() >> 4)) return;

        Entity entity = target.getEntityByID(entityId);
        NBTTagCompound entityData = update.getEntityData();
        try {
            if (entityData != null && update.getAction() == PacketPortalViewEntitySync.SPAWN_OR_REFRESH) {
                if (!entityData.hasUniqueId("uuid")) return;
                UUID uuid = entityData.getUniqueId("uuid");
                if (mc.player.getUniqueID().equals(uuid)) return;
                if (entity != null && !entity.getUniqueID().equals(uuid)) {
                    target.removeEntityFromWorld(entityId);
                    entity = null;
                }
                boolean spawn = entity == null;
                if (spawn) {
                    String type = entityData.getString("type");
                    if ("player".equals(type)) {
                        net.minecraft.client.network.NetworkPlayerInfo info = mc.getConnection().getPlayerInfo(uuid);
                        if (info == null) return;
                        entity = new net.minecraft.client.entity.EntityOtherPlayerMP(target, info.getGameProfile());
                    } else {
                        entity = EntityList.createEntityByIDFromName(new net.minecraft.util.ResourceLocation(type), target);
                    }
                    if (entity == null || entity instanceof EntityChantPortal) return;
                    // WorldClient adds to a hash set before assigning the id.
                    entity.setEntityId(entityId);
                    entity.setUniqueId(uuid);
                    entity.setPositionAndRotation(update.getX(), update.getY(), update.getZ(),
                            update.getYaw(), update.getPitch());
                }
                PortalEntitySnapshot.apply(entity, entityData);
                if (spawn) target.addEntityToWorld(entityId, entity);
            } else if (entity == null || update.getAction() != PacketPortalViewEntitySync.MOVE) {
                return;
            }

            // Inactive worlds do not run the vanilla entity tick which normally
            // consumes setPositionAndRotationDirect's interpolation target.
            entity.setPositionAndRotation(update.getX(), update.getY(), update.getZ(),
                    update.getYaw(), update.getPitch());
            target.updateEntityWithOptionalForce(entity, false);
            if (entity instanceof net.minecraft.entity.EntityLivingBase) {
                net.minecraft.entity.EntityLivingBase living = (net.minecraft.entity.EntityLivingBase) entity;
                living.setRotationYawHead(update.getHeadYaw());
                // Preview worlds do not tick replicas, so vanilla never advances this interpolation source.
                living.prevRotationYawHead = living.rotationYawHead;
            }
            entity.motionX = update.getMotionX();
            entity.motionY = update.getMotionY();
            entity.motionZ = update.getMotionZ();
            entity.onGround = update.isOnGround();
        } catch (RuntimeException exception) {
            WizardryTales.log.warn("Could not apply remote portal entity {} in dimension {}.",
                    entityId, dimension, exception);
            if (entity != null && target.getEntityByID(entityId) == entity) {
                target.removeEntityFromWorld(entityId);
            }
        }
    }

    private static void discardRemoteDestinationWorld() {
        WorldClient discarded = remoteDestinationWorld;
        if (rendererWorld == discarded) {
            portalRenderGlobal = null;
            rendererWorld = null;
            rendererDistance = -1;
        }
        remoteDestinationWorld = null;
        remoteDestinationDimension = Integer.MIN_VALUE;
        remoteDestinationPortalId = -1;
        PortalClientWorldManager.releasePreviewWorld(discarded);
    }

    private static WorldClient getDestinationWorld(Minecraft mc, EntityChantPortal portal) {
        WorldClient managed = PortalClientWorldManager.findPreviewWorld(mc,
                portal.getDestinationDimension(), portal.getEntityId());
        if (managed != null) {
            remoteDestinationWorld = managed;
            remoteDestinationDimension = portal.getDestinationDimension();
            remoteDestinationPortalId = portal.getEntityId();
            return managed;
        }
        if (remoteDestinationWorld != null && remoteDestinationDimension == portal.getDestinationDimension()
                && (remoteDestinationPortalId == portal.getEntityId() || remoteDestinationPortalId < 0)) {
            remoteDestinationPortalId = portal.getEntityId();
            return remoteDestinationWorld;
        }
        return null;
    }

    /**
     * Called on the client thread just before vanilla applies a destination chunk packet.
     * Identical chunks already streamed through the portal need no second decode/rebuild.
     */
    public static boolean retainDepartingChunk(Object handler, Object packet) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!mc.isCallingFromMinecraftThread() || mc.getConnection() != handler || mc.world == null
                || mc.player == null || !(packet instanceof net.minecraft.network.play.server.SPacketUnloadChunk)
                || !GuiDimensionTransition.isDepartingWorld(mc.world.provider.getDimension())) return false;
        net.minecraft.network.play.server.SPacketUnloadChunk unload =
                (net.minecraft.network.play.server.SPacketUnloadChunk) packet;
        // Hold only the immediate return area. All other unloads still go to vanilla.
        int radius = Math.max(2, Math.min(8, Tales.chanting.portalPreparedRadius));
        return Math.abs(unload.getX() - (MathHelper.floor(mc.player.posX) >> 4)) <= radius
                && Math.abs(unload.getZ() - (MathHelper.floor(mc.player.posZ) >> 4)) <= radius;
    }

    public static boolean shouldSkipPreparedChunkReload(Object handlerObject, Object packetObject) {
        if (!(handlerObject instanceof NetHandlerPlayClient)
                || !(packetObject instanceof SPacketChunkData)) return false;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || !mc.isCallingFromMinecraftThread()) return false;
        NetHandlerPlayClient handler = (NetHandlerPlayClient) handlerObject;
        SPacketChunkData packet = (SPacketChunkData) packetObject;
        if (promotedDestinationWorld == null || promotedDestinationWorld != mc.world
                || mc.world.provider.getDimension() != promotedDestinationDimension) return false;
        if (promotedDestinationWorld.provider.getDimension() != promotedDestinationDimension
                || System.currentTimeMillis() > promotedDestinationExpiresAtMillis
                || NETWORK_CLIENT_WORLD == null || handler != mc.getConnection()) return false;
        try {
            // The Respawn packet has already installed this exact prepared world in
            // both Minecraft and NetHandlerPlayClient. Its streamed chunk is valid
            // before handlePlayerPosLook flips vanilla's doneLoadingTerrain flag too.
            // Requiring that flag here caused every initial destination chunk to be
            // decoded and rebuilt even though the same data was already resident.
            if (NETWORK_CLIENT_WORLD.get(handler) != promotedDestinationWorld) return false;
        } catch (IllegalAccessException exception) {
            return false;
        }

        long key = chunkKey(packet.getChunkX(), packet.getChunkZ());
        PreparedChunk snapshot = snapshots(mc.world).remove(key);
        if (snapshot == null || !packet.isFullChunk()
                || mc.world.getChunkProvider().getLoadedChunk(packet.getChunkX(), packet.getChunkZ()) != snapshot.chunk) return false;
        long packetHash = fingerprintChunkPacket(packet);
        if (packetHash == Long.MIN_VALUE) return false;
        if (snapshot.hash == packetHash) {
            return true;
        }

        // Changed packets must always reach vanilla, including tile and light data.
        return false;
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) ^ (chunkZ & 0xFFFFFFFFL);
    }

    private static long fingerprintChunkPacket(SPacketChunkData packet) {
        PacketBuffer buffer = packet.getReadBuffer();
        try {
            long hash = 0xCBF29CE484222325L;
            hash ^= packet.getExtractedSize();
            hash *= 0x100000001B3L;
            hash ^= packet.isFullChunk() ? 1L : 0L;
            hash *= 0x100000001B3L;
            for (int i = buffer.readerIndex(); i < buffer.writerIndex(); i++) {
                hash ^= buffer.getUnsignedByte(i);
                hash *= 0x100000001B3L;
            }
            for (NBTTagCompound tag : packet.getTileEntityTags()) {
                hash ^= tag == null ? 0L : tag.hashCode();
                hash *= 0x100000001B3L;
            }
            return hash;
        } catch (RuntimeException exception) {
            return Long.MIN_VALUE;
        } finally {
            buffer.release();
        }
    }

    /** Replaces the secondary camera's symmetric projection with a frustum through the portal aperture. */
    @SubscribeEvent
    public static void onPortalCameraSetup(EntityViewRenderEvent.CameraSetup event) {
        EntityChantPortal portal = activePortalView;
        if (!renderingPortalView || portal == null || event.getEntity() == null
                || event.getEntity() != Minecraft.getMinecraft().player
                || Minecraft.getMinecraft().gameSettings.thirdPersonView != 0
                || activePortalFramebuffer == null) return;

        pendingPortalTextureMapping = null;
        EntityPlayerSP camera = Minecraft.getMinecraft().player;
        PortalTextureMapping mapping = PortalTextureMapping.create(portal, camera,
                (float) event.getRenderPartialTicks(), activePortalFramebuffer.framebufferWidth,
                activePortalFramebuffer.framebufferHeight);
        if (mapping == null) return;

        FloatBuffer previousProjection = BufferUtils.createFloatBuffer(16);
        previousProjection.clear();
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, previousProjection);
        previousProjection.position(0);
        int[] previousViewport = new int[4];
        IntBufferState.captureViewport(previousViewport);
        int previousMatrixMode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
        boolean projectionChanged = false;
        try {
            GlStateManager.matrixMode(GL11.GL_PROJECTION);
            projectionChanged = true;
            GlStateManager.loadIdentity();
            GL11.glFrustum(mapping.left, mapping.right, mapping.bottom, mapping.top,
                    mapping.near, mapping.far);
            GL11.glViewport(mapping.viewportX, mapping.viewportY, mapping.viewportWidth, mapping.viewportHeight);
            pendingPortalTextureMapping = mapping;
        } catch (RuntimeException exception) {
            pendingPortalTextureMapping = null;
            if (projectionChanged) {
                GlStateManager.matrixMode(GL11.GL_PROJECTION);
                GL11.glLoadMatrix(previousProjection);
                GL11.glViewport(previousViewport[0], previousViewport[1], previousViewport[2], previousViewport[3]);
            }
        } finally {
            GlStateManager.matrixMode(previousMatrixMode);
        }
    }

    /** Called during the entity pass; the opaque portal view is composited after translucent blocks. */
    public static void renderOpening(EntityChantPortal portal, double renderX, double renderY, double renderZ,
                                    float entityYaw, double radiusX, double radiusY, float partialTicks) {
        if (!hasView(portal)) return;
        deferredOpeningPortal = portal;
        deferredOpeningX = renderX;
        deferredOpeningY = renderY;
        deferredOpeningZ = renderZ;
        deferredOpeningRadiusX = radiusX;
        deferredOpeningRadiusY = radiusY;
        deferredOpeningPartialTicks = partialTicks;
    }

    private static void drawDeferredOpening(Minecraft mc, EntityChantPortal portal) {
        EntityChantPortal pending = deferredOpeningPortal;
        double x = deferredOpeningX, y = deferredOpeningY, z = deferredOpeningZ;
        float partialTicks = deferredOpeningPartialTicks;
        double radiusX = deferredOpeningRadiusX, radiusY = deferredOpeningRadiusY;
        clearDeferredOpening();
        if (pending == null || pending != portal || mc == null || !hasView(portal)
                || !portal.getUniqueID().equals(renderedPortal)) return;

        int previousMatrixMode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
        boolean depthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean depthWrite = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix();
        try {
            // The late pass uses the current world depth buffer: nearby opaque mobs and
            // blocks still cover the portal, while actors behind its plane cannot bleed
            // through the destination image. Translucent source water is deliberately
            // composited below the portal surface, like the rest of the source world.
            GlStateManager.translate(x, y + portal.height * 0.5D, z);
            applyPortalBasis(portal);
            // Treat the aperture as a window: source-world depth must not punch
            // terrain-shaped holes in the destination image at oblique angles.
            // Do not write depth, so the frame and later world passes keep their
            // normal depth behavior.
            GlStateManager.disableDepth();
            GlStateManager.depthMask(false);
            drawOpeningSurface(portal, radiusX, radiusY);
            GlStateManager.depthMask(depthWrite);
            if (depthTest) GlStateManager.enableDepth(); else GlStateManager.disableDepth();
            PortalTransitionRenderer.render(portal, radiusX, radiusY, partialTicks);
        } finally {
            GlStateManager.depthMask(depthWrite);
            if (depthTest) GlStateManager.enableDepth(); else GlStateManager.disableDepth();
            GlStateManager.matrixMode(GL11.GL_MODELVIEW);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(previousMatrixMode);
        }
    }

    private static void clearDeferredOpening() {
        deferredOpeningPortal = null;
        deferredOpeningRadiusX = 0.0D;
        deferredOpeningRadiusY = 0.0D;
        deferredOpeningPartialTicks = 0.0F;
    }

    private static void applyPortalBasis(EntityChantPortal portal) {
        PortalTransform.Vector right = portal.getPortalRight();
        PortalTransform.Vector up = portal.getPortalUp();
        PortalTransform.Vector normal = portal.getPortalNormal();
        FloatBuffer matrix = BufferUtils.createFloatBuffer(16);
        matrix.put((float) right.x).put((float) right.y).put((float) right.z).put(0.0F);
        matrix.put((float) up.x).put((float) up.y).put((float) up.z).put(0.0F);
        matrix.put((float) normal.x).put((float) normal.y).put((float) normal.z).put(0.0F);
        matrix.put(0.0F).put(0.0F).put(0.0F).put(1.0F).flip();
        GL11.glMultMatrix(matrix);
    }

    private static void drawOpeningSurface(EntityChantPortal portal, double radiusX, double radiusY) {
        if (!hasView(portal)) return;
        PortalTextureMapping mapping = portalTextureMapping != null
                && portalTextureMapping.portalId.equals(portal.getUniqueID()) ? portalTextureMapping : null;
        // Never fall back to stretching the complete camera image over the oval. If a valid
        // projective map is unavailable (for example, while the camera crosses the portal plane),
        // leave the opening to the animated frame instead of drawing a visibly warped view.
        if (mapping == null) return;
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        FloatBuffer previousColor = BufferUtils.createFloatBuffer(16);
        GL11.glGetFloat(GL11.GL_CURRENT_COLOR, previousColor);
        float red = previousColor.get(0);
        float green = previousColor.get(1);
        float blue = previousColor.get(2);
        float alpha = previousColor.get(3);
        int previousActiveTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        int previousMatrixMode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
        int previousTextureBinding = 0;
        boolean previousTextureEnabled = true;
        boolean textureStateCaptured = false;
        boolean textureMatrixPushed = false;

        try {
            // The late world pass can leave the lightmap unit active. The portal
            // surface samples the framebuffer from texture unit zero and must not
            // replace or disable the world's lightmap texture.
            GL13.glActiveTexture(OpenGlHelper.defaultTexUnit);
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
            previousTextureBinding = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            previousTextureEnabled = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
            textureStateCaptured = true;

            GL11.glDisable(GL11.GL_BLEND);
            GlStateManager.disableBlend();
            GL11.glDisable(GL11.GL_CULL_FACE);
            GlStateManager.disableCull();
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GlStateManager.enableTexture2D();
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, framebuffer.framebufferTexture);
            GlStateManager.bindTexture(framebuffer.framebufferTexture);

            if (mapping != null) {
                GL11.glMatrixMode(GL11.GL_TEXTURE);
                GlStateManager.matrixMode(GL11.GL_TEXTURE);
                GlStateManager.pushMatrix();
                textureMatrixPushed = true;
                FloatBuffer textureMatrix = BufferUtils.createFloatBuffer(16);
                textureMatrix.put(mapping.textureMatrix).flip();
                GL11.glLoadMatrix(textureMatrix);
                GL11.glMatrixMode(previousMatrixMode);
                GlStateManager.matrixMode(previousMatrixMode);
            }

            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder buffer = tessellator.getBuffer();
            final int horizontalSegments = 48;
            buffer.begin(GL11.GL_QUAD_STRIP, DefaultVertexFormats.POSITION_TEX);
            for (int i = 0; i <= horizontalSegments; i++) {
                double u = (double) i / horizontalSegments;
                double nx = u * 2.0D - 1.0D;
                double edge = Math.sqrt(Math.max(0.0D, 1.0D - nx * nx));
                double x = nx * radiusX;
                double y = edge * radiusY;
                // UV input is the actual planar portal coordinate. The texture matrix performs
                // the homogeneous perspective divide, so the ellipse only clips the image.
                buffer.pos(x, y, -0.012D).tex(x, y).endVertex();
                buffer.pos(x, -y, -0.012D).tex(x, -y).endVertex();
            }
            tessellator.draw();
        } finally {
            GL13.glActiveTexture(OpenGlHelper.defaultTexUnit);
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
            if (textureMatrixPushed) {
                GL11.glMatrixMode(GL11.GL_TEXTURE);
                GlStateManager.matrixMode(GL11.GL_TEXTURE);
                GlStateManager.popMatrix();
            }
            if (textureStateCaptured) {
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTextureBinding);
                GlStateManager.bindTexture(previousTextureBinding);
                if (previousTextureEnabled) {
                    GL11.glEnable(GL11.GL_TEXTURE_2D);
                    GlStateManager.enableTexture2D();
                } else {
                    GL11.glDisable(GL11.GL_TEXTURE_2D);
                    GlStateManager.disableTexture2D();
                }
            }
            GL13.glActiveTexture(previousActiveTexture);
            GlStateManager.setActiveTexture(previousActiveTexture);
            GL11.glMatrixMode(previousMatrixMode);
            GlStateManager.matrixMode(previousMatrixMode);
            if (cull) {
                GL11.glEnable(GL11.GL_CULL_FACE);
                GlStateManager.enableCull();
            } else {
                GL11.glDisable(GL11.GL_CULL_FACE);
                GlStateManager.disableCull();
            }
            if (blend) {
                GL11.glEnable(GL11.GL_BLEND);
                GlStateManager.enableBlend();
            } else {
                GL11.glDisable(GL11.GL_BLEND);
                GlStateManager.disableBlend();
            }
            GL11.glColor4f(red, green, blue, alpha);
            GlStateManager.color(red, green, blue, alpha);
        }
    }

    @SubscribeEvent
    public static void onRenderWorldLast(RenderWorldLastEvent event) {
        if (renderingPortalView) {
            // Preserve the main-world portal surface queued earlier in this frame;
            // the nested destination render has no independent portal aperture.
            PORTAL_RENDER_CALLBACKS_THIS_FRAME.clear();
            return;
        }
        if (transitionFrameHeld) {
            clearDeferredOpening();
            PORTAL_RENDER_CALLBACKS_THIS_FRAME.clear();
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (MINECRAFT_FRAMEBUFFER == null || mc.world == null || mc.player == null || mc.getRenderViewEntity() != mc.player
                || mc.player.isPlayerSleeping() || mc.player.isRiding()) {
            clearDeferredOpening();
            PORTAL_RENDER_CALLBACKS_THIS_FRAME.clear();
            releaseRequestedPortalChunks(mc);
            renderedPortal = null;
            portalTextureMapping = null;
            return;
        }

        EntityChantPortal portal = findNearestRenderablePortal(mc.world, mc.player);
        if (portal == null) {
            clearDeferredOpening();
            PORTAL_RENDER_CALLBACKS_THIS_FRAME.clear();
            releaseRequestedPortalChunks(mc);
            renderedPortal = null;
            portalTextureMapping = null;
            return;
        }

        // A retained WorldClient can keep the live portal entity while vanilla's
        // entity pass omits its renderer after a return transfer. Reuse the same
        // renderer once here only if this frame had no ordinary renderer callback.
        renderPortalEntityFallbackIfNeeded(mc, portal, event.getPartialTicks());

        BlockPos previewCenter = getPortalViewChunkCenter(portal, mc.player, event.getPartialTicks());
        if (previewCenter == null) {
            drawDeferredOpening(mc, portal);
            PORTAL_RENDER_CALLBACKS_THIS_FRAME.clear();
            releaseRequestedPortalChunks(mc);
            return;
        }
        requestPortalChunksIfNeeded(mc, portal, previewCenter);
        WorldClient destinationWorld = getDestinationWorld(mc, portal);
        // A single destination chunk is not enough for a useful view: it often
        // leaves only the dimension fog in the framebuffer. Wait for a small
        // camera buffer, while retaining this portal's previous valid image as
        // the server streams the newly requested region.
        if (!hasPreviewCameraBuffer(destinationWorld, previewCenter)) {
            drawDeferredOpening(mc, portal);
            PORTAL_RENDER_CALLBACKS_THIS_FRAME.clear();
            return;
        }

        try {
            ensureRenderResources(mc, destinationWorld);
            if (framebuffer == null || renderFramebuffer == null || portalRenderGlobal == null) return;
            renderPortalView(mc, portal, destinationWorld, event.getPartialTicks());
            PortalTextureMapping nextMapping = pendingPortalTextureMapping;
            pendingPortalTextureMapping = null;
            if (nextMapping != null) {
                // Keep the frame and projection paired. Near the portal plane, part of the
                // destination aperture can pass behind the preview camera for a few frames;
                // those frames have no valid projection and must not erase the last good view.
                Framebuffer previousFrame = framebuffer;
                framebuffer = renderFramebuffer;
                renderFramebuffer = previousFrame;
                portalTextureMapping = nextMapping;
                renderedPortal = portal.getUniqueID();
            } else if (renderedPortal != null && !renderedPortal.equals(portal.getUniqueID())) {
                // A retained image belongs only to its own portal. Do not expose it through a
                // different entrance while that entrance is still waiting for its first map.
                renderedPortal = null;
                portalTextureMapping = null;
            }
            if (nextMapping != null && remoteView != null
                    && remoteView.freshAt(destinationWorld, portal.getDestinationPosition())
                    && PortalClientWorldManager.hasPreparedExitArea(destinationWorld, portal.getDestinationPosition())) {
                RENDERED_PREVIEWS.put(destinationWorld, portal.getEntityId());
            }
            drawDeferredOpening(mc, portal);
            warmDestinationRendererForTraversal(mc, portal, destinationWorld, event.getPartialTicks());
        } catch (Throwable throwable) {
            clearDeferredOpening();
            renderingPortalView = false;
            activePortalView = null;
            activePortalFramebuffer = null;
            pendingPortalTextureMapping = null;
            if (!warnedFailure) {
                warnedFailure = true;
                WizardryTales.log.warn("Chanting portal destination view failed; keeping the animated portal frame.", throwable);
            }
        } finally {
            clearDeferredOpening();
            PORTAL_RENDER_CALLBACKS_THIS_FRAME.clear();
        }
    }

    private static void renderPortalEntityFallbackIfNeeded(Minecraft mc, EntityChantPortal portal,
                                                            float partialTicks) {
        if (mc == null || portal == null || mc.getRenderManager() == null
                || PORTAL_RENDER_CALLBACKS_THIS_FRAME.contains(portal.getEntityId())) {
            PORTAL_RENDER_CALLBACKS_THIS_FRAME.clear();
            return;
        }
        fallbackPortalRenderInProgress = true;
        try {
            mc.getRenderManager().renderEntityStatic(portal, partialTicks, false);
        } catch (RuntimeException exception) {
            if (!warnedPortalFallbackFailure) {
                warnedPortalFallbackFailure = true;
                WizardryTales.log.warn("Could not draw a Chanting portal omitted by the normal entity render pass.", exception);
            }
        } finally {
            fallbackPortalRenderInProgress = false;
            PORTAL_RENDER_CALLBACKS_THIS_FRAME.clear();
        }
    }

    private static EntityChantPortal findNearestRenderablePortal(WorldClient world, EntityPlayerSP player) {
        EntityChantPortal nearest = null;
        double nearestDistance = (double) (MAX_PORTAL_RENDER_DISTANCE * 16)
                * (MAX_PORTAL_RENDER_DISTANCE * 16);
        for (Entity entity : world.loadedEntityList) {
            if (!(entity instanceof EntityChantPortal)) continue;
            EntityChantPortal portal = (EntityChantPortal) entity;
            if (portal.isDead || portal.isClosing() || portal.getOpenProgress(1.0F) < 0.05F) continue;
            double distance = player.getDistanceSq(portal);
            if (distance < nearestDistance) {
                nearest = portal;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private static BlockPos getPortalViewChunkCenter(EntityChantPortal portal, EntityPlayerSP player,
                                                     float partialTicks) {
        BlockPos destination = portal.getDestinationPosition();
        if (destination == null || player == null) return null;

        PortalTransform transform = portal.travelTransform();
        double x = interpolate(player.lastTickPosX, player.posX, partialTicks);
        double z = interpolate(player.lastTickPosZ, player.posZ, partialTicks);
        double y = interpolate(player.lastTickPosY, player.posY, partialTicks) + player.getEyeHeight();
        PortalTransform.Vector mapped = transform.mapPoint(x, y, z);
        return new BlockPos(mapped.x, mapped.y, mapped.z);
    }

    private static void requestPortalChunksIfNeeded(Minecraft mc, EntityChantPortal portal,
                                                     BlockPos previewCenter) {
        int portalId = portal.getEntityId();
        if (requestedPortalEntityId != portalId) {
            releaseRequestedPortalChunks(mc, portal.getDestinationDimension());
            requestedPortalEntityId = portalId;
            lastPortalChunkRequestMillis = 0L;
        }

        WorldClient destinationWorld = getDestinationWorld(mc, portal);
        long now = System.currentTimeMillis();
        boolean areaLoaded = destinationWorld != null
                && isPortalViewAreaLoaded(destinationWorld, previewCenter);
        // The server's shortest configurable lease is five seconds. Renew
        // before it expires. Move to a new camera region only when necessary.
        boolean missingCamera = remoteView != null && !remoteView.includes(
                previewCenter.getX() >> 4, previewCenter.getZ() >> 4);
        long requestInterval = missingCamera ? 500L : 2500L;
        if (lastPortalChunkRequestMillis == 0L || now - lastPortalChunkRequestMillis >= requestInterval) {
            // A lightweight keepalive retains the bounded server ticket without retransmitting
            // chunks once the isolated destination world is complete.
            PacketMagic.net.sendToServer(new PacketPortalViewChunks(portalId, false, remoteView != null && (areaLoaded || !missingCamera)));
            lastPortalChunkRequestMillis = now;
        }
    }

    private static int countLoadedPreviewChunks(WorldClient world, BlockPos center) {
        int loaded = 0;
        int centerX = center.getX() >> 4;
        int centerZ = center.getZ() >> 4;
        for (int dx = -PORTAL_VIEW_RENDER_DISTANCE; dx <= PORTAL_VIEW_RENDER_DISTANCE; dx++) {
            for (int dz = -PORTAL_VIEW_RENDER_DISTANCE; dz <= PORTAL_VIEW_RENDER_DISTANCE; dz++) {
                BlockPos sample = new BlockPos(((centerX + dx) << 4) + 8, center.getY(),
                        ((centerZ + dz) << 4) + 8);
                if (world.getWorldBorder().contains(sample) && PortalClientWorldManager.hasChunk(world, sample)) loaded++;
            }
        }
        return loaded;
    }

    private static boolean hasPreviewCameraBuffer(WorldClient world, BlockPos center) {
        if (world == null || center == null || !PortalClientWorldManager.hasChunk(world, center)) return false;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos sample = new BlockPos(((center.getX() >> 4) + dx) * 16 + 8,
                        center.getY(), ((center.getZ() >> 4) + dz) * 16 + 8);
                if (world.getWorldBorder().contains(sample)
                        && !PortalClientWorldManager.hasChunk(world, sample)) return false;
            }
        }
        return true;
    }

    private static boolean isPortalViewAreaLoaded(WorldClient world, BlockPos destination) {
        if (world == null || destination == null) return false;
        final int radius = 3;
        int centerChunkX = destination.getX() >> 4;
        int centerChunkZ = destination.getZ() >> 4;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                BlockPos chunkCenter = new BlockPos(((centerChunkX + dx) << 4) + 8, destination.getY(),
                        ((centerChunkZ + dz) << 4) + 8);
                if (world.getWorldBorder().contains(chunkCenter) && !PortalClientWorldManager.hasChunk(world, chunkCenter)) return false;
            }
        }
        return true;
    }

    private static void releaseRequestedPortalChunks(Minecraft mc) {
        releaseRequestedPortalChunks(mc, Integer.MIN_VALUE);
    }

    private static void releaseRequestedPortalChunks(Minecraft mc, int reusableDimension) {
        if (requestedPortalEntityId >= 0 && mc != null && mc.world != null && mc.player != null) {
            PacketMagic.net.sendToServer(new PacketPortalViewChunks(requestedPortalEntityId, true));
        }
        requestedPortalEntityId = -1;
        remoteView = null;
        lastPortalChunkRequestMillis = 0L;
        if (remoteDestinationWorld != null && remoteDestinationDimension == reusableDimension
                && remoteDestinationPortalId < 0) return;
        discardRemoteDestinationWorld();
    }

    private static void ensureRenderResources(Minecraft mc, WorldClient world) {
        // RenderGlobal consults Minecraft.gameSettings itself. Temporarily changing
        // this shared setting made the integrated server alternate view distance
        // (for example 12 -> 3 -> 12), repeatedly unloading and resending chunks.
        int desiredDistance = Math.max(2, mc.gameSettings.renderDistanceChunks);
        RenderGlobal contextRenderer = PORTAL_RENDER_GLOBALS.get(world);
        if (contextRenderer == null) {
            long resourceStart = System.nanoTime();
            contextRenderer = new RenderGlobal(mc);
            contextRenderer.setWorldAndLoadRenderers(world);
            PORTAL_RENDER_GLOBALS.put(world, contextRenderer);
            PORTAL_RENDER_DISTANCES.put(world, desiredDistance);
        } else if (!Integer.valueOf(desiredDistance).equals(PORTAL_RENDER_DISTANCES.get(world))) {
            // Rebuild this cached context once when the player's actual setting changes;
            // never mutate the setting to configure the secondary renderer.
            contextRenderer.loadRenderers();
            PORTAL_RENDER_DISTANCES.put(world, desiredDistance);
        }
        portalRenderGlobal = contextRenderer;
        rendererWorld = world;
        rendererDistance = desiredDistance;

        int width = Math.max(320, Math.min(MAX_FRAMEBUFFER_WIDTH, mc.displayWidth / 2));
        int height = Math.max(180, Math.round(width * (float) mc.displayHeight / Math.max(1, mc.displayWidth)));
        if (framebuffer == null) {
            framebuffer = new Framebuffer(width, height, true);
        } else if (framebuffer.framebufferWidth != width || framebuffer.framebufferHeight != height) {
            framebuffer.createBindFramebuffer(width, height);
        }
        if (renderFramebuffer == null) {
            renderFramebuffer = new Framebuffer(width, height, true);
        } else if (renderFramebuffer.framebufferWidth != width || renderFramebuffer.framebufferHeight != height) {
            renderFramebuffer.createBindFramebuffer(width, height);
        }
        if (mc.getFramebuffer() != null) mc.getFramebuffer().bindFramebuffer(true);
    }

    /** Render the destination directly at the display resolution. No held frame,
     * portal frustum, clip mask, zoom or hand suppression in this pass. */
    static boolean renderCrossingFrame(Minecraft mc, PortalRemoteView view, PortalTransform map,
                                       float partialTicks, long deadline) {
        WorldClient target = view.world;
        RenderGlobal render = rendererFor(target);
        EntityPlayerSP player = mc.player;
        if (render == null || renderingPortalView || transitionFrameHeld || activePortalView != null
                || target == mc.world || player.world != mc.world || mc.getRenderViewEntity() != player) return false;
        WorldClient source = mc.world;
        RenderGlobal sourceRenderer = mc.renderGlobal;
        ParticleManager sourceParticles = mc.effectRenderer;
        PlayerRenderState state = new PlayerRenderState(player);
        RayTraceResult hit = mc.objectMouseOver;
        Entity pointed = mc.pointedEntity;
        float[] previousClearColor = new float[4];
        boolean previousClearColorCaptured = false;
        try {
            try {
                captureClearColor(previousClearColor);
                previousClearColorCaptured = true;
            } catch (RuntimeException unavailable) {
                // A failed state query must not prevent the regular destination renderer from taking over.
            }
            renderingPortalView = true;
            renderingCrossingFrame = true;
            mc.world = target;
            mc.renderGlobal = render;
            mc.effectRenderer = view.particles;
            player.world = target;
            state.transform(player, map, target.provider.getDimension());
            mc.getRenderManager().setWorld(target);
            TileEntityRendererDispatcher.instance.setWorld(target);
            markLightmapDirty(mc);
            render.updateChunks(System.nanoTime() + 8_000_000L);
            mc.entityRenderer.renderWorld(partialTicks, deadline);
            return true;
        } finally {
            renderingPortalView = false;
            renderingCrossingFrame = false;
            player.world = source;
            state.restore(player);
            mc.world = source;
            mc.renderGlobal = sourceRenderer;
            mc.effectRenderer = sourceParticles;
            mc.objectMouseOver = hit;
            mc.pointedEntity = pointed;
            restoreDispatchers(mc, player, partialTicks);
            if (previousClearColorCaptured) {
                GlStateManager.clearColor(previousClearColor[0], previousClearColor[1],
                        previousClearColor[2], previousClearColor[3]);
            }
            markLightmapDirty(mc);
        }
    }

    /**
     * The portal aperture uses an off-axis, narrow frustum. That is sufficient to
     * display the destination inside the opening, but it does not necessarily compile
     * the wider set of chunks visible when the destination becomes fullscreen. While
     * the player approaches, render the mapped camera into a small scratch framebuffer
     * so RenderGlobal can prepare that fullscreen view before the crossing frame.
     */
    private static void warmDestinationRendererForTraversal(Minecraft mc, EntityChantPortal portal,
                                                              WorldClient destination, float partialTicks) {
        PortalRemoteView view = remoteView;
        BlockPos exit = portal.getDestinationPosition();
        if (!Tales.chanting.portalFramePrediction || !PortalWorldSwitch.compatible(mc)
                || view == null || !view.eligible(portal) || exit == null
                || !isPreparedWorldForPromotion(destination, portal.getDestinationDimension(),
                portal.getEntityId(), exit)
                || mc.player.getDistanceSq(portal) > 100.0D) {
            resetTraversalWarmupTracking();
            return;
        }

        double x = mc.player.posX, y = mc.player.posY, z = mc.player.posZ;
        float yaw = mc.player.rotationYaw, pitch = mc.player.rotationPitch;
        long now = System.nanoTime();
        boolean newContext = traversalWarmupWorld != destination
                || traversalWarmupPortal == null || !traversalWarmupPortal.equals(portal.getUniqueID());
        boolean moved = !newContext && squareDistance(x, y, z,
                traversalWarmupX, traversalWarmupY, traversalWarmupZ) > 2.25D;
        boolean turned = !newContext && (Math.abs(MathHelper.wrapDegrees(yaw - traversalWarmupYaw)) > 20.0F
                || Math.abs(pitch - traversalWarmupPitch) > 20.0F);
        if (newContext || moved || turned) {
            traversalWarmupWorld = destination;
            traversalWarmupPortal = portal.getUniqueID();
            traversalWarmupStartedNanos = now;
            traversalWarmupPasses = 0;
            traversalWarmupLastPassNanos = 0L;
            traversalWarmupLastReadyNanos = 0L;
        }
        if (traversalWarmupPasses >= 12 || now - traversalWarmupLastPassNanos < 250_000_000L
                || traversalWarmupLastReadyNanos != 0L) {
            traversalWarmupX = x;
            traversalWarmupY = y;
            traversalWarmupZ = z;
            traversalWarmupYaw = yaw;
            traversalWarmupPitch = pitch;
            return;
        }

        if (MINECRAFT_FRAMEBUFFER == null || mc.getFramebuffer() == null) return;
        Framebuffer mainFramebuffer = mc.getFramebuffer();
        MatrixState matrixState = null;
        int[] oldViewport = new int[4];
        float[] oldClearColor = new float[4];
        boolean clearColorCaptured = false;
        boolean attributesPushed = false;
        try {
            int width = Math.max(160, Math.min(320, Math.max(1, mc.displayWidth / 3)));
            int height = Math.max(90, Math.round(width * (float) mc.displayHeight
                    / Math.max(1, mc.displayWidth)));
            if (traversalWarmupFramebuffer == null) {
                traversalWarmupFramebuffer = new Framebuffer(width, height, true);
            } else if (traversalWarmupFramebuffer.framebufferWidth != width
                    || traversalWarmupFramebuffer.framebufferHeight != height) {
                traversalWarmupFramebuffer.createBindFramebuffer(width, height);
            }
            matrixState = new MatrixState();
            IntBufferState.captureViewport(oldViewport);
            captureClearColor(oldClearColor);
            clearColorCaptured = true;
            GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
            attributesPushed = true;
            MINECRAFT_FRAMEBUFFER.set(mc, traversalWarmupFramebuffer);
            traversalWarmupFramebuffer.bindFramebuffer(true);
            GlStateManager.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
            GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
            traversalWarmupLastPassNanos = now;
            traversalWarmupPasses++;
            renderCrossingFrame(mc, view, portal.travelTransform(), partialTicks,
                    System.nanoTime() + 2_000_000L);
            RenderGlobal renderer = rendererFor(destination);
            if (renderer != null && renderer.hasNoChunkUpdates()) {
                traversalWarmupLastReadyNanos = System.nanoTime();
            }
        } catch (Throwable failure) {
            traversalWarmupPasses = 12;
        } finally {
            try {
                MINECRAFT_FRAMEBUFFER.set(mc, mainFramebuffer);
                mainFramebuffer.bindFramebuffer(true);
                if (matrixState != null) matrixState.restore();
                GL11.glViewport(oldViewport[0], oldViewport[1], oldViewport[2], oldViewport[3]);
                if (clearColorCaptured) {
                    GlStateManager.clearColor(oldClearColor[0], oldClearColor[1],
                            oldClearColor[2], oldClearColor[3]);
                }
            } catch (Throwable restoreFailure) {
                WizardryTales.log.error("Could not restore the main framebuffer after a portal destination warmup",
                        restoreFailure);
            } finally {
                if (attributesPushed) {
                    GL11.glPopAttrib();
                    synchronizeGlStateManager();
                }
            }
            traversalWarmupX = x;
            traversalWarmupY = y;
            traversalWarmupZ = z;
            traversalWarmupYaw = yaw;
            traversalWarmupPitch = pitch;
        }
    }

    private static double squareDistance(double x1, double y1, double z1,
                                         double x2, double y2, double z2) {
        double dx = x1 - x2, dy = y1 - y2, dz = z1 - z2;
        return dx * dx + dy * dy + dz * dz;
    }

    private static void resetTraversalWarmupTracking() {
        traversalWarmupWorld = null;
        traversalWarmupPortal = null;
        traversalWarmupStartedNanos = 0L;
        traversalWarmupPasses = 0;
        traversalWarmupLastPassNanos = 0L;
        traversalWarmupLastReadyNanos = 0L;
    }

    private static void restoreDispatchers(Minecraft mc, EntityPlayerSP player, float partial) {
        mc.getRenderManager().cacheActiveRenderInfo(mc.world, mc.fontRenderer, player,
                mc.pointedEntity, mc.gameSettings, partial);
        TileEntityRendererDispatcher.instance.prepare(mc.world, mc.getTextureManager(),
                mc.fontRenderer, player, mc.objectMouseOver, partial);
        double x = interpolate(player.lastTickPosX, player.posX, partial);
        double y = interpolate(player.lastTickPosY, player.posY, partial);
        double z = interpolate(player.lastTickPosZ, player.posZ, partial);
        TileEntityRendererDispatcher.staticPlayerX = x;
        TileEntityRendererDispatcher.staticPlayerY = y;
        TileEntityRendererDispatcher.staticPlayerZ = z;
        mc.getRenderManager().setRenderPosition(x, y, z);
    }

    private static void renderPortalView(Minecraft mc, EntityChantPortal portal, WorldClient destinationWorld,
                                         float partialTicks) throws Exception {
        EntityPlayerSP player = mc.player;
        Entity originalView = mc.getRenderViewEntity();
        WorldClient originalWorld = mc.world;
        World originalPlayerWorld = player.world;
        Framebuffer mainFramebuffer = mc.getFramebuffer();
        RenderGlobal mainRenderGlobal = mc.renderGlobal;
        ParticleManager sourceParticles = mc.effectRenderer;
        RayTraceResult oldMouseOver = mc.objectMouseOver;
        Entity oldPointedEntity = mc.pointedEntity;
        PlayerRenderState playerState;
        MatrixState matrixState;
        int[] oldViewport = new int[4];
        float[] oldClearColor = new float[4];
        boolean clearColorCaptured = false;
        try {
            // Capture every piece of state before the portal pass changes the player, framebuffer,
            // matrices, or OpenGL attributes. A failed query therefore leaves the main render untouched.
            playerState = new PlayerRenderState(player);
            matrixState = new MatrixState();
            IntBufferState.captureViewport(oldViewport);
        } catch (RuntimeException captureFailure) {
            renderingPortalView = false;
            throw captureFailure;
        }
        boolean attributesPushed = false;

        PortalTransform transform = portal.travelTransform();
        double playerX = interpolate(player.lastTickPosX, player.posX, partialTicks);
        double playerY = interpolate(player.lastTickPosY, player.posY, partialTicks) + player.getEyeHeight();
        double playerZ = interpolate(player.lastTickPosZ, player.posZ, partialTicks);
        PortalTransform.Vector mappedView = transform.mapPoint(playerX, playerY, playerZ);
        double viewX = mappedView.x, viewY = mappedView.y, viewZ = mappedView.z;
        float sourceYaw = player.prevRotationYaw
                + MathHelper.wrapDegrees(player.rotationYaw - player.prevRotationYaw) * partialTicks;
        float sourcePitch = player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch) * partialTicks;
        float[] mappedLook = transform.mapLook(sourceYaw, sourcePitch);
        float viewYaw = mappedLook[0], viewPitch = mappedLook[1];

        try {
            GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
            attributesPushed = true;
            Framebuffer target = renderFramebuffer;
            activePortalFramebuffer = target;
            pendingPortalTextureMapping = null;
            MINECRAFT_FRAMEBUFFER.set(mc, target);
            mc.world = destinationWorld;
            player.world = destinationWorld;
            player.dimension = destinationWorld.provider.getDimension();
            mc.renderGlobal = portalRenderGlobal;
            if (remoteView != null && remoteView.world == destinationWorld) mc.effectRenderer = remoteView.particles;
            Vec3d clearCamera = clampPreviewCamera(portal, destinationWorld, player, viewX, viewY, viewZ,
                    transform.exitX, transform.exitY, transform.exitZ);
            viewX = clearCamera.x;
            viewY = clearCamera.y;
            viewZ = clearCamera.z;
            player.setPosition(viewX, viewY - player.getEyeHeight(), viewZ);
            player.prevPosX = player.lastTickPosX = viewX;
            player.prevPosY = player.lastTickPosY = viewY - player.getEyeHeight();
            player.prevPosZ = player.lastTickPosZ = viewZ;
            player.rotationYaw = player.prevRotationYaw = viewYaw;
            player.rotationPitch = player.prevRotationPitch = viewPitch;
            player.rotationYawHead = player.prevRotationYawHead = viewYaw;
            player.renderYawOffset = player.prevRenderYawOffset = viewYaw;

            target.bindFramebuffer(true);
            captureClearColor(oldClearColor);
            clearColorCaptured = true;
            clearPortalFramebuffer(destinationWorld, player, partialTicks);
            target.bindFramebuffer(true);
            activePortalView = portal;
            pendingPortalTextureMapping = null;
            renderingPortalView = true;
            markLightmapDirty(mc);
            long deadline = System.nanoTime() + 8000000L;
            portalRenderGlobal.updateChunks(deadline);
            mc.entityRenderer.renderWorld(partialTicks, System.nanoTime() + 8000000L);
        } finally {
            renderingPortalView = false;
            activePortalView = null;
            activePortalFramebuffer = null;
            if (mc.getRenderViewEntity() != originalView) mc.setRenderViewEntity(originalView);
            playerState.restore(player);
            player.world = originalPlayerWorld;
            mc.world = originalWorld;
            mc.objectMouseOver = oldMouseOver;
            mc.pointedEntity = oldPointedEntity;
            mc.renderGlobal = mainRenderGlobal;
            mc.effectRenderer = sourceParticles;
            restoreDispatchers(mc, player, partialTicks);
            refreshLightmapForCurrentWorld(mc, partialTicks);
            MINECRAFT_FRAMEBUFFER.set(mc, mainFramebuffer);
            if (mainFramebuffer != null) mainFramebuffer.bindFramebuffer(true);
            matrixState.restore();
            GL11.glViewport(oldViewport[0], oldViewport[1], oldViewport[2], oldViewport[3]);
            if (clearColorCaptured) {
                GlStateManager.clearColor(oldClearColor[0], oldClearColor[1], oldClearColor[2], oldClearColor[3]);
            }
            if (attributesPushed) {
                GL11.glPopAttrib();
                synchronizeGlStateManager();
            }
        }
    }

    /** Keep the transformed view camera out of solid destination blocks. */
    private static Vec3d clampPreviewCamera(EntityChantPortal portal, WorldClient world, EntityPlayerSP player,
                                            double eyeX, double eyeY, double eyeZ,
                                            double exitEyeX, double exitEyeY, double exitEyeZ) {
        if (previewCameraIsClear(world, player, eyeX, eyeY, eyeZ)) {
            clampedPreviewPortal = null;
            clampedPreviewWorld = null;
            lastClampedPreviewRequest = null;
            lastClampedPreviewCamera = null;
            return new Vec3d(eyeX, eyeY, eyeZ);
        }

        if (portal != null && portal.getUniqueID().equals(clampedPreviewPortal)
                && clampedPreviewWorld == world && lastClampedPreviewRequest != null
                && squareDistance(eyeX, eyeY, eyeZ, lastClampedPreviewRequest.x,
                lastClampedPreviewRequest.y, lastClampedPreviewRequest.z) < 1.0D) {
            double offsetX = lastClampedPreviewCamera.x - lastClampedPreviewRequest.x;
            double offsetY = lastClampedPreviewCamera.y - lastClampedPreviewRequest.y;
            double offsetZ = lastClampedPreviewCamera.z - lastClampedPreviewRequest.z;
            Vec3d cached = new Vec3d(eyeX + offsetX, eyeY + offsetY, eyeZ + offsetZ);
            if (previewCameraIsClear(world, player, cached.x, cached.y, cached.z)) {
                lastClampedPreviewRequest = new Vec3d(eyeX, eyeY, eyeZ);
                lastClampedPreviewCamera = cached;
                return cached;
            }
        }

        double dx = eyeX - exitEyeX;
        double dy = eyeY - exitEyeY;
        double dz = eyeZ - exitEyeZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (!Double.isFinite(distance) || distance < 1.0E-4D) {
            return new Vec3d(eyeX, eyeY, eyeZ);
        }

        // First find a clear point on the portal side of the obstruction. The
        // search is bounded even when the viewer is at the portal render limit.
        int steps = Math.max(1, Math.min(96, (int) Math.ceil(distance / 1.5D)));
        double blockedT = 1.0D;
        for (int step = 1; step <= steps; step++) {
            double clearT = 1.0D - (double) step / steps;
            double x = exitEyeX + dx * clearT;
            double y = exitEyeY + dy * clearT;
            double z = exitEyeZ + dz * clearT;
            if (!previewCameraIsClear(world, player, x, y, z)) {
                blockedT = clearT;
                continue;
            }

            double low = clearT;
            double high = blockedT;
            for (int refine = 0; refine < 6; refine++) {
                double middle = (low + high) * 0.5D;
                if (previewCameraIsClear(world, player,
                        exitEyeX + dx * middle, exitEyeY + dy * middle, exitEyeZ + dz * middle)) {
                    low = middle;
                } else {
                    high = middle;
                }
            }
            double safeT = Math.max(0.0D, low - 0.08D / distance);
            Vec3d safe = new Vec3d(exitEyeX + dx * safeT, exitEyeY + dy * safeT, exitEyeZ + dz * safeT);
            clampedPreviewPortal = portal == null ? null : portal.getUniqueID();
            clampedPreviewWorld = world;
            lastClampedPreviewRequest = new Vec3d(eyeX, eyeY, eyeZ);
            lastClampedPreviewCamera = safe;
            return safe;
        }

        if (previewCameraIsClear(world, player, exitEyeX, exitEyeY, exitEyeZ)) {
            Vec3d safe = new Vec3d(exitEyeX, exitEyeY, exitEyeZ);
            clampedPreviewPortal = portal == null ? null : portal.getUniqueID();
            clampedPreviewWorld = world;
            lastClampedPreviewRequest = new Vec3d(eyeX, eyeY, eyeZ);
            lastClampedPreviewCamera = safe;
            return safe;
        }
        // If destination terrain has not arrived yet, keep the requested camera;
        // the chunk-buffer gate prevents showing an incomplete first frame.
        return new Vec3d(eyeX, eyeY, eyeZ);
    }

    private static boolean previewCameraIsClear(WorldClient world, EntityPlayerSP player,
                                                double eyeX, double eyeY, double eyeZ) {
        double feetY = eyeY - player.getEyeHeight();
        if (!Double.isFinite(eyeX) || !Double.isFinite(feetY) || !Double.isFinite(eyeZ)
                || feetY < 0.0D || feetY + player.height > world.getActualHeight()) return false;
        double halfWidth = player.width * 0.5D;
        AxisAlignedBB bounds = new AxisAlignedBB(eyeX - halfWidth, feetY, eyeZ - halfWidth,
                eyeX + halfWidth, feetY + player.height, eyeZ + halfWidth);
        int minChunkX = MathHelper.floor(bounds.minX) >> 4;
        int maxChunkX = MathHelper.floor(bounds.maxX - 1.0E-4D) >> 4;
        int minChunkZ = MathHelper.floor(bounds.minZ) >> 4;
        int maxChunkZ = MathHelper.floor(bounds.maxZ - 1.0E-4D) >> 4;
        int sampleY = MathHelper.floor(eyeY);
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                BlockPos sample = new BlockPos((chunkX << 4) + 8, sampleY, (chunkZ << 4) + 8);
                if (!world.getWorldBorder().contains(sample)
                        || !PortalClientWorldManager.hasChunk(world, sample)) return false;
            }
        }
        return world.getCollisionBoxes(null, bounds).isEmpty();
    }

    /**
     * GL_ALL_ATTRIB_BITS restores OpenGL itself, but does not restore the cached
     * state inside GlStateManager. The nested destination render can otherwise
     * leave Minecraft believing that a lightmap or texture unit is still enabled
     * (or disabled) when the actual GL state says the opposite.
     */
    private static void synchronizeGlStateManager() {
        try {
            int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
            synchronizeTextureUnit(OpenGlHelper.defaultTexUnit);
            synchronizeTextureUnit(OpenGlHelper.lightmapTexUnit);
            GL13.glActiveTexture(activeTexture);
            GlStateManager.setActiveTexture(activeTexture);

            synchronizeCapability(GL11.GL_BLEND, GL11.glIsEnabled(GL11.GL_BLEND));
            synchronizeCapability(GL11.GL_DEPTH_TEST, GL11.glIsEnabled(GL11.GL_DEPTH_TEST));
            synchronizeCapability(GL11.GL_LIGHTING, GL11.glIsEnabled(GL11.GL_LIGHTING));
            synchronizeCapability(GL11.GL_CULL_FACE, GL11.glIsEnabled(GL11.GL_CULL_FACE));
            synchronizeCapability(GL11.GL_ALPHA_TEST, GL11.glIsEnabled(GL11.GL_ALPHA_TEST));
            synchronizeCapability(GL11.GL_FOG, GL11.glIsEnabled(GL11.GL_FOG));
            GlStateManager.depthMask(GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK));
            GlStateManager.depthFunc(GL11.glGetInteger(GL11.GL_DEPTH_FUNC));
            GlStateManager.alphaFunc(GL11.glGetInteger(GL11.GL_ALPHA_TEST_FUNC),
                    GL11.glGetFloat(GL11.GL_ALPHA_TEST_REF));
            GlStateManager.tryBlendFuncSeparate(
                    GL11.glGetInteger(org.lwjgl.opengl.GL14.GL_BLEND_SRC_RGB),
                    GL11.glGetInteger(org.lwjgl.opengl.GL14.GL_BLEND_DST_RGB),
                    GL11.glGetInteger(org.lwjgl.opengl.GL14.GL_BLEND_SRC_ALPHA),
                    GL11.glGetInteger(org.lwjgl.opengl.GL14.GL_BLEND_DST_ALPHA));

            FloatBuffer color = BufferUtils.createFloatBuffer(16);
            GL11.glGetFloat(GL11.GL_CURRENT_COLOR, color);
            GlStateManager.color(color.get(0), color.get(1), color.get(2), color.get(3));

            java.nio.ByteBuffer colorMask = BufferUtils.createByteBuffer(16);
            GL11.glGetBoolean(GL11.GL_COLOR_WRITEMASK, colorMask);
            GlStateManager.colorMask(colorMask.get(0) != 0, colorMask.get(1) != 0,
                    colorMask.get(2) != 0, colorMask.get(3) != 0);
        } catch (RuntimeException failure) {
            if (!warnedStateCacheSyncFailure) {
                warnedStateCacheSyncFailure = true;
                WizardryTales.log.warn("Could not resynchronize Minecraft's render-state cache after a portal view.",
                        failure);
            }
        }
    }

    private static void synchronizeTextureUnit(int textureUnit) {
        GL13.glActiveTexture(textureUnit);
        GlStateManager.setActiveTexture(textureUnit);
        int binding = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, binding);
        GlStateManager.bindTexture(binding);
        boolean enabled = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        synchronizeCapability(GL11.GL_TEXTURE_2D, enabled);
    }

    private static void synchronizeCapability(int capability, boolean enabled) {
        if (enabled) {
            GL11.glEnable(capability);
            switch (capability) {
                case GL11.GL_BLEND: GlStateManager.enableBlend(); break;
                case GL11.GL_DEPTH_TEST: GlStateManager.enableDepth(); break;
                case GL11.GL_LIGHTING: GlStateManager.enableLighting(); break;
                case GL11.GL_CULL_FACE: GlStateManager.enableCull(); break;
                case GL11.GL_ALPHA_TEST: GlStateManager.enableAlpha(); break;
                case GL11.GL_FOG: GlStateManager.enableFog(); break;
                case GL11.GL_TEXTURE_2D: GlStateManager.enableTexture2D(); break;
            }
        } else {
            GL11.glDisable(capability);
            switch (capability) {
                case GL11.GL_BLEND: GlStateManager.disableBlend(); break;
                case GL11.GL_DEPTH_TEST: GlStateManager.disableDepth(); break;
                case GL11.GL_LIGHTING: GlStateManager.disableLighting(); break;
                case GL11.GL_CULL_FACE: GlStateManager.disableCull(); break;
                case GL11.GL_ALPHA_TEST: GlStateManager.disableAlpha(); break;
                case GL11.GL_FOG: GlStateManager.disableFog(); break;
                case GL11.GL_TEXTURE_2D: GlStateManager.disableTexture2D(); break;
            }
        }
    }

    private static void captureClearColor(float[] color) {
        FloatBuffer buffer = BufferUtils.createFloatBuffer(16);
        buffer.clear();
        GL11.glGetFloat(GL11.GL_COLOR_CLEAR_VALUE, buffer);
        buffer.position(0);
        buffer.get(color, 0, 4);
    }

    /** Clear skyless destination worlds with their own fog color, never the source world's sky color. */
    private static void clearPortalFramebuffer(WorldClient world, EntityPlayerSP camera, float partialTicks) {
        Vec3d background = world.provider.hasSkyLight()
                ? world.getSkyColor(camera, partialTicks)
                : world.provider.getFogColor(world.getCelestialAngle(partialTicks), partialTicks);
        if (background == null) background = Vec3d.ZERO;
        float red = finiteColor(background.x);
        float green = finiteColor(background.y);
        float blue = finiteColor(background.z);
        GlStateManager.colorMask(true, true, true, true);
        GlStateManager.depthMask(true);
        GlStateManager.clearColor(red, green, blue, 1.0F);
        GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
    }

    private static float finiteColor(double color) {
        return Double.isFinite(color) ? (float) Math.max(0.0D, Math.min(1.0D, color)) : 0.0F;
    }

    /**
     * The lightmap texture is shared by all render passes. Minecraft normally marks it dirty
     * during world ticks; this isolated portal pass changes worlds without ticking either one,
     * so explicitly rebuild it for the destination and again after restoring the source world.
     */
    private static void markLightmapDirty(Minecraft mc) {
        if (LIGHTMAP_UPDATE_NEEDED == null || mc == null || mc.entityRenderer == null) return;
        try {
            LIGHTMAP_UPDATE_NEEDED.setBoolean(mc.entityRenderer, true);
        } catch (IllegalAccessException exception) {
            warnLightmapFailure(exception);
        }
    }

    private static void refreshLightmapForCurrentWorld(Minecraft mc, float partialTicks) {
        if (LIGHTMAP_UPDATE_NEEDED == null || UPDATE_LIGHTMAP == null
                || mc == null || mc.entityRenderer == null || mc.world == null) return;
        try {
            LIGHTMAP_UPDATE_NEEDED.setBoolean(mc.entityRenderer, true);
            UPDATE_LIGHTMAP.invoke(mc.entityRenderer, partialTicks);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            // Leave Minecraft's normal tick path able to retry instead of freezing a stale map.
            try {
                LIGHTMAP_UPDATE_NEEDED.setBoolean(mc.entityRenderer, true);
            } catch (IllegalAccessException ignored) { }
            warnLightmapFailure(exception);
        }
    }

    private static void warnLightmapFailure(Throwable throwable) {
        if (warnedLightmapFailure) return;
        warnedLightmapFailure = true;
        WizardryTales.log.warn("Could not refresh the world-specific lightmap for a Chanting portal view.", throwable);
    }

    private static double interpolate(double previous, double current, float partialTicks) {
        return previous + (current - previous) * partialTicks;
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld() != null && event.getWorld().isRemote && event.getWorld() == Minecraft.getMinecraft().world) {
            int dimension = event.getWorld().provider.getDimension();
            if (GuiDimensionTransition.shouldPreserveViewForWorldUnload(dimension)) {
                // Vanilla is unloading this instance and rebinding its renderer.
                // Only a direct prepared switch can retain ownership of a source world.
                PortalClientWorldManager.forgetUnloadedWorld((WorldClient) event.getWorld());
                holdTransitionFrame();
            } else {
                releaseRequestedPortalChunks(Minecraft.getMinecraft());
                clear();
            }
        }
    }

    private static void holdTransitionFrame() {
        if (!transitionFrameHeld) {
            transitionFrameAvailable = renderedPortal != null && framebuffer != null
                    && framebuffer.framebufferTexture > 0
                    && framebuffer.framebufferTextureWidth > 0 && framebuffer.framebufferTextureHeight > 0;
        }
        transitionFrameHeld = true;
        renderedPortal = null;
        renderingPortalView = false;
        activePortalView = null;
        portalTextureMapping = null;
        pendingPortalTextureMapping = null;
        if (portalRenderGlobal != null) {
            portalRenderGlobal = null;
        }
        rendererWorld = null;
        rendererDistance = -1;
    }

    private static void clear() {
        renderedPortal = null;
        renderingPortalView = false;
        activePortalView = null;
        clearDeferredOpening();
        portalTextureMapping = null;
        pendingPortalTextureMapping = null;
        requestedPortalEntityId = -1;
        remoteView = null;
        latestLease = 0L;
        lastPortalChunkRequestMillis = 0L;
        transitionFrameHeld = false;
        transitionFrameAvailable = false;
        transitionSourceWorld = null;
        transitionSourceWorldDimension = Integer.MIN_VALUE;
        promotedDestinationWorld = null;
        promotedDestinationDimension = Integer.MIN_VALUE;
        promotedDestinationPortalId = -1;
        promotedDestinationExpiresAtMillis = 0L;
        pendingRendererPromotionSource = null;
        pendingRendererPromotionDestination = null;
        pendingRendererPromotionTransitionId = 0L;
        PREPARED_CHUNKS.clear();
        RENDERED_PREVIEWS.clear();
        discardRemoteDestinationWorld();
        PortalClientWorldManager.clear();
        if (framebuffer != null) {
            framebuffer.deleteFramebuffer();
            framebuffer = null;
        }
        if (renderFramebuffer != null) {
            renderFramebuffer.deleteFramebuffer();
            renderFramebuffer = null;
        }
        if (traversalWarmupFramebuffer != null) {
            traversalWarmupFramebuffer.deleteFramebuffer();
            traversalWarmupFramebuffer = null;
        }
        resetTraversalWarmupTracking();
        for (RenderGlobal renderer : PORTAL_RENDER_GLOBALS.values()) releaseRenderer(renderer);
        PORTAL_RENDER_GLOBALS.clear();
        PORTAL_RENDER_DISTANCES.clear();
        portalRenderGlobal = null;
        rendererWorld = null;
        rendererDistance = -1;
        activePortalFramebuffer = null;
    }

    static void beforeVanillaRendererRebind(RenderGlobal renderer) {
        // A fallback reuses the active renderer for another world. Do not retain
        // stale aliases which could later activate a renderer bound elsewhere.
        PORTAL_RENDER_GLOBALS.entrySet().removeIf(entry -> {
            if (entry.getValue() != renderer) return false;
            PORTAL_RENDER_DISTANCES.remove(entry.getKey());
            RENDERED_PREVIEWS.remove(entry.getKey());
            return true;
        });
    }

    private static void releaseRenderer(RenderGlobal renderer) {
        Minecraft mc = Minecraft.getMinecraft();
        if (renderer == null || renderer == mc.renderGlobal) return;
        // setWorldAndLoadRenderers(null) stops workers and frees the frustum, but
        // also clears the shared RenderManager's world. Restore the active context.
        try {
            renderer.setWorldAndLoadRenderers(null);
        } finally {
            mc.getRenderManager().setWorld(mc.world);
        }
    }

    /** Called by the bounded context manager when a remote WorldClient is evicted. */
    public static void onWorldContextEvicted(WorldClient world) {
        if (world == null) return;
        if (traversalWarmupWorld == world) resetTraversalWarmupTracking();
        if (remoteView != null && remoteView.world == world) remoteView = null;
        PREPARED_CHUNKS.remove(world);
        RENDERED_PREVIEWS.remove(world);
        RenderGlobal renderer = PORTAL_RENDER_GLOBALS.remove(world);
        PORTAL_RENDER_DISTANCES.remove(world);
        releaseRenderer(renderer);
        if (rendererWorld == world) {
            portalRenderGlobal = null;
            rendererWorld = null;
            rendererDistance = -1;
        }
        if (remoteDestinationWorld == world) {
            remoteDestinationWorld = null;
            remoteDestinationDimension = Integer.MIN_VALUE;
            remoteDestinationPortalId = -1;
        }
        if (promotedDestinationWorld == world && Minecraft.getMinecraft().world != world) {
            promotedDestinationWorld = null;
            promotedDestinationDimension = Integer.MIN_VALUE;
            promotedDestinationPortalId = -1;
            promotedDestinationExpiresAtMillis = 0L;
        }
    }

    private static final class PlayerRenderState {
        private final double posX, posY, posZ, prevX, prevY, prevZ, lastX, lastY, lastZ;
        private final float yaw, pitch, prevYaw, prevPitch, headYaw, prevHeadYaw, bodyYaw, prevBodyYaw;
        private final float armYaw, prevArmYaw;
        private final net.minecraft.util.math.AxisAlignedBB bounds;
        private final int dimension;

        private PlayerRenderState(EntityPlayerSP player) {
            posX = player.posX; posY = player.posY; posZ = player.posZ;
            bounds = player.getEntityBoundingBox();
            dimension = player.dimension;
            armYaw = player.renderArmYaw; prevArmYaw = player.prevRenderArmYaw;
            prevX = player.prevPosX; prevY = player.prevPosY; prevZ = player.prevPosZ;
            lastX = player.lastTickPosX; lastY = player.lastTickPosY; lastZ = player.lastTickPosZ;
            yaw = player.rotationYaw; pitch = player.rotationPitch;
            prevYaw = player.prevRotationYaw; prevPitch = player.prevRotationPitch;
            headYaw = player.rotationYawHead; prevHeadYaw = player.prevRotationYawHead;
            bodyYaw = player.renderYawOffset; prevBodyYaw = player.prevRenderYawOffset;
        }

        private void transform(EntityPlayerSP player, PortalTransform map, int targetDimension) {
            PortalTransform.Vector current = uprightFeet(map, posX, posY, posZ, player.height);
            PortalTransform.Vector previous = uprightFeet(map, prevX, prevY, prevZ, player.height);
            PortalTransform.Vector last = uprightFeet(map, lastX, lastY, lastZ, player.height);
            player.setPosition(current.x, current.y, current.z);
            player.prevPosX = previous.x; player.prevPosY = previous.y; player.prevPosZ = previous.z;
            player.lastTickPosX = last.x; player.lastTickPosY = last.y; player.lastTickPosZ = last.z;
            float[] currentLook = map.mapLook(yaw, pitch);
            float[] previousLook = map.mapLook(prevYaw, prevPitch);
            player.rotationYaw = currentLook[0]; player.rotationPitch = currentLook[1];
            player.prevRotationYaw = previousLook[0]; player.prevRotationPitch = previousLook[1];
            player.rotationYawHead = map.mapLook(headYaw, 0.0F)[0];
            player.prevRotationYawHead = map.mapLook(prevHeadYaw, 0.0F)[0];
            player.renderYawOffset = map.mapLook(bodyYaw, 0.0F)[0];
            player.prevRenderYawOffset = map.mapLook(prevBodyYaw, 0.0F)[0];
            player.renderArmYaw = map.mapLook(armYaw, 0.0F)[0];
            player.prevRenderArmYaw = map.mapLook(prevArmYaw, 0.0F)[0];
            player.dimension = targetDimension;
        }

        private static PortalTransform.Vector uprightFeet(PortalTransform map, double x, double y,
                                                          double z, double height) {
            PortalTransform.Vector center = map.mapPoint(x, y + height * 0.5D, z);
            return new PortalTransform.Vector(center.x, center.y - height * 0.5D, center.z);
        }

        private void restore(EntityPlayerSP player) {
            player.setPosition(posX, posY, posZ);
            player.setEntityBoundingBox(bounds);
            player.renderArmYaw = armYaw; player.prevRenderArmYaw = prevArmYaw;
            player.prevPosX = prevX; player.prevPosY = prevY; player.prevPosZ = prevZ;
            player.lastTickPosX = lastX; player.lastTickPosY = lastY; player.lastTickPosZ = lastZ;
            player.rotationYaw = yaw; player.rotationPitch = pitch;
            player.prevRotationYaw = prevYaw; player.prevRotationPitch = prevPitch;
            player.rotationYawHead = headYaw; player.prevRotationYawHead = prevHeadYaw;
            player.renderYawOffset = bodyYaw; player.prevRenderYawOffset = prevBodyYaw;
            player.dimension = dimension;
        }
    }

    private static final class MatrixState {
        private final float[] projection = new float[16];
        private final float[] modelView = new float[16];
        private final FloatBuffer projectionBuffer = BufferUtils.createFloatBuffer(16);
        private final FloatBuffer modelViewBuffer = BufferUtils.createFloatBuffer(16);
        private final int matrixMode;

        private MatrixState() {
            matrixMode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
            projectionBuffer.clear();
            modelViewBuffer.clear();
            GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, projectionBuffer);
            GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, modelViewBuffer);
            projectionBuffer.get(projection);
            modelViewBuffer.get(modelView);
        }

        private void restore() {
            FloatBuffer buffer = BufferUtils.createFloatBuffer(16);
            buffer.put(projection).flip();
            GlStateManager.matrixMode(GL11.GL_PROJECTION);
            GL11.glLoadMatrix(buffer);
            buffer.clear();
            buffer.put(modelView).flip();
            GlStateManager.matrixMode(GL11.GL_MODELVIEW);
            GL11.glLoadMatrix(buffer);
            GlStateManager.matrixMode(matrixMode);
        }
    }

    private static final class IntBufferState {
        private static void captureViewport(int[] viewport) {
            java.nio.IntBuffer buffer = BufferUtils.createIntBuffer(16);
            buffer.clear();
            if (buffer.remaining() < 16) {
                throw new IllegalStateException("LWJGL requires 16 remaining integers for glGetInteger");
            }
            GL11.glGetInteger(GL11.GL_VIEWPORT, buffer);
            buffer.position(0);
            buffer.get(viewport, 0, 4);
        }
    }

    /**
     * Maps points on the source aperture to the corresponding pixels in the destination view.
     * Its asymmetric frustum is calculated from the destination aperture as seen by the virtual camera,
     * so the framebuffer is a perspective-correct window instead of a whole-screen image squeezed into an oval.
     */
    private static final class PortalTextureMapping {
        private final UUID portalId;
        private final int framebufferWidth, framebufferHeight;
        private final int viewportX, viewportY, viewportWidth, viewportHeight;
        private final double left, right, bottom, top, near, far;
        private final float[] textureMatrix;

        private PortalTextureMapping(EntityChantPortal portal, int framebufferWidth, int framebufferHeight,
                                     int viewportX, int viewportY, int viewportWidth, int viewportHeight,
                                     double left, double right, double bottom, double top,
                                     double near, double far, double[] textureMatrix) {
            this.portalId = portal.getUniqueID();
            this.framebufferWidth = framebufferWidth;
            this.framebufferHeight = framebufferHeight;
            this.viewportX = viewportX;
            this.viewportY = viewportY;
            this.viewportWidth = viewportWidth;
            this.viewportHeight = viewportHeight;
            this.left = left; this.right = right; this.bottom = bottom; this.top = top;
            this.near = near; this.far = far;
            this.textureMatrix = new float[16];
            for (int i = 0; i < textureMatrix.length; i++) this.textureMatrix[i] = (float) textureMatrix[i];
        }

        private static PortalTextureMapping create(EntityChantPortal portal, EntityPlayerSP camera,
                                                   float partialTicks, int framebufferWidth, int framebufferHeight) {
            if (framebufferWidth <= 0 || framebufferHeight <= 0) return null;
            BlockPos destination = portal.getDestinationPosition();
            if (destination == null || destination.equals(BlockPos.ORIGIN)) return null;

            double cameraX = interpolate(camera.prevPosX, camera.posX, partialTicks);
            double cameraY = interpolate(camera.prevPosY, camera.posY, partialTicks) + camera.getEyeHeight();
            double cameraZ = interpolate(camera.prevPosZ, camera.posZ, partialTicks);
            double yaw = Math.toRadians(camera.prevRotationYaw
                    + MathHelper.wrapDegrees(camera.rotationYaw - camera.prevRotationYaw) * partialTicks);
            double pitch = Math.toRadians(camera.prevRotationPitch
                    + (camera.rotationPitch - camera.prevRotationPitch) * partialTicks);
            double sinYaw = Math.sin(yaw), cosYaw = Math.cos(yaw);
            double sinPitch = Math.sin(pitch), cosPitch = Math.cos(pitch);
            double forwardX = -sinYaw * cosPitch;
            double forwardY = -sinPitch;
            double forwardZ = cosYaw * cosPitch;
            double rightViewX = cosYaw;
            double rightViewZ = sinYaw;
            double upX = forwardY * rightViewZ;
            double upY = forwardZ * rightViewX - forwardX * rightViewZ;
            double upZ = -forwardY * rightViewX;
            double upLength = Math.sqrt(upX * upX + upY * upY + upZ * upZ);
            if (upLength < 1.0E-6D) return null;
            upX /= upLength; upY /= upLength; upZ /= upLength;

            PortalTransform transform = portal.travelTransform();
            double destinationX = transform.exitX;
            double destinationY = transform.exitY;
            double destinationZ = transform.exitZ;
            PortalTransform.Vector destinationRight = transform.exitRight;
            PortalTransform.Vector destinationUp = transform.exitUp;
            // Match RenderChantPortal.renderOpening exactly. The opening mesh is scaled
            // during its 15-tick reveal; mapping it as a full-size aperture leaves the
            // destination image inset and exposes the local world around it.
            double apertureScale = portal.getOpenProgress(partialTicks);
            if (portal.isClosing()) apertureScale *= 1.0D - portal.getCloseProgress(partialTicks);
            double radiusX = portal.width * 0.47D * 0.87D * apertureScale;
            double radiusY = portal.height * 0.47D * 0.87D * apertureScale;
            if (radiusX <= 0.0D || radiusY <= 0.0D) return null;

            FloatBuffer projection = BufferUtils.createFloatBuffer(16);
            projection.clear();
            GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, projection);
            double projectionA = projection.get(10);
            double projectionB = projection.get(14);
            double near = projectionB / (projectionA - 1.0D);
            double far = projectionB / (projectionA + 1.0D);
            if (!Double.isFinite(near) || near <= 0.00001D || near > 1.0D) near = 0.05D;
            if (!Double.isFinite(far) || far <= near) {
                far = Math.max(near + 1.0D, Minecraft.getMinecraft().gameSettings.renderDistanceChunks * 16.0D);
            }

            double minScreenX = Double.POSITIVE_INFINITY;
            double maxScreenX = Double.NEGATIVE_INFINITY;
            double minScreenY = Double.POSITIVE_INFINITY;
            double maxScreenY = Double.NEGATIVE_INFINITY;
            double minApertureDepth = Double.POSITIVE_INFINITY;
            final int samples = 128;
            for (int i = 0; i < samples; i++) {
                double angle = Math.PI * 2.0D * i / samples;
                double localX = Math.cos(angle) * radiusX;
                double localY = Math.sin(angle) * radiusY;
                double pointX = destinationX + destinationRight.x * localX + destinationUp.x * localY;
                double pointY = destinationY + destinationRight.y * localX + destinationUp.y * localY;
                double pointZ = destinationZ + destinationRight.z * localX + destinationUp.z * localY;
                double vx = pointX - cameraX;
                double vy = pointY - cameraY;
                double vz = pointZ - cameraZ;
                double depth = vx * forwardX + vy * forwardY + vz * forwardZ;
                if (depth <= 0.0001D) return null;
                minApertureDepth = Math.min(minApertureDepth, depth);
                double screenX = (vx * rightViewX + vz * rightViewZ) / depth;
                double screenY = (vx * upX + vy * upY + vz * upZ) / depth;
                minScreenX = Math.min(minScreenX, screenX);
                maxScreenX = Math.max(maxScreenX, screenX);
                minScreenY = Math.min(minScreenY, screenY);
                maxScreenY = Math.max(maxScreenY, screenY);
            }
            if (!finiteBounds(minScreenX, maxScreenX, minScreenY, maxScreenY)) return null;

            // Keep the entire destination aperture beyond the near plane at close range. The old
            // implementation abandoned the projective mapping once any aperture point got within
            // vanilla's near distance, which caused the visible image to snap back to a stretched view.
            near = Math.min(near, minApertureDepth * 0.1D);
            if (!Double.isFinite(near) || near <= 0.00001D || far <= near) return null;
            double left = near * minScreenX;
            double right = near * maxScreenX;
            double bottom = near * minScreenY;
            double top = near * maxScreenY;
            double horizontalMargin = (right - left) * 0.002D;
            double verticalMargin = (top - bottom) * 0.002D;
            left -= horizontalMargin; right += horizontalMargin;
            bottom -= verticalMargin; top += verticalMargin;

            double aspect = (right - left) / (top - bottom);
            if (!Double.isFinite(aspect) || aspect <= 0.01D || aspect > 100.0D) return null;
            int viewportX = 0;
            int viewportY = 0;
            int viewportWidth = framebufferWidth;
            int viewportHeight = framebufferHeight;
            double framebufferAspect = (double) framebufferWidth / framebufferHeight;
            if (aspect < framebufferAspect) {
                viewportWidth = Math.max(1, (int) Math.round(framebufferHeight * aspect));
                viewportX = (framebufferWidth - viewportWidth) / 2;
            } else if (aspect > framebufferAspect) {
                viewportHeight = Math.max(1, (int) Math.round(framebufferWidth / aspect));
                viewportY = (framebufferHeight - viewportHeight) / 2;
            }

            // A planar projective map is a homography. Keep S, T and Q homogeneous until the
            // texture lookup; dividing at vertices and then interpolating the resulting 2D UVs
            // bends the image across the ellipse, most visibly when the viewer gets close.
            double baseX = destinationX - cameraX;
            double baseY = destinationY - cameraY;
            double baseZ = destinationZ - cameraZ;
            double rightBase = baseX * rightViewX + baseZ * rightViewZ;
            double upBase = baseX * upX + baseY * upY + baseZ * upZ;
            double depthBase = baseX * forwardX + baseY * forwardY + baseZ * forwardZ;
            double rightPerX = destinationRight.x * rightViewX + destinationRight.z * rightViewZ;
            double upPerX = destinationRight.x * upX + destinationRight.y * upY + destinationRight.z * upZ;
            double depthPerX = destinationRight.x * forwardX + destinationRight.y * forwardY + destinationRight.z * forwardZ;
            double rightPerY = destinationUp.x * rightViewX + destinationUp.z * rightViewZ;
            double upPerY = destinationUp.x * upX + destinationUp.y * upY + destinationUp.z * upZ;
            double depthPerY = destinationUp.x * forwardX + destinationUp.y * forwardY + destinationUp.z * forwardZ;

            double texScaleX = viewportWidth * near / (framebufferWidth * (right - left));
            double texOffsetX = viewportX / (double) framebufferWidth
                    + viewportWidth / (2.0D * framebufferWidth)
                    * (1.0D - (right + left) / (right - left));
            double texScaleY = viewportHeight * near / (framebufferHeight * (top - bottom));
            double texOffsetY = viewportY / (double) framebufferHeight
                    + viewportHeight / (2.0D * framebufferHeight)
                    * (1.0D - (top + bottom) / (top - bottom));
            double[] textureMatrix = new double[16];
            textureMatrix[0] = texOffsetX * depthPerX + texScaleX * rightPerX;
            textureMatrix[4] = texOffsetX * depthPerY + texScaleX * rightPerY;
            textureMatrix[12] = texOffsetX * depthBase + texScaleX * rightBase;
            textureMatrix[1] = texOffsetY * depthPerX + texScaleY * upPerX;
            textureMatrix[5] = texOffsetY * depthPerY + texScaleY * upPerY;
            textureMatrix[13] = texOffsetY * depthBase + texScaleY * upBase;
            textureMatrix[3] = depthPerX;
            textureMatrix[7] = depthPerY;
            textureMatrix[15] = depthBase;

            return new PortalTextureMapping(portal, framebufferWidth, framebufferHeight,
                    viewportX, viewportY, viewportWidth, viewportHeight,
                    left, right, bottom, top, near, far, textureMatrix);
        }

        private static boolean finiteBounds(double left, double right, double bottom, double top) {
            return Double.isFinite(left) && Double.isFinite(right) && Double.isFinite(bottom) && Double.isFinite(top)
                    && right - left > 1.0E-5D && top - bottom > 1.0E-5D;
        }
    }
}
