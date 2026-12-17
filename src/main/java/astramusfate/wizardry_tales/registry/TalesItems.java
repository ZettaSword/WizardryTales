package astramusfate.wizardry_tales.registry;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.entity.mount.EntityWitchBroom;
import astramusfate.wizardry_tales.items.*;
import net.minecraft.inventory.EntityEquipmentSlot;
import astramusfate.wizardry_tales.items.artefacts.ChantingCloak;
import astramusfate.wizardry_tales.items.artefacts.ChantingRing;
import astramusfate.wizardry_tales.items.artefacts.DemonicSeal;
import astramusfate.wizardry_tales.items.artefacts.InfusableArtefact;
import astramusfate.wizardry_tales.items.artefacts.IceHalberd;
import astramusfate.wizardry_tales.items.artefacts.RingOfCondensing;
import astramusfate.wizardry_tales.items.artefacts.RingOfExtraction;
import astramusfate.wizardry_tales.items.artefacts.RingOfPerfectionist;
import astramusfate.wizardry_tales.items.artefacts.SummonEmpowermentArtefact;
import astramusfate.wizardry_tales.items.artefacts.TenebriaCrown;
import astramusfate.wizardry_tales.items.rituals.*;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.constants.Tier;
import electroblob.wizardry.item.ItemArtefact;
import electroblob.wizardry.item.ItemBlockMultiTextured;
import electroblob.wizardry.registry.WizardryTabs;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.client.renderer.block.model.ModelBakery;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemSword;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.registries.IForgeRegistry;

import javax.annotation.Nonnull;
import java.util.Objects;

@GameRegistry.ObjectHolder(WizardryTales.MODID)
@Mod.EventBusSubscriber
public final class TalesItems {

    private TalesItems() {
    } // No instances!

    @Nonnull
    @SuppressWarnings("ConstantConditions")
    private static <T> T placeholder() {
        return null;
    }

    @GameRegistry.ObjectHolder("chant_upgrade_range")
    public static final Item chant_upgrade_range = placeholder();
    @GameRegistry.ObjectHolder("chant_upgrade_power")
    public static final Item chant_upgrade_power = placeholder();
    @GameRegistry.ObjectHolder("chant_upgrade_duration")
    public static final Item chant_upgrade_duration = placeholder();
    @GameRegistry.ObjectHolder("chant_upgrade_delay")
    public static final Item chant_upgrade_delay = placeholder();
    @GameRegistry.ObjectHolder("chant_upgrade_count")
    public static final Item chant_upgrade_count = placeholder();

    @GameRegistry.ObjectHolder("tales_book")
    public static final Item tales_book = placeholder();

    @GameRegistry.ObjectHolder("tales_scroll")
    public static final Item tales_scroll = placeholder();

    @GameRegistry.ObjectHolder("chanting_scroll")
    public static final Item chanting_scroll = placeholder();
    @GameRegistry.ObjectHolder("chant_starting_trader")
    public static final Item chant_starting_trader = placeholder();

    @GameRegistry.ObjectHolder("raw_silentstone")
    public static final Item raw_silentstone = placeholder();
    @GameRegistry.ObjectHolder("silentstone_ingot")
    public static final Item silentstone_ingot = placeholder();
    @GameRegistry.ObjectHolder("silentstone_helmet")
    public static final Item silentstone_helmet = placeholder();
    @GameRegistry.ObjectHolder("silentstone_chestplate")
    public static final Item silentstone_chestplate = placeholder();
    @GameRegistry.ObjectHolder("silentstone_leggings")
    public static final Item silentstone_leggings = placeholder();
    @GameRegistry.ObjectHolder("silentstone_boots")
    public static final Item silentstone_boots = placeholder();
    @GameRegistry.ObjectHolder("silentstone_pickaxe")
    public static final Item silentstone_pickaxe = placeholder();
    @GameRegistry.ObjectHolder("silentstone_shovel")
    public static final Item silentstone_shovel = placeholder();
    @GameRegistry.ObjectHolder("silentstone_axe")
    public static final Item silentstone_axe = placeholder();
    @GameRegistry.ObjectHolder("silentstone_hoe")
    public static final Item silentstone_hoe = placeholder();
    @GameRegistry.ObjectHolder("silentstone_sword")
    public static final Item silentstone_sword = placeholder();
    @GameRegistry.ObjectHolder("silentstone_bow")
    public static final Item silentstone_bow = placeholder();
    @GameRegistry.ObjectHolder("nullification_shield")
    public static final Item nullification_shield = placeholder();
    @GameRegistry.ObjectHolder("chanter_helmet")
    public static final Item chanter_helmet = placeholder();
    @GameRegistry.ObjectHolder("chanter_chestplate")
    public static final Item chanter_chestplate = placeholder();
    @GameRegistry.ObjectHolder("chanter_leggings")
    public static final Item chanter_leggings = placeholder();
    @GameRegistry.ObjectHolder("chanter_boots")
    public static final Item chanter_boots = placeholder();
    @GameRegistry.ObjectHolder("chanter_pickaxe")
    public static final Item chanter_pickaxe = placeholder();
    @GameRegistry.ObjectHolder("chanter_shovel")
    public static final Item chanter_shovel = placeholder();
    @GameRegistry.ObjectHolder("chanter_axe")
    public static final Item chanter_axe = placeholder();
    @GameRegistry.ObjectHolder("chanter_hoe")
    public static final Item chanter_hoe = placeholder();
    @GameRegistry.ObjectHolder("chanter_sword")
    public static final Item chanter_sword = placeholder();
    @GameRegistry.ObjectHolder("chanter_bow")
    public static final Item chanter_bow = placeholder();
    @GameRegistry.ObjectHolder("chanter_shield")
    public static final Item chanter_shield = placeholder();
    @GameRegistry.ObjectHolder("silence_pendant")
    public static final Item silence_pendant = placeholder();

    //public static final Item arcana_book = placeholder();

    // Artefacts
    @GameRegistry.ObjectHolder("ring_poison_entangle")
    public static final Item ring_poison_entangle = placeholder();
    @GameRegistry.ObjectHolder("ring_protector")
    public static final Item ring_protector = placeholder();
    @GameRegistry.ObjectHolder("ring_new_moon")
    public static final Item ring_new_moon = placeholder();

    @GameRegistry.ObjectHolder("amulet_petal_blooming")
    public static final Item amulet_petal_blooming = placeholder();

    @GameRegistry.ObjectHolder("artefact_earth")
    public static final Item artefact_earth = placeholder();

    @GameRegistry.ObjectHolder("ice_halberd")
    public static final Item ice_halberd = placeholder();

    @GameRegistry.ObjectHolder("casting_ring")
    public static final Item casting_ring = placeholder();
    @GameRegistry.ObjectHolder("casting_amulet")
    public static final Item casting_amulet = placeholder();
    @GameRegistry.ObjectHolder("infusable_ring")
    public static final Item infusable_ring = placeholder();
    @GameRegistry.ObjectHolder("casting_cloak")
    public static final Item casting_cloak = placeholder();
    @GameRegistry.ObjectHolder("artifice_sphere")
    public static final Item artifice_sphere = placeholder();
    @GameRegistry.ObjectHolder("blood_chains")
    public static final Item blood_chains = placeholder();
    @GameRegistry.ObjectHolder("angel_art")
    public static final Item angel_art = placeholder();
    @GameRegistry.ObjectHolder("chanting_cloak")
    public static final Item chanting_cloak = placeholder();

