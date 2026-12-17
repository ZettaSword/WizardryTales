package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.client.LoadingScreenRenderer;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.profiler.Profiler;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldSettings;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.border.WorldBorder;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.opengl.GL11;

import java.lang.reflect.Method;

/**
 * Replaces the dirt loading screen with an animated arcane portal.
 */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID, value = Side.CLIENT)
public class GuiDimensionTransition extends GuiDownloadTerrain {
    private static final long ARM_TIMEOUT_MS = 10000L;
    private static final long TRANSITION_TIMEOUT_MS = 30000L;
    private static volatile int pendingSourceDimension = Integer.MIN_VALUE;
    private static volatile int pendingDestinationDimension = Integer.MIN_VALUE;
    private static volatile int pendingPortalEntityId = -1;
    private static volatile long pendingTransitionId;
    private static volatile double pendingDestinationX = Double.NaN;
    private static volatile double pendingDestinationY = Double.NaN;
    private static volatile double pendingDestinationZ = Double.NaN;
    private static volatile float pendingDestinationYaw;
    private static volatile float pendingDestinationPitch;
    private static volatile long pendingUntil;
    private static volatile boolean transitionActive;
    private static volatile int transitionSourceDimension = Integer.MIN_VALUE;
    private static volatile int transitionDestinationDimension = Integer.MIN_VALUE;
    private static volatile int transitionPortalEntityId = -1;
    private static volatile long transitionId;
    private static volatile double transitionDestinationX = Double.NaN;
    private static volatile double transitionDestinationY = Double.NaN;
    private static volatile double transitionDestinationZ = Double.NaN;
    private static volatile float transitionDestinationYaw;
    private static volatile float transitionDestinationPitch;
    private static volatile long transitionDeadline;
    private static volatile boolean positionConfirmed;
    private static volatile int readyRenderFrames;
    private static volatile boolean preparedRespawnWorldReused;
    private static PortalWorldSwitch preparedSwitch;
    private static boolean skipPlayerRespawn;
    private static volatile boolean pendingPreparedRendererReady;
    private static volatile boolean transitionPreparedRendererReady;
    private static volatile boolean transitionUsedPreparedWorld;
    private static volatile long awaitingFirstDestinationFrameId;
    private static volatile int awaitingFirstDestinationFrameDimension = Integer.MIN_VALUE;
    private static volatile long portalWorldLoadScopeId;
    private static volatile int portalWorldLoadScopeDimension = Integer.MIN_VALUE;
    private final long openedAt = System.currentTimeMillis();
    private boolean fallbackToVanilla;
    private boolean fallbackPositionConfirmed;
    private int fallbackDestinationDimension = Integer.MIN_VALUE;

    public GuiDimensionTransition() {
        fallbackDestinationDimension = transitionDestinationDimension;
    }

