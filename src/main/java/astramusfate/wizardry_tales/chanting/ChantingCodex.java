package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.ChantingPermissions;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.packets.PacketSyncChantingCodex;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.Constants;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Documentation catalogue and server-authoritative capability checks for Chanting. */
public final class ChantingCodex {
    public static final String DATA_KEY = "wizardry_tales_chanting_codex";
    private static final String BYPASS_SNAPSHOT_KEY = "BypassSnapshot";
    private static final String SECOND_VOICE_ENABLED_SNAPSHOT_KEY = "SecondVoiceEnabledSnapshot";
    private static final String SECOND_VOICE_GRANTED_SNAPSHOT_KEY = "SecondVoiceGrantedSnapshot";
    private static final String SECOND_VOICE_MANA_SNAPSHOT_KEY = "SecondVoiceInfiniteManaSnapshot";
    private static final String SECOND_VOICE_STRAIN_SNAPSHOT_KEY = "SecondVoiceIgnoreStrainSnapshot";
    private static final String SECOND_VOICE_SKILL_SNAPSHOT_KEY = "SecondVoiceIgnoreSkillsSnapshot";
    private static final String SECOND_VOICE_EFFECTS_SNAPSHOT_KEY = "SecondVoiceEnhancedEffectsSnapshot";

    public enum Category {
        OVERVIEW("Overview"), POWERS("Powers"), SHAPES("Shapes"), PARAMETERS("Parameters"),
        CONDITIONS("Conditions"), COSMETICS("Cosmetics"), FILTERS("Filters");

        public final String title;
        Category(String title) { this.title = title; }
    }

    public enum Match {
        POWER, SHAPE, PARAMETER, CONDITION, COSMETIC_FX, COSMETIC_ELEMENT, FILTER
    }

    public enum Difficulty {
        NOVICE("I", "Novice"), APPRENTICE("II", "Apprentice"), ADEPT("III", "Adept"),
        EXPERT("IV", "Expert"), MASTER("V", "Master");
        public final String numeral;
        public final String title;
        Difficulty(String numeral, String title) { this.numeral = numeral; this.title = title; }
    }

    public static final class Feature {
        public final String id;
        public final String name;
        public final String description;
        public final String usefulness;
        public final String example;
        public final Category category;
        public final Difficulty difficulty;
        public final Match match;
        public final List<String> aliases;

