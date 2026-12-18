package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.chanting.ChantAdvancedPower;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

/** Ticks world-bound chant effects on Forge's FML event bus. */
public final class ChantWorldTickHandler {
    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.world.isRemote) {
            ChantBlockBreakManager.tickWorld(event.world);
            ChantAdvancedPower.tickWorld(event.world);
            astramusfate.wizardry_tales.chanting.telekinesis.TelekinesisManager.tickWorld(event.world);
            ExplosionRepairManager.tickWorld(event.world);
            ResurrectionManager.pruneWorld(event.world);
        }
    }

    @SubscribeEvent
    public void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (event != null && !event.getWorld().isRemote) {
            ChantAdvancedPower.onEntityJoinWorld(event.getEntity());
        }
    }
}