    @GameRegistry.ObjectHolder("chanting_ring")
    public static final Item chanting_ring = placeholder();

    @GameRegistry.ObjectHolder("tenebria_crown")
    public static final Item tenebria_crown = placeholder();

    // Items
    @GameRegistry.ObjectHolder("mana_bomb")
    public static final Item mana_bomb = placeholder();

    @GameRegistry.ObjectHolder("dull_ring")
    public static final Item dull_ring = placeholder();

    @GameRegistry.ObjectHolder("ring_of_condensing")
    public static final Item ring_of_condensing = placeholder();
    @GameRegistry.ObjectHolder("ring_of_extraction")
    public static final Item ring_of_extraction = placeholder();
    @GameRegistry.ObjectHolder("ring_of_perfectionist")
    public static final Item ring_of_perfectionist = placeholder();
    @GameRegistry.ObjectHolder("demonic_seal")
    public static final Item demonic_seal = placeholder();
    @GameRegistry.ObjectHolder("summon_empowerment")
    public static final Item summon_empowerment = placeholder();
    @GameRegistry.ObjectHolder("flying_carpet")
    public static final Item flying_carpet = placeholder();
    @GameRegistry.ObjectHolder("wooden_witch_broom")
    public static final Item wooden_witch_broom = placeholder();
    @GameRegistry.ObjectHolder("golden_witch_broom")
    public static final Item golden_witch_broom = placeholder();
    @GameRegistry.ObjectHolder("iron_witch_broom")
    public static final Item iron_witch_broom = placeholder();
    @GameRegistry.ObjectHolder("diamond_witch_broom")
    public static final Item diamond_witch_broom = placeholder();
    @GameRegistry.ObjectHolder("candle")
    public static final Item candle = placeholder();

    @GameRegistry.ObjectHolder("chanting_stone")
    public static final Item chanting_stone = placeholder();

    @GameRegistry.ObjectHolder("small_pool_flask")
    public static final Item small_pool_flask = placeholder();
    @GameRegistry.ObjectHolder("medium_pool_flask")
    public static final Item medium_pool_flask = placeholder();
    @GameRegistry.ObjectHolder("large_pool_flask")
    public static final Item large_pool_flask = placeholder();

    @GameRegistry.ObjectHolder("mana_dust")
    public static final Item mana_dust = placeholder();

    @GameRegistry.ObjectHolder("infinite_summon")
    public static final Item infinite_summon = placeholder();

    @GameRegistry.ObjectHolder("tenebria_cookie")
    public static final Item tenebria_cookie = placeholder();

    @GameRegistry.ObjectHolder("status_page")
    public static final Item status_page = placeholder();

    /** Casting Items **/

    /**
     * Staffs
     **/
    @GameRegistry.ObjectHolder("staff_novice_magic")
    public static final Item staff_novice_magic = placeholder();
    @GameRegistry.ObjectHolder("staff_apprentice_magic")
    public static final Item staff_apprentice_magic = placeholder();
    @GameRegistry.ObjectHolder("staff_advanced_magic")
    public static final Item staff_advanced_magic = placeholder();
    @GameRegistry.ObjectHolder("staff_master_magic")
    public static final Item staff_master_magic = placeholder();

    @GameRegistry.ObjectHolder("staff_novice_light")
    public static final Item staff_novice_light = placeholder();
    @GameRegistry.ObjectHolder("staff_apprentice_light")
    public static final Item staff_apprentice_light = placeholder();
    @GameRegistry.ObjectHolder("staff_advanced_light")
    public static final Item staff_advanced_light = placeholder();
    @GameRegistry.ObjectHolder("staff_master_light")
    public static final Item staff_master_light = placeholder();

    /**
     * Grimoires
     **/
    @GameRegistry.ObjectHolder("grimoire_novice")
    public static final Item grimoire_novice = placeholder();
    @GameRegistry.ObjectHolder("grimoire_apprentice")
    public static final Item grimoire_apprentice = placeholder();
    @GameRegistry.ObjectHolder("grimoire_advanced")
    public static final Item grimoire_advanced = placeholder();
    @GameRegistry.ObjectHolder("grimoire_master")
    public static final Item grimoire_master = placeholder();

    @GameRegistry.ObjectHolder("grimoire_novice_fire")
    public static final Item grimoire_novice_fire = placeholder();
    @GameRegistry.ObjectHolder("grimoire_apprentice_fire")
    public static final Item grimoire_apprentice_fire = placeholder();
    @GameRegistry.ObjectHolder("grimoire_advanced_fire")
    public static final Item grimoire_advanced_fire = placeholder();
    @GameRegistry.ObjectHolder("grimoire_master_fire")
    public static final Item grimoire_master_fire = placeholder();

    @GameRegistry.ObjectHolder("grimoire_novice_ice")
    public static final Item grimoire_novice_ice = placeholder();
    @GameRegistry.ObjectHolder("grimoire_apprentice_ice")
    public static final Item grimoire_apprentice_ice = placeholder();
    @GameRegistry.ObjectHolder("grimoire_advanced_ice")
    public static final Item grimoire_advanced_ice = placeholder();
    @GameRegistry.ObjectHolder("grimoire_master_ice")
    public static final Item grimoire_master_ice = placeholder();

    @GameRegistry.ObjectHolder("grimoire_novice_nature")
    public static final Item grimoire_novice_nature = placeholder();
    @GameRegistry.ObjectHolder("grimoire_apprentice_nature")
    public static final Item grimoire_apprentice_nature = placeholder();
    @GameRegistry.ObjectHolder("grimoire_advanced_nature")
    public static final Item grimoire_advanced_nature = placeholder();
    @GameRegistry.ObjectHolder("grimoire_master_nature")
    public static final Item grimoire_master_nature = placeholder();

    @GameRegistry.ObjectHolder("grimoire_novice_thunder")
    public static final Item grimoire_novice_thunder = placeholder();
    @GameRegistry.ObjectHolder("grimoire_apprentice_thunder")
    public static final Item grimoire_apprentice_thunder = placeholder();
    @GameRegistry.ObjectHolder("grimoire_advanced_thunder")
    public static final Item grimoire_advanced_thunder = placeholder();
    @GameRegistry.ObjectHolder("grimoire_master_thunder")
    public static final Item grimoire_master_thunder = placeholder();

    @GameRegistry.ObjectHolder("grimoire_novice_darkness")
    public static final Item grimoire_novice_darkness = placeholder();
    @GameRegistry.ObjectHolder("grimoire_apprentice_darkness")
    public static final Item grimoire_apprentice_darkness = placeholder();
    @GameRegistry.ObjectHolder("grimoire_advanced_darkness")
    public static final Item grimoire_advanced_darkness = placeholder();
    @GameRegistry.ObjectHolder("grimoire_master_darkness")
    public static final Item grimoire_master_darkness = placeholder();

