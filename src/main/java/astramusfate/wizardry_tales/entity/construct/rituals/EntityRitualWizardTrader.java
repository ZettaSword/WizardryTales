package astramusfate.wizardry_tales.entity.construct.rituals;

import astramusfate.wizardry_tales.api.Solver;
import astramusfate.wizardry_tales.entity.construct.EntityRitual;
import astramusfate.wizardry_tales.entity.living.EntityMidnightTrader;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.registry.WizardryItems;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;

/**
 * Ground ritual started by the Wizard Trader chant. Reuses the existing Tales trader entity.
 */
public class EntityRitualWizardTrader extends EntityRitual {

    public EntityRitualWizardTrader(World world) {
        super(world, Solver.asTicks(30));
    }

    @Override
    protected Element getElement() {
        return Element.MAGIC;
    }

    @Override
    public String getLocation() {
        return "u_magic";
    }

    @Override
    protected void tick() {
        if (world.isRemote || isDead || ticksExisted > lifetime) return;

        EntityItem crystal = null;
        EntityItem log = null;
        AxisAlignedBB searchArea = getEntityBoundingBox().grow(2.0D, 1.0D, 2.0D);
        for (EntityItem dropped : world.getEntitiesWithinAABB(EntityItem.class, searchArea)) {
            if (dropped.ticksExisted < 40 || dropped.getItem().isEmpty()) continue;
            Item item = dropped.getItem().getItem();
            if (crystal == null && item == WizardryItems.magic_crystal) crystal = dropped;
            if (log == null && item == Item.getItemFromBlock(Blocks.LOG)) log = dropped;
            if (crystal != null && log != null) break;
        }

        if (crystal == null || log == null) return;

        EntityMidnightTrader trader = new EntityMidnightTrader(world);
        trader.setLifetime(Solver.asTicks(5 * 60));
        trader.setPosition(posX, posY, posZ);
        if (world.spawnEntity(trader)) {
            consumeOne(crystal);
            consumeOne(log);
            world.playSound(null, getPosition(), SoundEvents.ENTITY_VILLAGER_TRADING,
                    SoundCategory.BLOCKS, 1.0F, 1.0F);
            setDead();
        }
    }

    private static void consumeOne(EntityItem dropped) {
        if (dropped.getItem().getCount() <= 1) {
            dropped.setDead();
        } else {
            dropped.getItem().shrink(1);
        }
    }

    @Override
    protected void ritualEnd() {
        // The ritual only completes when both ingredients have been offered.
    }
}
