package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.chanting.PortalTransform;
import astramusfate.wizardry_tales.entity.construct.EntityChantPortal;
import astramusfate.wizardry_tales.chanting.PortalTicketCleanup;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.SPacketChunkData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.IWorldEventListener;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/** Server-authoritative, leased and rate-limited destination chunk preparation for portal views. */
public final class PacketPortalViewChunks implements IMessage {
    // Each viewer has an independent stream. The world provider and forced chunks
    // are shared by Forge. Only the bounded endpoint itself is forced immediately.
    private static final int MAX_TICKETS_PER_VIEW = 8;
    private static final double MAX_PORTAL_REQUEST_DISTANCE_SQ = 128.0D * 128.0D;
    private static final long TRANSITION_RETENTION_MILLIS = 3000L;
    private static long nextLease;
    /** Keeps a bounded portal-view lease for each recently used endpoint. */
    private static final Map<EntityPlayerMP, LinkedHashMap<Integer, ActiveView>> ACTIVE_VIEWS = new WeakHashMap<>();
    private static final Map<EntityPlayerMP, Long> TICKET_RETRY_AFTER = new WeakHashMap<>();
    private static final Map<WorldServer, IWorldEventListener> WORLD_UPDATE_LISTENERS = new WeakHashMap<>();
    private static final Set<String> WARNED_TILE_SNAPSHOTS = new HashSet<>();
    private static final int MAX_PENDING_BLOCK_UPDATES_PER_VIEW = 2048;
    private static final int BLOCK_UPDATES_PER_TICK = 128;
    private static final int MAX_REMOTE_ENTITIES_PER_VIEW = 64;
    private static final int REMOTE_ENTITY_SYNC_INTERVAL_TICKS = 2;
    private static final int REMOTE_ENTITY_FULL_REFRESH_TICKS = 20;

    private int portalEntityId;
    private boolean release;
    private boolean keepAlive;

    public PacketPortalViewChunks() { }

    public PacketPortalViewChunks(int portalEntityId, boolean release) {
        this(portalEntityId, release, false);
    }

