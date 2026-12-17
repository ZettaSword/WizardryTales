package astramusfate.wizardry_tales.entity.construct.sigils.chanting;

import astramusfate.wizardry_tales.api.Solver;
import astramusfate.wizardry_tales.api.wizardry.ArcaneColor;
import electroblob.wizardry.registry.WizardrySounds;
import electroblob.wizardry.util.ParticleBuilder;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public abstract class EntityArtifice extends EntityComplexRitual {
    public EntityArtifice(World world) {
        super(world, 4);
    }

    public EntityArtifice(World world, int ing) {
        super(world, ing);
    }

    @Override
    protected boolean ritualStart() {
        return findItem(e -> matchesIngredients(e.getItem().getItem()) && e.ticksExisted >= 40, true);
    }

    @Override
    protected void ritualEnd() {
        if (!ritualStarted()) return;

        if (this.world.isRemote) this.playSound(WizardrySounds.MISC_DISCOVER_SPELL, 1, 1);
        if (!this.world.isRemote) {
            EntityItem item = new EntityItem(world);
            item.setItem(getResult());
            item.setPositionAndUpdate(this.itemPos.x, this.itemPos.y + 1.0, this.itemPos.z);
            item.setNoGravity(true);
            world.spawnEntity(item);
        }
    }

    abstract ItemStack getResult();

    @Override
    protected void visualEffects() {
        if (Solver.doEvery(this.ticksExisted, 2)) {
            ParticleBuilder.create(ParticleBuilder.Type.SPHERE).clr(ArcaneColor.byElement(this.getElement()))
                    .pos(this.itemPos.x, this.itemPos.y, this.itemPos.z)
                    .scale(3f).time(5).spawn(world);
        }
    }

}
