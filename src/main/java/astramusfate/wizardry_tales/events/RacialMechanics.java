package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.api.wizardry.Race;
import astramusfate.wizardry_tales.api.wizardry.RacialData;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.cap.ISoul;
import astramusfate.wizardry_tales.data.cap.Mana;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketDisguise;
import astramusfate.wizardry_tales.data.packets.PacketTransform;
import astramusfate.wizardry_tales.entity.construct.EntityMagic;
import astramusfate.wizardry_tales.registry.TalesEffects;
import astramusfate.wizardry_tales.spells.list.Charm;
import astramusfate.wizardry_tales.suppression.AntiMagicFieldRegistry;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.event.SpellCastEvent;
import electroblob.wizardry.util.SpellModifiers;
import electroblob.wizardry.item.ItemWizardArmour;
import electroblob.wizardry.registry.WizardryPotions;
import electroblob.wizardry.registry.WizardryItems;
import electroblob.wizardry.util.EntityUtils;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemShield;
import net.minecraft.network.play.server.SPacketParticles;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.world.GetCollisionBoxesEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

/** Central server-side implementation of racial state, abilities and magical modifiers. */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public final class RacialMechanics {
    private static final String WINGS = "WingsExtended";
    private static final String BEAST = "BeastForm";
    private static final String VAMPIRE = "VampireState";
    private static final String BREATH = "DragonBreath";
    private static final String PHASE = "PhaseTicks";
    private static final String PHASE_MOVEMENT_SAVED = "ShadowPhaseMovementSaved";
    private static final String PHASE_ORIGINAL_NO_CLIP = "ShadowPhaseOriginalNoClip";
    private static final String PHASE_ORIGINAL_ALLOW_FLYING = "ShadowPhaseOriginalAllowFlying";
    private static final String PHASE_ORIGINAL_FLYING = "ShadowPhaseOriginalFlying";
    private static final String PHASE_STARTED_WITH_POTION = "ShadowPhaseStartedWithPotion";
    private static final String PHASE_COOLDOWN_UNTIL = "ShadowPhaseCooldownUntil";
    private static final String SHADOW_DARK_INVISIBILITY = "ShadowDarkInvisibility";
    private static final String FLAME = "LivingFlame";
    private static final String ROOTED = "Rooted";
    private static final String FROST_AURA = "FrostAura";
    private static final String FAMILIAR_UNTIL = "WizardryTalesFamiliarUntil";
    private static final String FAMILIAR_MASTER = "WizardryTalesFamiliarMaster";
    private static final String RACIAL_MANA_FACTOR = "RacialManaFactor";
    private static final String RACIAL_MANA_BASE = "RacialManaBase";

    private RacialMechanics() {}

    public static double strainMultiplier(EntityPlayer player, String power) {
        if (player == null || !Tales.races.isRaceEnabled(Race.get(player))) return 1.0D;
        String race = Race.get(player);
        String key = race;
        double fallback = 1.0D;
        if (Race.dragonborn.equals(race)) fallback = 1.20D;
        else if (Race.vampire.equals(race) && !player.world.isDaytime()) { key = "vampire.night"; fallback = 0.85D; }
        else if (Race.succubus.equals(race)) fallback = 1.0D;
        else if (Race.werewolf.equals(race) && !RacialData.getFlag(player, BEAST)) { key = "werewolf.human"; fallback = 1.50D; }
        else if (Race.angel.equals(race)) fallback = 0.80D;
        else if (Race.lich.equals(race)) fallback = 0.65D;
        else if (Race.forest_fairy.equals(race) && isNaturePower(power)) { key = "forest_fairy.nature"; fallback = 0.70D; }
        else if (Race.shadow.equals(race)) fallback = 0.90D;
        else if (Race.infernal.equals(race) && isFirePower(power)) { key = "infernal.fire"; fallback = 0.60D; }
        else if (Race.tideborn.equals(race) && player.isInWater()) { key = "tideborn.underwater"; fallback = 0.65D; }
        else if (Race.stoneborn.equals(race)) fallback = 1.25D;
        else if (Race.aetherborn.equals(race)) fallback = 0.65D;
        else if (Race.sylvan.equals(race) && isNaturePower(power)) { key = "sylvan.nature"; fallback = 0.60D; }
        else if (Race.voidborn.equals(race) && isSpatialPower(power)) { key = "voidborn.spatial"; fallback = 0.70D; }
        else if (Race.crystallian.equals(race)) fallback = 0.85D;
        else if (Race.zephyr.equals(race) && isMovementPower(power)) { key = "zephyr.movement"; fallback = 0.65D; }
        else if (Race.changeling.equals(race) && isTransformationPower(power)) { key = "changeling.transformation"; fallback = 0.60D; }
        else if (Race.frostborn.equals(race) && isIcePower(power)) { key = "frostborn.ice"; fallback = 0.60D; }
        return Tales.races.configuredMultiplier(Tales.races.magicalStrainMultipliers, key, fallback);
    }

    public static double spellPotencyMultiplier(EntityPlayer player, Element element) {
        if (player == null || !Tales.races.isRaceEnabled(Race.get(player))) return 1.0D;
        String race = Race.get(player);
        if (Race.dragonborn.equals(race)) return Math.max(1.0D, Tales.races.dragonbornMagicMultiplier);
        if (Race.succubus.equals(race)) return element == Element.NECROMANCY
                ? Math.max(0.0D, Tales.races.succubusNecromancyPotencyMultiplier)
                : Math.max(0.0D, Tales.races.succubusOtherElementPotencyMultiplier);
        if (Race.werewolf.equals(race) && !RacialData.getFlag(player, BEAST)) return 0.5D;
        if (Race.shadow.equals(race)) return 1.30D;
        if (element == null) return 1.0D;
        if (Race.elf.equals(race) && element == Element.LIGHTNING) return 1.40D;
        if (Race.dryad.equals(race) && element == Element.EARTH) return 1.50D;
        if (Race.forest_fairy.equals(race) && element == Element.EARTH) return 1.20D;
        if (Race.infernal.equals(race) && element == Element.FIRE) return 1.50D;
        if (Race.aetherborn.equals(race)) return 1.10D;
        if (Race.sylvan.equals(race) && element == Element.EARTH) return 1.35D;
        if (Race.frostborn.equals(race) && element == Element.ICE) return 1.50D;
        return 1.0D;
    }

    /** Magical abilities are suppressed by the same fields and Silence effect as Chanting. */
    public static boolean isRacialMagicSuppressed(EntityPlayer player) {
        return player == null || !Tales.races.isRaceEnabled(Race.get(player)) || Tales.chanting.antiChantingEnabled
                && ((Tales.chanting.silenceEffectEnabled && player.isPotionActive(TalesEffects.silence))
                || AntiMagicFieldRegistry.blocksChanting(player.world, player.getPosition()));
    }

    /** Applies the same racial potency modifier to Chanting that the Wand event applies to spells. */
    public static void applyChantPotency(EntityLivingBase caster, astramusfate.wizardry_tales.data.chanting.SpellParams params) {
        if (!(caster instanceof EntityPlayer) || params == null) return;
        EntityPlayer player = (EntityPlayer) caster;
        double factor = spellPotencyMultiplier(player, params.element);
        if (Race.is(player, Race.vampire) && RacialData.getFlag(player, VAMPIRE)
                && !isRacialMagicSuppressed(player)) factor *= 2.0D;
        factor = Math.max(0.1D, factor);
        double base = params.potency.num() / Math.max(0.1D, params.racialPotencyFactor);
        params.potency.setNumber((float) (base * factor));
        if (Race.is(player, Race.dragonborn)) {
            params.size.setNumber(params.size.num() * 2.0F);
            params.range.setNumber(params.range.num() * 2.0F);
        }
        params.racialPotencyFactor = (float) factor;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onWandCast(SpellCastEvent.Pre event) {
        if (!(event.getCaster() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getCaster();
        if (!canCastMagic(player)) {
            event.setCanceled(true);
            if (!player.world.isRemote) player.sendMessage(new net.minecraft.util.text.TextComponentString(
                    "You cannot cast magic while transformed into Werewolf form."));
            return;
        }
        double factor = spellPotencyMultiplier(player, event.getSpell().getElement());
        if (Race.is(player, Race.vampire) && RacialData.getFlag(player, VAMPIRE)
                && !isRacialMagicSuppressed(player)) factor *= 2.0D;
        if (Math.abs(factor - 1.0D) > 0.0001D) {
            SpellModifiers modifiers = event.getModifiers();
            modifiers.set(SpellModifiers.POTENCY, (float) (modifiers.get(SpellModifiers.POTENCY) * factor), false);
            if (Race.is(player, Race.dragonborn)) {
                modifiers.set(WizardryItems.blast_upgrade,
                        modifiers.get(WizardryItems.blast_upgrade) * 2.0F, false);
                modifiers.set(WizardryItems.range_upgrade,
                        modifiers.get(WizardryItems.range_upgrade) * 2.0F, false);
            }
        }
        if (Race.is(player, Race.werewolf) && !RacialData.getFlag(player, BEAST)) {
            // Charge-up time is the wand system's cast-time multiplier.
            SpellModifiers modifiers = event.getModifiers();
            modifiers.set(SpellModifiers.CHARGEUP, modifiers.get(SpellModifiers.CHARGEUP) * 1.2F, false);
        }
    }

    private static boolean isNaturePower(String power) {
        return has(power, "grow", "harvest", "heal", "restore", "create", "place", "barricade");
    }
    private static boolean isFirePower(String power) { return has(power, "ignite", "explode", "fire", "inferno"); }
    private static boolean isIcePower(String power) { return has(power, "freeze", "frost", "ice"); }
    private static boolean isSpatialPower(String power) { return has(power, "teleport", "change_dimension", "focus_tp", "void_step"); }
    private static boolean isMovementPower(String power) { return has(power, "move", "knockback", "pull", "teleport", "void_step"); }
    private static boolean isTransformationPower(String power) { return has(power, "transform", "disguise", "changeling"); }
    private static boolean has(String value, String... options) {
        if (value == null) return false;
        for (String option : options) if (option.equals(value.toLowerCase(Locale.ROOT))) return true;
        return false;
    }

    /** Called by the authenticated ability packet on the server. */
    public static void useAbility(EntityPlayerMP player) {
        if (player == null || player.world.isRemote || !Tales.races.isRaceEnabled(Race.get(player))) return;
        String race = Race.get(player);
        switch (race) {
            case Race.dragonborn:
                if (player.isSneaking()) toggleDragonWings(player);
                else toggleDragonBreath(player);
                break;
            case Race.vampire:
                if (!RacialData.getFlag(player, "VampireAwakened")) {
                    player.sendMessage(new net.minecraft.util.text.TextComponentString(
                            "Strike an eligible creature to awaken your Vampire state first."));
                    break;
                }
                RacialData.setFlag(player, VAMPIRE, !RacialData.getFlag(player, VAMPIRE));
                player.sendMessage(new net.minecraft.util.text.TextComponentString(
                        RacialData.getFlag(player, VAMPIRE)
                                ? "Vampire state: on. Magic is twice as potent; each successful spell costs 1 HP (half a heart)."
                                : "Vampire state: off."));
                break;
            case Race.werewolf: {
                boolean beastForm = !RacialData.getFlag(player, BEAST);
                RacialData.setFlag(player, BEAST, beastForm);
                if (!beastForm) clearWerewolfJumpBoost(player);
                RaceStatsListener.tick(player);
                if (player instanceof EntityPlayerMP) ((EntityPlayerMP) player).sendPlayerAbilities();
                player.sendMessage(new net.minecraft.util.text.TextComponentString(
                        beastForm ? "Werewolf form: on." : "Werewolf form: off."));
                break;
            }
            case Race.angel:
                updateFlight(player, true);
                break;
            case Race.shadow:
                beginPhase(player);
                break;
            case Race.infernal:
                RacialData.setFlag(player, FLAME, !RacialData.getFlag(player, FLAME));
                player.sendMessage(new net.minecraft.util.text.TextComponentString(
                        RacialData.getFlag(player, FLAME)
                                ? "Living Flame: on. Nearby creatures burn; it drains mana and water extinguishes it."
                                : "Living Flame: off."));
                break;
            case Race.tideborn:
                tideCurrent(player);
                break;
            case Race.stoneborn:
                mineralRepair(player);
                break;
            case Race.aetherborn:
                magicalAwareness(player);
                break;
            case Race.sylvan:
                RacialData.setFlag(player, ROOTED, !RacialData.getFlag(player, ROOTED));
                player.sendMessage(new net.minecraft.util.text.TextComponentString(
                        RacialData.getFlag(player, ROOTED) ? "You root into the ground." : "You release your roots."));
                break;
            case Race.voidborn:
                voidStep(player);
                break;
            case Race.crystallian:
                transferStoredMana(player);
                break;
            case Race.zephyr:
                airDash(player);
                break;
            case Race.changeling:
                changelingTransform(player);
                break;
            case Race.frostborn:
                RacialData.setFlag(player, FROST_AURA, !RacialData.getFlag(player, FROST_AURA));
                player.sendMessage(new net.minecraft.util.text.TextComponentString(
                        RacialData.getFlag(player, FROST_AURA) ? "Freezing aura: on" : "Freezing aura: off"));
                break;
            case Race.slime:
                if (player.onGround) player.motionY = 0.85D;
                player.fallDistance = 0.0F;
                player.velocityChanged = true;
                break;
            default:
                player.sendMessage(new net.minecraft.util.text.TextComponentString("Your race has no active ability."));
        }
        sync(player);
    }

    private static void toggleDragonWings(EntityPlayerMP player) {
        boolean extended = !RacialData.getFlag(player, WINGS);
        if (extended) RacialData.setFlag(player, "DragonWingsWasFlying", player.capabilities.isFlying);
        RacialData.setFlag(player, WINGS, extended);
        if (extended) {
            updateFlight(player, true);
            // Start flying as soon as the wings open; regular jump/sneak controls then
            // provide the same rise/descent controls as other flight-capable races.
            if (Tales.races.supernaturalFlight && !player.capabilities.isCreativeMode
                    && !player.isSpectator() && player.capabilities.allowFlying) {
                player.capabilities.isFlying = true;
                player.sendPlayerAbilities();
            }
            player.sendMessage(new net.minecraft.util.text.TextComponentString(
                    Tales.races.supernaturalFlight ? "Dragon wings extended. Flight is active."
                            : "Dragon wings extended, but supernatural flight is disabled by the server."));
        } else {
            updateFlight(player, false);
            // If flight was supplied by creative mode or another mod, restore the
            // player's previous flying state without revoking that other permission.
            if (!RacialData.getFlag(player, "GrantedRacialFlight")
                    && !RacialData.getFlag(player, "DragonWingsWasFlying")
                    && player.capabilities.isFlying) {
                player.capabilities.isFlying = false;
                player.sendPlayerAbilities();
            }
            RacialData.setFlag(player, "DragonWingsWasFlying", false);
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Dragon wings folded."));
        }
    }

    private static void toggleDragonBreath(EntityPlayerMP player) {
        if (RacialData.getFlag(player, BREATH)) {
            RacialData.setFlag(player, BREATH, false);
            RacialData.setInt(player, "DragonBreathManaTimer", 0);
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Dragon breath: off"));
            return;
        }
        if (isRacialMagicSuppressed(player)) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Racial magic is suppressed here."));
            return;
        }
        if (!payMana(player, Tales.races.dragonBreathManaPerSecond)) return;
        RacialData.setFlag(player, BREATH, true);
        RacialData.setInt(player, "DragonBreathManaTimer", 20);
        player.world.playSound(null, player.getPosition(), SoundEvents.ITEM_FIRECHARGE_USE,
                SoundCategory.PLAYERS, 0.8F, 0.8F);
        player.sendMessage(new net.minecraft.util.text.TextComponentString("Dragon breath: on"));
    }

    private static void beginPhase(EntityPlayer player) {
        if (isRacialMagicSuppressed(player)) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Racial magic is suppressed here."));
            return;
        }
        if (RacialData.getInt(player, PHASE) > 0) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("You are already intangible."));
            return;
        }
        long worldTime = player.world.getTotalWorldTime();
        long cooldownRemaining = player.getEntityData().getLong(PHASE_COOLDOWN_UNTIL) - worldTime;
        if (cooldownRemaining > 0L) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Shadow intangibility is cooling down for "
                    + Math.max(1L, (cooldownRemaining + 19L) / 20L) + " more seconds."));
            return;
        }
        ISoul soul = Mana.getSoul(player);
        if (soul == null || soul.getMP() < Tales.races.shadowIntangibilityMana) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Not enough mana to become intangible."));
            return;
        }

        net.minecraft.nbt.NBTTagCompound data = player.getEntityData();
        data.setBoolean(PHASE_MOVEMENT_SAVED, true);
        data.setBoolean(PHASE_ORIGINAL_NO_CLIP, player.noClip);
        data.setBoolean(PHASE_ORIGINAL_ALLOW_FLYING, player.capabilities.allowFlying);
        data.setBoolean(PHASE_ORIGINAL_FLYING, player.capabilities.isFlying);
        data.setBoolean(PHASE_STARTED_WITH_POTION, player.isPotionActive(TalesEffects.phasing));
        soul.addMana(player, -Tales.races.shadowIntangibilityMana);
        RacialData.setInt(player, PHASE, Math.max(1, Tales.races.shadowIntangibilityDuration));
        data.setLong(PHASE_COOLDOWN_UNTIL, worldTime + Math.max(0, Tales.races.shadowIntangibilityCooldown));
        maintainShadowPhaseMovement(player);
        player.sendMessage(new net.minecraft.util.text.TextComponentString("You become intangible."));
        if (player instanceof EntityPlayerMP) sync((EntityPlayerMP) player);
    }

    private static void maintainShadowPhaseMovement(EntityPlayer player) {
        player.noClip = true;
        player.fallDistance = 0.0F;
        if (player.isPotionActive(TalesEffects.phasing)) return;

        boolean abilitiesChanged = !player.capabilities.allowFlying || !player.capabilities.isFlying;
        if (!player.capabilities.isFlying) player.motionY = 0.0D;
        player.capabilities.allowFlying = true;
        player.capabilities.isFlying = true;
        if (abilitiesChanged && player instanceof EntityPlayerMP) {
            ((EntityPlayerMP) player).sendPlayerAbilities();
        }
    }

    /** Keeps cleanup correct if the phase potion expires while Shadow phasing remains active. */
    public static void updatePhaseRestoreStateFromPotion(EntityPlayer player, boolean noClip,
                                                         boolean allowFlying, boolean flying) {
        if (player == null || !player.getEntityData().getBoolean(PHASE_STARTED_WITH_POTION)
                || RacialData.getInt(player, PHASE) <= 0
                || !player.getEntityData().getBoolean(PHASE_MOVEMENT_SAVED)) return;
        savePhaseMovement(player, noClip, allowFlying, flying);
    }

    private static void savePhaseMovement(EntityPlayer player, boolean noClip,
                                          boolean allowFlying, boolean flying) {
        net.minecraft.nbt.NBTTagCompound data = player.getEntityData();
        data.setBoolean(PHASE_MOVEMENT_SAVED, true);
        data.setBoolean(PHASE_ORIGINAL_NO_CLIP, noClip);
        data.setBoolean(PHASE_ORIGINAL_ALLOW_FLYING, allowFlying);
        data.setBoolean(PHASE_ORIGINAL_FLYING, flying);
    }

    private static void clearPhaseMovement(EntityPlayer player) {
        net.minecraft.nbt.NBTTagCompound data = player.getEntityData();
        data.removeTag(PHASE_MOVEMENT_SAVED);
        data.removeTag(PHASE_ORIGINAL_NO_CLIP);
        data.removeTag(PHASE_ORIGINAL_ALLOW_FLYING);
        data.removeTag(PHASE_ORIGINAL_FLYING);
        data.removeTag(PHASE_STARTED_WITH_POTION);
    }

    private static void updateShadowDarkInvisibility(EntityPlayer player, boolean shadowActive) {
        if (player.world.isRemote) return;
        net.minecraft.nbt.NBTTagCompound data = player.getEntityData();
        boolean dark = shadowActive && Tales.races.shadowDarkInvisibilityEnabled
                && player.world.getLight(new BlockPos(player.posX,
                player.posY + player.getEyeHeight(), player.posZ))
                <= Tales.races.shadowDarknessLightLevel;
        PotionEffect invisibility = player.getActivePotionEffect(MobEffects.INVISIBILITY);
        boolean ownsEffect = data.getBoolean(SHADOW_DARK_INVISIBILITY);

        if (dark) {
            if (invisibility == null) {
                player.addPotionEffect(new PotionEffect(MobEffects.INVISIBILITY, 40, 0, true, false));
                data.setBoolean(SHADOW_DARK_INVISIBILITY, true);
            } else if (ownsEffect) {
                if (invisibility.getAmplifier() != 0 || invisibility.getDuration() > 45) {
                    // A stronger or longer invisibility effect came from elsewhere; do not remove it later.
                    data.setBoolean(SHADOW_DARK_INVISIBILITY, false);
                } else if (invisibility.getDuration() < 30) {
                    player.addPotionEffect(new PotionEffect(MobEffects.INVISIBILITY, 40, 0, true, false));
                }
            }
        } else if (ownsEffect) {
            if (invisibility != null && invisibility.getAmplifier() == 0 && invisibility.getDuration() <= 45) {
                player.removePotionEffect(MobEffects.INVISIBILITY);
            }
            data.setBoolean(SHADOW_DARK_INVISIBILITY, false);
        }
    }

    private static void tideCurrent(EntityPlayer player) {
        if (isRacialMagicSuppressed(player)) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Racial magic is suppressed here."));
            return;
        }
        if (!player.isInWater()) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("The current can only be shaped in water."));
            return;
        }
        if (!payMana(player, Tales.races.tideCurrentManaCost)) return;
        Vec3d look = player.getLookVec();
        player.addVelocity(look.x * Tales.races.tideCurrentStrength,
                Math.max(0.15D, look.y * Tales.races.tideCurrentStrength * 0.5D),
                look.z * Tales.races.tideCurrentStrength);
        player.velocityChanged = true;
        player.world.playSound(null, player.getPosition(), SoundEvents.BLOCK_WATER_AMBIENT,
                SoundCategory.PLAYERS, 0.8F, 1.2F);
        for (Entity entity : player.world.getEntitiesWithinAABBExcludingEntity(player,
                player.getEntityBoundingBox().grow(Tales.races.tideCurrentRadius))) {
            if (entity instanceof EntityLivingBase && canRacialAffect(player, entity)) {
                Vec3d away = entity.getPositionVector().subtract(player.getPositionVector()).normalize();
                entity.addVelocity(away.x * 0.25D + look.x * 0.35D, look.y * 0.2D, away.z * 0.25D + look.z * 0.35D);
                entity.velocityChanged = true;
            }
        }
    }

    private static void mineralRepair(EntityPlayer player) {
        if (player.getHealth() >= player.getMaxHealth()) return;
        ItemStack mineral = findItem(player, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.EMERALD, Items.QUARTZ);
        if (mineral.isEmpty()) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Hold a mineral or carry one to repair your body."));
            return;
        }
        if (!player.capabilities.isCreativeMode) mineral.shrink(1);
        player.heal((float) (mineral.getItem() == Items.DIAMOND || mineral.getItem() == Items.EMERALD
                ? Tales.races.stonebornPreciousHealing : Tales.races.stonebornIronHealing));
        player.world.playEvent(2001, player.getPosition(), Item.getIdFromItem(mineral.getItem()));
    }

    private static void magicalAwareness(EntityPlayer player) {
        if (isRacialMagicSuppressed(player)) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Racial magic is suppressed here."));
            return;
        }
        int range = Math.max(1, Tales.races.magicalAwarenessRadius);
        player.addPotionEffect(new PotionEffect(MobEffects.NIGHT_VISION, 200, 0, false, true));
        player.world.playSound(null, player.getPosition(), SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE,
                SoundCategory.PLAYERS, 0.6F, 1.5F);
        for (Entity entity : player.world.getEntitiesWithinAABBExcludingEntity(player,
                player.getEntityBoundingBox().grow(range))) {
            if (entity.getDistance(player) > range || !isMagicalConstruct(entity) || !maySenseConstruct(player, entity)) continue;
            spawnAwarenessMark(player, entity.posX, entity.posY + entity.height + 0.25D, entity.posZ);
        }
        if (player.world instanceof net.minecraft.world.WorldServer) {
            for (EntityPlayer nearby : player.world.getEntitiesWithinAABB(EntityPlayer.class,
                    player.getEntityBoundingBox().grow(range))) {
                if (nearby == player || !RacialData.getFlag(nearby, "AllowMagicalAwareness")) continue;
                spawnAwarenessMark(player, nearby.posX, nearby.posY + nearby.height + 0.25D, nearby.posZ);
            }
        }
    }

    private static boolean maySenseConstruct(EntityPlayer viewer, Entity entity) {
        if (Tales.races.aetherbornSenseOtherPlayerConstructs || !(entity instanceof EntityMagic)) return true;
        EntityLivingBase owner = ((EntityMagic) entity).getCaster();
        return !(owner instanceof EntityPlayer) || owner == viewer;
    }

    private static boolean isMagicalConstruct(Entity entity) {
        String name = entity.getClass().getName().toLowerCase(Locale.ROOT);
        return name.contains(".construct.") || name.contains(".sigil") || name.contains(".array")
                || name.contains("chantshield") || name.contains("chantcircle");
    }

    private static void spawnAwarenessMark(EntityPlayer viewer, double x, double y, double z) {
        if (!(viewer instanceof EntityPlayerMP)) return;
        EntityPlayerMP recipient = (EntityPlayerMP) viewer;
        recipient.connection.sendPacket(new SPacketParticles(net.minecraft.util.EnumParticleTypes.ENCHANTMENT_TABLE,
                true, (float) x, (float) y, (float) z, 0.35F, 0.35F, 0.35F, 0.2F, 12));
        recipient.connection.sendPacket(new SPacketParticles(net.minecraft.util.EnumParticleTypes.SPELL_WITCH,
                true, (float) x, (float) y, (float) z, 0.15F, 0.25F, 0.15F, 0.05F, 5));
    }

    private static void voidStep(EntityPlayer player) {
        if (isRacialMagicSuppressed(player)
                || AntiMagicFieldRegistry.blocksTransportation(player.world, player.getPosition())) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Spatial magic is blocked here."));
            return;
        }
        Vec3d look = player.getLookVec();
        double range = Math.max(1.0D, Tales.races.voidStepRange);
        for (double d = range; d >= 1.0D; d -= 0.5D) {
            Vec3d point = player.getPositionVector().add(look.scale(d));
            BlockPos pos = new BlockPos(point.x, player.posY, point.z);
            if (!player.world.isBlockLoaded(pos) || !player.world.isBlockLoaded(pos.up())) continue;
            if (AntiMagicFieldRegistry.blocksTransportation(player.world, pos)) continue;
            AxisAlignedBB moved = player.getEntityBoundingBox().offset(point.x - player.posX, 0.0D, point.z - player.posZ);
            if (player.world.getCollisionBoxes(player, moved).isEmpty()) {
                if (!payMana(player, Tales.races.voidStepManaCost)) return;
                player.setPositionAndUpdate(point.x, player.posY, point.z);
                player.fallDistance = 0.0F;
                player.world.playSound(null, player.getPosition(), SoundEvents.ENTITY_ENDERMEN_TELEPORT,
                        SoundCategory.PLAYERS, 0.8F, 1.0F);
                return;
            }
        }
        player.sendMessage(new net.minecraft.util.text.TextComponentString("No safe space is available for Void Step."));
    }

    private static void transferStoredMana(EntityPlayer player) {
        if (isRacialMagicSuppressed(player)) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Racial magic is suppressed here."));
            return;
        }
        double stored = RacialData.getDouble(player, "StoredMana");
        ISoul ownSoul = Mana.getSoul(player);
        if (player.isSneaking()) {
            if (ownSoul == null) return;
            double room = Math.max(0.0D, Tales.races.crystallianManaCapacity - stored);
            double amount = Math.min(Tales.races.manaTransferMaximum, Math.min(room, ownSoul.getMP()));
            if (amount <= 0.0D) {
                player.sendMessage(new net.minecraft.util.text.TextComponentString("Your mana crystal is full, or you have no mana to store."));
                return;
            }
            ownSoul.addMana(player, -amount);
            RacialData.setDouble(player, "StoredMana", stored + amount);
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Stored " + (int) amount + " mana."));
            return;
        }
        EntityPlayer target = null;
        AxisAlignedBB recipients = player.getEntityBoundingBox().grow(6.0D);
        for (EntityPlayer candidate : player.world.getEntitiesWithinAABB(EntityPlayer.class, recipients)) {
            if (candidate == player || !candidate.isEntityAlive() || !RacialData.getFlag(candidate, "AllowManaTransfer")) continue;
            if (target == null || candidate.getDistanceSq(player) < target.getDistanceSq(player)) target = candidate;
        }
        if (target == null) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString(
                    "No nearby player has enabled mana-transfer consent (/racialconsent mana on)."));
            return;
        }
        ISoul targetSoul = Mana.getSoul(target);
        if (targetSoul == null) return;
        double amount = Math.min(stored, Math.min(Tales.races.manaTransferMaximum, targetSoul.getMaxMP() - targetSoul.getMP()));
        if (amount <= 0.0D) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("You have no stored mana to transfer, or the target is full."));
            return;
        }
        RacialData.setDouble(player, "StoredMana", stored - amount);
        targetSoul.addMana(target, amount);
        player.sendMessage(new net.minecraft.util.text.TextComponentString("Transferred " + (int) amount + " stored mana."));
    }

    private static void airDash(EntityPlayer player) {
        if (isRacialMagicSuppressed(player)) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Racial magic is suppressed here."));
            return;
        }
        if (!payMana(player, Tales.races.airDashManaCost)) return;
        double strength = Tales.races.airDashStrength;
        if (wearingHeavyArmor(player)) strength *= Math.max(0.0D, Math.min(1.0D, Tales.races.zephyrHeavyArmorDashMultiplier));
        Vec3d direction = player.getLookVec().normalize().scale(strength);
        player.motionX += direction.x;
        player.motionY += direction.y + 0.15D;
        player.motionZ += direction.z;
        player.fallDistance = 0.0F;
        player.velocityChanged = true;
    }

    private static void changelingTransform(EntityPlayerMP player) {
        if (isRacialMagicSuppressed(player)) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Racial magic is suppressed here."));
            return;
        }
        if (!RacialData.getString(player, "ChangelingAppearance").isEmpty()
                || RacialData.getFlag(player, "ChangelingPlayerForm")) {
            clearChangeling(player);
            return;
        }
        EntityLivingBase target = findLookedAtLiving(player, 10.0D);
        if (target == null) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Look at a creature to copy its appearance."));
            return;
        }
        if (target instanceof EntityPlayer) {
            EntityPlayer other = (EntityPlayer) target;
            if (!Tales.races.allowPlayerDisguises || !RacialData.getFlag(other, "AllowDisguiseCopy")) {
                player.sendMessage(new net.minecraft.util.text.TextComponentString("Player appearance copying is disabled or that player has not consented."));
                return;
            }
            if (!(other instanceof EntityPlayerMP)) return;
            if (!payMana(player, Tales.races.changelingManaCost)) return;
            GameProfile own = player.getGameProfile();
            GameProfile donor = ((EntityPlayerMP) other).getGameProfile();
            Property ownTexture = firstTexture(own);
            Property donorTexture = firstTexture(donor);
            RacialData.setString(player, "ChangelingOriginalName", own.getName());
            RacialData.setString(player, "ChangelingOriginalTexture", ownTexture == null ? "" : ownTexture.getValue());
            RacialData.setString(player, "ChangelingOriginalSignature", ownTexture == null || !ownTexture.hasSignature() ? "" : ownTexture.getSignature());
            RacialData.setFlag(player, "ChangelingPlayerForm", true);
            RacialData.setString(player, "ChangelingDonor", other.getUniqueID().toString());
            RacialData.setDouble(player, "ChangelingExpires", player.world.getTotalWorldTime()
                    + Math.max(20, Tales.races.changelingDurationTicks));
            sendDisguise(player, donor.getName(), donorTexture);
            player.sendMessage(new net.minecraft.util.text.TextComponentString("You take on " + other.getName() + "'s appearance."));
            return;
        }
        net.minecraft.util.ResourceLocation key = EntityList.getKey(target);
        if (key == null || !target.isNonBoss()) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("That creature's appearance cannot be copied."));
            return;
        }
        if (!payMana(player, Tales.races.changelingManaCost)) return;
        int duration = Math.max(20, Tales.races.changelingDurationTicks);
        RacialData.setString(player, "ChangelingAppearance", key.toString());
        RacialData.setDouble(player, "ChangelingExpires", player.world.getTotalWorldTime() + duration);
        PacketMagic.net.sendToDimension(new PacketTransform(player.getEntityId(), key.toString(), duration,
                player.width, player.height, player.eyeHeight), player.dimension);
        player.sendMessage(new net.minecraft.util.text.TextComponentString("You copy the appearance of " + target.getName() + "."));
    }

    private static EntityLivingBase findLookedAtLiving(EntityPlayer player, double range) {
        Vec3d eyes = player.getPositionEyes(1.0F);
        Vec3d look = player.getLookVec().normalize();
        AxisAlignedBB search = player.getEntityBoundingBox().expand(look.x * range, look.y * range, look.z * range).grow(1.5D);
        EntityLivingBase best = null;
        double bestDistance = range * range;
        for (Entity entity : player.world.getEntitiesWithinAABBExcludingEntity(player, search)) {
            if (!(entity instanceof EntityLivingBase) || !entity.isEntityAlive()) continue;
            Vec3d delta = ((EntityLivingBase) entity).getPositionEyes(1.0F).subtract(eyes);
            double along = delta.dotProduct(look);
            if (along <= 0.0D || along > range) continue;
            Vec3d closest = eyes.add(look.scale(along));
            if (closest.squareDistanceTo(((EntityLivingBase) entity).getPositionEyes(1.0F))
                    > Math.max(0.7D, entity.width * entity.width)) continue;
            double distance = delta.lengthSquared();
            if (distance < bestDistance) { bestDistance = distance; best = (EntityLivingBase) entity; }
        }
        return best;
    }

    private static Property firstTexture(GameProfile profile) {
        if (profile == null || !profile.getProperties().containsKey("textures")) return null;
        java.util.Iterator<Property> iterator = profile.getProperties().get("textures").iterator();
        return iterator.hasNext() ? iterator.next() : null;
    }

    private static void sendDisguise(EntityPlayerMP player, String name, Property texture) {
        PacketMagic.net.sendToDimension(new PacketDisguise(player.getEntityId(), player.getUniqueID(), name,
                texture), player.dimension);
    }

    private static void clearChangeling(EntityPlayerMP player) {
        if (RacialData.getFlag(player, "ChangelingPlayerForm")) {
            String name = RacialData.getString(player, "ChangelingOriginalName");
            String value = RacialData.getString(player, "ChangelingOriginalTexture");
            String signature = RacialData.getString(player, "ChangelingOriginalSignature");
            Property texture = value.isEmpty() ? null : signature.isEmpty()
                    ? new Property("textures", value) : new Property("textures", value, signature);
            GameProfile own = player.getGameProfile();
            sendDisguise(player, name.isEmpty() ? own.getName() : name, texture);
            RacialData.setFlag(player, "ChangelingPlayerForm", false);
        } else {
            PacketMagic.net.sendToDimension(new PacketTransform(player.getEntityId(), "", 0,
                    player.width, player.height, player.eyeHeight), player.dimension);
        }
        RacialData.setString(player, "ChangelingAppearance", "");
        RacialData.setString(player, "ChangelingDonor", "");
        RacialData.setDouble(player, "ChangelingExpires", 0.0D);
    }

    private static ItemStack findItem(EntityPlayer player, Item... items) {
        for (ItemStack stack : player.inventory.mainInventory) {
            if (!stack.isEmpty()) for (Item item : items) if (stack.getItem() == item) return stack;
        }
        return ItemStack.EMPTY;
    }

    private static boolean payMana(EntityPlayer player, double cost) {
        ISoul soul = Mana.getSoul(player);
        if (soul == null || soul.getMP() < cost && !player.capabilities.isCreativeMode) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Not enough mana."));
            return false;
        }
        if (soul != null && !player.capabilities.isCreativeMode) soul.addMana(player, -cost);
        return true;
    }

    @SubscribeEvent
    public static void onRacialInteraction(PlayerInteractEvent.RightClickBlock event) {
        EntityPlayer player = event.getEntityPlayer();
        if (player.world.isRemote || !Tales.races.enabled || event.getHand() != EnumHand.MAIN_HAND) return;
        String race = Race.get(player);
        if (race.equals(Race.dragonborn) && isRestrictedDragonWeapon(event.getItemStack())) {
            event.setCanceled(true);
            enforceDragonWeapons(player);
            return;
        }
        if (race.equals(Race.dragonborn) && player.isSneaking()) {
            toggleDragonWings((EntityPlayerMP) player);
            sync((EntityPlayerMP) player);
            event.setCanceled(true);
            return;
        }
        if (race.equals(Race.dragonborn) && player.getHeldItemMainhand().isEmpty()) {
            toggleDragonBreath((EntityPlayerMP) player);
            sync((EntityPlayerMP) player);
            event.setCanceled(true);
            return;
        }
        if (race.equals(Race.shadow) && player.isSneaking()
                && player.getHeldItemMainhand().isEmpty() && player.getHeldItemOffhand().isEmpty()) {
            beginPhase(player);
            event.setCanceled(true);
            return;
        }
        if (race.equals(Race.forest_fairy) && player.isSneaking() && isUnselectedWand(player.getHeldItemMainhand())) {
            windGust(player);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRacialRightClick(PlayerInteractEvent.RightClickItem event) {
        EntityPlayer player = event.getEntityPlayer();
        if (player.world.isRemote || !Tales.races.enabled || event.getHand() != EnumHand.MAIN_HAND) return;
        String race = Race.get(player);
        if (race.equals(Race.dragonborn)) {
            if (player.isSneaking()) toggleDragonWings((EntityPlayerMP) player);
            else if (event.getItemStack().isEmpty()) toggleDragonBreath((EntityPlayerMP) player);
            else return;
            sync((EntityPlayerMP) player);
            event.setCanceled(true);
        } else if (race.equals(Race.forest_fairy) && player.isSneaking() && isUnselectedWand(event.getItemStack())) {
            windGust(player);
            event.setCanceled(true);
        }
    }

    private static boolean isUnselectedWand(ItemStack stack) {
        if (stack.isEmpty()) return false;
        try {
            return stack.getItem() instanceof electroblob.wizardry.item.ISpellCastingItem
                    && electroblob.wizardry.util.WandHelper.getCurrentSpell(stack) instanceof electroblob.wizardry.spell.None;
        } catch (RuntimeException ignored) { return false; }
    }

    private static void windGust(EntityPlayer player) {
        if (isRacialMagicSuppressed(player)) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Racial magic is suppressed here."));
            return;
        }
        if (!payMana(player, Tales.races.fairyWindManaCost)) return;
        double radius = Math.max(0.0D, Tales.races.fairyWindRadius);
        double strength = Tales.races.fairyWindStrength;
        AxisAlignedBB area = player.getEntityBoundingBox().grow(radius);
        Vec3d origin = player.getPositionVector();
        for (Entity entity : player.world.getEntitiesWithinAABBExcludingEntity(player, area)) {
            if (!(entity instanceof EntityLivingBase) || entity instanceof EntityDragon || entity instanceof EntityWither
                    || !canRacialAffect(player, entity)) continue;
            Vec3d push = entity.getPositionVector().subtract(origin).normalize();
            entity.addVelocity(push.x * strength, 0.35D + push.y * 0.2D, push.z * strength);
            entity.velocityChanged = true;
        }
        player.world.playSound(null, player.getPosition(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP,
                SoundCategory.PLAYERS, 0.8F, 0.7F);
    }

    private static void updateFlight(EntityPlayer player, boolean requested) {
        boolean hasGrant = RacialData.getFlag(player, "GrantedRacialFlight");
        boolean changed = false;
        // Dragonborn wings are a physical flight ability. Silence suppresses magical
        // flight but does not disable a Dragonborn's wings.
        boolean suppressionBlocksFlight = !Race.is(player, Race.dragonborn) && isRacialMagicSuppressed(player);
        boolean dragonWingsActive = requested && Race.is(player, Race.dragonborn)
                && RacialData.getFlag(player, WINGS);
        if (requested && Tales.races.supernaturalFlight && !suppressionBlocksFlight
                && !player.isSpectator()) {
            if (!player.capabilities.allowFlying) {
                player.capabilities.allowFlying = true;
                if (!player.capabilities.isCreativeMode) RacialData.setFlag(player, "GrantedRacialFlight", true);
                changed = true;
            }
            // Wing extension itself activates flight. This also handles creative
            // players and players who already had flight permission from another source.
            if (dragonWingsActive && !player.capabilities.isFlying) {
                player.capabilities.isFlying = true;
                changed = true;
            }
        } else if (hasGrant && !player.capabilities.isCreativeMode && !player.isSpectator()) {
            player.capabilities.isFlying = false;
            player.capabilities.allowFlying = false;
            RacialData.setFlag(player, "GrantedRacialFlight", false);
            changed = true;
        }
        if (changed && player instanceof EntityPlayerMP) ((EntityPlayerMP) player).sendPlayerAbilities();
    }

    private static void sync(EntityPlayerMP player) {
        if (player != null) {
            updateFlight(player, Race.is(player, Race.angel) || Race.is(player, Race.forest_fairy)
                    || Race.is(player, Race.dragonborn) && RacialData.getFlag(player, WINGS));
            if (player.capabilities.isFlying && !(Race.is(player, Race.angel) || Race.is(player, Race.forest_fairy)
                    || Race.is(player, Race.dragonborn) && RacialData.getFlag(player, WINGS))) {
                player.capabilities.isFlying = false;
                player.sendPlayerAbilities();
            }
            ISoul soul = Mana.getSoul(player);
            if (soul != null) soul.syncRace(player, Race.get(player));
        }
    }

    @SubscribeEvent
    public static void tickRacialState(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.world.isRemote || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayer player = event.player;
        if (!Tales.races.isRaceEnabled(Race.get(player))) Race.set(player, Race.human);
        if (!Tales.races.enabled) return;
        String race = Race.get(player);
        updateShadowDarkInvisibility(player, Race.shadow.equals(race));
        int phaseTicks = RacialData.getInt(player, PHASE);
        double changelingExpires = race.equals(Race.changeling)
                ? RacialData.getDouble(player, "ChangelingExpires") : 0.0D;
        boolean changelingActive = changelingExpires > 0.0D;
        boolean hasSuppressibleState = phaseTicks > 0 || changelingActive
                || RacialData.getFlag(player, BREATH) || RacialData.getFlag(player, FLAME)
                || RacialData.getFlag(player, FROST_AURA) || RacialData.getFlag(player, ROOTED);
        boolean magicSuppressed = hasSuppressibleState && isRacialMagicSuppressed(player);
        boolean potionPhasing = player.isPotionActive(TalesEffects.phasing);
        if (phaseTicks > 0) {
            RacialData.setInt(player, PHASE, phaseTicks - 1);
            maintainShadowPhaseMovement(player);
            if (phaseTicks <= 1) endPhase(player);
        } else if (player.noClip && !player.isSpectator() && !potionPhasing) {
            player.noClip = false;
            moveOutOfSolid(player);
        }

        if (changelingActive
                && (player.world.getTotalWorldTime() >= changelingExpires
                || magicSuppressed)) {
            clearChangeling((EntityPlayerMP) player);
        }

        if (magicSuppressed) {
            boolean endedPhase = phaseTicks > 0;
            boolean stoppedEffect = RacialData.getFlag(player, BREATH) || RacialData.getFlag(player, FLAME)
                    || RacialData.getFlag(player, FROST_AURA) || RacialData.getFlag(player, ROOTED);
            if (endedPhase) endPhase(player);
            if (RacialData.getFlag(player, BREATH)) {
                RacialData.setFlag(player, BREATH, false);
                RacialData.setInt(player, "DragonBreathManaTimer", 0);
            }
            if (RacialData.getFlag(player, FLAME)) RacialData.setFlag(player, FLAME, false);
            if (RacialData.getFlag(player, FROST_AURA)) RacialData.setFlag(player, FROST_AURA, false);
            if (RacialData.getFlag(player, ROOTED)) RacialData.setFlag(player, ROOTED, false);
            if (stoppedEffect && !endedPhase) sync((EntityPlayerMP) player);
        }

        if (race.equals(Race.dragonborn) && RacialData.getFlag(player, WINGS)) updateFlight(player, true);
        if (race.equals(Race.angel) || race.equals(Race.forest_fairy)) updateFlight(player, true);
        if (race.equals(Race.dragonborn) && !RacialData.getFlag(player, WINGS)
                && RacialData.getFlag(player, "GrantedRacialFlight")) updateFlight(player, false);
        if (!race.equals(Race.dragonborn) && !race.equals(Race.angel) && !race.equals(Race.forest_fairy)
                && RacialData.getFlag(player, "GrantedRacialFlight")) updateFlight(player, false);

        if (race.equals(Race.dragonborn) && RacialData.getFlag(player, BREATH)) dragonBreathTick(player);
        if (race.equals(Race.vampire)) vampireTick(player);
        if (race.equals(Race.succubus) && Tales.races.succubusPassiveCharmEnabled
                && player.ticksExisted % 20 == 0 && !isRacialMagicSuppressed(player)) succubusPassiveCharm(player);
        if (race.equals(Race.infernal)) infernalTick(player);
        if (race.equals(Race.tideborn)) tidebornTick(player);
        if (race.equals(Race.werewolf)) werewolfTick(player);
        if (race.equals(Race.sylvan)) sylvanTick(player);
        if (race.equals(Race.frostborn) && RacialData.getFlag(player, FROST_AURA)) frostAuraTick(player);

        if (race.equals(Race.dragonborn)) {
            enforceDragonEquipment(player);
            enforceDragonWeapons(player);
        }
        if (race.equals(Race.werewolf) && RacialData.getFlag(player, BEAST)) {
            enforceWerewolfEquipment(player);
        }
        if ((race.equals(Race.stoneborn) || race.equals(Race.lich))
                && player.getFoodStats().getFoodLevel() != 20) player.getFoodStats().setFoodLevel(20);
        if (race.equals(Race.stoneborn) && player.isInWater() && player.ticksExisted % 10 == 0) {
            player.motionY = Math.min(player.motionY, -0.08D);
            player.velocityChanged = true;
        }
        if (race.equals(Race.dragonborn) && player.isInWater() && !player.onGround) {
            player.motionY = Math.min(player.motionY, -0.04D);
            player.velocityChanged = true;
        }
    }

    private static void dragonBreathTick(EntityPlayer player) {
        if (!(player.world instanceof WorldServer)) return;
        int manaTimer = RacialData.getInt(player, "DragonBreathManaTimer");
        if (manaTimer <= 1) {
            if (!payMana(player, Tales.races.dragonBreathManaPerSecond)) {
                RacialData.setFlag(player, BREATH, false);
                RacialData.setInt(player, "DragonBreathManaTimer", 0);
                if (player instanceof EntityPlayerMP) sync((EntityPlayerMP) player);
                return;
            }
            manaTimer = 20;
        } else {
            manaTimer--;
        }
        RacialData.setInt(player, "DragonBreathManaTimer", manaTimer);

        Vec3d look = player.getLookVec();
        Vec3d start = player.getPositionEyes(1.0F).add(look.scale(0.35D));
        double range = Math.max(1.0D, Tales.races.dragonBreathRange);
        Vec3d fullEnd = start.add(look.scale(range));
        RayTraceResult blockHit = player.world.rayTraceBlocks(start, fullEnd, false, true, false);
        Vec3d end = blockHit == null ? fullEnd : blockHit.hitVec;
        double visibleRange = start.distanceTo(end);
        WorldServer world = (WorldServer) player.world;

        // World.spawnParticle is client-local. Send the flame stream from the server so
        // every nearby player sees the same breath direction and impact point.
        if (player.ticksExisted % 2 == 0 && visibleRange > 0.1D) {
            for (int i = 1; i <= 8; i++) {
                Vec3d p = start.add(look.scale(visibleRange * i / 8.0D));
                world.spawnParticle(net.minecraft.util.EnumParticleTypes.FLAME, true,
                        p.x, p.y, p.z, 1, 0.055D, 0.055D, 0.055D, 0.005D);
            }
        }
        if (player.ticksExisted % Math.max(1, Tales.races.dragonBreathPulseTicks) != 0) return;
        AxisAlignedBB area = new AxisAlignedBB(start, end).grow(0.5D);
        net.minecraft.util.DamageSource damage = net.minecraft.util.DamageSource.causePlayerDamage(player).setFireDamage();
        for (Entity entity : player.world.getEntitiesWithinAABBExcludingEntity(player, area)) {
            if (entity instanceof EntityLivingBase && entity.isEntityAlive()
                    && ((EntityLivingBase) entity).getEntityBoundingBox().grow(0.35D).calculateIntercept(start, end) != null
                    && canRacialAffect(player, entity)) {
                if (Tales.races.dragonBreathBurnSeconds > 0) {
                    ((EntityLivingBase) entity).setFire(Tales.races.dragonBreathBurnSeconds);
                }
                if (Tales.races.dragonBreathDamage > 0.0D) {
                    entity.attackEntityFrom(damage, (float) Tales.races.dragonBreathDamage);
                }
            }
        }
    }

    private static void vampireTick(EntityPlayer player) {
        boolean sun = cachedBoolean(player, "RacialVampireSunCheck", 10,
                () -> player.world.isDaytime() && player.world.canSeeSky(player.getPosition())
                        && player.getBrightness() > 0.5F && !wearingHeadProtection(player));
        int sunTicks = RacialData.getInt(player, "VampireSunTicks");
        if (sun) {
            sunTicks++;
            if (sunTicks > Math.max(0, Tales.races.vampireSunGraceTicks)
                    && sunTicks % Math.max(1, Tales.races.vampireSunDamageInterval) == 0) {
                player.setFire(2);
                player.attackEntityFrom(DamageSource.ON_FIRE, 1.0F);
            }
        } else {
            sunTicks = Math.max(0, sunTicks - 4);
        }
        RacialData.setInt(player, "VampireSunTicks", sunTicks);
        if (RacialData.getFlag(player, VAMPIRE)) {
            maintainNightVision(player, 220);
        }
    }

    private static void succubusPassiveCharm(EntityPlayer player) {
        double radius = Math.max(0.0D, Tales.races.succubusPassiveCharmRadius);
        if (radius <= 0.0D) return;
        AxisAlignedBB area = player.getEntityBoundingBox().grow(radius);
        for (EntityLivingBase target : player.world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            if (target == player || !target.isEntityAlive() || target.isEntityUndead() || !target.isNonBoss()
                    || target.isPotionActive(TalesEffects.charm) || !Charm.canControl(target)) continue;
            if (target instanceof EntityPlayer && (!Tales.races.succubusCanCharmPlayers
                    || !player.canAttackPlayer((EntityPlayer) target))) continue;
            Charm.startControlling(target, player, 40);
        }
    }

    private static boolean wearingHeadProtection(EntityPlayer player) {
        ItemStack head = player.getItemStackFromSlot(net.minecraft.inventory.EntityEquipmentSlot.HEAD);
        return !head.isEmpty() && head.getItem() instanceof ItemArmor;
    }

    private static void infernalTick(EntityPlayer player) {
        if (player.isBurning()) player.extinguish();

        int lavaTicks = RacialData.getInt(player, "InfernalLavaHealingTicks");
        if (isTouchingLava(player)) {
            lavaTicks++;
            int interval = Math.max(1, Tales.races.infernalLavaHealIntervalTicks);
            if (lavaTicks >= interval) {
                player.heal((float) Math.max(0.0D, Tales.races.infernalLavaHealAmount));
                lavaTicks = 0;
            }
        } else {
            lavaTicks = 0;
        }
        RacialData.setInt(player, "InfernalLavaHealingTicks", lavaTicks);

        if (RacialData.getFlag(player, FLAME)) {
            if (player.isInWater() || player.isWet()) {
                RacialData.setFlag(player, FLAME, false);
                player.sendMessage(new net.minecraft.util.text.TextComponentString("Water extinguishes your Living Flame."));
                if (player instanceof EntityPlayerMP) sync((EntityPlayerMP) player);
            } else {
                if (player.ticksExisted % 4 == 0 && player.world instanceof WorldServer) {
                    ((WorldServer) player.world).spawnParticle(net.minecraft.util.EnumParticleTypes.FLAME, true,
                            player.posX, player.posY + 0.8D, player.posZ,
                            4, 0.24D, 0.45D, 0.24D, 0.015D);
                }
                if (player.ticksExisted % 20 == 0) {
                    if (!payMana(player, Tales.races.livingFlameManaPerSecond)) {
                        RacialData.setFlag(player, FLAME, false);
                        player.sendMessage(new net.minecraft.util.text.TextComponentString("Living Flame fades as your mana runs out."));
                        if (player instanceof EntityPlayerMP) sync((EntityPlayerMP) player);
                    } else {
                        livingFlamePulse(player);
                    }
                }
            }
        }
        if (player.ticksExisted % 100 == 0
                && player.world.getBiome(player.getPosition()).getTemperature(player.getPosition()) < 0.15F) {
            player.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 120, 0, true, true));
            player.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 120, 0, true, true));
        }
    }

    private static boolean isTouchingLava(EntityPlayer player) {
        if (player.isInsideOfMaterial(net.minecraft.block.material.Material.LAVA)) return true;
        AxisAlignedBB bounds = player.getEntityBoundingBox().contract(0.001D, 0.001D, 0.001D);
        int minX = net.minecraft.util.math.MathHelper.floor(bounds.minX);
        int minY = net.minecraft.util.math.MathHelper.floor(bounds.minY);
        int minZ = net.minecraft.util.math.MathHelper.floor(bounds.minZ);
        int maxX = net.minecraft.util.math.MathHelper.floor(bounds.maxX);
        int maxY = net.minecraft.util.math.MathHelper.floor(bounds.maxY);
        int maxZ = net.minecraft.util.math.MathHelper.floor(bounds.maxZ);
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (player.world.getBlockState(new BlockPos(x, y, z)).getMaterial()
                            == net.minecraft.block.material.Material.LAVA) return true;
                }
            }
        }
        return false;
    }

    private static void livingFlamePulse(EntityPlayer player) {
        double radius = Math.max(0.0D, Tales.races.livingFlameRadius);
        double damage = Math.max(0.0D, Tales.races.livingFlameDamage);
        int burnSeconds = Math.max(0, Tales.races.livingFlameBurnSeconds);
        if (radius <= 0.0D || damage <= 0.0D && burnSeconds <= 0) return;

        AxisAlignedBB area = player.getEntityBoundingBox().grow(radius);
        DamageSource source = DamageSource.causePlayerDamage(player).setFireDamage();
        for (Entity entity : player.world.getEntitiesWithinAABBExcludingEntity(player, area)) {
            if (!(entity instanceof EntityLivingBase) || !entity.isEntityAlive()
                    || entity.getDistanceSq(player) > radius * radius || !canRacialAffect(player, entity)) continue;
            if (burnSeconds > 0) entity.setFire(burnSeconds);
            if (damage > 0.0D) entity.attackEntityFrom(source, (float) damage);
        }
    }

    private static void tidebornTick(EntityPlayer player) {
        if (player.isInWater()) {
            maintainRacialPotion(player, MobEffects.WATER_BREATHING, 240, 0, true, false);
            maintainNightVision(player, 240);
            maintainRacialPotion(player, MobEffects.SPEED, 80, 0, true, false);
        } else {
            boolean hotDry = cachedBoolean(player, "RacialTidebornHotDryCheck", 20,
                    () -> player.world.provider.getDimension() == -1
                            || player.world.getBiome(player.getPosition()).getTemperature(player.getPosition()) >= 1.5F);
            int exposed = RacialData.getInt(player, "TidebornHotDryTicks");
            exposed = hotDry ? Math.min(72000, exposed + 1) : Math.max(0, exposed - 4);
            RacialData.setInt(player, "TidebornHotDryTicks", exposed);
            if (hotDry && exposed >= Tales.races.tidebornHotExposureTicks && player.ticksExisted % 100 == 0) {
                player.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 120, 0, true, true));
                player.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 120, 0, true, true));
            }
        }
    }

    private static void werewolfTick(EntityPlayer player) {
        maintainNightVision(player, 240);
        if (player.ticksExisted % 100 == 0) {
            AxisAlignedBB area = player.getEntityBoundingBox().grow(20.0D);
            for (Entity entity : player.world.getEntitiesWithinAABBExcludingEntity(player, area)) {
                if (!(entity instanceof EntityLivingBase) || entity == player || entity.getDistance(player) > 20.0F) continue;
                if (entity instanceof EntityPlayer && (!Tales.races.werewolfCanSensePlayers
                        || !RacialData.getFlag((EntityPlayer) entity, "AllowWerewolfSense"))) continue;
                if (!(entity instanceof EntityMob) && !(entity instanceof EntityPlayer)) continue;
                ((EntityLivingBase) entity).addPotionEffect(new PotionEffect(MobEffects.GLOWING, 20, 0, true, false));
            }
        }
        if (RacialData.getFlag(player, BEAST) && cachedBoolean(player, "RacialFullMoonVisible", 20,
                () -> isFullMoonVisible(player))) {
            if (player.ticksExisted % 60 == 0) player.heal(1.0F);
            if (player.ticksExisted % 40 == 0 && Tales.races.werewolfFearAuraEnabled) {
                AxisAlignedBB fearArea = player.getEntityBoundingBox().grow(6.0D);
                for (Entity entity : player.world.getEntitiesWithinAABBExcludingEntity(player, fearArea)) {
                    if (!(entity instanceof EntityMob) || player.world.rand.nextFloat() >= Tales.races.werewolfFearChance) continue;
                    EntityMob mob = (EntityMob) entity;
                    mob.setAttackTarget(null);
                    Vec3d flee = mob.getPositionVector().subtract(player.getPositionVector()).normalize();
                    mob.addVelocity(flee.x * 0.45D, 0.15D, flee.z * 0.45D);
                    mob.velocityChanged = true;
                }
            }
        }
    }

    private static void clearWerewolfJumpBoost(EntityPlayer player) {
        PotionEffect jump = player.getActivePotionEffect(MobEffects.JUMP_BOOST);
        // This was the short, ambient, particle-free Jump Boost supplied by the old
        // Beast Form tick. Physical jump strength remains handled by racialJump().
        if (jump != null && jump.getAmplifier() == 0 && jump.getIsAmbient()
                && !jump.doesShowParticles() && jump.getDuration() <= 80) {
            player.removePotionEffect(MobEffects.JUMP_BOOST);
        }
    }

    private static boolean isFullMoonVisible(EntityPlayer player) {
        return !player.world.isDaytime() && player.world.getMoonPhase() == 0
                && !player.world.isRaining() && player.world.canSeeSky(player.getPosition());
    }

    private static boolean wearingHeavyArmor(EntityPlayer player) {
        for (ItemStack stack : player.inventory.armorInventory) {
            if (!stack.isEmpty() && stack.getItem() instanceof ItemArmor
                    && ((ItemArmor) stack.getItem()).damageReduceAmount >= 6) return true;
        }
        return false;
    }

    private static void sylvanTick(EntityPlayer player) {
        boolean sunlit = cachedBoolean(player, "RacialSylvanSunCheck", 10,
                () -> player.world.canSeeSky(player.getPosition()) && player.world.isDaytime());
        boolean nearWater = cachedBoolean(player, "RacialSylvanWaterCheck", 10,
                () -> player.world.getBlockState(player.getPosition()).getMaterial().isLiquid()
                        || player.world.getBlockState(player.getPosition().down()).getMaterial().isLiquid());
        if ((sunlit || nearWater) && player.getFoodStats().getFoodLevel() != 20) {
            player.getFoodStats().setFoodLevel(20);
        }
        if (RacialData.getFlag(player, ROOTED)) {
            player.motionX = 0.0D; player.motionY = 0.0D; player.motionZ = 0.0D;
            maintainRacialPotion(player, MobEffects.RESISTANCE, 80, 1, true, false);
            if (player.ticksExisted % Math.max(20, Tales.races.sylvanCropGrowthInterval) == 0
                    && player.world.canSeeSky(player.getPosition())) growNearbyCrop(player);
        } else if (sunlit && player.ticksExisted % 100 == 0) {
            player.heal(1.0F);
        }
        if (!RacialData.getFlag(player, ROOTED) && sunlit
                && player.ticksExisted % Math.max(20, Tales.races.sylvanCropGrowthInterval) == 0) growNearbyCrop(player);
    }

    private static boolean cachedBoolean(EntityPlayer player, String key, int intervalTicks,
                                         BooleanSupplier calculation) {
        net.minecraft.nbt.NBTTagCompound data = player.getEntityData();
        String tickKey = key + "Tick";
        String valueKey = key + "Value";
        long now = player.world.getTotalWorldTime();
        long last = data.getLong(tickKey);
        if (!data.hasKey(tickKey) || now < last || now - last >= Math.max(1, intervalTicks)) {
            data.setLong(tickKey, now);
            data.setBoolean(valueKey, calculation.getAsBoolean());
        }
        return data.getBoolean(valueKey);
    }

    private static void maintainRacialPotion(EntityPlayer player, Potion potion, int duration, int amplifier,
                                              boolean ambient, boolean particles) {
        maintainRacialPotion(player, potion, duration, amplifier, ambient, particles,
                Math.min(40, Math.max(1, duration / 2)));
    }

    private static void maintainNightVision(EntityPlayer player, int duration) {
        // Minecraft starts fading night vision during its final ten seconds.
        maintainRacialPotion(player, MobEffects.NIGHT_VISION, duration, 0, true, false,
                Math.max(1, duration - 20));
    }

    private static void maintainRacialPotion(EntityPlayer player, Potion potion, int duration, int amplifier,
                                              boolean ambient, boolean particles, int refreshThreshold) {
        PotionEffect active = player.getActivePotionEffect(potion);
        if (active != null && active.getAmplifier() >= amplifier
                && (active.getAmplifier() > amplifier || active.getDuration() > refreshThreshold)) return;
        player.addPotionEffect(new PotionEffect(potion, duration, amplifier, ambient, particles));
    }

    private static void growNearbyCrop(EntityPlayer player) {
        if (!EntityUtils.canDamageBlocks(player, player.world)) return;
        BlockPos base = player.getPosition();
        for (int tries = 0; tries < 12; tries++) {
            BlockPos pos = base.add(player.world.rand.nextInt(9) - 4, player.world.rand.nextInt(5) - 2,
                    player.world.rand.nextInt(9) - 4);
            IBlockState state = player.world.getBlockState(pos);
            if (state.getBlock() instanceof BlockCrops && state.getValue(BlockCrops.AGE) < 7) {
                player.world.setBlockState(pos, state.withProperty(BlockCrops.AGE, Math.min(7, state.getValue(BlockCrops.AGE) + 1)), 2);
                break;
            }
        }
    }

    private static void frostAuraTick(EntityPlayer player) {
        if (player.ticksExisted % 20 != 0) return;
        freezeNearbyWater(player);
        double radius = Math.max(0.0D, Tales.races.frostAuraRadius);
        AxisAlignedBB area = player.getEntityBoundingBox().grow(radius);
        for (Entity entity : player.world.getEntitiesWithinAABBExcludingEntity(player, area)) {
            if (entity instanceof EntityLivingBase && entity.getDistance(player) <= radius
                    && canRacialAffect(player, entity)) {
                ((EntityLivingBase) entity).addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 80, 2, true, true));
            }
        }
        player.world.spawnParticle(net.minecraft.util.EnumParticleTypes.SNOW_SHOVEL,
                player.posX, player.posY + 1.0D, player.posZ, 0, 0.1D, 0);
        if (player.ticksExisted % 100 == 0 && !payMana(player, Tales.races.frostAuraManaPerFiveSeconds)) {
            RacialData.setFlag(player, FROST_AURA, false);
            if (player instanceof EntityPlayerMP) sync((EntityPlayerMP) player);
        }
    }

    private static void freezeNearbyWater(EntityPlayer player) {
        if (!EntityUtils.canDamageBlocks(player, player.world)) return;
        BlockPos center = player.getPosition();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx * dx + dz * dz > 9) continue;
                BlockPos pos = center.add(dx, -1, dz);
                if (!player.world.isBlockLoaded(pos)) continue;
                IBlockState state = player.world.getBlockState(pos);
                if ((state.getBlock() == Blocks.WATER || state.getBlock() == Blocks.FLOWING_WATER)
                        && state.getValue(net.minecraft.block.BlockLiquid.LEVEL) == 0) {
                    if (player.world.setBlockState(pos, Blocks.FROSTED_ICE.getDefaultState(), 3)) {
                        player.world.scheduleUpdate(pos, Blocks.FROSTED_ICE, 100);
                    }
                }
            }
        }
    }

    private static void enforceDragonEquipment(EntityPlayer player) {
        for (int i = 0; i < player.inventory.armorInventory.size(); i++) {
            ItemStack armor = player.inventory.armorInventory.get(i);
            if (!armor.isEmpty()) {
                ItemStack copy = armor.copy();
                player.inventory.armorInventory.set(i, ItemStack.EMPTY);
                if (!player.inventory.addItemStackToInventory(copy)) player.dropItem(copy, true);
            }
        }
    }

    private static void enforceWerewolfEquipment(EntityPlayer player) {
        // Inventory order is feet, legs, chest, head. Wolf form permits only the first two.
        for (int slot : new int[]{2, 3}) {
            ItemStack armor = player.inventory.armorInventory.get(slot);
            if (armor.isEmpty()) continue;
            ItemStack copy = armor.copy();
            player.inventory.armorInventory.set(slot, ItemStack.EMPTY);
            if (!player.inventory.addItemStackToInventory(copy)) player.dropItem(copy, true);
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Wolf form cannot wear a helmet or chest armor."));
        }
    }

    private static void enforceDragonWeapons(EntityPlayer player) {
        for (EnumHand hand : EnumHand.values()) {
            ItemStack held = player.getHeldItem(hand);
            if (!isRestrictedDragonWeapon(held)) continue;
            ItemStack copy = held.copy();
            player.setHeldItem(hand, ItemStack.EMPTY);
            if (!player.inventory.addItemStackToInventory(copy)) player.dropItem(copy, true);
            player.sendMessage(new net.minecraft.util.text.TextComponentString(
                    "Dragonborn cannot wield swords, axes, or shields."));
        }
    }

    private static boolean isRestrictedDragonWeapon(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item instanceof ItemSword || item instanceof ItemAxe || item instanceof ItemShield;
    }

    private static void endPhase(EntityPlayer player) {
        RacialData.setInt(player, PHASE, 0);
        boolean potionPhasing = player.isPotionActive(TalesEffects.phasing);
        net.minecraft.nbt.NBTTagCompound data = player.getEntityData();
        boolean movementSaved = data.getBoolean(PHASE_MOVEMENT_SAVED);
        boolean originalNoClip = movementSaved && data.getBoolean(PHASE_ORIGINAL_NO_CLIP);
        boolean originalAllowFlying = movementSaved && data.getBoolean(PHASE_ORIGINAL_ALLOW_FLYING);
        boolean originalFlying = movementSaved && data.getBoolean(PHASE_ORIGINAL_FLYING);

        if (potionPhasing) {
            player.noClip = true;
            // If the potion began after racial phasing, let it restore the state that
            // existed before the race ability granted flight.
            if (movementSaved && !data.getBoolean(PHASE_STARTED_WITH_POTION)) {
                astramusfate.wizardry_tales.potion.PhasingEffect.updateSavedMovementState(
                        player, originalNoClip, originalAllowFlying, originalFlying);
            }
        } else {
            player.noClip = movementSaved ? originalNoClip : false;
            boolean abilitiesChanged = movementSaved
                    && (player.capabilities.allowFlying != originalAllowFlying
                    || player.capabilities.isFlying != originalFlying);
            if (movementSaved) {
                player.capabilities.allowFlying = originalAllowFlying;
                player.capabilities.isFlying = originalFlying;
            }
            if (abilitiesChanged && player instanceof EntityPlayerMP) {
                ((EntityPlayerMP) player).sendPlayerAbilities();
            }
            if (!player.noClip) moveOutOfSolid(player);
        }
        clearPhaseMovement(player);
        if (player instanceof EntityPlayerMP) sync((EntityPlayerMP) player);
    }

    private static void moveOutOfSolid(EntityPlayer player) {
        for (int dy = 0; dy <= 8; dy++) {
            AxisAlignedBB box = player.getEntityBoundingBox().offset(0.0D, dy, 0.0D);
            if (player.world.getCollisionBoxes(player, box).isEmpty()) {
                if (dy > 0) player.setPosition(player.posX, player.posY + dy, player.posZ);
                player.setPositionAndUpdate(player.posX, player.posY, player.posZ);
                return;
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void preventInfernalFireDamage(LivingAttackEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer) || !Tales.races.enabled) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        boolean infernal = Race.is(player, Race.infernal);
        boolean succubus = Tales.races.succubusFireImmunity && Race.is(player, Race.succubus);
        if ((!infernal && !succubus) || !isInfernalFireDamage(event.getSource())) return;
        player.extinguish();
        event.setCanceled(true);
    }

    private static boolean isInfernalFireDamage(DamageSource source) {
        return source != null && (source.isFireDamage() || source == DamageSource.LAVA
                || source == DamageSource.HOT_FLOOR);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRaceDamage(LivingHurtEvent event) {
        EntityLivingBase victim = event.getEntityLiving();
        Entity attackerEntity = event.getSource().getTrueSource();
        long now = victim.world.getTotalWorldTime();
        if (attackerEntity instanceof EntityPlayer && Race.is((EntityLivingBase) attackerEntity, Race.angel)
                && !canAngelAttack((EntityPlayer) attackerEntity, victim)) {
            event.setAmount(0.0F);
        }
        if (attackerEntity instanceof EntityLivingBase
                && isFamiliarOf(victim, (EntityLivingBase) attackerEntity, now)) {
            event.setAmount(event.getAmount() * (float) Tales.races.familiarDamageMultiplier);
        }
        if (attackerEntity instanceof EntityLivingBase
                && isFamiliarOf((EntityLivingBase) attackerEntity, victim, now)) {
            event.setCanceled(true);
            return;
        }
        if (!(victim instanceof EntityPlayer) || !Tales.races.enabled) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        String race = Race.get(player);
        DamageSource source = event.getSource();
        Entity attacker = attackerEntity;
        if (attackerEntity instanceof EntityPlayer && Race.is((EntityLivingBase) attackerEntity, Race.vampire)
                && victim instanceof EntityLivingBase
                && (event.getSource().getImmediateSource() == attackerEntity || source.isMagicDamage())) {
            EntityPlayer vampire = (EntityPlayer) attackerEntity;
            if (victim != vampire && victim.isNonBoss()
                    && !victim.getEntityData().getBoolean("wizardry_tales_chant_summon")) {
                markVampireProvoked(vampire, victim);
            }
        }
        if (race.equals(Race.dragonborn)) {
            if (source.isFireDamage()) event.setAmount(event.getAmount() * (float) (1.0D - Tales.races.dragonbornFireResistance));
            else event.setAmount(event.getAmount() * (float) (1.0D - Tales.races.dragonbornDamageResistance));
        } else if (race.equals(Race.infernal)) {
            if (isInfernalFireDamage(source)) event.setAmount(0.0F);
            else if (source == DamageSource.DROWN || source.damageType.toLowerCase(Locale.ROOT).contains("water")) {
                event.setAmount(event.getAmount() * 1.5F);
            } else if (isFrostDamage(source)) {
                event.setAmount(event.getAmount() * (float) Tales.races.infernalFrostDamageMultiplier);
            }
        } else if (race.equals(Race.succubus) && !isInfernalFireDamage(source)) {
            event.setAmount(event.getAmount() * (float) Tales.races.succubusDamageMultiplier);
        } else if (race.equals(Race.frostborn) && source.isFireDamage()) {
            event.setAmount(event.getAmount() * (float) Tales.races.frostbornFireDamageMultiplier);
        } else if (race.equals(Race.sylvan) && source.isFireDamage()) {
            event.setAmount(event.getAmount() * 1.5F);
        } else if (race.equals(Race.shadow)) {
            event.setAmount(event.getAmount() * (float) Tales.races.shadowDamageMultiplier);
        } else if (race.equals(Race.stoneborn) && !source.isMagicDamage()) {
            event.setAmount(event.getAmount() * 0.75F);
        } else if (race.equals(Race.crystallian)) {
            event.setAmount(event.getAmount() * (source.isMagicDamage() ? 0.75F : 1.5F));
        } else if (race.equals(Race.forest_fairy)
                && (source.isMagicDamage() && (source.damageType.toLowerCase(Locale.ROOT).contains("lightning")
                || source.damageType.toLowerCase(Locale.ROOT).contains("earth")))) {
            event.setAmount(event.getAmount() * 0.5F);
        }
        if (race.equals(Race.angel) && source.isMagicDamage()
                && source.damageType.toLowerCase(Locale.ROOT).contains("radiant")) {
            event.setAmount(0.0F);
        }
        if (race.equals(Race.angel) && Tales.races.angelOrdinaryDamageImmunity
                && !source.isMagicDamage() && !source.isDamageAbsolute()) event.setAmount(0.0F);
        if (race.equals(Race.lich) && source.isMagicDamage()) event.setAmount(event.getAmount() * 0.25F);
        if (race.equals(Race.lich) && !source.isMagicDamage()) event.setAmount(event.getAmount() * 1.5F);
        if (race.equals(Race.frostborn) && isFrostDamage(source)) event.setAmount(0.0F);

        if (race.equals(Race.crystallian) && source.isMagicDamage() && attacker instanceof EntityLivingBase
                && !source.damageType.startsWith("wizardry_tales_reflected")) {
            float reflected = event.getAmount() * 0.25F;
            ((EntityLivingBase) attacker).attackEntityFrom(new net.minecraft.util.EntityDamageSource("wizardry_tales_reflected", player).setMagicDamage(), reflected);
        }
    }

    @SubscribeEvent
    public static void onMeleeDamage(LivingDamageEvent event) {
        if (!(event.getSource().getTrueSource() instanceof EntityPlayer)) return;
        EntityPlayer attacker = (EntityPlayer) event.getSource().getTrueSource();
        if (attacker.world.isRemote) return;
        boolean directMelee = event.getSource().getImmediateSource() == attacker && !event.getSource().isMagicDamage();
        if (directMelee && event.getAmount() > 0.0F && Race.is(attacker, Race.vampire)
                && event.getEntityLiving() != attacker) {
            attacker.heal(Math.max(0.0F, event.getAmount() * (float) Tales.races.vampireLifestealFraction));
            if (!RacialData.getFlag(attacker, "VampireAwakened")) {
                RacialData.setFlag(attacker, "VampireAwakened", true);
                RacialData.setFlag(attacker, VAMPIRE, true);
                attacker.sendMessage(new net.minecraft.util.text.TextComponentString(
                        "Vampire state awakened. Your magic is twice as potent; each successful spell costs 1 HP (half a heart). Use your racial ability key to switch it off."));
                if (attacker instanceof EntityPlayerMP) sync((EntityPlayerMP) attacker);
            }
            EntityLivingBase target = event.getEntityLiving();
            if (target instanceof EntityPlayer) {
                EntityPlayer targetPlayer = (EntityPlayer) target;
                if (!Tales.races.requireFamiliarConsent || RacialData.getFlag(targetPlayer, "AllowFamiliar")) {
                    bindFamiliar(attacker, targetPlayer);
                }
            } else if (target.getEntityData().getBoolean("wizardry_tales_chant_summon") && target.isNonBoss()) {
                bindFamiliar(attacker, target);
            }
        }
        if (directMelee && Race.is(attacker, Race.angel) && !canAngelAttack(attacker, event.getEntityLiving())) {
            event.setAmount(0.0F);
        }
        if (directMelee && Race.is(attacker, Race.shadow)) event.setAmount(event.getAmount() * 0.7F);
    }

    private static void bindFamiliar(EntityLivingBase master, EntityLivingBase familiar) {
        familiar.getEntityData().setString(FAMILIAR_MASTER, master.getUniqueID().toString());
        familiar.getEntityData().setLong(FAMILIAR_UNTIL,
                master.world.getTotalWorldTime() + Math.max(20, Tales.races.familiarDurationTicks));
    }

    private static boolean isFamiliarOf(EntityLivingBase familiar, EntityLivingBase master, long now) {
        String masterId = familiar.getEntityData().getString(FAMILIAR_MASTER);
        long until = familiar.getEntityData().getLong(FAMILIAR_UNTIL);
        if (until <= now) {
            familiar.getEntityData().removeTag(FAMILIAR_MASTER);
            familiar.getEntityData().removeTag(FAMILIAR_UNTIL);
            return false;
        }
        return master.getUniqueID().toString().equals(masterId);
    }

    @SubscribeEvent
    public static void onAttackTarget(LivingSetAttackTargetEvent event) {
        if (event.getTarget() instanceof EntityPlayer && event.getEntityLiving() instanceof EntityEnderman
                && Race.is((EntityPlayer) event.getTarget(), Race.voidborn)) {
            ((EntityEnderman) event.getEntityLiving()).setAttackTarget(null);
            return;
        }
        if (!(event.getTarget() instanceof EntityPlayer) || !(event.getEntityLiving() instanceof EntityMob)) return;
        EntityPlayer target = (EntityPlayer) event.getTarget();
        if (!Race.is(target, Race.vampire)) return;
        long until = event.getEntityLiving().getEntityData().getLong("VampireProvokedUntil");
        String provokedMaster = event.getEntityLiving().getEntityData().getString("VampireProvokedMaster");
        boolean provoked = target.getUniqueID().toString().equals(provokedMaster)
                && target.world.getTotalWorldTime() <= until;
        if (!provoked && event.getEntityLiving() instanceof EntityCreature
                && event.getEntityLiving().isNonBoss()
                && !event.getEntityLiving().getEntityData().getBoolean("wizardry_tales_chant_summon")) {
            ((EntityCreature) event.getEntityLiving()).setAttackTarget(null);
        }
    }

    private static void markVampireProvoked(EntityPlayer vampire, EntityLivingBase attacker) {
        long until = vampire.world.getTotalWorldTime() + 600L;
        attacker.getEntityData().setLong("VampireProvokedUntil", until);
        attacker.getEntityData().setString("VampireProvokedMaster", vampire.getUniqueID().toString());
    }

    @SubscribeEvent
    public static void onVampireAttacked(LivingDamageEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayer && event.getSource().getTrueSource() instanceof EntityLivingBase) {
            EntityPlayer player = (EntityPlayer) event.getEntityLiving();
            if (Race.is(player, Race.vampire) && event.getSource().getTrueSource() instanceof EntityLivingBase) {
                markVampireProvoked(player, (EntityLivingBase) event.getSource().getTrueSource());
            }
        }
    }

    @SubscribeEvent
    public static void onAngelAttack(AttackEntityEvent event) {
        if (Race.is(event.getEntityPlayer(), Race.angel) && event.getTarget() instanceof EntityLivingBase
                && !canAngelAttack(event.getEntityPlayer(), (EntityLivingBase) event.getTarget())) event.setCanceled(true);
        if (Race.is(event.getEntityPlayer(), Race.dragonborn)
                && (isRestrictedDragonWeapon(event.getEntityPlayer().getHeldItemMainhand())
                || isRestrictedDragonWeapon(event.getEntityPlayer().getHeldItemOffhand()))) event.setCanceled(true);
    }

    private static boolean canAngelAttack(EntityPlayer angel, EntityLivingBase target) {
        if (target instanceof EntityPlayer && ((EntityPlayer) target).isPotionActive(WizardryPotions.curse_of_undeath)) {
            return Tales.races.angelCanAttackCursedPlayers;
        }
        return Race.isUndead(target);
    }

    private static boolean isFrostDamage(DamageSource source) {
        if (source == null) return false;
        String name = source.damageType.toLowerCase(Locale.ROOT);
        return name.contains("frost") || name.contains("ice") || name.contains("cold");
    }

    private static boolean canRacialAffect(EntityPlayer caster, Entity target) {
        if (!(target instanceof EntityPlayer) || target == caster) return true;
        net.minecraft.server.MinecraftServer server = caster.world.getMinecraftServer();
        return server == null || server.isPVPEnabled();
    }

    @SubscribeEvent
    public static void onRaceFall(LivingFallEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (Race.is(player, Race.voidborn) || Race.is(player, Race.zephyr)
                || Race.is(player, Race.shadow) && RacialData.getInt(player, PHASE) > 0) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void preventShadowSuffocation(LivingAttackEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayer && event.getSource() == DamageSource.IN_WALL) {
            EntityPlayer player = (EntityPlayer) event.getEntityLiving();
            if (Race.is(player, Race.shadow) && RacialData.getInt(player, PHASE) > 0) event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void ignoreShadowPhaseCollisions(GetCollisionBoxesEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof EntityPlayer && Tales.races.enabled
                && Race.is((EntityPlayer) entity, Race.shadow)
                && RacialData.getInt((EntityPlayer) entity, PHASE) > 0) {
            // noClip alone does not remove the collision boxes used by movement
            // validation. Clear them only while the racial phase is active.
            event.getCollisionBoxesList().clear();
        }
    }

    @SubscribeEvent
    public static void racialJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (Race.is(player, Race.werewolf) && RacialData.getFlag(player, BEAST)) {
            player.motionY *= 1.35D;
            player.velocityChanged = true;
        } else if (Race.is(player, Race.stoneborn)) {
            player.motionY *= 0.65D;
            player.velocityChanged = true;
        }
    }

    @SubscribeEvent
    public static void onPlayerFood(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer) || !(event.getItem().getItem() instanceof ItemFood)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        String race = Race.get(player);
        if ((race.equals(Race.dragonborn) || race.equals(Race.werewolf)) && !isMeat(event.getItem())) {
            event.setCanceled(true);
            if (!player.world.isRemote) {
                player.addPotionEffect(new PotionEffect(MobEffects.HUNGER, 100, 0));
                player.sendMessage(new net.minecraft.util.text.TextComponentString("Your race can only digest meat."));
            }
        }
    }

    private static boolean isMeat(ItemStack stack) {
        String id = String.valueOf(stack.getItem().getRegistryName()).toLowerCase(Locale.ROOT);
        return id.contains("beef") || id.contains("pork") || id.contains("chicken") || id.contains("mutton")
                || id.contains("rabbit") || id.contains("fish") || id.contains("salmon") || stack.getItem() == Items.ROTTEN_FLESH;
    }

    @SubscribeEvent
    public static void dragonbornDeathRing(LivingDeathEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer) || event.getEntityLiving().world.isRemote
                || !Tales.races.enabled || !Race.is((EntityLivingBase) event.getEntityLiving(), Race.dragonborn)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        double radius = Math.max(1.0D, Tales.races.dragonDeathFireRadius);
        int burnTicks = Math.max(0, Tales.races.dragonDeathFireDurationTicks);
        net.minecraft.util.math.Vec3d centre = player.getPositionVector();
        AxisAlignedBB bounds = new AxisAlignedBB(centre.x - radius, centre.y - 1.0D, centre.z - radius,
                centre.x + radius, centre.y + 3.0D, centre.z + radius);
        for (Entity entity : player.world.getEntitiesWithinAABBExcludingEntity(player, bounds)) {
            if (!(entity instanceof EntityLivingBase) || !entity.isEntityAlive() || !canRacialAffect(player, entity)) continue;
            double dx = entity.posX - centre.x, dz = entity.posZ - centre.z;
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (Math.abs(distance - radius) > 1.25D) continue;
            if (burnTicks > 0) entity.setFire(Math.max(1, burnTicks / 20));
            if (Tales.races.dragonDeathFireDamage > 0.0D) {
                entity.attackEntityFrom(DamageSource.IN_FIRE, (float) Tales.races.dragonDeathFireDamage);
            }
        }
        if (player.world instanceof net.minecraft.world.WorldServer) {
            net.minecraft.world.WorldServer serverWorld = (net.minecraft.world.WorldServer) player.world;
            for (int i = 0; i < 32; i++) {
                double angle = (Math.PI * 2.0D * i) / 32.0D;
                double x = centre.x + Math.cos(angle) * radius;
                double z = centre.z + Math.sin(angle) * radius;
                serverWorld.spawnParticle(net.minecraft.util.EnumParticleTypes.FLAME, true, x, centre.y + 0.1D, z,
                        2, 0.08D, 0.15D, 0.08D, 0.015D);
            }
        }
        player.world.playSound(null, player.getPosition(), SoundEvents.ITEM_FIRECHARGE_USE,
                SoundCategory.PLAYERS, 1.0F, 0.7F);
    }

    @SubscribeEvent
    public static void onBow( net.minecraftforge.event.entity.player.ArrowLooseEvent event) {
        if (Race.is(event.getEntityPlayer(), Race.shadow)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onSleep(PlayerSleepInBedEvent event) {
        if (Race.is(event.getEntityPlayer(), Race.lich)) event.setResult(EntityPlayer.SleepResult.OTHER_PROBLEM);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void lichDeath(LivingDeathEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer) || !Race.is(event.getEntityLiving(), Race.lich)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.world.isRemote || player.world.getTotalWorldTime()
                < player.getEntityData().getLong("LichSurvivalCooldownUntil")) return;
        int levels = Math.max(1, Tales.races.lichExperienceLevels);
        if (player.experienceLevel < levels) return;
        player.addExperienceLevel(-levels);
        player.setHealth((float) Math.min(player.getMaxHealth(), Tales.races.lichSurvivalHealth));
        player.getEntityData().setLong("LichSurvivalCooldownUntil", player.world.getTotalWorldTime()
                + Math.max(0, Tales.races.lichSurvivalCooldownTicks));
        player.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 100, 1, true, true));
        player.world.playSound(null, player.getPosition(), SoundEvents.ITEM_TOTEM_USE, SoundCategory.PLAYERS, 1.0F, 0.7F);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void lichRespawn(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        event.getEntityPlayer().getEntityData().removeTag("LichSurvivalCooldownUntil");
    }

    @SubscribeEvent
    public static void magicalCast(SpellCastEvent.Post event) {
        if (event.getCaster() instanceof EntityPlayer && !event.getWorld().isRemote) successfulMagicalCast((EntityPlayer) event.getCaster());
    }

    public static void successfulMagicalCast(EntityPlayer player) {
        if (player == null || player.world.isRemote || !Race.is(player, Race.vampire) || !RacialData.getFlag(player, VAMPIRE)) return;
        player.attackEntityFrom(DamageSource.MAGIC, 1.0F);
    }

    public static boolean canCastMagic(EntityPlayer player) {
        return player == null || !Tales.races.enabled || !Tales.races.isRaceEnabled(Race.get(player)) || !Race.is(player, Race.werewolf)
                || !RacialData.getFlag(player, BEAST);
    }

    public static void onRaceChanged(EntityPlayer player, String oldRace, String newRace) {
        if (player == null || player.world.isRemote) return;
        if (!Race.werewolf.equals(newRace)) RacialData.setFlag(player, BEAST, false);
        if (!Race.dragonborn.equals(newRace)) RacialData.setFlag(player, WINGS, false);
        if (!Race.vampire.equals(newRace)) RacialData.setFlag(player, VAMPIRE, false);
        if (!Race.shadow.equals(newRace) && RacialData.getInt(player, PHASE) > 0) endPhase(player);
        if (!Race.shadow.equals(newRace)) updateShadowDarkInvisibility(player, false);
        if (!Race.infernal.equals(newRace)) RacialData.setFlag(player, FLAME, false);
        if (!Race.sylvan.equals(newRace)) RacialData.setFlag(player, ROOTED, false);
        if (!Race.frostborn.equals(newRace)) RacialData.setFlag(player, FROST_AURA, false);
        if (!Race.is(player, Race.angel) && !Race.is(player, Race.forest_fairy) && !Race.is(player, Race.dragonborn)) updateFlight(player, false);
        if (!Race.shadow.equals(newRace)) player.noClip = player.isPotionActive(TalesEffects.phasing);
        applyRacialManaMultiplier(player);
        RaceStatsListener.tick(player);
        if (player instanceof EntityPlayerMP) sync((EntityPlayerMP) player);
    }

    private static void applyRacialManaMultiplier(EntityPlayer player) {
        ISoul soul = Mana.getSoul(player);
        if (soul == null) return;
        double oldFactor = RacialData.getDouble(player, RACIAL_MANA_FACTOR);
        if (oldFactor < 0.01D) oldFactor = 1.0D;
        double storedBase = RacialData.getDouble(player, RACIAL_MANA_BASE);
        double expectedOldMaximum = Math.min(Tales.mp.max, storedBase * oldFactor);
        double base = storedBase > 0.0D ? storedBase : soul.getMaxMP() / oldFactor;
        if (storedBase > 0.0D && Math.abs(soul.getMaxMP() - expectedOldMaximum) > 0.01D) {
            // Account for mana progression or an administrator changing max mana while the race was active.
            base = soul.getMaxMP() / oldFactor;
        }
        double nextFactor = Tales.races.enabled && Race.is(player, Race.aetherborn)
                ? Math.max(1.0D, Tales.races.aetherbornMaxManaMultiplier) : 1.0D;
        double maximum = Math.min(Tales.mp.max, base * nextFactor);
        soul.setMaxMP(player, maximum);
        if (soul.getMP() > maximum) soul.setMP(player, maximum);
        RacialData.setDouble(player, RACIAL_MANA_FACTOR, nextFactor);
        RacialData.setDouble(player, RACIAL_MANA_BASE, base);
    }

    @SubscribeEvent
    public static void racialLogin(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.player instanceof EntityPlayerMP)) return;
        EntityPlayer player = event.player;
        if (!Tales.races.isRaceEnabled(Race.get(player))) Race.set(player, Race.human);
        applyRacialManaMultiplier(player);
        RaceStatsListener.tick(player);
        sync((EntityPlayerMP) player);
    }
}
