package astramusfate.wizardry_tales.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Compact amber status panel shown only during or shortly after push-to-talk. */
public final class VoiceChantHud {
    private static final int AMBER = 0xFFF1A400;

    @SubscribeEvent
    public void draw(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        VoiceChantSettings.load();
        Minecraft minecraft = Minecraft.getMinecraft();
        String status = VoiceChantClient.getStatus();
        if (!VoiceChantSettings.enabled || !VoiceChantSettings.hud || minecraft.player == null
                || (!VoiceChantClient.isActive() && !VoiceChantClient.hasPendingCommand()
                && status.isEmpty())) return;
        String text = VoiceChantClient.getLiveText();
        int width = Math.min(300, Math.max(minecraft.fontRenderer.getStringWidth(status),
                minecraft.fontRenderer.getStringWidth(text)) + 18);
        int height = text.isEmpty() ? 18 : 30;
        int x = 8;
        int y = 8;
        net.minecraft.client.gui.Gui.drawRect(x, y, x + width, y + height, 0xB014171D);
        net.minecraft.client.gui.Gui.drawRect(x, y, x + width, y + 1, AMBER);
        minecraft.fontRenderer.drawStringWithShadow("MIC  " + status, x + 6, y + 5, AMBER);
        if (!text.isEmpty()) {
            String clipped = minecraft.fontRenderer.trimStringToWidth(text, width - 12);
            minecraft.fontRenderer.drawString(clipped, x + 6, y + 17, 0xFFE6E8EB);
        }
        int meterWidth = Math.round(Math.min(1.0F, VoiceChantClient.getInputLevel()) * (width - 12));
        if (VoiceChantClient.isActive() && meterWidth > 0) {
            net.minecraft.client.gui.Gui.drawRect(x + 6, y + height - 2, x + 6 + meterWidth, y + height - 1, AMBER);
        }
    }
}
