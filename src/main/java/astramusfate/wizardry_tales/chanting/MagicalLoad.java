package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.ChantWorker;
import astramusfate.wizardry_tales.data.ChantingPermissions;
import astramusfate.wizardry_tales.data.chanting.SpellParams;
import astramusfate.wizardry_tales.data.packets.PacketSyncMagicLoad;
import astramusfate.wizardry_tales.chanting.ChantTheme;
import astramusfate.wizardry_tales.entity.construct.EntityChantShieldVisual;
import astramusfate.wizardry_tales.entity.construct.sigils.chanting.EntityCircleAreaOnceCast;
import astramusfate.wizardry_tales.events.ExplosionRepairManager;
import astramusfate.wizardry_tales.events.ResurrectionManager;
import astramusfate.wizardry_tales.events.RacialMechanics;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.common.util.Constants;

import java.util.Locale;
import java.util.List;

/** Server-authoritative persistent magical strain and exertion. */
public final class MagicalLoad {
    private static final String DATA_KEY = "wizardry_tales_magical_load";
    private static final String STRAIN_KEY = "Strain";
    private static final String STRAIN_IMMUNITY_KEY = "StrainImmunity";
    private static final String LAST_STAGE_KEY = "LastStrainStage";
    private static final String HAS_CHANT_CAST_KEY = "HasSuccessfulChant";
    private static final String LAST_CHANT_CAST_TIME_KEY = "LastSuccessfulChantTimeMillis";
    private static final String LAST_STRAIN_ACTIVITY_TIME_KEY = "LastChantStrainActivityTimeMillis";
    private static final String EXERTION_MULTIPLIER_KEY = "MagicalExertionMultiplier";
    private static final String LAST_EXERTION_DECAY_TIME_KEY = "LastMagicalExertionDecayTimeMillis";
    private static final String AREA_EXERTION_MULTIPLIER_KEY = "wizardry_tales_area_exertion_multiplier";
    public static final String AREA_PREPAID_KEY = "wizardry_tales_area_load_prepaid";
    private static float clientStrain;

    public static final class Assessment {
        public final boolean allowed;
        public final double strainToAdd;
        public final String failure;
        public final double exertionMultiplier;
        public final boolean recordsChant;

        private Assessment(boolean allowed, double strainToAdd, String failure) {
            this(allowed, strainToAdd, failure, 1.0D, false);
        }

        private Assessment(boolean allowed, double strainToAdd, String failure,
                           double exertionMultiplier, boolean recordsChant) {
            this.allowed = allowed;
            this.strainToAdd = strainToAdd;
            this.failure = failure;
            this.exertionMultiplier = exertionMultiplier;
            this.recordsChant = recordsChant;
        }
    }

    /** Immutable per-block cost captured when a Restore operation is started. */
    public static final class RestoreStrainCost {
        public final boolean enabled;
        public final double actionCost;
        public final double blockCost;

        private RestoreStrainCost(boolean enabled, double actionCost, double blockCost) {
            this.enabled = enabled;
            this.actionCost = actionCost;
            this.blockCost = blockCost;
        }
    }

    private MagicalLoad() {}

