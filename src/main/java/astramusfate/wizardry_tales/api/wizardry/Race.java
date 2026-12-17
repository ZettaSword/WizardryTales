package astramusfate.wizardry_tales.api.wizardry;

import astramusfate.wizardry_tales.data.cap.ISoul;
import astramusfate.wizardry_tales.data.cap.Mana;
import electroblob.wizardry.registry.WizardryPotions;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** Stable race identifiers and compatibility helpers. The player's stored identifier is authoritative. */
public final class Race {
    public static final String human = "human";
    public static final String dragonborn = "dragonborn";
    public static final String vampire = "vampire";
    public static final String werewolf = "werewolf";
    public static final String angel = "angel";
    public static final String lich = "lich";
    public static final String forest_fairy = "forest_fairy";
    public static final String shadow = "shadow";
    public static final String slime = "slime";
    public static final String infernal = "infernal";
    public static final String tideborn = "tideborn";
    public static final String stoneborn = "stoneborn";
    public static final String aetherborn = "aetherborn";
    public static final String sylvan = "sylvan";
    public static final String voidborn = "voidborn";
    public static final String crystallian = "crystallian";
    public static final String zephyr = "zephyr";
    public static final String changeling = "changeling";
    public static final String frostborn = "frostborn";
    public static final String succubus = "succubus";

    // Legacy playable races remain valid. Old ids are mapped below where the designs now have a direct successor.
    public static final String elf = "elf";
    public static final String dwarf = "dwarf";
    public static final String dryad = "dryad";
    public static final String undead = lich;

    private static final Map<String, RaceInfo> REGISTRY;
    private static final List<String> RACE_IDS;

    static {
        Map<String, RaceInfo> races = new LinkedHashMap<>();
        add(races, human, "Human", "A mortal with no supernatural restrictions and full access to magical specialization.");
        add(races, dragonborn, "Dragonborn", "A strong draconic being with elemental resilience, wings and dragon breath.");
        add(races, vampire, "Vampire", "A night-blessed blood mage who can enter an empowered state and form familiars.");
        add(races, succubus, "Succubus", "A soul-charming race that weakens foes and draws strength from nearby living creatures.");
        add(races, werewolf, "Werewolf", "A physical shapeshifter whose wolf form trades access to magic for strength and speed.");
        add(races, angel, "Angel", "A divine, flying being tied to the Angel artifact, vulnerable to non-radiant magic.");
        add(races, lich, "Lich", "An undead spellcaster who trades ordinary vitality for powerful, experience-fueled survival.");
        add(races, forest_fairy, "Forest Fairy", "A tiny nature-aligned flier with wind manipulation and elemental resilience.");
        add(races, shadow, "Shadow", "An incorporeal spellcaster able to phase through matter at a physical cost.");
        add(races, slime, "Slime", "An elastic being with a light frame, a resilient bounce and reduced knockback.");
        add(races, infernal, "Infernal", "A fire-born being immune to flame and strengthened by heat, but vulnerable to water and frost.");
        add(races, tideborn, "Tideborn", "An aquatic race built for underwater travel and water-current manipulation.");
        add(races, stoneborn, "Stoneborn", "A durable living construct that repairs itself with minerals, at the cost of agility and magic efficiency.");
        add(races, aetherborn, "Aetherborn", "A living magical presence with strong reserves and a heightened sensitivity to suppression.");
        add(races, sylvan, "Sylvan", "A nature-bound being that recovers in sunlight and water and can root itself for defense.");
        add(races, voidborn, "Voidborn", "An End-touched traveler with short-range spatial movement and sensitivity to anchors.");
        add(races, crystallian, "Crystallian", "A crystalline vessel that stores and shares mana but is vulnerable to physical impacts.");
        add(races, zephyr, "Zephyr", "An air-aligned runner with slow falling and a directional air dash.");
        add(races, changeling, "Changeling", "A shape copier whose disguise never copies another being's powers or permissions.");
        add(races, frostborn, "Frostborn", "An ice-aligned being that thrives in cold and can project a temporary freezing aura.");
        add(races, elf, "Elf (Legacy)", "A legacy race retained for existing worlds.");
        add(races, dwarf, "Dwarf (Legacy)", "A legacy race retained for existing worlds.");
        add(races, dryad, "Dryad (Legacy)", "A legacy race retained for existing worlds.");
        REGISTRY = Collections.unmodifiableMap(races);
        RACE_IDS = Collections.unmodifiableList(Arrays.asList(
                human, dragonborn, vampire, succubus, werewolf, angel, lich, forest_fairy, shadow, slime,
                infernal, tideborn, stoneborn, aetherborn, sylvan, voidborn, crystallian, zephyr,
                changeling, frostborn, elf, dwarf, dryad));
    }