    @GameRegistry.ObjectHolder("grimoire_novice_light")
    public static final Item grimoire_novice_light = placeholder();
    @GameRegistry.ObjectHolder("grimoire_apprentice_light")
    public static final Item grimoire_apprentice_light = placeholder();
    @GameRegistry.ObjectHolder("grimoire_advanced_light")
    public static final Item grimoire_advanced_light = placeholder();
    @GameRegistry.ObjectHolder("grimoire_master_light")
    public static final Item grimoire_master_light = placeholder();

    @GameRegistry.ObjectHolder("grimoire_novice_sorcery")
    public static final Item grimoire_novice_sorcery = placeholder();
    @GameRegistry.ObjectHolder("grimoire_apprentice_sorcery")
    public static final Item grimoire_apprentice_sorcery = placeholder();
    @GameRegistry.ObjectHolder("grimoire_advanced_sorcery")
    public static final Item grimoire_advanced_sorcery = placeholder();
    @GameRegistry.ObjectHolder("grimoire_master_sorcery")
    public static final Item grimoire_master_sorcery = placeholder();

    /**
     * Magic Wands
     **/
    @GameRegistry.ObjectHolder("m_wand_novice")
    public static final Item wand_novice = placeholder();
    @GameRegistry.ObjectHolder("m_wand_apprentice")
    public static final Item wand_apprentice = placeholder();
    @GameRegistry.ObjectHolder("m_wand_advanced")
    public static final Item wand_advanced = placeholder();
    @GameRegistry.ObjectHolder("m_wand_master")
    public static final Item wand_master = placeholder();

    @GameRegistry.ObjectHolder("m_wand_novice_fire")
    public static final Item wand_novice_fire = placeholder();
    @GameRegistry.ObjectHolder("m_wand_apprentice_fire")
    public static final Item wand_apprentice_fire = placeholder();
    @GameRegistry.ObjectHolder("m_wand_advanced_fire")
    public static final Item wand_advanced_fire = placeholder();
    @GameRegistry.ObjectHolder("m_wand_master_fire")
    public static final Item wand_master_fire = placeholder();

    @GameRegistry.ObjectHolder("m_wand_novice_ice")
    public static final Item wand_novice_ice = placeholder();
    @GameRegistry.ObjectHolder("m_wand_apprentice_ice")
    public static final Item wand_apprentice_ice = placeholder();
    @GameRegistry.ObjectHolder("m_wand_advanced_ice")
    public static final Item wand_advanced_ice = placeholder();
    @GameRegistry.ObjectHolder("m_wand_master_ice")
    public static final Item wand_master_ice = placeholder();

    @GameRegistry.ObjectHolder("m_wand_novice_nature")
    public static final Item wand_novice_nature = placeholder();
    @GameRegistry.ObjectHolder("m_wand_apprentice_nature")
    public static final Item wand_apprentice_nature = placeholder();
    @GameRegistry.ObjectHolder("m_wand_advanced_nature")
    public static final Item wand_advanced_nature = placeholder();
    @GameRegistry.ObjectHolder("m_wand_master_nature")
    public static final Item wand_master_nature = placeholder();

    @GameRegistry.ObjectHolder("m_wand_novice_thunder")
    public static final Item wand_novice_thunder = placeholder();
    @GameRegistry.ObjectHolder("m_wand_apprentice_thunder")
    public static final Item wand_apprentice_thunder = placeholder();
    @GameRegistry.ObjectHolder("m_wand_advanced_thunder")
    public static final Item wand_advanced_thunder = placeholder();
    @GameRegistry.ObjectHolder("m_wand_master_thunder")
    public static final Item wand_master_thunder = placeholder();

    @GameRegistry.ObjectHolder("m_wand_novice_darkness")
    public static final Item wand_novice_darkness = placeholder();
    @GameRegistry.ObjectHolder("m_wand_apprentice_darkness")
    public static final Item wand_apprentice_darkness = placeholder();
    @GameRegistry.ObjectHolder("m_wand_advanced_darkness")
    public static final Item wand_advanced_darkness = placeholder();
    @GameRegistry.ObjectHolder("m_wand_master_darkness")
    public static final Item wand_master_darkness = placeholder();

    @GameRegistry.ObjectHolder("m_wand_novice_light")
    public static final Item wand_novice_light = placeholder();
    @GameRegistry.ObjectHolder("m_wand_apprentice_light")
    public static final Item wand_apprentice_light = placeholder();
    @GameRegistry.ObjectHolder("m_wand_advanced_light")
    public static final Item wand_advanced_light = placeholder();
    @GameRegistry.ObjectHolder("m_wand_master_light")
    public static final Item wand_master_light = placeholder();

    @GameRegistry.ObjectHolder("m_wand_novice_sorcery")
    public static final Item wand_novice_sorcery = placeholder();
    @GameRegistry.ObjectHolder("m_wand_apprentice_sorcery")
    public static final Item wand_apprentice_sorcery = placeholder();
    @GameRegistry.ObjectHolder("m_wand_advanced_sorcery")
    public static final Item wand_advanced_sorcery = placeholder();
    @GameRegistry.ObjectHolder("m_wand_master_sorcery")
    public static final Item wand_master_sorcery = placeholder();

    // Rituals
    @GameRegistry.ObjectHolder("ritual_ring_of_fire")
    public static final Item ritual_ring_of_fire = placeholder();

    @GameRegistry.ObjectHolder("ritual_midnight_trading")
    public static final Item ritual_midnight_trading = placeholder();

    @GameRegistry.ObjectHolder("ritual_remnant_fire")
    public static final Item ritual_remnant_fire = placeholder();

    @GameRegistry.ObjectHolder("ritual_of_forest_life")
    public static final Item ritual_of_forest_life = placeholder();

    @GameRegistry.ObjectHolder("ritual_of_mountain_living")
    public static final Item ritual_of_mountain_living = placeholder();

    @GameRegistry.ObjectHolder("ritual_of_lust")
    public static final Item ritual_of_lust = placeholder();

    @GameRegistry.ObjectHolder("ritual_of_succubus")
    public static final Item ritual_of_succubus = placeholder();

    @GameRegistry.ObjectHolder("ritual_of_humanity")
    public static final Item ritual_of_humanity = placeholder();

