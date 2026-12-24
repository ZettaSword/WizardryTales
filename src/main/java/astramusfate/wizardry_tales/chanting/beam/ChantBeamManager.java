package astramusfate.wizardry_tales.chanting.beam;

import astramusfate.wizardry_tales.chanting.ChantPower;
import astramusfate.wizardry_tales.chanting.ChantBlockPermissions;
import astramusfate.wizardry_tales.chanting.ChantSkillTree;
import astramusfate.wizardry_tales.chanting.ChantingCodex;
import astramusfate.wizardry_tales.chanting.MagicalLoad;
import astramusfate.wizardry_tales.data.ChantWorker;
import astramusfate.wizardry_tales.data.ChantingPermissions;
import astramusfate.wizardry_tales.data.Lexicon;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.chanting.SpellParams;
import astramusfate.wizardry_tales.data.packets.PacketBeamState;
import astramusfate.wizardry_tales.events.RacialMechanics;
import astramusfate.wizardry_tales.events.SpellCreation;
import astramusfate.wizardry_tales.entity.construct.EntityMagic;
import astramusfate.wizardry_tales.registry.TalesEffects;
import astramusfate.wizardry_tales.suppression.ChantingSuppression;
import electroblob.wizardry.util.AllyDesignationSystem;
import electroblob.wizardry.entity.construct.EntityMagicConstruct;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Server-owned beam lifecycles, aiming, channel costs, and repeated power dispatch. */
public final class ChantBeamManager {
    private static final Map<UUID, ActiveBeam> ACTIVE = new HashMap<>();
    private static final Map<UUID, PendingBeam> PENDING = new HashMap<>();
    private static final Map<String, Policy> POLICIES = policies();
    private static final int MAX_DELAY_TICKS = 72000;

    private ChantBeamManager() { }

    public static void register() {
        ChantBeamManager manager = new ChantBeamManager();
        MinecraftForge.EVENT_BUS.register(manager);
        FMLCommonHandler.instance().bus().register(manager);
    }

    public static void activate(EntityPlayerMP player, List<String> words) {
        if (player == null || words == null || player.isDead || player.world.isRemote) return;
        if (hasSecondVoice(words) && !ChantingPermissions.canUseSecondVoice(player)) {
            fail(player, ChantingPermissions.denialMessage(player));
            return;
        }
        if (toggleIfSame(player, words)) return;
        String normalized = normalize(words);
        ActiveBeam current = ACTIVE.get(player.getUniqueID());
        PendingBeam waiting = PENDING.get(player.getUniqueID());

        if (!Tales.chanting.beamEnabled) { fail(player, "The Beam shape is disabled by server configuration."); return; }
        if (ChantingCodex.containsObsoleteShowPotions(words)) {
            fail(player, "This saved Beam uses the removed Show Potions power. Edit the chant; it was not converted to Sleep.");
            return;
        }
        List<Power> powers = findPowers(words);
        if (powers.isEmpty()) {
            fail(player, "Beam needs at least one Chanting power.");
            return;
        }
        for (Power power : powers) {
            if (ChantingCodex.isPowerDisabled(power.id)) {
                fail(player, "The Beam power " + power.display + " is disabled in the Chanting Codex.");
                return;
            }
        }
        Power power = powers.get(0);
        int mode = requestedTargetMode(words);
        if (!canTargetMode(powers, mode)) {
            fail(player, "None of the selected Beam powers can affect that target type.");
            return;
        }
        int durationSeconds = integerParameter(words, "duration", Tales.chanting.beamDefaultDurationSeconds);
        if (durationSeconds <= 0 || durationSeconds > Tales.chanting.beamMaximumDurationSeconds) {
            fail(player, "Beam duration must be from 1 to " + Tales.chanting.beamMaximumDurationSeconds + " seconds.");
            return;
        }
        int interval = integerParameter(words, "interval", Tales.chanting.beamDefaultInterval);
        int minInterval = minimumInterval(powers);
        int maxInterval = Math.max(1, Tales.chanting.beamMaximumInterval);
        if (interval < minInterval || interval > maxInterval) {
            fail(player, "Beam interval for " + power.display + " must be " + minInterval + "–" + maxInterval + " ticks.");
            return;
        }
        int range = integerParameter(words, "range", Tales.chanting.beamMaximumRange);
        if (range <= 0 || range > Tales.chanting.beamMaximumRange) {
            fail(player, "Beam range must be from 1 to " + Tales.chanting.beamMaximumRange + " blocks.");
            return;
        }
        int potency = Math.max(1, Math.min(100, integerParameter(words, "power",
                integerParameter(words, "potency", 1))));
        float beamVisualScale = beamVisualScale(words);
        int delayTicks = Math.max(0, Math.min(MAX_DELAY_TICKS,
                Math.round(floatParameter(words, "delay", 0.0F) * 20.0F)));

        if (!RacialMechanics.canCastMagic(player)) { fail(player, "You cannot channel magic in your current form."); return; }
        if (player.isPotionActive(TalesEffects.magic_exhaust)) { fail(player, "Magical exhaustion prevents Beam channeling."); return; }

        if (current != null) terminate(player, "The previous beam is replaced.", 5);
        if (waiting != null) PENDING.remove(player.getUniqueID());
        if (delayTicks > 0) {
            PENDING.put(player.getUniqueID(), new PendingBeam(normalized, new ArrayList<>(words),
                    player.world.getTotalWorldTime() + delayTicks));
            player.sendMessage(new TextComponentString("Beam charging will begin in "
                    + String.format(Locale.ROOT, "%.1f", delayTicks / 20.0D) + " seconds."));
            return;
        }
        start(player, words, normalized, powers, range, potency, interval, durationSeconds, beamVisualScale);
    }

