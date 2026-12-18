package astramusfate.wizardry_tales.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;

/** Keeps the third-person camera above the ground when the local player is very small. */
public final class ChantSizeCameraHandler {
    private ChantSizeCameraHandler() { }

    public static float adjustThirdPersonEyeHeight(float eyeHeight) {
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayerSP player = minecraft.player;
        if (minecraft.gameSettings.thirdPersonView == 0 || player == null
                || minecraft.getRenderViewEntity() != player || player.height >= 0.5F) {
            return eyeHeight;
        }
        // Vanilla traces the third-person camera from eye-height. At tiny scales those
        // eight rays begin inside the ground, forcing the camera into the player's model.
        return Math.max(eyeHeight, 0.65F);
    }
}
