package astramusfate.wizardry_tales.data;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import net.minecraft.item.ItemStack;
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
import java.util.UUID;

/** Saved mob-death records used exclusively by the Resurrect chant. */
public final class ResurrectionData extends WorldSavedData {
    private static final String DATA_NAME = WizardryTales.MODID + "_resurrection_v1";
    private static final String RECORDS_TAG = "Records";
    private final Map<String, NBTTagCompound> records = new LinkedHashMap<>();

    public ResurrectionData() {
        super(DATA_NAME);
    }

    public ResurrectionData(String name) {
        super(name);
    }

    public static ResurrectionData get(World world) {
        MapStorage storage = world.getPerWorldStorage();
        ResurrectionData data = (ResurrectionData) storage.getOrLoadData(ResurrectionData.class, DATA_NAME);
        if (data == null) {
            data = new ResurrectionData();
            storage.setData(DATA_NAME, data);
        }
        return data;
    }

    public String addRecord(int dimension, double x, double y, double z, float yaw, float pitch, long time,
                            UUID entityUuid, float health, NBTTagCompound entityData) {
        if (entityUuid == null || entityData == null || entityData.hasNoTags()) return null;
        prune(time, Math.max(1, Tales.chanting.resurrectMaxAgeMinutes) * 1200L);
        String recordId = UUID.randomUUID().toString();
        NBTTagCompound record = new NBTTagCompound();
        record.setString("RecordId", recordId);
        record.setString("EntityUUID", entityUuid.toString());
        record.setInteger("Dimension", dimension);
        record.setLong("Position", new BlockPos(x, y, z).toLong());
        record.setDouble("X", x);
        record.setDouble("Y", y);
        record.setDouble("Z", z);
        record.setFloat("Yaw", yaw);
        record.setFloat("Pitch", pitch);
        record.setFloat("Health", Math.max(1.0F, health));
        record.setLong("Time", time);
        record.setTag("Entity", entityData.copy());
        records.put(recordId, record);
        trim();
        markDirty();
        return recordId;
    }

    public List<NBTTagCompound> getRecords(long now, long maxAge) {
        prune(now, maxAge);
        List<NBTTagCompound> result = new ArrayList<>(records.size());
        for (NBTTagCompound record : records.values()) result.add(record.copy());
        return result;
    }

    /** Removes any equipment which was already emitted as a death drop. */
    public void removeDroppedEquipment(String recordId, List<ItemStack> droppedItems) {
        NBTTagCompound record = records.get(recordId);
        if (record == null || droppedItems == null || droppedItems.isEmpty()) return;
        NBTTagCompound entity = record.getCompoundTag("Entity");
        NBTTagList equipment = entity.getTagList("Equipment", Constants.NBT.TAG_COMPOUND);
        boolean changed = false;
        for (int slot = 0; slot < equipment.tagCount(); slot++) {
            NBTTagCompound savedStack = equipment.getCompoundTagAt(slot);
            ItemStack equipped = new ItemStack(savedStack);
            if (equipped.isEmpty()) continue;
            for (ItemStack dropped : droppedItems) {
                if (dropped != null && !dropped.isEmpty()
                        && ItemStack.areItemsEqual(equipped, dropped)
                        && ItemStack.areItemStackTagsEqual(equipped, dropped)) {
                    equipment.set(slot, ItemStack.EMPTY.writeToNBT(new NBTTagCompound()));
                    changed = true;
                    break;
                }
            }
        }
        if (changed) {
            entity.setTag("Equipment", equipment);
            record.setTag("Entity", entity);
            markDirty();
        }
    }

    public boolean removeRecord(String recordId) {
        if (recordId != null && records.remove(recordId) != null) {
            markDirty();
            return true;
        }
        return false;
    }

    public void prune(long now, long maxAge) {
        boolean changed = false;
        Iterator<Map.Entry<String, NBTTagCompound>> iterator = records.entrySet().iterator();
        while (iterator.hasNext()) {
            if (now - iterator.next().getValue().getLong("Time") > maxAge) {
                iterator.remove();
                changed = true;
            }
        }
        if (changed) markDirty();
    }

    private void trim() {
        int max = Math.max(1, Math.min(10000, Tales.chanting.resurrectMaxRecords));
        while (records.size() > max) {
            Iterator<String> oldest = records.keySet().iterator();
            if (!oldest.hasNext()) break;
            oldest.next();
            oldest.remove();
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        records.clear();
        NBTTagList saved = compound.getTagList(RECORDS_TAG, Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < saved.tagCount(); i++) {
            NBTTagCompound record = saved.getCompoundTagAt(i);
            String id = record.getString("RecordId");
            if (id.length() > 0 && record.hasKey("Time")
                    && record.hasKey("Entity", Constants.NBT.TAG_COMPOUND)) {
                records.put(id, record.copy());
            }
        }
        trim();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        NBTTagList saved = new NBTTagList();
        for (NBTTagCompound record : records.values()) saved.appendTag(record.copy());
        compound.setTag(RECORDS_TAG, saved);
        return compound;
    }
}
