package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/**
 * Pulls dropped item entities within ten blocks directly to the caster.
 */
public class Magnetize extends Spell {

    public Magnetize() {
        super(WizardryTales.MODID, "magnetize", SpellActions.SUMMON, false);
        this.addProperties(EFFECT_RADIUS);
        this.soundValues(1.0f, 1.3f, 0.2f);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)
                || !SpellErrorHandler.validatePlayer(caster, this)) return false;

        double radius = SpellErrorHandler.safeGetSpellProperty(this, EFFECT_RADIUS, 10.0f)
                * SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
        radius = Math.max(1.0, Math.min(radius, 25.0));

        AxisAlignedBB searchArea = caster.getEntityBoundingBox().grow(radius);
        List<EntityItem> items = world.getEntitiesWithinAABB(EntityItem.class, searchArea);
        int moved = 0;
        Vec3d center = new Vec3d(caster.posX, caster.posY + 0.35, caster.posZ);

        for (EntityItem item : items) {
            if (item == null || item.isDead || item.getItem().isEmpty()) continue;
            Vec3d from = item.getPositionVector();
            if (from.squareDistanceTo(caster.getPositionVector()) > radius * radius) continue;

            if (world.isRemote) {
                Vec3d delta = center.subtract(from);
                for (int i = 0; i < 6; i++) {
                    double progress = (i + 1) / 6.0;
                    Vec3d point = from.add(delta.scale(progress));
                    ParticleBuilder.create(Type.SPARKLE).pos(point.x, point.y, point.z)
                            .vel(0, 0.03, 0).clr(0.7f, 0.8f, 1.0f).time(12).spawn(world);
                }
            } else {
                item.setPosition(center.x, center.y, center.z);
                item.motionX = 0.0;
                item.motionY = 0.0;
                item.motionZ = 0.0;
                item.setNoPickupDelay();
            }
            moved++;
            if (moved >= 100) break;
        }

        if (moved == 0) return false;
        if (!world.isRemote) {
            world.playSound(null, caster.posX, caster.posY, caster.posZ,
                    SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.8F, 1.2F);
        }
        this.playSound(world, caster, ticksInUse, -1, modifiers);
        return true;
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
