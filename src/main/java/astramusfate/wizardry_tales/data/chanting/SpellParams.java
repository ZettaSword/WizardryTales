package astramusfate.wizardry_tales.data.chanting;

import astramusfate.wizardry_tales.data.ChantWorker;
import astramusfate.wizardry_tales.data.Lexicon;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

import static astramusfate.wizardry_tales.data.ChantWorker.findInSmart;

/**
 * We have usual parameters, which are usually calculated each word, and unusual, which requires me to setup all special for them
 **/
public class SpellParams implements Lexicon {

    /** Immutable cast input, retained for effects that need parameters written after their power token. */
    public List<String> originalWords = new ArrayList<>();

    public SpellParam potency = new SpellParam(par_potency, 1.0F) {
        @Override
        public boolean canApply(Number number) {
            return number.floatValue() >= 1.0F;
        }
    };
    /** Last racial potency factor applied by the shared Chant execution pipeline. */
    public float racialPotencyFactor = 1.0F;
    public SpellParam duration = new SpellParam(par_duration, 5);
    public SpellParam delay = new SpellParam(par_delay, 0) {
        @Override
        public boolean canApply(Number number) {
            return number.doubleValue() >= 0;
        }
    };
    public SpellParam range = new SpellParam(par_range, 12) {
        @Override
        public boolean canApply(Number number) {
            return number.intValue() > 0;
        }
    };
    public SpellParam lifetime = new SpellParam(par_lifetime, 5) {
        @Override
        public boolean canApply(Number number) {
            return number.intValue() != 0;
        }
    };
    public SpellParam health = new SpellParam(par_health, 1) {
        @Override
        public boolean canApply(Number number) {
            return number.intValue() > 0;
        }
    };

    /** Number of times to repeat the following chant action. */
    public SpellParam count = new SpellParam("count", 1) {
        @Override
        public boolean canApply(Number number) {
            return number.intValue() >= 1;
        }
    };

    public SpellParam size = new SpellParam(par_size, 2) {
        @Override
        public boolean canApply(Number number) {
            return number.intValue() > 0;
        }
    };

    /** Repeating-work cadence in server ticks. Existing repeating shapes retain their own default. */
    public SpellParam interval = new SpellParam(par_interval, 20) {
        @Override public boolean canApply(Number number) {
            return number.intValue() > 0 && number.intValue() <= 1200;
        }
    };

    public static final String[] shapes = {shape_entity, shape_area, shape_zone, shape_sigil, shape_minion, shape_projectile,
            shape_construct, shape_inscribe, shape_adjust, shape_block, "me", shape_collector, shape_array, shape_beam,
            shape_surround};

    public SpellParam shape = new SpellParam(par_shape, "me") {
        @Override
        public boolean canApply(String value) {
            for (String shape : shapes) {
                if (findInSmart(value, shape)) return true;
            }

            return false;
        }

        @Override
        public boolean canApply(Number number) {
            return false;
        }
    };

    /**
     * Used for parameters that can be set without worries
     **/
    public SpellParam[] autoCalc = {potency, duration, delay, size, range, lifetime, health, count, interval, shape};

    // NEW

    public Vec3d pos = null;
    public Vec3d change = new Vec3d(0, 0, 0);
    public boolean isRay = false;
    /** Keep the originally selected entity stable as the chant parser advances. */
    public boolean entityTargetAcquired = false;
    /** Preserve a selected block impact for later actions and delayed casts. */
    public boolean blockImpactAcquired = false;
    public boolean isBuff = false;
    /** Registry ID of a Chanting-applied potion effect that succeeded on the current token. */
    public String visualPotionApplied;
    public boolean durationSpecified = false;
    /** Marks a cast as using the optional, administrator-authorized Second Voice modifier. */
    public boolean secondVoice = false;
    /** True when this cast was activated by a condition stored through shape adjust. */
    public boolean conditionTriggered = false;
    /** Beam applications are sustained work, not new independent spellcasts. */
    public boolean sustainedPulse = false;
    /** Set only after the current chant token produces a valid magical effect. */
    public boolean actionSucceeded = false;
    /** False for preparatory operations that only become progression-worthy after later stages complete. */
    public boolean progressionEligible = true;
    /** A single cast can contribute at most one stage to a pending portal operation. */
    public boolean pendingPortalStageUsed = false;
    /** True when a shape has already selected this exact entity (area/array pulse). */
    public boolean entityAreaTarget = false;
    /** A Surround shape resolves its ring of surface blocks once around its selected entity. */
    public boolean surroundResolved = false;

    public boolean stopCast = false;

    public Element element = Element.MAGIC;

    public World world;

    public List<String> set;

    public HashMap<String, String> keys = new HashMap<>();

    /** Parameters explicitly supplied by the player for this cast. */
    private final Set<String> specifiedParameters = new HashSet<>();

    public String prayingTo = "";
    public int followingGod = 0;

    public List<BlockPos> targetedBlocks;
    /** Cached eligible targets for a Sense preflight so the same scan is not repeated. */
    public List<BlockPos> sensedBlocks;
    public boolean processingTargetedBlocks;
    public boolean targetedBlocksPaid;

    //OLD

    public BlockPos savedPos = null;
    public boolean canAlly = false;
    /** Allows designated allies to pass through a shield field. */
    public boolean allowAllies = false;
    public boolean hasOwner = true;
    public boolean sealOwner = false;

    public boolean hasEffects = true;

    /**
     * 0 - all. 1 - only blocks. 2 - only entities.
     **/
    public int castingTargeting = 0;

    public RayTraceResult ray = null;

    public Entity focal;
    public List<Entity> targets;
    public Entity target;
    public Entity last_summon;
    public boolean isServer;
    public String original;

    public EntityPlayer playerCaster;
    public SpellModifiers spellModifiers;

    public Predicate<Entity> filter = Objects::nonNull;
    public Predicate<Entity> condition = Objects::nonNull;
    /**
     * Used for Place as example!
     **/
    public Vec3d vector = new Vec3d(0, 0, 0);
    public boolean vecBuilding;

    public void calcParam(String word, Object value) {
        for (SpellParam param : autoCalc) {
            if (ChantWorker.findInSmart(word, param.name())) {
                if (value instanceof Number && param.canApply((Number) value)) {
                    param.setNumber((Number) value);
                    markParameterSpecified(param.name());
                }
                if (value instanceof String && param.canApply((String) value)) {
                    param.setValue((String) value);
                    markParameterSpecified(param.name());
                }
                break;
            }
        }
    }

    public void markParameterSpecified(String parameter) {
        specifiedParameters.add(canonicalParameter(parameter));
    }

    public boolean wasParameterSpecified(String parameter) {
        return specifiedParameters.contains(canonicalParameter(parameter));
    }

    private static String canonicalParameter(String parameter) {
        if (parameter == null) return "";
        String lower = parameter.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("power") || lower.contains("potency") || lower.contains("damage")) return "power";
        if (lower.contains("size") || lower.contains("radius")) return "size";
        if (lower.contains("duration")) return "duration";
        if (lower.contains("lifetime")) return "lifetime";
        if (lower.contains("health")) return "health";
        return lower;
    }
}
