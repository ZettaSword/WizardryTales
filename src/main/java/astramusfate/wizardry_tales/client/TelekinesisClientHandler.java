package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketTelekinesisControl;
import astramusfate.wizardry_tales.proxy.ClientProxy;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Mouse;

/** Local key and distance controls; all target movement remains server-side. */
public final class TelekinesisClientHandler {
    private static volatile boolean active;
    private static volatile int remainingTicks;
    private static volatile double distance;
    private static volatile int targetEntityId = -1;
    private static volatile boolean blockTarget;
    private static volatile double targetX, targetY, targetZ;

    public static void setState(boolean enabled, int ticks, double heldDistance, int entityId,
                                boolean isBlock, double x, double y, double z) {
        active = enabled;
        remainingTicks = Math.max(0, ticks);
        distance = Math.max(0.0D, heldDistance);
        targetEntityId = enabled ? entityId : -1;
        blockTarget = enabled && isBlock;
        targetX = x;
        targetY = y;
        targetZ = z;
    }

    @SubscribeEvent public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !active) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.world == null) { setState(false, 0, 0, -1, false, 0, 0, 0); return; }
        if (remainingTicks > 0) remainingTicks--;
        updateBlockCarrier(mc);
        if (mc.currentScreen != null) return;
        if (ClientProxy.TELEKINESIS_RELEASE.isPressed()) {
            PacketMagic.net.sendToServer(new PacketTelekinesisControl(PacketTelekinesisControl.RELEASE, 0));
        } else if (ClientProxy.TELEKINESIS_PLACE.isPressed()) {
            PacketMagic.net.sendToServer(new PacketTelekinesisControl(PacketTelekinesisControl.PLACE, 0));
        }
    }

    /** Falling-block entities normally simulate their own fall on the client and are tracked
     * less often than living mobs. Keep the visual carrier aligned with the authoritative
     * one-tick server updates so it does not drop and snap back between packets. */
    private static void updateBlockCarrier(Minecraft mc) {
        if (!blockTarget || targetEntityId < 0 || mc.world == null) return;
        Entity held = mc.world.getEntityByID(targetEntityId);
        if (held == null || held.isDead) return;
        held.setNoGravity(true);
        held.noClip = true;
        held.motionX = held.motionY = held.motionZ = 0.0D;
        double dx = targetX - held.posX;
        double dy = targetY - held.posY;
        double dz = targetZ - held.posZ;
        double distanceSq = dx * dx + dy * dy + dz * dz;
        if (distanceSq < 0.0001D) return;
        double blend = distanceSq > 4.0D ? 1.0D : 0.82D;
        double nextX = held.posX + dx * blend;
        double nextY = held.posY + dy * blend;
        double nextZ = held.posZ + dz * blend;
        held.prevPosX = held.posX;
        held.prevPosY = held.posY;
        held.prevPosZ = held.posZ;
        held.setPosition(nextX, nextY, nextZ);
    }

    @SubscribeEvent public void onMouse(MouseEvent event) {
        if (!active || event.getDwheel() == 0 || Minecraft.getMinecraft().currentScreen != null) return;
        int steps = Integer.signum(event.getDwheel());
        PacketMagic.net.sendToServer(new PacketTelekinesisControl(PacketTelekinesisControl.DISTANCE, steps));
        distance = Math.max(2.0D, distance + steps * 0.5D);
        event.setCanceled(true);
    }

    @SubscribeEvent public void onHud(RenderGameOverlayEvent.Post event) {
        if (!active || event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.fontRenderer == null) return;
        String text = String.format(java.util.Locale.ROOT, "Telekinesis - %.1fs - %.1f blocks - H release - J place", remainingTicks / 20.0D, distance);
        int x = (event.getResolution().getScaledWidth() - mc.fontRenderer.getStringWidth(text)) / 2;
        int y = event.getResolution().getScaledHeight() / 2 + 28;
        mc.fontRenderer.drawStringWithShadow(text, x, y, 0xFFF1A400);
    }
}