    @GameRegistry.ObjectHolder("ritual_of_dryad")
    public static final Item ritual_of_dryad = placeholder();
    @GameRegistry.ObjectHolder("ritual_of_dragonborn") public static final Item ritual_of_dragonborn = placeholder();
    @GameRegistry.ObjectHolder("ritual_of_werewolf") public static final Item ritual_of_werewolf = placeholder();
    @GameRegistry.ObjectHolder("ritual_of_lich") public static final Item ritual_of_lich = placeholder();
    @GameRegistry.ObjectHolder("ritual_of_forest_fairy") public static final Item ritual_of_forest_fairy = placeholder();
    @GameRegistry.ObjectHolder("ritual_of_shadow") public static final Item ritual_of_shadow = placeholder();
    @GameRegistry.ObjectHolder("ritual_of_slime") public static final Item ritual_of_slime = placeholder();
    @GameRegistry.ObjectHolder("ritual_of_infernal") public static final Item ritual_of_infernal = placeholder();
    @GameRegistry.ObjectHolder("ritual_of_tideborn") public static final Item ritual_of_tideborn = placeholder();
    @GameRegistry.ObjectHolder("ritual_of_stoneborn") public static final Item ritual_of_stoneborn = placeholder();
    @GameRegistry.ObjectHolder("ritual_of_aetherborn") public static final Item ritual_of_aetherborn = placeholder();
    @GameRegistry.ObjectHolder("ritual_of_sylvan") public static final Item ritual_of_sylvan = placeholder();
    @GameRegistry.ObjectHolder("ritual_of_voidborn") public static final Item ritual_of_voidborn = placeholder();
    @GameRegistry.ObjectHolder("ritual_of_crystallian") public static final Item ritual_of_crystallian = placeholder();
    @GameRegistry.ObjectHolder("ritual_of_zephyr") public static final Item ritual_of_zephyr = placeholder();
    @GameRegistry.ObjectHolder("ritual_of_changeling") public static final Item ritual_of_changeling = placeholder();
    @GameRegistry.ObjectHolder("ritual_of_frostborn") public static final Item ritual_of_frostborn = placeholder();

    @SubscribeEvent
    public static void register(RegistryEvent.Register<Item> event) {

        IForgeRegistry<Item> reg = event.getRegistry();

        registerItem(reg, "chant_upgrade_range", new TalesWandUpgrade(TalesTabs.Chants));
        registerItem(reg, "chant_upgrade_power", new TalesWandUpgrade(TalesTabs.Chants));
        registerItem(reg, "chant_upgrade_duration", new TalesWandUpgrade(TalesTabs.Chants));
        registerItem(reg, "chant_upgrade_delay", new TalesWandUpgrade(TalesTabs.Chants));
        registerItem(reg, "chant_upgrade_count", new TalesWandUpgrade(TalesTabs.Chants));
        registerItem(reg, "raw_silentstone", new Item().setCreativeTab(TalesTabs.Items));
        registerItem(reg, "silentstone_ingot", new Item().setCreativeTab(TalesTabs.Items));
        reg.register(new ItemSilentstoneArmor("silentstone_helmet", EntityEquipmentSlot.HEAD));
        reg.register(new ItemSilentstoneArmor("silentstone_chestplate", EntityEquipmentSlot.CHEST));
        reg.register(new ItemSilentstoneArmor("silentstone_leggings", EntityEquipmentSlot.LEGS));
        reg.register(new ItemSilentstoneArmor("silentstone_boots", EntityEquipmentSlot.FEET));
        registerItem(reg, "silentstone_pickaxe", new ItemSilentstonePickaxe());
        registerItem(reg, "silentstone_shovel", new ItemSpade(ItemSilentstoneToolMaterial.MATERIAL)
                .setCreativeTab(TalesTabs.Items));
        registerItem(reg, "silentstone_axe", new ItemSilentstoneAxe());
        registerItem(reg, "silentstone_hoe", new ItemHoe(ItemSilentstoneToolMaterial.MATERIAL)
                .setCreativeTab(TalesTabs.Items));
        registerItem(reg, "silentstone_sword", new ItemSword(ItemSilentstoneToolMaterial.MATERIAL)
                .setCreativeTab(TalesTabs.Items));
        reg.register(new ItemSilentstoneBow());
        reg.register(new ItemNullificationShield());
        reg.register(new SilentstonePendant());
        reg.register(new ItemChanterArmor("chanter_helmet", EntityEquipmentSlot.HEAD));
        reg.register(new ItemChanterArmor("chanter_chestplate", EntityEquipmentSlot.CHEST));
        reg.register(new ItemChanterArmor("chanter_leggings", EntityEquipmentSlot.LEGS));
        reg.register(new ItemChanterArmor("chanter_boots", EntityEquipmentSlot.FEET));
        registerItem(reg, "chanter_pickaxe", new ItemChanterPickaxe());
        registerItem(reg, "chanter_shovel", new ItemSpade(ItemChanterToolMaterial.MATERIAL)
                .setCreativeTab(TalesTabs.Items));
        registerItem(reg, "chanter_axe", new ItemChanterAxe());
        registerItem(reg, "chanter_hoe", new ItemHoe(ItemChanterToolMaterial.MATERIAL)
                .setCreativeTab(TalesTabs.Items));
        registerItem(reg, "chanter_sword", new ItemSword(ItemChanterToolMaterial.MATERIAL)
                .setCreativeTab(TalesTabs.Items));
        reg.register(new ItemChanterBow());
        reg.register(new ItemChanterShield());

        registerItem(reg, "small_pool_flask", new ItemPoolFlask(ItemPoolFlask.Size.SMALL));
        registerItem(reg, "medium_pool_flask", new ItemPoolFlask(ItemPoolFlask.Size.MEDIUM));
        registerItem(reg, "large_pool_flask", new ItemPoolFlask(ItemPoolFlask.Size.LARGE));

        reg.register(new TalesBook());
        reg.register(new TalesScroll());
        reg.register(new ItemChantingScroll());
        reg.register(new ChantStartingTrader());
        reg.register(new ArtificeSphere());
        // Artefacts
        reg.register(new TalesArtefact("artefact_earth", EnumRarity.RARE, ItemArtefact.Type.AMULET));
        reg.register(new TalesArtefact("amulet_petal_blooming", EnumRarity.UNCOMMON, ItemArtefact.Type.AMULET));
        reg.register(new TalesArtefact("ring_protector", EnumRarity.RARE, ItemArtefact.Type.RING));
        reg.register(new TalesArtefact("ring_new_moon", EnumRarity.COMMON, ItemArtefact.Type.RING));
        reg.register(new TalesArtefact("ring_poison_entangle", EnumRarity.RARE, ItemArtefact.Type.RING));
        reg.register(new TalesArtefact("casting_ring", EnumRarity.EPIC, ItemArtefact.Type.RING));
        reg.register(new TalesArtefact("blood_chains", EnumRarity.RARE, ItemArtefact.Type.AMULET));
        reg.register(new TalesArtefact("angel_art", EnumRarity.EPIC, ItemArtefact.Type.AMULET));
        reg.register(new InfusableArtefact("casting_amulet", baubles.api.BaubleType.AMULET));
        reg.register(new InfusableArtefact("infusable_ring", baubles.api.BaubleType.RING));
        reg.register(new InfusableArtefact("casting_cloak", baubles.api.BaubleType.BODY));

        // For artefacts creation
        reg.register(new TalesArtefact("dull_ring", EnumRarity.COMMON, ItemArtefact.Type.RING));
        reg.register(new ChantingCloak("chanting_cloak"));
        reg.register(new ChantingRing("chanting_ring", EnumRarity.COMMON, ItemArtefact.Type.RING));
        reg.register(new TenebriaCrown());

        reg.register(new IceHalberd());
        registerItem(reg, "mana_bomb", new ItemManaBomb());
        registerItem(reg, "chanting_stone", new ItemTales(16));
        registerItem(reg, "mana_dust", new ItemManaDust());
        registerItem(reg, "infinite_summon", new ItemInfiniteSummon());
        reg.register(new ItemTenebriaCookie());
        registerItem(reg, "status_page", new ItemTales(1));

        reg.register(new RingOfCondensing());
        reg.register(new RingOfExtraction());
        reg.register(new RingOfPerfectionist());
        reg.register(new DemonicSeal());
        reg.register(new SummonEmpowermentArtefact());
        reg.register(new ItemFlyingCarpet());
        reg.register(new ItemWitchBroom("wooden_witch_broom", EntityWitchBroom.BroomTier.WOODEN));
        reg.register(new ItemWitchBroom("golden_witch_broom", EntityWitchBroom.BroomTier.GOLDEN));
        reg.register(new ItemWitchBroom("iron_witch_broom", EntityWitchBroom.BroomTier.IRON));
        reg.register(new ItemWitchBroom("diamond_witch_broom", EntityWitchBroom.BroomTier.DIAMOND));
        reg.register(new ItemBlock(TalesBlocks.candle).setRegistryName(TalesBlocks.candle.getRegistryName()));
        registerItemBlock(reg, TalesBlocks.silentstone_ore);
        registerItemBlock(reg, TalesBlocks.silentstone_block);
        registerItemBlock(reg, TalesBlocks.silence_obelisk);
        registerItemBlock(reg, TalesBlocks.spatial_anchor);

        registerSpellcastingItems(reg);
        //2.2.6
        //2.2.7
        registerRituals(reg);

        //registerItem(registry, "arcana_book", new ItemArcanaBook());
    }

