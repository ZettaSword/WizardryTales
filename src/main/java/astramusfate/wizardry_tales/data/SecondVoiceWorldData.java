package astramusfate.wizardry_tales.data;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

import java.util.ArrayList;
import java.util.AbstractMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** World-persistent positions created by optional enhanced Ignite and Freeze chants. */
public class SecondVoiceWorldData extends WorldSavedData {
    // Keep this save key stable so existing worlds retain their Second Voice block effects.
    private static final String DATA_NAME = "wizardry_tales_konras_chant_world_v1";

    private final Set<BlockPos> persistentFire = new HashSet<>();
    private final Map<BlockPos, Integer> frozenBlocks = new HashMap<>();
    private final Map<BlockPos, Long> themedLights = new HashMap<>();
    // Cached iteration order lets the world tick process a bounded slice without copying
    // every tracked position on every tick.
    private List<BlockPos> fireTickSnapshot;
    private List<Map.Entry<BlockPos, Integer>> frozenTickSnapshot;
    private List<Map.Entry<BlockPos, Long>> lightTickSnapshot;
    private int fireTickCursor;
    private int frozenTickCursor;
    private int lightTickCursor;

    public SecondVoiceWorldData() {
        super(DATA_NAME);
    }

    public SecondVoiceWorldData(String name) {
        super(name);
    }

    public static SecondVoiceWorldData get(World world) {
        if (!(world instanceof WorldServer)) return null;
        MapStorage storage = ((WorldServer) world).getPerWorldStorage();
        SecondVoiceWorldData data = (SecondVoiceWorldData) storage.getOrLoadData(
                SecondVoiceWorldData.class, DATA_NAME);
        if (data == null) {
            data = new SecondVoiceWorldData();
            storage.setData(DATA_NAME, data);
        }
        return data;
    }

    public void addPersistentFire(BlockPos pos) {
        BlockPos key = pos.toImmutable();
        if (persistentFire.add(key)) {
            if (fireTickSnapshot != null) fireTickSnapshot.add(key);
            markDirty();
        }
    }

    public void addFrozenBlock(BlockPos pos, int stateId) {
        BlockPos key = pos.toImmutable();
        Integer previous = frozenBlocks.put(key, stateId);
        if (previous == null || previous != stateId) {
            updateSnapshot(frozenTickSnapshot, key, stateId);
            markDirty();
        }
    }

    public void addThemedLight(BlockPos pos, long expiresAt) {
        BlockPos key = pos.toImmutable();
        Long previous = themedLights.put(key, expiresAt);
        if (previous == null || previous != expiresAt) {
            updateSnapshot(lightTickSnapshot, key, expiresAt);
            markDirty();
        }
    }

    public boolean isPersistentFire(BlockPos pos) {
        return persistentFire.contains(pos);
    }

    public boolean isFrozenBlock(BlockPos pos) {
        return frozenBlocks.containsKey(pos);
    }

    public boolean removePersistentFire(BlockPos pos) {
        boolean removed = persistentFire.remove(pos);
        if (removed) {
            removeSnapshotPosition(fireTickSnapshot, pos, true);
            markDirty();
        }
        return removed;
    }

    public void removeBlockRules(BlockPos pos) {
        boolean changed = persistentFire.remove(pos);
        changed |= frozenBlocks.remove(pos) != null;
        if (changed) {
            removeSnapshotPosition(fireTickSnapshot, pos, true);
            removeSnapshotEntry(frozenTickSnapshot, pos, true);
            markDirty();
        }
    }

    public void removeFrozenBlock(BlockPos pos) {
        if (frozenBlocks.remove(pos) != null) {
            removeSnapshotEntry(frozenTickSnapshot, pos, true);
            markDirty();
        }
    }

    public void removeThemedLight(BlockPos pos) {
        if (themedLights.remove(pos) != null) {
            removeSnapshotEntry(lightTickSnapshot, pos, false);
            markDirty();
        }
    }

    public List<BlockPos> getPersistentFirePositions() {
        return new ArrayList<>(persistentFire);
    }

    public Map<BlockPos, Integer> getFrozenBlocks() {
        return new HashMap<>(frozenBlocks);
    }

    public Map<BlockPos, Long> getThemedLights() {
        return new HashMap<>(themedLights);
    }

    public List<BlockPos> nextPersistentFireBatch(int maximum) {
        if (fireTickSnapshot == null) fireTickSnapshot = new ArrayList<>(persistentFire);
        Batch<BlockPos> batch = nextBatch(fireTickSnapshot, fireTickCursor, maximum);
        fireTickCursor = batch.nextCursor;
        return batch.values;
    }

    public List<Map.Entry<BlockPos, Integer>> nextFrozenBlockBatch(int maximum) {
        if (frozenTickSnapshot == null) frozenTickSnapshot = snapshotEntries(frozenBlocks);
        Batch<Map.Entry<BlockPos, Integer>> batch = nextBatch(frozenTickSnapshot, frozenTickCursor, maximum);
        frozenTickCursor = batch.nextCursor;
        return batch.values;
    }

    public List<Map.Entry<BlockPos, Long>> nextThemedLightBatch(int maximum) {
        if (lightTickSnapshot == null) lightTickSnapshot = snapshotEntries(themedLights);
        Batch<Map.Entry<BlockPos, Long>> batch = nextBatch(lightTickSnapshot, lightTickCursor, maximum);
        lightTickCursor = batch.nextCursor;
        return batch.values;
    }

