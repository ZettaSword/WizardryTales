package astramusfate.wizardry_tales.data;

import astramusfate.wizardry_tales.WizardryTales;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.fml.common.registry.GameRegistry;

import java.util.Arrays;
import java.util.Locale;

@GameRegistry.ObjectHolder(WizardryTales.MODID)
@Config(modid = WizardryTales.MODID, type = Config.Type.INSTANCE, name = WizardryTales.CONFIG_FILE_NAME)
public class Tales {

    @Config.Comment("Mana Pool System, which makes player really become master wizard slowly!")
    @Config.Name("Player Mana System")
    public static ManaPoolSystem mp = new ManaPoolSystem();

    public static class ManaPoolSystem {
        @Config.Comment("If it is true - then mana pool exist")
        @Config.Name("0: Active")
        public boolean manaPool = true;

        @Config.Comment("If it is true - then we see mana pool as bar")
        @Config.Name("0: Bar")
        public boolean manaPoolBar = true;

        @Config.Comment("If it is true - then we see mana pool as a number")
        @Config.Name("0: Mana Amount")
        public boolean manaPoolNumber = true;

        @Config.Comment("Offset for Mana bar/numbers")
        @Config.Name("0: Mana X offset")
        public int manaPool_x = 90;

        @Config.Comment("Offset for Mana bar/numbers")
        @Config.Name("0: Mana Y offset")
        public int manaPool_y = -18;
        @Config.Comment("If it is true - then mana from wands when you cast spell - will not be used")
        @Config.Name("Is items mana not used anymore?")
        public boolean noMoreManaUse = false;
        @Config.Comment("If it is true - then casting cost bases on spell cost, if it's false - then it bases of spell tier")
        @Config.Name("Is casting Cost based on Spell Cost?")
        public boolean isCastingCostBased = true;

        @Config.Comment("If it is true - then if your mana is near 0, you'll get debuffs.")
        @Config.Name("Are you get debuff when mana is low? ")
        public boolean lowOnMana = false;
        @Config.RangeDouble(min = 0.0D)
        @Config.Comment({"Allows to change cost of using spells, by multiplying final cost on this value (cost * this)",
                "Cost of spell is calculated: this * (Spell-Tier * Spell-Tier)", "So setting it to 0.0 will make spellcasting not use Mana Pool at all"})
        @Config.Name("1: Spell Cost Multiplier")
        public double spell_multiplier = 1.0D;

        @Config.RangeDouble(min = 0.0D)
        @Config.Comment("Allows to change cost of using Chanting, by multiplying cost of each chant part on this value (cost * this)")
        @Config.Name("1: Chanting Cost Multiplier")
        public double chant_multiplier = 0.5D;

        @Config.RangeDouble(min = 1.0D)
        @Config.Comment("Max Mana in your pool available from the beginning. It'll grow as you cast spells up to Max. ")
        @Config.Name("1: Mana Pool Initial")
        public double initial = 50.0D;

        @Config.RangeDouble(min = 1.0D)
        @Config.Comment("Max Mana in your pool available at all. Can't be higher then this [value]")
        @Config.Name("1: Mana Pool Max")
        public double max = 2500.0D;

        @Config.RangeDouble(min = 0.0D)
        @Config.Comment({"Each successful cast increases Mana Pool, this way you can define how much Max mana added. Can't be higher then [Mana Pool Max]", "After successful cast, your progress is",
                "[This] * ([Progression Multiplier] * (spell-cost-for-pool / player-current-max-mana))"})
        @Config.Name("2: Mana Pool Progression")
        public double progression = 0.02D;

        @Config.RangeDouble(min = 1.0D)
        @Config.Comment({"Each successful cast increases Mana Pool, this way you can define how much Max mana added. Can't be higher then [Mana Pool Max]", "After successful cast, your progress is",
                "[This] * ([Progression Multiplier] * (spell-cost-for-pool / player-current-max-mana))"})
        @Config.Name("2: Mana Pool Progression Multiplier")
        public double progression_multiplier = 4.0D;

        @Config.RangeDouble(min = 0.0D)
        @Config.Comment("Each [Mana Pool Regeneration Frequency] seconds regenerates this [value] to your mana pool")
        @Config.Name("2: Mana Pool Regeneration")
        public double regeneration = 0.1D;

        @Config.RangeDouble(min = 0.0D)
        @Config.Comment("Max mana gained for each newly discovered spell")
        @Config.Name("2: Spell Discovery Mana")
        public double spell_discovery_mana = 5.0D;

        @Config.RangeDouble(min = 0.0D)
        @Config.Comment("Max mana gained for each newly unlocked chanting feature")
        @Config.Name("2: Chant Discovery Mana")
        public double chant_discovery_mana = 2.0D;

        @Config.RangeDouble(min = 0.0D)
        @Config.Comment("The maximum plus to your mana pool regen you can get. It scales of how close you are to Mana Pool Max")
        @Config.Name("2: Mana Pool Regeneration Bonus")
        public double bonus_regen = 1D;

        @Config.RangeDouble(min = 0.1D)
        @Config.Comment("Frequency of Mana Regeneration in seconds (0.5 = 10 ticks)")
        @Config.Name("2: Mana Pool Regeneration Seconds Frequency")
        public double seconds_frequency = 0.2D;

        @Config.RangeDouble(min = 0.0D)
        @Config.Comment("Spell Cost * This multiplier for Casting ring casting")
        @Config.Name("3: Casting Ring Cost Multiplier")
        public double casting_ring_cost = 1.0D;

        @Config.RangeInt(min = 0)
        @Config.Comment("Not to allow just spam too much with cast. 20 = 1 second")
        @Config.Name("3: Casting Ring Cooldown")
        public int casting_ring_cooldown = 20;

        @Config.RangeInt(min = 0)
        @Config.Comment("How much it gives mana upon usage?")
        @Config.Name("3: Mana Flask: Small")
        public int mana_flask_small = 75;

        @Config.RangeInt(min = 0)
        @Config.Comment("How much it gives mana upon usage?")
        @Config.Name("3: Mana Flask: Medium")
        public int mana_flask_medium = 350;

        @Config.RangeInt(min = 0)
        @Config.Comment("How much it gives mana upon usage?")
        @Config.Name("3: Mana Flask: Large")
        public int mana_flask_large = 1400;
    }

    @Config.Comment("Mana Pool System, which makes player not looks like master wizard from beginning!")
    @Config.Name("Visual Effects")
    public static VisualEffects effects = new VisualEffects();

    public static class VisualEffects {
        @Config.Comment("Will Visual Effects appear at all?")
        @Config.Name("0: Is Enabled?")
        public boolean enabled = true;

        @Config.Comment("Does circles appear on Summon of someone?")
        @Config.Name("1: On Summon")
        public boolean onSummon = true;

        @Config.Comment("Magical Circles that appear on continuous or charge-up-required spells")
        @Config.Name("1: Circles appearing on Long spells")
        public boolean long_spelled = true;

        @Config.Comment("Magical Circles that appear on continuous or charge-up-required spells")
        @Config.Name("1: Vertical Circles appearing on Long spells")
        public boolean vertical_long_spelled = true;

        @Config.Comment("When you use continuous spell - you'll see circle rotating")
        @Config.Name("1: Render Continuous Circles")
        public boolean rendered_circles = true;

        @Config.RangeDouble(min = 0.0D)
        @Config.Comment("Distance from the player to point where circle appears")
        @Config.Name("Vertical Circles Distance")
        public double look_distance = 2.5D;

        @Config.RangeDouble(min = 0.0D)
        @Config.Comment("Offset by Y from player foot to where circle appears")
        @Config.Name("Vertical Circles Y Offset")
        public double look_y_offset = 1.4D;

        @Config.RangeDouble(min = 0.0D)
        @Config.Comment("Offset by Y from player foot to where circle appears")
        @Config.Name("Circles Y Offset")
        public double y_offset = 0.0D;

        @Config.RangeDouble(min = 0.1, max = 20.0)
        @Config.Comment("Size of Circles created. Not related to Vertical ones")
        @Config.Name("Circles Size")
        public double circle_size = 2.0D;

        @Config.RangeDouble(min = 0.1, max = 20.0)
        @Config.Comment("Size of Vertical Circles created. Not related to not-Vertical ones")
        @Config.Name("Vertical Circles Size")
        public double vertical_circle_size = 1.0D;
    }

    @Config.Comment("Change their different options!")
    @Config.Name("Entities of Tales")
    public static Entities entities = new Entities();

    public static class Entities {

        @Config.Comment("Biomes where hostile Tales entities can't spawn in")
        @Config.Name("Restricted to spawn Biomes")
        public String[] mobSpawnBiomeBlacklist = new String[]{"mushroom_island", "mushroom_island_shore"};

        @Config.Comment("Dimensions where hostile Tales entities can spawn in")
        @Config.Name("Allowed to spawn Dimensions")
        public int[] mobSpawnDimensions = {0};
        @Config.RequiresMcRestart
        @Config.RangeInt(min = 0, max = 100)
        @Config.SlidingOption()
        @Config.Comment("Higher numbers mean more them will spawn. 5 is equivalent to witches, 100 is equivalent to zombies, skeletons and creepers. Set to 0 to disable spawning entirely.")
        @Config.Name("Mushroom: Spawnrate")
        public int mushroomSpawnRate = 50;

        @Config.RequiresMcRestart
        @Config.Comment("Biomes where they can spawn")
        @Config.Name("Mushroom: Allowed to spawn Biomes")
        public String[] mushroomBiomeWhitelist = new String[]{"roofed_forest", "mutated_roofed_forest", "mushroom_island", "mushroom_island_shore"};

        @Config.RequiresMcRestart
        @Config.RangeInt(min = 0, max = 100)
        @Config.SlidingOption()
        @Config.Comment("Higher numbers mean more them will spawn. 5 is equivalent to witches, 100 is equivalent to zombies, skeletons and creepers. Set to 0 to disable spawning entirely.")
        @Config.Name("Big Mushroom: Spawnrate")
        public int big_mushroomSpawnRate = 5;

        @Config.RequiresMcRestart
        @Config.Comment("Biomes where they can spawn")
        @Config.Name("Big Mushroom: Allowed to spawn Biomes")
        public String[] big_mushroomBiomeWhitelist = new String[]{"roofed_forest", "mutated_roofed_forest", "mushroom_island", "mushroom_island_shore"};

        @Config.RequiresMcRestart
        @Config.RangeInt(min = 0, max = 100)
        @Config.SlidingOption()
        @Config.Comment("Higher numbers mean more them will spawn. 5 is equivalent to witches, 100 is equivalent to zombies, skeletons and creepers. Set to 0 to disable spawning entirely.")
        @Config.Name("Envenomed Blade: Spawnrate")
        public int envenomed_bladeSpawnRate = 30;

        @Config.RequiresMcRestart
        @Config.Comment("Biomes where they can spawn")
        @Config.Name("Envenomed Blade: Allowed to spawn Biomes")
        public String[] envenomed_bladeBiomeWhitelist = new String[]{"roofed_forest", "mutated_roofed_forest", "swamp", "swampland", "mutated_swampland"};


        @Config.RequiresMcRestart
        @Config.RangeInt(min = 0, max = 100)
        @Config.SlidingOption()
        @Config.Comment("Higher numbers mean more them will spawn. 5 is equivalent to witches, 100 is equivalent to zombies, skeletons and creepers. Set to 0 to disable spawning entirely.")
        @Config.Name("Lightning Spiders Spawnrate")
        public int lightningSpiderSpawnRate = 10;

        @Config.Comment("Biomes where Elemental spiders can spawn")
        @Config.Name("Allowed to spawn Biomes for Elemental spiders")
        public String[] spidersSpawnBiomeWhitelist = new String[]{"plains", "forest", "forest_hills", "birch_forest_hills", "taiga_hills", "roofed_forest", "mutated_roofed_forest", "mutated_birch_forest", "mutated_forest", "birch_forest", "vampirism:vampireforest"};

        @Config.RequiresMcRestart
        @Config.RangeInt(min = 0, max = 100)
        @Config.SlidingOption()
        @Config.Comment("Higher numbers mean more them will spawn. 5 is equivalent to witches, 100 is equivalent to zombies, skeletons and creepers. Set to 0 to disable spawning entirely.")
        @Config.Name("Spellcasting Witch Spawnrate")
        public int spellWitchSpawnRate = 5;

