package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketMute;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber
public final class ChantPowerEvents {
    private ChantPowerEvents() {
    }

    /** Cancels sounds whose source entity is muted, including player-triggered block sounds. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void silenceAttributedSounds(PlaySoundAtEntityEvent event) {
        if (event.getEntity() instanceof EntityPlayer) {
            SoundEvent playerSound = event.getSound();
            boolean death = playerSound == SoundEvents.ENTITY_PLAYER_DEATH;
            boolean hurt = playerSound == SoundEvents.ENTITY_PLAYER_HURT;
            ResourceLocation soundId = playerSound == null ? null : SoundEvent.REGISTRY.getNameForObject(playerSound);
            boolean attack = soundId != null && soundId.getResourcePath().startsWith("entity.player.attack.");
            if (attack) {
                SoundEvent formSound = ChantAdvancedPower.getTransformedFormAttackSound(
                        (EntityLivingBase) event.getEntity());
                if (formSound != null) event.setSound(formSound);
            } else if (death || hurt) {
                SoundEvent formSound = ChantAdvancedPower.getTransformedFormSound(
                        (EntityLivingBase) event.getEntity(), death);
                if (formSound != null) event.setSound(formSound);
            }
        }
        if (event.getEntity() != null && event.getEntity().isSilent()) {
            event.setSound(null);
        }
    }

    @SubscribeEvent
    public static void expireSize(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        ChantPower.updateSize(entity);
        if (!entity.world.isRemote && entity instanceof EntityPlayer) {
            ChantPower.restoreExpiredEnchantments((EntityPlayer) entity);
        }
        BlendInManager.tick(entity);
        if (!entity.world.isRemote && entity.getEntityData().hasKey(ChantPower.SILENCE_UNTIL)
                && entity.getEntityData().getLong(ChantPower.SILENCE_UNTIL) <= entity.world.getTotalWorldTime()) {
            entity.setSilent(entity.getEntityData().getBoolean(ChantPower.SILENCE_WAS_SILENT));
            entity.getEntityData().removeTag(ChantPower.SILENCE_UNTIL);
            entity.getEntityData().removeTag(ChantPower.SILENCE_WAS_SILENT);
            PacketMagic.net.sendToDimension(new PacketMute(entity.getEntityId(),
                    entity.world.provider.getDimension(), 0), entity.world.provider.getDimension());
        }
        if (entity.world != null && entity.getEntityData().hasKey(ChantPower.SIZE_UNTIL)
                && entity.getEntityData().getLong(ChantPower.SIZE_UNTIL) <= entity.world.getTotalWorldTime()) {
            ChantPower.expireSize(entity);
        }
    }

    @SubscribeEvent
    public static void reduceGrowthFallDamage(LivingFallEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity != null && entity.world != null && !entity.world.isRemote
                && entity.getEntityData().getLong(ChantPower.GROWTH_UNTIL) > entity.world.getTotalWorldTime()) {
            event.setDistance(event.getDistance() * 0.65F);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void enforceTransformEntityDimensions(LivingEvent.LivingUpdateEvent event) {
        ChantAdvancedPower.enforceTransformDimensions(event.getEntityLiving(), false);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void enforceTransformPlayerDimensions(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ChantAdvancedPower.enforceTransformDimensions(event.player, true);
        }
    }
}