    public static void cancel(EntityPlayerMP player) {
        if (player == null || player.world.isRemote) return;
        if (ACTIVE.containsKey(player.getUniqueID())) terminate(player, "You cancel the active beam.", 8);
        else PENDING.remove(player.getUniqueID());
    }

    /** Allows an identical chant to cancel its own beam before ordinary cast restrictions run. */
    public static boolean toggleIfSame(EntityPlayerMP player, List<String> words) {
        if (player == null || words == null) return false;
        UUID id = player.getUniqueID();
        String normalized = normalize(words);
        ActiveBeam active = ACTIVE.get(id);
        if (active != null && active.definition.equals(normalized)) {
            terminate(player, "You end the beam.", 8);
            return true;
        }
        PendingBeam pending = PENDING.get(id);
        if (pending != null && pending.definition.equals(normalized)) {
            PENDING.remove(id);
            player.sendMessage(new TextComponentString("Pending Beam activation cancelled."));
            return true;
        }
        return false;
    }

    public static boolean isActive(UUID player) { return player != null && ACTIVE.containsKey(player); }

    /** Immediately stops Second Voice beams and delayed activations after a server grant is revoked. */
    public static void onSecondVoicePermissionRevoked(EntityPlayerMP player) {
        if (player == null) return;
        UUID id = player.getUniqueID();
        PendingBeam pending = PENDING.get(id);
        if (pending != null && hasSecondVoice(pending.words)) {
            PENDING.remove(id);
            player.sendMessage(new TextComponentString("Delayed Beam ended because Second Voice was revoked."));
        }
        ActiveBeam active = ACTIVE.get(id);
        if (active != null && hasSecondVoice(active.words)) {
            terminate(player, "Beam ended because Second Voice was revoked.", 8);
        }
    }

    private static void start(EntityPlayerMP player, List<String> words, String normalized,
                              List<Power> powers, int range, int potency, int interval, int durationSeconds,
                              float beamVisualScale) {
        if (ChantingSuppression.blocksCast(player.world, player, null, null, words)) {
            fail(player, "The Silence prevents this beam.");
            return;
        }
        SpellParams spell = new SpellParams();
        spell.world = player.world;
        spell.focal = player;
        spell.playerCaster = player;
        spell.originalWords = new ArrayList<>(words);
        spell.set = new ArrayList<>(words);
        spell.secondVoice = hasSecondVoice(words);
        spell.shape.setValue(Lexicon.shape_beam);
        spell.potency.setNumber(1);
        spell.duration.setNumber(1);
        spell.range.setNumber(range);
        spell.interval.setNumber(interval);
        Power power = powers.get(0);
        MagicalLoad.Assessment strain = MagicalLoad.assessChant(player, power.id, spell);
        if (!strain.allowed) { MagicalLoad.reject(player, strain); return; }
        if (!ChantWorker.useMana(player, Math.max(0.0D, Tales.chanting.beamActivationManaCost), false,
                spell.secondVoice)) return;
        MagicalLoad.commit(player, strain);
        long now = player.world.getTotalWorldTime();
        ActiveBeam active = new ActiveBeam(player.getUniqueID(), player.dimension, normalized,
                new ArrayList<>(words), new ArrayList<>(powers), range, potency, interval, beamVisualScale,
                Math.max(20, durationSeconds * 20), now);
        ACTIVE.put(player.getUniqueID(), active);
        player.sendMessage(new TextComponentString("Beam channel active. Use Cancel Active Chant in Controls to stop it."));
        astramusfate.wizardry_tales.chanting.voice.VoiceChantServerState.onChantAccepted(player);
        updateBeam(active, player, now, true);
    }

