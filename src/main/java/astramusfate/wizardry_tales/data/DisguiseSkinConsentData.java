package astramusfate.wizardry_tales.data;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Per-save player consent for public Mojang skin lookups initiated by disguise chants. */
public final class DisguiseSkinConsentData extends WorldSavedData {
    private static final String DATA_NAME = "wizardry_tales_disguise_skin_consent_v1";
    private static final String CONSENTS_TAG = "OptedInPlayers";
    private final Set<UUID> optedInPlayers = new HashSet<>();

    public DisguiseSkinConsentData() {
        super(DATA_NAME);
    }

    public DisguiseSkinConsentData(String name) {
        super(name);
    }

    /** Consent belongs to this save and is shared across its dimensions. */
    public static DisguiseSkinConsentData get(MinecraftServer server) {
        if (server == null) return null;
        WorldServer overworld = server.getWorld(0);
        if (overworld == null) return null;
        MapStorage storage = overworld.getPerWorldStorage();
        DisguiseSkinConsentData data = (DisguiseSkinConsentData) storage.getOrLoadData(
                DisguiseSkinConsentData.class, DATA_NAME);
        if (data == null) {
            data = new DisguiseSkinConsentData();
            storage.setData(DATA_NAME, data);
        }
        return data;
    }

    public boolean hasConsent(UUID player) {
        return player != null && optedInPlayers.contains(player);
    }

    public boolean setConsent(UUID player, boolean allowed) {
        if (player == null) return false;
        boolean changed = allowed ? optedInPlayers.add(player) : optedInPlayers.remove(player);
        if (changed) markDirty();
        return changed;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        optedInPlayers.clear();
        NBTTagList list = compound.getTagList(CONSENTS_TAG, Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            if (entry.hasUniqueId("Player")) optedInPlayers.add(entry.getUniqueId("Player"));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        NBTTagList list = new NBTTagList();
        for (UUID player : optedInPlayers) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setUniqueId("Player", player);
            list.appendTag(entry);
        }
        compound.setTag(CONSENTS_TAG, list);
        return compound;
    }
}
