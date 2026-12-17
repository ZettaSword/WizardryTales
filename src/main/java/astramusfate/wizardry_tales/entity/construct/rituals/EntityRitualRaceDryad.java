package astramusfate.wizardry_tales.entity.construct.rituals;

import astramusfate.wizardry_tales.api.Solver;
import astramusfate.wizardry_tales.api.wizardry.ArcaneColor;
import astramusfate.wizardry_tales.api.wizardry.Race;
import astramusfate.wizardry_tales.entity.construct.sigils.chanting.EntityComplexRitual;
import astramusfate.wizardry_tales.events.RaceStatsListener;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.registry.WizardryItems;
import electroblob.wizardry.util.ParticleBuilder;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

public class EntityRitualRaceDryad extends EntityComplexRitual {
    public EntityRitualRaceDryad(World world) {
        super(world, 4);
    }

    @Override
    protected Element getElement() {
        return Element.EARTH;
    }

    @Override
    protected List<ItemStack> getIngredients() {
        return setIngredients(stack(WizardryItems.magic_crystal, Element.EARTH.ordinal()),
                stack(Items.GOLDEN_APPLE), stack(Items.GOLDEN_CARROT), stack(Item.getItemFromBlock(Blocks.LEAVES), ANY_META));
    }

    @Override
    protected boolean ritualStart() {
        return findItem(e -> matchesIngredients(e.getItem()) && e.ticksExisted >= 40, false);
    }

    @Override
    protected void tick() {

    }

    @Override
    protected void ritualEnd() {
        if (!ritualStarted()) return;
        if (this.getCaster() instanceof EntityPlayer) {
            this.itemPos = this.getCaster().getPositionVector();

            this.playSound(SoundEvents.BLOCK_GRASS_PLACE, 1, 1);
            if (!world.isRemote) {
                Race.set((EntityPlayer) this.getCaster(), Race.dryad);
                if (this.getCaster() instanceof EntityPlayerMP) {
                    RaceStatsListener.tick((EntityPlayer) this.getCaster());
                }
            }

            if (world.isRemote) {
                Vec3d target = new Vec3d(this.itemPos.x, 255, this.itemPos.z);

                ParticleBuilder.create(ParticleBuilder.Type.BEAM).clr(ArcaneColor.byElement(Element.EARTH))
                        .pos(this.itemPos.x, this.itemPos.y, this.itemPos.z).target(target)
                        .scale(5f).time(20).spawn(world);
            }
        }
    }

    @Override
    protected void visualEffects() {
        if (Solver.doEvery(this.ticksExisted, 0.25)) {
            Vec3d target = new Vec3d(this.itemPos.x, 255, this.itemPos.z);

            ParticleBuilder.create(ParticleBuilder.Type.BEAM).clr(ArcaneColor.byElement(Element.EARTH))
                    .pos(this.itemPos.x, this.itemPos.y, this.itemPos.z).target(target)
                    .scale(2f).time(5).spawn(world);
        }
    }
}