        private Feature(String id, String name, String description, String usefulness, String example,
                        Category category, Difficulty difficulty, Match match, String... aliases) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.usefulness = usefulness;
            this.example = example;
            this.category = category;
            this.difficulty = difficulty;
            this.match = match;
            this.aliases = Collections.unmodifiableList(Arrays.asList(aliases));
        }
    }

    private static final Map<String, Feature> FEATURES = new LinkedHashMap<>();
    private static final Map<Category, List<Feature>> BY_CATEGORY = new EnumMap<>(Category.class);
    private static Set<String> clientDisabledFeatures = new LinkedHashSet<>();
    private static boolean clientBypass;
    private static boolean clientChantingEnabled = true;
    private static boolean clientSecondVoiceEnabled;
    private static boolean clientSecondVoiceGranted;
    private static boolean clientSecondVoiceInfiniteMana;
    private static boolean clientSecondVoiceIgnoreStrain;
    private static boolean clientSecondVoiceIgnoreSkillRequirements;
    private static boolean clientSecondVoiceEnhancedSpellEffects;

    static {
        for (Category category : Category.values()) BY_CATEGORY.put(category, new ArrayList<Feature>());


        add(Category.POWERS, "ignite", "Ignite", "Sets the selected mob or block on fire.", "Light fires or set hostile creatures ablaze.", "mana, shape entity, ignite", Match.POWER, "ignite", "burn");
        add(Category.POWERS, "explode", "Explode", "Creates an explosion at the target.", "Damage enemies or clear a small area.", "mana, shape block, explode", Match.POWER, "explode");
        add(Category.POWERS, "thunder", "Thunder", "Summons lightning at the target.", "Strike a creature or a point in the world.", "mana, shape entity, thunder", Match.POWER, "thunder");
        add(Category.POWERS, "freeze", "Freeze", "Freezes living targets and compatible liquids. On solid blocks, it creates temporary crystalline frost that weakens the surface without changing the block's original properties.", "Freeze a target, reshape a liquid surface, or coat solid blocks in frost. Block coating scales with potency and duration; cobwebs, air, fire, portals, liquids and configured blacklist entries are excluded. Fortified blocks keep their mining protection. Undo Magic removes a coating; Telepathy reports its potency, time remaining and hardness change.", "mana, shape block, freeze, potency 3, duration 60", Match.POWER, "freeze");
        add(Category.POWERS, "fly", "Fly", "Grants temporary magical flight to yourself or an aimed player. On the ground, W walks and Space takes off. In the air, Space ascends and Shift descends; W accelerates a glide, where looking up creates lift, looking level glides down, and looking down dives. A and D strafe; S brakes. Releasing W returns you toward a hover. Flight speed scales with power, while duration controls how long the wings remain.", "Walk normally after landing; press Space to take off again. Other players see your unfolding, moving and fading wings in your selected Chanting color. Undo Magic ends flight.", "mana, shape me, power 4, duration 30, fly", Match.POWER, "fly");
        add(Category.POWERS, "break", "Break", "Instantly breaks supported blocks. Bedrock and command blocks are protected; obsidian needs power 3.", "Remove a block without mining tools.", "mana, power 3, shape block, break", Match.POWER, "break");
        add(Category.POWERS, "repair", "Repair", "Restores durability to the held item.", "Keep valuable tools and equipment in use.", "mana, repair", Match.POWER, "repair");
        add(Category.POWERS, "rust", "Rust", "Removes durability from the target's held item.", "Disarm an opponent by wearing down their equipment.", "mana, shape entity, rust", Match.POWER, "rust");
        add(Category.POWERS, "knockback", "Knockback", "Pushes a targeted creature or boat away from the cast center.", "Create space or move several nearby targets at once.", "mana, size 6, shape area, knockback", Match.POWER, "knockback");
        add(Category.POWERS, "mute", "Mute", "Prevents the target from making sounds temporarily.", "Quiet a noisy creature or hide your approach.", "mana, shape entity, mute", Match.POWER, "mute");
        add(Category.POWERS, "shrink", "Shrink", "Reduces the target's size for a limited time.", "Make a creature small enough to pass through tight spaces.", "mana, shape entity, shrink", Match.POWER, "shrink");
        add(Category.POWERS, "growth", "Growth", "Increases the target's size temporarily.", "Enlarge a creature for dramatic effect or protection.", "mana, shape entity, growth", Match.POWER, "growth");
        add(Category.POWERS, "vaporize", "Vaporize", "Removes targeted liquids and dries sponges.", "Clear water or lava from an area.", "mana, shape block, vaporize", Match.POWER, "vaporize");
        add(Category.POWERS, "spill", "Spill", "Places a source block of a registered fluid, including modded fluids.", "Create or redirect fluid at a selected location.", "mana, shape block, spill water", Match.POWER, "spill");
        add(Category.POWERS, "color", "Color", "Changes the color of sheep or vanilla blocks that support dye colors.", "Recolor sheep, wool, carpets, and other colorable blocks.", "mana, color blue, shape entity", Match.POWER, "color", "colour");
        add(Category.POWERS, "disguise", "Disguise", "Changes the caster's displayed identity and skin.", "Take on another player's appearance.", "mana, disguise as Notch", Match.POWER, "disguise");
        add(Category.POWERS, "blend_in", "Blend In", "Disguises the caster as the visible block beneath them, updating as they walk across different blocks.", "Hide in the surroundings by taking on the appearance of the surface block you stand on.", "mana, blend in, duration 30", Match.POWER, "blend", "blend in");
        add(Category.POWERS, "enchant", "Enchant", "Temporarily enchants the held item.", "Add a short-lived enchantment when it is needed.", "mana, enchant sharpness", Match.POWER, "enchant");
        add(Category.POWERS, "harvest", "Harvest", "Automatically harvests mature crops in the target area.", "Gather ready crops efficiently.", "mana, shape zone, harvest", Match.POWER, "harvest");
        add(Category.POWERS, "grow", "Grow", "Advances the growth of targeted crops.", "Help one crop or a whole patch mature sooner.", "mana, shape zone, grow", Match.POWER, "grow");
        add(Category.POWERS, "light", "Light", "Creates temporary magical light without placing a torch. Higher Power illuminates a larger sphere around the selected light source.", "Light a wider area by increasing Power.", "mana, power 4, shape block, light", Match.POWER, "light", "illuminate");
        add(Category.POWERS, "reflect", "Reflect", "Changes the trajectory of compatible incoming projectiles. Hostile Chanting Beam pulses are disrupted at the field.", "Turn an incoming projectile back along a reflected path or interrupt a hostile beam.", "mana, shape me, power 4, duration 10, reflect", Match.POWER, "reflect");
        add(Category.POWERS, "extinguish", "Extinguish", "Puts out fires and removes nearby fire blocks.", "Stop burning and clear nearby flames.", "mana, shape block, extinguish", Match.POWER, "extinguish");
        add(Category.POWERS, "shield", "Shield", "Creates a magical barrier that reduces or blocks supported incoming attacks while active.", "Protect yourself or an ally against projectiles and magical attacks.", "mana, shape me, power 4, duration 10, shield", Match.POWER, "shield");
        add(Category.POWERS, "barricade", "Barricade", "Rearranges eligible surrounding physical blocks into a temporary wall or rounded dome enclosure and returns them when it expires where possible. Entity cages draw material from around the target.", "Raise a wall or enclose a creature using nearby environmental materials.", "mana, shape entity, barricade", Match.POWER, "barricade");
        add(Category.POWERS, "fortify", "Fortify", "Temporarily protects targeted blocks from explosions and player mining.", "Protect a structure before a blast or while under attack.", "mana, size 5, duration 60, shape zone, fortify", Match.POWER, "fortify");
        add(Category.POWERS, "restore", "Restore", "Repairs recorded environmental block damage over time, including explosions, modded destruction, fluids, crops, and fire. It never restores entities.", "Keep repairing recorded damage throughout a selected area while preserving unrelated player edits.", "Mana, duration 10, size 10, shape zone, restore", Match.POWER, "restore", "repair explosion");
        add(Category.POWERS, "resurrect", "Resurrect", "Revives the nearest recorded non-player mob death near the targeted position, regardless of its cause of death. Revived mobs do not drop items or XP when they die again. Also accepts 'ressurect' and 'revive'.", "Bring back a mob lost to combat or the environment.", "mana, set range 30, shape block, resurrect", Match.POWER, "resurrect", "ressurect", "revive");
        add(Category.POWERS, "disarm", "Disarm", "Temporarily disables a mob spawner or disarms an enemy.", "Stop a spawner or prevent an enemy from using a weapon.", "mana, shape entity, duration 10, disarm", Match.POWER, "disarm");
        add(Category.POWERS, "transform", "Transform", "Temporarily changes the target's appearance to another creature. Flying forms also grant flight.", "Take on another creature's appearance; use a flying form to fly.", "mana, shape entity, transform cow", Match.POWER, "transform");
        add(Category.POWERS, "locate", "Locate", "Finds a player, biome, or creature within the chosen range and gives approximate direction and distance while the tracking duration remains active.", "Follow a directional clue to a nearby destination or creature.", "mana, range 128, duration 30, power 4, locate mob zombie", Match.POWER, "locate", "locateplayer", "findplayer");
        add(Category.POWERS, "stash", "Open Stash", "Opens your private extra inventory.", "Carry additional items without placing a chest.", "mana, open stash", Match.POWER, "stash");
        add(Category.POWERS, "sense", "Sense", "Marks nearby ores, containers, and blocks with a right-click action through walls for a short time.", "Find useful resources and interactive blocks without breaking or activating them.", "mana, set range 20, duration 10, sense", Match.POWER, "sense");
        add(Category.POWERS, "telepathy", "Telepathy", "Inspects a visible entity or block and opens a sanitized snapshot of its available gameplay information.", "Use shape entity or shape block. Details may include attributes, effects, equipment, permitted inventories, mod capabilities and recorded block history. Player details require consent or operator access.", "mana, shape entity, telepathy; mana, shape block, telepathy", Match.POWER, "telepathy");
        add(Category.POWERS, "telekinesis", "Telekinesis", "Maintains magical control over one visible entity or a movable non-TileEntity block. H releases; J places a held block.", "Use shape entity or shape block. Move the target through space; the mouse wheel adjusts distance and sneaking enables slower positioning. TileEntity blocks are currently rejected for safe inventory handling.", "mana, shape entity, duration 30, telekinesis", Match.POWER, "telekinesis");
        add(Category.POWERS, "stasis", "Stasis", "Temporarily arrests the movement of targeted non-player entities. Players are unaffected.", "Use shape entity for one target or shape area for nearby mobs, dropped items, boats, projectiles, and other entities. Duration sets the effect length.", "mana, shape entity, duration 10, stasis", Match.POWER, "stasis");
        add(Category.POWERS, "tool", "Tool", "Uses a virtual vanilla tool to perform its normal action on the selected block or creature; your held item is left alone. Name the tool after the power, such as hoe, shears, diamond_pickaxe, or flint_and_steel.", "Till dirt, shear sheep, or use a supported tool action at range.", "mana, shape block, tool hoe", Match.POWER, "tool", "use tool");
        add(Category.POWERS, "portal", "Portal", "Cast portal twice to connect two endpoints. Without an explicit target shape, each endpoint follows your aim and can hang in open air; a block hit uses its surface. Range sets the aim distance (4 blocks by default, up to 128). Use shape block to require a block surface or shape entity to place it on an aimed entity. Add portal X Y Z for a chosen destination, or portal dim <id> for a random safe destination near that dimension's spawn. With coordinates, add change dim <id> to select another dimension. Unsafe destinations move to a nearby safe floor or the dimension spawn. Destinations in the End always use a safe floor on the central island, even when coordinates are supplied.", "Move entities and projectiles through a temporary paired portal.", "mana, range 40, portal dim -1", Match.POWER, "portal");
        add(Category.POWERS, "attack", "Attack", "Deals magical damage to the target; more power deals more damage.", "Damage an enemy from a distance.", "mana, shape entity, power 5, attack", Match.POWER, "attack");
        add(Category.POWERS, "heal", "Heal", "Restores health to the target.", "Recover from injuries.", "mana, shape entity, heal", Match.POWER, "heal", "healing");
        add(Category.POWERS, "saturate", "Saturate", "Restores hunger to the target.", "Recover food when supplies are low.", "mana, saturate", Match.POWER, "saturate");
        add(Category.POWERS, "accelerate", "Accelerate", "Speeds up an entity or process.", "Help a target move or act faster.", "mana, shape entity, accelerate", Match.POWER, "accelerate");
        add(Category.POWERS, "place", "Place", "Places a block from the caster's inventory at the target.", "Build at a distance.", "mana, shape block, place", Match.POWER, "place");
        add(Category.POWERS, "remove", "Remove", "Removes the targeted block or object.", "Clear an obstruction.", "mana, shape block, remove", Match.POWER, "remove");
        add(Category.POWERS, "toggle", "Toggle", "Changes the state of a compatible redstone block.", "Operate doors, levers, buttons, and similar blocks remotely.", "mana, shape block, toggle", Match.POWER, "toggle");
        add(Category.POWERS, "pull", "Pull", "Draws the target toward or away from the caster.", "Bring a distant creature closer or push it away.", "mana, shape entity, pull in / pull out", Match.POWER, "pull");
        add(Category.POWERS, "undo_gravity", "Undo Gravity", "Prevents fall damage until the target lands.", "Make a fall safer.", "mana undo gravity", Match.POWER, "undo gravity");
        add(Category.POWERS, "undo_magic", "Undo Magic", "Removes supported magical effects, disguises, size changes, and magical constructs such as arrays and forcefields.", "Use shape entity to remove a visible construct or cancel supported magic on a creature; without a target shape, Undo Magic affects the caster.", "mana, shape entity, undo magic", Match.POWER, "undo magic", "cancel magic");
        add(Category.POWERS, "move", "Move", "Moves the targeted entity or relocates the selected block by the chosen offset.", "Reposition yourself, another target, or a block. Block movement preserves block state and supported TileEntity data.", "mana, shape block, move 0 5 0", Match.POWER, "move");
        add(Category.POWERS, "teleport", "Teleport", "Teleports the target entity or relocates the selected block to a relative or focused location.", "Use focus tp with absolute coordinates, or supply an offset to move a block relative to its current position.", "mana, shape block, focus tp 110 70 606", Match.POWER, "teleport", "teleportation", "tp");
        add(Category.POWERS, "change_dimension", "Change Dimension", "Travels between dimensions with a transition effect.", "Reach another dimension.", "mana change dim -1", Match.POWER, "change dimension", "change dimensions", "change dim");
        add(Category.POWERS, "make_weather", "Make Weather", "Changes the world's weather.", "Call or clear rain and storms.", "mana, make weather rain", Match.POWER, "weather");
        add(Category.POWERS, "set_time", "Set Time", "Changes the world's time of day.", "Choose day or night.", "mana, set time day", Match.POWER, "time");
        add(Category.POWERS, "apply", "Apply", "Applies a potion effect to the target.", "Grant a chosen beneficial or harmful effect.", "mana, shape entity, apply speed", Match.POWER, "apply");
        add(Category.POWERS, "create", "Create", "Creates an item by registry name.", "Conjure a permitted item directly.", "mana, create diamond_axe", Match.POWER, "create", "conjure");
        add(Category.POWERS, "replica", "Replica", "Replicates a known spell or permitted object.", "Repeat a known magical effect.", "mana, replica magic_missile", Match.POWER, "replica", "replicate");
        add(Category.POWERS, "summon", "Summon", "Calls a creature or magical construct to the target area.", "Create a temporary helper or companion.", "Mana, lifetime 10, health 20, power 2, summon zombie_minion", Match.POWER, "summon");
        add(Category.POWERS, "sleep", "Sleep", "Temporarily puts a creature to sleep. Right-click it with an empty hand to levitate and carry it until it wakes or its sleep expires.", "Quiet a creature and magically move it to another place.", "mana, shape entity, duration 30, sleep", Match.POWER, "sleep");

        add(Category.SHAPES, "entity", "Entity", "Targets the entity you are looking at.", "Aim a chant at one creature or player.", "mana, shape entity, ignite", Match.SHAPE, "entity", "entities");
        add(Category.SHAPES, "block", "Block", "Targets the block you are looking at.", "Use a chant on a single block.", "mana, shape block, freeze", Match.SHAPE, "block", "blocks");
        add(Category.SHAPES, "area", "Area", "Targets nearby entities within the selected radius.", "Affect several nearby creatures at once.", "mana, size 10, shape area, freeze", Match.SHAPE, "area");
        add(Category.SHAPES, "zone", "Zone", "Targets a circular patch of exposed blocks on the surface you aim at. Ground targets use a horizontal disk; wall and ceiling targets use a disk aligned to the struck face. A chant containing Break extends its selected ground columns downward by size, up to 40 blocks.", "Affect a group of blocks across the aimed surface or excavate downward.", "mana, size 5, shape zone, freeze", Match.SHAPE, "zone");
        add(Category.SHAPES, "surround", "Surround", "Targets a one-block-wide perimeter of exposed ground around the entity you are looking at. The entity's occupied footprint is excluded. Size moves the ring farther from the target.", "Apply a block effect around a creature without placing it under its feet.", "mana, shape surround, ignite", Match.SHAPE, "surround");
        add(Category.SHAPES, "sigil", "Sigil", "Leaves a trigger that activates when a creature steps on it.", "Prepare a trap or delayed effect.", "mana, lifetime 5, size 2, shape sigil, ignite", Match.SHAPE, "sigil");
        add(Category.SHAPES, "projectile", "Projectile", "Shoots a spell that activates when it hits a block or entity.", "Deliver an effect at a distance.", "mana, shape projectile, ignite", Match.SHAPE, "projectile");
        add(Category.SHAPES, "inscribe", "Inscribe", "Stores a chant on the held item for its use condition.", "Trigger a chant with an item or weapon.", "mana, shape inscribe, apply strength", Match.SHAPE, "inscribe", "scribe");
        add(Category.SHAPES, "adjust", "Adjust", "Changes the conditions of an inscribed chant.", "Control when an inscribed effect runs.", "mana, shape adjust, add condition on hit", Match.SHAPE, "adjust", "change");
        add(Category.SHAPES, "array", "Array", "Repeats a chant while it remains active. Pair it with Zone to repeat block effects across an area.", "Repeat an effect over time on entities or a selected block zone.", "mana, size 10, lifetime -1, delay 10, shape array, shape zone, ignite", Match.SHAPE, "array");
        add(Category.SHAPES, "beam", "Beam", "Channels a directed magical ray along the caster's aim and applies the chant's power or combined powers through the normal Chanting execution path. Powers build gradually while the beam stays on the same target. Duration sets the maximum channel time and is also passed to powers that use effect duration.", "For voice casts, speak while holding B to gather energy in your palm; releasing B launches the beam. Any Chanting power can be used, and multiple powers can be combined in one chant. Each power follows its usual target, filter, protection and permission rules. Cancel early with the configurable Cancel Active Chant key, by recasting the same chant, or with the reserved voice phrase.", "mana, shape beam, heal, apply regeneration, duration 30, interval 20", Match.SHAPE, "beam");
        add(Category.SHAPES, "me", "Me", "Uses the caster as the target.", "Apply an effect to yourself.", "mana, shape me, heal", Match.SHAPE, "me");

        add(Category.PARAMETERS, "power", "Power", "Sets the strength of a chant.", "Increase damage, size changes, or repair strength.", "mana, power 2, shape entity, attack", Match.PARAMETER, "power", "potency", "damage");
        add(Category.PARAMETERS, "range", "Range", "Sets how far a chant can reach and increases its mana cost as range grows.", "Reach distant targets when the extra mana cost is worth it.", "mana, set range 30, shape block, ignite", Match.PARAMETER, "range");
        add(Category.PARAMETERS, "size", "Size", "Sets an area radius or size multiplier.", "Affect a larger region or change creature scale.", "mana, size 10, shape area, freeze", Match.PARAMETER, "size", "radius");
        add(Category.PARAMETERS, "duration", "Duration", "Sets how long an effect lasts in seconds. On Beam, it also sets the maximum channel time; power effects that use duration receive the same value.", "For example, Beam Freeze applies a frost coating for the chosen duration, refreshed while the beam remains on the block.", "mana, shape beam, freeze, duration 30, interval 20", Match.PARAMETER, "duration");
        add(Category.PARAMETERS, "delay", "Delay", "Waits the chosen number of seconds before the next chant part.", "Schedule effects in sequence.", "mana, delay 5, apply speed", Match.PARAMETER, "delay");
        add(Category.PARAMETERS, "lifetime", "Lifetime", "Sets how long a construct or shield remains.", "Control how long a summoned object lasts.", "mana, lifetime 20, shield", Match.PARAMETER, "lifetime");
        add(Category.PARAMETERS, "health", "Health", "Sets the health of a summoned creature.", "Choose how durable a summoned ally will be.", "mana, health 10, lifetime 10, summon zombie_minion", Match.PARAMETER, "health");
        add(Category.PARAMETERS, "focus", "Focus", "Chooses whether a chant focuses on the caster, focal entity, block, or another target.", "Direct a chant toward a specific part of its target context.", "mana, focus caster, heal", Match.PARAMETER, "focus");
        add(Category.PARAMETERS, "caster_look", "Caster Look", "Uses the caster's look direction as the teleport offset, including the inverted direction form.", "Teleport yourself or a focused target along the direction you are facing.", "Mana, power 2, teleport caster look / teleport caster inv look", Match.PARAMETER, "caster look", "caster inv look");
        add(Category.PARAMETERS, "count", "Count", "Sets a number of repeated objects or effects.", "Choose the number of summoned or repeated effects.", "mana, count 3, summon wolf", Match.PARAMETER, "count");
        add(Category.PARAMETERS, "interval", "Interval", "Sets how often a repeating effect attempts an application, measured in game ticks. One tick is 1/20 second at 20 TPS. Beam defaults to 20 ticks; Array keeps its existing 5-tick cadence unless Interval is supplied.", "Choose a safe repetition frequency. Beam has a server-configured minimum and maximum, and invalid or unsupported combinations are rejected.", "mana, shape beam, heal, duration 30, interval 20", Match.PARAMETER, "interval");
        add(Category.PARAMETERS, "owner", "Owner", "Adds or removes an owner restriction for a summon.", "Allow or remove ownership limits on summoned creatures.", "mana, remove owner, summon wolf", Match.PARAMETER, "owner");
        add(Category.PARAMETERS, "seal_owner", "Seal Owner", "Restricts an inscribed item, sigil, or array so only its creator can activate it.", "Keep your prepared chants private to you.", "mana, seal owner, shape sigil, heal", Match.PARAMETER, "seal owner");

        add(Category.CONDITIONS, "damage", "Damage", "Runs an adjusted chant when its holder takes damage.", "React automatically to danger.", "mana, shape adjust, add condition on damage", Match.CONDITION, "damage", "damaged");
        add(Category.CONDITIONS, "hit", "Hit", "Runs an adjusted chant when its holder hits a target.", "Attach an effect to a successful attack.", "mana, shape adjust, add condition on hit", Match.CONDITION, "hit", "hitting");
        add(Category.CONDITIONS, "night_condition", "Night", "Runs when the condition is night.", "Make effects depend on the time of day.", "mana, shape adjust, add condition on night", Match.CONDITION, "night");
        add(Category.CONDITIONS, "day_condition", "Day", "Runs when the condition is day.", "Make effects depend on daylight.", "mana, shape adjust, add condition on day", Match.CONDITION, "day");
        add(Category.CONDITIONS, "sneak", "Sneak", "Runs while the holder is sneaking.", "Trigger an item chant discreetly.", "mana, shape adjust, add condition on sneak", Match.CONDITION, "sneak", "sneaking");
        add(Category.CONDITIONS, "use", "Use", "Runs when the adjusted item is used.", "Make a wand or tool activate its chant on use.", "mana, shape adjust, add condition on use", Match.CONDITION, "use");
        add(Category.CONDITIONS, "constant", "Constant", "Runs repeatedly while the condition remains active.", "Maintain an ongoing adjusted effect.", "mana, shape adjust, add condition on constant", Match.CONDITION, "constant", "tick", "update");
        add(Category.CONDITIONS, "light", "Light Level", "Runs when the target is in the selected light level.", "React to bright or dark surroundings.", "mana, shape adjust, add condition light add parameter 4", Match.CONDITION, "light");
        add(Category.CONDITIONS, "manual", "Manual", "Runs only when manually activated.", "Keep an adjusted chant under direct control.", "mana, shape adjust, add condition on manual", Match.CONDITION, "manual");

        add(Category.COSMETICS, "fx_off", "Off FX", "Disables potion swirls on the caster and affected entities, plus transient chant particles.", "Hide visual effects while keeping their gameplay effects.", "mana, off fx", Match.COSMETIC_FX, "off fx", "disable fx", "remove fx", "off effects", "disable effects");
        add(Category.COSMETICS, "element", "Element", "Chooses the elemental circle style for a chant.", "Match the chant's visual identity to its purpose.", "mana, element ice, freeze", Match.COSMETIC_ELEMENT, "fire", "ice", "earth", "lightning", "healing", "necromancy", "sorcery", "magic", "wind", "water");
        add(Category.COSMETICS, "hidden", "Hidden", "Hides the visual effects of a chant.", "Keep a magical action subtle.", "mana, hidden, ignite", Match.COSMETIC_FX, "hidden");

        add(Category.FILTERS, "filter_mobs", "Mobs", "Selects hostile mobs as targets.", "Exclude friendly creatures and players.", "mana, filter mobs, attack", Match.FILTER, "mob", "mobs");
        add(Category.FILTERS, "filter_summon", "Summon", "Selects creatures and constructs summoned by magic.", "Restrict an effect to summoned allies.", "mana, filter summon, locate", Match.FILTER, "summon", "summons", "construct", "constructs", "magic");
        add(Category.FILTERS, "filter_humans", "Humans", "Selects players, wizard characters, and villagers.", "Aim an effect at human characters and villagers.", "mana, filter humans, locate", Match.FILTER, "player", "players", "human", "humans", "humanlike", "humanlikes", "humanoid", "humanoids");
        add(Category.FILTERS, "filter_creatures", "Creatures", "Selects living creature entities.", "Target ordinary creatures.", "mana, filter creatures, freeze", Match.FILTER, "creature", "creatures");
        add(Category.FILTERS, "filter_living", "Living", "Selects living creatures except undead entities.", "Limit an effect to non-undead living targets.", "mana, filter living, heal", Match.FILTER, "living");
        add(Category.FILTERS, "filter_undead", "Undead", "Selects undead creatures.", "Focus effects on undead targets.", "mana, filter undead, attack", Match.FILTER, "undead", "undeads");
        add(Category.FILTERS, "filter_allies", "Allies", "Selects the caster and designated allies.", "Protect or affect friendly targets.", "mana, filter allies, heal", Match.FILTER, "ally", "allies");
        add(Category.FILTERS, "filter_health", "Health", "Selects targets based on a health threshold.", "Choose weakened targets or allies that need help.", "mana, if health 10, attack", Match.FILTER, "health");
    }

    private ChantingCodex() {}

    private static void add(Category category, String id, String name,
                            String description, String usefulness, String example,
                            Match match, String... aliases) {
        String featureId = category.name().toLowerCase(Locale.ROOT) + "." + id;
        Feature feature = new Feature(featureId,
                name, description, usefulness, example, category, difficultyFor(featureId), match, aliases);
        FEATURES.put(feature.id, feature);
        BY_CATEGORY.get(category).add(feature);
    }

    private static Difficulty difficultyFor(String featureId) {
        String id = featureId.substring(featureId.indexOf('.') + 1);
        if (featureId.startsWith("powers.")) {
            if (isOneOfId(id, "restore", "resurrect", "change_dimension", "portal", "fly")) return Difficulty.MASTER;
            if (isOneOfId(id, "fortify", "replica", "create", "summon", "teleport", "shield", "reflect", "telekinesis", "stasis",
                    "transform", "disguise", "blend_in", "sense", "barricade", "sleep")) return Difficulty.EXPERT;
            if (isOneOfId(id, "explode", "thunder", "freeze", "disarm", "apply", "accelerate", "move",
                    "place", "remove", "undo_magic", "vaporize", "spill", "color", "locate", "attack",
                    "pull", "knockback", "rust", "mute", "shrink", "growth", "enchant", "harvest", "telepathy")) return Difficulty.ADEPT;
            if (isOneOfId(id, "ignite", "heal", "light", "illuminate", "repair", "extinguish", "saturate", "grow")) return Difficulty.NOVICE;
            return Difficulty.APPRENTICE;
        }
        if (featureId.startsWith("shapes.")) {
            if (isOneOfId(id, "inscribe", "adjust", "array", "projectile", "sigil", "beam")) return Difficulty.EXPERT;
            if (isOneOfId(id, "area", "zone")) return Difficulty.ADEPT;
            return Difficulty.NOVICE;
        }
        if (featureId.startsWith("parameters.")) {
            if (isOneOfId(id, "range", "size", "duration", "power", "lifetime", "interval")) return Difficulty.APPRENTICE;
            return Difficulty.NOVICE;
        }
        if (featureId.startsWith("conditions.")) return Difficulty.APPRENTICE;
        if (featureId.startsWith("filters.")) return Difficulty.APPRENTICE;
        return Difficulty.NOVICE;
    }

    private static boolean isOneOfId(String id, String... values) {
        for (String value : values) if (value.equals(id)) return true;
        return false;
    }

    public static List<Feature> getFeatures(Category category) {
        return Collections.unmodifiableList(BY_CATEGORY.get(category));
    }

    public static List<Feature> getAllFeatures() {
        return Collections.unmodifiableList(new ArrayList<>(FEATURES.values()));
    }

    public static Feature findFeature(String key) {
        if (key == null) return null;
        String normalized = normalizeFeatureText(key).replace(' ', '_');
        Feature direct = FEATURES.get(normalized);
        if (direct != null) return direct;
        for (Feature feature : FEATURES.values()) {
            if (normalizeFeatureText(feature.name).equals(normalized.replace('_', ' '))
                    || feature.id.substring(feature.id.indexOf('.') + 1).equalsIgnoreCase(normalized)) return feature;
        }
        Feature aliasMatch = null;
        String normalizedText = normalized.replace('_', ' ');
        for (Feature feature : FEATURES.values()) {
            for (String alias : feature.aliases) {
                if (!normalizeFeatureText(alias).equals(normalizedText)) continue;
                if (aliasMatch != null && aliasMatch != feature) return null;
                aliasMatch = feature;
            }
        }
        return aliasMatch;
    }

    /** Finds a feature within one Codex tab by id, display name, or alias. */
    public static Feature findFeature(Category category, String key) {
        if (category == null || key == null) return null;
        String normalized = normalizeFeatureText(key);
        for (Feature feature : BY_CATEGORY.get(category)) {
            if (normalizeFeatureText(feature.id).equals(normalized)
                    || normalizeFeatureText(feature.id.substring(feature.id.indexOf('.') + 1)).equals(normalized)
                    || normalizeFeatureText(feature.name).equals(normalized)) return feature;
            for (String alias : feature.aliases) {
                if (normalizeFeatureText(alias).equals(normalized)) return feature;
            }
        }
        return null;
    }

    private static String normalizeFeatureText(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT)
                .replace('_', ' ').replaceAll("\\s+", " ");
    }

    /** Resolves a command argument to a power by id, display name, or chant alias. */
    public static Feature findPowerFeature(String key) {
        if (key == null) return null;
        Feature direct = findFeature(key);
        if (direct != null && direct.category == Category.POWERS && direct.match == Match.POWER) return direct;
        String normalized = key.trim().toLowerCase(Locale.ROOT).replace('_', ' ');
        for (Feature feature : BY_CATEGORY.get(Category.POWERS)) {
            if (feature.name.equalsIgnoreCase(key)
                    || feature.id.substring(feature.id.indexOf('.') + 1).replace('_', ' ').equals(normalized)) {
                return feature;
            }
            for (String alias : feature.aliases) {
                if (alias.equalsIgnoreCase(key) || alias.replace('_', ' ').equalsIgnoreCase(normalized)) return feature;
            }
        }
        return null;
    }

    public static boolean isPowerDisabled(String word) {
        Feature feature = findPowerFeature(word);
        return isFeatureDisabled(feature);
    }

    /** Checks the server-configured disabled feature list. */
    public static boolean isFeatureDisabled(Feature feature) {
        if (feature == null) return false;
        if (!Tales.chanting.chanting) return true;
        String shortId = feature.id.substring(feature.id.indexOf('.') + 1);
        String fullId = feature.id.toLowerCase(Locale.ROOT);
        if (clientDisabledFeatures.contains(fullId)
                || (feature.category == Category.POWERS && clientDisabledFeatures.contains(shortId.toLowerCase(Locale.ROOT)))) {
            return true;
        }
        if (Tales.chanting.disabledPowers != null) {
            for (String disabled : Tales.chanting.disabledPowers) {
                if (disabled == null) continue;
                if (feature.id.equalsIgnoreCase(disabled.trim())) return true;
                // Keep compatibility with older configs that stored bare power ids.
                if (feature.category == Category.POWERS && shortId.equalsIgnoreCase(disabled.trim())) return true;
            }
        }
        return false;
    }

    public static boolean isFeatureDisabled(Category category, String key) {
        return isFeatureDisabled(findFeature(category, key));
    }

    /** Checks the server-synced disabled feature list used by the client Codex. */
    public static boolean isClientFeatureDisabled(Feature feature) {
        if (feature == null) return false;
        if (!clientChantingEnabled) return true;
        String normalized = feature.id.toLowerCase(Locale.ROOT);
        if (clientDisabledFeatures.contains(normalized)) return true;
        return feature.category == Category.POWERS
                && clientDisabledFeatures.contains(normalized.substring(normalized.indexOf('.') + 1));
    }

    /** Backwards-compatible helper for callers that only know about powers. */
    public static boolean isClientPowerDisabled(String featureId) {
        if (featureId == null) return false;
        return isClientFeatureDisabled(findFeature(featureId));
    }

    /** True when the current chant token starts a disabled power phrase. */
    public static boolean isDisabledPowerPhrase(String... tokens) {
        if (tokens == null || tokens.length == 0) return false;
        for (Feature feature : BY_CATEGORY.get(Category.POWERS)) {
            if (!isPowerDisabled(feature.id)) continue;
            for (String alias : feature.aliases) {
                String[] pieces = alias.toLowerCase(Locale.ROOT).split(" ");
                if (pieces.length > tokens.length) continue;
                boolean matches = true;
                for (int i = 0; i < pieces.length; i++) {
                    if (!pieces[i].equalsIgnoreCase(tokens[i])) {
                        matches = false;
                        break;
                    }
                }
                if (matches) return true;
            }
        }
        return false;
    }

    /** The old inspection power was removed; preserve saved chants and report the migration explicitly. */
    public static boolean containsObsoleteShowPotions(List<String> words) {
        if (words == null || words.isEmpty()) return false;
        List<String> normalized = new ArrayList<>();
        for (String word : words) {
            if (word == null) continue;
            String value = normalizeFeatureText(word);
            if (!value.isEmpty()) Collections.addAll(normalized, value.split("\\s+"));
        }
        for (int i = 0; i + 1 < normalized.size(); i++) {
            if ("show".equals(normalized.get(i)) && "potions".equals(normalized.get(i + 1))) return true;
        }
        return false;
    }

    /**
     * Finds a disabled non-power feature used with its normal chant syntax.
     * Powers keep their existing behavior and are handled when the action runs.
     */
    public static Feature findDisabledNonPowerFeature(List<String> words) {
        return findDisabledNonPowerFeature(words, true);
    }

    public static Feature findDisabledNonPowerFeature(List<String> words, boolean checkDefaultShape) {
        if (words == null || words.isEmpty()) return null;
        for (int i = 0; i < words.size(); i++) {
            String token = normalizeFeatureText(words.get(i));
            Feature feature = null;
            if ("shape".equals(token)) {
                feature = findFeaturePhrase(Category.SHAPES, words, i + 1);
            } else if ("filter".equals(token)) {
                feature = findFeaturePhrase(Category.FILTERS, words, i + 1);
            } else if ("condition".equals(token)) {
                int conditionStart = i + 1;
                if (conditionStart < words.size() && "on".equalsIgnoreCase(words.get(conditionStart))) conditionStart++;
                feature = findFeaturePhrase(Category.CONDITIONS, words, conditionStart);
            } else if ("element".equals(token)) {
                feature = findFeaturePhrase(Category.COSMETICS, words, i);
            } else if ("off".equals(token) && i + 1 < words.size()
                    && "fx".equalsIgnoreCase(words.get(i + 1))) {
                feature = findFeature(Category.COSMETICS, "off fx");
            } else if ("hidden".equals(token)) {
                feature = findFeature(Category.COSMETICS, "hidden");
            }
            if (feature != null && isFeatureDisabled(feature)) return feature;

            Feature parameter = findFeaturePhrase(Category.PARAMETERS, words, i);
            if (parameter != null && isParameterPhrase(words, i, parameter)
                    && isFeatureDisabled(parameter)) return parameter;
        }

        // "me" is the default shape when a chant does not name another shape.
        boolean hasExplicitShape = false;
        for (String word : words) {
            if ("shape".equalsIgnoreCase(word)) {
                hasExplicitShape = true;
                break;
            }
        }
        if (checkDefaultShape && !hasExplicitShape) {
            Feature defaultShape = findFeature(Category.SHAPES, "me");
            if (isFeatureDisabled(defaultShape)) return defaultShape;
        }
        return null;
    }

    private static boolean isParameterPhrase(List<String> words, int index, Feature feature) {
        String shortId = feature.id.substring(feature.id.indexOf('.') + 1);
        String token = normalizeFeatureText(words.get(index));
        String previous = index > 0 ? normalizeFeatureText(words.get(index - 1)) : "";
        if ("owner".equals(shortId) && !"add".equals(previous) && !"remove".equals(previous)
                && !"seal".equals(previous)) return false;
        if ("power".equals(shortId) && "damage".equals(token)
                && ("on".equals(previous) || "condition".equals(previous))) return false;
        return !"health".equals(shortId) || !"if".equals(previous);
    }

    private static Feature findFeaturePhrase(Category category, List<String> words, int start) {
        if (start < 0 || start >= words.size()) return null;
        Feature best = null;
        int bestLength = 0;
        for (Feature feature : BY_CATEGORY.get(category)) {
            List<String> phrases = new ArrayList<>();
            phrases.add(feature.id.substring(feature.id.indexOf('.') + 1));
            phrases.add(feature.name);
            phrases.addAll(feature.aliases);
            for (String phrase : phrases) {
                String[] parts = normalizeFeatureText(phrase).split(" ");
                if (parts.length <= bestLength || start + parts.length > words.size()) continue;
                boolean match = true;
                for (int j = 0; j < parts.length; j++) {
                    if (!parts[j].equals(normalizeFeatureText(words.get(start + j)))) {
                        match = false;
                        break;
                    }
                }
                if (match) {
                    best = feature;
                    bestLength = parts.length;
                }
            }
        }
        return best;
    }

    public static boolean isConditionDisabled(String condition) {
        if (condition == null) return false;
        String normalized = normalizeFeatureText(condition);
        if (normalized.startsWith("condition ")) normalized = normalized.substring(10);
        if (normalized.startsWith("on ")) normalized = normalized.substring(3);
        Feature feature = findFeature(Category.CONDITIONS, normalized);
        if (feature == null && !normalized.isEmpty()) {
            feature = findFeaturePhrase(Category.CONDITIONS, Arrays.asList(normalized.split(" ")), 0);
        }
        return isFeatureDisabled(feature);
    }

    public static boolean isBypassPlayer(EntityPlayer player) {
        return player != null && player.capabilities.isCreativeMode;
    }

    public static boolean canUseFeature(EntityPlayer player, Feature feature) {
        return player != null && feature != null && !isFeatureDisabled(feature)
                && ChantSkillTree.canUseFeature(player, feature);
    }

    public static String getFeatureAccessState(EntityPlayer player, Feature feature) {
        if (feature == null) return "Unavailable";
        if (isFeatureDisabled(feature)) return "Disabled by server configuration";
        return ChantSkillTree.getFeatureRequirement(player, feature);
    }

    /** Encyclopedia entries are always readable; this method remains for older callers. */
    public static boolean isUnlocked(EntityPlayer player, Feature feature) {
        return player != null && feature != null;
    }

    /** Encyclopedia entries are always readable; this method remains for older callers. */
    public static boolean isUnlocked(String featureId) {
        return findFeature(featureId) != null;
    }

    public static int featureCount() { return FEATURES.size(); }

    public static boolean allows(EntityPlayer player, List<String> words) {
        if (player == null) return true;
        boolean skipSkillRequirements = ChantingPermissions.secondVoiceIgnoreSkillRequirements(player)
                && containsPhrase(words, "second voice") && ChantingPermissions.canUseSecondVoice(player);
        for (Feature feature : FEATURES.values()) {
            if (!isUsed(feature, words)) continue;
            if (isFeatureDisabled(feature)) return false;
            if (!skipSkillRequirements && !ChantSkillTree.canUseFeature(player, feature)) return false;
        }
        return true;
    }

    public static List<Feature> unavailableFeatures(EntityPlayer player, List<String> words) {
        List<Feature> result = new ArrayList<>();
        if (player == null) return result;
        boolean secondVoiceSkillExempt = ChantingPermissions.secondVoiceIgnoreSkillRequirements(player)
                && containsPhrase(words, "second voice") && ChantingPermissions.canUseSecondVoice(player);
        for (Feature feature : FEATURES.values()) {
            if (isUsed(feature, words) && !isFeatureDisabled(feature) && !secondVoiceSkillExempt
                    && !ChantSkillTree.canUseFeature(player, feature)) result.add(feature);
        }
        return result;
    }

    /** Retained as an alias for older casting callers; only specialization can lock a known technique. */
    public static List<Feature> lockedFeatures(EntityPlayer player, List<String> words) {
        return unavailableFeatures(player, words);
    }

    private static boolean isUsed(Feature feature, List<String> words) {
        if (words == null || words.isEmpty()) return false;
        switch (feature.match) {
            case POWER:
                return containsAlias(words, feature.aliases, -1);
            case SHAPE:
                int shapeIndex = indexOf(words, "shape");
                return shapeIndex >= 0 && containsAlias(words, feature.aliases, shapeIndex + 1);
            case PARAMETER:
                return containsAlias(words, feature.aliases, -1);
            case CONDITION:
                int ifIndex = indexOfAny(words, "if", "condition");
                return ifIndex >= 0 && containsAlias(words, feature.aliases, ifIndex + 1);
            case COSMETIC_FX:
                return containsAlias(words, feature.aliases, -1);
            case COSMETIC_ELEMENT:
                int elementIndex = indexOf(words, "element");
                return elementIndex >= 0 && containsAlias(words, feature.aliases, elementIndex + 1);
            case FILTER:
                int filterIndex = indexOf(words, "filter");
                int conditionIndex = indexOf(words, "if");
                boolean ownerModifier = containsAlias(words, Collections.singletonList("owner"), -1);
                int allyModifier = indexOfAny(words, "add", "remove", "allow", "disallow");
                return (filterIndex >= 0 && containsAlias(words, feature.aliases, filterIndex + 1))
                        || (conditionIndex >= 0 && containsAlias(words, feature.aliases, conditionIndex + 1))
                        || (ownerModifier && containsAlias(words, feature.aliases, -1))
                        || (allyModifier >= 0 && containsAlias(words, feature.aliases, allyModifier + 1));
            default:
                return false;
        }
    }

    private static boolean containsPhrase(List<String> words, String phrase) {
        if (words == null || phrase == null) return false;
        String[] parts = phrase.toLowerCase(Locale.ROOT).split("\\s+");
        for (int i = 0; i + parts.length <= words.size(); i++) {
            boolean match = true;
            for (int j = 0; j < parts.length; j++) {
                if (!parts[j].equals(normalizeFeatureText(words.get(i + j)))) { match = false; break; }
            }
            if (match) return true;
        }
        return false;
    }

    private static boolean containsAlias(List<String> words, List<String> aliases, int startAt) {
        for (String alias : aliases) {
            String[] pieces = alias.toLowerCase(Locale.ROOT).split(" ");
            int start = startAt >= 0 ? startAt : 0;
            int end = startAt >= 0 ? Math.min(words.size(), startAt + pieces.length) : words.size();
            for (int i = start; i + pieces.length <= end; i++) {
                boolean match = true;
                for (int j = 0; j < pieces.length; j++) {
                    if (!pieces[j].equals(words.get(i + j))) { match = false; break; }
                }
                if (match) return true;
            }
        }
        return false;
    }

    private static int indexOf(List<String> words, String value) {
        for (int i = 0; i < words.size(); i++) if (value.equals(words.get(i))) return i;
        return -1;
    }

    private static int indexOfAny(List<String> words, String... values) {
        for (int i = 0; i < words.size(); i++) for (String value : values) if (value.equals(words.get(i))) return i;
        return -1;
    }

    /** Removes retired Codex challenge state after the skill tree has migrated old affinity data. */
    public static void discardLegacyChallengeData(EntityPlayer player) {
        NBTTagCompound data = getData(player, false);
        if (data.hasNoTags()) return;
        data.removeTag("Challenges");
        data.removeTag("ChallengeProgress");
        data.removeTag("VisitedBiomes");
        data.removeTag("EventCooldowns");
        data.removeTag("Locks");
        data.removeTag("Unlocks");
        data.removeTag("NightSeen");
        data.removeTag("PreviousDimension");
        data.removeTag("BypassSnapshot");
    }

    public static void sync(EntityPlayerMP player) {
        if (player == null) return;
        NBTTagCompound data = getData(player, true);
        data.setBoolean(BYPASS_SNAPSHOT_KEY, isBypassPlayer(player));
        data.setBoolean(SECOND_VOICE_ENABLED_SNAPSHOT_KEY, Tales.chanting.enableSecondVoice);
        data.setBoolean(SECOND_VOICE_GRANTED_SNAPSHOT_KEY,
                ChantingPermissions.hasSecondVoiceGrant(player));
        data.setBoolean(SECOND_VOICE_MANA_SNAPSHOT_KEY, Tales.chanting.secondVoiceInfiniteMana);
        data.setBoolean(SECOND_VOICE_STRAIN_SNAPSHOT_KEY, Tales.chanting.secondVoiceIgnoreStrain);
        data.setBoolean(SECOND_VOICE_SKILL_SNAPSHOT_KEY, Tales.chanting.secondVoiceIgnoreSkillRequirements);
        data.setBoolean(SECOND_VOICE_EFFECTS_SNAPSHOT_KEY, Tales.chanting.secondVoiceEnhancedSpellEffects);
        PacketMagic.net.sendTo(new PacketSyncChantingCodex(join(normalizedDisabledFeatures()),
                isBypassPlayer(player), Tales.chanting.chanting, ChantSkillTree.getEarned(player),
                ChantSkillTree.getSpent(player), ChantSkillTree.getMagicalExperience(player),
                ChantSkillTree.getMagicalExperienceProgress(player),
                ChantSkillTree.getMagicalExperienceRequired(player), ChantSkillTree.getClientRanksForPlayer(player),
                ChantSkillTree.bypassesTree(player), ChantSkillTree.getConfigSnapshot(),
                Tales.chanting.enableSecondVoice, ChantingPermissions.hasSecondVoiceGrant(player),
                Tales.chanting.secondVoiceInfiniteMana, Tales.chanting.secondVoiceIgnoreStrain,
                Tales.chanting.secondVoiceIgnoreSkillRequirements,
                Tales.chanting.secondVoiceEnhancedSpellEffects), player);
    }

    public static void syncIfBypassChanged(EntityPlayerMP player) {
        NBTTagCompound data = getData(player, true);
        boolean bypass = isBypassPlayer(player);
        boolean secondVoiceGranted = ChantingPermissions.hasSecondVoiceGrant(player);
        if (!data.hasKey(BYPASS_SNAPSHOT_KEY) || data.getBoolean(BYPASS_SNAPSHOT_KEY) != bypass
                || !data.hasKey(SECOND_VOICE_ENABLED_SNAPSHOT_KEY)
                || data.getBoolean(SECOND_VOICE_ENABLED_SNAPSHOT_KEY) != Tales.chanting.enableSecondVoice
                || !data.hasKey(SECOND_VOICE_GRANTED_SNAPSHOT_KEY)
                || data.getBoolean(SECOND_VOICE_GRANTED_SNAPSHOT_KEY) != secondVoiceGranted
                || !data.hasKey(SECOND_VOICE_MANA_SNAPSHOT_KEY)
                || data.getBoolean(SECOND_VOICE_MANA_SNAPSHOT_KEY) != Tales.chanting.secondVoiceInfiniteMana
                || !data.hasKey(SECOND_VOICE_STRAIN_SNAPSHOT_KEY)
                || data.getBoolean(SECOND_VOICE_STRAIN_SNAPSHOT_KEY) != Tales.chanting.secondVoiceIgnoreStrain
                || !data.hasKey(SECOND_VOICE_SKILL_SNAPSHOT_KEY)
                || data.getBoolean(SECOND_VOICE_SKILL_SNAPSHOT_KEY) != Tales.chanting.secondVoiceIgnoreSkillRequirements
                || !data.hasKey(SECOND_VOICE_EFFECTS_SNAPSHOT_KEY)
                || data.getBoolean(SECOND_VOICE_EFFECTS_SNAPSHOT_KEY) != Tales.chanting.secondVoiceEnhancedSpellEffects) sync(player);
    }

    public static void updateClientSnapshot(String disabledFeatures,
                                           boolean bypass, boolean chantingEnabled, int skillPoints, int skillPointsSpent,
                                           long magicalExperience, long magicalExperienceProgress,
                                           long magicalExperienceRequired,
                                           String skillRanks, boolean skillBypass, String skillConfig,
                                           boolean secondVoiceEnabled, boolean secondVoiceGranted,
                                           boolean secondVoiceInfiniteMana, boolean secondVoiceIgnoreStrain,
                                           boolean secondVoiceIgnoreSkillRequirements,
                                           boolean secondVoiceEnhancedSpellEffects) {
        clientDisabledFeatures = splitSet(disabledFeatures);
        clientBypass = bypass;
        clientChantingEnabled = chantingEnabled;
        clientSecondVoiceEnabled = secondVoiceEnabled;
        clientSecondVoiceGranted = secondVoiceGranted;
        clientSecondVoiceInfiniteMana = secondVoiceInfiniteMana;
        clientSecondVoiceIgnoreStrain = secondVoiceIgnoreStrain;
        clientSecondVoiceIgnoreSkillRequirements = secondVoiceIgnoreSkillRequirements;
        clientSecondVoiceEnhancedSpellEffects = secondVoiceEnhancedSpellEffects;
        ChantSkillTree.updateClientSnapshot(skillPoints, skillPointsSpent, magicalExperience,
                magicalExperienceProgress, magicalExperienceRequired, skillRanks, skillBypass, skillConfig);
    }

    public static boolean canClientUseFeature(Feature feature) {
        if (feature == null || isClientFeatureDisabled(feature)) return false;
        return ChantSkillTree.clientCanUseFeature(feature);
    }

    public static String getClientFeatureAccessState(Feature feature) {
        if (feature == null) return "Unavailable";
        if (isClientFeatureDisabled(feature)) return "Disabled by server configuration";
        return ChantSkillTree.getClientFeatureRequirement(feature);
    }

    public static boolean isClientChantingEnabled() { return clientChantingEnabled; }
    public static boolean isClientSecondVoiceEnabled() { return clientSecondVoiceEnabled; }
    public static boolean hasClientSecondVoiceGrant() { return clientSecondVoiceGranted; }
    public static boolean isClientSecondVoiceAvailable() {
        return clientSecondVoiceEnabled && clientSecondVoiceGranted;
    }
    public static boolean isClientSecondVoiceInfiniteMana() { return clientSecondVoiceInfiniteMana; }
    public static boolean doesClientSecondVoiceIgnoreStrain() { return clientSecondVoiceIgnoreStrain; }
    public static boolean doesClientSecondVoiceIgnoreSkillRequirements() {
        return clientSecondVoiceIgnoreSkillRequirements;
    }
    public static boolean hasClientSecondVoiceEnhancedSpellEffects() {
        return clientSecondVoiceEnhancedSpellEffects;
    }

    public static void copyOnDeath(EntityPlayer original, EntityPlayer replacement) {
        ChantSkillTree.copyOnDeath(original, replacement);
    }

    public static Feature getApplyFeature() { return FEATURES.get("powers.apply"); }

    private static NBTTagCompound getData(EntityPlayer player, boolean create) {
        NBTTagCompound root = getRoot(player, create);
        if (root == null) return new NBTTagCompound();
        if (!root.hasKey(DATA_KEY, Constants.NBT.TAG_COMPOUND)) {
            if (!create) return new NBTTagCompound();
            root.setTag(DATA_KEY, new NBTTagCompound());
        }
        return root.getCompoundTag(DATA_KEY);
    }

    private static NBTTagCompound getRoot(EntityPlayer player, boolean create) {
        if (player == null) return null;
        NBTTagCompound entityData = player.getEntityData();
        if (!entityData.hasKey(EntityPlayer.PERSISTED_NBT_TAG, Constants.NBT.TAG_COMPOUND)) {
            if (!create) return null;
            entityData.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        return entityData.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    private static Set<String> splitSet(String value) {
        Set<String> result = new LinkedHashSet<>();
        if (value != null && !value.isEmpty()) result.addAll(Arrays.asList(value.split(",")));
        return result;
    }

    private static String join(Set<String> values) {
        StringBuilder result = new StringBuilder();
        for (String value : values) {
            if (result.length() > 0) result.append(',');
            result.append(value);
        }
        return result.toString();
    }

    private static Set<String> normalizedDisabledFeatures() {
        Set<String> result = new LinkedHashSet<>();
        if (Tales.chanting.disabledPowers != null) {
            for (String feature : Tales.chanting.disabledPowers) {
                if (feature != null && !feature.trim().isEmpty()) result.add(feature.trim().toLowerCase(Locale.ROOT));
            }
        }
        return result;
    }

    private static String joinNames(List<String> names) {
        StringBuilder result = new StringBuilder();
        for (String name : names) {
            if (result.length() > 0) result.append(", ");
            result.append(name);
        }
        return result.toString();
    }
}
