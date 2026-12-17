package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.registry.TalesEffects;
import astramusfate.wizardry_tales.potion.EntangledEffect;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.MagicDamage;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.EntityLiving;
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

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Entangles mobs in a square patch of ground with grasping roots.
 */
public class GraspingRoots extends Spell {

    public GraspingRoots() {
        super(WizardryTales.MODID, "grasping_roots", SpellActions.POINT, false);
        this.addProperties(EFFECT_RADIUS, EFFECT_DURATION, DAMAGE);
        this.soundValues(1.0f, 0.8f, 0.3f);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)
                || !SpellErrorHandler.validatePlayer(caster, this)) return false;

        float configuredRadius = SpellErrorHandler.safeGetSpellProperty(this, EFFECT_RADIUS, 6.0f)
                * SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
        configuredRadius = Math.max(2.0f, Math.min(7.0f, configuredRadius));
        int half = (int) Math.ceil(configuredRadius);
        int side = half * 2 + 1;
        int duration = (int) (SpellErrorHandler.safeGetSpellProperty(this, EFFECT_DURATION, 100.0f)
                * SpellErrorHandler.safeGetSpellModifier(modifiers, "duration", 1.0f));
        float damage = SpellErrorHandler.safeGetSpellProperty(this, DAMAGE, 2.0f)
                * SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
        duration = Math.max(60, Math.min(duration, 600));
        damage = Math.max(0.0f, Math.min(damage, 10.0f));

        Vec3d eye = caster.getPositionEyes(1.0f);
        Vec3d look = caster.getLookVec();
        BlockPos center = null;
        double maxDistance = Math.min(20.0, Math.max(5.0, configuredRadius * 2.0));
        for (double d = 1.0; d <= maxDistance; d += 0.5) {
            BlockPos hit = new BlockPos(eye.add(look.scale(d)));
            if (world.isBlockLoaded(hit) && !world.isAirBlock(hit)) {
                center = hit.up();
                break;
            }
        }
        if (center == null) center = new BlockPos(caster.posX + look.x * 4.0, caster.posY, caster.posZ + look.z * 4.0);

        int minX = center.getX() - half;
        int minZ = center.getZ() - half;
        AxisAlignedBB area = new AxisAlignedBB(minX, center.getY() - 2.0, minZ,
                minX + side, center.getY() + 5.0, minZ + side);

        if (world.isRemote) {
            for (int x = 0; x < side; x++) {
                for (int z = 0; z < side; z++) {
                    if ((x + z) % 2 != 0) continue;
                    double px = minX + x + 0.5;
                    double pz = minZ + z + 0.5;
                    double leanX = (world.rand.nextDouble() - 0.5) * 0.45;
                    double leanZ = (world.rand.nextDouble() - 0.5) * 0.45;
                    float brightness = world.rand.nextFloat() * 0.25f;
                    ParticleBuilder.create(Type.SPARKLE).pos(px, center.getY() + 0.18, pz)
                            .time(20 + world.rand.nextInt(8))
                            .clr(brightness, brightness + 0.1f, 0.0f).spawn(world);
                    ParticleBuilder.create(Type.LEAF).pos(px + leanX, center.getY() + 0.12, pz + leanZ)
                            .vel(0, -0.01, 0).time(40 + world.rand.nextInt(10)).spawn(world);
                }
            }

        } else {
            List<EntityLivingBase> targets = world.getEntitiesWithinAABB(EntityLivingBase.class, area);
            Set<UUID> affected = new HashSet<>();
            for (EntityLivingBase target : targets) {
                if (!(target instanceof EntityLiving) || target == caster || target.isDead
                        || !affected.add(target.getUniqueID())) continue;

                if (TalesEffects.entangled != null) {
                    EntangledEffect.applyAndSyncToTrackers(target, duration, 0);
                } else {
                    target.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, duration, 4, false, true));
                    target.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, duration, 0, false, true));
                }
                if (damage > 0.0f) {
                    target.attackEntityFrom(MagicDamage.causeDirectMagicDamage(caster, MagicDamage.DamageType.MAGIC), damage);
                }
            }
        }

        world.playSound(null, center.getX(), center.getY(), center.getZ(),
                SoundEvents.BLOCK_GRASS_BREAK, SoundCategory.BLOCKS, 1.0F, 0.8F);
        this.playSound(world, caster, ticksInUse, -1, modifiers);
        return true;
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
