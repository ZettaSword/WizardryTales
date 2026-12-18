package astramusfate.wizardry_tales.data.packets;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Server-thread lifecycle hooks for transient portal destination chunk leases. */
public final class PortalViewChunkLifecycle {
    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            astramusfate.wizardry_tales.chanting.PortalChunkHandoff.tick();
            PacketPortalViewChunks.tick(net.minecraftforge.fml.common.FMLCommonHandler.instance()
                    .getMinecraftServerInstance());
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            PacketPortalViewChunks.playerChangedDimension((EntityPlayerMP) event.player,
                    event.fromDim, event.toDim);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            PacketPortalViewChunks.playerDisconnected((EntityPlayerMP) event.player);
        }
    }
}