    private static void tick(EntityPlayerMP player, long now) {
        UUID id = player.getUniqueID();
        PendingBeam pending = PENDING.get(id);
        if (pending != null && now >= pending.activateAt) {
            PENDING.remove(id);
            activateDelayed(player, pending);
        }
        ActiveBeam beam = ACTIVE.get(id);
        if (beam == null) return;
        if (player.isDead || player.dimension != beam.dimension || !player.isEntityAlive()
                || hasSecondVoice(beam.words) && !ChantingPermissions.canUseSecondVoice(player)
                || !Tales.chanting.chanting || !Tales.chanting.beamEnabled
                || hasDisabledPower(beam.powers)
                || !ChantingCodex.allows(player, beam.words)
                || !RacialMechanics.canCastMagic(player) || player.isPotionActive(TalesEffects.magic_exhaust)) {
            terminate(player, "Beam channel ended because you can no longer maintain it.", 8);
            return;
        }
        if (now - beam.startedAt >= beam.maximumTicks) {
            terminate(player, "Beam duration expired.", 14);
            return;
        }
        if (ChantingSuppression.blocksCast(player.world, player, null, null, beam.words)) {
            terminate(player, "The Silence suppresses your beam.", 8);
            return;
        }
        maintainBeamConstructs(beam, player, now);
        if (now >= beam.nextManaTick) {
            double upkeep = Math.max(0.0D, Tales.chanting.beamManaPerSecond);
            boolean secondVoice = hasSecondVoice(beam.words);
            if (!ChantWorker.useMana(player, upkeep, false, secondVoice)) {
                terminate(player, "Beam ended because you ran out of mana.", 8);
                return;
            }
            MagicalLoad.Assessment upkeepStrain = MagicalLoad.assessBeamUpkeep(player, beam.power.id, secondVoice);
            if (!upkeepStrain.allowed) {
                MagicalLoad.reject(player, upkeepStrain);
                terminate(player, "Beam ended because of magical exhaustion.", 8);
                return;
            }
            MagicalLoad.commitSustained(player, upkeepStrain);
            beam.nextManaTick = now + 20L;
        }

        // Freeze is allowed to target liquid surfaces. The ordinary Beam ray
        // trace skips liquids, which made it continue through water and hit
        // the first solid block below it.
        RayTraceResult hit = trace(player, beam.range, containsPower(beam.powers, "freeze"));
        beam.currentHit = hit;
        beam.endpoint = hit != null && hit.hitVec != null ? hit.hitVec
                : player.getPositionEyes(1.0F).add(player.getLookVec().scale(beam.range));
        boolean eligible = hit != null && targetMatchesPolicy(player, beam, hit)
                && matchesFilterAndCondition(player, beam, hit);
        if (eligible && hit.typeOfHit == RayTraceResult.Type.ENTITY
                && hit.entityHit instanceof EntityLivingBase
                && ChantingSuppression.isHostileChant(beam.words)
                && astramusfate.wizardry_tales.chanting.DefensiveMagicManager.interceptHostileBeam(
                        (EntityLivingBase) hit.entityHit, hit.hitVec)) {
            // Reflect and Shield intercept a hostile pulse before normal Chanting dispatch.
            eligible = false;
        }
        beam.targetValid = eligible;
        updateContactBuildup(beam, hit, eligible, now);

        if (eligible && now >= beam.nextApplicationTick) {
            if (hit.typeOfHit == RayTraceResult.Type.BLOCK && "break".equals(beam.power.id)) {
                BlockPos pos = hit.getBlockPos();
                if (!player.world.isBlockModifiable(player, pos)
                        || !electroblob.wizardry.util.BlockUtils.canBreakBlock(player, player.world, pos)) {
                    beam.nextApplicationTick = now + beam.interval;
                } else {
                    executePulse(beam, player, hit, now);
                    beam.nextApplicationTick = now + beam.interval;
                }
            } else {
                executePulse(beam, player, hit, now);
                beam.nextApplicationTick = now + beam.interval;
            }
        }
        updateBeam(beam, player, now, false);
    }

    private static void executePulse(ActiveBeam beam, EntityPlayerMP player, RayTraceResult hit, long now) {
        Set<UUID> existingConstructs = new HashSet<>();
        for (Entity entity : player.world.loadedEntityList) {
            if (isBeamLifetimeConstruct(entity)) existingConstructs.add(entity.getUniqueID());
        }
        Set<String> constructed = SpellCreation.createBeamPulse(beam.words, player, hit,
                beam.maximumPotency, beam.effectivePotency, beam.constructActionsApplied,
                (int) Math.max(1L, beam.maximumTicks - (now - beam.startedAt)), beam.maximumTicks);
        beam.constructActionsApplied.addAll(constructed);
        for (Entity entity : player.world.loadedEntityList) {
            if (!existingConstructs.contains(entity.getUniqueID()) && isBeamLifetimeConstruct(entity)) {
                beam.constructEntities.add(entity.getUniqueID());
                setConstructLifetime(entity, entity.ticksExisted
                        + Math.max(1, remainingTicks(beam, now)));
            }
        }
    }

    /** Builds potency only while the same valid target remains under the beam. */
    private static void updateContactBuildup(ActiveBeam beam, RayTraceResult hit, boolean eligible, long now) {
        if (!eligible || hit == null) {
            beam.effectivePotency = 0;
            int grace = Math.max(0, Tales.chanting.beamTargetInterruptionGraceTicks);
            if (beam.contactTargetKey != null && now - beam.lastContactTick > grace) {
                beam.contactTargetKey = null;
                beam.contactTicks = 0L;
            }
            return;
        }

        String key = targetIdentity(hit);
        int grace = Math.max(0, Tales.chanting.beamTargetInterruptionGraceTicks);
        if (!key.equals(beam.contactTargetKey) || now - beam.lastContactTick > grace) {
            beam.contactTargetKey = key;
            beam.contactTicks = 0L;
        }
        beam.contactTicks++;
        beam.lastContactTick = now;
        int ticksPerLevel = Math.max(1, Tales.chanting.beamBuildupTicksPerPotency);
        beam.effectivePotency = Math.min(beam.maximumPotency,
                1 + (int) (beam.contactTicks / ticksPerLevel));
    }

    private static String targetIdentity(RayTraceResult hit) {
        if (hit.typeOfHit == RayTraceResult.Type.BLOCK && hit.getBlockPos() != null) {
            return "block:" + hit.getBlockPos().toLong();
        }
        if (hit.typeOfHit == RayTraceResult.Type.ENTITY && hit.entityHit != null) {
            return "entity:" + hit.entityHit.getUniqueID();
        }
        return "none";
    }

