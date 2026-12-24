package astramusfate.wizardry_tales.chanting;

import java.util.HashMap;
import java.util.Map;

/** Shared, side-safe visual vocabulary for Chanting. Rendering code lives on the client. */
public final class ChantVisualDefinition {
    public enum Style {
        GOLD, FIRE, ICE, LIGHTNING, RESTORE, HEAL, CORROSION, NATURE, WATER,
        SPATIAL, TEMPORAL, SHIELD, REFLECT, VIOLET, EARTH, MATERIALIZE, DISSOLVE
    }

    private static final Map<String, Style> STYLES;
    static {
        Map<String, Style> styles = new HashMap<>();
        put(styles, Style.FIRE, "ignite", "ignite_fade", "explode", "extinguish", "make_weather");
        put(styles, Style.ICE, "freeze", "stasis", "frost");
        put(styles, Style.LIGHTNING, "thunder");
        put(styles, Style.RESTORE, "restore", "repair", "restore_wave");
        put(styles, Style.HEAL, "heal", "saturate", "resurrect", "regeneration");
        put(styles, Style.CORROSION, "rust", "poison", "wither", "weakness");
        put(styles, Style.NATURE, "grow", "growth", "harvest", "speed", "jump_boost");
        put(styles, Style.WATER, "spill", "saturate_surface", "water_breathing");
        put(styles, Style.SPATIAL, "teleport", "focus_tp", "change_dimension", "telekinesis", "telepathy", "locate", "move", "disguise", "transform", "pull", "knockback");
        put(styles, Style.TEMPORAL, "accelerate", "set_time");
        put(styles, Style.SHIELD, "shield", "fortify", "barricade", "resistance", "absorption", "health_boost");
        put(styles, Style.REFLECT, "reflect");
        put(styles, Style.VIOLET, "mute", "undo_magic", "blindness", "slowness", "mining_fatigue", "nausea", "bad_luck", "magic_exhaust", "charm");
        put(styles, Style.EARTH, "break", "attack", "remove", "vaporize", "disarm", "stasis");
        put(styles, Style.MATERIALIZE, "place", "create", "summon", "replica", "enchant", "blend", "inscribe", "toggle", "open_stash", "stash");
        put(styles, Style.DISSOLVE, "remove", "vaporize");
        put(styles, Style.NATURE, "speed", "jump_boost", "haste", "luck");
        put(styles, Style.FIRE, "strength", "fire_resistance");
        put(styles, Style.HEAL, "instant_health", "saturation");
        put(styles, Style.DISSOLVE, "instant_damage");
        put(styles, Style.VIOLET, "invisibility", "blindness", "unluck");
        put(styles, Style.WATER, "water_breathing");
        put(styles, Style.TEMPORAL, "night_vision", "levitation");
        put(styles, Style.SHIELD, "glowing");
        String[] powers = {
                "ignite", "explode", "thunder", "freeze", "break", "repair", "rust", "knockback", "mute",
                "shrink", "growth", "vaporize", "spill", "color", "disguise", "blend", "enchant", "harvest", "grow",
                "light", "illuminate", "reflect", "extinguish", "shield", "barricade", "fortify", "restore", "resurrect",
                "disarm", "transform", "locate", "stash", "sense", "telepathy", "telekinesis", "stasis", "attack",
                "heal", "saturate", "accelerate", "place", "remove", "toggle", "pull", "undo_gravity", "undo_magic",
                "move", "teleport", "change_dimension", "make_weather", "set_time", "apply", "create", "replica",
                "summon", "sleep", "focus_tp", "array", "sigil", "barricade", "shield", "restore_wave", "ignite_fade"
        };
        for (String power : powers) if (!styles.containsKey(power)) styles.put(power, Style.GOLD);
        STYLES = styles;
    }

    private final String id;
    private final Style style;
    private final int seed;

    private ChantVisualDefinition(String id, Style style) {
        this.id = id;
        this.style = style;
        this.seed = id.hashCode();
    }

    public String getId() { return id; }
    public Style getStyle() { return style; }
    public int getSeed() { return seed; }

    /** Allows compatibility modules to assign a visual identity to their own registered potion IDs. */
    public static synchronized void register(String id, Style style) {
        if (id == null || style == null) return;
        String normalized = normalize(id);
        if (normalized.length() <= 64) STYLES.put(normalized, style);
    }

    public static synchronized boolean hasExplicitStyle(String id) {
        if (id == null) return false;
        String normalized = normalize(id);
        if (STYLES.containsKey(normalized)) return true;
        return normalized.startsWith("apply_") && STYLES.containsKey(normalized.substring(6));
    }

    public static ChantVisualDefinition forPower(String id) {
        if (id == null) return null;
        String normalized = normalize(id);
        Style style;
        synchronized (ChantVisualDefinition.class) { style = STYLES.get(normalized); }
        if (style == null && normalized.startsWith("apply_")) {
            synchronized (ChantVisualDefinition.class) { style = STYLES.get(normalized.substring("apply_".length())); }
            if (style == null) style = Style.GOLD;
        }
        return style == null ? null : new ChantVisualDefinition(normalized, style);
    }

    private static void put(Map<String, Style> target, Style style, String... ids) {
        for (String id : ids) target.put(id, style);
    }

    private static String normalize(String id) {
        return id.toLowerCase(java.util.Locale.ROOT).replace(' ', '_').replace('-', '_').replace(':', '_');
    }
}
