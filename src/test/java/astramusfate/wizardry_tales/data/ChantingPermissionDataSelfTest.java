package astramusfate.wizardry_tales.data;

import net.minecraft.nbt.NBTTagCompound;

import java.util.UUID;

/** Small no-server check for permission save-data serialization and instance isolation. */
public final class ChantingPermissionDataSelfTest {
    private ChantingPermissionDataSelfTest() {}

    public static void main(String[] args) {
        UUID player = UUID.fromString("8b3896a1-2db0-4c63-b1fb-31250d998ab1");
        ChantingPermissionData save = new ChantingPermissionData();
        save.grantSecondVoice(player, "ExamplePlayer");
        save.grantFullSkillTree(player, "ExamplePlayer");

        NBTTagCompound persisted = save.writeToNBT(new NBTTagCompound());
        ChantingPermissionData reloaded = new ChantingPermissionData();
        reloaded.readFromNBT(persisted);
        require(reloaded.hasSecondVoice(player), "Second Voice grant did not survive NBT save/load");
        require(reloaded.hasFullSkillTree(player), "Full skill-tree grant did not survive NBT save/load");

        ChantingPermissionData separateSave = new ChantingPermissionData();
        require(!separateSave.hasSecondVoice(player), "Grant leaked into an independent saved-data instance");
        require(!separateSave.hasFullSkillTree(player), "Skill grant leaked into an independent saved-data instance");

        reloaded.revokeSecondVoice(player);
        require(!reloaded.hasSecondVoice(player), "Revoked Second Voice grant remained active");
        require(reloaded.hasFullSkillTree(player), "Revoking Second Voice also removed the skill-tree grant");
        System.out.println("Chanting permission save-data: all checks passed.");
    }

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
