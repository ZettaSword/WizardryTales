package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketFrostBlockStateSyncRequest;
import astramusfate.wizardry_tales.data.packets.PacketFrostBlockStateSync;
import astramusfate.wizardry_tales.data.packets.PacketFrostCoating;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Client cache for independent frost overlays and their mining-speed modifier. */
public final class FrostCoatingClientHandler {
    private static final Map<Integer, Map<Long, LinkedHashMap<Long, PacketFrostCoating.Entry>>> CHUNKS = new HashMap<>();
    /** Expected current block IDs for mismatched positions, grouped by chunk. */
    private static final Map<Integer, Map<Long, LinkedHashMap<Long, String>>> RESYNC_PENDING = new HashMap<>();
    /** Last request tick per position, so one bad block cannot throttle its neighbors. */
    private static final Map<Integer, Map<Long, Map<Long, Long>>> RESYNC_REQUESTED = new HashMap<>();

    public static void receive(PacketFrostCoating packet) {
        Minecraft mc = Minecraft.getMinecraft();
        World world = mc.world;
        if (world == null || world.provider.getDimension() != packet.getDimension()) return;
        long chunkKey = chunkKey(packet.getChunkX(), packet.getChunkZ());
        Map<Long, LinkedHashMap<Long, PacketFrostCoating.Entry>> byChunk = CHUNKS.computeIfAbsent(
                packet.getDimension(), ignored -> new HashMap<Long, LinkedHashMap<Long, PacketFrostCoating.Entry>>());
        LinkedHashMap<Long, PacketFrostCoating.Entry> entries = byChunk.computeIfAbsent(chunkKey,
                ignored -> new LinkedHashMap<Long, PacketFrostCoating.Entry>());
        if (packet.replacesChunk()) {
            for (PacketFrostCoating.Entry old : entries.values()) {
                clearResyncRequest(packet.getDimension(), old.position);
                FrostCoatingRenderer.invalidate(packet.getDimension(), old.position);
            }
            entries.clear();
        }
        for (PacketFrostCoating.Entry entry : packet.getEntries()) {
            IBlockState stateAtPacket = world.getBlockState(entry.position);
            if (entry.removed) {
                entries.remove(entry.position.toLong());
                FrostCoatingRenderer.invalidate(packet.getDimension(), entry.position);
                if (!entry.blockId.isEmpty() && !matches(stateAtPacket, entry.blockId)) {
                    requestBlockResync(packet.getDimension(), entry.position, entry.blockId);
                } else {
                    clearResyncRequest(packet.getDimension(), entry.position);
                }
            } else {
                entries.put(entry.position.toLong(), entry);
                FrostCoatingRenderer.invalidate(packet.getDimension(), entry.position);
                if (!matches(stateAtPacket, entry)) {
                    requestBlockResync(packet.getDimension(), entry.position, entry.blockId);
                }
            }
        }
        if (entries.isEmpty()) byChunk.remove(chunkKey);
        if (byChunk.isEmpty()) CHUNKS.remove(packet.getDimension());
    }

    /** Applies a validated server block state to the client cache on its main thread. */
    public static void synchronizeBlockState(PacketFrostBlockStateSync packet) {
        Minecraft mc = Minecraft.getMinecraft();
        World world = mc.world;
        if (world == null || packet == null || world.provider.getDimension() != packet.getDimension()) return;
        BlockPos pos = packet.getPosition();
        if (!world.isBlockLoaded(pos)) return;
        IBlockState authoritative = packet.getState();
        ResourceLocation id = authoritative == null ? null : authoritative.getBlock().getRegistryName();
        if (id == null || !id.toString().equals(packet.getBlockId())) return;
        IBlockState before = world.getBlockState(pos);
        if (!before.equals(authoritative)) {
            world.setBlockState(pos, authoritative, 2);
            world.markBlockRangeForRenderUpdate(pos, pos);
        }
        IBlockState after = world.getBlockState(pos);
        if (matches(after, packet.getBlockId())) clearResyncRequest(packet.getDimension(), pos);
    }