    public PacketPortalViewChunks(int portalEntityId, boolean release, boolean keepAlive) {
        this.portalEntityId = portalEntityId;
        this.release = release;
        this.keepAlive = keepAlive;
    }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeInt(portalEntityId);
        buffer.writeBoolean(release);
        buffer.writeBoolean(keepAlive);
    }

    @Override public void fromBytes(ByteBuf buffer) {
        portalEntityId = buffer.readInt();
        release = buffer.readBoolean();
        keepAlive = buffer.readBoolean();
    }

    public static void registerChunkLoadingCallback() {
        ForgeChunkManager.setForcedChunkLoadingCallback(WizardryTales.instance, (tickets, world) -> {
            // These are short-lived preview leases, never state that should survive a server restart.
            for (ForgeChunkManager.Ticket ticket : tickets) {
                if (ticket.getModData().getBoolean("wizardry_tales_portal_view")) {
                    PortalTicketCleanup.release(ticket, "discarding a stale portal-view ticket");
                }
            }
        });
    }

    public static final class Handler implements IMessageHandler<PacketPortalViewChunks, IMessage> {
        @Override public IMessage onMessage(PacketPortalViewChunks message, MessageContext context) {
            if (!context.side.isServer()) return null;
            EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (player.connection != context.getServerHandler() || !player.connection.netManager.isChannelOpen()
                        || player.getServer() == null || player.getServer().getPlayerList()
                        .getPlayerByUUID(player.getUniqueID()) != player) return;
                if (message.release) release(player, message.portalEntityId);
                else requestView(player, message.portalEntityId, message.keepAlive);
            });
            return null;
        }
    }

    static void tick(MinecraftServer server) {
        if (server == null) return;
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<EntityPlayerMP, LinkedHashMap<Integer, ActiveView>>> players =
                ACTIVE_VIEWS.entrySet().iterator();
        while (players.hasNext()) {
            Map.Entry<EntityPlayerMP, LinkedHashMap<Integer, ActiveView>> playerEntry = players.next();
            EntityPlayerMP player = playerEntry.getKey();
            LinkedHashMap<Integer, ActiveView> playerViews = playerEntry.getValue();
            Iterator<Map.Entry<Integer, ActiveView>> views = playerViews.entrySet().iterator();
            while (views.hasNext()) {
                ActiveView view = views.next().getValue();
                if (player == null || player.isDead || now >= view.expiresAtMillis) {
                    releaseView(views, view, player, "lease expired or player removed");
                    continue;
                }
                if (player.dimension != view.sourceDimension) {
                    // After the switch, only vanilla can update the playable world.
                    // Give its chunk watcher time to take over, without streaming into it.
                    if (!view.retainAfterDimensionChange || player.dimension != view.destinationDimension) {
                        releaseView(views, view, player, "player left the portal source dimension");
                    }
                    continue;
                }

                Entity portalEntity = view.sourceWorld.getEntityByID(view.portalEntityId);
                if (!(portalEntity instanceof EntityChantPortal)
                        || portalEntity.isDead || ((EntityChantPortal) portalEntity).isClosing()
                        || !view.portalUuid.equals(portalEntity.getUniqueID())
                        || ((EntityChantPortal) portalEntity).getDestinationDimension() != view.destinationDimension
                        || !view.exit.equals(((EntityChantPortal) portalEntity).getDestinationPosition())
                        || player.getDistanceSq(portalEntity) > MAX_PORTAL_REQUEST_DISTANCE_SQ) {
                    releaseView(views, view, player, "portal closed, unloaded or out of view range");
                    continue;
                }
                try {
                    if (view.sendRegion || ++view.environmentAge >= 20) {
                        EntityChantPortal portal = (EntityChantPortal) portalEntity;
                        boolean eligible = Tales.chanting.portalPreparedWorldSwitching
                                && portal.isEligibleForPreview(player);
                        PacketMagic.net.sendTo(new PacketPortalViewState(portal, view.destinationWorld,
                                view.lease, eligible, view.sendRegion ? view.chunks : null), player);
                        view.sendRegion = false;
                        view.environmentAge = 0;
                    }
                    streamNextChunks(player, view);
                    flushBlockUpdates(player, view);
                    syncRemoteEntities(player, view);
                } catch (RuntimeException exception) {
                    releaseView(views, view, player, "destination preparation failed");
                    WizardryTales.log.warn("Portal destination preparation failed; the portal remains usable with "
                            + "vanilla dimension loading as its fallback.", exception);
                }
            }
            if (playerViews.isEmpty()) players.remove();
        }
    }

    /** Stop only the speculative view. A rejected crossing never arms a Respawn hook. */
    public static void rejectCrossing(EntityPlayerMP player, EntityChantPortal portal) {
        Map<Integer, ActiveView> views = ACTIVE_VIEWS.get(player);
        if (views == null || player.connection == null) return;
        ActiveView view = views.get(portal.getEntityId());
        if (view == null || !portal.getUniqueID().equals(view.portalUuid)
                || view.sourceWorld != player.world || view.retainAfterDimensionChange) return;
        PacketMagic.net.sendTo(new PacketPortalViewState(portal, view.destinationWorld,
                view.lease, false, null), player);
        view.environmentAge = 0;
    }

    private static void requestView(EntityPlayerMP player, int portalEntityId, boolean keepAlive) {
        if (player == null || player.isDead || !(player.world instanceof WorldServer)) return;
        WorldServer sourceWorld = (WorldServer) player.world;
        Entity entity = sourceWorld.getEntityByID(portalEntityId);
        if (!(entity instanceof EntityChantPortal)) return;
        EntityChantPortal portal = (EntityChantPortal) entity;
        if (portal.isDead || portal.isClosing()
                || player.getDistanceSq(portal) > MAX_PORTAL_REQUEST_DISTANCE_SQ) return;

        MinecraftServer server = player.getServer();
        if (server == null) return;
        int destinationDimension = portal.getDestinationDimension();
        BlockPos destination = portal.getDestinationPosition();
        if (destination == null) return;
        // Anchor subscriptions at the actual exit, even if viewed from a distance.
        // Include the virtual camera chunk in the priority set for distant views.
        BlockPos camera = getPreviewCameraCenter(player, portal, destination);
        BlockPos previewCenter = destination;
        int centerChunkX = destination.getX() >> 4;
        int centerChunkZ = destination.getZ() >> 4;
        LinkedHashMap<Integer, ActiveView> playerViews = ACTIVE_VIEWS.computeIfAbsent(player,
                ignored -> new LinkedHashMap<>(4, 0.75F, true));
        ActiveView existing = playerViews.get(portalEntityId);
        if (existing != null && existing.matches(portal, player.dimension, destinationDimension)) {
            existing.expiresAtMillis = System.currentTimeMillis() + leaseMillis();
            existing.retainAfterDimensionChange = false;
            if (existing.covers(camera.getX() >> 4, camera.getZ() >> 4)) {
                if (!keepAlive && existing.completed
                        && System.currentTimeMillis() - existing.lastStreamRequestMillis >= 5000L) {
                    // Reliable channels normally make this unnecessary. It lets the client recover
                    // cleanly if its isolated preview world was rebuilt while the portal stayed open.
                    existing.nextChunk = 0;
                    existing.sendRegion = true;
                    existing.completed = false;
                    existing.lastStreamRequestMillis = System.currentTimeMillis();
                }
                return;
            }
        }
        if (existing != null) {
            release(player, portalEntityId);
            playerViews = ACTIVE_VIEWS.computeIfAbsent(player,
                    ignored -> new LinkedHashMap<>(4, 0.75F, true));
        }

        Long retryAfter = TICKET_RETRY_AFTER.get(player);
        if (retryAfter != null && retryAfter > System.currentTimeMillis()) return;
        TICKET_RETRY_AFTER.remove(player);

        int maxViews = Math.max(1, Tales.chanting.portalViewMaximumActivePreparations);
        if (activeViewCount() >= maxViews) {
            removeEmptyPlayerViews(player, playerViews);
            return;
        }

        int perPlayerLimit = Math.max(1, Math.min(4, Tales.chanting.portalViewMaximumRetainedLeasesPerPlayer));
        while (playerViews.size() >= perPlayerLimit) {
            ActiveView oldest = playerViews.values().iterator().next();
            release(player, oldest.portalEntityId);
            playerViews = ACTIVE_VIEWS.computeIfAbsent(player,
                    ignored -> new LinkedHashMap<>(4, 0.75F, true));
        }

        WorldServer destinationWorld = server.getWorld(destinationDimension);
        if (destinationWorld == null || destination == null || destination.getY() < 0
                || destination.getY() >= destinationWorld.getActualHeight()
                || !destinationWorld.getWorldBorder().contains(previewCenter)) return;

        int radius = Math.max(3, Math.min(6, Math.min(Tales.chanting.portalPreparedRadius,
                server.getPlayerList().getViewDistance())));
        // Keep the immediate exit even when the virtual camera lies outside
        // the square. Service the camera and its neighbours within the same cap.
        List<ChunkPos> exitChunks = buildChunkList(destinationWorld, previewCenter, radius);
        if (exitChunks.isEmpty()) return;
        Set<ChunkPos> ordered = new java.util.LinkedHashSet<>();
        ordered.add(exitChunks.get(0));
        ChunkPos cameraChunk = new ChunkPos(camera);
        if (destinationWorld.getWorldBorder().contains(camera)) ordered.add(cameraChunk);
        ordered.addAll(buildChunkList(destinationWorld, previewCenter, 1));
        ordered.addAll(buildChunkList(destinationWorld, camera, 3));
        ordered.addAll(exitChunks);
        List<ChunkPos> chunks = new ArrayList<>(ordered);
        int limit = (2 * radius + 1) * (2 * radius + 1);
        if (chunks.size() > limit) chunks.subList(limit, chunks.size()).clear();
        if (chunks.isEmpty()) return;
        List<TicketGroup> ticketGroups = acquireTickets(destinationWorld, chunks, portalEntityId, player.dimension);
        if (ticketGroups.isEmpty()) {
            TICKET_RETRY_AFTER.put(player, System.currentTimeMillis() + 15000L);
            removeEmptyPlayerViews(player, playerViews);
            return;
        }

        ActiveView created = new ActiveView(portal, player.dimension, sourceWorld,
                destinationWorld, chunks, ticketGroups, centerChunkX, centerChunkZ);
        TICKET_RETRY_AFTER.remove(player);
        created.expiresAtMillis = System.currentTimeMillis() + leaseMillis();
        created.lastStreamRequestMillis = System.currentTimeMillis();
        playerViews.put(portalEntityId, created);
        retainWorldUpdateListener(destinationWorld);
    }

    private static BlockPos getPreviewCameraCenter(EntityPlayerMP player, EntityChantPortal portal,
                                                    BlockPos destination) {
        // Request chunks around the exact virtual camera used by the portal preview
        // and the post-transfer player orientation.
        astramusfate.wizardry_tales.chanting.PortalTransform transform = portal.travelTransform();
        PortalTransform.Vector mapped = transform.mapPoint(player.posX,
                player.posY + player.getEyeHeight(), player.posZ);
        return new BlockPos(mapped.x, mapped.y, mapped.z);
    }

    private static List<ChunkPos> buildChunkList(WorldServer world, BlockPos destination, int radius) {
        int centerX = destination.getX() >> 4;
        int centerZ = destination.getZ() >> 4;
        List<ChunkPos> chunks = new ArrayList<>((radius * 2 + 1) * (radius * 2 + 1));
        for (int ring = 0; ring <= radius; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    BlockPos center = new BlockPos(((centerX + dx) << 4) + 8, destination.getY(),
                            ((centerZ + dz) << 4) + 8);
                    if (world.getWorldBorder().contains(center)) chunks.add(new ChunkPos(centerX + dx, centerZ + dz));
                }
            }
        }
        return chunks;
    }

    private static List<TicketGroup> acquireTickets(WorldServer world, List<ChunkPos> chunks,
                                                     int portalId, int sourceDimension) {
        List<TicketGroup> groups = new ArrayList<>();
        int next = 0;
        while (next < chunks.size() && groups.size() < MAX_TICKETS_PER_VIEW) {
            ForgeChunkManager.Ticket ticket = ForgeChunkManager.requestTicket(
                    WizardryTales.instance, world, ForgeChunkManager.Type.NORMAL);
            if (ticket == null) break;
            int configuredDepth = ticket.getMaxChunkListDepth();
            int capacity = configuredDepth <= 0 ? chunks.size() : configuredDepth;
            int end = Math.min(chunks.size(), next + capacity);
            List<ChunkPos> groupChunks = new ArrayList<>(chunks.subList(next, end));
            ticket.getModData().setBoolean("wizardry_tales_portal_view", true);
            ticket.getModData().setInteger("portal_entity_id", portalId);
            ticket.getModData().setInteger("source_dimension", sourceDimension);
            groups.add(new TicketGroup(ticket, groupChunks));
            next = end;
        }
        if (next < chunks.size()) {
            releaseTickets(groups);
            return Collections.emptyList();
        }
        // Pin the destination center immediately. A portal preview may be the only
        // reason a dimension is loaded; without one forced chunk, Forge can queue
        // that WorldServer for unload before streamNextChunks forces its first
        // streamed column. Subsequent chunks are still forced only as they are sent.
        if (!groups.isEmpty() && !chunks.isEmpty()) {
            TicketGroup firstGroup = groups.get(0);
            ChunkPos center = chunks.get(0);
            if (firstGroup.chunks.contains(center) && firstGroup.forced.add(center)) {
                ForgeChunkManager.forceChunk(firstGroup.ticket, center);
            }
        }
        return groups;
    }

    private static void streamNextChunks(EntityPlayerMP player, ActiveView view) {
        if (player == null || player.connection == null) return;
        if (view.completed) {
            streamPendingChunkRefresh(player, view);
            return;
        }
        int chunksPerTick = Math.max(1, Math.min(4, Tales.chanting.portalViewChunksPerTick));
        long streamStartedAtNanos = System.nanoTime();
        for (int count = 0; count < chunksPerTick && view.nextChunk < view.chunks.size(); count++) {
            ChunkPos pos = view.chunks.get(view.nextChunk);
            TicketGroup group = view.groupForChunk(view.nextChunk);
            if (group == null) {
                throw new IllegalStateException("No ticket group owns portal preview chunk index " + view.nextChunk);
            }
            net.minecraft.world.gen.ChunkProviderServer provider = view.destinationWorld.getChunkProvider();
            Chunk chunk = provider.getLoadedChunk(pos.x, pos.z);
            if (chunk == null) {
                if (view.diskLoadPending) break;
                if (provider.isChunkGeneratedAt(pos.x, pos.z) && !view.diskLoadAttempted) {
                    view.diskLoadPending = true;
                    view.diskLoadAttempted = true;
                    // Forge owns file IO and completes on its server tick. The callback
                    // never accesses a world or sends to a possibly disconnected player.
                    chunk = provider.loadChunk(pos.x, pos.z, () -> view.diskLoadPending = false);
                    if (chunk == null) break;
                } else {
                    if (count != 0) break;
                    chunk = provider.provideChunk(pos.x, pos.z);
                }
            }
            view.diskLoadAttempted = false;
            if (group.forced.add(pos)) ForgeChunkManager.forceChunk(group.ticket, pos);
            SPacketChunkData chunkPacket = new SPacketChunkData(chunk, 65535);
            PacketMagic.net.sendTo(new PacketPortalViewChunkData(view.lease, view.portalEntityId,
                    view.destinationDimension, chunkPacket), player);
            view.streamedChunkKeys.add(chunkKey(pos.x, pos.z));
            view.nextChunk++;
            if (System.nanoTime() - streamStartedAtNanos >= 4000000L) break;
        }
        if (view.nextChunk >= view.chunks.size()) {
            view.completed = true;
        }
    }

    private static void streamPendingChunkRefresh(EntityPlayerMP player, ActiveView view) {
        if (view.pendingChunkRefreshes.isEmpty()) return;
        Iterator<Long> iterator = view.pendingChunkRefreshes.iterator();
        long key = iterator.next();
        iterator.remove();
        int chunkX = (int) (key >> 32);
        int chunkZ = (int) key;
        if (!view.chunkKeys.contains(key)) return;

        // All chunks in this lease are forced. Refresh at most one chunk per server tick to
        // repair a burst-overflow without turning a large explosion into a synchronous resend.
        Chunk chunk = view.destinationWorld.getChunkFromChunkCoords(chunkX, chunkZ);
        for (Iterator<Map.Entry<Long, RemoteBlockUpdate>> updates = view.pendingBlockUpdates.entrySet().iterator();
             updates.hasNext();) {
            BlockPos pos = BlockPos.fromLong(updates.next().getKey());
            if ((pos.getX() >> 4) == chunkX && (pos.getZ() >> 4) == chunkZ) updates.remove();
        }
        PacketMagic.net.sendTo(new PacketPortalViewChunkData(view.lease, view.portalEntityId,
                view.destinationDimension, new SPacketChunkData(chunk, 65535)), player);
        view.streamedChunkKeys.add(key);
    }

    private static void syncRemoteEntities(EntityPlayerMP player, ActiveView view) {
        if (player == null || player.connection == null) return;
        long tick = view.destinationWorld.getTotalWorldTime();
        if (tick % REMOTE_ENTITY_SYNC_INTERVAL_TICKS != 0L || view.lastEntitySyncTick == tick) return;
        view.lastEntitySyncTick = tick;

        List<Entity> visible = new ArrayList<>();
        // getLoadedEntityList() is client-only in 1.12.2; the public list is available on the server.
        for (Entity entity : view.destinationWorld.loadedEntityList) {
            if (entity == null || entity.isDead || entity == player || entity instanceof EntityChantPortal
                    || !entity.isSpectatedByPlayer(player) || entity.isInvisible()
                    || entity instanceof EntityPlayer && ((EntityPlayer) entity).isSpectator()) continue;
            long key = chunkKey(MathHelper.floor(entity.posX) >> 4, MathHelper.floor(entity.posZ) >> 4);
            if (view.streamedChunkKeys.contains(key)) visible.add(entity);
        }
        final double centerX = (view.centerChunkX << 4) + 8.0D;
        final double centerY = view.exitY;
        final double centerZ = (view.centerChunkZ << 4) + 8.0D;
        Collections.sort(visible, Comparator.comparingDouble(entity ->
                entity.getDistanceSq(centerX, centerY, centerZ)));
        if (visible.size() > MAX_REMOTE_ENTITIES_PER_VIEW) {
            visible = new ArrayList<>(visible.subList(0, MAX_REMOTE_ENTITIES_PER_VIEW));
        }

        Set<Integer> visibleIds = new HashSet<>();
        for (Entity entity : visible) {
            int entityId = entity.getEntityId();
            visibleIds.add(entityId);
            EntitySyncState previous = view.entitySyncStates.get(entityId);
            boolean newEntity = previous == null;
            boolean fullRefresh = newEntity || tick - previous.lastFullRefreshTick >= REMOTE_ENTITY_FULL_REFRESH_TICKS;
            boolean moved = newEntity || previous.moved(entity);
            if (!newEntity && !fullRefresh && !moved) continue;

            NBTTagCompound data = null;
            if (fullRefresh) {
                try {
                    data = PortalEntitySnapshot.capture(entity);
                    if (data == null) continue;
                } catch (RuntimeException exception) {
                    String type = entity.getClass().getName();
                    if (WARNED_TILE_SNAPSHOTS.add("entity:" + type)) {
                        WizardryTales.log.warn("Could not capture portal-view entity data from {}.", type, exception);
                    }
                    continue;
                }
            }
            float headYaw = entity instanceof EntityLivingBase
                    ? ((EntityLivingBase) entity).rotationYawHead : entity.rotationYaw;
            PacketMagic.net.sendTo(new PacketPortalViewEntitySync(view.lease, view.portalEntityId,
                    view.destinationDimension, entityId,
                    fullRefresh ? PacketPortalViewEntitySync.SPAWN_OR_REFRESH : PacketPortalViewEntitySync.MOVE,
                    entity.posX, entity.posY, entity.posZ, entity.motionX, entity.motionY, entity.motionZ,
                    entity.rotationYaw, entity.rotationPitch, headYaw, entity.onGround, data), player);
            if (previous == null) {
                previous = new EntitySyncState();
                view.entitySyncStates.put(entityId, previous);
            }
            previous.capture(entity, tick, fullRefresh);
        }

        Iterator<Map.Entry<Integer, EntitySyncState>> tracked = view.entitySyncStates.entrySet().iterator();
        while (tracked.hasNext()) {
            int entityId = tracked.next().getKey();
            if (visibleIds.contains(entityId)) continue;
            sendRemoteEntityRemoval(player, view, entityId);
            tracked.remove();
        }
    }

    private static void sendRemoteEntityRemoval(EntityPlayerMP viewer, ActiveView view, int entityId) {
        if (viewer == null || viewer.connection == null) return;
        PacketMagic.net.sendTo(new PacketPortalViewEntitySync(view.lease, view.portalEntityId,
                view.destinationDimension, entityId, PacketPortalViewEntitySync.REMOVE,
                0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D,
                0.0F, 0.0F, 0.0F, false, null), viewer);
    }

    private static void retainWorldUpdateListener(WorldServer world) {
        if (world == null || WORLD_UPDATE_LISTENERS.containsKey(world)) return;
        IWorldEventListener listener = new PortalWorldUpdateListener();
        WORLD_UPDATE_LISTENERS.put(world, listener);
        world.addEventListener(listener);
    }

    private static void releaseWorldUpdateListenerIfUnused(WorldServer world) {
        if (world == null) return;
        for (Map<Integer, ActiveView> views : ACTIVE_VIEWS.values()) {
            for (ActiveView view : views.values()) {
                if (view.destinationWorld == world) return;
            }
        }
        IWorldEventListener listener = WORLD_UPDATE_LISTENERS.remove(world);
        if (listener != null) world.removeEventListener(listener);
    }

    private static void queueBlockUpdate(WorldServer world, BlockPos pos, IBlockState state) {
        if (world == null || pos == null || state == null) return;
        long chunkKey = chunkKey(pos.getX() >> 4, pos.getZ() >> 4);
        // Never consult block or tile data during world generation until a
        // live subscription has already received the containing column.
        boolean watched = false;
        for (Map<Integer, ActiveView> views : ACTIVE_VIEWS.values()) {
            for (ActiveView view : views.values()) {
                if (!view.retainAfterDimensionChange && view.destinationWorld == world
                        && view.streamedChunkKeys.contains(chunkKey)) {
                    watched = true;
                    break;
                }
            }
            if (watched) break;
        }
        if (!watched || !world.isBlockLoaded(pos)) return;
        NBTTagCompound tileData = null;
        net.minecraft.tileentity.TileEntity tile = world.getTileEntity(pos);
        if (tile != null) {
            try {
                tileData = tile.getUpdateTag();
            } catch (RuntimeException exception) {
                // A custom tile entity may fail to create a network snapshot. The block state
                // still synchronizes, and normal vanilla packets remain authoritative in-world.
                if (WARNED_TILE_SNAPSHOTS.add(tile.getClass().getName())) {
                    WizardryTales.log.warn("Could not capture portal-view tile data from {}.",
                            tile.getClass().getName(), exception);
                }
            }
        }
        RemoteBlockUpdate update = new RemoteBlockUpdate(Block.getStateId(state), tileData);

        for (Map.Entry<EntityPlayerMP, LinkedHashMap<Integer, ActiveView>> playerEntry : ACTIVE_VIEWS.entrySet()) {
            EntityPlayerMP player = playerEntry.getKey();
            if (player == null || player.isDead || player.connection == null) continue;
            for (ActiveView view : playerEntry.getValue().values()) {
                if (view.retainAfterDimensionChange || view.destinationWorld != world
                        || !view.streamedChunkKeys.contains(chunkKey)) continue;
                view.pendingBlockUpdates.put(pos.toLong(), update);
                if (view.pendingBlockUpdates.size() > MAX_PENDING_BLOCK_UPDATES_PER_VIEW) {
                    // Bound memory during bursts. If an update is dropped, refresh that chunk
                    // from the authoritative world once the initial stream has finished.
                    Iterator<Map.Entry<Long, RemoteBlockUpdate>> iterator =
                            view.pendingBlockUpdates.entrySet().iterator();
                    if (iterator.hasNext()) {
                        BlockPos dropped = BlockPos.fromLong(iterator.next().getKey());
                        iterator.remove();
                        view.pendingChunkRefreshes.add(chunkKey(dropped.getX() >> 4, dropped.getZ() >> 4));
                    }
                }
            }
        }
    }

    private static void flushBlockUpdates(EntityPlayerMP player, ActiveView view) {
        if (player == null || player.connection == null || view.pendingBlockUpdates.isEmpty()) return;
        Iterator<Map.Entry<Long, RemoteBlockUpdate>> iterator = view.pendingBlockUpdates.entrySet().iterator();
        int sent = 0;
        while (iterator.hasNext() && sent < BLOCK_UPDATES_PER_TICK) {
            Map.Entry<Long, RemoteBlockUpdate> entry = iterator.next();
            BlockPos pos = BlockPos.fromLong(entry.getKey());
            RemoteBlockUpdate update = entry.getValue();
            PacketMagic.net.sendTo(new PacketPortalViewBlockUpdate(view.lease, view.portalEntityId,
                    view.destinationDimension, pos, Block.getStateById(update.stateId), update.tileData), player);
            iterator.remove();
            sent++;
        }
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) ^ (chunkZ & 0xFFFFFFFFL);
    }

    private static void release(EntityPlayerMP player, int portalEntityId) {
        if (player == null) return;
        LinkedHashMap<Integer, ActiveView> views = ACTIVE_VIEWS.get(player);
        if (views == null) return;
        ActiveView active = views.remove(portalEntityId);
        if (active == null) return;
        TICKET_RETRY_AFTER.remove(player);
        if (views.isEmpty()) ACTIVE_VIEWS.remove(player);
        releaseTickets(active.ticketGroups);
        releaseWorldUpdateListenerIfUnused(active.destinationWorld);
    }

    private static void releaseView(Iterator<Map.Entry<Integer, ActiveView>> iterator,
                                    ActiveView view, EntityPlayerMP player, String reason) {
        iterator.remove();
        releaseTickets(view.ticketGroups);
        releaseWorldUpdateListenerIfUnused(view.destinationWorld);
    }

    private static void releaseTickets(List<TicketGroup> groups) {
        for (TicketGroup group : groups) {
            PortalTicketCleanup.release(group.ticket, "releasing portal-view chunks");
        }
    }

    static void playerChangedDimension(EntityPlayerMP player, int fromDimension, int toDimension) {
        if (player == null) return;
        if (fromDimension != toDimension) removePlayerFromDestinationViews(player, fromDimension);
        Map<Integer, ActiveView> views = ACTIVE_VIEWS.get(player);
        if (views == null) return;
        Iterator<Map.Entry<Integer, ActiveView>> iterator = views.entrySet().iterator();
        while (iterator.hasNext()) {
            ActiveView view = iterator.next().getValue();
            if (view.destinationDimension != player.dimension || view.retainAfterDimensionChange) {
                releaseView(iterator, view, player, "obsolete subscription after dimension change");
            } else {
                view.retainAfterDimensionChange = true;
                view.expiresAtMillis = System.currentTimeMillis() + TRANSITION_RETENTION_MILLIS;
            }
        }
        removeEmptyPlayerViews(player, views);
    }

    private static void removePlayerFromDestinationViews(EntityPlayerMP changedPlayer, int fromDimension) {
        UUID changedPlayerId = changedPlayer.getUniqueID();
        for (Map.Entry<EntityPlayerMP, LinkedHashMap<Integer, ActiveView>> viewerEntry : ACTIVE_VIEWS.entrySet()) {
            EntityPlayerMP viewer = viewerEntry.getKey();
            if (viewer == null || viewer == changedPlayer || viewer.connection == null) continue;
            for (ActiveView view : viewerEntry.getValue().values()) {
                if (view.destinationDimension != fromDimension) continue;
                Iterator<Map.Entry<Integer, EntitySyncState>> tracked = view.entitySyncStates.entrySet().iterator();
                while (tracked.hasNext()) {
                    Map.Entry<Integer, EntitySyncState> entry = tracked.next();
                    if (!changedPlayerId.equals(entry.getValue().uuid)) continue;
                    sendRemoteEntityRemoval(viewer, view, entry.getKey());
                    tracked.remove();
                }
            }
        }
    }

    static void playerDisconnected(EntityPlayerMP player) {
        if (player == null) return;
        astramusfate.wizardry_tales.chanting.PortalChunkHandoff.cancel(player);
        Map<Integer, ActiveView> views = ACTIVE_VIEWS.remove(player);
        if (views != null) for (ActiveView view : views.values()) {
            releaseTickets(view.ticketGroups);
            releaseWorldUpdateListenerIfUnused(view.destinationWorld);
        }
        TICKET_RETRY_AFTER.remove(player);
    }

    public static void serverStopping() {
        astramusfate.wizardry_tales.chanting.PortalEndpointTickets.clear();
        astramusfate.wizardry_tales.chanting.PortalChunkHandoff.clear();
        for (Map<Integer, ActiveView> views : ACTIVE_VIEWS.values()) {
            for (ActiveView view : views.values()) releaseTickets(view.ticketGroups);
        }
        ACTIVE_VIEWS.clear();
        for (Map.Entry<WorldServer, IWorldEventListener> entry : WORLD_UPDATE_LISTENERS.entrySet()) {
            entry.getKey().removeEventListener(entry.getValue());
        }
        WORLD_UPDATE_LISTENERS.clear();
        TICKET_RETRY_AFTER.clear();
        WARNED_TILE_SNAPSHOTS.clear();
    }

    private static int activeViewCount() {
        int count = 0;
        for (Map<Integer, ActiveView> views : ACTIVE_VIEWS.values()) count += views.size();
        return count;
    }

    private static void removeEmptyPlayerViews(EntityPlayerMP player, Map<Integer, ActiveView> views) {
        if (player != null && views != null && views.isEmpty()) ACTIVE_VIEWS.remove(player);
    }

    private static long leaseMillis() {
        int seconds = Math.max(5, Math.min(120, Tales.chanting.portalViewLeaseSeconds));
        return seconds * 1000L;
    }

    private static final class RemoteBlockUpdate {
        private final int stateId;
        private final NBTTagCompound tileData;

        private RemoteBlockUpdate(int stateId, NBTTagCompound tileData) {
            this.stateId = stateId;
            this.tileData = tileData == null ? null : tileData.copy();
        }
    }

    /** Captures the same server world notifications vanilla uses to send changed blocks to viewers. */
    private static final class PortalWorldUpdateListener implements IWorldEventListener {
        @Override public void notifyBlockUpdate(World world, BlockPos pos, IBlockState oldState,
                                                IBlockState newState, int flags) {
            if (world instanceof WorldServer) queueBlockUpdate((WorldServer) world, pos, newState);
        }
        @Override public void notifyLightSet(BlockPos pos) { }
        @Override public void markBlockRangeForRenderUpdate(int x1, int y1, int z1, int x2, int y2, int z2) { }
        @Override public void playSoundToAllNearExcept(EntityPlayer player, SoundEvent sound, SoundCategory category,
                                                       double x, double y, double z, float volume, float pitch) { }
        @Override public void playRecord(SoundEvent sound, BlockPos pos) { }
        @Override public void spawnParticle(int particleId, boolean ignoreRange, boolean longDistance,
                                            double x, double y, double z, double xSpeed, double ySpeed,
                                            double zSpeed, int... parameters) { }
        @Override public void spawnParticle(int particleId, boolean ignoreRange, double x, double y, double z,
                                            double xSpeed, double ySpeed, double zSpeed, int... parameters) { }
        @Override public void onEntityAdded(Entity entity) { }
        @Override public void onEntityRemoved(Entity entity) { }
        @Override public void broadcastSound(int soundId, BlockPos pos, int data) { }
        @Override public void playEvent(EntityPlayer player, int type, BlockPos pos, int data) { }
        @Override public void sendBlockBreakProgress(int breakerId, BlockPos pos, int progress) { }
    }

    private static final class ActiveView {
        private final int portalEntityId;
        private final int sourceDimension;
        private final int destinationDimension;
        private final WorldServer sourceWorld;
        private final WorldServer destinationWorld;
        private final List<ChunkPos> chunks;
        private final Set<Long> chunkKeys = new HashSet<>();
        private final Set<Long> streamedChunkKeys = new HashSet<>();
        private final List<TicketGroup> ticketGroups;
        private final LinkedHashMap<Long, RemoteBlockUpdate> pendingBlockUpdates = new LinkedHashMap<>();
        private final Set<Long> pendingChunkRefreshes = new java.util.LinkedHashSet<>();
        private final Map<Integer, EntitySyncState> entitySyncStates = new LinkedHashMap<>();
        private final int centerChunkX;
        private final int centerChunkZ;
        private final int exitY;
        private final long lease = ++nextLease;
        private final java.util.UUID portalUuid;
        private final BlockPos exit;
        private boolean sendRegion = true;
        private int environmentAge;
        private int nextChunk;
        private long expiresAtMillis;
        private long lastStreamRequestMillis;
        private boolean completed;
        private volatile boolean diskLoadPending;
        private boolean diskLoadAttempted;
        private boolean retainAfterDimensionChange;
        private long lastEntitySyncTick = Long.MIN_VALUE;

        private ActiveView(EntityChantPortal portal, int sourceDimension, WorldServer sourceWorld,
                           WorldServer destinationWorld, List<ChunkPos> chunks,
                           List<TicketGroup> ticketGroups, int centerChunkX, int centerChunkZ) {
            this.portalEntityId = portal.getEntityId();
            this.portalUuid = portal.getUniqueID();
            this.exit = portal.getDestinationPosition();
            this.sourceDimension = sourceDimension;
            this.destinationDimension = destinationWorld.provider.getDimension();
            this.sourceWorld = sourceWorld;
            this.destinationWorld = destinationWorld;
            this.chunks = chunks;
            for (ChunkPos chunk : chunks) chunkKeys.add(chunkKey(chunk.x, chunk.z));
            this.ticketGroups = ticketGroups;
            this.centerChunkX = centerChunkX;
            this.centerChunkZ = centerChunkZ;
            this.exitY = exit.getY();
        }

        private boolean matches(EntityChantPortal portal, int source, int destination) {
            return portalEntityId == portal.getEntityId() && portalUuid.equals(portal.getUniqueID())
                    && sourceDimension == source && destinationDimension == destination
                    && exit.equals(portal.getDestinationPosition());
        }

        private boolean covers(int cameraChunkX, int cameraChunkZ) {
            return chunkKeys.contains(chunkKey(cameraChunkX, cameraChunkZ));
        }

        private TicketGroup groupForChunk(int index) {
            for (TicketGroup group : ticketGroups) {
                if (group.chunks.contains(chunks.get(index))) return group;
            }
            return null;
        }
    }

    private static final class EntitySyncState {
        private UUID uuid;
        private double x;
        private double y;
        private double z;
        private float yaw;
        private float pitch;
        private float headYaw;
        private long lastFullRefreshTick = Long.MIN_VALUE;

        private boolean moved(Entity entity) {
            float currentHeadYaw = entity instanceof EntityLivingBase
                    ? ((EntityLivingBase) entity).rotationYawHead : entity.rotationYaw;
            return Math.abs(x - entity.posX) > 0.001D || Math.abs(y - entity.posY) > 0.001D
                    || Math.abs(z - entity.posZ) > 0.001D
                    || Math.abs(MathHelper.wrapDegrees(yaw - entity.rotationYaw)) > 0.25F
                    || Math.abs(MathHelper.wrapDegrees(pitch - entity.rotationPitch)) > 0.25F
                    || Math.abs(MathHelper.wrapDegrees(headYaw - currentHeadYaw)) > 0.25F;
        }

        private void capture(Entity entity, long tick, boolean fullRefresh) {
            uuid = entity.getUniqueID();
            x = entity.posX;
            y = entity.posY;
            z = entity.posZ;
            yaw = entity.rotationYaw;
            pitch = entity.rotationPitch;
            headYaw = entity instanceof EntityLivingBase
                    ? ((EntityLivingBase) entity).rotationYawHead : entity.rotationYaw;
            if (fullRefresh) lastFullRefreshTick = tick;
        }
    }

    private static final class TicketGroup {
        private final ForgeChunkManager.Ticket ticket;
        private final List<ChunkPos> chunks;
        private final Set<ChunkPos> forced = new HashSet<>();

        private TicketGroup(ForgeChunkManager.Ticket ticket, List<ChunkPos> chunks) {
            this.ticket = ticket;
            this.chunks = chunks;
        }
    }
}
