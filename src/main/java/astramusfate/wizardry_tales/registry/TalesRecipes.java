package astramusfate.wizardry_tales.registry;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.constants.Tier;
import electroblob.wizardry.registry.WizardryItems;
import electroblob.wizardry.registry.WizardryBlocks;
import electroblob.wizardry.spell.Spell;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.potion.PotionHelper;
import net.minecraft.init.PotionTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.GameRegistry;

import javax.annotation.Nonnull;
import java.util.List;

public class TalesRecipes {

    static final int ANY_META = 32767;

    public static void init() {
        addSilentstoneRecipes();
        addChanterGearRecipes();
        shapelessRecipe(new ItemStack(TalesItems.mana_bomb, 3), "mana_bomb", Ingredient.fromItem(Items.GLASS_BOTTLE),
                Ingredient.fromItem(Items.GUNPOWDER),
                Ingredient.fromItem(WizardryItems.crystal_shard));

        // Flasks
        shapelessRecipe(TalesItems.small_pool_flask, Ingredient.fromItem(WizardryItems.small_mana_flask));
        shapelessRecipe(TalesItems.medium_pool_flask, Ingredient.fromItem(WizardryItems.medium_mana_flask));
        shapelessRecipe(TalesItems.large_pool_flask, Ingredient.fromItem(WizardryItems.large_mana_flask));

        // Back conversion
        shapelessRecipe(WizardryItems.small_mana_flask, Ingredient.fromItem(TalesItems.small_pool_flask));
        shapelessRecipe(WizardryItems.medium_mana_flask, Ingredient.fromItem(TalesItems.medium_pool_flask));
        shapelessRecipe(WizardryItems.large_mana_flask, Ingredient.fromItem(TalesItems.large_pool_flask));

        // Mana Dust!
        shapelessRecipe(TalesItems.mana_dust, "mana_dust", Ingredient.fromItem(WizardryItems.magic_crystal),
                Ingredient.fromItem(WizardryItems.spectral_dust));

        shapelessRecipe(Items.IRON_INGOT,
                Ingredient.fromItem(TalesItems.mana_dust),
                Ingredient.fromItem(Items.COAL), Ingredient.fromItem(Items.COAL),
                Ingredient.fromItem(Items.COAL), Ingredient.fromItem(Items.COAL),
                Ingredient.fromItem(WizardryItems.magic_silk), Ingredient.fromItem(Items.REDSTONE));

        shapelessRecipe(Items.GOLD_INGOT,
                Ingredient.fromItem(TalesItems.mana_dust),
                Ingredient.fromItem(Items.IRON_NUGGET), Ingredient.fromItem(Items.IRON_NUGGET),
                Ingredient.fromItem(Items.GUNPOWDER), Ingredient.fromItem(Items.GUNPOWDER),
                Ingredient.fromItem(Items.COAL), Ingredient.fromItem(Items.COAL));

        shapelessRecipe(new ItemStack(Items.DYE, 1, EnumDyeColor.BLUE.getDyeDamage()), "lapis_lazuli",
                Ingredient.fromItem(TalesItems.mana_dust),
                Ingredient.fromItem(Items.IRON_NUGGET), Ingredient.fromItem(Items.GOLD_NUGGET),
                Ingredient.fromItem(Items.REDSTONE), Ingredient.fromStacks(new ItemStack(Items.DYE, 1,
                        EnumDyeColor.WHITE.getDyeDamage())),
                Ingredient.fromItem(Items.GUNPOWDER), Ingredient.fromItem(Items.GUNPOWDER));

        shapelessRecipe(Items.REDSTONE,
                Ingredient.fromItem(TalesItems.mana_dust),
                Ingredient.fromItem(Items.COAL), Ingredient.fromItem(Items.GOLD_NUGGET),
                Ingredient.fromItems(TalesItems.small_pool_flask, WizardryItems.small_mana_flask)
                , Ingredient.fromItem(WizardryItems.magic_silk));

        // RITUALS!

        shapelessRecipe(new ItemStack(TalesItems.ritual_of_forest_life, 1), "ritual_of_forest_life",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll),
                Ingredient.fromItem(Items.WHEAT_SEEDS), Ingredient.fromItem(Item.getItemFromBlock(Blocks.SAPLING)));

