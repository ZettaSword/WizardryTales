package astramusfate.wizardry_tales.suppression;

import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.entity.construct.EntityMagic;
import astramusfate.wizardry_tales.registry.TalesEffects;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Shared, server-authoritative anti-Chanting decisions for every cast route. */
public final class ChantingSuppression {
    private static final Set<String> HOSTILE_POWERS = new HashSet<>(Arrays.asList(
            "explode", "ignite", "thunder", "freeze", "break", "rust", "knockback", "shrink",
            "mute", "disarm", "attack", "pull", "transform", "apply", "vaporize", "summon", "telekinesis", "sleep"));

    private ChantingSuppression() { }

    public static boolean blocksCast(World world, @Nullable EntityLivingBase caster, @Nullable Entity target,
                                     @Nullable BlockPos effectPos, List<String> words) {
        return blocksCast(world, caster, target, effectPos, words, false);
    }

    public static boolean blocksCast(World world, @Nullable EntityLivingBase caster, @Nullable Entity target,
                                     @Nullable BlockPos effectPos, List<String> words, boolean inscriptionCast) {
        if (world == null || world.isRemote || !Tales.chanting.antiChantingEnabled) return false;
        if (hasInfiniteManaBypass(caster, words)) return false;
        String chant = normalized(words);
        boolean array = chant.contains("shape array");
        boolean sigil = chant.contains("shape sigil");
        if (caster != null) {
            boolean silenceBlocksThisSource = inscriptionCast
                    ? Tales.chanting.silenceBlocksInscriptions : Tales.chanting.silenceBlocksCasting;
            if (Tales.chanting.silenceEffectEnabled && silenceBlocksThisSource
                    && caster.isPotionActive(TalesEffects.silence)) return true;
            if (AntiMagicFieldRegistry.blocksChanting(world, caster.getPosition())) return true;
            if (AntiMagicProtection.blocksCasterChant(caster)) return true;
        }

        boolean transportation = isTransportationChant(words);
        boolean hostile = isHostileChant(words);
        if (effectPos != null && ((array && Tales.chanting.silenceSuppressesArrays)
                || (sigil && Tales.chanting.silenceSuppressesSigils))
                && AntiMagicFieldRegistry.blocksChanting(world, effectPos)) return true;
        if (target != null && target != caster && ((array && Tales.chanting.silenceSuppressesArrays)
                || (sigil && Tales.chanting.silenceSuppressesSigils))
                && AntiMagicFieldRegistry.blocksChanting(world, target.getPosition())) return true;
        if (effectPos != null && hostile && AntiMagicFieldRegistry.blocksChanting(world, effectPos)) return true;
        if (target != null && target != caster && hostile) {
            if (Tales.chanting.silenceBlocksIncomingMagic
                    && AntiMagicFieldRegistry.blocksChanting(world, target.getPosition())) return true;
            if (AntiMagicProtection.blocksIncomingChant(target instanceof EntityLivingBase
                    ? (EntityLivingBase) target : null, words)) return true;
        }

        if (transportation) {
            if (caster != null && AntiMagicFieldRegistry.blocksTransportation(world, caster.getPosition())) return true;
            if (target != null && AntiMagicFieldRegistry.blocksTransportation(world, target.getPosition())) return true;
            if (effectPos != null && AntiMagicFieldRegistry.blocksTransportation(world, effectPos)) return true;
        }
        return false;
    }

    /** Keeps an already-created array or sigil inactive, without deleting it, while suppressed. */
    public static boolean suppressesPersistentConstruct(World world, @Nullable EntityLivingBase caster,
                                                        @Nullable BlockPos constructPos,
                                                        boolean array, boolean sigil) {
        if (world == null || world.isRemote || !Tales.chanting.antiChantingEnabled
                || (!array && !sigil)) return false;
        if (hasInfiniteManaBypass(caster, null)) return false;

        boolean configuredForConstruct = array && Tales.chanting.silenceSuppressesArrays
                || sigil && Tales.chanting.silenceSuppressesSigils;
        if (!configuredForConstruct) return false;

        if (caster != null && Tales.chanting.silenceEffectEnabled && Tales.chanting.silenceBlocksCasting
                && caster.isPotionActive(TalesEffects.silence)) return true;
        return constructPos != null && AntiMagicFieldRegistry.blocksChanting(world, constructPos);
    }

    /** Checks both ends of a persistent magical displacement before it moves an entity. */
    public static boolean blocksExistingTransportation(World world, @Nullable Entity caster,
                                                       @Nullable Entity target, @Nullable BlockPos source,
                                                       @Nullable BlockPos destination) {
        if (world == null || world.isRemote || !Tales.chanting.antiChantingEnabled) return false;
        if (hasInfiniteManaBypass(caster, null)) return false;
        if (Tales.chanting.silenceEffectEnabled && Tales.chanting.silenceBlocksCasting
                && caster instanceof EntityLivingBase
                && ((EntityLivingBase) caster).isPotionActive(TalesEffects.silence)) return true;
        if (Tales.chanting.silenceEffectEnabled && Tales.chanting.silenceBlocksIncomingMagic
                && target instanceof EntityLivingBase
                && ((EntityLivingBase) target).isPotionActive(TalesEffects.silence)) return true;
        return source != null && AntiMagicFieldRegistry.blocksTransportation(world, source)
                || destination != null && AntiMagicFieldRegistry.blocksTransportation(world, destination)
                || caster != null && AntiMagicFieldRegistry.blocksTransportation(world, caster.getPosition())
                || target != null && AntiMagicFieldRegistry.blocksTransportation(world, target.getPosition());
    }

    public static boolean isTransportationChant(List<String> words) {
        String phrase = normalized(words);
        return phrase.contains("teleport") || phrase.contains("focus tp") || phrase.contains("change dim")
                || phrase.contains("change dimension");
    }

    public static boolean isHostileChant(List<String> words) {
        String phrase = " " + normalized(words) + " ";
        for (String power : HOSTILE_POWERS) {
            if (phrase.contains(" " + power + " ")) return true;
        }
        return false;
    }

    private static String normalized(List<String> words) {
        if (words == null || words.isEmpty()) return "";
        StringBuilder builder = new StringBuilder();
        for (String word : words) {
            if (word == null) continue;
            if (builder.length() > 0) builder.append(' ');
            builder.append(word.toLowerCase(Locale.ROOT));
        }
        return builder.toString();
    }

    /**
     * Infinite mana bypasses Silence only when the server option allows it.
     * Second Voice is intentionally excluded so it never weakens Silence or anti-magic.
     */
    private static boolean hasInfiniteManaBypass(@Nullable Entity source, @Nullable List<String> words) {
        if (!Tales.chanting.infiniteManaBypassesSilence || source == null) return false;

        EntityPlayer player = source instanceof EntityPlayer ? (EntityPlayer) source : null;
        if (player == null && source instanceof EntityMagic) {
            EntityLivingBase owner = ((EntityMagic) source).getCaster();
            if (owner instanceof EntityPlayer) player = (EntityPlayer) owner;
        }
        if (player == null) return false;

        return player.capabilities.isCreativeMode
                || !Tales.mp.manaPool
                || Tales.mp.chant_multiplier <= 0.0D;
    }
}