    @SubscribeEvent
    @SideOnly(Side.CLIENT)
    public static void onRegistryModel(ModelRegistryEvent e) {

        registerItemModel(tales_book);
        registerItemModel(tales_scroll);
        registerItemModel(chanting_scroll);
        registryModel(chant_starting_trader);
        registryModel(raw_silentstone);
        registryModel(silentstone_ingot);
        registryModel(silentstone_pickaxe);
        registryModel(silentstone_shovel);
        registryModel(silentstone_axe);
        registryModel(silentstone_hoe);
        registryModel(silentstone_sword);
        registryModel(silentstone_bow);
        registryModel(chanter_helmet);
        registryModel(chanter_chestplate);
        registryModel(chanter_leggings);
        registryModel(chanter_boots);
        registryModel(chanter_pickaxe);
        registryModel(chanter_shovel);
        registryModel(chanter_axe);
        registryModel(chanter_hoe);
        registryModel(chanter_sword);
        registryModel(chanter_bow);
        registryModel(chanter_shield);

        //Artefacts
        registryModel(ring_protector);
        registryModel(ring_new_moon);
        registryModel(ring_poison_entangle);
        registryModel(casting_ring);
        registryModel(casting_amulet);
        registryModel(infusable_ring);
        registryModel(casting_cloak);
        registryModel(artifice_sphere);
        registryModel(blood_chains);
        registryModel(angel_art);
        registryModel(chanting_cloak);
        registryModel(chanting_ring);
        registryModel(tenebria_crown);

        registryModel(amulet_petal_blooming);

        registryModel(artefact_earth);

        registryModel(ice_halberd);

        registryModel(mana_bomb);
        registryModel(dull_ring);
        registryModel(ring_of_condensing);
        registryModel(ring_of_extraction);
        registryModel(ring_of_perfectionist);
        registryModel(demonic_seal);
        registryModel(summon_empowerment);
        registryModel(flying_carpet);
        registryModel(wooden_witch_broom);
        registryModel(golden_witch_broom);
        registryModel(iron_witch_broom);
        registryModel(diamond_witch_broom);
        registryModel(candle);
        registryModel(chanting_stone);

        registryModel(small_pool_flask);
        registryModel(medium_pool_flask);
        registryModel(large_pool_flask);

        registryModel(mana_dust);
        registryModel(infinite_summon);
        registryModel(tenebria_cookie);
        registryModel(status_page);

        registerSpellcastingItemsModels();
        registerRitualsModels();
    }

    @SubscribeEvent
    @SideOnly(Side.CLIENT)
    public static void onItemColors(ColorHandlerEvent.Item event) {
        event.getItemColors().registerItemColorHandler(
                (stack, tintIndex) -> tintIndex == 0 ? ItemSilentstoneToolMaterial.COLOR : 0xFFFFFF,
                silentstone_pickaxe, silentstone_shovel, silentstone_axe, silentstone_hoe,
                silentstone_sword, silentstone_bow);
        event.getItemColors().registerItemColorHandler(
                (stack, tintIndex) -> tintIndex == 0 ? ItemChanterToolMaterial.COLOR : 0xFFFFFF,
                chanter_pickaxe, chanter_shovel, chanter_axe, chanter_hoe,
                chanter_sword, chanter_bow);
    }

