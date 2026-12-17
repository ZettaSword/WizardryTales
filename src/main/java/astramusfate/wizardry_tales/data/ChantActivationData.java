package astramusfate.wizardry_tales.data;

import astramusfate.wizardry_tales.WizardryTales;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

import java.util.HashSet;
import java.util.Set;

/**
 * Stores which blocks are currently held in their chant-activated state.
 */
public class ChantActivationData extends WorldSavedData {
    private static final String DATA_NAME = WizardryTales.MODID + "_chant_activations_v4";
    private static final String POSITIONS_TAG = "Positions";
    private static final String POSITION_TAG = "Position";
    private final Set<Long> active = new HashSet<>();

    public ChantActivationData() {
        super(DATA_NAME);
    }

    public ChantActivationData(String name) {
        super(name);
    }

    public static ChantActivationData get(World world) {
        MapStorage storage = world.getPerWorldStorage();
        ChantActivationData data = (ChantActivationData) storage.getOrLoadData(ChantActivationData.class, DATA_NAME);
        if (data == null) {
            data = new ChantActivationData();
            storage.setData(DATA_NAME, data);
        }
        return data;
    }

    public boolean isActive(BlockPos pos) {
        return active.contains(pos.toLong());
    }

    public void setActive(BlockPos pos, boolean enabled) {
        long key = pos.toLong();
        if (enabled) active.add(key);
        else active.remove(key);
        markDirty();
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        active.clear();
        NBTTagList positions = compound.getTagList(POSITIONS_TAG, Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < positions.tagCount(); i++) {
            active.add(positions.getCompoundTagAt(i).getLong(POSITION_TAG));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        NBTTagList positions = new NBTTagList();
        for (Long pos : active) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong(POSITION_TAG, pos);
            positions.appendTag(entry);
        }
        compound.setTag(POSITIONS_TAG, positions);
        return compound;
    }
}
