package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.chanting.SpellParams;
import astramusfate.wizardry_tales.data.packets.PacketChantVisual;
import electroblob.wizardry.constants.Element;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.NetworkRegistry;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Publishes a compact visual event; clients render geometry instead of a generic particle cloud. */
public final class ChantPowerVisuals {
    private static final Map<String, Rate> RATE_LIMITS = new HashMap<>();
    private static final Map<String, Long> STASIS_TARGET_TICKS = new HashMap<>();
    private static final int MAX_PER_CASTER_PER_TICK = 3;

    private ChantPowerVisuals() { }

    /** Called only after a Chanting action passed execution and resource validation. */
    public static void emit(String word, SpellParams spell) {
        if (spell == null || spell.world == null || spell.world.isRemote || !spell.hasEffects
                || !(spell.world instanceof WorldServer)
                || !Tales.chanting.chantVisualsEnabled) return;

        ChantingCodex.Feature feature = resolvePower(word, spell);
        if (feature == null || ChantingCodex.isFeatureDisabled(feature)) return;
        String power = feature.id.substring(feature.id.indexOf('.') + 1);
        // These powers already communicate their result through the affected
        // block/entity. The generic glyphs are unrelated geometric decoration.
        if ("break".equals(power) || "color".equals(power) || "disguise".equals(power)
                || "disarm".equals(power)) return;
        if ("explode".equals(power)) return; // Minecraft's real world explosion supplies the impact visual.
        // Transform is represented by the creature model itself. The generic spatial
        // glyph around the target is unrelated decoration and obscures the form.
        if ("transform".equals(power)) return;
        if ("ignite".equals(power)) return; // Successful fires are synchronized by IgniteVisualManager.
        if ("shield".equals(power) || "reflect".equals(power)) return; // Their maintained shells have their own renderer.
        if ("freeze".equals(power) && spell.castingTargeting == 1) return; // Solid blocks use the independent Frost Coating pass.
        if ("apply".equals(power)) return; // Restored through the legacy Wizardry buff particles on successful application.
        if (!Tales.chanting.chantVisualActivations) return;
        if ((spell.castingTargeting == 1 && !Tales.chanting.chantVisualBlockOverlays)
                || (spell.castingTargeting == 2 && !Tales.chanting.chantVisualEntityOverlays)) return;

        String visualId = power;
        int durationTicks = 22;
        if (isSustainedVisual(power)) {
            durationTicks = clampTicks(Math.round((float) spell.duration.num() * 20.0F));
        }

        Entity target = spell.castingTargeting == 2 ? spell.target : null;
        if (target == null && ("disguise".equals(power) || "enchant".equals(power) || "stash".equals(power))) {
            target = spell.focal;
        }

        boolean blockTarget = false;
        double x, y, z;
        if (spell.ray != null && spell.ray.typeOfHit == RayTraceResult.Type.BLOCK
                && (spell.castingTargeting == 1 || target == null)) {
            BlockPos pos = spell.ray.getBlockPos();
            x = pos.getX(); y = pos.getY(); z = pos.getZ();
            blockTarget = true;
        } else if (target != null) {
            x = target.posX; y = target.posY; z = target.posZ;
        } else if (spell.pos != null) {
            x = spell.pos.x; y = spell.pos.y; z = spell.pos.z;
            blockTarget = spell.castingTargeting == 1;
        } else if (spell.focal != null) {
            target = spell.focal;
            x = target.posX; y = target.posY; z = target.posZ;
        } else {
            return;
        }

        if (ChantVisualDefinition.forPower(visualId) == null) return;
        long worldTick = spell.world.getTotalWorldTime();
        if ("stasis".equals(power) && target != null) {
            // Area casts execute once for every entity in the same server tick.
            // Rate-limit stasis per target so the general caster cap does not
            // silently omit chains from the fourth and later affected entities.
            if (!allowStasisTargetThisTick(spell.world.provider.getDimension(), target, worldTick)) return;
        } else if (!allowThisTick(spell.world.provider.getDimension(), spell.focal, worldTick)) {
            return;
        }
        PacketChantVisual packet = new PacketChantVisual(spell.world.provider.getDimension(), visualId,
                target == null ? -1 : target.getEntityId(), blockTarget, x, y, z, durationTicks,
                Math.round(spell.potency.num()));
        PacketMagic.net.sendToAllAround(packet, new NetworkRegistry.TargetPoint(
                spell.world.provider.getDimension(), x, y, z, visualTrackingDistance()));
    }

    /** Replays the original Electroblob Wizardry buff surround on clients after a successful Apply. */
    public static void emitApplySurround(EntityLivingBase living, Element element) {
        if (living == null || living.world == null || living.world.isRemote
                || !(living.world instanceof WorldServer) || !Tales.effects.enabled) return;

        // The legacy appearance was Wizardry's own BUFF particle plus its sparkle particles.
        // Send a one-shot event so clients instantiate that original effect locally; server-spawned
        // particles here were either tinted incorrectly or not visible to tracking clients.
        WorldServer world = (WorldServer) living.world;
        double x = living.posX;
        double y = living.posY;
        double z = living.posZ;
        Element appliedElement = element == null ? Element.MAGIC : element;
        String visualId = "apply_buff_" + appliedElement.name().toLowerCase(java.util.Locale.ROOT);
        PacketMagic.net.sendToAllAround(new PacketChantVisual(world.provider.getDimension(), visualId,
                        living.getEntityId(), false, x, y, z, 1, 1),
                new NetworkRegistry.TargetPoint(world.provider.getDimension(), x, y, z, visualTrackingDistance()));
    }

