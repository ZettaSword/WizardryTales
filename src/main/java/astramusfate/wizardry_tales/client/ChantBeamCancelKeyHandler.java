package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketCancelActiveChant;
import astramusfate.wizardry_tales.proxy.ClientProxy;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Global configurable cancel control; it remains available when voice recognition is disabled. */
public final class ChantBeamCancelKeyHandler {
    @SubscribeEvent public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen == null && mc.player != null && ClientProxy.CANCEL_ACTIVE_CHANT.isPressed()) {
            requestCancel();
        }
    }

    public static void requestCancel() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player != null && mc.getConnection() != null) {
            PacketMagic.net.sendToServer(new PacketCancelActiveChant());
        }
    }
}
