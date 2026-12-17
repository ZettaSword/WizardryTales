package astramusfate.wizardry_tales.client;

import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;

/** Clears transition state if the connection ends before the destination is ready. */
public final class PortalTransitionClientLifecycle {
    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.getConnection() != null && mc.getConnection().getNetworkManager() != event.getManager()) return;
            GuiDimensionTransition.resetForDisconnect();
            PortalClientWorldManager.clear();
        });
    }

    // A speculative frame may contain a destination hit. Never allow a click
    // while showing that frame to act on an unrelated source-world hit.
    @SubscribeEvent
    public void onInteract(net.minecraftforge.event.entity.player.PlayerInteractEvent event) {
        if (PortalFrameTraversal.showingExit() && event.isCancelable() && event.getWorld().isRemote
                && event.getEntityPlayer() == Minecraft.getMinecraft().player) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onAttack(net.minecraftforge.event.entity.player.AttackEntityEvent event) {
        if (PortalFrameTraversal.showingExit() && event.getEntityPlayer().world.isRemote
                && event.getEntityPlayer() == Minecraft.getMinecraft().player) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            PortalClientWorldManager.tick(Minecraft.getMinecraft());
        }
    }
}
