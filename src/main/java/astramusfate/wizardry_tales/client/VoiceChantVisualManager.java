package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketVoiceChantState;
import astramusfate.wizardry_tales.data.packets.PacketVoiceChantSync;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Local speech animation and bounded client cache of server-relayed remote animations. */
public final class VoiceChantVisualManager {
    private static final Map<Integer, VisualState> REMOTE = new HashMap<>();
    private static final VisualState LOCAL = new VisualState(-1, true);
    private static long clientTicks;
    private static float smoothedAmplitude;
    private static float noiseFloor = 0.008F;
    private static int speechSamples;
    private static long lastSpeechTick = Long.MIN_VALUE / 2L;
    private static long lastIntensityPacket;
    private static long lastKeepalivePacket;

    public VoiceChantVisualManager() { }

    public static void beginPreparing() {
        clientTicks = 0L;
        LOCAL.mode = PacketVoiceChantState.PREPARING;
        LOCAL.localHeld = true;
        LOCAL.pulseTicks = 0;
        LOCAL.intensity = 0.0F;
        speechSamples = 0;
        smoothedAmplitude = 0.0F;
        lastSpeechTick = Long.MIN_VALUE / 2L;
        LOCAL.suppressed = false;
        LOCAL.beamCharging = false;
        lastKeepalivePacket = clientTicks;
        send(PacketVoiceChantState.PREPARING, 0.0F, false);
    }

    public static void endPreparing() {
        if (!LOCAL.localHeld) return;
        // Keep the casting hand raised while Vosk finalizes the released recording.
        if (LOCAL.beamCharging) LOCAL.pendingBeamReleaseTicks = Math.max(LOCAL.pendingBeamReleaseTicks, 16);
        LOCAL.localHeld = false;
        LOCAL.mode = PacketVoiceChantState.ENDING;
        LOCAL.beamCharging = false;
        send(PacketVoiceChantState.ENDING, 0.0F, false);
    }

    public static void tickLocal(boolean held, float microphoneLevel) {
        VoiceChantSettings.load();
        clientTicks++;
        if (!held && LOCAL.localHeld) endPreparing();
        if (held && !LOCAL.localHeld) beginPreparing();

        float sample = Float.isNaN(microphoneLevel) || Float.isInfinite(microphoneLevel)
                ? 0.0F : Math.max(0.0F, Math.min(1.0F, microphoneLevel));
        smoothedAmplitude += (sample - smoothedAmplitude) * 0.32F;
        float threshold = Math.max(VoiceChantSettings.speechDetectionThreshold, noiseFloor * 2.4F);
        if (smoothedAmplitude < threshold * 0.85F) noiseFloor += (smoothedAmplitude - noiseFloor) * 0.025F;
        boolean candidate = held && smoothedAmplitude >= threshold;
        speechSamples = candidate ? Math.min(5, speechSamples + 1) : Math.max(0, speechSamples - 1);

        if (candidate && speechSamples >= 2 && !LOCAL.suppressed) {
            lastSpeechTick = clientTicks;
            LOCAL.intensity = normalize(smoothedAmplitude, threshold);
            if (LOCAL.mode != PacketVoiceChantState.SPEAKING) {
                LOCAL.mode = PacketVoiceChantState.SPEAKING;
                send(PacketVoiceChantState.SPEAKING, LOCAL.intensity);
                lastIntensityPacket = clientTicks;
            } else if (clientTicks - lastIntensityPacket >= 5L) {
                send(PacketVoiceChantState.SPEAKING, LOCAL.intensity);
                lastIntensityPacket = clientTicks;
            }
        } else if (LOCAL.mode == PacketVoiceChantState.SPEAKING
                && clientTicks - lastSpeechTick > Math.max(2, VoiceChantSettings.silenceGraceMillis / 50)) {
            LOCAL.mode = held ? PacketVoiceChantState.PREPARING : PacketVoiceChantState.ENDING;
            LOCAL.intensity = 0.0F;
            if (held) send(PacketVoiceChantState.PREPARING, 0.0F, false);
        }

        String partial = VoiceChantClient.getLiveText();
        // Vosk can take several audio frames before returning its first partial
        // transcript. Start gathering energy during that gap when a Beam binding
        // exists, then narrow the visual to the recognized chant as text arrives.
        boolean awaitingTranscript = partial.trim().isEmpty() && VoiceChantTriggers.hasBeamBinding();
        boolean beamCharging = held && LOCAL.mode == PacketVoiceChantState.SPEAKING
                && (awaitingTranscript || VoiceChantTriggers.isBeamCommandPrefix(partial));
        if (beamCharging != LOCAL.beamCharging) {
            LOCAL.beamCharging = beamCharging;
            if (LOCAL.mode == PacketVoiceChantState.SPEAKING) {
                send(PacketVoiceChantState.SPEAKING, LOCAL.intensity, beamCharging);
            }
        }

        LOCAL.localHeld = held;
        if (held && clientTicks - lastKeepalivePacket >= 40L) {
            send(PacketVoiceChantState.KEEPALIVE, 0.0F, LOCAL.beamCharging);
            lastKeepalivePacket = clientTicks;
        }
    }

