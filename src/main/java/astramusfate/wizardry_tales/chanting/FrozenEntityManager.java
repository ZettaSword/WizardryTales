package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import electroblob.wizardry.registry.WizardryPotions;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;

/** Server-authoritative movement lock and damage vulnerability for Chanting Freeze. */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public final class FrozenEntityManager {
    private static final String UNTIL = "wizardry_tales_chant_frozen_until";
    private static final String ANCHOR_X = "wizardry_tales_chant_frozen_x";
    private static final String ANCHOR_Y = "wizardry_tales_chant_frozen_y";
    private static final String ANCHOR_Z = "wizardry_tales_chant_frozen_z";

    private FrozenEntityManager() { }

    public static boolean freeze(EntityLivingBase target, int durationTicks, int amplifier) {
        if (target == null || target.world == null || target.world.isRemote || !target.isEntityAlive()) return false;
        NBTTagCompound data = target.getEntityData();
        long now = target.world.getTotalWorldTime();
        long previousExpiry = data.getLong(UNTIL);
        if (!data.hasKey(UNTIL) || previousExpiry <= now) {
            data.setDouble(ANCHOR_X, target.posX);
            data.setDouble(ANCHOR_Y, target.posY);
            data.setDouble(ANCHOR_Z, target.posZ);
        }
        data.setLong(UNTIL, Math.max(previousExpiry, now + Math.max(1, durationTicks)));
        int remaining = (int) Math.min(Integer.MAX_VALUE, data.getLong(UNTIL) - now);
        PotionEffect current = target.getActivePotionEffect(WizardryPotions.frost);
        int effectDuration = Math.max(remaining, current == null ? 0 : current.getDuration());
        int effectAmplifier = Math.max(Math.max(0, amplifier), current == null ? 0 : current.getAmplifier());
        target.addPotionEffect(new PotionEffect(WizardryPotions.frost, effectDuration,
                effectAmplifier, false, false));
        lock(target, data);
        return true;
    }

    public static boolean isFrozen(EntityLivingBase entity) {
        if (entity == null || entity.world == null || entity.world.isRemote) return false;
        NBTTagCompound data = entity.getEntityData();
        long until = data.getLong(UNTIL);
        if (!data.hasKey(UNTIL) || until <= entity.world.getTotalWorldTime()) {
            clear(entity, data);
            return false;
        }
        return true;
    }

    /** Clears both the movement lock and the frost effect applied by Chanting Freeze. */
    public static boolean unfreeze(EntityLivingBase entity) {
        if (entity == null || entity.world == null || entity.world.isRemote) return false;
        NBTTagCompound data = entity.getEntityData();
        boolean hadFreezeState = data.hasKey(UNTIL)
                || entity.isPotionActive(WizardryPotions.frost);
        clear(entity, data);
        entity.removePotionEffect(WizardryPotions.frost);
        return hadFreezeState;
    }

    private static void lock(EntityLivingBase living, NBTTagCompound data) {
        living.setPosition(data.getDouble(ANCHOR_X), data.getDouble(ANCHOR_Y), data.getDouble(ANCHOR_Z));
        living.motionX = 0.0D;
        living.motionY = 0.0D;
        living.motionZ = 0.0D;
        living.fallDistance = 0.0F;
        living.isAirBorne = false;
        if (living instanceof EntityLiving) ((EntityLiving) living).getNavigator().clearPath();
    }

    private static void clear(EntityLivingBase entity, NBTTagCompound data) {
        data.removeTag(UNTIL);
        data.removeTag(ANCHOR_X);
        data.removeTag(ANCHOR_Y);
        data.removeTag(ANCHOR_Z);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void lockFrozenEntities(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world == null || event.world.isRemote) return;
        long now = event.world.getTotalWorldTime();
        for (Entity entity : new ArrayList<>(event.world.loadedEntityList)) {
            if (!(entity instanceof EntityLivingBase)) continue;
            EntityLivingBase living = (EntityLivingBase) entity;
            NBTTagCompound data = living.getEntityData();
            if (data.hasKey(UNTIL) && data.getLong(UNTIL) > now) lock(living, data);
            else if (data.hasKey(UNTIL)) clear(living, data);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void increaseFrozenDamage(LivingHurtEvent event) {
        EntityLivingBase target = event.getEntityLiving();
        if (target.world.isRemote || !isFrozen(target) || event.getAmount() <= 0.0F) return;
        double multiplier = Math.max(1.0D, Math.min(5.0D, Tales.chanting.frozenEntityDamageMultiplier));
        event.setAmount((float) Math.min(Float.MAX_VALUE, event.getAmount() * multiplier));
    }
}
