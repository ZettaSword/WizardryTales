package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.registry.TalesEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

/** Small client-side hooks used by the phasing spell. */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID, value = Side.CLIENT)
public final class PhasingViewHandler {
    private PhasingViewHandler() {
    }

    /** Client-only state query used by Phasing's camera, flight and terrain-render hooks. */
    public static boolean isPhasing() {
        Minecraft minecraft = Minecraft.getMinecraft();
        return minecraft.player != null && minecraft.player.isPotionActive(TalesEffects.phasing);
    }

    /** Keeps third-person camera collision from shortening the view while phasing. */
    public static Object filterCameraCollision(Object hit) {
        return isPhasing() ? null : hit;
    }

    /** Prevents vanilla from repeatedly toggling flight off while phased inside a block. */
    public static void maintainPhasingFlight() {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (player == null || !player.isPotionActive(TalesEffects.phasing)) return;
        player.capabilities.allowFlying = true;
        player.capabilities.isFlying = true;
        player.onGround = false;
    }

    @SubscribeEvent
    public static void onBlockOverlay(RenderBlockOverlayEvent event) {
        if (event.getOverlayType() == RenderBlockOverlayEvent.OverlayType.BLOCK
                && event.getPlayer() != null
                && event.getPlayer().isPotionActive(TalesEffects.phasing)) {
            event.setCanceled(true);
        }
    }
}
