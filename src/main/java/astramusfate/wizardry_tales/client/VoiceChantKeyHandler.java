package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.proxy.ClientProxy;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

/** Client-only push-to-talk input and optional confirmation handling. */
public final class VoiceChantKeyHandler {
    private boolean wasTalking;
    private boolean confirmWasDown;
    private boolean cancelWasDown;
    private boolean cancelRecordingWasDown;
    private boolean warmupAttempted;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        VoiceChantSettings.load();
        boolean canListen = minecraft.player != null && minecraft.world != null
                && minecraft.currentScreen == null && VoiceChantSettings.enabled;
        if (!warmupAttempted && minecraft.player != null && minecraft.world != null
                && VoiceChantSettings.enabled) {
            warmupAttempted = true;
            VoiceChantClient.warmup();
        }
        boolean talking = canListen && ClientProxy.VOICE_CHANT.isKeyDown();
        if (talking && !wasTalking) {
            VoiceChantClient.start();
            VoiceChantVisualManager.beginPreparing();
        }
        if (!talking && wasTalking) {
            VoiceChantClient.stop();
            VoiceChantVisualManager.endPreparing();
        }
        VoiceChantVisualManager.tickLocal(talking, VoiceChantClient.getInputLevel());
        wasTalking = talking;

        boolean confirm = minecraft.currentScreen == null && VoiceChantClient.hasPendingCommand()
                && Keyboard.isKeyDown(ClientProxy.VOICE_CONFIRM.getKeyCode());
        boolean cancel = minecraft.currentScreen == null && VoiceChantClient.hasPendingCommand()
                && Keyboard.isKeyDown(ClientProxy.VOICE_CANCEL.getKeyCode());
        boolean cancelRecording = minecraft.currentScreen == null && VoiceChantClient.isActive()
                && Keyboard.isKeyDown(ClientProxy.VOICE_CANCEL.getKeyCode());
        if (confirm && !confirmWasDown) VoiceChantClient.confirm();
        if (cancel && !cancelWasDown) VoiceChantClient.cancel();
        if (cancelRecording && !cancelRecordingWasDown) VoiceChantClient.cancelRecording();
        confirmWasDown = confirm;
        cancelWasDown = cancel;
        cancelRecordingWasDown = cancelRecording;
    }
}
