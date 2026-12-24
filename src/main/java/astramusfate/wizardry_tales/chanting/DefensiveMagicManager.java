package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.entity.construct.EntityChantShieldVisual;
import electroblob.wizardry.util.AllyDesignationSystem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.List;
import java.util.UUID;

/** Server-side interception and damage rules for the sustained Shield and Reflect fields. */
public final class DefensiveMagicManager {
    private static final String REFLECTED_UNTIL = "wizardry_tales_reflected_projectile_until";

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onProjectileImpact(ProjectileImpactEvent event) {
        if (event == null || event.getEntity() == null || event.getEntity().world.isRemote
                || !(event.getEntity() instanceof IProjectile)
                || event.getRayTraceResult() == null
                || !(event.getRayTraceResult().entityHit instanceof EntityLivingBase)) return;
        Entity projectile = event.getEntity();
        EntityLivingBase target = (EntityLivingBase) event.getRayTraceResult().entityHit;
        NBTTagCompound data = target.getEntityData();
        long now = target.world.getTotalWorldTime();
        boolean reflect = active(data, ChantAdvancedPower.REFLECT_UNTIL, now);
        boolean shield = active(data, ChantAdvancedPower.SHIELD_UNTIL, now);
        if (!reflect && !shield) return;
        if (projectile.getEntityData().getLong(REFLECTED_UNTIL) > now) return;

        Vec3d impact = event.getRayTraceResult().hitVec == null
                ? projectile.getPositionVector() : event.getRayTraceResult().hitVec;
        if (reflect && reflect(projectile, target, impact,
                Math.max(1, data.getInteger(ChantAdvancedPower.REFLECT_RADIUS)))) {
            event.setCanceled(true);
            ChantAdvancedPower.showFieldImpact(target, true, impact);
        } else if (shield && shieldBlocksDamage(data, projectile, target)) {
            event.setCanceled(true);
            projectile.setDead();
            ChantAdvancedPower.showFieldImpact(target, false, impact);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLivingHurt(LivingHurtEvent event) {
        if (event == null || event.getEntityLiving() == null || event.getEntityLiving().world.isRemote) return;
        EntityLivingBase target = event.getEntityLiving();
        NBTTagCompound data = target.getEntityData();
        long now = target.world.getTotalWorldTime();
        if (!active(data, ChantAdvancedPower.SHIELD_UNTIL, now) || event.getAmount() <= 0.0F) return;
        if (isAttackerAllowed(data, event.getSource().getTrueSource())) return;

        int strength = Math.max(1, data.getInteger(ChantAdvancedPower.SHIELD_POWER));
        float reduction = Math.min(0.75F, 0.10F + strength * 0.04F);
        event.setAmount(event.getAmount() * (1.0F - reduction));
        ChantAdvancedPower.showFieldImpact(target, false, target.getPositionVector()
                .add(new Vec3d(0.0D, target.height * 0.5D, 0.0D)));
    }

    /** Catches projectiles that cross the visible shell without a normal entity impact callback. */
    public static void interceptNearField(EntityLivingBase subject, int radius, boolean shield) {
        if (subject == null || subject.world.isRemote) return;
        NBTTagCompound data = subject.getEntityData();
        long now = subject.world.getTotalWorldTime();
        EntityLivingBase allyReference = shield && data.getBoolean(ChantAdvancedPower.SHIELD_ALLOW_ALLIES)
                ? findCaster(subject, data) : null;
        double r = Math.max(1.0D, radius);
        AxisAlignedBB bounds = subject.getEntityBoundingBox().grow(r + 2.0D);
        List<Entity> candidates = subject.world.getEntitiesWithinAABB(Entity.class, bounds);
        Vec3d center = center(subject);
        for (Entity moving : candidates) {
            if (moving == subject || moving.isDead) continue;
            if (shield && allyReference != null && isAllyProjectileOwner(moving, allyReference)) continue;
            if (moving.getEntityData().getLong(REFLECTED_UNTIL) > now) continue;
            boolean projectile = moving instanceof IProjectile;
            boolean fallingHazard = shield && (moving instanceof EntityTNTPrimed || moving instanceof EntityFallingBlock);
            if (!projectile && !fallingHazard) continue;
            if (!crossesSphere(moving, center, r)) continue;
            Vec3d impact = moving.getPositionVector();
            if (!shield && projectile && active(data, ChantAdvancedPower.REFLECT_UNTIL, now)) {
                if (reflect(moving, subject, impact, r)) {
                    ChantAdvancedPower.showFieldImpact(subject, true, impact);
                }
            } else if (shield) {
                moving.setDead();
                ChantAdvancedPower.showFieldImpact(subject, false, impact);
            }
        }
    }

    public static boolean isShielded(EntityLivingBase entity) {
        return entity != null && active(entity.getEntityData(), ChantAdvancedPower.SHIELD_UNTIL,
                entity.world.getTotalWorldTime());
    }

    /** A beam is a repeated pulse rather than an Entity projectile; defended targets reject its hostile pulses. */
    public static boolean interceptHostileBeam(EntityLivingBase target, Vec3d impact) {
        if (target == null || target.world.isRemote) return false;
        NBTTagCompound data = target.getEntityData();
        long now = target.world.getTotalWorldTime();
        if (active(data, ChantAdvancedPower.REFLECT_UNTIL, now)) {
            ChantAdvancedPower.showFieldImpact(target, true, impact == null ? center(target) : impact);
            return true;
        }
        if (active(data, ChantAdvancedPower.SHIELD_UNTIL, now)) {
            ChantAdvancedPower.showFieldImpact(target, false, impact == null ? center(target) : impact);
            return true;
        }
        return false;
    }

    private static boolean active(NBTTagCompound data, String key, long now) {
        return data.hasKey(key) && data.getLong(key) > now;
    }

    private static boolean shieldBlocksDamage(NBTTagCompound data, Entity projectile, EntityLivingBase target) {
        return !data.getBoolean(ChantAdvancedPower.SHIELD_ALLOW_ALLIES)
                || !isAllyProjectileOwner(projectile, findCaster(target, data));
    }

    private static boolean isAllyProjectileOwner(Entity projectile, EntityLivingBase caster) {
        if (caster == null || projectile == null || !(projectile instanceof IProjectile)) return false;
        Entity owner = null;
        if (projectile instanceof net.minecraft.entity.projectile.EntityThrowable) {
            owner = ((net.minecraft.entity.projectile.EntityThrowable) projectile).getThrower();
        } else if (projectile instanceof net.minecraft.entity.projectile.EntityArrow) {
            owner = ((net.minecraft.entity.projectile.EntityArrow) projectile).shootingEntity;
        } else if (projectile instanceof net.minecraft.entity.projectile.EntityFireball) {
            owner = ((net.minecraft.entity.projectile.EntityFireball) projectile).shootingEntity;
        }
        return owner == caster || owner instanceof EntityLivingBase
                && AllyDesignationSystem.isAllied(caster, (EntityLivingBase) owner);
    }

    private static boolean isAttackerAllowed(NBTTagCompound data, Entity attacker) {
        if (!data.getBoolean(ChantAdvancedPower.SHIELD_ALLOW_ALLIES) || !(attacker instanceof EntityLivingBase)) return false;
        EntityLivingBase caster = findCaster(attacker, data);
        return caster != null && (attacker == caster || AllyDesignationSystem.isAllied(caster, (EntityLivingBase) attacker));
    }

    private static EntityLivingBase findCaster(Entity entity, NBTTagCompound data) {
        if (entity == null || !data.hasUniqueId(ChantAdvancedPower.SHIELD_CASTER)) return null;
        UUID id = data.getUniqueId(ChantAdvancedPower.SHIELD_CASTER);
        EntityPlayer player = entity.world.getPlayerEntityByUUID(id);
        if (player != null) return player;
        for (Entity loaded : entity.world.loadedEntityList) {
            if (id.equals(loaded.getUniqueID()) && loaded instanceof EntityLivingBase) return (EntityLivingBase) loaded;
        }
        return null;
    }

    private static boolean crossesSphere(Entity moving, Vec3d center, double radius) {
        Vec3d start = moving.getPositionVector().add(new Vec3d(0.0D, moving.height * 0.5D, 0.0D));
        Vec3d velocity = new Vec3d(moving.motionX, moving.motionY, moving.motionZ);
        Vec3d fromCenter = start.subtract(center);
        double speedSq = velocity.lengthSquared();
        if (speedSq < 1.0E-8D || fromCenter.dotProduct(velocity) >= 0.0D) return false;
        double t = Math.max(0.0D, Math.min(1.0D, -fromCenter.dotProduct(velocity) / speedSq));
        Vec3d closest = fromCenter.add(velocity.scale(t));
        double expanded = radius + Math.max(0.15D, moving.width * 0.5D);
        return closest.lengthSquared() <= expanded * expanded;
    }

    private static boolean reflect(Entity projectile, EntityLivingBase subject, Vec3d impact, double radius) {
        Vec3d center = center(subject);
        Vec3d normal = impact.subtract(center);
        if (normal.lengthSquared() < 1.0E-6D) {
            normal = projectile.getPositionVector().add(new Vec3d(0.0D, projectile.height * 0.5D, 0.0D)).subtract(center);
        }
        if (normal.lengthSquared() < 1.0E-6D) return false;
        normal = normal.normalize();
        Vec3d velocity = new Vec3d(projectile.motionX, projectile.motionY, projectile.motionZ);
        double towardSurface = velocity.dotProduct(normal);
        if (towardSurface >= -1.0E-5D || velocity.lengthSquared() < 1.0E-8D) return false;

        Vec3d reflected = velocity.subtract(normal.scale(2.0D * towardSurface));
        double exit = radius + Math.max(0.2D, projectile.width * 0.5D) + 0.08D;
        Vec3d point = center.add(normal.scale(exit));
        projectile.setPosition(point.x, point.y - projectile.height * 0.5D, point.z);
        projectile.motionX = reflected.x;
        projectile.motionY = reflected.y;
        projectile.motionZ = reflected.z;
        float horizontal = (float) Math.sqrt(reflected.x * reflected.x + reflected.z * reflected.z);
        projectile.rotationYaw = (float) (Math.atan2(reflected.z, reflected.x) * 180.0D / Math.PI) - 90.0F;
        projectile.rotationPitch = (float) (Math.atan2(reflected.y, horizontal) * 180.0D / Math.PI);
        projectile.prevRotationYaw = projectile.rotationYaw;
        projectile.prevRotationPitch = projectile.rotationPitch;
        projectile.velocityChanged = true;
        projectile.getEntityData().setLong(REFLECTED_UNTIL, subject.world.getTotalWorldTime() + 4L);
        return true;
    }

    private static Vec3d center(EntityLivingBase subject) {
        return new Vec3d(subject.posX, subject.posY + subject.height * 0.5D, subject.posZ);
    }
}