    /** Publishes a world-space animation such as the layer sweep used by Restore. */
    public static void emitWorldEffect(net.minecraft.world.World world, String visualId,
                                       double x, double y, double z, int durationTicks, int potency) {
        if (!(world instanceof WorldServer) || !Tales.chanting.chantVisualsEnabled
                || !Tales.chanting.chantVisualActivations || ChantVisualDefinition.forPower(visualId) == null) return;
        PacketMagic.net.sendToAllAround(new PacketChantVisual(world.provider.getDimension(), visualId, -1,
                        false, x, y, z, durationTicks, potency),
                new NetworkRegistry.TargetPoint(world.provider.getDimension(), x, y, z, visualTrackingDistance()));
    }

    /** Refreshes a short-lived client overlay for a server-authoritative persistent block state. */
    public static void emitBlockEffect(net.minecraft.world.World world, String visualId, BlockPos pos,
                                       int durationTicks, int potency) {
        if (!(world instanceof WorldServer) || pos == null || !Tales.chanting.chantVisualsEnabled
                || !Tales.chanting.chantVisualBlockOverlays
                || ChantVisualDefinition.forPower(visualId) == null || !world.isBlockLoaded(pos)) return;
        double x = pos.getX(), y = pos.getY(), z = pos.getZ();
        PacketMagic.net.sendToAllAround(new PacketChantVisual(world.provider.getDimension(), visualId, -1,
                        true, x, y, z, clampTicks(durationTicks), Math.max(1, Math.min(10, potency))),
                new NetworkRegistry.TargetPoint(world.provider.getDimension(), x + 0.5D, y + 0.5D,
                        z + 0.5D, visualTrackingDistance()));
    }

    private static double visualTrackingDistance() {
        return Math.max(8.0D, Math.min(128.0D, Tales.chanting.chantVisualRenderDistance));
    }

    private static int clampTicks(int ticks) { return Math.max(12, Math.min(6000, ticks)); }

    private static boolean isSustainedVisual(String power) {
        return "freeze".equals(power) || "stasis".equals(power) || "mute".equals(power)
                || "shrink".equals(power) || "growth".equals(power) || "fortify".equals(power)
                || "barricade".equals(power) || "disarm".equals(power) || "undo_gravity".equals(power)
                || "telekinesis".equals(power) || "transform".equals(power) || "disguise".equals(power)
                || "illuminate".equals(power) || "light".equals(power)
                || "array".equals(power) || "sigil".equals(power);
    }

    private static String safeId(String input) {
        if (input == null || input.trim().isEmpty()) return "unknown";
        String value = input.toLowerCase(java.util.Locale.ROOT).replace(':', '_').replace('-', '_').replace(' ', '_');
        return value.length() > 48 ? value.substring(0, 48) : value;
    }

    private static synchronized boolean allowThisTick(int dimension, Entity caster, long tick) {
        if (caster == null) return true;
        String key = dimension + ":" + caster.getUniqueID();
        Rate rate = RATE_LIMITS.get(key);
        if (rate == null || rate.tick != tick) {
            RATE_LIMITS.put(key, new Rate(tick, 1));
            if (RATE_LIMITS.size() > 1024) {
                Iterator<Map.Entry<String, Rate>> iterator = RATE_LIMITS.entrySet().iterator();
                while (iterator.hasNext()) if (tick - iterator.next().getValue().tick > 2L) iterator.remove();
            }
            return true;
        }
        if (rate.count >= MAX_PER_CASTER_PER_TICK) return false;
        rate.count++;
        return true;
    }

    private static synchronized boolean allowStasisTargetThisTick(int dimension, Entity target, long tick) {
        String key = dimension + ":" + target.getUniqueID();
        Long previousTick = STASIS_TARGET_TICKS.get(key);
        if (previousTick != null && previousTick == tick) return false;
        STASIS_TARGET_TICKS.put(key, tick);
        if (STASIS_TARGET_TICKS.size() > 4096) {
            Iterator<Map.Entry<String, Long>> iterator = STASIS_TARGET_TICKS.entrySet().iterator();
            while (iterator.hasNext()) {
                if (tick - iterator.next().getValue() > 2L) iterator.remove();
            }
        }
        return true;
    }

    private static ChantingCodex.Feature resolvePower(String word, SpellParams spell) {
        if (word == null) return null;
        String current = word.trim();
        ChantingCodex.Feature exact = ChantingCodex.findPowerFeature(current);
        String previous = spell.keys == null ? null : spell.keys.get("previous");
        ChantingCodex.Feature precedingPhrase = previous == null || previous.isEmpty()
                ? null : ChantingCodex.findPowerFeature(previous + " " + current);
        if (exact != null && exact == precedingPhrase) return null;
        if (exact != null) return exact;
        if (spell.keys == null) return null;
        StringBuilder phrase = new StringBuilder(current);
        for (int i = 1; i <= 4; i++) {
            String next = spell.keys.get("next" + (i == 1 ? "" : i));
            if (next == null || next.isEmpty()) break;
            phrase.append(' ').append(next);
            ChantingCodex.Feature match = ChantingCodex.findPowerFeature(phrase.toString());
            if (match != null) return match;
        }
        return null;
    }

    private static final class Rate {
        final long tick;
        int count;
        Rate(long tick, int count) { this.tick = tick; this.count = count; }
    }
}
