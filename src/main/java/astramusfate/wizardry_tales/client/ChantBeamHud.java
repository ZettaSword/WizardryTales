package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.proxy.ClientProxy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Compact, informational HUD for the local server-confirmed beam. */
public final class ChantBeamHud {
    @SubscribeEvent public void render(RenderGameOverlayEvent.Post event) {
        VoiceChantSettings.load();
        if (!VoiceChantSettings.beamHud) return;
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        ChantBeamClientManager.BeamState state = ChantBeamClientManager.localState();
        if (state == null || !state.isActive()) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.gameSettings.showDebugInfo) return;
        ScaledResolution scaled = new ScaledResolution(mc);
        String title = "BEAM - " + state.getPower().toUpperCase(java.util.Locale.ROOT);
        String potency = "Potency: " + Math.min(state.getBuildup(), state.getMaximumPotency())
                + " / " + state.getMaximumPotency();
        String timer = "Remaining: " + state.getRemainingSeconds() + " seconds";
        String cancel = "Press " + ClientProxy.CANCEL_ACTIVE_CHANT.getDisplayName() + " to cancel";
        int x = 8;
        String target = state.hasValidTarget() ? "Target acquired" : "No valid target";
        int y = scaled.getScaledHeight() - 52;
        mc.fontRenderer.drawStringWithShadow(title, x, y, 0xFFFFB33A);
        mc.fontRenderer.drawStringWithShadow(timer, x, y + 11, 0xFFFFFFFF);
        mc.fontRenderer.drawStringWithShadow(potency, x, y + 22, 0xFFEED28C);
        mc.fontRenderer.drawStringWithShadow(target, x, y + 33, state.hasValidTarget() ? 0xFF9FEA8D : 0xFFBBBBBB);
        mc.fontRenderer.drawStringWithShadow(cancel, x, y + 44, 0xFFBEBEBE);
    }
}