    private static void activateDelayed(EntityPlayerMP player, PendingBeam pending) {
        if (player.isDead || player.world.isRemote || !Tales.chanting.beamEnabled) return;
        if (hasSecondVoice(pending.words) && !ChantingPermissions.canUseSecondVoice(player)) {
            fail(player, ChantingPermissions.denialMessage(player));
            return;
        }
        List<Power> powers = findPowers(pending.words);
        if (powers.isEmpty() || hasDisabledPower(powers)
                || ChantingSuppression.blocksCast(player.world, player, null, null, pending.words)) {
            fail(player, "Delayed Beam activation is no longer valid.");
            return;
        }
        if (!ChantingCodex.allows(player, pending.words)) {
            fail(player, "Delayed Beam activation is no longer permitted.");
            return;
        }
        int mode = requestedTargetMode(pending.words);
        if (!canTargetMode(powers, mode)) {
            fail(player, "None of the selected Beam powers can affect that target type.");
            return;
        }
        int duration = integerParameter(pending.words, "duration", Tales.chanting.beamDefaultDurationSeconds);
        int interval = integerParameter(pending.words, "interval", Tales.chanting.beamDefaultInterval);
        int range = integerParameter(pending.words, "range", Tales.chanting.beamMaximumRange);
        int potency = Math.max(1, Math.min(100, integerParameter(pending.words, "power",
                integerParameter(pending.words, "potency", 1))));
        int minInterval = minimumInterval(powers);
        int maxInterval = Math.max(1, Tales.chanting.beamMaximumInterval);
        if (duration <= 0 || duration > Tales.chanting.beamMaximumDurationSeconds
                || interval < minInterval || interval > maxInterval || range <= 0
                || range > Tales.chanting.beamMaximumRange) {
            fail(player, "Delayed Beam parameters are outside the server limits.");
            return;
        }
        start(player, pending.words, pending.definition, powers, range, potency, interval, duration,
                beamVisualScale(pending.words));
    }

    private static int minimumInterval(List<Power> powers) {
        int minimum = Math.max(1, Tales.chanting.beamMinimumInterval);
        if (powers == null || powers.isEmpty() || Tales.chanting.beamPowerMinimumIntervals == null) return minimum;
        for (String entry : Tales.chanting.beamPowerMinimumIntervals) {
            if (entry == null) continue;
            String[] pair = entry.split("=", 2);
            if (pair.length != 2 || !containsPower(powers, pair[0].trim())) continue;
            try { minimum = Math.max(minimum, Integer.parseInt(pair[1].trim())); }
            catch (NumberFormatException ignored) { }
        }
        return minimum;
    }

    @Nullable
    private static RayTraceResult trace(EntityPlayerMP player, double range, boolean includeLiquids) {
        Vec3d start = player.getPositionEyes(1.0F);
        Vec3d look = player.getLookVec().normalize();
        Vec3d end = start.add(look.scale(range));
        RayTraceResult blockHit = player.world.rayTraceBlocks(start, end, includeLiquids, true, false);
        if (includeLiquids) {
            RayTraceResult liquidHit = traceLiquid(player, start, look, range);
            if (liquidHit != null && (blockHit == null || blockHit.hitVec == null
                    || start.squareDistanceTo(liquidHit.hitVec) < start.squareDistanceTo(blockHit.hitVec))) {
                blockHit = liquidHit;
            }
        }
        double nearest = blockHit != null && blockHit.hitVec != null
                ? start.squareDistanceTo(blockHit.hitVec) : range * range;
        AxisAlignedBB bounds = player.getEntityBoundingBox().expand(look.x * range,
                look.y * range, look.z * range).grow(1.0D);
        Entity nearestEntity = null;
        Vec3d nearestPoint = null;
        for (Entity entity : player.world.getEntitiesInAABBexcluding(player, bounds, candidate ->
                candidate != null && candidate.canBeCollidedWith()
                        && (!(candidate instanceof EntityPlayer) || !((EntityPlayer) candidate).isSpectator()))) {
            AxisAlignedBB entityBounds = entity.getEntityBoundingBox().grow(entity.getCollisionBorderSize());
            RayTraceResult intercept = entityBounds.calculateIntercept(start, end);
            Vec3d point = intercept == null ? (entityBounds.contains(start) ? start : null) : intercept.hitVec;
            if (point == null) continue;
            double distance = start.squareDistanceTo(point);
            if (distance < nearest) {
                nearest = distance;
                nearestEntity = entity;
                nearestPoint = point;
            }
        }
        if (nearestEntity != null) return new RayTraceResult(nearestEntity, nearestPoint);
        return blockHit;
    }

    /** Fallback for flowing and modded liquid blocks that vanilla's liquid ray can skip. */
    @Nullable
    private static RayTraceResult traceLiquid(EntityPlayerMP player, Vec3d start, Vec3d look, double range) {
        int steps = Math.max(1, (int) Math.ceil(range * 20.0D));
        BlockPos previousPos = null;
        for (int i = 1; i <= steps; i++) {
            double distance = range * i / steps;
            Vec3d point = start.add(look.scale(distance));
            BlockPos pos = new BlockPos(point);
            if (pos.equals(previousPos)) continue;
            previousPos = pos;
            if (!player.world.isBlockLoaded(pos)) break;
            IBlockState state = player.world.getBlockState(pos);
            if (state.getMaterial().isLiquid()) {
                return new RayTraceResult(RayTraceResult.Type.BLOCK, point,
                        net.minecraft.util.EnumFacing.UP, pos);
            }
            // A solid obstruction before a liquid remains the beam's first hit.
            if (!state.getBlock().isPassable(player.world, pos)) break;
        }
        return null;
    }

