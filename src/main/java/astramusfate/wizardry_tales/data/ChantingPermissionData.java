package astramusfate.wizardry_tales.data;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixer;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server-save scoped grants for administrator-controlled Chanting privileges. */
public final class ChantingPermissionData extends WorldSavedData {
    private static final String DATA_NAME = "wizardry_tales_chanting_permissions_v1";
    private static final String SECOND_VOICE_TAG = "SecondVoicePlayers";
    private static final String FULL_TREE_TAG = "FullSkillTreePlayers";

    private final Map<UUID, String> secondVoicePlayers = new LinkedHashMap<>();
    private final Map<UUID, String> fullSkillTreePlayers = new LinkedHashMap<>();

    public ChantingPermissionData() {
        super(DATA_NAME);
    }

    public ChantingPermissionData(String name) {
        super(name);
    }

    /** Stores this data in the save's Overworld storage, shared by its dimensions only. */
    public static ChantingPermissionData get(MinecraftServer server) {
        if (server == null) return null;
        WorldServer overworld = server.getWorld(0);
        if (overworld == null) return null;
        MapStorage storage = overworld.getPerWorldStorage();
        ChantingPermissionData data = (ChantingPermissionData) storage.getOrLoadData(
                ChantingPermissionData.class, DATA_NAME);
        if (data == null) {
            data = new ChantingPermissionData();
            storage.setData(DATA_NAME, data);
        }
        return data;
    }

    public boolean hasSecondVoice(UUID player) {
        return player != null && secondVoicePlayers.containsKey(player);
    }

    public boolean hasFullSkillTree(UUID player) {
        return player != null && fullSkillTreePlayers.containsKey(player);
    }

    public boolean grantSecondVoice(UUID player, String name) {
        return setGrant(secondVoicePlayers, player, name);
    }

    public boolean revokeSecondVoice(UUID player) {
        return removeGrant(secondVoicePlayers, player);
    }

    public boolean grantFullSkillTree(UUID player, String name) {
        return setGrant(fullSkillTreePlayers, player, name);
    }

    public boolean revokeFullSkillTree(UUID player) {
        return removeGrant(fullSkillTreePlayers, player);
    }

    public Collection<PermissionEntry> getSecondVoicePlayers() {
        return snapshot(secondVoicePlayers);
    }

    public Collection<PermissionEntry> getFullSkillTreePlayers() {
        return snapshot(fullSkillTreePlayers);
    }

    private boolean setGrant(Map<UUID, String> grants, UUID player, String name) {
        if (player == null) return false;
        String displayName = name == null || name.trim().isEmpty() ? player.toString() : name.trim();
        String old = grants.put(player, displayName);
        if (old == null || !old.equals(displayName)) markDirty();
        return old == null;
    }

    private boolean removeGrant(Map<UUID, String> grants, UUID player) {
        if (player == null || grants.remove(player) == null) return false;
        markDirty();
        return true;
    }

    private static Collection<PermissionEntry> snapshot(Map<UUID, String> grants) {
        List<PermissionEntry> result = new ArrayList<>(grants.size());
        for (Map.Entry<UUID, String> entry : grants.entrySet()) {
            result.add(new PermissionEntry(entry.getKey(), entry.getValue()));
        }
        return result;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        secondVoicePlayers.clear();
        fullSkillTreePlayers.clear();
        readGrants(compound.getTagList(SECOND_VOICE_TAG, Constants.NBT.TAG_COMPOUND), secondVoicePlayers);
        readGrants(compound.getTagList(FULL_TREE_TAG, Constants.NBT.TAG_COMPOUND), fullSkillTreePlayers);
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        compound.setTag(SECOND_VOICE_TAG, writeGrants(secondVoicePlayers));
        compound.setTag(FULL_TREE_TAG, writeGrants(fullSkillTreePlayers));
        return compound;
    }

    private static void readGrants(NBTTagList list, Map<UUID, String> destination) {
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            if (!tag.hasUniqueId("Player")) continue;
            UUID player = tag.getUniqueId("Player");
            destination.put(player, tag.getString("Name"));
        }
    }

    private static NBTTagList writeGrants(Map<UUID, String> grants) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<UUID, String> entry : grants.entrySet()) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setUniqueId("Player", entry.getKey());
            tag.setString("Name", entry.getValue());
            list.appendTag(tag);
        }
        return list;
    }

    public static final class PermissionEntry {
        public final UUID player;
        public final String name;

        private PermissionEntry(UUID player, String name) {
            this.player = player;
            this.name = name;
        }
    }
}
