package astramusfate.wizardry_tales.worldgen;

import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

/** Reads the shrine structure through Minecraft's own NBT decoder and checks its chest contents. */
public final class ShrineStructureSelfTest {
    private ShrineStructureSelfTest() { }

    public static void main(String[] args) throws IOException {
        File structureFile = new File("src/main/resources/assets/wizardry_tales/structures/shrine_healing.nbt");
        NBTTagCompound structure;
        try (FileInputStream input = new FileInputStream(structureFile)) {
            structure = CompressedStreamTools.readCompressed(input);
        }

        NBTTagList blocks = structure.getTagList("blocks", 10);
        int chestCount = 0;
        boolean hasShrineLootTable = false;
        boolean hasAngelAmulet = false;
        boolean hasProtectorRing = false;

        for (int i = 0; i < blocks.tagCount(); i++) {
            NBTTagCompound block = blocks.getCompoundTagAt(i);
            if (!block.hasKey("nbt", 10)) continue;
            NBTTagCompound tile = block.getCompoundTag("nbt");
            if (!"minecraft:chest".equals(tile.getString("id"))) continue;
            chestCount++;

            String lootTable = tile.getString("LootTable");
            if (lootTable.startsWith("w_tweaks:")) {
                throw new AssertionError("Chest references removed loot-table namespace: " + lootTable);
            }
            hasShrineLootTable |= "wizardry_tales:chests/shrine".equals(lootTable);

            NBTTagList items = tile.getTagList("Items", 10);
            for (int j = 0; j < items.tagCount(); j++) {
                String itemId = items.getCompoundTagAt(j).getString("id");
                if (itemId.startsWith("w_tweaks:")) {
                    throw new AssertionError("Chest references removed item namespace: " + itemId);
                }
                hasAngelAmulet |= "wizardry_tales:angel_art".equals(itemId);
                hasProtectorRing |= "wizardry_tales:ring_protector".equals(itemId);
            }
        }

        require(chestCount == 2, "Expected two shrine chests, found " + chestCount);
        require(hasShrineLootTable, "No chest uses wizardry_tales:chests/shrine");
        require(hasAngelAmulet, "Fixed chest loot is missing wizardry_tales:angel_art");
        require(hasProtectorRing, "Fixed chest loot is missing wizardry_tales:ring_protector");
        System.out.println("Shrine structure NBT OK: both chest loot references resolve to current mod IDs.");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