    private static boolean targetMatchesPolicy(EntityPlayerMP player, ActiveBeam beam, RayTraceResult hit) {
        if (hit.typeOfHit == RayTraceResult.Type.ENTITY && hit.entityHit != null) {
            Entity target = hit.entityHit;
            if (!hasTargetType(beam.powers, Lexicon.TARGET_ENTITIES)) return false;
            if (target instanceof EntityPlayer && target != player && isHostileToPlayers(beam)
                    && !player.canAttackPlayer((EntityPlayer) target)) return false;
            return hasNonLivingTargetPower(beam.powers) || target instanceof EntityLivingBase;
        }
        if (hit.typeOfHit == RayTraceResult.Type.BLOCK) {
            if (!hasTargetType(beam.powers, Lexicon.TARGET_BLOCKS) || hit.getBlockPos() == null
                    || !player.world.isBlockLoaded(hit.getBlockPos())) return false;
            return ChantBlockPermissions.canTargetBlock(player, player.world, hit.getBlockPos());
        }
        return false;
    }

    private static boolean isHostileToPlayers(ActiveBeam beam) {
        for (Power power : beam.powers) {
            switch (power.id) {
                case "freeze": case "rust": case "attack": case "thunder": case "ignite":
                case "knockback": case "explode": case "break": case "vaporize": case "disarm":
                case "mute": case "shrink":
                    return true;
                case "apply":
                    for (String token : beam.words) {
                        String normalized = token.toLowerCase(Locale.ROOT);
                        if ("poison".equals(normalized) || "wither".equals(normalized)
                                || "slowness".equals(normalized) || "weakness".equals(normalized)
                                || "blindness".equals(normalized) || "nausea".equals(normalized)
                                || "hunger".equals(normalized) || "mining_fatigue".equals(normalized)
                                || "instant_damage".equals(normalized) || "bad_luck".equals(normalized)) return true;
                    }
                    break;
                default:
                    break;
            }
        }
        return false;
    }

    private static boolean matchesFilterAndCondition(EntityPlayerMP player, ActiveBeam beam, RayTraceResult hit) {
        boolean entityTarget = hit.typeOfHit == RayTraceResult.Type.ENTITY && hit.entityHit != null;
        Entity target = entityTarget ? hit.entityHit : player;
        if (target == null) return false;
        String filter = null;
        String condition = null;
        int conditionValue = -1;
        for (int i = 0; i + 1 < beam.words.size(); i++) {
            String token = beam.words.get(i).toLowerCase(Locale.ROOT);
            String previous = i > 0 ? beam.words.get(i - 1).toLowerCase(Locale.ROOT) : "";
            String value = beam.words.get(i + 1).toLowerCase(Locale.ROOT);
            if ("filter".equals(token) && !"no".equals(previous)) {
                filter = value;
            }
            if ("no".equals(token) && "filter".equals(value)) filter = null;
            if ("if".equals(token) && !"no".equals(previous)) {
                condition = value;
                if (i + 2 < beam.words.size()) {
                    try { conditionValue = Integer.parseInt(beam.words.get(i + 2)); }
                    catch (NumberFormatException ignored) { conditionValue = -1; }
                }
            }
            if ("no".equals(token) && "if".equals(value)) condition = null;
        }
        if (entityTarget && filter != null && !matchesEntityFilter(player, target, filter)) return false;
        return condition == null || matchesEntityCondition(player, target, condition, conditionValue);
    }

    private static boolean matchesEntityFilter(EntityPlayerMP caster, Entity target, String filter) {
        if ("mob".equals(filter) || "mobs".equals(filter)) return target instanceof IMob;
        if ("summon".equals(filter) || "summons".equals(filter) || "construct".equals(filter)
                || "constructs".equals(filter) || "magic".equals(filter)) {
            return target instanceof electroblob.wizardry.entity.living.ISummonedCreature
                    || target.getEntityData().getBoolean("wizardry_tales_chant_summon");
        }
        if ("player".equals(filter) || "players".equals(filter) || "human".equals(filter) || "humans".equals(filter)) {
            return target instanceof EntityPlayer || target instanceof net.minecraft.entity.EntityLiving
                    && (target instanceof electroblob.wizardry.entity.living.EntityWizard
                    || target instanceof electroblob.wizardry.entity.living.EntityEvilWizard)
                    || target instanceof EntityVillager;
        }
        if ("undead".equals(filter) || "undeads".equals(filter)) {
            return target instanceof EntityLivingBase && ((EntityLivingBase) target).isEntityUndead();
        }
        if ("creature".equals(filter) || "creatures".equals(filter)) {
            return target instanceof net.minecraft.entity.EntityCreature;
        }
        if ("living".equals(filter)) {
            return target instanceof EntityLivingBase && !((EntityLivingBase) target).isEntityUndead();
        }
        if ("entity".equals(filter) || "entities".equals(filter)) return !(target instanceof EntityLivingBase);
        if ("ally".equals(filter) || "allies".equals(filter)) {
            return target == caster || target instanceof EntityLivingBase
                    && AllyDesignationSystem.isAllied(caster, (EntityLivingBase) target);
        }
        return true;
    }

