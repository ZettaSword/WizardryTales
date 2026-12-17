package astramusfate.wizardry_tales.spells;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.entity.EntityManaBomb;
import astramusfate.wizardry_tales.entity.projectile.EntityAdvancedWaterArrow;
import astramusfate.wizardry_tales.entity.projectile.EntityWaterArrow;
import astramusfate.wizardry_tales.registry.TalesItems;
import astramusfate.wizardry_tales.spells.list.*;
import electroblob.wizardry.entity.projectile.EntitySmokeBomb;
import electroblob.wizardry.registry.Spells;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.spell.SpellProjectile;
import electroblob.wizardry.spell.SpellArrow;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.registries.IForgeRegistry;

import javax.annotation.Nonnull;

@GameRegistry.ObjectHolder(WizardryTales.MODID)
@Mod.EventBusSubscriber
public class TalesSpells {
    @Nonnull
    @SuppressWarnings("ConstantConditions")
    private static <T> T placeholder() {
        return null;
    }

    public static final Spell water_healing = placeholder();
    public static final Spell great_water_healing = placeholder();
    public static final Spell wind_cut = placeholder();
    public static final Spell wind_slash = placeholder();
    public static final Spell necro_attack = placeholder();

    public static final Spell vile_blood = placeholder();

    //1.4.0!
    public static final Spell entangle = placeholder();
    public static final Spell summon_ember = placeholder();
    public static final Spell leaf_disguise = placeholder();
    public static final Spell burning_disease = placeholder();
    public static final Spell blooming = placeholder();
    public static final Spell binding = placeholder();
    public static final Spell conjure_ice_halberd = placeholder();
    public static final Spell storm_armour = placeholder();

    //2.0.0
    public static final Spell mantis_agility = placeholder();
    public static final Spell mana_bomb = placeholder();
    public static final Spell teleportation_curse = placeholder();

    //2.2.6
    public static final Spell allocate = placeholder();
    public static final Spell permanent_mind_control = placeholder();
    public static final Spell alohomora = placeholder();
    public static final Spell melt = placeholder();
    public static final Spell melting_point = placeholder();
    public static final Spell repel_water = placeholder();
    public static final Spell charm = placeholder();
    public static final Spell water_arrow = placeholder();
    public static final Spell advanced_water_arrow = placeholder();

    // Additional spells ported from the supplied source archive.
    public static final Spell chain_shackles = placeholder();
    public static final Spell combustion_ray = placeholder();
    public static final Spell cryo_lash = placeholder();
    public static final Spell danger_sense = placeholder();
    public static final Spell deaths_pact = placeholder();
    public static final Spell frigid_halo = placeholder();
    public static final Spell frozen_echo = placeholder();
    public static final Spell ghastly_visage = placeholder();
    public static final Spell grasping_roots = placeholder();
    public static final Spell lava_lure = placeholder();
    public static final Spell magnetize = placeholder();
    public static final Spell mana_loop = placeholder();
    public static final Spell mimic = placeholder();
    public static final Spell mind_jab = placeholder();
    public static final Spell natures_bane = placeholder();
    public static final Spell natures_gift = placeholder();
    public static final Spell portable_arcane = placeholder();
    public static final Spell ravine = placeholder();
    public static final Spell soul_burn = placeholder();
    public static final Spell soul_harvest = placeholder();
    public static final Spell spirit_bond = placeholder();
    public static final Spell thorn_armor = placeholder();
    public static final Spell umbra_sphere = placeholder();
    public static final Spell voidbolt = placeholder();
    public static final Spell void_walk = placeholder();
    public static final Spell voltaic_step = placeholder();
    public static final Spell wildfire_surge = placeholder();

