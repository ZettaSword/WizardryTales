package astramusfate.wizardry_tales.suppression;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.EnderTeleportEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

/** Server-side hooks for optional vanilla and Forge-event transportation rules. */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID, value = Side.SERVER)
public final class SpatialAnchorEvents {
    private SpatialAnchorEvents() { }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onForgeTeleport(EnderTeleportEvent event) {
        if (!Tales.chanting.antiChantingEnabled || !Tales.chanting.spatialAnchorEnabled
                || !Tales.chanting.spatialAnchorBlocksForgeTeleportEvents
                || Tales.chanting.spatialAnchorRadius <= 0) return;

        EntityLivingBase entity = event.getEntityLiving();
        if (entity.world.isRemote) return;
        BlockPos destination = new BlockPos(event.getTargetX(), event.getTargetY(), event.getTargetZ());
        if (AntiMagicFieldRegistry.blocksTransportation(entity.world, entity.getPosition())
                || AntiMagicFieldRegistry.blocksTransportation(entity.world, destination)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDimensionTravel(EntityTravelToDimensionEvent event) {
        if (!Tales.chanting.antiChantingEnabled || !Tales.chanting.spatialAnchorEnabled
                || !Tales.chanting.spatialAnchorBlocksDimensionTravel
                || Tales.chanting.spatialAnchorRadius <= 0) return;

        Entity entity = event.getEntity();
        if (!entity.world.isRemote && AntiMagicFieldRegistry.blocksTransportation(entity.world, entity.getPosition())) {
            event.setCanceled(true);
        }
    }
}
