package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.gui.GuiChantWheel;
import astramusfate.wizardry_tales.proxy.ClientProxy;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Opens the chant wheel when its in-game key is pressed. */
public final class ChantWheelKeyHandler {
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.player == null || minecraft.currentScreen != null) return;
        if (ClientProxy.CHANT_WHEEL.isPressed()) minecraft.displayGuiScreen(new GuiChantWheel());
    }
}