        @Config.Comment("Biomes where Spellcasting Witch can spawn")
        @Config.Name("Allowed to spawn Biomes for Spellcasting Witch")
        public String[] spellWitchBiomeWhitelist = new String[]{"forest", "forest_hills", "birch_forest_hills", "taiga_hills", "roofed_forest", "mutated_roofed_forest", "mutated_birch_forest", "mutated_forest", "birch_forest", "vampirism:vampireforest", "swamp"};

        @Config.RequiresMcRestart
        @Config.RangeInt(min = 0, max = 100)
        @Config.SlidingOption()
        @Config.Comment("Higher numbers mean more them will spawn. 5 is equivalent to witches, 100 is equivalent to zombies, skeletons and creepers. Set to 0 to disable spawning entirely.")
        @Config.Name("Earth Wolf Spawnrate")
        public int earthWolfSpawnRate = 10;

        @Config.Comment("Biomes where Elemental wolfs can spawn")
        @Config.Name("Allowed to spawn Biomes for Earth wolfs")
        public String[] earthWolfsBiomeWhitelist = new String[]{"forest", "forest_hills", "birch_forest_hills", "taiga_hills", "roofed_forest", "mutated_roofed_forest", "mutated_birch_forest", "mutated_forest", "birch_forest"};

        @Config.RequiresMcRestart
        @Config.RangeInt(min = 0, max = 100)
        @Config.SlidingOption()
        @Config.Comment("Higher numbers mean more them will spawn. 5 is equivalent to witches, 100 is equivalent to zombies, skeletons and creepers. Set to 0 to disable spawning entirely.")
        @Config.Name("Thunder Wolf Spawnrate")
        public int thunderWolfSpawnRate = 10;

        @Config.Comment("Biomes where Elemental wolfs can spawn")
        @Config.Name("Allowed to spawn Biomes for Thunder wolfs")
        public String[] thunderWolfsBiomeWhitelist = new String[]{"forest", "forest_hills", "birch_forest_hills", "taiga_hills", "roofed_forest", "mutated_roofed_forest", "mutated_birch_forest", "mutated_forest", "birch_forest"};


        @Config.RequiresMcRestart
        @Config.RangeInt(min = 0, max = 100)
        @Config.SlidingOption()
        @Config.Comment("Higher numbers mean more them will spawn. 5 is equivalent to witches, 100 is equivalent to zombies, skeletons and creepers. Set to 0 to disable spawning entirely.")
        @Config.Name("Vampire Spawnrate")
        public int vampireSpawnRate = 5;

        @Config.Comment("Biomes where Vampires can spawn")
        @Config.Name("Allowed to spawn Biomes for Vampires")
        public String[] vampireBiomeWhitelist = new String[]{"plains", "forest", "forest_hills", "birch_forest_hills", "taiga_hills", "roofed_forest", "mutated_roofed_forest", "mutated_birch_forest", "mutated_forest", "birch_forest", "vampirism:vampireforest"};

    }

    @Config.Comment("Some things for balance")
    @Config.Name("Chanting")
    public static Chanting chanting = new Chanting();

    public static class Chanting {

        @Config.Name("Chant visuals enabled")
        @Config.Comment("Enables the synchronized geometric visual effects for successful Chanting powers.")
        public boolean chantVisualsEnabled = true;

        @Config.Name("Chant block surface visuals") public boolean chantVisualBlockOverlays = true;
        @Config.Name("Chant entity visuals") public boolean chantVisualEntityOverlays = true;
        @Config.Name("Chant item visuals") public boolean chantVisualItemOverlays = true;
        @Config.Name("Chant construct visuals") public boolean chantVisualConstructs = true;
        @Config.Name("Custom Chanting potion visuals")
        @Config.Comment("Legacy compatibility setting for retained power-specific status visuals. Apply uses vanilla potion swirls.")
        public boolean customChantPotionVisuals = true;
        @Config.Name("Chant activation animations") public boolean chantVisualActivations = true;
        @Config.Name("Animated Ignite flames")
        @Config.Comment("Uses layered rising flames for Chanting Ignite while keeping fire damage and spread behavior.")
        public boolean igniteFlameVisualsEnabled = false;
        @Config.Name("Maximum active Ignite flames")
        @Config.Comment("Capacity for active custom flames. Block flames are preserved independently from the general Chant visual cache.")
        @Config.RangeInt(min = 16, max = 32768)
        public int igniteFlameMaximumActive = 8192;
        @Config.Name("Maximum Ignite flame visual potency")
        @Config.RangeInt(min = 1, max = 10)
        public int igniteFlameMaximumPotency = 8;
        @Config.Name("Maximum Ignite block flame height")
        @Config.RangeDouble(min = 0.5D, max = 4.0D)
        public double igniteFlameMaximumHeight = 2.6D;
        @Config.Name("Maximum Ignite flame width")
        @Config.RangeDouble(min = 0.25D, max = 2.0D)
        public double igniteFlameMaximumWidth = 1.7D;
        @Config.Name("Ignite ember accents")
        public boolean igniteFlameEmbers = true;
        @Config.Name("Chant expiration animations") public boolean chantVisualExpirations = true;
        @Config.Name("Chant impact animations") public boolean chantVisualImpacts = true;
        @Config.Name("Chant emissive accents") public boolean chantVisualEmissive = true;
        @Config.Name("Chant spatial distortion") public boolean chantVisualSpatialDistortion = true;
        @Config.Name("Show Chant visuals in first person") public boolean chantVisualFirstPerson = true;
        @Config.Name("Fallback visual for unknown potion effects")
        @Config.Comment("If disabled, unregistered modded potion effects keep their gameplay but receive no custom Chanting overlay.")
        public boolean chantVisualUnknownPotionFallback = true;

        @Config.Name("Chant visual quality")
        @Config.Comment("0 minimal, 1 low, 2 medium, 3 high, 4 ultra. Controls detail and simultaneous visual budget.")
        @Config.RangeInt(min = 0, max = 4)
        public int chantVisualQuality = 2;

        @Config.Name("Chant visual render distance")
        @Config.RangeInt(min = 8, max = 128)
        public int chantVisualRenderDistance = 48;

        @Config.Name("Maximum active chant visuals")
        @Config.RangeInt(min = 16, max = 1024)
        public int chantVisualMaximumActive = 256;

        @Config.Name("Reduced chant visual flashing")
        @Config.Comment("Reduces brightness pulses and animation motion without changing gameplay.")
        public boolean chantVisualReducedFlashing = false;

        @Config.Name("Allow potion particles for Chanting effects")
        @Config.Comment("Compatibility option for non-Apply Chant effects. Apply keeps vanilla swirls unless off fx is used.")
        public boolean allowChantPotionParticles = true;

        @Config.Comment("If it is false - then chanting won't work. Same applies to artefacts made with it.")
        @Config.Name("0: Chanting is enabled?")
        public boolean chanting = true;

        @Config.Name("Enable Beam shape")
        @Config.Comment("Allows the sustained, actively aimed Beam Chanting shape.")
        public boolean beamEnabled = true;

        @Config.Name("Beam maximum channel duration (seconds)")
        @Config.RangeInt(min = 1, max = 3600)
        public int beamMaximumDurationSeconds = 120;

        @Config.Name("Beam default channel duration (seconds)")
        @Config.RangeInt(min = 1, max = 120)
        public int beamDefaultDurationSeconds = 30;

        @Config.Name("Portal minimum size scale")
        @Config.Comment("Minimum size multiplier for Chanting portals; size 2 keeps the original dimensions.")
        @Config.RangeDouble(min = 0.25D, max = 4.0D)
        public double portalMinimumSizeScale = 0.5D;

        @Config.Name("Portal maximum size scale")
        @Config.Comment("Maximum size multiplier for Chanting portals; size 2 keeps the original dimensions.")
        @Config.RangeDouble(min = 0.25D, max = 8.0D)
        public double portalMaximumSizeScale = 4.0D;

        @Config.Name("Portal maximum lifetime (seconds)")
        @Config.RangeInt(min = 1, max = 3600)
        public int portalMaximumLifetimeSeconds = 3600;

        @Config.Name("Unlinked portal lifetime (seconds)")
        @Config.Comment("Maximum time an unlinked, first-stage two-point portal remains available to its owner.")
        @Config.RangeInt(min = 30, max = 1800)
        public int portalPendingLifetimeSeconds = 300;

        @Config.Name("Maximum pending magical operations")
        @Config.Comment("Global saved-operation limit, including unfinished multi-chant portals.")
        @Config.RangeInt(min = 1, max = 256)
        public int pendingMagicMaximumOperations = 128;

        @Config.Name("Use prepared client worlds for Chanting portals")
        @Config.Comment("Reuse a validated preview, renderer and player on portal travel. Disable for compatibility with other world-switching mods.")
        public boolean portalPreparedWorldSwitching = true;

        @Config.Name("Render prepared portal crossings before confirmation")
        @Config.Comment("Display the live exit during a short network round trip. Gameplay always waits for server validation.")
        public boolean portalFramePrediction = true;

        @Config.Name("Portal prepared radius")
        @Config.Comment("Maximum chunk radius retained around a portal exit. A radius of 6 prepares at most 169 chunks per view.")
        @Config.RangeInt(min = 3, max = 6)
        public int portalPreparedRadius = 6;

        @Config.Name("Portal endpoint chunk limit")
        @Config.Comment("Maximum distinct endpoint chunks kept loaded while linked cross-dimensional portals exist.")
        @Config.RangeInt(min = 0, max = 128)
        public int portalEndpointChunkLimit = 16;

        @Config.Name("Portal destination chunks prepared per tick")
        @Config.Comment("Maximum number of chunks generated or streamed per active destination view on each server tick.")
        @Config.RangeInt(min = 1, max = 4)
        public int portalViewChunksPerTick = 3;

        @Config.Name("Portal chunk watches added per tick")
        @Config.Comment("Pace the server's ordinary chunk subscriptions around the prepared exit. Cold columns are queued one at a time.")
        @Config.RangeInt(min = 1, max = 32)
        public int portalWatchChunksPerTick = 8;

        @Config.Name("Maximum concurrent portal destination preparations")
        @Config.Comment("Bounds server chunk tickets and background portal destination preparation across all players.")
        @Config.RangeInt(min = 1, max = 16)
        public int portalViewMaximumActivePreparations = 4;

        @Config.Name("Maximum retained portal destinations per player")
        @Config.Comment("Keeps a bounded destination lease after crossing so the reverse portal can use its prepared world data.")
        @Config.RangeInt(min = 1, max = 4)
        public int portalViewMaximumRetainedLeasesPerPlayer = 2;

        @Config.Name("Maximum retained portal client worlds")
        @Config.Comment("Bounds client-side destination and return-preview WorldClient contexts. Lower this if memory is limited.")
        @Config.RangeInt(min = 1, max = 4)
        public int portalRetainedClientWorldLimit = 3;

        @Config.Name("Portal destination preparation lease (seconds)")
        @Config.Comment("How long an actively viewed portal keeps its bounded destination chunks loaded without a refresh request.")
        @Config.RangeInt(min = 5, max = 120)
        public int portalViewLeaseSeconds = 30;

        @Config.Name("Beam maximum range (blocks)")
        @Config.RangeInt(min = 4, max = 128)
        public int beamMaximumRange = 48;

        @Config.Name("Beam default interval (ticks)")
        @Config.RangeInt(min = 1, max = 1200)
        public int beamDefaultInterval = 20;

        @Config.Name("Beam minimum interval (ticks)")
        @Config.RangeInt(min = 1, max = 1200)
        public int beamMinimumInterval = 1;

        @Config.Name("Beam maximum interval (ticks)")
        @Config.RangeInt(min = 1, max = 1200)
        public int beamMaximumInterval = 1200;

        @Config.Name("Beam power-specific minimum intervals")
        @Config.Comment("Optional power=ticks limits, e.g. thunder=20,attack=5. Values can only raise the global minimum.")
        public String[] beamPowerMinimumIntervals = new String[]{"thunder=20", "attack=5", "break=5"};

        @Config.Name("Beam ticks per potency buildup level")
        @Config.RangeInt(min = 1, max = 1200)
        public int beamBuildupTicksPerPotency = 20;

        @Config.Name("Beam target interruption grace (ticks)")
        @Config.RangeInt(min = 0, max = 40)
        public int beamTargetInterruptionGraceTicks = 5;

        @Config.Name("Beam activation mana cost")
        @Config.RangeDouble(min = 0.0D, max = 10000.0D)
        public double beamActivationManaCost = 2.0D;