    private Race() {}

    private static void add(Map<String, RaceInfo> into, String id, String name, String description) {
        into.put(id, new RaceInfo(id, name, description));
    }

    public static final class RaceInfo {
        public final String id;
        public final String displayName;
        public final String description;

        private RaceInfo(String id, String displayName, String description) {
            this.id = id;
            this.displayName = displayName;
            this.description = description;
        }
    }

    public static List<String> ids() { return RACE_IDS; }
    public static Map<String, RaceInfo> registry() { return REGISTRY; }
    public static RaceInfo info(String id) { return REGISTRY.get(normalize(id)); }
    public static boolean isKnown(String value) {
        if (value == null || value.trim().isEmpty()) return false;
        String id = value.trim().toLowerCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        switch (id) {
            case "succubus": case "vampirism": case "undead": case "tenebria":
            case "fairy": case "forestfairy": case "beastskin": case "wolf":
            case "living_flame": case "child_of_the_ocean": case "living_construct":
            case "living_magic": case "living_nature": case "child_of_the_end":
            case "living_crystal": case "child_of_the_wind": case "the_faceless":
            case "eternal_winter": return true;
            default: return REGISTRY.containsKey(id);
        }
    }

    /** Normalizes old spellings without dropping legacy races from saved worlds. */
    public static String normalize(String value) {
        if (value == null || value.trim().isEmpty()) return human;
        String id = value.trim().toLowerCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        switch (id) {
            case "vampirism": return vampire;
            case "undead": case "tenebria": return lich;
            case "fairy": case "forestfairy": return forest_fairy;
            case "beastskin": case "wolf": return werewolf;
            case "living_flame": return infernal;
            case "child_of_the_ocean": return tideborn;
            case "living_construct": return stoneborn;
            case "living_magic": return aetherborn;
            case "living_nature": return sylvan;
            case "child_of_the_end": return voidborn;
            case "living_crystal": return crystallian;
            case "child_of_the_wind": return zephyr;
            case "the_faceless": return changeling;
            case "eternal_winter": return frostborn;
            default: return REGISTRY.containsKey(id) ? id : human;
        }
    }

    public static String get(EntityPlayer player) {
        ISoul soul = Mana.getSoul(player);
        return soul != null ? normalize(soul.getRace()) : human;
    }

    public static boolean isUndead(EntityLivingBase target) {
        return target.isEntityUndead() || target.isPotionActive(WizardryPotions.curse_of_undeath)
                || target instanceof EntityPlayer && is((EntityPlayer) target, lich);
    }

    public static boolean is(EntityLivingBase target, String race) {
        if (!(target instanceof EntityPlayer)) return false;
        EntityPlayer player = (EntityPlayer) target;
        String current = get(player);
        return (player.world.isRemote || astramusfate.wizardry_tales.data.Tales.races.isRaceEnabled(current))
                && Objects.equals(current, normalize(race));
    }

    public static void set(EntityPlayer player, String race) {
        if (player == null || !isKnown(race)) return;
        String normalized = normalize(race);
        if (!player.world.isRemote && !astramusfate.wizardry_tales.data.Tales.races.isRaceEnabled(normalized)) return;
        ISoul soul = Mana.getSoul(player);
        if (soul != null) soul.setRace(player, normalized);
    }
}
