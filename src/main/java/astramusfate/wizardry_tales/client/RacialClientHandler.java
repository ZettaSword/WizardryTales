package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.api.wizardry.Race;
import astramusfate.wizardry_tales.api.wizardry.RacialData;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.registry.TalesEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.UUID;

/** Applies collision-only visual state on the local client; the server remains authoritative for phase duration. */
@Mod.EventBusSubscriber(value = Side.CLIENT)
public final class RacialClientHandler {
    private static UUID playerWithPhaseNoClip;

    private RacialClientHandler() {}

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (player == null) return;
        // Spectator mode owns noClip itself. Potion Phasing needs a client-side
        // collision bypass for horizontal movement; the server independently clears
        // collision boxes in PhasingEffect.ignorePhasingCollisions.
        if (player.isSpectator()) return;
        boolean phase = player.isPotionActive(TalesEffects.phasing)
                || Tales.races.enabled && Race.is(player, Race.shadow)
                && RacialData.getInt(player, "PhaseTicks") > 0;
        if (phase) {
            player.noClip = true;
            player.onGround = false;
            player.fallDistance = 0.0F;
            if (player.movementInput == null
                    || !player.movementInput.jump && !player.movementInput.sneak) {
                player.motionY = 0.0D;
            }
            playerWithPhaseNoClip = player.getUniqueID();
        } else if (playerWithPhaseNoClip != null && playerWithPhaseNoClip.equals(player.getUniqueID())) {
            player.noClip = false;
            playerWithPhaseNoClip = null;
        }
    }
}