    public static void registerSpellcastingItems(IForgeRegistry<Item> reg) {
        //Artefacts

        //reg.register(new MagicArtefact("three_casting", EnumRarity.RARE, Type.AMULET));

        reg.register(new ItemGrimoire("grimoire_novice", Tier.NOVICE, Element.MAGIC));
        reg.register(new ItemGrimoire("grimoire_apprentice", Tier.APPRENTICE, Element.MAGIC));
        reg.register(new ItemGrimoire("grimoire_advanced", Tier.ADVANCED, Element.MAGIC));
        reg.register(new ItemGrimoire("grimoire_master", Tier.MASTER, Element.MAGIC));

        reg.register(new ItemGrimoire("grimoire_novice_fire", Tier.NOVICE, Element.FIRE));
        reg.register(new ItemGrimoire("grimoire_apprentice_fire", Tier.APPRENTICE, Element.FIRE));
        reg.register(new ItemGrimoire("grimoire_advanced_fire", Tier.ADVANCED, Element.FIRE));
        reg.register(new ItemGrimoire("grimoire_master_fire", Tier.MASTER, Element.FIRE));

        reg.register(new ItemGrimoire("grimoire_novice_ice", Tier.NOVICE, Element.ICE));
        reg.register(new ItemGrimoire("grimoire_apprentice_ice", Tier.APPRENTICE, Element.ICE));
        reg.register(new ItemGrimoire("grimoire_advanced_ice", Tier.ADVANCED, Element.ICE));
        reg.register(new ItemGrimoire("grimoire_master_ice", Tier.MASTER, Element.ICE));

        reg.register(new ItemGrimoire("grimoire_novice_nature", Tier.NOVICE, Element.EARTH));
        reg.register(new ItemGrimoire("grimoire_apprentice_nature", Tier.APPRENTICE, Element.EARTH));
        reg.register(new ItemGrimoire("grimoire_advanced_nature", Tier.ADVANCED, Element.EARTH));
        reg.register(new ItemGrimoire("grimoire_master_nature", Tier.MASTER, Element.EARTH));

        reg.register(new ItemGrimoire("grimoire_novice_thunder", Tier.NOVICE, Element.LIGHTNING));
        reg.register(new ItemGrimoire("grimoire_apprentice_thunder", Tier.APPRENTICE, Element.LIGHTNING));
        reg.register(new ItemGrimoire("grimoire_advanced_thunder", Tier.ADVANCED, Element.LIGHTNING));
        reg.register(new ItemGrimoire("grimoire_master_thunder", Tier.MASTER, Element.LIGHTNING));

        reg.register(new ItemGrimoire("grimoire_novice_darkness", Tier.NOVICE, Element.NECROMANCY));
        reg.register(new ItemGrimoire("grimoire_apprentice_darkness", Tier.APPRENTICE, Element.NECROMANCY));
        reg.register(new ItemGrimoire("grimoire_advanced_darkness", Tier.ADVANCED, Element.NECROMANCY));
        reg.register(new ItemGrimoire("grimoire_master_darkness", Tier.MASTER, Element.NECROMANCY));

        reg.register(new ItemGrimoire("grimoire_novice_light", Tier.NOVICE, Element.HEALING));
        reg.register(new ItemGrimoire("grimoire_apprentice_light", Tier.APPRENTICE, Element.HEALING));
        reg.register(new ItemGrimoire("grimoire_advanced_light", Tier.ADVANCED, Element.HEALING));
        reg.register(new ItemGrimoire("grimoire_master_light", Tier.MASTER, Element.HEALING));

        reg.register(new ItemGrimoire("grimoire_novice_sorcery", Tier.NOVICE, Element.SORCERY));
        reg.register(new ItemGrimoire("grimoire_apprentice_sorcery", Tier.APPRENTICE, Element.SORCERY));
        reg.register(new ItemGrimoire("grimoire_advanced_sorcery", Tier.ADVANCED, Element.SORCERY));
        reg.register(new ItemGrimoire("grimoire_master_sorcery", Tier.MASTER, Element.SORCERY));

        reg.register(new SimpleCastingDevice(Tier.NOVICE, Element.MAGIC, "m_wand_novice"));
        reg.register(new SimpleCastingDevice(Tier.APPRENTICE, Element.MAGIC, "m_wand_apprentice"));
        reg.register(new SimpleCastingDevice(Tier.ADVANCED, Element.MAGIC, "m_wand_advanced"));
        reg.register(new SimpleCastingDevice(Tier.MASTER, Element.MAGIC, "m_wand_master"));

        reg.register(new SimpleCastingDevice(Tier.NOVICE, Element.FIRE, "m_wand_novice_fire"));
        reg.register(new SimpleCastingDevice(Tier.APPRENTICE, Element.FIRE, "m_wand_apprentice_fire"));
        reg.register(new SimpleCastingDevice(Tier.ADVANCED, Element.FIRE, "m_wand_advanced_fire"));
        reg.register(new SimpleCastingDevice(Tier.MASTER, Element.FIRE, "m_wand_master_fire"));

        reg.register(new SimpleCastingDevice(Tier.NOVICE, Element.ICE, "m_wand_novice_ice"));
        reg.register(new SimpleCastingDevice(Tier.APPRENTICE, Element.ICE, "m_wand_apprentice_ice"));
        reg.register(new SimpleCastingDevice(Tier.ADVANCED, Element.ICE, "m_wand_advanced_ice"));
        reg.register(new SimpleCastingDevice(Tier.MASTER, Element.ICE, "m_wand_master_ice"));

        reg.register(new SimpleCastingDevice(Tier.NOVICE, Element.EARTH, "m_wand_novice_nature"));
        reg.register(new SimpleCastingDevice(Tier.APPRENTICE, Element.EARTH, "m_wand_apprentice_nature"));
        reg.register(new SimpleCastingDevice(Tier.ADVANCED, Element.EARTH, "m_wand_advanced_nature"));
        reg.register(new SimpleCastingDevice(Tier.MASTER, Element.EARTH, "m_wand_master_nature"));

        reg.register(new SimpleCastingDevice(Tier.NOVICE, Element.LIGHTNING, "m_wand_novice_thunder"));
        reg.register(new SimpleCastingDevice(Tier.APPRENTICE, Element.LIGHTNING, "m_wand_apprentice_thunder"));
        reg.register(new SimpleCastingDevice(Tier.ADVANCED, Element.LIGHTNING, "m_wand_advanced_thunder"));
        reg.register(new SimpleCastingDevice(Tier.MASTER, Element.LIGHTNING, "m_wand_master_thunder"));

        reg.register(new SimpleCastingDevice(Tier.NOVICE, Element.NECROMANCY, "m_wand_novice_darkness"));
        reg.register(new SimpleCastingDevice(Tier.APPRENTICE, Element.NECROMANCY, "m_wand_apprentice_darkness"));
        reg.register(new SimpleCastingDevice(Tier.ADVANCED, Element.NECROMANCY, "m_wand_advanced_darkness"));
        reg.register(new SimpleCastingDevice(Tier.MASTER, Element.NECROMANCY, "m_wand_master_darkness"));

        reg.register(new SimpleCastingDevice(Tier.NOVICE, Element.HEALING, "m_wand_novice_light"));
        reg.register(new SimpleCastingDevice(Tier.APPRENTICE, Element.HEALING, "m_wand_apprentice_light"));
        reg.register(new SimpleCastingDevice(Tier.ADVANCED, Element.HEALING, "m_wand_advanced_light"));
        reg.register(new SimpleCastingDevice(Tier.MASTER, Element.HEALING, "m_wand_master_light"));

        reg.register(new SimpleCastingDevice(Tier.NOVICE, Element.SORCERY, "m_wand_novice_sorcery"));
        reg.register(new SimpleCastingDevice(Tier.APPRENTICE, Element.SORCERY, "m_wand_apprentice_sorcery"));
        reg.register(new SimpleCastingDevice(Tier.ADVANCED, Element.SORCERY, "m_wand_advanced_sorcery"));
        reg.register(new SimpleCastingDevice(Tier.MASTER, Element.SORCERY, "m_wand_master_sorcery"));

        reg.register(new ItemStaff(Tier.NOVICE, Element.MAGIC, "staff_novice_magic"));
        reg.register(new ItemStaff(Tier.APPRENTICE, Element.MAGIC, "staff_apprentice_magic"));
        reg.register(new ItemStaff(Tier.ADVANCED, Element.MAGIC, "staff_advanced_magic"));
        reg.register(new ItemStaff(Tier.MASTER, Element.MAGIC, "staff_master_magic"));

        reg.register(new ItemStaff(Tier.NOVICE, Element.HEALING, "staff_novice_light"));
        reg.register(new ItemStaff(Tier.APPRENTICE, Element.HEALING, "staff_apprentice_light"));
        reg.register(new ItemStaff(Tier.ADVANCED, Element.HEALING, "staff_advanced_light"));
        reg.register(new ItemStaff(Tier.MASTER, Element.HEALING, "staff_master_light"));

    }

