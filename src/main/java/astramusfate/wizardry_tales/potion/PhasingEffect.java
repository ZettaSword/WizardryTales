package astramusfate.wizardry_tales.potion;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.api.wizardry.Race;
import astramusfate.wizardry_tales.api.wizardry.RacialData;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.registry.TalesEffects;
import electroblob.wizardry.potion.PotionMagicEffect;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.GetCollisionBoxesEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Lets the player pass through blocks without granting flight. */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public class PhasingEffect extends PotionMagicEffect {
    private static final String ACTIVE = "wizardry_tales_phasing_active";
    private static final String ORIGINAL_NO_CLIP = "wizardry_tales_phasing_original_no_clip";
    private static final String ORIGINAL_ALLOW_FLYING = "wizardry_tales_phasing_original_allow_flying";
    private static final String ORIGINAL_FLYING = "wizardry_tales_phasing_original_flying";
    private static final String FLIGHT_STATE_MIGRATED = "wizardry_tales_phasing_flight_state_migrated";
    private static final String FLIGHT_ABILITY_SAVED = "wizardry_tales_phasing_flight_ability_saved";
    private static final String FLIGHT_GRANTED = "wizardry_tales_phasing_flight_granted";
    private static final String ADDED_NIGHT_VISION = "wizardry_tales_phasing_added_night_vision";

    public PhasingEffect() {
        super(true, 0x76E34E,
                new ResourceLocation(WizardryTales.MODID, "textures/potions/phasing.png"));
        setPotionName("potion." + WizardryTales.MODID + ":phasing");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (!(entity instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) entity;
        NBTTagCompound data = player.getEntityData();
        if (!data.getBoolean(ACTIVE)) {
            data.setBoolean(ACTIVE, true);
            data.setBoolean(ORIGINAL_NO_CLIP, player.noClip);
            // Mark new effects so migration does not mistake them for the old
            // implementation, which forced flight active immediately.
            data.setBoolean(FLIGHT_STATE_MIGRATED, true);
        }

        // Keep both sides in no-clip mode. The server otherwise rolls horizontal
        // movement packets back when the player enters a wall. ORIGINAL_NO_CLIP
        // was captured before this effect and is restored on expiry.
        player.noClip = true;
        player.onGround = false;
        player.fallDistance = 0.0F;
        if (player.world.isRemote) return;

        if (!data.getBoolean(FLIGHT_ABILITY_SAVED)) {
            // If a legacy effect was active across an update, first undo its
            // forced flight and then capture the player's true starting state.
            if (!data.getBoolean(FLIGHT_STATE_MIGRATED)) restoreLegacyFlight(player, data);
            data.setBoolean(ORIGINAL_ALLOW_FLYING, player.capabilities.allowFlying);
            data.setBoolean(ORIGINAL_FLYING, player.capabilities.isFlying);
            data.setBoolean(FLIGHT_GRANTED, !player.capabilities.allowFlying);
            data.setBoolean(FLIGHT_ABILITY_SAVED, true);
            data.setBoolean(FLIGHT_STATE_MIGRATED, true);
        }

        // Phasing includes controlled creative-style flight so the player can
        // move freely through blocks instead of falling through them. Starting
        // flight clears any downward/upward momentum once; normal jump/sneak
        // input then controls vertical movement without an automatic lift.
        boolean abilitiesChanged = !player.capabilities.allowFlying || !player.capabilities.isFlying;
        // Phasing should hover when neither vertical control is held. The client
        // applies jump/sneak movement locally and sends the resulting position.
        player.motionY = 0.0D;
        player.capabilities.allowFlying = true;
        player.capabilities.isFlying = true;
        if (abilitiesChanged) syncAbilities(player);

        maintainNightVision(player, data);
    }

    private static void maintainNightVision(EntityPlayer player, NBTTagCompound data) {
        PotionEffect phasing = player.getActivePotionEffect(TalesEffects.phasing);
        if (phasing == null) return;
        PotionEffect nightVision = player.getActivePotionEffect(MobEffects.NIGHT_VISION);
        if (nightVision == null) {
            data.setBoolean(ADDED_NIGHT_VISION, true);
            player.addPotionEffect(new PotionEffect(MobEffects.NIGHT_VISION,
                    phasing.getDuration(), 0, false, false));
        } else if (data.getBoolean(ADDED_NIGHT_VISION)
                && nightVision.getDuration() < phasing.getDuration() - 1) {
            player.addPotionEffect(new PotionEffect(MobEffects.NIGHT_VISION,
                    phasing.getDuration(), 0, false, false));
        }
    }

    /** Cleanup runs after potion removal on both sides, including commands and milk. */
    @SubscribeEvent
    public static void restoreWhenExpired(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity instanceof EntityPlayer && !entity.isPotionActive(TalesEffects.phasing)) {
            restore((EntityPlayer) entity);
        }
    }

    @SubscribeEvent
    public static void preventSuffocation(LivingAttackEvent event) {
        if (event.getSource() == DamageSource.IN_WALL
                && event.getEntityLiving().isPotionActive(TalesEffects.phasing)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void preventFallDamage(LivingFallEvent event) {
        if (event.getEntityLiving().isPotionActive(TalesEffects.phasing)) {
            event.setDamageMultiplier(0.0F);
        }
    }

    @SubscribeEvent
    public static void preventWorldInteraction(PlayerInteractEvent event) {
        if (event.isCancelable() && event.getEntityPlayer().isPotionActive(TalesEffects.phasing)) {
            event.setCanceled(true);
        }
    }

    /** Keeps server movement validation consistent with the client's no-clip phase state. */
    @SubscribeEvent
    public static void ignorePhasingCollisions(GetCollisionBoxesEvent event) {
        if (event.getEntity() instanceof EntityPlayer
                && ((EntityPlayer) event.getEntity()).isPotionActive(TalesEffects.phasing)) {
            // noClip bypasses local entity movement collisions, but the world still
            // supplies collision boxes during server movement validation unless cleared.
            event.getCollisionBoxesList().clear();
        }
    }

    private static void restore(EntityPlayer player) {
        NBTTagCompound data = player.getEntityData();
        if (!data.getBoolean(ACTIVE)) return;

        boolean racialPhaseStillActive = Tales.races.enabled && Race.is(player, Race.shadow)
                && RacialData.getInt(player, "PhaseTicks") > 0;
        if (racialPhaseStillActive && !player.world.isRemote) {
            astramusfate.wizardry_tales.events.RacialMechanics.updatePhaseRestoreStateFromPotion(player,
                    data.getBoolean(ORIGINAL_NO_CLIP), data.getBoolean(ORIGINAL_ALLOW_FLYING),
                    data.getBoolean(ORIGINAL_FLYING));
        }
        player.noClip = racialPhaseStillActive || data.getBoolean(ORIGINAL_NO_CLIP);
        if (!racialPhaseStillActive && !player.noClip
                && !player.world.getCollisionBoxes(player, player.getEntityBoundingBox()).isEmpty()) {
            for (int offset = 1; offset <= 3; offset++) {
                if (player.world.getCollisionBoxes(player,
                        player.getEntityBoundingBox().offset(0.0D, offset, 0.0D)).isEmpty()) {
                    player.setPosition(player.posX, player.posY + offset, player.posZ);
                    break;
                }
            }
        }

        if (!player.world.isRemote) {
            // Restore both flight flags, including when the player already had
            // flight permission (for example creative mode) but was not flying
            // before phasing began.
            if (data.getBoolean(FLIGHT_ABILITY_SAVED)
                    || !data.getBoolean(FLIGHT_STATE_MIGRATED)) {
                restoreLegacyFlight(player, data);
            }
            if (data.getBoolean(ADDED_NIGHT_VISION)) {
                player.removePotionEffect(MobEffects.NIGHT_VISION);
            }
        }

        data.removeTag(ACTIVE);
        data.removeTag(ORIGINAL_NO_CLIP);
        data.removeTag(ORIGINAL_ALLOW_FLYING);
        data.removeTag(ORIGINAL_FLYING);
        data.removeTag(FLIGHT_STATE_MIGRATED);
        data.removeTag(FLIGHT_ABILITY_SAVED);
        data.removeTag(FLIGHT_GRANTED);
        data.removeTag(ADDED_NIGHT_VISION);
    }

    /** Lets the racial phase hand movement cleanup to an already-running potion phase. */
    public static void updateSavedMovementState(EntityPlayer player, boolean noClip,
                                                boolean allowFlying, boolean flying) {
        if (player == null) return;
        NBTTagCompound data = player.getEntityData();
        data.setBoolean(ORIGINAL_NO_CLIP, noClip);
        data.setBoolean(ORIGINAL_ALLOW_FLYING, allowFlying);
        data.setBoolean(ORIGINAL_FLYING, flying);
        data.setBoolean(ACTIVE, true);
        data.setBoolean(FLIGHT_ABILITY_SAVED, true);
        data.setBoolean(FLIGHT_STATE_MIGRATED, true);
    }

    private static void restoreLegacyFlight(EntityPlayer player, NBTTagCompound data) {
        boolean changed = player.capabilities.allowFlying != data.getBoolean(ORIGINAL_ALLOW_FLYING)
                || player.capabilities.isFlying != data.getBoolean(ORIGINAL_FLYING);
        player.capabilities.allowFlying = data.getBoolean(ORIGINAL_ALLOW_FLYING);
        player.capabilities.isFlying = data.getBoolean(ORIGINAL_FLYING);
        if (changed) syncAbilities(player);
    }

    private static void syncAbilities(EntityPlayer player) {
        if (player instanceof EntityPlayerMP) {
            ((EntityPlayerMP) player).sendPlayerAbilities();
        }
    }
}