        shapelessRecipe(new ItemStack(TalesItems.ritual_of_mountain_living, 1), "ritual_of_mountain_living",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll),
                Ingredient.fromItem(Items.IRON_INGOT), Ingredient.fromItem(Item.getItemFromBlock(Blocks.COAL_BLOCK)));

        shapelessRecipe(new ItemStack(TalesItems.ritual_ring_of_fire, 1), "ritual_ring_of_fire",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll),
                Ingredient.fromItem(Items.FLINT));

        shapelessRecipe(new ItemStack(TalesItems.ritual_midnight_trading, 1), "ritual_midnight_trading",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll),
                Ingredient.fromItem(Items.EMERALD));

        shapelessRecipe(new ItemStack(TalesItems.ritual_remnant_fire, 1), "ritual_remnant_fire",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll),
                Ingredient.fromStacks(new ItemStack(WizardryItems.spectral_dust, 1, Element.FIRE.ordinal())));

        shapelessRecipe(new ItemStack(TalesItems.ritual_of_lust, 1), "ritual_of_lust",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll),
                Ingredient.fromItem(Items.GOLD_INGOT), Ingredient.fromItem(Items.CARROT_ON_A_STICK), Ingredient.fromItem(Items.MILK_BUCKET));

        shapelessRecipe(new ItemStack(TalesItems.ritual_of_succubus, 1), "ritual_of_succubus",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll),
                Ingredient.fromItem(Item.getItemFromBlock(Blocks.OBSIDIAN)),
                Ingredient.fromItem(Item.getItemFromBlock(Blocks.SOUL_SAND)),
                Ingredient.fromItem(Item.getItemFromBlock(Blocks.WOOL)));

        shapelessRecipe(new ItemStack(TalesItems.ritual_of_humanity, 1), "ritual_of_humanity",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll),
                Ingredient.fromItem(Items.GOLDEN_APPLE), Ingredient.fromItem(Items.GOLDEN_CARROT));

        shapelessRecipe(new ItemStack(TalesItems.ritual_of_dryad, 1), "ritual_of_dryad",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll),
                Ingredient.fromItem(Item.getItemFromBlock(Blocks.SAPLING)));

        shapelessRecipe(new ItemStack(TalesItems.ritual_of_dragonborn), "ritual_of_dragonborn",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll), Ingredient.fromItem(Items.FIRE_CHARGE));
        shapelessRecipe(new ItemStack(TalesItems.ritual_of_werewolf), "ritual_of_werewolf",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll), Ingredient.fromItem(Items.CLOCK), Ingredient.fromItem(Items.COMPASS));
        shapelessRecipe(new ItemStack(TalesItems.ritual_of_lich), "ritual_of_lich",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll), Ingredient.fromItem(Items.NETHER_STAR));
        shapelessRecipe(new ItemStack(TalesItems.ritual_of_forest_fairy), "ritual_of_forest_fairy",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll), Ingredient.fromItem(Items.FEATHER), Ingredient.fromItem(Items.SUGAR));
        shapelessRecipe(new ItemStack(TalesItems.ritual_of_shadow), "ritual_of_shadow",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll), Ingredient.fromItem(Items.ENDER_EYE));
        shapelessRecipe(new ItemStack(TalesItems.ritual_of_slime), "ritual_of_slime",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll), Ingredient.fromItem(Items.SLIME_BALL));
        shapelessRecipe(new ItemStack(TalesItems.ritual_of_infernal), "ritual_of_infernal",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll), Ingredient.fromItem(Items.MAGMA_CREAM));
        shapelessRecipe(new ItemStack(TalesItems.ritual_of_tideborn), "ritual_of_tideborn",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll), Ingredient.fromItem(Items.PRISMARINE_CRYSTALS));
        shapelessRecipe(new ItemStack(TalesItems.ritual_of_stoneborn), "ritual_of_stoneborn",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll), Ingredient.fromItem(Items.DIAMOND));
        shapelessRecipe(new ItemStack(TalesItems.ritual_of_aetherborn), "ritual_of_aetherborn",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll), Ingredient.fromItem(Items.GLOWSTONE_DUST));
        shapelessRecipe(new ItemStack(TalesItems.ritual_of_sylvan), "ritual_of_sylvan",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll), Ingredient.fromItem(Item.getItemFromBlock(Blocks.VINE)));
        shapelessRecipe(new ItemStack(TalesItems.ritual_of_voidborn), "ritual_of_voidborn",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll), Ingredient.fromItem(Items.CHORUS_FRUIT));
        shapelessRecipe(new ItemStack(TalesItems.ritual_of_crystallian), "ritual_of_crystallian",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll), Ingredient.fromItem(Items.QUARTZ));
        shapelessRecipe(new ItemStack(TalesItems.ritual_of_zephyr), "ritual_of_zephyr",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll), Ingredient.fromItem(Items.GHAST_TEAR));
        shapelessRecipe(new ItemStack(TalesItems.ritual_of_changeling), "ritual_of_changeling",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll), Ingredient.fromItem(Items.FERMENTED_SPIDER_EYE));
        shapelessRecipe(new ItemStack(TalesItems.ritual_of_frostborn), "ritual_of_frostborn",
                Ingredient.fromItem(TalesItems.mana_dust), Ingredient.fromItem(WizardryItems.blank_scroll), Ingredient.fromItem(Items.SNOWBALL));

        // 1.4.1 artefacts, familiar scrolls and spell-circle supplies.
        shapelessRecipe(TalesItems.casting_amulet, "crystal_amulet",
                Ingredient.fromItem(WizardryItems.crystal_shard), Ingredient.fromItem(Items.STRING),
                Ingredient.fromItem(WizardryItems.arcane_tome));
        shapelessRecipe(TalesItems.infusable_ring, "infusable_ring",
                Ingredient.fromItem(WizardryItems.crystal_shard), Ingredient.fromItem(Items.IRON_INGOT),
                Ingredient.fromItem(WizardryItems.arcane_tome));
        shapelessRecipe(TalesItems.casting_cloak, "magical_cloak",
                Ingredient.fromItem(WizardryItems.crystal_shard), Ingredient.fromItem(WizardryItems.magic_silk),
                Ingredient.fromItem(WizardryItems.arcane_tome));

        shapedRecipe(TalesItems.artifice_sphere, " F ", " C ", "GXG",
                'F', WizardryItems.medium_mana_flask, 'C', new ItemStack(WizardryBlocks.crystal_block, 1, 0),
                'G', Blocks.LOG, 'X', WizardryItems.grand_crystal);


        // Usual shapeless
        shapelessRecipe(TalesItems.casting_ring, "casting_ring", Ingredient.fromItem(WizardryItems.medium_mana_flask),
                Ingredient.fromItem(TalesItems.chanting_ring),
                Ingredient.fromStacks(new ItemStack(WizardryItems.spectral_dust, 1, ANY_META)));

        shapelessRecipe(TalesItems.chanting_ring, "chanting_ring", Ingredient.fromItem(WizardryItems.medium_mana_flask),
                Ingredient.fromItem(TalesItems.dull_ring),
                Ingredient.fromStacks(new ItemStack(WizardryItems.spectral_dust, 1, ANY_META)));

        shapelessRecipe(TalesItems.chanting_scroll, "chanting_scroll", Ingredient.fromItem(WizardryItems.medium_mana_flask),
                Ingredient.fromItem(WizardryItems.blank_scroll),
                Ingredient.fromStacks(new ItemStack(WizardryItems.spectral_dust, 1, ANY_META)));

        shapelessRecipe(TalesItems.chanting_cloak, "chanting_cloak", Ingredient.fromItem(WizardryItems.medium_mana_flask),
                Ingredient.fromItem(WizardryItems.magic_silk), Ingredient.fromItem(WizardryItems.magic_silk),
                Ingredient.fromStacks(new ItemStack(WizardryItems.spectral_dust, 1, ANY_META)));

        // Special items

        shapelessRecipe(TalesItems.infinite_summon, Ingredient.fromItems(WizardryItems.blank_scroll),
                Ingredient.fromStacks(new ItemStack(WizardryItems.grand_crystal, 1)),
                Ingredient.fromStacks(new ItemStack(WizardryItems.magic_silk, 1)),
                Ingredient.fromStacks(new ItemStack(WizardryItems.astral_diamond, 1)),
                Ingredient.fromStacks(new ItemStack(WizardryItems.magic_crystal, 1, Element.EARTH.ordinal())),
                Ingredient.fromStacks(new ItemStack(WizardryItems.magic_crystal, 1, Element.LIGHTNING.ordinal())),
                Ingredient.fromStacks(new ItemStack(WizardryItems.magic_crystal, 1, Element.HEALING.ordinal())),
                Ingredient.fromStacks(new ItemStack(WizardryItems.magic_crystal, 1, Element.SORCERY.ordinal())));


        // Spellcasting Items
        if (Tales.addon.magical_wands) {
            shapedRecipe(TalesItems.wand_novice, "  S", " F ", "X  ",
                    'X', new ItemStack(WizardryItems.magic_crystal, 1, Element.MAGIC.ordinal()), 'S', Items.STICK, 'F', WizardryItems.magic_silk);
            shapedRecipe(TalesItems.wand_novice_fire, "  S", " F ", "X  ",
                    'X', new ItemStack(WizardryItems.magic_crystal, 1, Element.FIRE.ordinal()), 'S', Items.STICK, 'F', WizardryItems.magic_silk);
            shapedRecipe(TalesItems.wand_novice_ice, "  S", " F ", "X  ",
                    'X', new ItemStack(WizardryItems.magic_crystal, 1, Element.ICE.ordinal()), 'S', Items.STICK, 'F', WizardryItems.magic_silk);
            shapedRecipe(TalesItems.wand_novice_nature, "  S", " F ", "X  ",
                    'X', new ItemStack(WizardryItems.magic_crystal, 1, Element.EARTH.ordinal()), 'S', Items.STICK, 'F', WizardryItems.magic_silk);
            shapedRecipe(TalesItems.wand_novice_thunder, "  S", " F ", "X  ",
                    'X', new ItemStack(WizardryItems.magic_crystal, 1, Element.LIGHTNING.ordinal()), 'S', Items.STICK, 'F', WizardryItems.magic_silk);
            shapedRecipe(TalesItems.wand_novice_darkness, "  S", " F ", "X  ",
                    'X', new ItemStack(WizardryItems.magic_crystal, 1, Element.NECROMANCY.ordinal()), 'S', Items.STICK, 'F', WizardryItems.magic_silk);
            shapedRecipe(TalesItems.wand_novice_light, "  S", " F ", "X  ",
                    'X', new ItemStack(WizardryItems.magic_crystal, 1, Element.HEALING.ordinal()), 'S', Items.STICK, 'F', WizardryItems.magic_silk);
            shapedRecipe(TalesItems.wand_novice_sorcery, "  S", " F ", "X  ",
                    'X', new ItemStack(WizardryItems.magic_crystal, 1, Element.SORCERY.ordinal()), 'S', Items.STICK, 'F', WizardryItems.magic_silk);
        }


        if (Tales.addon.magical_grimoires) {
            shapedRecipe(TalesItems.grimoire_novice, "XGX", "GBG", "XGX",
                    'X', new ItemStack(WizardryItems.magic_crystal, 1, Element.MAGIC.ordinal()), 'B', Items.ENCHANTED_BOOK, 'G', Items.GOLD_NUGGET);
            shapedRecipe(TalesItems.grimoire_novice_fire, "XGX", " B ", "XGX",
                    'X', new ItemStack(WizardryItems.magic_crystal, 1, Element.FIRE.ordinal()), 'B', Items.ENCHANTED_BOOK, 'G', Items.GOLD_NUGGET);
            shapedRecipe(TalesItems.grimoire_novice_ice, "XGX", "GBG", "XGX",
                    'X', new ItemStack(WizardryItems.magic_crystal, 1, Element.ICE.ordinal()), 'B', Items.ENCHANTED_BOOK, 'G', Items.GOLD_NUGGET);
            shapedRecipe(TalesItems.grimoire_novice_nature, "XGX", "GBG", "XGX",
                    'X', new ItemStack(WizardryItems.magic_crystal, 1, Element.EARTH.ordinal()), 'B', Items.ENCHANTED_BOOK, 'G', Items.GOLD_NUGGET);
            shapedRecipe(TalesItems.grimoire_novice_thunder, "XGX", "GBG", "XGX",
                    'X', new ItemStack(WizardryItems.magic_crystal, 1, Element.LIGHTNING.ordinal()), 'B', Items.ENCHANTED_BOOK, 'G', Items.GOLD_NUGGET);
            shapedRecipe(TalesItems.grimoire_novice_darkness, "XGX", "GBG", "XGX",
                    'X', new ItemStack(WizardryItems.magic_crystal, 1, Element.NECROMANCY.ordinal()), 'B', Items.ENCHANTED_BOOK, 'G', Items.GOLD_NUGGET);
            shapedRecipe(TalesItems.grimoire_novice_light, "XGX", "GBG", "XGX",
                    'X', new ItemStack(WizardryItems.magic_crystal, 1, Element.HEALING.ordinal()), 'B', Items.ENCHANTED_BOOK, 'G', Items.GOLD_NUGGET);
            shapedRecipe(TalesItems.grimoire_novice_sorcery, "XGX", "GBG", "XGX",
                    'X', new ItemStack(WizardryItems.magic_crystal, 1, Element.SORCERY.ordinal()), 'B', Items.ENCHANTED_BOOK, 'G', Items.GOLD_NUGGET);
        }

        shapedRecipe(TalesItems.flying_carpet, "CFC", "FEF", "CPC",
                'C', new ItemStack(Item.getItemFromBlock(Blocks.CARPET), 1, 0),
                'F', Items.FEATHER,
                'E', Items.ENDER_PEARL,
                'P', Items.BLAZE_POWDER);

        shapedRecipe(TalesItems.wooden_witch_broom, "SSL", "PHF", "SFS",
                'S', Items.STICK,
                'L', new ItemStack(Item.getItemFromBlock(Blocks.LEAVES), 1, 0),
                'P', Items.BLAZE_POWDER,
                'H', Items.WOODEN_HOE,
                'F', Items.FEATHER);

        shapedRecipe(TalesItems.golden_witch_broom, "GRG", "FHF", "SLS",
                'G', Items.GOLD_INGOT,
                'R', Items.BLAZE_ROD,
                'F', Items.FEATHER,
                'H', Items.GOLDEN_HOE,
                'S', Items.STICK,
                'L', Items.GLOWSTONE_DUST);

        shapedRecipe(TalesItems.iron_witch_broom, "IRI", "FHF", "SDS",
                'I', Items.IRON_INGOT,
                'R', Items.BLAZE_ROD,
                'F', Items.FEATHER,
                'H', Items.IRON_HOE,
                'S', Items.STICK,
                'D', Items.REDSTONE);

        shapedRecipe(TalesItems.diamond_witch_broom, "DRD", "FEF", "SHS",
                'D', Items.DIAMOND,
                'R', Items.BLAZE_ROD,
                'F', Items.FEATHER,
                'E', Items.ELYTRA,
                'S', Items.STICK,
                'H', Items.DIAMOND_HOE);

        registerStaffRecipes();

        shapedRecipe(new ItemStack(TalesItems.candle, 4), " C ", " S ", " S ",
                'C', new ItemStack(WizardryItems.magic_crystal, 1, Element.FIRE.ordinal()),
                'S', Items.STRING);
    }

    private static void addSilentstoneRecipes() {
        GameRegistry.addSmelting(TalesItems.raw_silentstone, new ItemStack(TalesItems.silentstone_ingot), 0.7F);

        shapedRecipe(Item.getItemFromBlock(TalesBlocks.silentstone_block), "XXX", "XXX", "XXX",
                'X', TalesItems.silentstone_ingot);
        shapelessRecipe(TalesItems.silentstone_ingot, Ingredient.fromItem(Item.getItemFromBlock(TalesBlocks.silentstone_block)));

        shapedRecipe(TalesItems.silentstone_helmet, "XXX", "X X",
                'X', TalesItems.silentstone_ingot);
        shapedRecipe(TalesItems.silentstone_chestplate, "X X", "XXX", "XXX",
                'X', TalesItems.silentstone_ingot);
        shapedRecipe(TalesItems.silentstone_leggings, "XXX", "X X", "X X",
                'X', TalesItems.silentstone_ingot);
        shapedRecipe(TalesItems.silentstone_boots, "X X", "X X",
                'X', TalesItems.silentstone_ingot);

        shapedRecipe(TalesItems.silentstone_pickaxe, "XXX", " S ", " S ",
                'X', TalesItems.silentstone_ingot, 'S', Items.STICK);
        shapedRecipe(TalesItems.silentstone_shovel, "X", "S", "S",
                'X', TalesItems.silentstone_ingot, 'S', Items.STICK);
        shapedRecipe(TalesItems.silentstone_axe, "XX", "XS", " S",
                'X', TalesItems.silentstone_ingot, 'S', Items.STICK);
        shapedRecipe(TalesItems.silentstone_hoe, "XX", " S", " S",
                'X', TalesItems.silentstone_ingot, 'S', Items.STICK);
        shapedRecipe(TalesItems.silentstone_sword, "X", "X", "S",
                'X', TalesItems.silentstone_ingot, 'S', Items.STICK);
        shapedRecipe(TalesItems.silentstone_bow, "ISX", "I X", "ISX",
                'I', TalesItems.silentstone_ingot, 'S', Items.STRING, 'X', Items.STICK);

        shapedRecipe(TalesItems.nullification_shield, "XIX", "XXX", " X ",
                'X', TalesItems.silentstone_ingot, 'I', Items.IRON_INGOT);
        shapedRecipe(TalesItems.silence_pendant, " X ", "XIX", " X ",
                'X', TalesItems.silentstone_ingot, 'I', WizardryItems.magic_crystal);
        shapedRecipe(Item.getItemFromBlock(TalesBlocks.silence_obelisk), "SIS", "IBI", "SIS",
                'S', TalesItems.silentstone_ingot, 'I', WizardryItems.spectral_dust,
                'B', Item.getItemFromBlock(TalesBlocks.silentstone_block));
        shapedRecipe(Item.getItemFromBlock(TalesBlocks.spatial_anchor), "SIS", "IBI", "SIS",
                'S', TalesItems.silentstone_ingot, 'I', Items.ENDER_PEARL,
                'B', Item.getItemFromBlock(TalesBlocks.silentstone_block));

        if (TalesPotionTypes.silence != null) {
            PotionHelper.addMix(PotionTypes.AWKWARD, TalesItems.silentstone_ingot, TalesPotionTypes.silence);
        }
    }

    private static void addChanterGearRecipes() {
        ItemStack focus = new ItemStack(WizardryItems.magic_crystal, 1, Element.MAGIC.ordinal());

        shapedRecipe(TalesItems.chanter_helmet, "GGG", "GCG",
                'G', Items.GOLD_INGOT, 'C', focus);
        shapedRecipe(TalesItems.chanter_chestplate, "G G", "GCG", "GGG",
                'G', Items.GOLD_INGOT, 'C', focus);
        shapedRecipe(TalesItems.chanter_leggings, "GGG", "GCG", "G G",
                'G', Items.GOLD_INGOT, 'C', focus);
        shapedRecipe(TalesItems.chanter_boots, "GCG", "G G",
                'G', Items.GOLD_INGOT, 'C', focus);

        shapedRecipe(TalesItems.chanter_pickaxe, "GGG", " C ", " S ",
                'G', Items.GOLD_INGOT, 'C', focus, 'S', Items.STICK);
        shapedRecipe(TalesItems.chanter_shovel, "G", "C", "S",
                'G', Items.GOLD_INGOT, 'C', focus, 'S', Items.STICK);
        shapedRecipe(TalesItems.chanter_axe, "GG", "GC", " S",
                'G', Items.GOLD_INGOT, 'C', focus, 'S', Items.STICK);
        shapedRecipe(TalesItems.chanter_hoe, "GG", " C", " S",
                'G', Items.GOLD_INGOT, 'C', focus, 'S', Items.STICK);
        shapedRecipe(TalesItems.chanter_sword, "G", "C", "S",
                'G', Items.GOLD_INGOT, 'C', focus, 'S', Items.STICK);
        shapedRecipe(TalesItems.chanter_bow, "SG ", "S C", "SG ",
                'G', Items.GOLD_INGOT, 'C', focus, 'S', Items.STRING);
        shapedRecipe(TalesItems.chanter_shield, "GSG", "GCG", " G ",
                'G', Items.GOLD_INGOT, 'C', focus, 'S', WizardryItems.magic_silk);
    }

    private static void registerStaffRecipes() {
        registerStaffRecipes(TalesItems.staff_novice_magic, TalesItems.staff_apprentice_magic,
                TalesItems.staff_advanced_magic, TalesItems.staff_master_magic, Element.MAGIC);
        registerStaffRecipes(TalesItems.staff_novice_light, TalesItems.staff_apprentice_light,
                TalesItems.staff_advanced_light, TalesItems.staff_master_light, Element.HEALING);
    }

    private static void registerStaffRecipes(Item novice, Item apprentice, Item advanced, Item master,
                                             Element element) {
        ItemStack crystal = new ItemStack(WizardryItems.magic_crystal, 1, element.ordinal());
        String suffix = element == Element.MAGIC ? "magic" : "light";

        // The novice staff uses the same basic arcane materials as a novice wand.
        shapedRecipe(novice, "  S", " F ", "X  ",
                'S', Items.STICK, 'F', WizardryItems.magic_silk, 'X', crystal);

        // Higher tiers are crafted by upgrading the preceding staff with the
        // corresponding Arcane Tome and a stronger magical focus.
        shapelessRecipe(apprentice, "staff_apprentice_" + suffix,
                Ingredient.fromItem(novice),
                Ingredient.fromStacks(new ItemStack(WizardryItems.arcane_tome, 1, Tier.APPRENTICE.ordinal())),
                Ingredient.fromItem(WizardryItems.crystal_shard));
        shapelessRecipe(advanced, "staff_advanced_" + suffix,
                Ingredient.fromItem(apprentice),
                Ingredient.fromStacks(new ItemStack(WizardryItems.arcane_tome, 1, Tier.ADVANCED.ordinal())),
                Ingredient.fromItem(WizardryItems.grand_crystal));
        shapelessRecipe(master, "staff_master_" + suffix,
                Ingredient.fromItem(advanced),
                Ingredient.fromStacks(new ItemStack(WizardryItems.arcane_tome, 1, Tier.MASTER.ordinal())),
                Ingredient.fromItem(WizardryItems.astral_diamond));
    }

    public static void shapedRecipe(Item result, @Nonnull Object... recipe) {
        GameRegistry.addShapedRecipe(new ResourceLocation(WizardryTales.MODID, result.getUnlocalizedName()),
                new ResourceLocation(WizardryTales.MODID), new ItemStack(result, 1), recipe);
    }

    public static void shapedRecipe(ItemStack result, @Nonnull Object... recipe) {
        GameRegistry.addShapedRecipe(new ResourceLocation(WizardryTales.MODID, result.getUnlocalizedName()),
                new ResourceLocation(WizardryTales.MODID), result, recipe);
    }

    public static void shapelessRecipe(Item result, @Nonnull Ingredient... recipe) {
        shapelessRecipe(result, result.getUnlocalizedName(), recipe);
    }

    public static void shapelessRecipe(Item result, String recipeName, @Nonnull Ingredient... recipe) {
        GameRegistry.addShapelessRecipe(new ResourceLocation(WizardryTales.MODID, recipeName),
                new ResourceLocation(WizardryTales.MODID), new ItemStack(result, 1), recipe);
    }

    public static void shapelessRecipe(ItemStack result, @Nonnull Ingredient... recipe) {
        GameRegistry.addShapelessRecipe(new ResourceLocation(WizardryTales.MODID, result.getUnlocalizedName()),
                new ResourceLocation(WizardryTales.MODID), result, recipe);
    }

    public static void shapelessRecipe(ItemStack result, String recipeName, @Nonnull Ingredient... recipe) {
        GameRegistry.addShapelessRecipe(new ResourceLocation(WizardryTales.MODID, recipeName),
                new ResourceLocation(WizardryTales.MODID), result, recipe);
    }
}