    public static void registerSpellcastingItemsModels() {
        // Grimoires
        registryModel(grimoire_novice);
        //grimoire_novice.setTileEntityItemStackRenderer(new ItemGrimoireRender());
        registryModel(grimoire_apprentice);
        registryModel(grimoire_advanced);
        registryModel(grimoire_master);

        registryModel(grimoire_novice_fire);
        registryModel(grimoire_apprentice_fire);
        registryModel(grimoire_advanced_fire);
        registryModel(grimoire_master_fire);

        registryModel(grimoire_novice_ice);
        registryModel(grimoire_apprentice_ice);
        registryModel(grimoire_advanced_ice);
        registryModel(grimoire_master_ice);

        registryModel(grimoire_novice_nature);
        registryModel(grimoire_apprentice_nature);
        registryModel(grimoire_advanced_nature);
        registryModel(grimoire_master_nature);

        registryModel(grimoire_novice_thunder);
        registryModel(grimoire_apprentice_thunder);
        registryModel(grimoire_advanced_thunder);
        registryModel(grimoire_master_thunder);

        registryModel(grimoire_novice_darkness);
        registryModel(grimoire_apprentice_darkness);
        registryModel(grimoire_advanced_darkness);
        registryModel(grimoire_master_darkness);

        registryModel(grimoire_novice_light);
        registryModel(grimoire_apprentice_light);
        registryModel(grimoire_advanced_light);
        registryModel(grimoire_master_light);

        registryModel(grimoire_novice_sorcery);
        registryModel(grimoire_apprentice_sorcery);
        registryModel(grimoire_advanced_sorcery);
        registryModel(grimoire_master_sorcery);

        // Wands
        registryModel(wand_novice);
        registryModel(wand_apprentice);
        registryModel(wand_advanced);
        registryModel(wand_master);

        registryModel(wand_novice_fire);
        registryModel(wand_apprentice_fire);
        registryModel(wand_advanced_fire);
        registryModel(wand_master_fire);

        registryModel(wand_novice_ice);
        registryModel(wand_apprentice_ice);
        registryModel(wand_advanced_ice);
        registryModel(wand_master_ice);

        registryModel(wand_novice_nature);
        registryModel(wand_apprentice_nature);
        registryModel(wand_advanced_nature);
        registryModel(wand_master_nature);

        registryModel(wand_novice_thunder);
        registryModel(wand_apprentice_thunder);
        registryModel(wand_advanced_thunder);
        registryModel(wand_master_thunder);

        registryModel(wand_novice_darkness);
        registryModel(wand_apprentice_darkness);
        registryModel(wand_advanced_darkness);
        registryModel(wand_master_darkness);

        registryModel(wand_novice_light);
        registryModel(wand_apprentice_light);
        registryModel(wand_advanced_light);
        registryModel(wand_master_light);

        registryModel(wand_novice_sorcery);
        registryModel(wand_apprentice_sorcery);
        registryModel(wand_advanced_sorcery);
        registryModel(wand_master_sorcery);

        // Staffs
        registryModel(staff_novice_magic);
        registryModel(staff_apprentice_magic);
        registryModel(staff_advanced_magic);
        registryModel(staff_master_magic);

        registryModel(staff_novice_light);
        registryModel(staff_apprentice_light);
        registryModel(staff_advanced_light);
        registryModel(staff_master_light);
    }

    // Rituals!
    public static void registerRituals(IForgeRegistry<Item> reg) {
        //2.2.6
        reg.register(new RitualRingOfFire("ring_of_fire"));
        reg.register(new RitualMidnightTrading("midnight_trading"));
        //2.2.7
        reg.register(new RitualRemnantFire("remnant_fire"));
        reg.register(new RitualOfForestLife("of_forest_life"));
        reg.register(new RitualOfMountainLiving("of_mountain_living"));
        //2.2.8
        reg.register(new RitualOfLust("of_lust"));
        reg.register(new RitualOfVampirism("of_succubus"));
        reg.register(new RitualOfHumanity("of_humanity"));
        reg.register(new RitualOfDryad("of_dryad"));
        reg.register(new RitualOfRace("of_dragonborn", "dragonborn", Element.FIRE,
                Items.BONE, Items.BEEF, Items.CHAINMAIL_CHESTPLATE, Items.FIRE_CHARGE));
        reg.register(new RitualOfRace("of_werewolf", "werewolf", Element.EARTH,
                Items.BONE, Items.ROTTEN_FLESH, Items.RABBIT_HIDE, Items.LEAD, Items.CLOCK, Items.COMPASS));
        reg.register(new RitualOfRace("of_lich", "lich", Element.NECROMANCY,
                Items.NETHER_STAR, Items.GHAST_TEAR, Items.ROTTEN_FLESH));
        reg.register(new RitualOfRace("of_forest_fairy", "forest_fairy", Element.EARTH,
                Items.FEATHER, Items.SUGAR, Items.WHEAT_SEEDS, Item.getItemFromBlock(Blocks.RED_FLOWER)));
        reg.register(new RitualOfRace("of_shadow", "shadow", Element.MAGIC,
                Items.ENDER_PEARL, Items.ENDER_EYE, Item.getItemFromBlock(Blocks.OBSIDIAN)));
        reg.register(new RitualOfRace("of_slime", "slime", Element.EARTH,
                Items.SLIME_BALL, Item.getItemFromBlock(Blocks.SLIME_BLOCK), Items.MAGMA_CREAM, Items.WATER_BUCKET));
        reg.register(new RitualOfRace("of_infernal", "infernal", Element.FIRE,
                Items.BLAZE_POWDER, Items.MAGMA_CREAM, Items.FIRE_CHARGE, Item.getItemFromBlock(Blocks.OBSIDIAN)));
        reg.register(new RitualOfRace("of_tideborn", "tideborn", Element.EARTH,
                Items.PRISMARINE_CRYSTALS, Items.WATER_BUCKET, Item.getItemFromBlock(Blocks.SPONGE), Items.FISH));
        reg.register(new RitualOfRace("of_stoneborn", "stoneborn", Element.EARTH,
                Item.getItemFromBlock(Blocks.IRON_BLOCK), Item.getItemFromBlock(Blocks.STONE), Items.DIAMOND, Items.REDSTONE));
        reg.register(new RitualOfRace("of_aetherborn", "aetherborn", Element.MAGIC,
                Items.NETHER_STAR, Items.GLOWSTONE_DUST, Items.ENDER_PEARL, Items.ENCHANTED_BOOK));
        reg.register(new RitualOfRace("of_sylvan", "sylvan", Element.EARTH,
                Item.getItemFromBlock(Blocks.SAPLING), Item.getItemFromBlock(Blocks.VINE), Items.EMERALD, Items.GOLDEN_APPLE));
        reg.register(new RitualOfRace("of_voidborn", "voidborn", Element.SORCERY,
                Items.CHORUS_FRUIT, Items.ENDER_PEARL, Item.getItemFromBlock(Blocks.END_STONE), Items.DRAGON_BREATH));
        reg.register(new RitualOfRace("of_crystallian", "crystallian", Element.MAGIC,
                Items.QUARTZ, Items.DIAMOND, Items.EMERALD, Items.GLOWSTONE_DUST));
        reg.register(new RitualOfRace("of_zephyr", "zephyr", Element.EARTH,
                Items.FEATHER, Items.GHAST_TEAR, Items.STRING, Items.QUARTZ));
        reg.register(new RitualOfRace("of_changeling", "changeling", Element.MAGIC,
                Items.SLIME_BALL, Items.FERMENTED_SPIDER_EYE, Items.NAME_TAG));
        reg.register(new RitualOfRace("of_frostborn", "frostborn", Element.ICE,
                Item.getItemFromBlock(Blocks.PACKED_ICE), Item.getItemFromBlock(Blocks.SNOW), Items.QUARTZ, Items.SNOWBALL));
    }