    private static boolean matchesEntityCondition(EntityPlayerMP caster, Entity target,
                                                 String condition, int value) {
        if ("day".equals(condition)) return caster.world.isDaytime();
        if ("night".equals(condition)) return !caster.world.isDaytime();
        if ("mob".equals(condition) || "mobs".equals(condition)) return target instanceof IMob;
        if ("summon".equals(condition) || "summons".equals(condition) || "construct".equals(condition)
                || "constructs".equals(condition) || "magic".equals(condition)) {
            return target instanceof electroblob.wizardry.entity.living.ISummonedCreature
                    || target.getEntityData().getBoolean("wizardry_tales_chant_summon");
        }
        if ("player".equals(condition) || "players".equals(condition) || "human".equals(condition)
                || "humans".equals(condition)) {
            return matchesEntityFilter(caster, target, "players");
        }
        if ("undead".equals(condition) || "undeads".equals(condition)) {
            return target instanceof EntityLivingBase && ((EntityLivingBase) target).isEntityUndead();
        }
        if ("creature".equals(condition) || "creatures".equals(condition)) {
            return target instanceof net.minecraft.entity.EntityCreature;
        }
        if ("living".equals(condition) || "livings".equals(condition)) {
            return target instanceof EntityLivingBase && !((EntityLivingBase) target).isEntityUndead();
        }
        if ("entity".equals(condition) || "entities".equals(condition)) return !(target instanceof EntityLivingBase);
        if ("ally".equals(condition) || "allies".equals(condition)) {
            return target == caster || target instanceof EntityLivingBase
                    && AllyDesignationSystem.isAllied(caster, (EntityLivingBase) target);
        }
        if ("health".equals(condition) && value > 0) {
            return target instanceof EntityLivingBase && ((EntityLivingBase) target).getHealth() <= value;
        }
        if ("sneak".equals(condition) || "sneaking".equals(condition)) return target.isSneaking();
        if ("light".equals(condition) && value >= 0) {
            return target.getBrightness() <= Math.max(value, 0) / 100.0F;
        }
        return true;
    }

    private static void updateBeam(ActiveBeam beam, EntityPlayerMP player, long now, boolean force) {
        Vec3d point = beam.endpoint == null
                ? player.getPositionEyes(1.0F).add(player.getLookVec().scale(beam.range)) : beam.endpoint;
        if (!force && now - beam.lastSyncTick < 3L && beam.lastSyncPoint != null
                && beam.lastSyncPoint.squareDistanceTo(point) < 0.04D
                && beam.lastSyncPotency == beam.effectivePotency
                && beam.lastSyncTargetValid == beam.targetValid) return;
        beam.lastSyncTick = now;
        beam.lastSyncPoint = point;
        beam.lastSyncPotency = beam.effectivePotency;
        beam.lastSyncTargetValid = beam.targetValid;
        sendState(player, PacketBeamState.ACTIVE, beam.power.id, point, beam.maximumTicks,
                remainingTicks(beam, now), beam.effectivePotency, beam.maximumPotency,
                beam.visualScale, 0, beam.targetValid);
    }

    private static int remainingTicks(ActiveBeam beam, long now) {
        return (int) Math.max(0L, beam.maximumTicks - Math.max(0L, now - beam.startedAt));
    }

    /** Beam-created constructs track the channel clock instead of an independent short default timer. */
    private static void maintainBeamConstructs(ActiveBeam beam, EntityPlayerMP player, long now) {
        if (beam.constructEntities.isEmpty()) return;
        int remaining = Math.max(1, remainingTicks(beam, now));
        Iterator<UUID> iterator = beam.constructEntities.iterator();
        while (iterator.hasNext()) {
            Entity entity = findEntity(player.world, iterator.next());
            if (entity == null || entity.isDead || !isBeamLifetimeConstruct(entity)) {
                iterator.remove();
                continue;
            }
            setConstructLifetime(entity, entity.ticksExisted + remaining);
        }
    }

    private static void closeBeamConstructs(ActiveBeam beam, EntityPlayerMP player) {
        World constructWorld = player.world;
        if (player.dimension != beam.dimension && player.getServer() != null) {
            constructWorld = player.getServer().getWorld(beam.dimension);
        }
        for (UUID id : beam.constructEntities) {
            Entity entity = constructWorld == null ? null : findEntity(constructWorld, id);
            if (entity instanceof EntityMagicConstruct) {
                ((EntityMagicConstruct) entity).despawn();
            } else if (entity instanceof EntityMagic) {
                ((EntityMagic) entity).despawn();
            }
        }
        beam.constructEntities.clear();
    }

    @Nullable
    private static Entity findEntity(World world, UUID id) {
        if (world == null || id == null) return null;
        for (Entity entity : world.loadedEntityList) {
            if (id.equals(entity.getUniqueID())) return entity;
        }
        return null;
    }

    private static boolean isBeamLifetimeConstruct(Entity entity) {
        return entity instanceof EntityMagicConstruct || entity instanceof EntityMagic;
    }

    private static void setConstructLifetime(Entity entity, int ticks) {
        int lifetime = Math.max(1, ticks);
        if (entity instanceof EntityMagicConstruct) {
            ((EntityMagicConstruct) entity).lifetime = lifetime;
        } else if (entity instanceof EntityMagic) {
            ((EntityMagic) entity).setLifetime(lifetime);
        }
    }

    private static void terminate(EntityPlayerMP player, String reason, int fadeTicks) {
        ActiveBeam beam = ACTIVE.remove(player.getUniqueID());
        PENDING.remove(player.getUniqueID());
        if (beam == null) return;
        closeBeamConstructs(beam, player);
        sendState(player, PacketBeamState.END, beam.power.id, beam.endpoint, beam.maximumTicks,
                0, beam.effectivePotency, beam.maximumPotency, beam.visualScale, fadeTicks, false);
        if (reason != null && !reason.isEmpty()) player.sendMessage(new TextComponentString(reason));
    }

