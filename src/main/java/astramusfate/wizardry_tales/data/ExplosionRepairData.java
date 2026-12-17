package astramusfate.wizardry_tales.data;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Persistent, bounded block snapshots used exclusively by the Restore chant. */
public final class ExplosionRepairData extends WorldSavedData {
    private static final String DATA_NAME = WizardryTales.MODID + "_explosion_repair_v1";
    private static final String SNAPSHOTS_TAG = "Snapshots";
    private static final String FORTIFIED_TAG = "Fortified";

    // Keep insertion order so the oldest records are discarded first at capacity.
    private final Map<Long, NBTTagCompound> snapshots = new LinkedHashMap<>();
    private final Map<Long, Long> fortified = new LinkedHashMap<>();

    public ExplosionRepairData() {
        super(DATA_NAME);
    }

    public ExplosionRepairData(String name) {
        super(name);
    }

    public static ExplosionRepairData get(World world) {
        MapStorage storage = world.getPerWorldStorage();
        ExplosionRepairData data = (ExplosionRepairData) storage.getOrLoadData(
                ExplosionRepairData.class, DATA_NAME);
        if (data == null) {
            data = new ExplosionRepairData();
            storage.setData(DATA_NAME, data);
        }
        return data;
    }

    /** Stores only the first known pre-damage block at a position. */
    public void recordBlocks(List<NBTTagCompound> entries) {
        boolean changed = false;
        for (NBTTagCompound entry : entries) {
            long position = entry.getLong("Position");
            if (!snapshots.containsKey(position)) {
                snapshots.put(position, entry.copy());
                changed = true;
            }
        }
        changed |= trimSnapshots();
        if (changed) markDirty();
    }

    private boolean trimSnapshots() {
        boolean changed = false;
        int max = Math.max(1000, Math.min(250000, Tales.chanting.restoreMaxRecordedBlocks));
        while (snapshots.size() > max) {
            Iterator<Long> oldest = snapshots.keySet().iterator();
            if (!oldest.hasNext()) break;
            oldest.next();
            oldest.remove();
            changed = true;
        }
        return changed;
    }

    public List<NBTTagCompound> getSnapshots() {
        List<NBTTagCompound> copy = new ArrayList<>(snapshots.size());
        for (NBTTagCompound entry : snapshots.values()) copy.add(entry.copy());
        return copy;
    }

    public boolean hasSnapshot(BlockPos pos, long timestamp) {
        NBTTagCompound entry = snapshots.get(pos.toLong());
        return entry != null && entry.getLong("Time") == timestamp;
    }

    public boolean hasSnapshot(BlockPos pos) {
        return snapshots.containsKey(pos.toLong());
    }

    /** Returns one defensive copy without walking the full history table. */
    public NBTTagCompound getSnapshotAt(BlockPos pos) {
        NBTTagCompound entry = pos == null ? null : snapshots.get(pos.toLong());
        return entry == null ? null : entry.copy();
    }

    public boolean hasSnapshot(BlockPos pos, NBTTagCompound expectedRecord) {
        NBTTagCompound entry = snapshots.get(pos.toLong());
        if (entry == null) return false;
        if (expectedRecord.hasKey("RecordId") && entry.hasKey("RecordId")) {
            return entry.getString("RecordId").equals(expectedRecord.getString("RecordId"));
        }
        return entry.getLong("Time") == expectedRecord.getLong("Time");
    }

    public void removeSnapshot(BlockPos pos) {
        if (snapshots.remove(pos.toLong()) != null) markDirty();
    }

    public void fortify(BlockPos pos, long expiresAt) {
        fortified.put(pos.toLong(), expiresAt);
        markDirty();
    }

    public boolean isFortified(BlockPos pos, long now) {
        Long expiresAt = fortified.get(pos.toLong());
        if (expiresAt == null) return false;
        if (now >= expiresAt) {
            fortified.remove(pos.toLong());
            markDirty();
            return false;
        }
        return true;
    }

    /** Bounded snapshot used by the server's low-frequency fortification visual effect. */
    public List<BlockPos> getFortifiedPositions(long now, int maximum) {
        List<BlockPos> positions = new ArrayList<>();
        int limit = Math.max(0, Math.min(4096, maximum));
        if (limit == 0) return positions;
        for (Map.Entry<Long, Long> entry : fortified.entrySet()) {
            if (entry.getValue() <= now) continue;
            positions.add(BlockPos.fromLong(entry.getKey()));
            if (positions.size() >= limit) break;
        }
        return positions;
    }

    public void clearFortification(BlockPos pos) {
        if (fortified.remove(pos.toLong()) != null) markDirty();
    }

    public void pruneExpiredFortifications(long now) {
        boolean changed = false;
        Iterator<Map.Entry<Long, Long>> iterator = fortified.entrySet().iterator();
        while (iterator.hasNext()) {
            if (now >= iterator.next().getValue()) {
                iterator.remove();
                changed = true;
            }
        }
        if (changed) markDirty();
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        snapshots.clear();
        fortified.clear();
        NBTTagList savedSnapshots = compound.getTagList(SNAPSHOTS_TAG, Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < savedSnapshots.tagCount(); i++) {
            NBTTagCompound entry = savedSnapshots.getCompoundTagAt(i);
            if (entry.hasKey("Position") && entry.hasKey("Time")
                    && entry.hasKey("State", Constants.NBT.TAG_COMPOUND)) {
                // Existing v1 records were explosion snapshots and did not
                // include an expected replacement state.
                if (!entry.hasKey("Cause")) entry.setString("Cause", "explosion");
                snapshots.put(entry.getLong("Position"), entry.copy());
            }
        }
        NBTTagList savedFortifications = compound.getTagList(FORTIFIED_TAG, Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < savedFortifications.tagCount(); i++) {
            NBTTagCompound entry = savedFortifications.getCompoundTagAt(i);
            fortified.put(entry.getLong("Position"), entry.getLong("Expires"));
        }
        trimSnapshots();
        // The old v1 Mobs list is intentionally ignored. Restore no longer
        // stores or revives entities; resurrection has its own saved data.
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        NBTTagList savedSnapshots = new NBTTagList();
        for (NBTTagCompound entry : snapshots.values()) savedSnapshots.appendTag(entry.copy());
        compound.setTag(SNAPSHOTS_TAG, savedSnapshots);

        NBTTagList savedFortifications = new NBTTagList();
        for (Map.Entry<Long, Long> entry : fortified.entrySet()) {
            NBTTagCompound record = new NBTTagCompound();
            record.setLong("Position", entry.getKey());
            record.setLong("Expires", entry.getValue());
            savedFortifications.appendTag(record);
        }
        compound.setTag(FORTIFIED_TAG, savedFortifications);
        return compound;
    }
}
