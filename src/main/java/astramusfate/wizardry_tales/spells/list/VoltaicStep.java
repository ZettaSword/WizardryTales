package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.MagicDamage;
import electroblob.wizardry.util.MagicDamage.DamageType;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Teleports the caster forward in their movement direction and leaves shocking sparks behind.
 */
public class VoltaicStep extends Spell {

    public VoltaicStep() {
        super(WizardryTales.MODID, "voltaic_step", SpellActions.POINT, false);
        this.addProperties(RANGE, DAMAGE, EFFECT_RADIUS);
        this.soundValues(1.0f, 1.3f, 0.2f);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)
                || !SpellErrorHandler.validatePlayer(caster, this) || caster instanceof FakePlayer) return false;

        float range = SpellErrorHandler.safeGetSpellProperty(this, RANGE, 8.0f)
                * SpellErrorHandler.safeGetSpellModifier(modifiers, "range", 1.0f);
        float damage = SpellErrorHandler.safeGetSpellProperty(this, DAMAGE, 4.0f)
                * SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
        float radius = SpellErrorHandler.safeGetSpellProperty(this, EFFECT_RADIUS, 3.0f)
                * SpellErrorHandler.safeGetSpellModifier(modifiers, "range", 1.0f);
        range = Math.max(1.0f, Math.min(range, 16.0f));
        damage = Math.max(1.0f, Math.min(damage, 10.0f));
        radius = Math.max(1.0f, Math.min(radius, 6.0f));

        Vec3d origin = caster.getPositionVector();
        Vec3d direction = new Vec3d(caster.motionX, 0.0, caster.motionZ);
        if (direction.lengthSquared() < 0.0025 || !caster.isSprinting()) {
            float yaw = (float) Math.toRadians(caster.rotationYaw);
            direction = new Vec3d(-Math.sin(yaw), 0.0, Math.cos(yaw));
        }
        direction = direction.normalize();

        double traveled = 0.0;
        double step = 0.5;
        while (traveled + step <= range) {
            double nextDistance = traveled + step;
            double x = origin.x + direction.x * nextDistance;
            double z = origin.z + direction.z * nextDistance;
            AxisAlignedBB candidate = caster.getEntityBoundingBox().offset(x - caster.posX, 0.0, z - caster.posZ);
            if (!world.isBlockLoaded(new BlockPos(x, caster.posY, z))
                    || !world.getCollisionBoxes(caster, candidate).isEmpty()) break;
            traveled = nextDistance;
        }

        Vec3d destination = origin.add(direction.scale(traveled));
        if (traveled < 0.5) return false;

        if (!world.isRemote) {
            caster.setPositionAndUpdate(destination.x, destination.y, destination.z);
            caster.fallDistance = 0.0f;
            Set<UUID> shocked = new HashSet<>();
            applyShock(world, caster, origin, radius, damage, shocked);
            applyShock(world, caster, destination, radius, damage, shocked);
            world.playSound(null, origin.x, origin.y, origin.z, SoundEvents.ENTITY_LIGHTNING_THUNDER,
                    SoundCategory.PLAYERS, 0.5F, 1.2F);
            world.playSound(null, destination.x, destination.y, destination.z, SoundEvents.ENTITY_LIGHTNING_THUNDER,
                    SoundCategory.PLAYERS, 0.5F, 1.5F);
        } else {
            spawnSparks(world, origin, destination);
        }

        this.playSound(world, caster, ticksInUse, -1, modifiers);
        return true;
    }

    private static void applyShock(World world, EntityPlayer caster, Vec3d center, float radius, float damage,
                                   Set<UUID> alreadyHit) {
        AxisAlignedBB area = new AxisAlignedBB(center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius);
        List<EntityLivingBase> targets = world.getEntitiesWithinAABB(EntityLivingBase.class, area);
        for (EntityLivingBase target : targets) {
            if (target == caster || target.isDead || !alreadyHit.add(target.getUniqueID())) continue;
            target.attackEntityFrom(MagicDamage.causeDirectMagicDamage(caster, DamageType.SHOCK), damage);
            target.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 1, false, true));
        }
    }

    private static void spawnSparks(World world, Vec3d start, Vec3d end) {
        Vec3d delta = end.subtract(start);
        int count = Math.max(8, (int) (delta.lengthVector() * 4.0));
        for (int i = 0; i < count; i++) {
            Vec3d point = start.add(delta.scale(i / (double) count));
            ParticleBuilder.create(Type.SPARK).pos(point.x, point.y + 0.5, point.z)
                    .vel((world.rand.nextDouble() - 0.5) * 0.2, world.rand.nextDouble() * 0.25,
                            (world.rand.nextDouble() - 0.5) * 0.2)
                    .time(24).spawn(world);
        }
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