    private static void sendState(EntityPlayerMP player, int action, String power, Vec3d point,
                                 int maximum, int remaining, int buildup, int maxPotency,
                                 float visualScale, int fade, boolean targetValid) {
        if (player.world == null || player.world.isRemote) return;
        Vec3d end = point == null ? player.getPositionEyes(1.0F).add(player.getLookVec().scale(8.0D)) : point;
        double radius = Math.max(32.0D, Tales.chanting.beamVisualTrackingDistance);
        PacketMagic.net.sendToAllAround(new PacketBeamState(action, player.dimension, player.getEntityId(),
                        power, end.x, end.y, end.z, maximum, remaining, buildup, maxPotency,
                        visualScale, fade, targetValid),
                new NetworkRegistry.TargetPoint(player.dimension, player.posX, player.posY, player.posZ, radius));
    }

    private static List<Power> findPowers(List<String> words) {
        if (words == null || words.isEmpty()) return Collections.emptyList();
        List<String> normalizedWords = new ArrayList<>();
        for (String raw : words) {
            if (raw == null) continue;
            String normalized = raw.toLowerCase(Locale.ROOT).replace('_', ' ').trim();
            if (!normalized.isEmpty()) Collections.addAll(normalizedWords, normalized.split("\\s+"));
        }

        List<Power> found = new ArrayList<>();
        List<ChantingCodex.Feature> features = ChantingCodex.getFeatures(ChantingCodex.Category.POWERS);
        for (int i = 0; i < normalizedWords.size(); i++) {
            ChantingCodex.Feature best = null;
            int bestLength = 0;
            for (ChantingCodex.Feature feature : features) {
                if (feature.match != ChantingCodex.Match.POWER) continue;
                List<String> phrases = new ArrayList<>();
                phrases.add(feature.id.substring(feature.id.indexOf('.') + 1));
                phrases.add(feature.name);
                phrases.addAll(feature.aliases);
                for (String phrase : phrases) {
                    int length = matchingPhraseLength(phrase, normalizedWords, i);
                    if (length > bestLength) {
                        best = feature;
                        bestLength = length;
                    }
                }
            }

            if (best != null) {
                addPower(found, best.id.substring(best.id.indexOf('.') + 1), best.name);
                i += bestLength - 1;
                continue;
            }

            String token = normalizedWords.get(i).replace(' ', '_');
            if (ChantPower.POWERS.contains(token)) addPower(found, token, token);
        }
        return found;
    }

    private static int matchingPhraseLength(String phrase, List<String> words, int start) {
        if (phrase == null) return 0;
        String normalized = phrase.toLowerCase(Locale.ROOT).replace('_', ' ').trim();
        if (normalized.isEmpty()) return 0;
        String[] parts = normalized.split("\\s+");
        if (start + parts.length > words.size()) return 0;
        for (int i = 0; i < parts.length; i++) {
            if (!parts[i].equals(words.get(start + i))) return 0;
        }
        return parts.length;
    }

    private static void addPower(List<Power> powers, String id, String display) {
        if (id == null || containsPower(powers, id)) return;
        Policy policy = POLICIES.get(id);
        // All registered Chanting powers are eligible. The policy table only
        // describes the common target categories; unlisted powers use the
        // ordinary Chanting pipeline to decide whether a hit is meaningful.
        if (policy == null) policy = new Policy(display, true, true, true);
        powers.add(new Power(id, display, policy.blocks, policy.entities, policy.nonLiving));
    }

    private static boolean containsPower(List<Power> powers, String id) {
        if (powers == null || id == null) return false;
        for (Power power : powers) if (power.id.equalsIgnoreCase(id)) return true;
        return false;
    }

    private static boolean hasDisabledPower(List<Power> powers) {
        if (powers == null) return false;
        for (Power power : powers) if (ChantingCodex.isPowerDisabled(power.id)) return true;
        return false;
    }

    private static boolean canTargetMode(List<Power> powers, int mode) {
        return mode == Lexicon.TARGET_ALL || hasTargetType(powers, mode);
    }

    private static boolean hasTargetType(List<Power> powers, int mode) {
        if (powers == null) return false;
        for (Power power : powers) {
            if (mode == Lexicon.TARGET_BLOCKS && power.blocks
                    || mode == Lexicon.TARGET_ENTITIES && power.entities) return true;
        }
        return false;
    }

    private static boolean hasNonLivingTargetPower(List<Power> powers) {
        if (powers == null) return false;
        for (Power power : powers) if (power.nonLiving) return true;
        return false;
    }

    private static int requestedTargetMode(List<String> words) {
        for (int i = 0; i + 1 < words.size(); i++) {
            if (!"shape".equalsIgnoreCase(words.get(i))) continue;
            String value = words.get(i + 1);
            if ("block".equalsIgnoreCase(value) || "blocks".equalsIgnoreCase(value)) return Lexicon.TARGET_BLOCKS;
            if ("entity".equalsIgnoreCase(value) || "entities".equalsIgnoreCase(value)) return Lexicon.TARGET_ENTITIES;
        }
        return Lexicon.TARGET_ALL;
    }

    private static int integerParameter(List<String> words, String name, int fallback) {
        float value = floatParameter(words, name, fallback);
        return Float.isNaN(value) || Float.isInfinite(value) ? fallback : Math.round(value);
    }