    /** Called by the server's portal-only transition packet before its Respawn packet. */
    public static synchronized void armForPortal(int sourceDimension, int destinationDimension,
                                                 int portalEntityId, long newTransitionId,
                                                 double destinationX, double destinationY, double destinationZ,
                                                 float destinationYaw, float destinationPitch) {
        if (sourceDimension == destinationDimension || portalEntityId < 0 || newTransitionId <= 0L
                || !Double.isFinite(destinationX) || !Double.isFinite(destinationY)
                || !Double.isFinite(destinationZ) || !Float.isFinite(destinationYaw)
                || !Float.isFinite(destinationPitch)) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.world.provider.getDimension() != sourceDimension
                || mc.player == null || mc.player.world != mc.world || transitionActive) return;
        PortalFrameTraversal.confirm(portalEntityId, destinationDimension, newTransitionId);
        pendingSourceDimension = sourceDimension;
        pendingDestinationDimension = destinationDimension;
        pendingPortalEntityId = portalEntityId;
        pendingTransitionId = newTransitionId;
        pendingDestinationX = destinationX;
        pendingDestinationY = destinationY;
        pendingDestinationZ = destinationZ;
        pendingDestinationYaw = destinationYaw;
        pendingDestinationPitch = destinationPitch;
        pendingUntil = System.currentTimeMillis() + ARM_TIMEOUT_MS;
        portalWorldLoadScopeId = 0L;
        portalWorldLoadScopeDimension = Integer.MIN_VALUE;
        preparedRespawnWorldReused = false;
        preparedSwitch = null;
        skipPlayerRespawn = false;
        pendingPreparedRendererReady = false;
        transitionPreparedRendererReady = false;
        transitionUsedPreparedWorld = false;
        readyRenderFrames = 0;
    }

    /**
     * Patched into Minecraft.loadWorld: vanilla renders dirt here before
     * NetHandlerPlayClient reaches its later GuiDownloadTerrain constructor.
     */
    public static void displayLoadingStringUnlessPortalTransition(Object renderer, String message) {
        if (suppressPortalLoadBackground()) return;
        invokeLoadingScreenMethod(renderer, message,
                "displayLoadingString", "func_73719_c", "c");
    }

    /** resetProgressAndMessage itself draws the background before the next direct draw call. */
    public static void resetProgressUnlessPortalTransition(Object renderer, String message) {
        if (suppressPortalLoadBackground()) return;
        invokeLoadingScreenMethod(renderer, message,
                "resetProgressAndMessage", "func_73721_b", "b");
    }

    private static boolean suppressPortalLoadBackground() {
        Minecraft mc = Minecraft.getMinecraft();
        int currentDimension = mc.world == null ? Integer.MIN_VALUE : mc.world.provider.getDimension();
        long id = 0L;
        synchronized (GuiDimensionTransition.class) {
            long now = System.currentTimeMillis();
            if (pendingUntil > now && pendingTransitionId > 0L
                    && pendingPortalEntityId >= 0
                    && pendingSourceDimension == currentDimension
                    && pendingDestinationDimension != currentDimension) {
                id = pendingTransitionId;
            }
        }

        if (id != 0L) {
            PortalViewRenderer.preserveForDimensionTransition(id);
            return true;
        }
        return false;
    }

    private static void invokeLoadingScreenMethod(Object renderer, String message, String... names) {
        if (renderer instanceof LoadingScreenRenderer) {
            if ("resetProgressAndMessage".equals(names[0])) {
                ((LoadingScreenRenderer) renderer).resetProgressAndMessage(message);
            } else {
                ((LoadingScreenRenderer) renderer).displayLoadingString(message);
            }
            return;
        }
        // Keep the original operation intact if another coremod replaces the
        // renderer type or class mapping while leaving this call site in place.
        try {
            Method method = findLoadingScreenMethod(renderer == null ? null : renderer.getClass(), names);
            if (method != null) {
                method.invoke(renderer, message);
            } else {
                throw new NoSuchMethodException("displayLoadingString(String)");
            }
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not delegate Minecraft's original loading background call", exception);
        }
    }

    private static Method findLoadingScreenMethod(Class<?> type, String... names) {
        if (type == null) return null;
        for (String name : names) {
            try {
                Method method = type.getMethod(name, String.class);
                method.setAccessible(true);
                return method;
            } catch (ReflectiveOperationException ignored) {
                // Try the next mapping name.
            }
        }
        return null;
    }

    /** Entry hooks installed only in the portal respawn path and Minecraft world replacement. */
    public static void beginRespawnTiming() {
    }

    public static void endRespawnTiming() {
        skipPlayerRespawn = false;
    }

    public static void beginPositionSyncTiming() {
    }

    public static void endPositionSyncTiming() {
        PortalFrameTraversal.reset("authoritative position update");
        if (preparedSwitch != null && transitionActive && !positionConfirmed
                && preparedSwitch.installed(Minecraft.getMinecraft(), transitionId)) {
            preparedSwitch.confirmed(transitionDestinationX, transitionDestinationY, transitionDestinationZ);
            positionConfirmed = true;
        }
    }

    public static void beginWorldLoadTiming(Object world) {
        int dimension = world instanceof WorldClient
                ? ((WorldClient) world).provider.getDimension() : Integer.MIN_VALUE;
        Minecraft mc = Minecraft.getMinecraft();
        int sourceDimension = mc.world == null ? Integer.MIN_VALUE
                : mc.world.provider.getDimension();
        synchronized (GuiDimensionTransition.class) {
            long now = System.currentTimeMillis();
            if (world instanceof WorldClient && pendingUntil > now && pendingTransitionId > 0L
                    && pendingPortalEntityId >= 0
                    && pendingSourceDimension == sourceDimension
                    && pendingDestinationDimension == dimension
                    && pendingSourceDimension != dimension) {
                portalWorldLoadScopeId = pendingTransitionId;
                portalWorldLoadScopeDimension = dimension;
            } else {
                portalWorldLoadScopeId = 0L;
                portalWorldLoadScopeDimension = Integer.MIN_VALUE;
            }
        }
    }

    public static void endWorldLoadTiming() {
        portalWorldLoadScopeId = 0L;
        portalWorldLoadScopeDimension = Integer.MIN_VALUE;
    }

    /** Minecraft.loadWorld forces a full JVM collection; skip it only for its validated portal Respawn call. */
    public static void collectGarbageUnlessPortalTransition(Object destinationWorld) {
        Minecraft mc = Minecraft.getMinecraft();
        boolean skipCollection = false;
        long id = 0L;
        synchronized (GuiDimensionTransition.class) {
            long now = System.currentTimeMillis();
            if (destinationWorld instanceof WorldClient && mc.world == destinationWorld
                    && portalWorldLoadScopeId > 0L && portalWorldLoadScopeId == pendingTransitionId
                    && pendingUntil > now && pendingPortalEntityId >= 0
                    && portalWorldLoadScopeDimension == ((WorldClient) destinationWorld).provider.getDimension()
                    && pendingDestinationDimension == portalWorldLoadScopeDimension
                    && pendingSourceDimension != pendingDestinationDimension) {
                skipCollection = true;
                id = pendingTransitionId;
            }
        }

        if (!skipCollection) {
            System.gc();
            return;
        }
    }

    public static void beginRenderGlobalTiming(Object world) {
        int dimension = world instanceof WorldClient
                ? ((WorldClient) world).provider.getDimension() : Integer.MIN_VALUE;
    }

    public static void endRenderGlobalTiming() {
    }

    static boolean isDepartingWorld(int dimension) {
        return pendingTransitionId > 0L && pendingUntil > System.currentTimeMillis()
                && pendingPortalEntityId >= 0 && pendingSourceDimension == dimension
                && pendingDestinationDimension != dimension;
    }

    public static boolean isPortalTransitionArmed() {
        long now = System.currentTimeMillis();
        return pendingUntil > now && pendingTransitionId > 0L
                || transitionActive && transitionDeadline > now && transitionId > 0L;
    }

    /** Hooked at the WorldClient constructor site in handleRespawn. NetHandlerPlayClient
     * still stores the result and applies the server's scoreboard, dimension and game type. */
    public static Object createRespawnWorld(Object handler, Object settings, int dimension,
                                            Object difficulty, Object profiler) {
        Minecraft mc = Minecraft.getMinecraft();
        preparedSwitch = null;
        skipPlayerRespawn = false;
        preparedRespawnWorldReused = false;
        pendingPreparedRendererReady = false;
        if (mc.world != null && handler == mc.getConnection() && pendingDestinationDimension == dimension
                && isDepartingWorld(mc.world.provider.getDimension())) {
            int portalId = pendingPortalEntityId;
            BlockPos exit = new BlockPos(pendingDestinationX, pendingDestinationY, pendingDestinationZ);
            WorldClient preview = PortalClientWorldManager.findPreviewWorld(mc, dimension, portalId);
            if (PortalViewRenderer.isPreparedWorldForPromotion(preview, dimension, portalId, exit)) {
                PortalWorldSwitch candidate = PortalWorldSwitch.prepare(mc, preview, pendingTransitionId, exit);
                if (candidate != null && PortalViewRenderer.preparePreparedRendererPromotion(mc, preview, pendingTransitionId)
                        && PortalClientWorldManager.claimPreparedWorld(mc, dimension, portalId, exit) == preview) {
                    preview.getWorldInfo().setGameType(((WorldSettings) settings).getGameType());
                    preview.getWorldInfo().setTerrainType(((WorldSettings) settings).getTerrainType());
                    preview.getWorldInfo().setDifficulty((EnumDifficulty) difficulty);
                    PortalViewRenderer.markPreparedWorldPromoted(preview, dimension, portalId);
                    preparedSwitch = candidate;
                    return preview;
                }
            }
        }
        return new WorldClient((NetHandlerPlayClient) handler, (WorldSettings) settings, dimension,
                (EnumDifficulty) difficulty, (Profiler) profiler);
    }

    public static void loadRespawnWorld(Object client, Object world) {
        Minecraft mc = (Minecraft) client;
        if (preparedSwitch != null && preparedSwitch.destination == world
                && preparedSwitch.id == pendingTransitionId) {
            if (preparedSwitch.install(mc, pendingDestinationX, pendingDestinationY, pendingDestinationZ,
                    pendingDestinationYaw, pendingDestinationPitch)) {
                preparedRespawnWorldReused = true;
                pendingPreparedRendererReady = true;
                return;
            }
        }
        preparedSwitch = null;
        mc.loadWorld((WorldClient) world);
    }

    public static void displayRespawnScreen(Object client, Object screen) {
        Minecraft mc = (Minecraft) client;
        boolean accepted = screen instanceof GuiDownloadTerrain && mc.world != null
                && activatePending(mc.world.provider.getDimension());
        skipPlayerRespawn = preparedSwitch != null && preparedSwitch.installed(mc, preparedSwitch.id);
        if (!skipPlayerRespawn) mc.displayGuiScreen(accepted ? new GuiDimensionTransition() : (GuiScreen) screen);
    }

    public static void respawnPlayer(Object client, int dimension) {
        Minecraft mc = (Minecraft) client;
        boolean reuse = skipPlayerRespawn && preparedSwitch != null
                && preparedSwitch.installed(mc, preparedSwitch.id) && mc.player.dimension == dimension;
        skipPlayerRespawn = false;
        if (!reuse) mc.setDimensionAndSpawnPlayer(dimension);
    }

    /**
     * Minecraft.loadWorld normally rebuilds RenderGlobal even when a portal has already
     * rendered the exact destination WorldClient. Keep vanilla behavior unless the
     * destination has a validated, cached portal renderer ready for activation.
     */
    public static void setWorldAndLoadRenderersForPortalTransition(Object rendererObject,
                                                                     Object worldObject) {
        if (!(rendererObject instanceof RenderGlobal)) return;
        RenderGlobal renderer = (RenderGlobal) rendererObject;
        if (worldObject != null && !(worldObject instanceof WorldClient)) {
            renderer.setWorldAndLoadRenderers(null);
            return;
        }
        WorldClient world = (WorldClient) worldObject;
        if (world != null && PortalViewRenderer.activatePreparedRendererForWorld(world)) return;
        PortalViewRenderer.beforeVanillaRendererRebind(renderer);
        renderer.setWorldAndLoadRenderers(world);
    }

    private static synchronized boolean activatePending(int destinationDimension) {
        String rejection = null;
        if (pendingUntil < System.currentTimeMillis() || pendingUntil == 0L) rejection = "no fresh preparation packet";
        else if (pendingDestinationDimension != destinationDimension) rejection = "respawn dimension did not match prepared destination";
        else if (pendingSourceDimension == destinationDimension) rejection = "same-dimension transition";
        else if (pendingTransitionId <= 0L || pendingPortalEntityId < 0
                || !Double.isFinite(pendingDestinationX) || !Double.isFinite(pendingDestinationY)
                || !Double.isFinite(pendingDestinationZ)) rejection = "missing transition identity or destination";
        if (rejection != null) {
            return false;
        }
        transitionActive = true;
        transitionSourceDimension = pendingSourceDimension;
        transitionDestinationDimension = pendingDestinationDimension;
        transitionPortalEntityId = pendingPortalEntityId;
        transitionId = pendingTransitionId;
        transitionDestinationX = pendingDestinationX;
        transitionDestinationY = pendingDestinationY;
        transitionDestinationZ = pendingDestinationZ;
        transitionDestinationYaw = pendingDestinationYaw;
        transitionDestinationPitch = pendingDestinationPitch;
        transitionDeadline = System.currentTimeMillis() + TRANSITION_TIMEOUT_MS;
        positionConfirmed = false;
        transitionUsedPreparedWorld = preparedRespawnWorldReused;
        transitionPreparedRendererReady = pendingPreparedRendererReady;
        preparedRespawnWorldReused = false;
        pendingPreparedRendererReady = false;
        pendingSourceDimension = Integer.MIN_VALUE;
        pendingDestinationDimension = Integer.MIN_VALUE;
        pendingPortalEntityId = -1;
        pendingTransitionId = 0L;
        pendingDestinationX = Double.NaN;
        pendingDestinationY = Double.NaN;
        pendingDestinationZ = Double.NaN;
        pendingDestinationYaw = 0.0F;
        pendingDestinationPitch = 0.0F;
        pendingUntil = 0L;
        return true;
    }

    public static boolean shouldPreserveViewForWorldUnload(int dimension) {
        long now = System.currentTimeMillis();
        return pendingUntil > now && pendingSourceDimension == dimension
                || transitionActive && transitionDeadline > now && transitionSourceDimension == dimension;
    }

    public static boolean isTransitionActive() {
        return transitionActive && transitionDeadline > System.currentTimeMillis();
    }

    @SubscribeEvent
    public static void onGuiOpen(GuiOpenEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.getGui() instanceof GuiDownloadTerrain
                && !(event.getGui() instanceof GuiDimensionTransition)) {
            int dimension = mc.world == null ? Integer.MIN_VALUE : mc.world.provider.getDimension();
            if (activatePending(dimension)) event.setGui(new GuiDimensionTransition());
            return;
        }

        // Vanilla closes GuiDownloadTerrain on the authoritative PlayerPosLook packet.
        // Keep the portal frame over the new client world until its spawn-area chunks arrive.
        if (event.getGui() == null && isTransitionActive()
                && mc.currentScreen instanceof GuiDimensionTransition) {
            positionConfirmed = true;
            if (transitionPreparedRendererReady && mc.world instanceof WorldClient
                    && PortalViewRenderer.isPreparedRendererActive((WorldClient) mc.world)
                    && destinationPlayerChunkReady(mc, transitionDestinationDimension)) {
                // The exact destination renderer and exit chunks were visible through
                // this portal before crossing. Once the server applies the authoritative
                // position, release the input-blocking handoff immediately instead of
                // holding the player for two more world frames and another client tick.
                long completedId = transitionId;
                int source = transitionSourceDimension;
                int destination = transitionDestinationDimension;
                awaitingFirstDestinationFrameId = completedId;
                awaitingFirstDestinationFrameDimension = destination;
                // Leave the transition lifecycle armed through the first normal
                // destination render so its matching chunk packets can still be deduplicated.
            } else {
                event.setGui(mc.currentScreen);
            }
        } else if (event.getGui() == null && mc.currentScreen instanceof GuiDimensionTransition) {
            GuiDimensionTransition screen = (GuiDimensionTransition) mc.currentScreen;
            if (screen.fallbackToVanilla) {
                screen.fallbackPositionConfirmed = true;
                if (!destinationPlayerChunkReady(mc, screen.fallbackDestinationDimension)) {
                    event.setGui(screen);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onFirstDestinationFrame(RenderWorldLastEvent event) {
        if (PortalViewRenderer.isRenderingPortalView()) return;
        {
            Minecraft mc = Minecraft.getMinecraft();
            boolean readyFrame = transitionActive && positionConfirmed
                    && destinationPlayerChunkReady(mc, transitionDestinationDimension);
            synchronized (GuiDimensionTransition.class) {
                if (readyFrame) readyRenderFrames++;
                else if (transitionActive) readyRenderFrames = 0;
            }
        }
        long id = awaitingFirstDestinationFrameId;
        if (id == 0L) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null
                || mc.world.provider.getDimension() != awaitingFirstDestinationFrameDimension
                || mc.player.world != mc.world) return;
        int dimension = awaitingFirstDestinationFrameDimension;
        awaitingFirstDestinationFrameId = 0L;
        awaitingFirstDestinationFrameDimension = Integer.MIN_VALUE;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen instanceof GuiDownloadTerrain
                && !(mc.currentScreen instanceof GuiDimensionTransition) && mc.world != null
                && activatePending(mc.world.provider.getDimension())) {
            mc.displayGuiScreen(new GuiDimensionTransition());
        }
        boolean timedOut = false;
        boolean readyToComplete = false;
        boolean wasPositionConfirmed = false;
        boolean fallbackReady = false;
        synchronized (GuiDimensionTransition.class) {
            long now = System.currentTimeMillis();
            if (pendingUntil != 0L && now >= pendingUntil) {
                pendingUntil = 0L;
                pendingSourceDimension = Integer.MIN_VALUE;
                pendingDestinationDimension = Integer.MIN_VALUE;
                pendingPortalEntityId = -1;
                pendingTransitionId = 0L;
                pendingDestinationX = Double.NaN;
                pendingDestinationY = Double.NaN;
                pendingDestinationZ = Double.NaN;
                pendingDestinationYaw = 0.0F;
                pendingDestinationPitch = 0.0F;
            }
            if (!transitionActive) {
                if (mc.currentScreen instanceof GuiDimensionTransition) {
                    GuiDimensionTransition screen = (GuiDimensionTransition) mc.currentScreen;
                    fallbackReady = screen.fallbackToVanilla && screen.fallbackPositionConfirmed
                            && destinationPlayerChunkReady(mc, screen.fallbackDestinationDimension);
                }
            } else {
                if (now >= transitionDeadline) {
                    transitionActive = false;
                    timedOut = true;
                    wasPositionConfirmed = positionConfirmed;
                } else if (positionConfirmed && readyRenderFrames >= 1
                        && destinationPlayerChunkReady(mc, transitionDestinationDimension)) {
                    // This tick follows a complete destination frame; another wait
                    // tick only extends the input freeze and provides no extra safety.
                    readyToComplete = true;
                } else {
                }
            }
        }

        if (fallbackReady) {
            mc.displayGuiScreen(null);
            return;
        }

        if (timedOut) {
            finishPortalView();
            if (mc.currentScreen instanceof GuiDimensionTransition) {
                GuiDimensionTransition screen = (GuiDimensionTransition) mc.currentScreen;
                screen.fallbackToVanilla = true;
                screen.fallbackPositionConfirmed = wasPositionConfirmed;
            }
        } else if (readyToComplete) {
            awaitingFirstDestinationFrameId = transitionId;
            awaitingFirstDestinationFrameDimension = transitionDestinationDimension;
            finishPortalView();
            if (mc.currentScreen instanceof GuiDimensionTransition) mc.displayGuiScreen(null);
        }
    }

    private static boolean destinationPlayerChunkReady(Minecraft mc, int destinationDimension) {
        if (mc == null || mc.world == null || mc.player == null
                || destinationDimension == Integer.MIN_VALUE
                || mc.world.provider.getDimension() != destinationDimension
                || mc.player.dimension != destinationDimension) return false;

        BlockPos playerPos = mc.player.getPosition();
        WorldBorder border = mc.world.getWorldBorder();
        int y = Math.max(0, Math.min(mc.world.getActualHeight() - 1, playerPos.getY()));
        BlockPos sample = new BlockPos(playerPos.getX(), y, playerPos.getZ());
        if (!border.contains(sample) || !PortalClientWorldManager.hasChunk(mc.world, sample) || mc.player.world != mc.world) return false;
        // Wait until a small playable area around the authoritative exit has arrived.
        // Chunks outside the world border are intentionally ignored.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos nearby = sample.add(dx * 16, 0, dz * 16);
                if (border.contains(nearby) && !PortalClientWorldManager.hasChunk(mc.world, nearby)) return false;
            }
        }
        return PortalWorldSwitch.hasGeometry(mc.renderGlobal, mc.world, sample)
                || (!transitionUsedPreparedWorld && PortalViewRenderer.isDestinationRendererIdle(mc.world));
    }

    private static void finishPortalView() {
        int sourceDimension;
        int destinationDimension;
        synchronized (GuiDimensionTransition.class) {
            preparedSwitch = null;
            skipPlayerRespawn = false;
            sourceDimension = transitionSourceDimension;
            destinationDimension = transitionDestinationDimension;
            transitionActive = false;
            transitionSourceDimension = Integer.MIN_VALUE;
            transitionDestinationDimension = Integer.MIN_VALUE;
            transitionPortalEntityId = -1;
            transitionId = 0L;
            transitionDestinationX = Double.NaN;
            transitionDestinationY = Double.NaN;
            transitionDestinationZ = Double.NaN;
            transitionDestinationYaw = 0.0F;
            transitionDestinationPitch = 0.0F;
            transitionDeadline = 0L;
            positionConfirmed = false;
            preparedRespawnWorldReused = false;
            transitionUsedPreparedWorld = false;
            transitionPreparedRendererReady = false;
        }
        PortalViewRenderer.finishDimensionTransition(sourceDimension, destinationDimension);
    }

    /** Clears client-only handoff state on disconnect without affecting the next world join. */
    public static void resetForDisconnect() {
        PortalFrameTraversal.reset("disconnected");
        final int source;
        final int destination;
        synchronized (GuiDimensionTransition.class) {
            preparedSwitch = null;
            skipPlayerRespawn = false;
            source = transitionSourceDimension;
            destination = transitionDestinationDimension;
            pendingSourceDimension = Integer.MIN_VALUE;
            pendingDestinationDimension = Integer.MIN_VALUE;
            pendingPortalEntityId = -1;
            pendingTransitionId = 0L;
            pendingDestinationX = Double.NaN;
            pendingDestinationY = Double.NaN;
            pendingDestinationZ = Double.NaN;
            pendingDestinationYaw = 0.0F;
            pendingDestinationPitch = 0.0F;
            pendingUntil = 0L;
            transitionActive = false;
            transitionSourceDimension = Integer.MIN_VALUE;
            transitionDestinationDimension = Integer.MIN_VALUE;
            transitionPortalEntityId = -1;
            transitionId = 0L;
            transitionDestinationX = Double.NaN;
            transitionDestinationY = Double.NaN;
            transitionDestinationZ = Double.NaN;
            transitionDestinationYaw = 0.0F;
            transitionDestinationPitch = 0.0F;
            transitionDeadline = 0L;
            positionConfirmed = false;
            preparedRespawnWorldReused = false;
            pendingPreparedRendererReady = false;
            transitionPreparedRendererReady = false;
            transitionUsedPreparedWorld = false;
            awaitingFirstDestinationFrameId = 0L;
            awaitingFirstDestinationFrameDimension = Integer.MIN_VALUE;
        }
        Minecraft.getMinecraft().addScheduledTask(() ->
                PortalViewRenderer.finishDimensionTransition(source, destination));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (fallbackToVanilla) {
            super.drawScreen(mouseX, mouseY, partialTicks);
            return;
        }
        if (PortalViewRenderer.drawTransitionSnapshot(width, height)) return;

        long elapsed = System.currentTimeMillis() - openedAt;
        float phase = elapsed / 1000.0F;
        float pulse = 0.5F + 0.5F * (float) Math.sin(phase * 2.1F);

        drawGradientRect(0, 0, width, height, 0xFF030711, 0xFF11182A);
        drawStars(phase);

        int centerX = width / 2;
        int centerY = height / 2 - 18;
        GlStateManager.pushMatrix();
        GlStateManager.translate(centerX, centerY, 0.0F);
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);

        drawPortalCore(phase, pulse);
        drawPortalRing(94.0F + pulse * 5.0F, 47.0F + pulse * 3.0F, -phase * 28.0F, 96, 0.16F, 0.78F, 1.0F, 0.75F);
        drawPortalRing(75.0F, 37.0F, phase * 42.0F, 72, 0.58F, 0.35F, 1.0F, 0.65F);
        drawPortalRing(57.0F + pulse * 3.0F, 29.0F + pulse * 2.0F, -phase * 63.0F, 64, 0.28F, 0.92F, 0.98F, 0.85F);
        drawPortalRays(phase);

        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();

        String title = "Crossing dimensions";
        drawCenteredString(fontRenderer, title, centerX, centerY + 82, 0xFFE7F8FF);
        String dots = (elapsed / 450L) % 4L == 0L ? "" : new String(new char[(int) ((elapsed / 450L) % 4L)]).replace('\0', '.');
        drawCenteredString(fontRenderer, dots, centerX, centerY + 96, 0xFF8BDCF0);
    }

    private void drawStars(float phase) {
        for (int i = 0; i < 72; i++) {
            int x = Math.floorMod(i * 131 + 47, Math.max(width, 1));
            int y = Math.floorMod(i * 79 + 23, Math.max(height, 1));
            float twinkle = 0.25F + 0.75F * (float) Math.abs(Math.sin(phase * (0.6F + (i % 5) * 0.1F) + i));
            int alpha = (int) (twinkle * 150.0F);
            int color = alpha << 24 | 0x009BCFEF;
            drawRect(x, y, x + (i % 9 == 0 ? 2 : 1), y + (i % 9 == 0 ? 2 : 1), color);
        }
    }

    private static void drawPortalCore(float phase, float pulse) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        float radiusX = 46.0F + pulse * 4.0F;
        float radiusY = 23.0F + pulse * 2.0F;
        buffer.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
        buffer.pos(0.0D, 0.0D, 0.0D).color(0.35F, 0.9F, 1.0F, 0.45F).endVertex();
        for (int i = 0; i <= 64; i++) {
            double angle = i * Math.PI * 2.0D / 64.0D;
            float ripple = 1.0F + 0.06F * (float) Math.sin(angle * 5.0D + phase * 2.0F);
            buffer.pos(Math.cos(angle) * radiusX * ripple, Math.sin(angle) * radiusY * ripple, 0.0D)
                    .color(0.08F, 0.32F, 0.72F, 0.0F).endVertex();
        }
        tessellator.draw();
    }

    private static void drawPortalRing(float radiusX, float radiusY, float rotationDegrees, int segments,
                                       float red, float green, float blue, float alpha) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        double rotation = Math.toRadians(rotationDegrees);
        buffer.begin(GL11.GL_LINE_LOOP, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < segments; i++) {
            double angle = i * Math.PI * 2.0D / segments + rotation;
            float ripple = 1.0F + 0.035F * (float) Math.sin(angle * 7.0D + rotation * 2.0D);
            buffer.pos(Math.cos(angle) * radiusX * ripple, Math.sin(angle) * radiusY * ripple, 0.0D)
                    .color(red, green, blue, alpha).endVertex();
        }
        tessellator.draw();
    }

    private static void drawPortalRays(float phase) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < 32; i++) {
            double angle = i * Math.PI * 2.0D / 32.0D + phase * 0.45D;
            float inner = 51.0F + (i % 3) * 3.0F;
            float outer = 63.0F + (float) (8.0D * Math.sin(phase + i * 1.7D));
            buffer.pos(Math.cos(angle) * inner, Math.sin(angle) * inner * 0.5D, 0.0D)
                    .color(0.34F, 0.82F, 1.0F, 0.6F).endVertex();
            buffer.pos(Math.cos(angle) * outer, Math.sin(angle) * outer * 0.5D, 0.0D)
                    .color(0.55F, 0.4F, 1.0F, 0.05F).endVertex();
        }
        tessellator.draw();
    }
}
