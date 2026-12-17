package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.packets.PacketSyncChantKeyword;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.Constants;

/** Per-player configurable starter word for chants. */
public final class ChantKeyword {
    private static final String DATA_KEY = "wizardry_tales_chant_keyword";
    private static String clientKeyword;

    private ChantKeyword() {}

    public static String normalize(String keyword) {
        if (keyword == null) return null;
        String normalized = keyword.trim().toLowerCase(java.util.Locale.ROOT);
        return normalized.matches("[a-z0-9_]{1,32}") ? normalized : null;
    }

    public static String get(EntityPlayer player) {
        if (player == null) return defaultKeyword();
        if (player.world.isRemote) return getClient();
        NBTTagCompound data = getData(player, false);
        return data.hasKey(DATA_KEY, Constants.NBT.TAG_STRING) ? data.getString(DATA_KEY) : defaultKeyword();
    }

    public static String getClient() {
        if (clientKeyword == null) clientKeyword = defaultKeyword();
        return clientKeyword;
    }

    public static String defaultKeyword() {
        String configured = normalize(Tales.chanting.keyword);
        return configured == null ? "mana" : configured;
    }

    public static void setClient(String keyword) {
        String normalized = normalize(keyword);
        if (normalized != null) clientKeyword = normalized;
    }

    public static void set(EntityPlayerMP player, String keyword) {
        String normalized = normalize(keyword);
        if (normalized != null) getData(player, true).setString(DATA_KEY, normalized);
    }

    public static void sync(EntityPlayerMP player) {
        PacketMagic.net.sendTo(new PacketSyncChantKeyword(get(player)), player);
    }

    public static void copyOnDeath(EntityPlayer original, EntityPlayer replacement) {
        NBTTagCompound oldData = getData(original, false);
        if (oldData.hasKey(DATA_KEY, Constants.NBT.TAG_STRING)) {
            getData(replacement, true).setString(DATA_KEY, oldData.getString(DATA_KEY));
        }
    }

    private static NBTTagCompound getData(EntityPlayer player, boolean create) {
        NBTTagCompound root = player.getEntityData();
        if (!root.hasKey(EntityPlayer.PERSISTED_NBT_TAG, Constants.NBT.TAG_COMPOUND)) {
            if (!create) return new NBTTagCompound();
            root.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        return root.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

}