    private static float floatParameter(List<String> words, String name, float fallback) {
        for (int i = 0; i + 1 < words.size(); i++) {
            if (!name.equalsIgnoreCase(words.get(i))) continue;
            try { return Float.parseFloat(words.get(i + 1)); }
            catch (NumberFormatException ignored) { return fallback; }
        }
        return fallback;
    }

    private static float beamVisualScale(List<String> words) {
        float requestedSize = floatParameter(words, "size", 1.0F);
        if (Float.isNaN(requestedSize) || Float.isInfinite(requestedSize)) requestedSize = 1.0F;
        requestedSize = Math.max(0.25F, Math.min(16.0F, requestedSize));
        return (float) Math.sqrt(requestedSize);
    }

    private static String normalize(List<String> words) {
        StringBuilder builder = new StringBuilder();
        for (String word : words) {
            if (word == null || word.trim().isEmpty() || "mana".equalsIgnoreCase(word)) continue;
            if (builder.length() > 0) builder.append(' ');
            builder.append(word.toLowerCase(Locale.ROOT).trim());
        }
        return builder.toString();
    }

    private static boolean hasSecondVoice(List<String> words) {
        return normalize(words).contains("second voice");
    }

    private static void fail(EntityPlayer player, String message) {
        if (player != null) player.sendMessage(new TextComponentString(message));
    }

    private static Map<String, Policy> policies() {
        Map<String, Policy> map = new HashMap<>();
        add(map, "freeze", true, true, false);
        add(map, "heal", false, true, false);
        add(map, "apply", false, true, false);
        add(map, "grow", true, true, false);
        add(map, "fortify", true, false, false);
        add(map, "rust", false, true, false);
        add(map, "light", true, false, false);
        add(map, "illuminate", true, false, false);
        add(map, "extinguish", true, true, false);
        add(map, "harvest", true, false, false);
        add(map, "color", true, true, false);
        add(map, "break", true, false, false);
        add(map, "attack", false, true, false);
        add(map, "thunder", true, true, false);
        add(map, "ignite", true, true, false);
        add(map, "vaporize", true, false, false);
        add(map, "saturate", false, true, false);
        add(map, "repair", false, true, false);
        add(map, "knockback", false, true, true);
        add(map, "tool", true, true, false);
        add(map, "portal", true, false, false);
        return Collections.unmodifiableMap(map);
    }

    private static void add(Map<String, Policy> map, String id, boolean blocks, boolean entities, boolean nonLiving) {
        map.put(id, new Policy(id, blocks, entities, nonLiving));
    }

    @SubscribeEvent public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.world.isRemote
                || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        long now = player.world.getTotalWorldTime();
        tick(player, now);
    }

    @SubscribeEvent public void onLogout(PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP) terminate((EntityPlayerMP) event.player, null, 0);
    }

    @SubscribeEvent public void onDimensionChange(PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP) terminate((EntityPlayerMP) event.player,
                "Beam channel ended after changing dimensions.", 0);
    }

    @SubscribeEvent public void onDeath(LivingDeathEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP) terminate((EntityPlayerMP) event.getEntityLiving(),
                "Beam channel ended when you died.", 0);
    }

    private static final class ActiveBeam {
        final UUID caster;
        final int dimension;
        final String definition;
        final List<String> words;
        final List<Power> powers;
        final Power power;
        final int range;
        final int maximumPotency;
        final int interval;
        final float visualScale;
        final int maximumTicks;
        final long startedAt;
        long nextApplicationTick;
        long nextManaTick;
        long lastSyncTick = Long.MIN_VALUE / 2L;
        int effectivePotency;
        String contactTargetKey;
        long contactTicks;
        long lastContactTick = Long.MIN_VALUE;
        int lastSyncPotency = -1;
        boolean lastSyncTargetValid;
        final Set<String> constructActionsApplied = new HashSet<>();
        final Set<UUID> constructEntities = new HashSet<>();
        Vec3d endpoint;
        Vec3d lastSyncPoint;
        RayTraceResult currentHit;
        boolean targetValid;

        ActiveBeam(UUID caster, int dimension, String definition, List<String> words, List<Power> powers,
                   int range, int maximumPotency, int interval, float visualScale, int maximumTicks, long now) {
            this.caster = caster; this.dimension = dimension; this.definition = definition; this.words = words;
            this.powers = Collections.unmodifiableList(new ArrayList<>(powers));
            this.power = this.powers.get(0); this.range = range;
            this.maximumPotency = maximumPotency; this.interval = interval; this.visualScale = visualScale;
            this.maximumTicks = maximumTicks;
            this.startedAt = now; this.nextApplicationTick = now; this.nextManaTick = now + 20L;
        }
    }

    private static final class PendingBeam {
        final String definition;
        final List<String> words;
        final long activateAt;
        PendingBeam(String definition, List<String> words, long activateAt) {
            this.definition = definition; this.words = words; this.activateAt = activateAt;
        }
    }

    private static final class Policy {
        final String display;
        final boolean blocks;
        final boolean entities;
        final boolean nonLiving;
        Policy(String display, boolean blocks, boolean entities, boolean nonLiving) {
            this.display = display; this.blocks = blocks; this.entities = entities; this.nonLiving = nonLiving;
        }
    }

    private static final class Power {
        final String id;
        final String display;
        final boolean blocks;
        final boolean entities;
        final boolean nonLiving;
        Power(String id, String display, boolean blocks, boolean entities, boolean nonLiving) {
            this.id = id; this.display = display; this.blocks = blocks; this.entities = entities;
            this.nonLiving = nonLiving;
        }
    }
}