    @SubscribeEvent
    public static void register(RegistryEvent.Register<Spell> event) {
        IForgeRegistry<Spell> reg = event.getRegistry();
        //Wind Spells
        if (!Tales.spells.spells) return;
        reg.register(new WindCut());
        reg.register(new WindSlash());

        reg.register(new Meow());
        reg.register(new WaterHealing());
        reg.register(new EarthBending());
        reg.register(new NecroAttackSpell());
        reg.register(new GreaterWaterHealing());


        //1.4.0!
        reg.register(new Entangle());
        reg.register(new SummonEmber());
        reg.register(new LeafDisguise());
        reg.register(new BurningDisease());
        reg.register(new Blooming());
        reg.register(new Binding());
        reg.register(new ConjureIceHalberd());
        reg.register(new StormArmour());

        //2.0.0!
        reg.register(new MantisAgility());
        reg.register(new TeleportationCurse());
        reg.register(new SpellProjectile<EntityManaBomb>(WizardryTales.MODID, "mana_bomb", EntityManaBomb::new) {
            @Override
            public boolean applicableForItem(Item item) {
                return item == TalesItems.tales_book || item == TalesItems.tales_scroll;
            }
        }.addProperties(Spell.BLAST_RADIUS, Spell.EFFECT_DURATION).soundValues(0.5f, 0.4f, 0.2f));


        //2.2.6
        reg.register(new Allocate());

        //2.2.7
        reg.register(new PermanentMindControl());
        reg.register(new Steal());
        reg.register(new Alohomora());
        reg.register(new Melt());
        reg.register(new MeltingPoint());

        reg.register(new RepelWater());
        reg.register(new Phasing());
        reg.register(new VoidPath());
        reg.register(new Charm());

        reg.register(new SpellArrow<EntityWaterArrow>(WizardryTales.MODID, "water_arrow", EntityWaterArrow::new) {
            @Override
            public boolean applicableForItem(Item item) {
                return item == TalesItems.tales_book || item == TalesItems.tales_scroll;
            }
        }.addProperties(Spell.DAMAGE).soundValues(1, 1.4f, 0.4f));
        reg.register(new SpellArrow<EntityAdvancedWaterArrow>(WizardryTales.MODID, "advanced_water_arrow", EntityAdvancedWaterArrow::new) {
            @Override
            public boolean applicableForItem(Item item) {
                return item == TalesItems.tales_book || item == TalesItems.tales_scroll;
            }
        }.addProperties(Spell.DAMAGE).soundValues(1, 1.4f, 0.4f));

        reg.register(new ChainShackles());
        reg.register(new CombustionRay());
        reg.register(new CryoLash());
        reg.register(new DangerSense());
        reg.register(new DeathsPact());
        reg.register(new FrigidHalo());
        reg.register(new FrozenEcho());
        reg.register(new GhastlyVisage());
        reg.register(new GraspingRoots());
        reg.register(new LavaLure());
        reg.register(new Magnetize());
        reg.register(new ManaLoop());
        reg.register(new Mimic());
        reg.register(new MindJab());
        reg.register(new NaturesBane());
        reg.register(new NaturesGift());
        reg.register(new PortableArcane());
        reg.register(new Ravine());
        reg.register(new SoulBurn());
        reg.register(new SoulHarvest());
        reg.register(new SpiritBond());
        reg.register(new ThornArmor());
        reg.register(new UmbraSphere());
        reg.register(new Voidbolt());
        reg.register(new VoidWalk());
        reg.register(new VoltaicStep());
        reg.register(new WildfireSurge());
    }

    public static Spell getSpell(String modid, String spell_id) {
        ResourceLocation id = new ResourceLocation(modid, spell_id);
        if (Spell.registry.containsKey(id)) {
            return Spell.registry.getValue(id);
        }
        return Spells.none;
    }

    public static Spell getSpell(String spell_id) {
        ResourceLocation id = new ResourceLocation(WizardryTales.MODID, spell_id);
        if (Spell.registry.containsKey(id)) {
            return Spell.registry.getValue(id);
        }
        return Spells.none;
    }

}
