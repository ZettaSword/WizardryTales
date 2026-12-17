package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.gui.GuiChantingCodex;
import astramusfate.wizardry_tales.proxy.ClientProxy;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class ChantingCodexKeyHandler {
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getMinecraft().player == null) return;
        if (!ClientProxy.CHANTING_CODEX.isPressed() || Minecraft.getMinecraft().currentScreen != null) return;
        Minecraft.getMinecraft().displayGuiScreen(new GuiChantingCodex(Minecraft.getMinecraft().player));
    }
}