    private static void registerRitualsModels() {
        registryModel(ritual_ring_of_fire);
        registryModel(ritual_midnight_trading);
        registryModel(ritual_remnant_fire);
        registryModel(ritual_of_forest_life);
        registryModel(ritual_of_mountain_living);
        registryModel(ritual_of_lust);
        registryModel(ritual_of_succubus);
        registryModel(ritual_of_humanity);
        registryModel(ritual_of_dryad);
        registryModel(ritual_of_dragonborn); registryModel(ritual_of_werewolf); registryModel(ritual_of_lich);
        registryModel(ritual_of_forest_fairy); registryModel(ritual_of_shadow); registryModel(ritual_of_slime);
        registryModel(ritual_of_infernal); registryModel(ritual_of_tideborn); registryModel(ritual_of_stoneborn);
        registryModel(ritual_of_aetherborn); registryModel(ritual_of_sylvan); registryModel(ritual_of_voidborn);
        registryModel(ritual_of_crystallian); registryModel(ritual_of_zephyr); registryModel(ritual_of_changeling);
        registryModel(ritual_of_frostborn);
    }

    //---------------------------------------------------------------------------
    // below registry methods are courtesy of EB
    public static void registerItem(IForgeRegistry<Item> registry, String name, Item item) {
        registerItem(registry, name, item, false);
    }

    // below registry methods are courtesy of EB
    public static void registerItem(IForgeRegistry<Item> registry, String name, String modid, Item item) {
        registerItem(registry, name, modid, item, false);
    }

    public static void registerItem(IForgeRegistry<Item> registry, String name, Item item, boolean setTabIcon) {
        item.setRegistryName(WizardryTales.MODID, name);
        item.setUnlocalizedName(WizardryTales.MODID + ":" + name);
        //item.setRegistryName(item.getRegistryName().toString());
        registry.register(item);

        if (setTabIcon && item.getCreativeTab() instanceof WizardryTabs.CreativeTabSorted) {
            ((WizardryTabs.CreativeTabSorted) item.getCreativeTab()).setIconItem(new ItemStack(item));
        }

        if (item.getCreativeTab() instanceof WizardryTabs.CreativeTabListed) {
            ((WizardryTabs.CreativeTabListed) item.getCreativeTab()).order.add(item);
        }
    }

    public static void registerItem(IForgeRegistry<Item> registry, String modid, String name, Item item, boolean setTabIcon) {
        item.setRegistryName(modid, name);
        item.setRegistryName(Objects.requireNonNull(item.getRegistryName()).toString());
        registry.register(item);

        if (setTabIcon && item.getCreativeTab() instanceof WizardryTabs.CreativeTabSorted) {
            ((WizardryTabs.CreativeTabSorted) item.getCreativeTab()).setIconItem(new ItemStack(item));
        }

        if (item.getCreativeTab() instanceof WizardryTabs.CreativeTabListed) {
            ((WizardryTabs.CreativeTabListed) item.getCreativeTab()).order.add(item);
        }
    }

    private static void registerItemBlock(IForgeRegistry<Item> registry, Block block) {
        Item itemblock = new ItemBlock(block).setRegistryName(Objects.requireNonNull(block.getRegistryName()));
        registry.register(itemblock);
    }

    private static void registerItemBlock(IForgeRegistry<Item> registry, Block block, Item itemblock) {
        itemblock.setRegistryName(Objects.requireNonNull(block.getRegistryName()));
        registry.register(itemblock);
    }

    private static void registerItemModel(Item item) {
        ModelBakery.registerItemVariants(item, new ModelResourceLocation(Objects.requireNonNull(item.getRegistryName()), "inventory"));
        ModelLoader.setCustomMeshDefinition(item, s -> new ModelResourceLocation(item.getRegistryName(), "inventory"));
    }

    @SideOnly(Side.CLIENT)
    private static void registryModel(Item item) {
        final ResourceLocation regName = item.getRegistryName();
        assert regName != null;
        final ModelResourceLocation mrl = new ModelResourceLocation(regName, "inventory");
        ModelBakery.registerItemVariants(item, mrl);
        ModelLoader.setCustomModelResourceLocation(item, 0, mrl);
    }

    @SideOnly(Side.CLIENT)
    private static void registryModel(Item item, String regMame) {
        item.setRegistryName(regMame);
        item.setUnlocalizedName(regMame);
        final ResourceLocation regName = item.getRegistryName();
        assert regName != null;
        final ModelResourceLocation mrl = new ModelResourceLocation(regName, "inventory");
        ModelBakery.registerItemVariants(item, mrl);
        ModelLoader.setCustomModelResourceLocation(item, 0, mrl);
    }

    /**
     * Registers the given ItemBlock for the given block, with the same registry name as that block. This
     * also automatically adds it to the order list for its creative tab if that tab is a {@link WizardryTabs.CreativeTabListed},
     * meaning the order can be defined simply by the order in which the items are registered in this class.
     */
    private static void registerItemBlock(IForgeRegistry<Item> registry, String name, Block block, ItemBlock itemblock) {
        // We don't need to keep a reference to the ItemBlock
        itemblock.setRegistryName(WizardryTales.MODID, name);
        registry.register(itemblock);

        if (block.getCreativeTabToDisplayOn() instanceof WizardryTabs.CreativeTabListed) {
            ((WizardryTabs.CreativeTabListed) block.getCreativeTabToDisplayOn()).order.add(itemblock);
        }
    }

    private static void registerMultiTexturedItemBlock(IForgeRegistry<Item> registry, Block block, boolean separateNames, String... prefixes) {
        // We don't need to keep a reference to the ItemBlock
        Item itemblock = new ItemBlockMultiTextured(block, separateNames, prefixes).setRegistryName(Objects.requireNonNull(block.getRegistryName()));
        registry.register(itemblock);

        if (block.getCreativeTabToDisplayOn() instanceof WizardryTabs.CreativeTabListed) {
            ((WizardryTabs.CreativeTabListed) block.getCreativeTabToDisplayOn()).order.add(itemblock);
        }
    }
}