    private static <V> List<Map.Entry<BlockPos, V>> snapshotEntries(Map<BlockPos, V> source) {
        List<Map.Entry<BlockPos, V>> result = new ArrayList<>(source.size());
        for (Map.Entry<BlockPos, V> entry : source.entrySet()) {
            result.add(new AbstractMap.SimpleImmutableEntry<>(entry.getKey(), entry.getValue()));
        }
        return result;
    }

    private static <T> Batch<T> nextBatch(List<T> snapshot, int cursor, int maximum) {
        if (snapshot.isEmpty() || maximum <= 0) return new Batch<>(new ArrayList<T>(0), 0);
        int count = Math.min(maximum, snapshot.size());
        List<T> values = new ArrayList<>(count);
        int index = cursor % snapshot.size();
        for (int i = 0; i < count; i++) {
            values.add(snapshot.get(index));
            index++;
            if (index == snapshot.size()) index = 0;
        }
        return new Batch<>(values, index);
    }

    private static <V> void updateSnapshot(List<Map.Entry<BlockPos, V>> snapshot, BlockPos pos, V value) {
        if (snapshot == null) return;
        for (int i = 0; i < snapshot.size(); i++) {
            if (snapshot.get(i).getKey().equals(pos)) {
                snapshot.set(i, new AbstractMap.SimpleImmutableEntry<>(pos, value));
                return;
            }
        }
        snapshot.add(new AbstractMap.SimpleImmutableEntry<>(pos, value));
    }

    private void removeSnapshotPosition(List<BlockPos> snapshot, BlockPos pos, boolean fire) {
        if (snapshot == null) return;
        for (int i = 0; i < snapshot.size(); i++) {
            if (snapshot.get(i).equals(pos)) {
                snapshot.remove(i);
                int cursor = fire ? fireTickCursor : 0;
                if (i < cursor) cursor--;
                if (snapshot.isEmpty() || cursor >= snapshot.size()) cursor = 0;
                if (fire) fireTickCursor = cursor;
                return;
            }
        }
    }

    private void removeSnapshotEntry(List<? extends Map.Entry<BlockPos, ?>> snapshot, BlockPos pos,
                                    boolean frozen) {
        if (snapshot == null) return;
        for (int i = 0; i < snapshot.size(); i++) {
            if (snapshot.get(i).getKey().equals(pos)) {
                snapshot.remove(i);
                int cursor = frozen ? frozenTickCursor : lightTickCursor;
                if (i < cursor) cursor--;
                if (snapshot.isEmpty() || cursor >= snapshot.size()) cursor = 0;
                if (frozen) frozenTickCursor = cursor;
                else lightTickCursor = cursor;
                return;
            }
        }
    }

    private static final class Batch<T> {
        final List<T> values;
        final int nextCursor;

        Batch(List<T> values, int nextCursor) {
            this.values = values;
            this.nextCursor = nextCursor;
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        persistentFire.clear();
        frozenBlocks.clear();
        themedLights.clear();
        fireTickSnapshot = null;
        frozenTickSnapshot = null;
        lightTickSnapshot = null;
        fireTickCursor = 0;
        frozenTickCursor = 0;
        lightTickCursor = 0;
        readPositions(compound.getTagList("PersistentFire", Constants.NBT.TAG_COMPOUND), persistentFire);
        NBTTagList frozen = compound.getTagList("FrozenBlocks", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < frozen.tagCount(); i++) {
            NBTTagCompound tag = frozen.getCompoundTagAt(i);
            frozenBlocks.put(new BlockPos(tag.getInteger("X"), tag.getInteger("Y"), tag.getInteger("Z")),
                    tag.getInteger("State"));
        }
        NBTTagList lights = compound.getTagList("ThemedLights", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < lights.tagCount(); i++) {
            NBTTagCompound tag = lights.getCompoundTagAt(i);
            themedLights.put(new BlockPos(tag.getInteger("X"), tag.getInteger("Y"), tag.getInteger("Z")),
                    tag.getLong("ExpiresAt"));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        compound.setTag("PersistentFire", writePositions(persistentFire));
        NBTTagList frozen = new NBTTagList();
        for (Map.Entry<BlockPos, Integer> entry : frozenBlocks.entrySet()) {
            NBTTagCompound tag = writePos(entry.getKey());
            tag.setInteger("State", entry.getValue());
            frozen.appendTag(tag);
        }
        compound.setTag("FrozenBlocks", frozen);
        NBTTagList lights = new NBTTagList();
        for (Map.Entry<BlockPos, Long> entry : themedLights.entrySet()) {
            NBTTagCompound tag = writePos(entry.getKey());
            tag.setLong("ExpiresAt", entry.getValue());
            lights.appendTag(tag);
        }
        compound.setTag("ThemedLights", lights);
        return compound;
    }

    private static void readPositions(NBTTagList list, Set<BlockPos> positions) {
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            positions.add(new BlockPos(tag.getInteger("X"), tag.getInteger("Y"), tag.getInteger("Z")));
        }
    }

    private static NBTTagList writePositions(Set<BlockPos> positions) {
        NBTTagList list = new NBTTagList();
        for (BlockPos pos : positions) list.appendTag(writePos(pos));
        return list;
    }

    private static NBTTagCompound writePos(BlockPos pos) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("X", pos.getX());
        tag.setInteger("Y", pos.getY());
        tag.setInteger("Z", pos.getZ());
        return tag;
    }
}