    /** Animation ticking is independent of the microphone handler so a released voice beam keeps its pose. */
    @SubscribeEvent public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        LOCAL.tick();
        tickRemote();
    }

    private static float normalize(float value, float threshold) {
        return Math.max(0.0F, Math.min(1.0F, (value - threshold) / Math.max(0.05F, 1.0F - threshold)));
    }

    private static void send(int action, float intensity) {
        send(action, intensity, LOCAL.beamCharging);
    }

    private static void send(int action, float intensity, boolean beamCharging) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.getConnection() != null) {
            PacketMagic.net.sendToServer(new PacketVoiceChantState(action, intensity, beamCharging));
        }
    }

    /** Called immediately before submitting a recognized command; this is only an acknowledgement marker. */
    public static void voiceCommandSubmitted() {
        send(PacketVoiceChantState.SUBMITTED, 0.0F);
    }

    public static void receive(PacketVoiceChantSync packet) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.world.provider.getDimension() != packet.getDimension()) return;
        // Resolve by entity id, which is dimension-scoped and supplied only by the server.
        net.minecraft.entity.Entity entity = mc.world.getEntityByID(packet.getEntityId());
        if (!(entity instanceof EntityPlayer)) return;
        if (entity == mc.player) {
            if (packet.getAction() == PacketVoiceChantSync.SUPPRESSED) {
                LOCAL.suppressed = true;
                LOCAL.mode = PacketVoiceChantState.PREPARING;
                LOCAL.intensity = 0.0F;
                LOCAL.beamCharging = false;
            } else if (packet.getAction() == PacketVoiceChantState.SUBMITTED) {
                LOCAL.pulseTicks = VoiceChantSettings.reducedFlashing ? 5 : 10;
                LOCAL.pulseIntensity = VoiceChantSettings.releaseIntensity;
            }
            return;
        }
        VisualState state = REMOTE.get(packet.getEntityId());
        if (state == null) {
            state = new VisualState(packet.getEntityId(), false);
            REMOTE.put(packet.getEntityId(), state);
        }
        state.lastPacketTick = mc.world.getTotalWorldTime();
        if (packet.getAction() == PacketVoiceChantState.PREPARING) {
            state.mode = PacketVoiceChantState.PREPARING;
            state.intensity = 0.0F;
            state.beamCharging = false;
        } else if (packet.getAction() == PacketVoiceChantState.SPEAKING) {
            state.mode = PacketVoiceChantState.SPEAKING;
            state.intensity = packet.getIntensity();
            state.beamCharging = packet.isBeamCharging();
        } else if (packet.getAction() == PacketVoiceChantState.ENDING) {
            state.mode = PacketVoiceChantState.ENDING;
            state.intensity = 0.0F;
            state.beamCharging = false;
        } else if (packet.getAction() == PacketVoiceChantState.SUBMITTED) {
            state.pulseTicks = VoiceChantSettings.reducedFlashing ? 5 : 10;
            state.pulseIntensity = VoiceChantSettings.releaseIntensity;
        } else if (packet.getAction() == PacketVoiceChantSync.SUPPRESSED) {
            state.mode = PacketVoiceChantState.PREPARING;
            state.intensity = 0.0F;
            state.beamCharging = false;
        }
    }

    private static void tickRemote() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            REMOTE.clear();
            return;
        }
        long worldTick = mc.world.getTotalWorldTime();
        Iterator<VisualState> iterator = REMOTE.values().iterator();
        while (iterator.hasNext()) {
            VisualState state = iterator.next();
            state.tick();
            net.minecraft.entity.Entity entity = mc.world.getEntityByID(state.entityId);
            if (!(entity instanceof EntityPlayer) || entity.isDead
                    || (!state.beamActive && worldTick - state.lastPacketTick > 60L)
                    || (!state.beamActive && state.mode == PacketVoiceChantState.ENDING && state.armProgress <= 0.0F
                    && state.circleProgress <= 0.0F && state.pulseTicks <= 0)) {
                iterator.remove();
            }
        }
    }

    public static float armProgress(float partialTicks) { return LOCAL.interpolatedArm(partialTicks); }
    public static float localCircleProgress(float partialTicks) { return LOCAL.interpolatedCircle(partialTicks); }
    public static float localIntensity() { return LOCAL.intensity; }
    public static int localPulseTicks() { return LOCAL.pulseTicks; }
    public static float localPulseIntensity() { return LOCAL.pulseIntensity; }

    public static float armProgress(EntityPlayer player, float partialTicks) {
        if (player == null) return 0.0F;
        if (player == Minecraft.getMinecraft().player) return LOCAL.getArmProgress(partialTicks);
        VisualState state = REMOTE.get(player.getEntityId());
        return state == null ? 0.0F : state.getArmProgress(partialTicks);
    }

    public static VisualState stateFor(EntityPlayer player) {
        if (player == null) return null;
        return player == Minecraft.getMinecraft().player ? LOCAL : REMOTE.get(player.getEntityId());
    }

    public static void setBeamActive(int entityId, boolean active) {
        Minecraft mc = Minecraft.getMinecraft();
        VisualState state = mc.player != null && mc.player.getEntityId() == entityId
                ? LOCAL : REMOTE.get(entityId);
        if (state == null && active) {
            state = new VisualState(entityId, false);
            REMOTE.put(entityId, state);
        }
        if (state != null) {
            state.beamActive = active;
            if (active && state.local) state.pendingBeamReleaseTicks = 0;
            if (mc.world != null) state.lastPacketTick = mc.world.getTotalWorldTime();
        }
    }

    public static Collection<VisualState> renderableStates() {
        ArrayList<VisualState> states = new ArrayList<>(REMOTE.values());
        if (LOCAL.beamActive || LOCAL.pendingBeamReleaseTicks > 0 || LOCAL.armProgress > 0.0F
                || LOCAL.circleProgress > 0.0F || LOCAL.pulseTicks > 0) states.add(LOCAL);
        return states;
    }

    @SubscribeEvent public void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld().isRemote) {
            REMOTE.clear();
            LOCAL.mode = PacketVoiceChantState.ENDING;
            LOCAL.localHeld = false;
            LOCAL.beamActive = false;
            LOCAL.beamCharging = false;
            LOCAL.pendingBeamReleaseTicks = 0;
            LOCAL.armProgress = LOCAL.previousArmProgress = 0.0F;
            LOCAL.circleProgress = LOCAL.previousCircleProgress = 0.0F;
            LOCAL.beamChargeProgress = LOCAL.previousBeamChargeProgress = 0.0F;
            LOCAL.pulseTicks = 0;
        }
    }

    public static final class VisualState {
        public final int entityId;
        public final boolean local;
        private int mode = PacketVoiceChantState.ENDING;
        private boolean localHeld;
        private boolean suppressed;
        private boolean beamCharging;
        private boolean beamActive;
        private int pendingBeamReleaseTicks;
        private float intensity;
        private float armProgress;
        private float previousArmProgress;
        private float circleProgress;
        private float previousCircleProgress;
        private float beamChargeProgress;
        private float previousBeamChargeProgress;
        private float pulseIntensity;
        private int pulseTicks;
        private long lastPacketTick;

        private VisualState(int entityId, boolean local) {
            this.entityId = entityId;
            this.local = local;
        }

        private void tick() {
            previousArmProgress = armProgress;
            previousCircleProgress = circleProgress;
            previousBeamChargeProgress = beamChargeProgress;
            if (pendingBeamReleaseTicks > 0) pendingBeamReleaseTicks--;
            boolean armActive = beamActive || (local ? localHeld : mode != PacketVoiceChantState.ENDING);
            if (local && pendingBeamReleaseTicks > 0) armActive = true;
            boolean circleActive = mode == PacketVoiceChantState.SPEAKING || beamCharging;
            float armStep = 1.0F / Math.max(1, VoiceChantSettings.armExtensionTicks);
            float circleStep = 1.0F / Math.max(1, VoiceChantSettings.circleManifestationTicks);
            armProgress = approach(armProgress, armActive ? 1.0F : 0.0F, armStep);
            circleProgress = approach(circleProgress, circleActive ? 1.0F : 0.0F,
                    circleActive ? circleStep : 1.0F / Math.max(1, VoiceChantSettings.circleFadeTicks));
            beamChargeProgress = approach(beamChargeProgress, beamCharging ? 1.0F : 0.0F,
                    beamCharging ? 0.12F : 0.08F);
            if (pulseTicks > 0) pulseTicks--;
            if (circleProgress <= 0.0F) intensity = 0.0F;
        }

        private float interpolatedArm(float partialTicks) {
            return previousArmProgress + (armProgress - previousArmProgress) * partialTicks;
        }

        private float interpolatedCircle(float partialTicks) {
            return previousCircleProgress + (circleProgress - previousCircleProgress) * partialTicks;
        }

        private static float approach(float current, float target, float step) {
            if (current < target) return Math.min(target, current + step);
            return Math.max(target, current - step);
        }

        public int getMode() { return mode; }
        public float getIntensity() { return intensity; }
        public float getArmProgress(float partialTicks) { return interpolatedArm(partialTicks); }
        public float getCircleProgress(float partialTicks) { return interpolatedCircle(partialTicks); }
        public int getPulseTicks() { return pulseTicks; }
        public float getPulseIntensity() { return pulseIntensity; }
        public boolean isBeamCharging() { return beamCharging; }
        public float getBeamChargeProgress(float partialTicks) {
            return previousBeamChargeProgress + (beamChargeProgress - previousBeamChargeProgress)
                    * Math.max(0.0F, Math.min(1.0F, partialTicks));
        }
    }
}
