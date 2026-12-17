package astramusfate.wizardry_tales.data;

import astramusfate.wizardry_tales.WizardryTales;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/** Persistent, per-dimension records for non-invasive magical frost coatings. */
public final class FrostCoatingData extends WorldSavedData {
    private static final String DATA_NAME = WizardryTales.MODID + "_frost_coating_v1";
    private static final String RECORDS_TAG = "Coatings";

    private final Map<Long, Record> records = new LinkedHashMap<>();
    private final Map<Long, Set<Long>> positionsByChunk = new HashMap<>();
    private final PriorityQueue<Expiry> expirations = new PriorityQueue<>(Comparator.comparingLong(e -> e.at));

    public FrostCoatingData() { super(DATA_NAME); }
    public FrostCoatingData(String name) { super(name); }

    public static FrostCoatingData get(World world) {
        MapStorage storage = world.getPerWorldStorage();
        FrostCoatingData data = (FrostCoatingData) storage.getOrLoadData(FrostCoatingData.class, DATA_NAME);
        if (data == null) {
            data = new FrostCoatingData();
            storage.setData(DATA_NAME, data);
        }
        return data;
    }

    public Record get(BlockPos pos) {
        return pos == null ? null : records.get(pos.toLong());
    }

    public int size() { return records.size(); }

    /** Refreshes duration and retains the strongest potency without stacking coatings. */
    public Record put(BlockPos pos, String blockId, float potency, long appliedAt, long expiresAt,
                      int dimension, boolean effects, int maximum) {
        long key = pos.toLong();
        Record old = records.get(key);
        if (old == null && records.size() >= maximum) return null;
        float resolvedPotency = old == null ? potency : Math.max(old.potency, potency);
        Record updated = new Record(blockId, resolvedPotency, appliedAt, expiresAt, dimension, effects);
        records.put(key, updated);
        positionsByChunk.computeIfAbsent(chunkKey(pos), ignored -> new LinkedHashSet<Long>()).add(key);
        expirations.add(new Expiry(key, expiresAt));
        if (expirations.size() > records.size() * 2 + 1024) rebuildExpirations();
        markDirty();
        return updated;
    }

    private void rebuildExpirations() {
        expirations.clear();
        for (Map.Entry<Long, Record> entry : records.entrySet()) {
            expirations.add(new Expiry(entry.getKey(), entry.getValue().expiresAt));
        }
    }

    public boolean remove(BlockPos pos) {
        if (pos == null) return false;
        long key = pos.toLong();
        if (records.remove(key) == null) return false;
        long chunk = chunkKey(pos);
        Set<Long> keys = positionsByChunk.get(chunk);
        if (keys != null) {
            keys.remove(key);
            if (keys.isEmpty()) positionsByChunk.remove(chunk);
        }
        markDirty();
        return true;
    }

    public List<Map.Entry<BlockPos, Record>> getChunkRecords(int chunkX, int chunkZ) {
        Set<Long> keys = positionsByChunk.get(chunkKey(chunkX, chunkZ));
        List<Map.Entry<BlockPos, Record>> result = new ArrayList<>();
        if (keys == null) return result;
        for (Long key : new ArrayList<>(keys)) {
            Record record = records.get(key);
            if (record != null) result.add(new java.util.AbstractMap.SimpleImmutableEntry<>(BlockPos.fromLong(key), record));
        }
        return result;
    }

    public List<BlockPos> expire(long now, int maximumProcessed) {
        List<BlockPos> removed = new ArrayList<>();
        int processed = 0;
        while (processed < maximumProcessed && !expirations.isEmpty() && expirations.peek().at <= now) {
            Expiry expiry = expirations.poll();
            processed++;
            Record record = records.get(expiry.position);
            if (record != null && record.expiresAt == expiry.at) {
                BlockPos pos = BlockPos.fromLong(expiry.position);
                remove(pos);
                removed.add(pos);
            }
        }
        return removed;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        records.clear();
        positionsByChunk.clear();
        expirations.clear();
        NBTTagList saved = compound.getTagList(RECORDS_TAG, Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < saved.tagCount(); i++) {
            NBTTagCompound entry = saved.getCompoundTagAt(i);
            String blockId = entry.getString("Block");
            if (!entry.hasKey("Position") || blockId.isEmpty()
                    || !entry.hasKey("Potency") || !entry.hasKey("Expires")) continue;
            ResourceLocation id;
            try {
                id = new ResourceLocation(blockId);
            } catch (RuntimeException malformedId) {
                continue;
            }
            if (!net.minecraft.block.Block.REGISTRY.containsKey(id)) continue;
            long key = entry.getLong("Position");
            Record record = new Record(id.toString(), Math.max(1.0F, entry.getFloat("Potency")),
                    entry.getLong("Applied"), entry.getLong("Expires"), entry.getInteger("Dimension"),
                    !entry.hasKey("Effects") || entry.getBoolean("Effects"));
            records.put(key, record);
            BlockPos pos = BlockPos.fromLong(key);
            positionsByChunk.computeIfAbsent(chunkKey(pos), ignored -> new LinkedHashSet<Long>()).add(key);
            expirations.add(new Expiry(key, record.expiresAt));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        NBTTagList saved = new NBTTagList();
        for (Map.Entry<Long, Record> entry : records.entrySet()) {
            Record record = entry.getValue();
            NBTTagCompound tag = new NBTTagCompound();
            tag.setLong("Position", entry.getKey());
            tag.setString("Block", record.blockId);
            tag.setFloat("Potency", record.potency);
            tag.setLong("Applied", record.appliedAt);
            tag.setLong("Expires", record.expiresAt);
            tag.setInteger("Dimension", record.dimension);
            tag.setBoolean("Effects", record.effects);
            saved.appendTag(tag);
        }
        compound.setTag(RECORDS_TAG, saved);
        return compound;
    }

    private static long chunkKey(BlockPos pos) { return chunkKey(pos.getX() >> 4, pos.getZ() >> 4); }
    private static long chunkKey(int x, int z) { return ((long) x << 32) ^ (z & 0xffffffffL); }

    public static final class Record {
        public final String blockId;
        public final float potency;
        public final long appliedAt;
        public final long expiresAt;
        public final int dimension;
        public final boolean effects;

        public Record(String blockId, float potency, long appliedAt, long expiresAt, int dimension, boolean effects) {
            this.blockId = blockId;
            this.potency = potency;
            this.appliedAt = appliedAt;
            this.expiresAt = expiresAt;
            this.dimension = dimension;
            this.effects = effects;
        }
    }

    private static final class Expiry {
        final long position;
        final long at;
        Expiry(long position, long at) { this.position = position; this.at = at; }
    }
}