        @Config.Name("Beam channel mana cost per second")
        @Config.RangeDouble(min = 0.0D, max = 10000.0D)
        public double beamManaPerSecond = 1.0D;

        @Config.Name("Beam channel strain per second")
        @Config.Comment("Positive passive Chanting strain while a beam is active, including when it is aimed into empty space.")
        @Config.RangeDouble(min = 0.000001D, max = 1000.0D)
        public double beamStrainPerSecond = 0.15D;

        @Config.Name("Fly maximum duration (seconds)")
        @Config.RangeInt(min = 1, max = 3600)
        public int flyMaximumDurationSeconds = 600;

        @Config.Name("Fly activation mana cost")
        @Config.RangeDouble(min = 0.0D, max = 10000.0D)
        public double flyActivationManaCost = 8.0D;

        @Config.Name("Fly base speed")
        @Config.Comment("Magical flight movement speed in blocks per tick before the power parameter is added.")
        @Config.RangeDouble(min = 0.9D, max = 1.0D)
        public double flyBaseSpeed = 0.95D;

        @Config.Name("Fly speed per power")
        @Config.Comment("Added blocks per tick for each power level above one.")
        @Config.RangeDouble(min = 0.0D, max = 0.5D)
        public double flySpeedPerPower = 0.12D;

        @Config.Name("Fly maximum speed")
        @Config.RangeDouble(min = 0.9D, max = 1.5D)
        public double flyMaximumSpeed = 1.5D;

        @Config.Name("Fly acceleration per tick")
        @Config.RangeDouble(min = 0.001D, max = 0.25D)
        public double flyAccelerationPerTick = 0.08D;

        @Config.Name("Fly braking per tick")
        @Config.RangeDouble(min = 0.001D, max = 0.5D)
        public double flyBrakingPerTick = 0.14D;

        @Config.Name("Fly sustained strain per second")
        @Config.RangeDouble(min = 0.0D, max = 1000.0D)
        public double flyStrainPerSecond = 0.12D;

