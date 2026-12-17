package astramusfate.wizardry_tales.api.wizardry;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.Constants;

/** Small persistent state shared by race abilities. All mutations happen on the logical server. */
public final class RacialData {
    private static final String ROOT = "wizardry_tales_racial_state";

    private RacialData() {}

    public static NBTTagCompound get(EntityPlayer player, boolean create) {
        if (player == null) return new NBTTagCompound();
        NBTTagCompound entity = player.getEntityData();
        if (!entity.hasKey(EntityPlayer.PERSISTED_NBT_TAG, Constants.NBT.TAG_COMPOUND)) {
            if (!create) return new NBTTagCompound();
            entity.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        NBTTagCompound persisted = entity.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if (!persisted.hasKey(ROOT, Constants.NBT.TAG_COMPOUND)) {
            if (!create) return new NBTTagCompound();
            persisted.setTag(ROOT, new NBTTagCompound());
        }
        return persisted.getCompoundTag(ROOT);
    }

    public static boolean getFlag(EntityPlayer player, String key) {
        return player != null && get(player, false).getBoolean(key);
    }

    public static void setFlag(EntityPlayer player, String key, boolean value) {
        if (player != null && !player.world.isRemote) get(player, true).setBoolean(key, value);
    }

    public static int getInt(EntityPlayer player, String key) {
        return player == null ? 0 : get(player, false).getInteger(key);
    }

    public static void setInt(EntityPlayer player, String key, int value) {
        if (player != null && !player.world.isRemote) get(player, true).setInteger(key, value);
    }

    public static double getDouble(EntityPlayer player, String key) {
        return player == null ? 0.0D : get(player, false).getDouble(key);
    }

    public static void setDouble(EntityPlayer player, String key, double value) {
        if (player != null && !player.world.isRemote) get(player, true).setDouble(key, value);
    }

    public static String getString(EntityPlayer player, String key) {
        return player == null ? "" : get(player, false).getString(key);
    }

    public static void setString(EntityPlayer player, String key, String value) {
        if (player != null && !player.world.isRemote) get(player, true).setString(key, value == null ? "" : value);
    }

    public static int syncFlags(EntityPlayer player) {
        int flags = 0;
        if (getFlag(player, "WingsExtended")) flags |= 1;
        if (getFlag(player, "BeastForm")) flags |= 2;
        if (getFlag(player, "VampireState")) flags |= 4;
        if (getFlag(player, "DragonBreath")) flags |= 8;
        if (getInt(player, "PhaseTicks") > 0) flags |= 16;
        if (getFlag(player, "LivingFlame")) flags |= 32;
        if (getFlag(player, "Rooted")) flags |= 64;
        if (getFlag(player, "FrostAura")) flags |= 128;
        return flags;
    }

    /** Applies a state snapshot received from the server to the local render entity. */
    public static void applySync(EntityPlayer player, int flags, int phaseTicks) {
        if (player == null) return;
        NBTTagCompound state = get(player, true);
        state.setBoolean("WingsExtended", (flags & 1) != 0);
        state.setBoolean("BeastForm", (flags & 2) != 0);
        state.setBoolean("VampireState", (flags & 4) != 0);
        state.setBoolean("DragonBreath", (flags & 8) != 0);
        state.setInteger("PhaseTicks", Math.max(0, phaseTicks));
        state.setBoolean("LivingFlame", (flags & 32) != 0);
        state.setBoolean("Rooted", (flags & 64) != 0);
        state.setBoolean("FrostAura", (flags & 128) != 0);
    }
}