    @SubscribeEvent public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        verifyResynchronizedBlocks(mc);
    }

    private static void verifyResynchronizedBlocks(Minecraft mc) {
        if (mc.world == null) return;
        int dimension = mc.world.provider.getDimension();
        Map<Long, LinkedHashMap<Long, String>> pendingChunks = RESYNC_PENDING.get(dimension);
        if (pendingChunks == null || pendingChunks.isEmpty()) return;
        Map<Long, Map<Long, Long>> requestedChunks = RESYNC_REQUESTED.computeIfAbsent(dimension,
                ignored -> new HashMap<Long, Map<Long, Long>>());
        Iterator<Map.Entry<Long, LinkedHashMap<Long, String>>> chunks = pendingChunks.entrySet().iterator();
        int scanBudget = 512;
        int requestBudget = 64;
        long now = mc.world.getTotalWorldTime();
        while (chunks.hasNext() && scanBudget > 0) {
            Map.Entry<Long, LinkedHashMap<Long, String>> chunkEntry = chunks.next();
            long chunkKey = chunkEntry.getKey();
            LinkedHashMap<Long, String> positions = chunkEntry.getValue();
            Map<Long, Long> requestedPositions = requestedChunks.computeIfAbsent(chunkKey,
                    ignored -> new HashMap<Long, Long>());
            Iterator<Map.Entry<Long, String>> positionsIterator = positions.entrySet().iterator();
            while (positionsIterator.hasNext() && scanBudget-- > 0) {
                Map.Entry<Long, String> expected = positionsIterator.next();
                BlockPos pos = BlockPos.fromLong(expected.getKey());
                // A nearby frost packet can arrive before the vanilla chunk. Keep
                // the correction pending and wait for that chunk to become available.
                if (!mc.world.isBlockLoaded(pos)) continue;
                IBlockState state = mc.world.getBlockState(pos);
                if (matches(state, expected.getValue())) {
                    positionsIterator.remove();
                    requestedPositions.remove(expected.getKey());
                } else if (requestBudget > 0) {
                    Long lastRequest = requestedPositions.get(expected.getKey());
                    if (lastRequest == null || now - lastRequest >= 20L) {
                        requestedPositions.put(expected.getKey(), now);
                        requestBudget--;
                        PacketMagic.net.sendToServer(new PacketFrostBlockStateSyncRequest(
                                dimension, pos, expected.getValue()));
                    }
                }
            }
            if (positions.isEmpty()) {
                chunks.remove();
                requestedChunks.remove(chunkKey);
            } else if (requestedPositions.isEmpty()) {
                requestedChunks.remove(chunkKey);
            }
        }
        if (pendingChunks.isEmpty()) RESYNC_PENDING.remove(dimension);
        if (requestedChunks.isEmpty()) RESYNC_REQUESTED.remove(dimension);
    }

    @SubscribeEvent public void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Minecraft mc = Minecraft.getMinecraft();
        World world = event.getEntityPlayer().world;
        if (!world.isRemote || mc.player == null) return;
        PacketFrostCoating.Entry record = find(world.provider.getDimension(), event.getPos());
        if (record == null || record.removed || record.expiresAt <= world.getTotalWorldTime()) return;
        IBlockState state = world.getBlockState(event.getPos());
        if (!matches(state, record)) {
            requestBlockResync(world.provider.getDimension(), event.getPos(), record.blockId);
            return;
        }
        clearResyncRequest(world.provider.getDimension(), event.getPos());
        float hardness = state.getBlock().getBlockHardness(state, world, event.getPos());
        if (hardness <= 0.0F || record.hardnessReduction <= 0.0F) return;
        event.setNewSpeed((float) (event.getNewSpeed() / Math.max(0.1D, 1.0D - record.hardnessReduction)));
    }

    @SubscribeEvent public void render(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        World world = mc.world;
        if (world == null || mc.getRenderViewEntity() == null) return;
        Map<Long, LinkedHashMap<Long, PacketFrostCoating.Entry>> byChunk = CHUNKS.get(world.provider.getDimension());
        if (byChunk == null || byChunk.isEmpty()) return;

        double partialTicks = event.getPartialTicks();
        double camX = mc.getRenderViewEntity().lastTickPosX
                + (mc.getRenderViewEntity().posX - mc.getRenderViewEntity().lastTickPosX) * partialTicks;
        double camY = mc.getRenderViewEntity().lastTickPosY
                + (mc.getRenderViewEntity().posY - mc.getRenderViewEntity().lastTickPosY) * partialTicks;
        double camZ = mc.getRenderViewEntity().lastTickPosZ
                + (mc.getRenderViewEntity().posZ - mc.getRenderViewEntity().lastTickPosZ) * partialTicks;
        double maxDistance = Math.max(16.0D, Tales.chanting.frostRenderingDistance);
        double maxDistanceSq = maxDistance * maxDistance;
        Frustum frustum = new Frustum();
        frustum.setPosition(camX, camY, camZ);
        int renderBudget = Math.max(64, Tales.chanting.frostRenderingBudget);
        List<PacketFrostCoating.Entry> visible = new ArrayList<>();
        int minChunkX = (int) Math.floor((camX - maxDistance) / 16.0D);
        int maxChunkX = (int) Math.floor((camX + maxDistance) / 16.0D);
        int minChunkZ = (int) Math.floor((camZ - maxDistance) / 16.0D);
        int maxChunkZ = (int) Math.floor((camZ + maxDistance) / 16.0D);
        for (int cx = minChunkX; cx <= maxChunkX && visible.size() < renderBudget; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ && visible.size() < renderBudget; cz++) {
                long key = chunkKey(cx, cz);
                LinkedHashMap<Long, PacketFrostCoating.Entry> entries = byChunk.get(key);
                if (entries == null) continue;
                Iterator<Map.Entry<Long, PacketFrostCoating.Entry>> iterator = entries.entrySet().iterator();
                while (iterator.hasNext() && visible.size() < renderBudget) {
                    PacketFrostCoating.Entry entry = iterator.next().getValue();
                    if (entry.expiresAt <= world.getTotalWorldTime()) {
                        iterator.remove();
                        FrostCoatingRenderer.invalidate(world.provider.getDimension(), entry.position);
                        continue;
                    }
                    BlockPos pos = entry.position;
                    if (!world.isBlockLoaded(pos)) continue;
                    IBlockState state = world.getBlockState(pos);
                    if (!matches(state, entry)) {
                        requestBlockResync(world.provider.getDimension(), pos, entry.blockId);
                        continue;
                    }
                    clearResyncRequest(world.provider.getDimension(), pos);
                    double dx = pos.getX() + 0.5D - camX;
                    double dy = pos.getY() + 0.5D - camY;
                    double dz = pos.getZ() + 0.5D - camZ;
                    if (dx * dx + dy * dy + dz * dz > maxDistanceSq) continue;
                    AxisAlignedBB box = new AxisAlignedBB(pos.getX(), pos.getY(), pos.getZ(),
                            pos.getX() + 1.0D, pos.getY() + 1.0D, pos.getZ() + 1.0D);
                    if (!frustum.isBoundingBoxInFrustum(box)) continue;
                    visible.add(entry);
                }
                if (entries.isEmpty()) byChunk.remove(key);
            }
        }
        if (visible.isEmpty()) return;
        FrostCoatingRenderer.render(world, visible, camX, camY, camZ, partialTicks);
    }

    @SubscribeEvent public void onChunkUnload(ChunkEvent.Unload event) {
        World world = event.getWorld();
        if (world == null || !world.isRemote) return;
        int dimension = world.provider.getDimension();
        long key = chunkKey(event.getChunk().x, event.getChunk().z);
        Map<Long, LinkedHashMap<Long, PacketFrostCoating.Entry>> byChunk = CHUNKS.get(dimension);
        if (byChunk != null) {
            LinkedHashMap<Long, PacketFrostCoating.Entry> removed = byChunk.remove(key);
            if (removed != null) for (PacketFrostCoating.Entry entry : removed.values()) FrostCoatingRenderer.invalidate(dimension, entry.position);
            clearChunkResyncRequests(dimension, event.getChunk().x, event.getChunk().z);
            if (byChunk.isEmpty()) CHUNKS.remove(dimension);
        }
    }

    @SubscribeEvent public void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld() == null || !event.getWorld().isRemote) return;
        int dimension = event.getWorld().provider.getDimension();
        CHUNKS.remove(dimension);
        RESYNC_PENDING.remove(dimension);
        RESYNC_REQUESTED.remove(dimension);
        FrostCoatingRenderer.clearDimension(dimension);
    }

    private static boolean matches(IBlockState state, PacketFrostCoating.Entry record) {
        return record != null && matches(state, record.blockId);
    }

    private static boolean matches(IBlockState state, String expectedBlockId) {
        ResourceLocation id = state.getBlock().getRegistryName();
        return id != null && expectedBlockId != null && id.toString().equals(expectedBlockId);
    }

    private static PacketFrostCoating.Entry find(int dimension, BlockPos pos) {
        Map<Long, LinkedHashMap<Long, PacketFrostCoating.Entry>> byChunk = CHUNKS.get(dimension);
        if (byChunk == null) return null;
        LinkedHashMap<Long, PacketFrostCoating.Entry> entries = byChunk.get(chunkKey(pos.getX() >> 4, pos.getZ() >> 4));
        return entries == null ? null : entries.get(pos.toLong());
    }

    public static boolean isCoated(World world, BlockPos pos) {
        if (world == null || !world.isRemote || pos == null || !world.isBlockLoaded(pos)) return false;
        PacketFrostCoating.Entry entry = find(world.provider.getDimension(), pos);
        return entry != null && !entry.removed && entry.expiresAt > world.getTotalWorldTime()
                && matches(world.getBlockState(pos), entry);
    }

    private static void requestBlockResync(int dimension, BlockPos pos, String expectedBlockId) {
        if (pos == null || expectedBlockId == null || expectedBlockId.isEmpty()) return;
        long chunk = chunkKey(pos.getX() >> 4, pos.getZ() >> 4);
        RESYNC_PENDING.computeIfAbsent(dimension, ignored -> new HashMap<Long, LinkedHashMap<Long, String>>())
                .computeIfAbsent(chunk, ignored -> new LinkedHashMap<Long, String>())
                .put(pos.toLong(), expectedBlockId);
    }

    private static void clearResyncRequest(int dimension, BlockPos pos) {
        if (pos == null) return;
        long chunk = chunkKey(pos.getX() >> 4, pos.getZ() >> 4);
        Map<Long, LinkedHashMap<Long, String>> pending = RESYNC_PENDING.get(dimension);
        if (pending != null) {
            LinkedHashMap<Long, String> positions = pending.get(chunk);
            if (positions != null) {
                positions.remove(pos.toLong());
                if (positions.isEmpty()) {
                    pending.remove(chunk);
                    Map<Long, Map<Long, Long>> requested = RESYNC_REQUESTED.get(dimension);
                    if (requested != null) requested.remove(chunk);
                }
            }
            if (pending.isEmpty()) RESYNC_PENDING.remove(dimension);
        }
        Map<Long, Map<Long, Long>> requested = RESYNC_REQUESTED.get(dimension);
        if (requested != null) {
            Map<Long, Long> positions = requested.get(chunk);
            if (positions != null) {
                positions.remove(pos.toLong());
                if (positions.isEmpty()) requested.remove(chunk);
            }
            if (requested.isEmpty()) RESYNC_REQUESTED.remove(dimension);
        }
    }

    private static void clearChunkResyncRequests(int dimension, int chunkX, int chunkZ) {
        long key = chunkKey(chunkX, chunkZ);
        Map<Long, LinkedHashMap<Long, String>> pending = RESYNC_PENDING.get(dimension);
        if (pending != null) {
            pending.remove(key);
            if (pending.isEmpty()) RESYNC_PENDING.remove(dimension);
        }
        Map<Long, Map<Long, Long>> requested = RESYNC_REQUESTED.get(dimension);
        if (requested != null) {
            requested.remove(key);
            if (requested.isEmpty()) RESYNC_REQUESTED.remove(dimension);
        }
    }

    private static long chunkKey(int x, int z) { return ((long) x << 32) ^ (z & 0xffffffffL); }
}