        @Config.Name("Fly hover strain multiplier")
        @Config.Comment("Multiplier for sustained Strain while hovering; moving quickly raises the workload toward full strain.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double flyHoverStrainMultiplier = 0.25D;

        @Config.Name("Beam per-application strain multiplier")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public double beamApplicationStrainMultiplier = 0.25D;

        @Config.Name("Beam visual thickness")
        @Config.RangeDouble(min = 0.01D, max = 0.5D)
        public double beamVisualThickness = 0.075D;

        @Config.Name("Beam visual tracking distance")
        @Config.RangeDouble(min = 8.0D, max = 128.0D)
        public double beamVisualTrackingDistance = 64.0D;

        @Config.Comment("Feature IDs disabled by /chanting disable. Use /chanting enable to restore them.")
        @Config.Name("Disabled chanting features")
        public String[] disabledPowers = new String[0];

        @Config.Comment("Starter word used to recognize chants. Players may also change this in the Chanting Codex.")
        @Config.Name("Chant starter word")
        public String keyword = "mana";

        @Config.Comment("You can use 'apply' action to apply to yourself or others potion effects")
        @Config.Name("Apply effect Blacklist")
        public String[] applyBlacklist = new String[]{"minecraft:instant_damage", "minecraft:instant_health",
                "wizardry_tales:magic_exhaust", "potioncore:flight", "potioncore:bless", "potioncore:chance",
                "potioncore:curse", "potioncore:explode", "potioncore:lightning", "potioncore:launch",
                "potioncore:invert", "wizardry_tales:charm"};

        @Config.Comment({"You can use 'apply' action to apply to yourself or others potion effects", "First is potion, second is minimal mana it requires to apply."})
        @Config.Name("Apply effect specific cost")
        public String[] applySpecificCost = new String[]{"wizardry_tales:phasing 30"};

        @Config.Comment("You can say 'summon' + minion id, to summon the minion you want")
        @Config.Name("Action: Minion Blacklist")
        public String[] minionBlacklist = new String[]{"example_modid:example_entry", "ebwizardry:example"};

        @Config.Comment("You can say 'summon' + construct id, to summon the construct you want")
        @Config.Name("Action: Construct Blacklist")
        public String[] constructBlacklist = new String[]{"ebwizardry:zombie_spawner"};

        @Config.Comment("You can say 'replicate' + spell id, to replicate spell you discovered and have learned.")
        @Config.Name("Action: Replication Blacklist")
        public String[] replicationBlacklist = new String[]{"modid:example_spell"};

        @Config.Comment({"You can use `Create` to conjure permanent copy of specific items or blocks.", "First is item, second is it's cost in mana."})
        @Config.Name("Create cost list")
        public String[] createCostList = new String[]{"minecraft:wooden_pickaxe 20", "minecraft:stone_pickaxe 25", "minecraft:iron_pickaxe 30", "minecraft:diamond_pickaxe 35",
                "minecraft:wooden_hoe 15", "minecraft:stone_hoe 20", "minecraft:iron_hoe 25", "minecraft:diamond_hoe 30",
                "minecraft:wooden_axe 20", "minecraft:stone_axe 25", "minecraft:iron_axe 30", "minecraft:diamond_axe 35",
                "minecraft:wooden_shovel 15", "minecraft:stone_shovel 20", "minecraft:iron_shovel 25", "minecraft:diamond_shovel 30",
                "minecraft:wooden_sword 20", "minecraft:stone_sword 25", "minecraft:iron_sword 30", "minecraft:diamond_sword 35",
                "minecraft:log 30"};

        @Config.Comment({"Enable this to allow creation of registered items by default, except those in the blacklist.",
                "When disabled, the original Create cost whitelist above is used unchanged."})
        @Config.Name("Create uses blacklist")
        public boolean createUsesBlacklist = false;

        @Config.Comment("Registry names that cannot be created when Create uses blacklist is enabled.")
        @Config.Name("Create blacklist")
        public String[] createBlacklist = new String[]{"minecraft:command_block", "minecraft:barrier", "minecraft:structure_block"};

        @Config.Comment("Mana cost for items allowed by the Create blacklist mode.")
        @Config.Name("Create default mana cost")
        public int createDefaultCost = 50;

        @Config.Comment("Enable the Restore chant. It repairs recorded block changes and never revives entities.")
        @Config.Name("Restore enabled")
        public boolean restoreEnabled = true;

        @Config.Comment("Record and repair blocks destroyed by vanilla and compatible modded explosions.")
        @Config.Name("Restore explosions")
        public boolean restoreExplosions = true;

        @Config.Comment("Record flammable blocks before vanilla fire burns them, so Restore can rebuild them later.")
        @Config.Name("Restore fire damage")
        public boolean restoreFire = true;

        @Config.Comment("Record blocks replaced or washed away by flowing lava when a Forge fluid event exposes the old state.")
        @Config.Name("Restore lava damage")
        public boolean restoreLava = true;

        @Config.Comment("Record water-sensitive blocks replaced by flowing water when a Forge fluid event exposes the old state.")
        @Config.Name("Restore water damage")
        public boolean restoreWater = true;

        @Config.Comment("Record Wither block destruction reported through Forge's living block-destruction event.")
        @Config.Name("Restore Wither damage")
        public boolean restoreWitherDamage = true;

        @Config.Comment("Record terrain destruction reported through Forge's living block-destruction event.")
        @Config.Name("Restore mob griefing")
        public boolean restoreMobGriefing = true;

        @Config.Comment("Record crop destruction and trampled farmland when Forge reports the original block state.")
        @Config.Name("Restore crop damage")
        public boolean restoreCropDamage = true;

        @Config.Comment("Leaf decay can only be restored when another supported Forge event provides its original block state.")
        @Config.Name("Restore leaf decay")
        public boolean restoreLeafDecay = true;

        @Config.Comment("Record block removals from modded sources, including those that bypass Forge destruction events.")
        @Config.Name("Restore modded destruction")
        public boolean restoreModdedDestruction = true;

        @Config.Comment("Record player mining. Disabled by default so ordinary mining is not rolled back.")
        @Config.Name("Restore player mining")
        public boolean restorePlayerMining = false;

        @Config.Comment("Record player block placement. Disabled by default so builds are not rolled back.")
        @Config.Name("Restore player placement")
        public boolean restorePlayerPlacement = false;

        @Config.RangeInt(min = 1, max = 50000)
        @Config.Comment("Maximum number of block records queued by one Restore cast.")
        @Config.Name("Restore max blocks per cast")
        public int restoreMaxBlocksPerCast = 50000;

        @Config.RangeInt(min = 1, max = 1000)
        @Config.Comment("Maximum number of blocks restored per server tick.")
        @Config.Name("Restore blocks per tick")
        public int restoreBlocksPerTick = 100;

        @Config.Comment({"Animate Restore from the lowest block layer upward, pausing between completed layers.",
                "When disabled, Restore uses the configured blocks-per-tick throughput without layer pauses."})
        @Config.Name("Restore layer-by-layer animation")
        public boolean restoreSequentialAnimation = true;

        @Config.RangeInt(min = 1, max = 20)
        @Config.Comment("Ticks to pause between completed horizontal Restore layers when layer animation is enabled.")
        @Config.Name("Restore layer delay ticks")
        public int restoreLayerDelayTicks = 4;

        @Config.RangeInt(min = 1000, max = 250000)
        @Config.Comment("Maximum number of block snapshots retained per dimension; snapshots do not expire by age.")
        @Config.Name("Restore max recorded blocks")
        public int restoreMaxRecordedBlocks = 250000;

        @Config.Comment("Enable the independent mob resurrection chant (resurrect, ressurect, or revive).")
        @Config.Name("Resurrect enabled")
        public boolean resurrectEnabled = true;

        @Config.RangeInt(min = 1, max = 10080)
        @Config.Comment("How long a mob death record remains available for resurrection, in minutes.")
        @Config.Name("Resurrect max age minutes")
        public int resurrectMaxAgeMinutes = 10;

        @Config.RangeInt(min = 1, max = 10000)
        @Config.Comment("Maximum number of mob death records retained per dimension.")
        @Config.Name("Resurrect max records")
        public int resurrectMaxRecords = 1000;

        @Config.Comment("Allow hostile mobs to be resurrected.")
        @Config.Name("Resurrect hostile mobs")
        public boolean resurrectAllowHostileMobs = true;

        @Config.Comment("Allow passive mobs to be resurrected.")
        @Config.Name("Resurrect passive mobs")
        public boolean resurrectAllowPassiveMobs = true;

        @Config.Comment("Allow tamed mobs to be resurrected.")
        @Config.Name("Resurrect tamed mobs")
        public boolean resurrectAllowTamedMobs = true;

        @Config.Comment("Allow boss mobs to be resurrected.")
        @Config.Name("Resurrect bosses")
        public boolean resurrectAllowBosses = false;

        @Config.Name("Magical skill tree enabled")
        @Config.Comment("Use one shared skill-point pool for the Wand Casting and Chanting specialization trees.")
        public boolean skillTreeEnabled = true;

        @Config.Name("Maximum skill point pool")
        @Config.Comment("Maximum points earned. Each complete tree costs 30 points by default, so the default pool fully unlocks one discipline but not both.")
        @Config.RangeInt(min = 20, max = 200)
        public int skillPointPool = 30;

        @Config.Name("Experience levels per skill point")
        @Config.Comment("Legacy migration setting only. It no longer affects progression; retained to interpret older saves that lack an XP-earned point snapshot.")
        @Config.RangeInt(min = 1, max = 100)
        public int legacySkillPointExperienceLevelsPerPoint = 5;

        @Config.Name("Magical Experience base threshold")
        @Config.Comment("Base Magical Experience cost for the first Skill Point. Later thresholds scale by (1 + growth * earned points)^2.")
        @Config.RangeInt(min = 100, max = 10000)
        public int magicalExperienceBaseThreshold = 500;

        @Config.Name("Magical Experience growth per point")
        @Config.Comment("Gradually raises each Skill Point threshold using the configured base threshold.")
        @Config.RangeDouble(min = 0.0D, max = 0.5D)
        public double magicalExperienceGrowthPerPoint = 0.08D;

        @Config.Name("Wand Magical Experience multiplier")
        @Config.RangeDouble(min = 0.0D, max = 5.0D)
        public double wandMagicalExperienceMultiplier = 1.0D;

        @Config.Name("Chanting Magical Experience multiplier")
        @Config.RangeDouble(min = 0.0D, max = 5.0D)
        public double chantingMagicalExperienceMultiplier = 1.0D;

        @Config.Name("Magical Experience strain multiplier")
        @Config.Comment("Scales actual strain generated by a successful Chanting action when calculating its Magical Experience reward.")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public double magicalExperienceStrainMultiplier = 2.0D;

        @Config.Name("Magical Experience maximum per action")
        @Config.Comment("Caps the reward from one successful magical action so large costs or parameters cannot skip many thresholds at once.")
        @Config.RangeInt(min = 1, max = 10000)
        public int magicalExperienceMaximumPerAction = 200;

        @Config.Name("Automated Magical Experience multiplier")
        @Config.Comment("Scales experience from arrays, sigils, inscriptions, condition casts and sustained magic.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double automatedMagicalExperienceMultiplier = 0.2D;

        @Config.Name("Automated Magical Experience per minute cap")
        @Config.RangeInt(min = 0, max = 10000)
        public int automatedMagicalExperiencePerMinuteCap = 150;

        @Config.Name("Skill node cost overrides")
        @Config.Comment("Optional node_id=points_per_rank overrides. Example: wand_speed=2")
        public String[] skillNodeCostOverrides = new String[0];

        @Config.Name("Skill node prerequisite overrides")
        @Config.Comment("Optional node_id=prerequisite:rank|prerequisite:rank overrides. Use node_id=none for no prerequisite.")
        public String[] skillNodePrerequisiteOverrides = new String[0];

        @Config.Name("Skill tree reset enabled")
        public boolean skillTreeResetEnabled = true;

        @Config.Name("Skill tree bypass enabled")
        @Config.Comment("Allow the configured creative-mode skill-tree bypass.")
        public boolean skillTreeBypass = true;

        @Config.Name("Skill tree bypass for creative")
        public boolean skillTreeBypassCreative = false;

        @Config.Name("Enable Second Voice")
        @Config.Comment({"Enables the optional Second Voice chant modifier. Disabled by default; enabling it does not grant it to players.",
                "Administrators must explicitly use /chanting secondvoice grant <player>.",
                "Grants are stored by UUID in this world's saved data and do not migrate to other worlds or servers."})
        public boolean enableSecondVoice = false;

        @Config.Name("Second Voice infinite mana")
        @Config.Comment("When enabled, an authorized Second Voice chant spends no mana. This does not bypass Silence or anti-magic.")
        public boolean secondVoiceInfiniteMana = true;

        @Config.Name("Second Voice ignores strain")
        @Config.Comment("When enabled, an authorized Second Voice chant does not add or check magical strain.")
        public boolean secondVoiceIgnoreStrain = false;

        @Config.Name("Second Voice ignores skill requirements")
        @Config.Comment("When enabled, an authorized Second Voice chant ignores skill-tree requirements only. Disabled powers and other server restrictions still apply.")
        public boolean secondVoiceIgnoreSkillRequirements = false;

        @Config.Name("Second Voice enhanced spell effects")
        @Config.Comment("Optional enhanced spell effects require an authorized Second Voice chant; disabled by default.")
        public boolean secondVoiceEnhancedSpellEffects = false;

        @Config.Name("Chanting feature node overrides")
        @Config.Comment("Optional capability overrides as feature_id=node_id; use node_id=none to remove a skill-tree requirement. Example: powers.restore=chanting_expert")
        public String[] chantingFeatureNodeRequirements = new String[0];

        @Config.Name("Wand mana reduction per rank")
        @Config.RangeDouble(min = 0.0D, max = 0.2D)
        public double wandManaReductionPerRank = 0.04D;

        @Config.Name("Wand cast speed increase per rank")
        @Config.Comment("Reduces charge-up time by this fraction per Efficient Casting tree rank.")
        @Config.RangeDouble(min = 0.0D, max = 0.2D)
        public double wandCastSpeedPerRank = 0.06D;

        @Config.Name("Wand potency increase per rank")
        @Config.RangeDouble(min = 0.0D, max = 0.2D)
        public double wandPotencyPerRank = 0.04D;

        @Config.Name("Wand mastery potency increase per rank")
        @Config.Comment("Extra wand potency from the former Wand Resilience node; purchased ranks are preserved.")
        @Config.RangeDouble(min = 0.0D, max = 0.2D)
        public double wandMasteryPotencyPerRank = 0.02D;

        @Config.Name("Wand cooldown reduction per rank")
        @Config.RangeDouble(min = 0.0D, max = 0.2D)
        public double wandCooldownReductionPerRank = 0.05D;

        @Config.Name("Chant mana reduction per rank")
        @Config.RangeDouble(min = 0.0D, max = 0.2D)
        public double chantManaReductionPerRank = 0.04D;

        @Config.Name("Chant potency increase per rank")
        @Config.RangeDouble(min = 0.0D, max = 0.2D)
        public double chantPotencyPerRank = 0.04D;

        @Config.Name("Magical strain enabled")
        @Config.Comment("Tracks accumulated Chanting exertion separately from mana.")
        public boolean magicalStrainEnabled = true;

        @Config.Name("Maximum magical strain")
        @Config.RangeDouble(min = 1.0D, max = 10000.0D)
        public double magicalStrainMaximum = 100.0D;

        @Config.Name("Chant strain per successful action")
        @Config.RangeDouble(min = 0.0D, max = 10000.0D)
        public double chantStrainPerAction = 1.0D;

        @Config.Name("Chant strain per workload unit")
        @Config.RangeDouble(min = 0.0D, max = 1000.0D)
        public double chantStrainPerUnit = 0.5D;

        @Config.Name("Minimum strain per Chant (rapid cast floor)")
        @Config.Comment("Minimum strain after mastery, racial and specialization modifiers. The default fills a 100-point strain bar in about ten sub-second basic casts. This new setting replaces the earlier lower minimum.")
        @Config.RangeDouble(min = 0.000001D, max = 1000.0D)
        public double minimumChantStrainPerCast = 4.7D;

        @Config.Name("Minimum strain power overrides")
        @Config.Comment("Optional power=minimum-per-cast overrides, for example attack=0.5,heal=0.75. All positive-cost Chants retain a tiny positive floor.")
        public String[] minimumStrainPowerCosts = new String[0];

        @Config.Name("Magical exertion enabled")
        @Config.Comment("Rapidly repeated successful Chants increase the strain multiplier shared by all Chant powers and casting methods.")
        public boolean magicalExertionEnabled = true;

        @Config.Name("Magical exertion maximum multiplier")
        @Config.RangeDouble(min = 1.0D, max = 100.0D)
        public double magicalExertionMaximumMultiplier = 5.0D;

        @Config.Name("Exertion rapid cast window seconds")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public double exertionRapidCastWindowSeconds = 1.0D;

        @Config.Name("Exertion rapid cast increase")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public double exertionRapidCastIncrease = 0.25D;

        @Config.Name("Exertion fast cast window seconds")
        @Config.RangeDouble(min = 0.0D, max = 30.0D)
        public double exertionFastCastWindowSeconds = 3.0D;

        @Config.Name("Exertion fast cast increase")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public double exertionFastCastIncrease = 0.15D;

        @Config.Name("Exertion moderate cast window seconds")
        @Config.RangeDouble(min = 0.0D, max = 60.0D)
        public double exertionModerateCastWindowSeconds = 5.0D;

        @Config.Name("Exertion moderate cast increase")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public double exertionModerateCastIncrease = 0.05D;

        @Config.Name("Magical exertion recovery delay seconds")
        @Config.RangeInt(min = 0, max = 3600)
        public int magicalExertionRecoveryDelaySeconds = 15;

        @Config.Name("Magical exertion decay per second")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public double magicalExertionDecayPerSecond = 0.25D;

        @Config.Name("Strain parameter magnitude scaling")
        @Config.Comment("Scales magical strain from potency, size, duration, range, and summon attributes.")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public double strainParameterMagnitudeScaling = 1.0D;

        @Config.Name("Strain potency scaling")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public double strainPotencyScaling = 0.25D;

        @Config.Name("Strain size scaling")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public double strainSizeScaling = 0.05D;

        @Config.Name("Strain duration scaling")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public double strainDurationScaling = 0.01D;

        @Config.Name("Strain range scaling")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public double strainRangeScaling = 0.01D;

        @Config.Name("Strain summon health scaling")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public double strainSummonHealthScaling = 0.01D;

        @Config.Name("Strain summon lifetime scaling")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public double strainSummonLifetimeScaling = 0.0033D;

        @Config.Name("Chant strain power costs")
        @Config.Comment("Optional per-unit overrides: heal=0.5,restore=0.05. Units are eligible entities or blocks.")
        public String[] strainPowerCosts = new String[]{"restore=0.05", "summon=1", "create=0.75"};

        @Config.Name("Magical strain shape multipliers")
        @Config.Comment("Optional shape=multiplier overrides, for example area=1.2 or zone=1.0. Defaults to 1.0 for every shape.")
        public String[] strainShapeMultipliers = new String[0];

        @Config.Name("Passive strain recovery per second")
        @Config.RangeDouble(min = 0.0D, max = 1000.0D)
        public double strainRecoveryPerSecond = 0.5D;

        @Config.Name("Strain recovery delay after Chant seconds")
        @Config.Comment("Passive strain recovery waits this long after a successful Chant or sustained Chanting exertion.")
        @Config.RangeInt(min = 0, max = 3600)
        public int strainRecoveryDelaySeconds = 15;

        @Config.Name("Strain recovery while resting multiplier")
        @Config.RangeDouble(min = 1.0D, max = 100.0D)
        public double strainRestRecoveryMultiplier = 2.0D;

        @Config.Name("Strain threshold for increased magical costs")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        public double strainCostThreshold = 50.0D;

        @Config.Name("Mana cost increase at strain threshold")
        @Config.RangeDouble(min = 1.0D, max = 10.0D)
        public double strainManaMultiplier = 1.15D;

        @Config.Name("Severe strain threshold")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        public double severeStrainThreshold = 75.0D;

        @Config.Name("Mild strain threshold")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        public double mildStrainThreshold = 25.0D;

        @Config.Name("Magical fatigue threshold")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        public double fatigueStrainThreshold = 50.0D;

        @Config.Name("Apply weakness and slowness at severe strain")
        public boolean severeStrainDebuffs = true;

        @Config.Name("Critical strain threshold")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        public double criticalStrainThreshold = 90.0D;

        @Config.Name("Strain immunity for creative")
        public boolean strainImmunityCreative = false;

        @Config.Name("Sustained magical strain per second")
        @Config.RangeDouble(min = 0.0D, max = 1000.0D)
        public double sustainedStrainPerSecond = 0.1D;

        @Config.Name("Magical strain HUD enabled")
        public boolean strainHudEnabled = true;

        @Config.Name("Magic load HUD X offset")
        public int magicLoadHudX = 8;

        @Config.Name("Magic load HUD Y offset")
        public int magicLoadHudY = 8;

        @Config.Name("Chant strain reduction per skill rank")
        @Config.Comment("Applies only to Chanting and cannot reduce successful casts below their configured minimum strain cost.")
        @Config.RangeDouble(min = 0.0D, max = 0.5D)
        public double strainReductionPerSkillRank = 0.08D;

        @Config.Name("Anti-Chanting enabled")
        public boolean antiChantingEnabled = true;

        @Config.Name("Silence effect enabled")
        public boolean silenceEffectEnabled = true;

        @Config.Name("Silence blocks casting")
        public boolean silenceBlocksCasting = true;

        @Config.Name("Silence blocks inscriptions")
        public boolean silenceBlocksInscriptions = true;

        @Config.Name("Silence blocks incoming magic")
        public boolean silenceBlocksIncomingMagic = true;

        @Config.Name("Silence suppresses arrays")
        public boolean silenceSuppressesArrays = true;

        @Config.Name("Silence suppresses sigils")
        public boolean silenceSuppressesSigils = true;

        @Config.Name("Infinite mana bypasses Silence")
        @Config.Comment("Allows creative players and players with infinite Chanting mana to bypass Silence effects and anti-magic fields.")
        public boolean infiniteManaBypassesSilence = true;

        @Config.Name("Silence Obelisk enabled")
        public boolean silenceObeliskEnabled = true;
        @Config.Name("Silence Obelisk radius")
        @Config.RangeInt(min = 0, max = 64)
        public int silenceObeliskRadius = 16;
        @Config.Name("Spatial Anchor enabled")
        public boolean spatialAnchorEnabled = true;
        @Config.Name("Spatial Anchor radius")
        @Config.RangeInt(min = 0, max = 64)
        public int spatialAnchorRadius = 24;

        @Config.Name("Spatial Anchor blocks Forge teleport events")
        @Config.Comment({"Blocks Forge EnderTeleportEvent moves whose source or destination is inside an Anchor.",
                "This includes ender pearls and vanilla teleporting mobs, and may also affect mods using this Forge event."})
        public boolean spatialAnchorBlocksForgeTeleportEvents = true;

        @Config.Name("Spatial Anchor blocks dimension travel")
        @Config.Comment("Blocks EntityTravelToDimensionEvent when an entity starts dimension travel inside an Anchor. This can affect portals from any mod using Forge's event.")
        public boolean spatialAnchorBlocksDimensionTravel = true;

        @Config.Name("Silentstone veins per chunk")
        @Config.RangeInt(min = 0, max = 8)
        public int silentstoneVeinsPerChunk = 2;

        @Config.Name("Silence Obelisk requires redstone")
        @Config.Comment("When enabled, the Obelisk only works while receiving a redstone signal.")
        public boolean silenceObeliskRequiresRedstone = false;

        @Config.Name("Spatial Anchor requires redstone")
        public boolean spatialAnchorRequiresRedstone = false;

        @Config.Name("Silentstone armor damage reduction per piece")
        @Config.RangeDouble(min = 0.0D, max = 0.4D)
        public double silentstoneArmorDamageReductionPerPiece = 0.12D;

        @Config.Name("Silentstone armor effect resistance per piece")
        @Config.RangeDouble(min = 0.0D, max = 0.5D)
        public double silentstoneArmorEffectResistancePerPiece = 0.10D;

        @Config.Name("Silence Pendant blocks own Chanting")
        public boolean silencePendantBlocksCasting = true;

        @Config.Name("Silence Pendant hostile effect resistance")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double silencePendantEffectResistance = 0.5D;

        @Config.Name("Nullification Shield durability cost")
        @Config.RangeInt(min = 1, max = 100)
        public int nullificationShieldDurabilityCost = 12;

        @Config.Name("Silence potion duration ticks")
        @Config.RangeInt(min = 20, max = 72000)
        public int silencePotionDuration = 600;

        @Config.Name("Silentstone weapon Silence duration ticks")
        @Config.Comment("How long a Silentstone tool, sword, or bow hit silences its target. The default is 3 seconds.")
        @Config.RangeInt(min = 20, max = 1200)
        public int silentstoneWeaponSilenceDuration = 60;

        @Config.Name("Chanter armor mana cost reduction per piece")
        @Config.Comment("Fraction of Chanting mana cost removed by each Chanter armor piece. Default: 3% per piece.")
        @Config.RangeDouble(min = 0.0D, max = 0.05D)
        public double chanterArmorManaCostReductionPerPiece = 0.03D;

        @Config.Name("Chanter shield mana cost reduction")
        @Config.Comment("Fraction of Chanting mana cost removed while the Chanter shield is in the offhand. Default: 3%.")
        @Config.RangeDouble(min = 0.0D, max = 0.10D)
        public double chanterShieldManaCostReduction = 0.03D;

        @Config.Name("Telepathy maximum sight range")
        @Config.Comment("Maximum server-validated distance for telepathy, in blocks. The chant's range value may lower this limit.")
        @Config.RangeInt(min = 1, max = 64)
        public int telepathySightRange = 32;

        @Config.Name("Telepathy player consent required")
        @Config.Comment("Without consent, telepathy only displays public identity and position for player targets. Operators can inspect full gameplay details.")
        public boolean telepathyPlayerConsentRequired = false;

        @Config.Name("Telekinesis maximum range")
        @Config.Comment("Maximum distance from the caster for maintaining telekinesis, in blocks.")
        @Config.RangeInt(min = 2, max = 64)
        public int telekinesisMaximumRange = 24;

        @Config.Name("Telekinesis players require consent")
        @Config.Comment("Player targets must enable /racialconsent telekinesis on. Server PvP must also be enabled.")
        public boolean telekinesisPlayerConsentRequired = true;

        @Config.Name("Telekinesis mana per second")
        @Config.Comment("Additional mana required each second while a target is held. Set to 0 to disable upkeep.")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        public double telekinesisManaPerSecond = 1.0D;

        @Config.Name("Telekinesis workload scale")
        @Config.Comment("Scales sustained strain workload from entity size and health or block volume, hardness and explosion resistance.")
        @Config.RangeDouble(min = 0.1D, max = 10.0D)
        public double telekinesisWorkloadScale = 1.0D;

        @Config.Name("Frost Coating enabled")
        public boolean frostCoatingEnabled = true;

        @Config.Name("Frost Coating default duration seconds")
        @Config.Comment("Default solid-block frost duration when Freeze does not specify duration. Freeze's existing default is 5 seconds.")
        @Config.RangeInt(min = 1, max = 3600)
        public int frostDefaultDurationSeconds = 5;

        @Config.Name("Frozen entity damage multiplier")
        @Config.Comment("Damage received by entities while frozen. A value of 1.5 makes frozen targets take 50% more damage.")
        @Config.RangeDouble(min = 1.0D, max = 5.0D)
        public double frozenEntityDamageMultiplier = 1.5D;

        @Config.Name("Frost Coating hardness reduction per potency")
        @Config.RangeDouble(min = 0.0D, max = 0.90D)
        public double frostHardnessReductionPerPotency = 0.15D;

        @Config.Name("Frost Coating maximum hardness reduction")
        @Config.RangeDouble(min = 0.0D, max = 0.90D)
        public double frostMaximumHardnessReduction = 0.90D;

        @Config.Name("Frost Coating blast resistance reduction per potency")
        @Config.Comment("Reduces the affected block's explosion resistance by this fraction per potency level.")
        @Config.RangeDouble(min = 0.0D, max = 0.90D)
        public double frostBlastResistanceReductionPerPotency = 0.15D;

        @Config.Name("Frost Coating maximum blast resistance reduction")
        @Config.Comment("Maximum reduction to explosion resistance for a frost-coated block.")
        @Config.RangeDouble(min = 0.0D, max = 0.90D)
        public double frostMaximumBlastResistanceReduction = 0.90D;

        @Config.Name("Frost Coating maximum visual intensity")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double frostMaximumVisualIntensity = 0.85D;

        @Config.Name("Frost Coating slipperiness")
        @Config.Comment("Effective ground slipperiness for entities standing on frosted blocks. Vanilla ice is 0.98.")
        @Config.RangeDouble(min = 0.6D, max = 0.999D)
        public double frostSlipperiness = 0.98D;

        @Config.Name("Frost Coating maximum blocks per cast")
        @Config.RangeInt(min = 1, max = 32768)
        public int frostMaximumBlocksPerCast = 8192;

        @Config.Name("Frost Coating maximum active records")
        @Config.RangeInt(min = 100, max = 250000)
        public int frostMaximumActiveRecords = 100000;

        @Config.Name("Frost Coating processing budget per tick")
        @Config.RangeInt(min = 16, max = 2048)
        public int frostProcessingBudgetPerTick = 256;

        @Config.Name("Frost Coating rendering distance")
        @Config.RangeInt(min = 16, max = 256)
        public int frostRenderingDistance = 96;

        @Config.Name("Frost Coating rendering budget")
        @Config.RangeInt(min = 64, max = 16384)
        public int frostRenderingBudget = 4096;

        @Config.Name("Frost Coating particle intensity")
        @Config.RangeInt(min = 0, max = 3)
        public int frostParticleIntensity = 1;

        @Config.Name("Frost Coating block blacklist")
        @Config.Comment("Registered block IDs that cannot receive Frost Coating. Air, fire, portals, cobwebs, and liquids are excluded regardless of this list.")
        public String[] frostBlockBlacklist = new String[]{"minecraft:web", "minecraft:fire", "minecraft:portal", "minecraft:end_portal", "minecraft:end_gateway"};

        @Config.Name("Frost Coating fallback rendering")
        @Config.Comment("Render available directional block-model quads for models that do not provide ordinary face geometry.")
        public boolean frostFallbackRendering = true;
    }

    @Config.Comment("Server-authoritative supernatural races and their gameplay modifiers.")
    @Config.Name("Racial System")
    public static RacialSystem races = new RacialSystem();

    public static class RacialSystem {
        @Config.Name("Racial system enabled")
        public boolean enabled = true;
        @Config.Name("Dragonborn enabled") public boolean dragonbornEnabled = true;
        @Config.Name("Vampire enabled") public boolean vampireEnabled = true;
        @Config.Name("Succubus enabled") public boolean succubusEnabled = true;
        @Config.Name("Werewolf enabled") public boolean werewolfEnabled = true;
        @Config.Name("Angel enabled") public boolean angelEnabled = true;
        @Config.Name("Lich enabled") public boolean lichEnabled = true;
        @Config.Name("Forest Fairy enabled") public boolean forestFairyEnabled = true;
        @Config.Name("Shadow enabled") public boolean shadowEnabled = true;
        @Config.Name("Slime enabled") public boolean slimeEnabled = true;
        @Config.Name("Infernal enabled") public boolean infernalEnabled = true;
        @Config.Name("Tideborn enabled") public boolean tidebornEnabled = true;
        @Config.Name("Stoneborn enabled") public boolean stonebornEnabled = true;
        @Config.Name("Aetherborn enabled") public boolean aetherbornEnabled = true;
        @Config.Name("Sylvan enabled") public boolean sylvanEnabled = true;
        @Config.Name("Voidborn enabled") public boolean voidbornEnabled = true;
        @Config.Name("Crystallian enabled") public boolean crystallianEnabled = true;
        @Config.Name("Zephyr enabled") public boolean zephyrEnabled = true;
        @Config.Name("Changeling enabled") public boolean changelingEnabled = true;
        @Config.Name("Frostborn enabled") public boolean frostbornEnabled = true;
        @Config.Comment("Allow mana, become <race> chants. Operators only unless this is enabled.")
        @Config.Name("Allow race transformation chants for everyone")
        public boolean allowPublicRaceTransforms = false;
        @Config.Name("Enable player disguise copying")
        public boolean allowPlayerDisguises = false;
        @Config.Name("Require consent for player familiars")
        public boolean requireFamiliarConsent = true;
        @Config.Name("Allow supernatural flight")
        public boolean supernaturalFlight = true;
        @Config.Name("Default racial ability cooldown ticks")
        @Config.RangeInt(min = 0, max = 72000)
        public int abilityCooldown = 100;
        @Config.Name("Racial magical strain generation multipliers")
        @Config.Comment("Entries use race=value or race.specialty=value. Specialty keys include night, human, nature, fire, underwater, spatial, movement, transformation and ice.")
        public String[] magicalStrainMultipliers = {
                "dragonborn=1.20", "vampire.night=0.85", "werewolf.human=1.50", "angel=0.80", "lich=0.65",
                "forest_fairy.nature=0.70", "shadow=0.90", "infernal.fire=0.60", "tideborn.underwater=0.65",
                "stoneborn=1.25", "aetherborn=0.65", "sylvan.nature=0.60", "voidborn.spatial=0.70",
                "crystallian=0.85", "zephyr.movement=0.65", "changeling.transformation=0.60", "frostborn.ice=0.60"
        };
        @Config.Name("Dragon breath mana per second")
        @Config.RangeDouble(min = 0.0D, max = 10000.0D)
        public double dragonBreathManaPerSecond = 5.0D;
        @Config.Name("Dragon breath range")
        @Config.RangeDouble(min = 1.0D, max = 32.0D)
        public double dragonBreathRange = 6.0D;
        @Config.Name("Dragon breath damage per pulse")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        public double dragonBreathDamage = 2.0D;
        @Config.Name("Dragon breath damage pulse ticks")
        @Config.RangeInt(min = 1, max = 200)
        public int dragonBreathPulseTicks = 10;
        @Config.Name("Dragon breath burn duration seconds")
        @Config.RangeInt(min = 0, max = 1200)
        public int dragonBreathBurnSeconds = 3;
        @Config.Name("Dragonborn death ring radius")
        @Config.RangeDouble(min = 1.0D, max = 32.0D)
        public double dragonDeathFireRadius = 4.0D;
        @Config.Name("Dragonborn death ring burn duration ticks")
        @Config.RangeInt(min = 0, max = 72000)
        public int dragonDeathFireDurationTicks = 160;
        @Config.Name("Dragonborn death ring damage")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        public double dragonDeathFireDamage = 2.0D;
        @Config.Name("Vampire melee lifesteal fraction")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double vampireLifestealFraction = 0.20D;
        @Config.Name("Familiar duration ticks")
        @Config.RangeInt(min = 20, max = 72000)
        public int familiarDurationTicks = 600;
        @Config.Name("Familiar damage multiplier")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double familiarDamageMultiplier = 0.20D;
        @Config.Name("Vampire sunlight grace period ticks")
        @Config.RangeInt(min = 0, max = 72000)
        public int vampireSunGraceTicks = 100;
        @Config.Name("Vampire sunlight damage interval ticks")
        @Config.RangeInt(min = 1, max = 72000)
        public int vampireSunDamageInterval = 40;
        @Config.Name("Succubus damage multiplier")
        @Config.RangeDouble(min = 0.0D, max = 5.0D)
        public double succubusDamageMultiplier = 1.10D;
        @Config.Name("Succubus fire immunity")
        public boolean succubusFireImmunity = true;
        @Config.Name("Succubus passive charm enabled")
        public boolean succubusPassiveCharmEnabled = true;
        @Config.Name("Succubus passive charm radius")
        @Config.RangeDouble(min = 0.0D, max = 32.0D)
        public double succubusPassiveCharmRadius = 8.0D;
        @Config.Name("Succubus may charm players")
        @Config.Comment("Allows Succubus abilities to charm player targets. Off by default.")
        public boolean succubusCanCharmPlayers = false;
        @Config.Name("Succubus Necromancy potency multiplier")
        @Config.RangeDouble(min = 0.0D, max = 5.0D)
        public double succubusNecromancyPotencyMultiplier = 1.5D;
        @Config.Name("Succubus other element potency multiplier")
        @Config.Comment("Succubus magical affinity makes non-Necromancy elements less effective.")
        @Config.RangeDouble(min = 0.0D, max = 5.0D)
        public double succubusOtherElementPotencyMultiplier = 0.5D;
        @Config.Name("Aetherborn maximum mana multiplier")
        @Config.RangeDouble(min = 1.0D, max = 5.0D)
        public double aetherbornMaxManaMultiplier = 1.5D;
        @Config.Name("Tideborn hot dry exposure before weakness ticks")
        @Config.RangeInt(min = 20, max = 72000)
        public int tidebornHotExposureTicks = 1200;
        @Config.Name("Shadow intangibility mana cost")
        @Config.RangeDouble(min = 0.0D, max = 10000.0D)
        public double shadowIntangibilityMana = 50.0D;
        @Config.Name("Shadow intangibility duration ticks")
        @Config.RangeInt(min = 1, max = 72000)
        public int shadowIntangibilityDuration = 200;
        @Config.Name("Shadow intangibility cooldown ticks")
        @Config.RangeInt(min = 0, max = 72000)
        public int shadowIntangibilityCooldown = 400;
        @Config.Name("Shadow becomes invisible in darkness")
        public boolean shadowDarkInvisibilityEnabled = true;
        @Config.Name("Shadow invisibility maximum light level")
        @Config.Comment("The Shadow gains invisibility when the light level at their eyes is at or below this value.")
        @Config.RangeInt(min = 0, max = 15)
        public int shadowDarknessLightLevel = 7;
        @Config.Name("Void Step range")
        @Config.RangeDouble(min = 1.0D, max = 32.0D)
        public double voidStepRange = 8.0D;
        @Config.Name("Air Dash strength")
        @Config.RangeDouble(min = 0.1D, max = 5.0D)
        public double airDashStrength = 1.25D;
        @Config.Name("Air Dash mana cost")
        @Config.RangeDouble(min = 0.0D, max = 10000.0D)
        public double airDashManaCost = 5.0D;
        @Config.Name("Air Dash strength with heavy armor")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double zephyrHeavyArmorDashMultiplier = 0.5D;
        @Config.Name("Tide Current mana cost")
        @Config.RangeDouble(min = 0.0D, max = 10000.0D)
        public double tideCurrentManaCost = 5.0D;
        @Config.Name("Tide Current push strength")
        @Config.RangeDouble(min = 0.0D, max = 5.0D)
        public double tideCurrentStrength = 0.9D;
        @Config.Name("Tide Current radius")
        @Config.RangeDouble(min = 0.0D, max = 32.0D)
        public double tideCurrentRadius = 4.0D;
        @Config.Name("Stoneborn iron mineral healing")
        @Config.RangeDouble(min = 0.0D, max = 20.0D)
        public double stonebornIronHealing = 4.0D;
        @Config.Name("Stoneborn precious mineral healing")
        @Config.RangeDouble(min = 0.0D, max = 20.0D)
        public double stonebornPreciousHealing = 8.0D;
        @Config.Name("Magical Awareness radius")
        @Config.RangeInt(min = 1, max = 64)
        public int magicalAwarenessRadius = 16;
        @Config.Name("Aetherborn may sense other players' constructs")
        public boolean aetherbornSenseOtherPlayerConstructs = false;
        @Config.Name("Void Step mana cost")
        @Config.RangeDouble(min = 0.0D, max = 10000.0D)
        public double voidStepManaCost = 8.0D;
        @Config.Name("Changeling transformation mana cost")
        @Config.RangeDouble(min = 0.0D, max = 10000.0D)
        public double changelingManaCost = 20.0D;
        @Config.Name("Fairy Wind Gust mana cost")
        @Config.RangeDouble(min = 0.0D, max = 10000.0D)
        public double fairyWindManaCost = 8.0D;
        @Config.Name("Fairy Wind Gust radius")
        @Config.RangeDouble(min = 0.0D, max = 32.0D)
        public double fairyWindRadius = 5.0D;
        @Config.Name("Fairy Wind Gust strength")
        @Config.RangeDouble(min = 0.0D, max = 5.0D)
        public double fairyWindStrength = 1.1D;
        @Config.Name("Living Flame mana per second")
        @Config.RangeDouble(min = 0.0D, max = 1000.0D)
        public double livingFlameManaPerSecond = 1.0D;
        @Config.Name("Frost Aura mana per five seconds")
        @Config.RangeDouble(min = 0.0D, max = 1000.0D)
        public double frostAuraManaPerFiveSeconds = 2.0D;
        @Config.Name("Frost Aura radius")
        @Config.RangeDouble(min = 0.0D, max = 16.0D)
        public double frostAuraRadius = 4.0D;
        @Config.Name("Mana transfer maximum per use")
        @Config.RangeDouble(min = 1.0D, max = 10000.0D)
        public double manaTransferMaximum = 100.0D;
        @Config.Name("Crystallian stored mana capacity")
        @Config.RangeDouble(min = 0.0D, max = 100000.0D)
        public double crystallianManaCapacity = 500.0D;
        @Config.Name("Lich experience levels consumed to survive")
        @Config.RangeInt(min = 1, max = 100)
        public int lichExperienceLevels = 2;
        @Config.Name("Lich survival health restored")
        @Config.RangeDouble(min = 1.0D, max = 20.0D)
        public double lichSurvivalHealth = 10.0D;
        @Config.Name("Lich survival cooldown ticks")
        @Config.RangeInt(min = 0, max = 72000)
        public int lichSurvivalCooldownTicks = 20;
        @Config.Name("Lich ritual item registry names")
        @Config.Comment("Items required when the Lich ritual is activated. Use modid:item_name registry ids.")
        public String[] lichRitualIngredients = {"minecraft:nether_star", "minecraft:ghast_tear", "minecraft:rotten_flesh"};
        @Config.Name("Dragonborn ritual item registry names")
        public String[] dragonbornRitualIngredients = {"minecraft:bone", "minecraft:beef", "minecraft:chainmail_chestplate", "minecraft:fire_charge"};
        @Config.Name("Vampire ritual item registry names")
        public String[] vampireRitualIngredients = {"minecraft:glass_bottle", "minecraft:dye", "minecraft:ghast_tear", "minecraft:ender_pearl"};
        @Config.Name("Succubus ritual activation item registry names")
        @Config.Comment("Items consumed when activating the Succubus ritual in the Nether. The crafted ritual also has its own recipe.")
        public String[] succubusRitualIngredients = {"wizardry_tales:mana_dust"};
        @Config.Name("Werewolf ritual item registry names")
        public String[] werewolfRitualIngredients = {"minecraft:bone", "minecraft:rotten_flesh", "minecraft:rabbit_hide", "minecraft:lead", "minecraft:clock", "minecraft:compass"};
        @Config.Name("Forest Fairy ritual item registry names")
        public String[] forestFairyRitualIngredients = {"minecraft:feather", "minecraft:sugar", "minecraft:wheat_seeds", "minecraft:red_flower"};
        @Config.Name("Shadow ritual item registry names")
        public String[] shadowRitualIngredients = {"minecraft:ender_pearl", "minecraft:ender_eye", "minecraft:obsidian"};
        @Config.Name("Slime ritual item registry names")
        public String[] slimeRitualIngredients = {"minecraft:slime_ball", "minecraft:slime", "minecraft:magma_cream", "minecraft:water_bucket"};
        @Config.Name("Infernal ritual item registry names")
        public String[] infernalRitualIngredients = {"minecraft:blaze_powder", "minecraft:magma_cream", "minecraft:fire_charge", "minecraft:obsidian"};
        @Config.Name("Tideborn ritual item registry names")
        public String[] tidebornRitualIngredients = {"minecraft:prismarine_crystals", "minecraft:water_bucket", "minecraft:sponge", "minecraft:fish"};
        @Config.Name("Stoneborn ritual item registry names")
        public String[] stonebornRitualIngredients = {"minecraft:iron_block", "minecraft:stone", "minecraft:diamond", "minecraft:redstone"};
        @Config.Name("Aetherborn ritual item registry names")
        public String[] aetherbornRitualIngredients = {"minecraft:nether_star", "minecraft:glowstone_dust", "minecraft:ender_pearl", "minecraft:enchanted_book"};
        @Config.Name("Sylvan ritual item registry names")
        public String[] sylvanRitualIngredients = {"minecraft:sapling", "minecraft:vine", "minecraft:emerald", "minecraft:golden_apple"};
        @Config.Name("Voidborn ritual item registry names")
        public String[] voidbornRitualIngredients = {"minecraft:chorus_fruit", "minecraft:ender_pearl", "minecraft:end_stone", "minecraft:dragon_breath"};
        @Config.Name("Crystallian ritual item registry names")
        public String[] crystallianRitualIngredients = {"minecraft:quartz", "minecraft:diamond", "minecraft:emerald", "minecraft:glowstone_dust"};
        @Config.Name("Zephyr ritual item registry names")
        public String[] zephyrRitualIngredients = {"minecraft:feather", "minecraft:ghast_tear", "minecraft:string", "minecraft:quartz"};
        @Config.Name("Changeling ritual item registry names")
        public String[] changelingRitualIngredients = {"minecraft:slime_ball", "minecraft:fermented_spider_eye", "minecraft:name_tag"};
        @Config.Name("Frostborn ritual item registry names")
        public String[] frostbornRitualIngredients = {"minecraft:packed_ice", "minecraft:snow", "minecraft:quartz", "minecraft:snowball"};
        @Config.Name("Full moon werewolf bonus stacks")
        public boolean werewolfMoonBonusesStack = true;
        @Config.Name("Player detection by Night Stalker")
        public boolean werewolfCanSensePlayers = false;
        @Config.Name("Werewolf fear aura enabled")
        public boolean werewolfFearAuraEnabled = true;
        @Config.Name("Werewolf fear chance per pulse")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double werewolfFearChance = 0.10D;
        @Config.Name("Werewolf full moon speed bonus")
        @Config.RangeDouble(min = 0.0D, max = 2.0D)
        public double werewolfMoonSpeedBonus = 0.25D;
        @Config.Name("Werewolf full moon strength bonus")
        @Config.RangeDouble(min = 0.0D, max = 2.0D)
        public double werewolfMoonStrengthBonus = 0.25D;
        @Config.Name("Infernal frost damage multiplier")
        @Config.RangeDouble(min = 1.0D, max = 5.0D)
        public double infernalFrostDamageMultiplier = 1.5D;
        @Config.Name("Infernal lava healing interval ticks")
        @Config.RangeInt(min = 1, max = 72000)
        public int infernalLavaHealIntervalTicks = 40;
        @Config.Name("Infernal lava healing amount")
        @Config.RangeDouble(min = 0.0D, max = 20.0D)
        public double infernalLavaHealAmount = 1.0D;
        @Config.Name("Living Flame aura radius")
        @Config.RangeDouble(min = 0.0D, max = 16.0D)
        public double livingFlameRadius = 2.5D;
        @Config.Name("Living Flame damage per second")
        @Config.RangeDouble(min = 0.0D, max = 20.0D)
        public double livingFlameDamage = 1.0D;
        @Config.Name("Living Flame burn duration seconds")
        @Config.RangeInt(min = 0, max = 1200)
        public int livingFlameBurnSeconds = 3;
        @Config.Name("Angel ordinary damage immunity")
        public boolean angelOrdinaryDamageImmunity = true;
        @Config.Name("Angel may attack cursed players")
        public boolean angelCanAttackCursedPlayers = true;
        @Config.Name("Changeling disguise duration ticks")
        @Config.RangeInt(min = 20, max = 72000)
        public int changelingDurationTicks = 600;
        @Config.Name("Crop growth interval ticks")
        @Config.RangeInt(min = 20, max = 72000)
        public int sylvanCropGrowthInterval = 200;
        @Config.Name("Dragonborn fire damage resistance")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double dragonbornFireResistance = 1.0D;
        @Config.Name("Dragonborn natural armor points")
        @Config.Comment("Armor points Dragonborn have naturally. 15 points equals a full iron armor set.")
        @Config.RangeDouble(min = 0.0D, max = 30.0D)
        public double dragonbornBaseArmor = 15.0D;
        @Config.Name("Dragonborn other damage resistance")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double dragonbornDamageResistance = 0.5D;
        @Config.Name("Dragonborn spell potency multiplier")
        @Config.RangeDouble(min = 1.0D, max = 5.0D)
        public double dragonbornMagicMultiplier = 2.0D;
        @Config.Name("Shadow damage vulnerability")
        @Config.RangeDouble(min = 0.0D, max = 3.0D)
        public double shadowDamageMultiplier = 1.3D;
        @Config.Name("Frostborn fire damage multiplier")
        @Config.RangeDouble(min = 1.0D, max = 5.0D)
        public double frostbornFireDamageMultiplier = 1.5D;
        @Config.Name("Stoneborn movement speed multiplier")
        @Config.RangeDouble(min = 0.1D, max = 1.0D)
        public double stonebornMovementMultiplier = 0.75D;
        @Config.Name("Zephyr maximum health multiplier")
        @Config.RangeDouble(min = 0.1D, max = 1.0D)
        public double zephyrHealthMultiplier = 0.75D;
        @Config.Name("Forest Fairy maximum health multiplier")
        @Config.RangeDouble(min = 0.1D, max = 1.0D)
        public double fairyHealthMultiplier = 0.75D;
        @Config.Name("Aetherborn maximum health multiplier")
        @Config.RangeDouble(min = 0.1D, max = 1.0D)
        public double aetherbornHealthMultiplier = 0.8D;

        public String[] ritualIngredientsFor(String race) {
            switch (race) {
                case "dragonborn": return dragonbornRitualIngredients;
                case "vampire": return vampireRitualIngredients;
                case "succubus": return succubusRitualIngredients;
                case "werewolf": return werewolfRitualIngredients;
                case "lich": return lichRitualIngredients;
                case "forest_fairy": return forestFairyRitualIngredients;
                case "shadow": return shadowRitualIngredients;
                case "slime": return slimeRitualIngredients;
                case "infernal": return infernalRitualIngredients;
                case "tideborn": return tidebornRitualIngredients;
                case "stoneborn": return stonebornRitualIngredients;
                case "aetherborn": return aetherbornRitualIngredients;
                case "sylvan": return sylvanRitualIngredients;
                case "voidborn": return voidbornRitualIngredients;
                case "crystallian": return crystallianRitualIngredients;
                case "zephyr": return zephyrRitualIngredients;
                case "changeling": return changelingRitualIngredients;
                case "frostborn": return frostbornRitualIngredients;
                default: return new String[0];
            }
        }

        public boolean isRaceEnabled(String race) {
            String id = astramusfate.wizardry_tales.api.wizardry.Race.normalize(race);
            if ("human".equals(id)) return true;
            if (!enabled) return false;
            switch (id) {
                case "dragonborn": return dragonbornEnabled;
                case "vampire": return vampireEnabled;
                case "succubus": return succubusEnabled;
                case "werewolf": return werewolfEnabled;
                case "angel": return angelEnabled;
                case "lich": return lichEnabled;
                case "forest_fairy": return forestFairyEnabled;
                case "shadow": return shadowEnabled;
                case "slime": return slimeEnabled;
                case "infernal": return infernalEnabled;
                case "tideborn": return tidebornEnabled;
                case "stoneborn": return stonebornEnabled;
                case "aetherborn": return aetherbornEnabled;
                case "sylvan": return sylvanEnabled;
                case "voidborn": return voidbornEnabled;
                case "crystallian": return crystallianEnabled;
                case "zephyr": return zephyrEnabled;
                case "changeling": return changelingEnabled;
                case "frostborn": return frostbornEnabled;
                default: return true;
            }
        }

        public double configuredMultiplier(String[] entries, String key, double fallback) {
            if (entries == null || key == null) return fallback;
            for (String entry : entries) {
                if (entry == null) continue;
                String[] pair = entry.split("=", 2);
                if (pair.length != 2 || !key.equalsIgnoreCase(pair[0].trim())) continue;
                try {
                    double value = Double.parseDouble(pair[1].trim());
                    if (!Double.isNaN(value) && !Double.isInfinite(value) && value >= 0.0D) return value;
                } catch (NumberFormatException ignored) { }
            }
            return fallback;
        }
    }

    @Config.Comment("Stats and their configs! Like Strength stat, Agility, and more.")
    @Config.Name("Stats System")
    public static StatsSystem stats = new StatsSystem();

    public static class StatsSystem {

        @Config.Comment("If disabled, stats stop progressing and their gameplay effects are removed.")
        @Config.Name("0: Stats enabled?")
        public boolean enabled = true;

        @Config.Comment("If not allowed, status card will not work at all and will do nothing!")
        @Config.Name("Allow Status card")
        public boolean allow_status = true;
        @Config.RangeInt(min = 1)
        @Config.Comment("Each time stat passes this value, it gives +1 to this stat value.")
        @Config.Name("1: Strength cost")
        public int str_cost = 1000;

        @Config.RangeInt(min = 1)
        @Config.Comment("Maximum value this stat can get to.")
        @Config.Name("1: Strength max value")
        public int str_max = 20;

        @Config.RangeInt(min = 1)
        @Config.Comment("Each time stat passes this value, it gives +1 to this stat value.")
        @Config.Name("1: Constitution cost")
        public int con_cost = 2000;

        @Config.RangeInt(min = 1)
        @Config.Comment("Maximum value this stat can get to.")
        @Config.Name("1: Constitution max value")
        public int con_max = 20;

        @Config.RangeInt(min = 1)
        @Config.Comment("Each time stat passes this value, it gives +1 to this stat value.")
        @Config.Name("1: Agility cost")
        public int agi_cost = 500;

        @Config.RangeInt(min = 1)
        @Config.Comment("Maximum value this stat can get to.")
        @Config.Name("1: Agility max value")
        public int agi_max = 100;

        @Config.RangeInt(min = 1)
        @Config.Comment("Each time stat passes this value, it gives +1 to this stat value.")
        @Config.Name("1: Intelligence cost")
        public int int_cost = 2000;

        @Config.RangeInt(min = 1)
        @Config.Comment("Maximum value this stat can get to.")
        @Config.Name("1: Intelligence max value")
        public int int_max = 20;
    }

    @Config.Comment("Balance for Tales spells")
    @Config.Name("Spells")
    public static Spells spells = new Spells();

    public static class Spells {
        @Config.Comment("If enabled - Tales has spells, if disabled - Tales has no spells. Simple!")
        @Config.Name("Spells")
        public boolean spells = true;

        @Config.Comment("If true, then Alohomora spell will be able to open arcane locked chests.")
        @Config.Name("Should Alohomora open Arcane Locked chests?")
        public boolean alohomora_arcane_locks = true;

        @Config.Comment("If true, then Steal spell usage on Wizards will cause them be angry.")
        @Config.Name("Should Steal spell anger wizards?")
        public boolean steal_anger_wizards = true;

        @Config.Comment("List of entities that can be enraged by usage of Steal spell")
        @Config.Name("Enraged by Steal spell entities")
        public String[] steal_anger_list = new String[]{"modid:mod_entity"};

        @Config.Comment("List of entities that can't be charmed with Charm spell.")
        @Config.Name("Can't be affected by Charm spell")
        public String[] charm_blacklist = new String[]{"modid:mod_entity"};

    }

    @Config.Comment("Tweaks and Additions Tales does")
    @Config.Name("Additions")
    public static Additions addon = new Additions();

    public static class Additions {

        @Config.Comment("Should we run dialogue with Tenebria when player is Reincarnated and enters first time?")
        @Config.Name("First enter Dialogue")
        public boolean first_enter_dialogue = false;

        @Config.Comment("Should we give player Tales guidebook when player first time enters world?")
        @Config.Name("First enter Book")
        public boolean first_enter_book = true;

        @Config.Comment("Should we give player EBWiz guidebook when player first time enters world?")
        @Config.Name("First enter EBWiz Book")
        public boolean first_enter_book_ebw = false;

        @Config.Comment("Should we give player Status card on first time?")
        @Config.Name("First enter Status Card")
        public boolean first_enter_status = true;

        @Config.Comment("Cosmetic halo for testers and contributors; this perk grants no gameplay abilities or permissions.")
        @Config.Name("Testers Perk")
        public boolean testers_perk = true;

        @Config.Comment({"Optional default element for the tester-perk halo. If set, every player receives this visual.",
                "Leave empty to show the halo only to configured testers and contributors."})
        @Config.Name("Default Tester Perk Element")
        public String defaultTesterPerkElement = "";

        @Config.Comment("If enabled - You need to learn how to cast spells first to use them properly!")
        @Config.Name("Spells Learning")
        public boolean learning = false;

        @Config.Comment("If enabled - After death monsters will drop crystals basing of their max health.")
        @Config.Name("Monsters Drop Crystals?")
        public boolean monsters_drop_crystals = true;

        @Config.Comment("Now when shift+clicking with wand on block, if minion is chosen, it will make it move to it (in 16 blocks radius)")
        @Config.Name("Command Minions Additions")
        public boolean command_minions = true;

        @Config.Comment("If this true - Wizards will anger at you if you'll open their chest")
        @Config.Name("Wizards Anger at opening their Chests?")
        public boolean anger_chests_opened = true;

        @Config.Comment("If this true - Wizards will anger at you if you'll use their Arcane Workbench")
        @Config.Name("Wizards Anger at using their Arcane Workbench?")
        public boolean anger_table_use = true;

        @Config.Comment("Require a complete Wizardry armour set before casting spells at or above the selected tier. Any Wizardry armour set, including the basic set, qualifies.")
        @Config.Name("Casting Wearing Requirement")
        public boolean cast_worn_req = false;

        @Config.RangeInt(min = 0, max = 3)
        @Config.Comment({"When Casting Wearing Requirement is enabled, spells of this tier and higher require a complete Wizardry armour set.", "0 - Novice, 1 - Apprentice, 2 - Advanced, 3 - Master"})
        @Config.Name("Casting Wearing Requirement: Tier")
        public int cast_worn_req_tier = 2;

        @Config.Comment("When shift-clicked spell-book, you can cast spell using your sources of mana(wands, armor)")
        @Config.Name("Cast with Book")
        public boolean cast_with_book = false;

        @Config.Comment("Curses like Undead Curse will make Undead mobs passive to you?")
        @Config.Name("Undead Mobs Passive to Undead cursed Players?")
        public boolean curses_passive = true;

        @Config.RequiresMcRestart
        @Config.Comment("Now with Curse of Undead you become Zombie!!!")
        @Config.Name("Curse of Undead Visual change")
        public boolean curse_undead_visual = true;

        @Config.Comment("Do Curses can migrate from one body of player to another?(This means player will still have curse after death, same with Blessings)")
        @Config.Name("Curses will migrate")
        public boolean curse_migration = false;

        @Config.Comment("If you will enter in water with spellbook in hand, it will turn ruined one...")
        @Config.Name("Ruin Spell books if in water?")
        public boolean spellbook_in_water = false;

        @Config.Comment("If enabled - Then all monsters will have leveling system which can make game harder. Is made specifically for player stats system.")
        @Config.Name("Monsters Leveling")
        public boolean monsters_leveling = false;

        @Config.Comment("If enabled - Then all summons will try to follow caster if possible.")
        @Config.Name("Summon follows Caster")
        public boolean summons_follow = true;

        @Config.Comment("If enabled - Then all mind controlled entities will try to follow caster if possible.")
        @Config.Name("Mind Controlled follows Caster")
        public boolean mind_control_follow = true;

        @Config.RequiresMcRestart
        @Config.Comment("They looks different, and you can craft them easier, and, that's all! They're same as usual, but not require gold to create!")
        @Config.Name("New Magical Wands")
        public boolean magical_wands = true;

        @Config.RequiresMcRestart
        @Config.Comment("Magical Grimoires!")
        @Config.Name("New Magical Grimoires")
        public boolean magical_grimoires = true;

        @Config.Comment("Tenebria crown allows seeing entity health and id.")
        @Config.Name("Denied to see through Tenebria crown")
        public String[] tenebriaCrownBlacklist = new String[]{"modid:mod_entity", "realrender:dummy"};

    }

    @Config.Comment("Change their frequency, or allowed dimensions")
    @Config.Name("Structures of Tales")
    public static Structures struct = new Structures();

    public static class Structures {
        @Config.RangeInt(min = 20, max = 5000)
        @Config.Comment("Spawn chance of Altar structure, so bigger - means lower chance")
        @Config.Name("1: Altar Rarity")
        public int altar = 800;

        @Config.Comment("Allowed to spawn Altar dimensions")
        @Config.Name("1: Altar Dimensions")
        public int[] altar_dims = {0};

        @Config.RangeInt(min = 20, max = 5000)
        @Config.Comment("Spawn chance of Altar structure, so bigger - means lower chance")
        @Config.Name("1: Teleportation Anchor Rarity")
        public int anchor = 1000;

        @Config.Comment("Allowed to spawn Anchor dimensions")
        @Config.Name("1: Teleportation Anchor Dimensions")
        public int[] anchor_dims = {0};

        @Config.RangeInt(min = 20, max = 5000)
        @Config.Comment("Spawn chance of this structure, so bigger - means lower chance")
        @Config.Name("1: Teleportation Anchor(Not Peaceful) Rarity")
        public int anchor_angry = 900;

        @Config.Comment("Allowed to spawn dimensions")
        @Config.Name("1: Teleportation Anchor(Not Peaceful) Dimensions")
        public int[] anchor_angry_dims = {0};

        @Config.RangeInt(min = 20, max = 5000)
        @Config.Comment("Spawn chance of this structure, so bigger - means lower chance")
        @Config.Name("1: Young Wizards Houses Rarity")
        public int novice_house = 700;

        @Config.Comment("Allowed to spawn dimensions")
        @Config.Name("1: Young Wizards Houses Dimensions")
        public int[] novice_house_dims = {0};

        @Config.RangeInt(min = 20, max = 5000)
        @Config.Comment("Spawn chance of this structure, so bigger - means lower chance")
        @Config.Name("1: Flying Libraries Rarity")
        public int flying_lib = 1200;

        @Config.Comment("Allowed to spawn dimensions")
        @Config.Name("1: Flying Libraries Dimensions")
        public int[] flying_lib_dims = {0};

        @Config.RangeInt(min = 20, max = 5000)
        @Config.Comment("Spawn chance of this structure, so bigger - means lower chance")
        @Config.Name("1: Flying Big Libraries Rarity")
        public int flying_lib_big = 1500;

        @Config.Comment("Allowed to spawn dimensions")
        @Config.Name("1: Flying Big Libraries Dimensions")
        public int[] flying_lib_big_dims = {0};

        @Config.RangeDouble(min = 0.0, max = 1.0)
        @Config.Comment("The chance for wizard towers to have an evil female wizard and chest inside.")
        @Config.Name("1: Old Female Wizards Evil chance")
        public double evilLadyWizardChance = 0.2;

        @Config.RangeInt(min = 20, max = 5000)
        @Config.Comment("Spawn chance of this structure, so bigger - means lower chance")
        @Config.Name("1: Old Female Wizards Towers Rarity")
        public int lady_wizard = 900;

        @Config.Comment("Allowed to spawn dimensions")
        @Config.Name("1: Old Female Wizards Dimensions")
        public int[] lady_wizard_dims = {0};

        @Config.RangeInt(min = 20, max = 5000)
        @Config.Comment("Spawn chance of this structure, so bigger - means lower chance")
        @Config.Name("1: Libraries Rarity")
        public int lib = 1500;

        @Config.Comment("Allowed to spawn dimensions")
        @Config.Name("1: Libraries Dimensions")
        public int[] lib_dims = {0};

        @Config.RangeInt(min = 20, max = 5000)
        @Config.Comment("Spawn chance of this structure, so bigger - means lower chance")
        @Config.Name("1: Underground House Rarity")
        public int underground_house = 900;

        @Config.Comment("Allowed to spawn dimensions")
        @Config.Name("1: Underground House Dimensions")
        public int[] underground_house_dims = {0};

        @Config.RangeInt(min = 20, max = 5000)
        @Config.Comment("Spawn chance of Altar structure, so bigger - means lower chance")
        @Config.Name("1: Aterna's Shrine")
        public int shrine_healing = 1700;

        @Config.Comment("Allowed to spawn Altar dimensions")
        @Config.Name("1: Aterna's Shrine Dimensions")
        public int[] shrine_healing_dims = {0};

        @Config.RangeInt(min = 20, max = 5000)
        @Config.Comment("Spawn chance of this structure, so bigger - means lower chance")
        @Config.Name("1: Spell-Witch Hut Rarity")
        public int spell_witch_hut = 700;

        @Config.Comment("Allowed to spawn dimensions")
        @Config.Name("1: Spell-Witch Hut Dimensions")
        public int[] spell_witch_hut_dims = {0};

        @Config.Comment("Loot injection entries")//Thanks to Dan's Ancient Spellcraft
        @Config.Name("0: Where Tales loot be found in?")
        public String[] tales_loot_entries = new String[]{
                "minecraft:chests/desert_pyramid",
                "minecraft:chests/jungle_temple",
                "minecraft:chests/stronghold_corridor",
                "minecraft:chests/stronghold_crossing",
                "minecraft:chests/stronghold_library",
                "minecraft:chests/igloo_chest",
                "minecraft:chests/woodland_mansion",
                "minecraft:chests/end_city_treasure"
        };
    }

    @Config.Comment("Different options about Talking Wizards, and some other stuff")
    @Config.Name("Living Surrounding")
    public static Surrounding living_sur = new Surrounding();

    public static class Surrounding {

        @Config.Comment("If yes - Female Wizards and Male Wizards will talk")
        @Config.Name("Do Old Wizards talk?")
        public boolean wizard_talk = true;

        @Config.Comment({"If this true - Villagers will not be okay if you open their chest when they see you", "WARNING: Potentially can make you lose Reputation at village when opening chests on Village territory, and make Golems of the Village attack you!"})
        @Config.Name("Villagers can be Angry")
        public boolean anger_opening_village_chests = false;

        @Config.RangeDouble(min = 1.0)
        @Config.Comment("How often Wizards will talk in seconds?")
        @Config.Name("Talking Interval")
        public double talk_time = 54.0;

        @Config.Comment("When they talk with you while you near them")
        @Config.Name("Chatting")
        public String[] chat = {"Might I interest you in any spells, perhaps?", "Magic is everywhere, if you know where to look", "There is still much to be learned about the arcane arts, adventurer",
                "Perhaps you have learned something yourself that you wish to share?", "Studying the arcane is most fascinating, don't you think?", "The duty of Wizard is to protect their house, and their hearth", "I would like to talk about Spells",
                "Cataclysm destroyed most of big buildings that was here", "I remember how it feels when you lose your loved ones", "I can't imagine how long it will take to create a new spell", "Greetings, traveller. What brings you here?",
                "Elemental Creatures are truly dangerous!", "I've seen big white spider recently, their name is White Spiders, and they manipulate the space and time around them",
                "Spellcasting Witches is my terrible nightmare...", "A lot of us become simply Mad, and becoming Angry, because of how Magic affects our old bodies... someone even just stalks others in different places",
                "Cataclysm changed everything..",
                "Someone maybe will have a way to become eternal...", "Most people do not know how this feels to lose your memories sometimes...",
                "Is it just me, or i heard strange sound over there?", "Dear traveller, you should buy something, or i will go sleep", "My memories fade...", "Weather isn't good last days"};

        @Config.Comment("When they're attacking monsters")
        @Config.Name("Attacking Monsters")
        public String[] monsters = {"Be gone, foul creatures!", "Leave me alone, pests!", "Undead beings are not welcome here, shoo!", "Away with you, creatures of darkness!", "This is all I need! Get out of here, monsters!",
                "Return to the caves from whence you came, evil creatures!", "Die!"};

        @Config.Comment("When they're attacking player")
        @Config.Name("Attacking Player")
        public String[] players = {"You will regret that decision, traveller!", "What do you think you are doing?!", "You will pay for your carelessness, adventurer!", "Be ready to defend yourself, villain!", "Prepare to feel my wrath!", "Your death is near!", "Die!"};

        @Config.Comment("When trying to talk with Young Wizards - they can say you this")
        @Config.Name("Young Wizards Phrases")
        public String[] young_tells = {"Sorry, but i'm relaxing here!", "Spells are so great thing to use!", "As teacher says: We always know what we want, but we don't.. But what actually that means...", "Ugh... failed spell creation once more!", "It's so terrible that Elemental Monsters appearing, so i even thinking to buy Scroll of Holy Barrier for my house!",
                "I have nothing to say to you", "Sometimes i totally lose my memory.. what i was doing... i'm like in a time loop, but different! I can't understand this really..", "Midnight Traders are best!", "Do you have Familiar?", "I've used my last Teleportation Scroll this week! Oh no!", "If you can teach me magic i'll be glad!"};

        @Config.Comment("When they're attacking monsters")
        @Config.Name("Young Wizard Monsters")
        public String[] young_monsters = {"You shouldn't exist!", "I hate those monsters...", "Eh, once more i need to do this, i so tired of this!", "How... nevermind", "Oh, i found... nothing valuable! Yay! (I'm crying, okay?!)", "Just die already!"};

        @Config.Comment("When they're attacking player")
        @Config.Name("Young Wizard Player")
        public String[] young_players = {"Please, just go away!", "WHAT THE OCTOPUS ARE YOU DOING!!!", "DIE!", "Defend!", "I'll try my best to kill you", "Your bones will be turned to dust!", "Why are you still alive?!"};

    }

    @Config.Comment("Compats for different mods to bridge Wizardry and them")
    @Config.Name("Compats")
    public static Compat compat = new Compat();

    public static class Compat {
        @Config.RangeDouble(min = 1.0D)
        @Config.Comment("Transition speed used by race size and attribute changes.")
        @Config.Name("Race transition time")
        public double race_transition = 15.0D;

        @Config.RequiresMcRestart
        @Config.Comment("Compat with Artemis lib, to allow changing player size with races/etc. (if false, there be no races such as Goblins for example)")
        @Config.Name("Artemis Lib")
        public boolean artemis_lib = true;

        @Config.RequiresMcRestart
        @Config.Comment("Compat with botania, adds some recipes to get various materials.")
        @Config.Name("Botania")
        public boolean botania = true;

        @Config.RequiresMcRestart
        @Config.Comment({"Compat with Vampirism, adds healing effect for Necromancy attack spells.",
                "Also with this enabled, Vampires are better at casting Ice and Necromancy spells. (Potency, charge-up, cooldown)" +
                        "But, usage of other Elements spells costs a lot more for them."})
        @Config.Name("Vampirism")
        public boolean vampirism = true;
    }

    /**
     * Converts the given strings to an array of {@link ResourceLocation}s
     */
    public static ResourceLocation[] toResourceLocations(String[] strings) {
        return Arrays.stream(strings).map(s -> new ResourceLocation(s.toLowerCase(Locale.ROOT).trim())).toArray(ResourceLocation[]::new);
    }

    /**
     * Converts the given string to {@link ResourceLocation}
     */
    public static ResourceLocation toResourceLocation(String string) {
        return new ResourceLocation(string.toLowerCase(Locale.ROOT).trim());
    }
}