    private static NBTTagCompound data(EntityPlayer player, boolean create) {
        if (player == null || player.world.isRemote) return new NBTTagCompound();
        NBTTagCompound entity = player.getEntityData();
        if (!entity.hasKey(EntityPlayer.PERSISTED_NBT_TAG, Constants.NBT.TAG_COMPOUND)) {
            if (!create) return new NBTTagCompound();
            entity.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        NBTTagCompound persisted = entity.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if (!persisted.hasKey(DATA_KEY, Constants.NBT.TAG_COMPOUND)) {
            if (!create) return new NBTTagCompound();
            persisted.setTag(DATA_KEY, new NBTTagCompound());
        }
        NBTTagCompound state = persisted.getCompoundTag(DATA_KEY);
        // Discard legacy, now-unused capacity and channel reservation data while preserving strain.
        state.removeTag("UnlimitedConcentration");
        state.removeTag("WandConcentrationReservation");
        state.removeTag("WandSustainedSpellActive");
        return state;
    }

    public static double getStrain(EntityPlayer player) {
        if (player == null) return 0.0D;
        if (player.world.isRemote) return clientStrain;
        if (isStrainImmune(player)) return 0.0D;
        return Math.max(0.0D, Math.min(maxStrain(), data(player, true).getDouble(STRAIN_KEY)));
    }

    public static double maxStrain() { return Math.max(1.0D, Tales.chanting.magicalStrainMaximum); }

    public static double getExertionMultiplier(EntityPlayer player) {
        if (player == null || player.world.isRemote || !strainSystemActive(player)) return 1.0D;
        return decayedExertionMultiplier(data(player, true), System.currentTimeMillis());
    }

    public static void updateClientStrain(float currentStrain) { clientStrain = currentStrain; }

    private static int getActiveChantEffectCount(EntityPlayer player) {
        if (player == null || player.world.isRemote) return 0;
        int count = 0;
        for (Entity entity : player.world.loadedEntityList) {
            if (entity instanceof EntityChantShieldVisual && !entity.isDead
                    && ((EntityChantShieldVisual) entity).getCaster() == player) count++;
        }
        return count;
    }

    public static boolean isStrainImmune(EntityPlayer player) {
        if (player == null) return false;
        NBTTagCompound state = data(player, false);
        return state.getBoolean(STRAIN_IMMUNITY_KEY)
                || (Tales.chanting.strainImmunityCreative && player.capabilities.isCreativeMode);
    }

    private static void clearStrainForDefaultImmunity(NBTTagCompound state) {
        if (state.getDouble(STRAIN_KEY) == 0.0D && !state.getBoolean(HAS_CHANT_CAST_KEY)
                && state.getDouble(EXERTION_MULTIPLIER_KEY) == 1.0D) return;
        state.setDouble(STRAIN_KEY, 0.0D);
        state.setDouble(EXERTION_MULTIPLIER_KEY, 1.0D);
        state.setInteger(LAST_STAGE_KEY, 0);
        state.setBoolean(HAS_CHANT_CAST_KEY, false);
        state.removeTag(LAST_CHANT_CAST_TIME_KEY);
        state.removeTag(LAST_EXERTION_DECAY_TIME_KEY);
        state.removeTag(LAST_STRAIN_ACTIVITY_TIME_KEY);
    }

    private static boolean strainSystemActive(EntityPlayer player) {
        return player != null && Tales.chanting.magicalStrainEnabled && !isStrainImmune(player);
    }

    private static double getNextExertionMultiplier(EntityPlayer player) {
        if (!strainSystemActive(player) || !Tales.chanting.magicalExertionEnabled) return 1.0D;
        NBTTagCompound state = data(player, true);
        long now = System.currentTimeMillis();
        double current = decayedExertionMultiplier(state, now);
        if (!state.getBoolean(HAS_CHANT_CAST_KEY)) return current;
        double secondsSinceLastCast = Math.max(0L, now - state.getLong(LAST_CHANT_CAST_TIME_KEY)) / 1000.0D;
        return MagicLoadMath.nextExertionMultiplier(current, secondsSinceLastCast,
                Tales.chanting.exertionRapidCastWindowSeconds, Tales.chanting.exertionRapidCastIncrease,
                Tales.chanting.exertionFastCastWindowSeconds, Tales.chanting.exertionFastCastIncrease,
                Tales.chanting.exertionModerateCastWindowSeconds, Tales.chanting.exertionModerateCastIncrease,
                Tales.chanting.magicalExertionMaximumMultiplier);
    }

    private static double decayedExertionMultiplier(NBTTagCompound state, long now) {
        double current = state.hasKey(EXERTION_MULTIPLIER_KEY)
                ? Math.max(1.0D, state.getDouble(EXERTION_MULTIPLIER_KEY)) : 1.0D;
        if (!Tales.chanting.magicalExertionEnabled || !state.getBoolean(HAS_CHANT_CAST_KEY)) return 1.0D;
        long delay = Math.max(0L, Tales.chanting.magicalExertionRecoveryDelaySeconds) * 1000L;
        long decayStart = state.getLong(LAST_CHANT_CAST_TIME_KEY) + delay;
        long lastDecay = state.hasKey(LAST_EXERTION_DECAY_TIME_KEY)
                ? Math.max(decayStart, state.getLong(LAST_EXERTION_DECAY_TIME_KEY)) : decayStart;
        long elapsed = Math.max(0L, now - lastDecay);
        long decaySteps = elapsed / 1000L;
        return MagicLoadMath.decayExertionMultiplier(current,
                decaySteps * Math.max(0.0D, Tales.chanting.magicalExertionDecayPerSecond));
    }

    private static void updateStoredExertionDecay(NBTTagCompound state, long now) {
        if (!Tales.chanting.magicalExertionEnabled || !state.getBoolean(HAS_CHANT_CAST_KEY)) {
            state.setDouble(EXERTION_MULTIPLIER_KEY, 1.0D);
            return;
        }
        long delay = Math.max(0L, Tales.chanting.magicalExertionRecoveryDelaySeconds) * 1000L;
        long decayStart = state.getLong(LAST_CHANT_CAST_TIME_KEY) + delay;
        long lastDecay = state.hasKey(LAST_EXERTION_DECAY_TIME_KEY)
                ? Math.max(decayStart, state.getLong(LAST_EXERTION_DECAY_TIME_KEY)) : decayStart;
        long decaySteps = Math.max(0L, now - lastDecay) / 1000L;
        state.setDouble(EXERTION_MULTIPLIER_KEY, MagicLoadMath.decayExertionMultiplier(
                state.getDouble(EXERTION_MULTIPLIER_KEY),
                decaySteps * Math.max(0.0D, Tales.chanting.magicalExertionDecayPerSecond)));
        if (!state.hasKey(LAST_EXERTION_DECAY_TIME_KEY) || decaySteps > 0L) {
            state.setLong(LAST_EXERTION_DECAY_TIME_KEY, lastDecay + decaySteps * 1000L);
        }
    }

    private static void recordSuccessfulChant(EntityPlayer player, double exertionMultiplier) {
        if (!strainSystemActive(player)) return;
        NBTTagCompound state = data(player, true);
        long now = System.currentTimeMillis();
        double maximum = Math.max(1.0D, Tales.chanting.magicalExertionMaximumMultiplier);
        state.setDouble(EXERTION_MULTIPLIER_KEY, Tales.chanting.magicalExertionEnabled
                ? Math.max(1.0D, Math.min(maximum, exertionMultiplier)) : 1.0D);
        state.setLong(LAST_CHANT_CAST_TIME_KEY, now);
        state.setLong(LAST_EXERTION_DECAY_TIME_KEY, now);
        state.setLong(LAST_STRAIN_ACTIVITY_TIME_KEY, now);
        state.setBoolean(HAS_CHANT_CAST_KEY, true);
    }

    private static double minimumStrainForPower(String power) {
        double configured = Math.max(0.0D, override(Tales.chanting.minimumStrainPowerCosts, power,
                Tales.chanting.minimumChantStrainPerCast));
        return MagicLoadMath.finalChantStrain(0.0D, 1.0D, 1.0D, 1.0D, configured);
    }

    private static double finalStrainCost(EntityPlayer player, String power, double units,
                                          SpellParams spell, double exertionMultiplier) {
        if (hasSecondVoiceStrainImmunity(player, spell)) return 0.0D;
        if (!strainSystemActive(player)) return 0.0D;
        double base = strainCost(power, units, strainMagnitude(power, spell, player));
        double racial = RacialMechanics.strainMultiplier(player, power);
        double specialization = Tales.chanting.skillTreeEnabled
                ? ChantSkillTree.getChantStrainMultiplier(player) : 1.0D;
        return MagicLoadMath.finalChantStrain(base, racial, specialization,
                Tales.chanting.magicalExertionEnabled ? exertionMultiplier : 1.0D,
                minimumStrainForPower(power));
    }

    public static boolean isRestoreStrainFull(EntityPlayer player) {
        return player != null && Tales.chanting.magicalStrainEnabled && !isStrainImmune(player)
                && getStrain(player) >= maxStrain();
    }

    public static RestoreStrainCost getRestoreStrainCost(EntityPlayer player, SpellParams spell) {
        if (spell != null && spell.conditionTriggered) return new RestoreStrainCost(false, 0.0D, 0.0D);
        if (hasSecondVoiceStrainImmunity(player, spell)) return new RestoreStrainCost(false, 0.0D, 0.0D);
        boolean enabled = strainSystemActive(player);
        if (!enabled) return new RestoreStrainCost(false, 0.0D, 0.0D);
        double exertion = spell != null && spell.focal instanceof EntityCircleAreaOnceCast
                && spell.focal.getEntityData().hasKey(AREA_EXERTION_MULTIPLIER_KEY)
                ? spell.focal.getEntityData().getDouble(AREA_EXERTION_MULTIPLIER_KEY)
                : getNextExertionMultiplier(player);
        double scale = strainMagnitude("restore", spell, player) * RacialMechanics.strainMultiplier(player, "restore");
        if (Tales.chanting.skillTreeEnabled) scale *= ChantSkillTree.getChantStrainMultiplier(player);
        if (Tales.chanting.magicalExertionEnabled) scale *= exertion;
        double action = Math.max(0.0D, Tales.chanting.chantStrainPerAction) * scale;
        double block = Math.max(0.0D, override(Tales.chanting.strainPowerCosts, "restore",
                Tales.chanting.chantStrainPerUnit)) * scale;
        double minimum = minimumStrainForPower("restore");
        action += Math.max(0.0D, minimum - action - block);
        return new RestoreStrainCost(true, action, block);
    }

    /** Caps a queued Restore batch at the blocks needed to fill the caster's remaining Strain. */
    public static int limitRestoreBlocks(EntityPlayer player, RestoreStrainCost cost,
                                         boolean actionCostPending, int requestedBlocks) {
        int requested = Math.max(0, requestedBlocks);
        if (requested == 0 || player == null || cost == null || !cost.enabled) return requested;
        double remaining = Math.max(0.0D, maxStrain() - getStrain(player));
        if (remaining <= 0.0D) return 0;
        double firstBlockCost = cost.blockCost + (actionCostPending ? cost.actionCost : 0.0D);
        if (firstBlockCost >= remaining) return 1;
        if (cost.blockCost <= 0.0D) return requested;
        long needed = 1L + (long) Math.ceil(Math.max(0.0D, remaining - firstBlockCost) / cost.blockCost);
        return (int) Math.min((long) requested, Math.max(1L, needed));
    }

    /** Adds Restore Strain only after a block was successfully restored. Returns true at the cap. */
    public static boolean recordRestoreBlock(EntityPlayer player, RestoreStrainCost cost,
                                             boolean actionCostPending) {
        if (player == null || player.world.isRemote || cost == null || !cost.enabled) return false;
        double amount = cost.blockCost + (actionCostPending ? cost.actionCost : 0.0D);
        if (amount > 0.0D) addStrain(player, amount);
        boolean full = getStrain(player) >= maxStrain();
        if (full && player instanceof EntityPlayerMP) sync((EntityPlayerMP) player);
        return full;
    }

    public static void setStrainImmunity(EntityPlayerMP player, boolean enabled) {
        if (player == null) return;
        NBTTagCompound state = data(player, true);
        state.setBoolean(STRAIN_IMMUNITY_KEY, enabled);
        if (enabled) {
            state.setDouble(STRAIN_KEY, 0.0D);
            state.setDouble(EXERTION_MULTIPLIER_KEY, 1.0D);
            state.setBoolean(HAS_CHANT_CAST_KEY, false);
            state.removeTag(LAST_CHANT_CAST_TIME_KEY);
            state.removeTag(LAST_EXERTION_DECAY_TIME_KEY);
            state.removeTag(LAST_STRAIN_ACTIVITY_TIME_KEY);
        }
        sync(player);
    }

    public static void setStrain(EntityPlayerMP player, double amount) {
        if (player == null) return;
        data(player, true).setDouble(STRAIN_KEY, Math.max(0.0D, Math.min(maxStrain(), amount)));
        sync(player);
    }

    public static boolean hasPlayerStrainImmunity(EntityPlayer player) {
        return isStrainImmune(player);
    }

    public static Assessment assessChant(EntityLivingBase caster, String power, SpellParams spell) {
        if (!(caster instanceof EntityPlayer) || spell == null) return allowed();
        EntityPlayer player = (EntityPlayer) caster;
        if (player.world.isRemote) return allowed();
        if (!RacialMechanics.canCastMagic(player)) return racialRejection(player);
        if (hasSecondVoiceStrainImmunity(player, spell)) return allowed();
        if (spell.conditionTriggered) return new Assessment(true, 0.0D, "");
        if (spell.focal instanceof EntityCircleAreaOnceCast
                && spell.focal.getEntityData().getBoolean(AREA_PREPAID_KEY)) return allowed();
        double exertionMultiplier = getNextExertionMultiplier(player);
        if ("restore".equalsIgnoreCase(power)) {
            if (isRestoreStrainFull(player)) {
                return new Assessment(false, 0.0D,
                        "Restore stopped because your magical strain is full.");
            }
            return new Assessment(true, 0.0D, "",
                    exertionMultiplier, strainSystemActive(player));
        }
        double units = isWorkPower(power) ? workloadUnits(player, power, spell) : 0.0D;
        if (isFrostBlockCast(power, spell) && units <= 0.0D) {
            return new Assessment(false, 0.0D, "No compatible block or liquid can be frozen here.");
        }
        return assess(player, power, units, spell, exertionMultiplier);
    }

    /** Small per-hit Beam strain; deliberately avoids charging the ordinary minimum-cast floor each pulse. */
    public static Assessment assessBeamApplication(EntityLivingBase caster, String power, SpellParams spell) {
        if (!(caster instanceof EntityPlayer) || spell == null || caster.world.isRemote) return allowed();
        EntityPlayer player = (EntityPlayer) caster;
        if (!RacialMechanics.canCastMagic(player)) return racialRejection(player);
        if (hasSecondVoiceStrainImmunity(player, spell)) return allowed();
        if (!strainSystemActive(player)) return allowed();
        if (getStrain(player) >= Tales.chanting.criticalStrainThreshold && isAdvancedPower(power)) {
            return new Assessment(false, 0.0D, "Critical magical exhaustion prevents advanced Chanting.");
        }
        double units = isWorkPower(power) ? workloadUnits(player, power, spell) : 0.0D;
        double base = strainCost(power, units, strainMagnitude(power, spell, player));
        double exertion = getExertionMultiplier(player);
        double racial = RacialMechanics.strainMultiplier(player, power);
        double specialization = Tales.chanting.skillTreeEnabled
                ? ChantSkillTree.getChantStrainMultiplier(player) : 1.0D;
        double amount = Math.max(0.000001D, base * racial * specialization * exertion
                * Math.max(0.0D, Tales.chanting.beamApplicationStrainMultiplier));
        return assessTotals(player, amount, exertion, false);
    }

    /** Per-second channel cost. It is also charged while the beam has no valid target. */
    public static Assessment assessBeamUpkeep(EntityPlayer player, String power, boolean secondVoice) {
        if (player == null || player.world.isRemote) return allowed();
        if (!RacialMechanics.canCastMagic(player)) return racialRejection(player);
        if (ChantingPermissions.secondVoiceIgnoreStrain(player) && secondVoice
                && ChantingPermissions.canUseSecondVoice(player)) return allowed();
        if (!strainSystemActive(player)) return allowed();
        if (getStrain(player) >= maxStrain()) {
            return new Assessment(false, 0.0D, "Your magical strain is too high to maintain the beam.");
        }
        double exertion = getExertionMultiplier(player);
        double amount = Math.max(0.000001D, Tales.chanting.beamStrainPerSecond / 20.0D
                * RacialMechanics.strainMultiplier(player, power)
                * (Tales.chanting.skillTreeEnabled ? ChantSkillTree.getChantStrainMultiplier(player) : 1.0D)
                * exertion);
        return assessTotals(player, amount, exertion, false);
    }

    /** One bounded upkeep pulse for sustained Chanting powers such as magical flight. */
    public static Assessment assessSustainedUpkeep(EntityPlayer player, String power,
                                                   double baseStrain, boolean secondVoice) {
        if (player == null || player.world.isRemote) return allowed();
        if (!RacialMechanics.canCastMagic(player)) return racialRejection(player);
        if (ChantingPermissions.secondVoiceIgnoreStrain(player) && secondVoice
                && ChantingPermissions.canUseSecondVoice(player)) return allowed();
        if (!strainSystemActive(player)) return allowed();
        if (getStrain(player) >= Tales.chanting.criticalStrainThreshold && isAdvancedPower(power)) {
            return new Assessment(false, 0.0D,
                    "Critical magical exhaustion prevents you from sustaining this Chanting power.");
        }
        double exertion = getExertionMultiplier(player);
        double amount = Math.max(0.0D, baseStrain)
                * RacialMechanics.strainMultiplier(player, power)
                * (Tales.chanting.skillTreeEnabled ? ChantSkillTree.getChantStrainMultiplier(player) : 1.0D)
                * exertion;
        return assessTotals(player, amount, exertion, false);
    }

    /** Preflights an area as one indivisible cast using only its eligible targets. */
    public static Assessment assessArea(EntityLivingBase caster, java.util.List<String> words,
                                       SpellParams spell, int eligibleTargets) {
        if (!(caster instanceof EntityPlayer) || spell == null || spell.world.isRemote) return allowed();
        EntityPlayer player = (EntityPlayer) caster;
        if (!RacialMechanics.canCastMagic(player)) return racialRejection(player);
        if (hasSecondVoiceStrainImmunity(player, spell)) return allowed();
        if (spell.conditionTriggered) return new Assessment(true, 0.0D, "");
        double strain = 0.0D;
        double exertionMultiplier = getNextExertionMultiplier(player);
        java.util.HashSet<String> seen = new java.util.HashSet<>();
        if (words != null) {
            for (String raw : words) {
                if (raw == null) continue;
                String power = raw.toLowerCase(Locale.ROOT);
                if (!isWorkPower(power) || !seen.add(power)) continue;
                if ("restore".equals(power)) {
                    if (isRestoreStrainFull(player)) {
                        return new Assessment(false, 0.0D,
                                "Restore stopped because your magical strain is full.");
                    }
                    // Restore accrues Strain only as eligible blocks are actually restored.
                    continue;
                }
                if (strainSystemActive(player)
                        && getStrain(player) >= Tales.chanting.criticalStrainThreshold && isAdvancedPower(power)) {
                    return new Assessment(false, 0.0D,
                            "Critical magical exhaustion prevents advanced Chanting.");
                }
                double units = isEntityPower(power) && !isFrostBlockCast(power, spell)
                        ? eligibleTargets : workloadUnits(player, power, spell);
                if (isFrostBlockCast(power, spell) && units <= 0.0D) {
                    return new Assessment(false, 0.0D, "No compatible block or liquid can be frozen here.");
                }
                strain += finalStrainCost(player, power, units, spell, exertionMultiplier);
            }
        }
        return assessTotals(player, strain, exertionMultiplier, strainSystemActive(player));
    }

    private static Assessment assess(EntityPlayer player, String power, double units, SpellParams spell,
                                     double exertionMultiplier) {
        if (!RacialMechanics.canCastMagic(player)) return racialRejection(player);
        if (strainSystemActive(player)
                && getStrain(player) >= Tales.chanting.criticalStrainThreshold && isAdvancedPower(power)) {
            return new Assessment(false, 0.0D,
                    "Critical magical exhaustion prevents advanced Chanting.");
        }
        double strainAdded = finalStrainCost(player, power, units, spell, exertionMultiplier);
        return assessTotals(player, strainAdded, exertionMultiplier, strainSystemActive(player));
    }

    private static Assessment assessTotals(EntityPlayer player, double strainAdded,
                                           double exertionMultiplier, boolean recordsChant) {
        if (strainSystemActive(player)) {
            double current = getStrain(player);
            if (!MagicLoadMath.fitsStrain(current, strainAdded, maxStrain())) {
                return new Assessment(false, 0.0D,
                        "Your magical strain is too high to cast this spell.");
            }
        }
        return new Assessment(true, strainAdded, "", exertionMultiplier, recordsChant);
    }

    private static Assessment allowed() { return new Assessment(true, 0.0D, ""); }

    private static boolean hasSecondVoiceStrainImmunity(EntityPlayer player, SpellParams spell) {
        return ChantingPermissions.secondVoiceIgnoreStrain(player) && spell != null && spell.secondVoice
                && ChantingPermissions.canUseSecondVoice(player);
    }

    private static Assessment racialRejection(EntityPlayer player) {
        return new Assessment(false, 0.0D,
                "You cannot cast magic while transformed into Werewolf form.");
    }

    public static void commit(EntityLivingBase caster, Assessment assessment) {
        if (!(caster instanceof EntityPlayer) || assessment == null || !assessment.allowed || caster.world.isRemote) return;
        EntityPlayer player = (EntityPlayer) caster;
        if (assessment.strainToAdd > 0.0D) addStrain(player, assessment.strainToAdd);
        if (assessment.recordsChant) recordSuccessfulChant(player, assessment.exertionMultiplier);
        RacialMechanics.successfulMagicalCast(player);
    }

    /** Adds ongoing strain for an already-started sustained cast without treating each upkeep tick as a new cast. */
    public static void commitSustained(EntityLivingBase caster, Assessment assessment) {
        if (!(caster instanceof EntityPlayer) || assessment == null || !assessment.allowed || caster.world.isRemote) return;
        EntityPlayer player = (EntityPlayer) caster;
        if (assessment.strainToAdd > 0.0D) addStrain(player, assessment.strainToAdd);
    }

    public static void reject(EntityLivingBase caster, Assessment assessment) {
        if (caster instanceof EntityPlayer && assessment != null && !assessment.allowed && !caster.world.isRemote) {
            NBTTagCompound state = data((EntityPlayer) caster, true);
            long now = caster.world.getTotalWorldTime();
            String previous = state.getString("LastMagicalLoadWarning");
            long previousAt = state.getLong("LastMagicalLoadWarningAt");
            if (!assessment.failure.equals(previous) || now - previousAt >= 40L) {
                caster.sendMessage(new TextComponentString(assessment.failure));
                state.setString("LastMagicalLoadWarning", assessment.failure);
                state.setLong("LastMagicalLoadWarningAt", now);
            }
        }
    }

    public static void commitArea(EntityLivingBase caster, Assessment assessment, EntityCircleAreaOnceCast area) {
        commit(caster, assessment);
        if (area != null) {
            area.getEntityData().setBoolean(AREA_PREPAID_KEY, true);
            area.getEntityData().setDouble(AREA_EXERTION_MULTIPLIER_KEY,
                    assessment == null ? 1.0D : assessment.exertionMultiplier);
        }
    }

    private static double workloadUnits(EntityPlayer player, String power, SpellParams spell) {
        if ("telepathy".equals(power)) return astramusfate.wizardry_tales.chanting.telepathy.TelepathyService.informationUnits(spell);
        if ("telekinesis".equals(power)) return astramusfate.wizardry_tales.chanting.telekinesis.TelekinesisManager.getWorkload(spell);
        if ("freeze".equals(power) && spell.castingTargeting == 1) {
            return FrostCoatingManager.countEligibleFreezeTargets(spell);
        }
        if ("sense".equals(power)) return ChantAdvancedPower.countSenseTargets(player, spell);
        if ("resurrect".equals(power) || "ressurect".equals(power) || "revive".equals(power)) {
            return ResurrectionManager.countEligibleResurrections(player, spell);
        }
        if ("repair".equals(power)) return countRepairableStacks(player, spell);
        if (spell.targetedBlocks != null) return Math.max(0, spell.targetedBlocks.size());
        if (spell.targets != null && !spell.targets.isEmpty()) {
            int eligible = 0;
            for (Entity target : spell.targets) {
                if (target != null && spell.filter.test(target) && spell.condition.test(target)) eligible++;
            }
            return eligible;
        }
        if (spell.castingTargeting == 2 && spell.target instanceof EntityLivingBase) {
            return spell.filter.test(spell.target) && spell.condition.test(spell.target) ? 1.0D : 0.0D;
        }
        if (isBlockPower(power)) {
            if (spell.castingTargeting == 1 && spell.ray == null) return 0;
            return 1.0D;
        }
        Entity target = spell.target;
        return target == null || spell.filter.test(target) && spell.condition.test(target) ? 1.0D : 0.0D;
    }

    private static boolean isFrostBlockCast(String power, SpellParams spell) {
        return "freeze".equalsIgnoreCase(power) && spell != null && spell.castingTargeting == 1;
    }

    private static double countRepairableStacks(EntityPlayer caster, SpellParams spell) {
        EntityLivingBase target = spell.target instanceof EntityLivingBase
                ? (EntityLivingBase) spell.target : caster;
        double count = 0.0D;
        if (target instanceof EntityPlayer && ChantTheme.useSecondVoiceEnhancements(caster, spell)) {
            EntityPlayer player = (EntityPlayer) target;
            for (ItemStack stack : player.inventory.mainInventory) if (isDamaged(stack)) count++;
            for (ItemStack stack : player.inventory.armorInventory) if (isDamaged(stack)) count++;
            for (ItemStack stack : player.inventory.offHandInventory) if (isDamaged(stack)) count++;
            return count;
        }
        if (isDamaged(target.getHeldItemMainhand())) count++;
        for (ItemStack stack : target.getArmorInventoryList()) if (isDamaged(stack)) count++;
        return count;
    }

    private static boolean isDamaged(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.isItemDamaged();
    }

    private static boolean isWorkPower(String power) {
        return ChantPower.POWERS.contains(power) || ChantingCodex.findPowerFeature(power) != null
                || isLegacyWorkPower(power);
    }

    private static boolean isAdvancedPower(String power) {
        return "restore".equals(power) || "resurrect".equals(power) || "ressurect".equals(power)
                || "revive".equals(power) || "fortify".equals(power) || "shield".equals(power)
                || "reflect".equals(power) || "teleport".equals(power) || "change_dimension".equals(power)
                || "disarm".equals(power) || "create".equals(power) || "replica".equals(power)
                || "summon".equals(power) || "transform".equals(power) || "telekinesis".equals(power)
                || "stasis".equals(power) || "fly".equals(power) || "sleep".equals(power)
                || "barricade".equals(power) || "locate".equals(power) || "blend".equals(power);
    }

    private static boolean isLegacyWorkPower(String power) {
        switch (power) {
            case "heal": case "attack": case "apply": case "teleport": case "change": case "dimension":
            case "create": case "summon": case "replica": case "remove": case "undo": case "gravity":
            case "move": case "place": case "ignite": case "grow": case "harvest": case "restore":
                return true;
            default: return false;
        }
    }

    private static boolean isEntityPower(String power) {
        switch (power) {
            case "heal": case "attack": case "apply": case "thunder": case "knockback": case "mute":
            case "shrink": case "growth": case "disguise": case "enchant": case "resurrect": case "ressurect":
            case "revive": case "disarm": case "transform": case "teleport": case "summon": case "replica":
            case "rust": case "saturate": case "satiate": case "accelerate": case "pull": case "locate": case "grow":
            case "sleep": case "repair": case "shield": case "reflect": case "ignite": case "explode":
            case "freeze": case "color": case "colour": case "move": case "telepathy": case "telekinesis": case "fly": case "blend":
            case "stasis":
                return true;
            default: return false;
        }
    }

    private static boolean isBlockPower(String power) {
        switch (power) {
            case "restore": case "fortify": case "break": case "place": case "create": case "grow":
            case "harvest": case "light": case "illuminate": case "extinguish": case "barricade": case "spill":
            case "color": case "sense": case "ignite": case "freeze": case "vaporize": case "remove": case "move":
            case "telepathy": case "telekinesis":
                return true;
            default: return false;
        }
    }

    private static double strainCost(String power, double units, double magnitude) {
        double perUnit = Math.max(0.0D, override(Tales.chanting.strainPowerCosts, power,
                Tales.chanting.chantStrainPerUnit));
        return MagicLoadMath.strainCost(Tales.chanting.chantStrainPerAction, perUnit, units, magnitude);
    }

    private static double parameterMagnitude(String power, SpellParams spell, EntityPlayer player) {
        if (spell == null) return 1.0D;
        double potency = "freeze".equals(power)
                ? FrostCoatingManager.resolvePotency(spell, player)
                : Math.max(1.0D, spell.potency.num());
        double multiplier = 1.0D + Math.max(0.0D, potency - 1.0D)
                * Math.max(0.0D, Tales.chanting.strainPotencyScaling);
        if ("barricade".equals(power) || "light".equals(power) || "illuminate".equals(power)
                || "shield".equals(power) || "reflect".equals(power)) {
            multiplier *= 1.0D + Math.max(0.0D, spell.size.num() - 2.0D)
                    * Math.max(0.0D, Tales.chanting.strainSizeScaling);
        }
        if ("apply".equals(power) || "enchant".equals(power) || "mute".equals(power)
                || "transform".equals(power) || "freeze".equals(power) || "stasis".equals(power)
                || "sleep".equals(power) || "shield".equals(power) || "reflect".equals(power)
                || "barricade".equals(power) || "locate".equals(power)) {
            multiplier *= 1.0D + Math.max(0.0D, spell.duration.num() - 10.0D)
                    * Math.max(0.0D, Tales.chanting.strainDurationScaling);
        }
        if ("summon".equals(power)) {
            multiplier *= 1.0D + Math.max(0.0D, spell.health.num() - 20.0D)
                    * Math.max(0.0D, Tales.chanting.strainSummonHealthScaling)
                    + Math.max(0.0D, spell.lifetime.num() - 60.0D)
                    * Math.max(0.0D, Tales.chanting.strainSummonLifetimeScaling);
        }
        if ("teleport".equals(power) || "locate".equals(power) || "sense".equals(power)
                || "barricade".equals(power)) {
            multiplier *= 1.0D + Math.max(0.0D, spell.range.num() - 12.0D)
                    * Math.max(0.0D, Tales.chanting.strainRangeScaling);
        }
        if ("telepathy".equals(power) || "telekinesis".equals(power)) {
            multiplier *= 1.0D + Math.max(0.0D, spell.range.num() - 12.0D)
                    * Math.max(0.0D, Tales.chanting.strainRangeScaling);
        }
        if ("telekinesis".equals(power)) {
            multiplier *= 1.0D + Math.max(0.0D, spell.duration.num() - 5.0D)
                    * Math.max(0.0D, Tales.chanting.strainDurationScaling);
        }
        if ("fly".equals(power)) {
            multiplier *= 1.0D + Math.max(0.0D, spell.duration.num() - 5.0D)
                    * Math.max(0.0D, Tales.chanting.strainDurationScaling);
        }
        return Math.max(1.0D, multiplier);
    }

    private static double strainMagnitude(String power, SpellParams spell, EntityPlayer player) {
        double parameterMagnitude = parameterMagnitude(power, spell, player);
        double value = 1.0D + Math.max(0.0D, parameterMagnitude - 1.0D)
                * Math.max(0.0D, Tales.chanting.strainParameterMagnitudeScaling);
        String shape = spell == null || spell.shape == null ? "" : spell.shape.val();
        return value * Math.max(0.0D, override(Tales.chanting.strainShapeMultipliers, shape, 1.0D));
    }

    private static double override(String[] entries, String key, double fallback) {
        if (entries == null) return fallback;
        for (String entry : entries) {
            if (entry == null) continue;
            String[] pair = entry.split("=", 2);
            if (pair.length != 2 || !key.equalsIgnoreCase(pair[0].trim())) continue;
            try { return Double.parseDouble(pair[1].trim()); }
            catch (NumberFormatException ignored) { return fallback; }
        }
        return fallback;
    }

    private static String fmt(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    public static String getCodexStrainInfo(ChantingCodex.Feature feature) {
        if (feature == null || feature.category != ChantingCodex.Category.POWERS) {
            return "Generated by the contained power; autonomous activations are checked when they execute.";
        }
        if (!Tales.chanting.magicalStrainEnabled) return "Magical Strain is disabled by server configuration.";
        String power = feature.id.substring(feature.id.indexOf('.') + 1);
        if ("telekinesis".equals(power)) {
            return fmt(Tales.chanting.chantStrainPerAction) + " to establish control + "
                    + fmt(Tales.chanting.chantStrainPerUnit) + " per workload unit per sustained strain check. "
                    + "Scales with target workload, range, duration, specialization, race and exertion; holding still still exerts control.";
        }
        if ("fly".equals(power)) {
            return "Activation costs " + fmt(Tales.chanting.flyActivationManaCost)
                    + " mana and the normal cast Strain. Sustained flight adds "
                    + fmt(Tales.chanting.flyStrainPerSecond) + " Strain per second at full speed; hovering uses "
                    + fmt(Tales.chanting.flyHoverStrainMultiplier) + " of that amount. Workload scales up "
                    + "by movement speed, race, specialization and exertion. Flight ends if the next upkeep "
                    + "would exceed your permitted Strain.";
        }
        if ("freeze".equals(power)) {
            return fmt(Tales.chanting.chantStrainPerAction) + " per cast + "
                    + fmt(Math.max(0.0D, override(Tales.chanting.strainPowerCosts, power,
                    Tales.chanting.chantStrainPerUnit))) + " per eligible target, scaled by potency and duration. "
                    + "Block coatings count only supported, permitted blocks; minimum per cast: " + fmt(minimumStrainForPower(power))
                    + ". Fortified blocks retain their mining protection.";
        }
        if ("telepathy".equals(power)) {
            return fmt(Tales.chanting.chantStrainPerAction) + " per inspection + "
                    + fmt(Tales.chanting.chantStrainPerUnit) + " per information-workload unit. "
                    + "The workload increases with attributes, effects, equipment and supported block capabilities; minimum "
                    + fmt(minimumStrainForPower(power)) + ". Rapid inspections share the global exertion multiplier.";
        }
        if ("restore".equals(power)) {
            double perBlock = Math.max(0.0D, override(Tales.chanting.strainPowerCosts, power,
                    Tales.chanting.chantStrainPerUnit));
            return "Accrues per successfully restored block (" + fmt(perBlock)
                    + " per block, plus the action cost once); minimum per cast: "
                    + fmt(minimumStrainForPower(power)) + ". Rapid casts increase the shared exertion multiplier.";
        }
        if (!isWorkPower(power)) {
            return fmt(Tales.chanting.chantStrainPerAction) + " per action; no workload-unit scaling is registered. "
                    + getCodexLoadScaling(power) + " Minimum: " + fmt(minimumStrainForPower(power))
                    + "; rapid casts increase the shared exertion multiplier.";
        }
        double perUnit = Math.max(0.0D, override(Tales.chanting.strainPowerCosts, power,
                Tales.chanting.chantStrainPerUnit));
        return fmt(Tales.chanting.chantStrainPerAction) + " per action + " + fmt(perUnit)
                + " per workload unit; the result is multiplied by parameter and shape factors. "
                + getCodexLoadScaling(power) + " Minimum: " + fmt(minimumStrainForPower(power))
                + "; Chanting mastery modifies the result and rapid casts increase the shared exertion multiplier.";
    }

    private static String getCodexLoadScaling(String power) {
        List<String> factors = new java.util.ArrayList<>();
        factors.add("potency");
        if ("barricade".equals(power) || "light".equals(power) || "illuminate".equals(power)
                || "shield".equals(power) || "reflect".equals(power)) factors.add("size");
        if ("apply".equals(power) || "enchant".equals(power) || "mute".equals(power) || "fly".equals(power)
                || "transform".equals(power) || "freeze".equals(power) || "stasis".equals(power)
                || "sleep".equals(power) || "shield".equals(power) || "reflect".equals(power)
                || "barricade".equals(power) || "locate".equals(power)) factors.add("duration");
        if ("summon".equals(power)) factors.add("summon health and lifetime");
        if ("teleport".equals(power) || "locate".equals(power) || "sense".equals(power)
                || "barricade".equals(power)) factors.add("range");
        return "Scales with " + String.join(", ", factors) + ".";
    }

    public static String getCodexSupportedShapes(ChantingCodex.Feature feature) {
        if (feature == null) return "See the Shapes section.";
        if (feature.category != ChantingCodex.Category.POWERS) return "See the Shapes section for this shape's behavior.";
        String power = feature.id.substring(feature.id.indexOf('.') + 1);
        if ("freeze".equals(power)) return "entity and area for creatures; block and zone for liquids or solid frost coatings. Block zones count eligible, permitted targets up to the configured per-cast limit.";
        if ("stasis".equals(power)) return "entity and area; all non-player entities, including items, boats, and projectiles.";
        if ("fly".equals(power)) return "me or entity; only players receive the controlled flight effect.";
        if ("telepathy".equals(power)) return "entity and block, each selected by direct line-of-sight ray trace.";
        if ("telekinesis".equals(power)) return "entity or block. TileEntities and protected or unbreakable blocks are rejected.";
        List<String> targets = new java.util.ArrayList<>();
        if (isEntityPower(power)) targets.add("entity target family (entity, me, area when compatible)");
        if (isBlockPower(power)) targets.add("block target family (block, zone when compatible)");
        if (targets.isEmpty()) targets.add("self or the default target");
        String exampleShape = "";
        String[] parts = feature.example.toLowerCase(Locale.ROOT).split(",\\s*");
        for (int i = 0; i + 1 < parts.length; i++) {
            if ("shape".equals(parts[i].trim())) { exampleShape = parts[i + 1].trim(); break; }
        }
        String result = String.join("; ", targets)
                + ". Projectile delivery and autonomous shapes work only with compatible targets.";
        return exampleShape.isEmpty() ? result : "Example uses " + exampleShape + ". " + result;
    }

    public static String getCodexControlInfo(ChantingCodex.Feature feature) {
        if (feature == null || feature.category != ChantingCodex.Category.POWERS) {
            return "Varies by the power and the shape that contains it.";
        }
        String power = feature.id.substring(feature.id.indexOf('.') + 1);
        if ("freeze".equals(power)) return "Instantaneous application. Solid-block frost remains until its duration expires; entity freezing and liquid conversion keep their existing behavior.";
        if ("telekinesis".equals(power)) return "Sustained control until duration expiry, release, suppression, range loss, death, disconnect or exhaustion.";
        if ("stasis".equals(power)) return "Sustained movement suppression until the chosen duration expires; players are excluded.";
        if ("telepathy".equals(power)) return "Instantaneous snapshot; the target is not continuously tracked.";
        if ("shield".equals(power) || "reflect".equals(power)) {
            return "Sustained field; remains active until its duration expires or it is replaced.";
        }
        if ("restore".equals(power)) {
            return "Queued operation; restores blocks until Magical Strain is full or the operation ends.";
        }
        return "Instantaneous by default; arrays, sigils, and inscriptions activate autonomously after setup.";
    }

    private static void addStrain(EntityPlayer player, double amount) {
        NBTTagCompound state = data(player, true);
        double updated = MagicLoadMath.nextStrain(state.getDouble(STRAIN_KEY), amount, maxStrain());
        state.setDouble(STRAIN_KEY, updated);
        state.setLong(LAST_STRAIN_ACTIVITY_TIME_KEY, System.currentTimeMillis());
    }

    public static double getChantManaMultiplier(EntityPlayer player) {
        if (ChantWorker.isSecondVoiceCastActive(player)
                && (ChantWorker.isSecondVoiceManaActive(player)
                || ChantingPermissions.secondVoiceIgnoreStrain(player))) return 1.0D;
        if (!Tales.chanting.magicalStrainEnabled || player == null || isStrainImmune(player)) return 1.0D;
        return getStrain(player) >= Tales.chanting.strainCostThreshold
                ? Math.max(1.0D, Tales.chanting.strainManaMultiplier) : 1.0D;
    }

    /** Called once per second by the server tick handler; persisted strain survives logout and restarts. */
    public static void tick(EntityPlayerMP player) {
        if (player == null || player.world.isRemote) return;
        NBTTagCompound state = data(player, true);
        if (!strainSystemActive(player)) {
            if (state.getDouble(STRAIN_KEY) != 0.0D) state.setDouble(STRAIN_KEY, 0.0D);
            state.setDouble(EXERTION_MULTIPLIER_KEY, 1.0D);
            state.setBoolean(HAS_CHANT_CAST_KEY, false);
        } else {
            long now = System.currentTimeMillis();
            int activeChantEffects = getActiveChantEffectCount(player);
            long recoveryDelayMillis = Math.max(0L, Tales.chanting.strainRecoveryDelaySeconds) * 1000L;
            if (state.getDouble(STRAIN_KEY) > 0.0D && !state.hasKey(LAST_STRAIN_ACTIVITY_TIME_KEY)) {
                // Migrate old saved strain with a fresh delay instead of clearing or immediately recovering it.
                state.setLong(LAST_STRAIN_ACTIVITY_TIME_KEY, now);
            }
            boolean sustaining = activeChantEffects > 0;
            long lastActivity = state.hasKey(LAST_STRAIN_ACTIVITY_TIME_KEY)
                    ? state.getLong(LAST_STRAIN_ACTIVITY_TIME_KEY) : now;
            double recovery = MagicLoadMath.passiveStrainRecovery(
                    Tales.chanting.strainRecoveryPerSecond, 1.0D, now, lastActivity,
                    recoveryDelayMillis, player.isPlayerSleeping(),
                    Tales.chanting.strainRestRecoveryMultiplier, sustaining);
            double value = MagicLoadMath.recoverStrain(state.getDouble(STRAIN_KEY), recovery);
            double sustained = 0.0D;
            if (activeChantEffects > 0) {
                double chantSustained = Math.max(0.0D, Tales.chanting.sustainedStrainPerSecond)
                        * activeChantEffects;
                if (Tales.chanting.skillTreeEnabled) chantSustained *= ChantSkillTree.getChantStrainMultiplier(player);
                sustained += chantSustained;
            }
            if (sustained > 0.0D) {
                state.setLong(LAST_STRAIN_ACTIVITY_TIME_KEY, now);
            }
            value = Math.min(maxStrain(), value + sustained);
            state.setDouble(STRAIN_KEY, value);

            updateStoredExertionDecay(state, now);
            int stage = getStage(value);
            if (Tales.chanting.severeStrainDebuffs && value >= Tales.chanting.severeStrainThreshold
                    && player.ticksExisted % 100 == 0) {
                player.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 120, 0, true, false));
                player.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 120, 0, true, false));
            }
            if (stage != state.getInteger(LAST_STAGE_KEY)) {
                state.setInteger(LAST_STAGE_KEY, stage);
                if (stage > 0) player.sendMessage(new TextComponentString("Magical strain: " + stageName(stage)
                        + " (" + fmt(value) + "/" + fmt(maxStrain()) + ")."));
            }
        }
        if (player.ticksExisted % 20 == 0) sync(player);
    }

    public static int getStage(double strain) {
        double percent = strain / maxStrain() * 100.0D;
        if (percent >= 100.0D) return 5;
        if (percent >= Tales.chanting.criticalStrainThreshold) return 4;
        if (percent >= Tales.chanting.severeStrainThreshold) return 3;
        if (percent >= Tales.chanting.fatigueStrainThreshold) return 2;
        if (percent >= Tales.chanting.mildStrainThreshold) return 1;
        return 0;
    }

    private static String stageName(int stage) {
        switch (stage) {
            case 1: return "mild fatigue";
            case 2: return "magical fatigue";
            case 3: return "severe fatigue";
            case 4: return "critical exhaustion";
            case 5: return "exhausted";
            default: return "stable";
        }
    }

    public static void sync(EntityPlayerMP player) {
        if (player == null) return;
        PacketMagic.net.sendTo(new PacketSyncMagicLoad(
                (float) getStrain(player), (float) maxStrain(), getStage(getStrain(player))), player);
    }

    public static void copyOnDeath(EntityPlayer original, EntityPlayer replacement) {
        if (original == null || replacement == null) return;
        NBTTagCompound oldEntity = original.getEntityData();
        if (!oldEntity.hasKey(EntityPlayer.PERSISTED_NBT_TAG, Constants.NBT.TAG_COMPOUND)) return;
        NBTTagCompound oldPersisted = oldEntity.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if (!oldPersisted.hasKey(DATA_KEY, Constants.NBT.TAG_COMPOUND)) return;
        NBTTagCompound newEntity = replacement.getEntityData();
        if (!newEntity.hasKey(EntityPlayer.PERSISTED_NBT_TAG, Constants.NBT.TAG_COMPOUND)) {
            newEntity.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        NBTTagCompound copied = oldPersisted.getCompoundTag(DATA_KEY).copy();
        newEntity.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG).setTag(DATA_KEY, copied);
    }
}
