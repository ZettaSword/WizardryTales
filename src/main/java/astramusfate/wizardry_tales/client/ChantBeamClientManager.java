package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.data.packets.PacketBeamState;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Client cache of server-owned beam snapshots. This class never performs gameplay targeting. */
public final class ChantBeamClientManager {
    private static final Map<Integer, BeamState> BEAMS = new HashMap<>();

    public static void receive(PacketBeamState packet) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.world.provider.getDimension() != packet.getDimension()) return;
        int id = packet.getCasterEntityId();
        long now = mc.world.getTotalWorldTime();
        BeamState state = BEAMS.get(id);
        if (packet.getAction() == PacketBeamState.ACTIVE) {
            if (state == null) {
                state = new BeamState(id);
                BEAMS.put(id, state);
            }
            state.previousEndpoint = state.endpoint == null
                    ? new Vec3d(packet.getX(), packet.getY(), packet.getZ()) : state.endpoint;
            state.endpoint = new Vec3d(packet.getX(), packet.getY(), packet.getZ());
            state.power = packet.getPower();
            state.dimension = packet.getDimension();
            state.maximumTicks = packet.getMaximumTicks();
            state.remainingAtSync = packet.getRemainingTicks();
            state.buildup = packet.getBuildup();
            state.maximumPotency = packet.getMaximumPotency();
            state.visualScale = packet.getVisualScale();
            state.targetValid = packet.hasValidTarget();
            state.lastSyncTick = now;
            state.lastPacketTick = now;
            state.active = true;
            state.fadeStartWidth = 1.0F;
            state.fadeStartTick = 0L;
            state.fadeTicks = 0;
            VoiceChantVisualManager.setBeamActive(id, true);
        } else {
            if (state == null) return;
            state.fadeStartWidth = state.getWidthFade(0.0F);
            state.active = false;
            state.lastPacketTick = now;
            state.fadeStartTick = now;
            state.fadeTicks = Math.max(0, packet.getFadeTicks());
            state.remainingAtSync = 0;
            VoiceChantVisualManager.setBeamActive(id, false);
            if (state.fadeTicks == 0) BEAMS.remove(id);
        }
    }

    public static Collection<BeamState> states() { return BEAMS.values(); }

    /** Returns active beam powers whose visible endpoint is close to this block. */
    public static String activePowerNear(World world, BlockPos pos) {
        if (world == null || pos == null || BEAMS.isEmpty()) return null;
        int dimension = world.provider.getDimension();
        Vec3d center = new Vec3d(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        for (BeamState state : BEAMS.values()) {
            if (!state.active || state.dimension != dimension || state.endpoint == null
                    || state.endpoint.squareDistanceTo(center) > 16.0D) continue;
            return state.power + " casterEntity=" + state.casterEntityId
                    + " endpoint=" + state.endpoint;
        }
        return null;
    }

    public static BeamState localState() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.player == null ? null : BEAMS.get(mc.player.getEntityId());
    }

    @SubscribeEvent public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            clear();
            return;
        }
        long now = mc.world.getTotalWorldTime();
        Iterator<BeamState> iterator = BEAMS.values().iterator();
        while (iterator.hasNext()) {
            BeamState state = iterator.next();
            state.previousEndpoint = state.endpoint;
            Entity caster = mc.world.getEntityByID(state.casterEntityId);
            if (!(caster instanceof EntityPlayer) || caster.isDead
                    || state.dimension != mc.world.provider.getDimension()) {
                VoiceChantVisualManager.setBeamActive(state.casterEntityId, false);
                iterator.remove();
                continue;
            }
            // A lost tracking stream must never leave a phantom beam or a stuck arm pose.
            if (state.active && now - state.lastPacketTick > 40L) {
                state.fadeStartWidth = state.getWidthFade(0.0F);
                state.active = false;
                state.fadeStartTick = now;
                state.fadeTicks = 6;
                VoiceChantVisualManager.setBeamActive(state.casterEntityId, false);
            }
            if (!state.active && now - state.fadeStartTick >= state.fadeTicks) {
                iterator.remove();
            }
        }
    }

    @SubscribeEvent public void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld().isRemote) clear();
    }

    private static void clear() {
        for (BeamState state : BEAMS.values()) {
            VoiceChantVisualManager.setBeamActive(state.casterEntityId, false);
        }
        BEAMS.clear();
    }

    public static final class BeamState {
        public final int casterEntityId;
        private int dimension;
        private String power = "";
        private Vec3d endpoint;
        private Vec3d previousEndpoint;
        private int maximumTicks = 1;
        private int remainingAtSync;
        private int buildup;
        private int maximumPotency = 1;
        private float visualScale = 1.0F;
        private long lastSyncTick;
        private long lastPacketTick;
        private long fadeStartTick;
        private int fadeTicks;
        private float fadeStartWidth = 1.0F;
        private boolean active;
        private boolean targetValid;

        private BeamState(int casterEntityId) { this.casterEntityId = casterEntityId; }

        public boolean isActive() { return active; }
        public String getPower() { return power; }
        public int getBuildup() { return buildup; }
        public int getMaximumPotency() { return maximumPotency; }
        public float getVisualScale() { return visualScale; }
        public boolean hasValidTarget() { return targetValid; }
        public int getMaximumTicks() { return maximumTicks; }

        public int getRemainingTicks() {
            Minecraft mc = Minecraft.getMinecraft();
            long now = mc.world == null ? lastSyncTick : mc.world.getTotalWorldTime();
            return active ? (int) Math.max(0L, remainingAtSync - Math.max(0L, now - lastSyncTick)) : 0;
        }

        public int getRemainingSeconds() { return (getRemainingTicks() + 19) / 20; }

        public Vec3d getEndpoint(float partialTicks) {
            if (endpoint == null) return null;
            Vec3d from = previousEndpoint == null ? endpoint : previousEndpoint;
            return from.add(endpoint.subtract(from).scale(Math.max(0.0F, Math.min(1.0F, partialTicks))));
        }

        /** Smoothly narrows the active ray over its final fifth (at most five seconds). */
        public float getWidthFade(float partialTicks) {
            if (!active) {
                if (fadeTicks <= 0) return 0.0F;
                Minecraft mc = Minecraft.getMinecraft();
                long now = mc.world == null ? fadeStartTick + fadeTicks : mc.world.getTotalWorldTime();
                float t = Math.max(0.0F, Math.min(1.0F,
                        (now - fadeStartTick + partialTicks) / (float) fadeTicks));
                float smooth = t * t * (3.0F - 2.0F * t);
                return fadeStartWidth * (1.0F - smooth);
            }
            int remaining = getRemainingTicks();
            int fadeWindow = Math.min(100, Math.max(20, maximumTicks / 5));
            float t = Math.max(0.0F, Math.min(1.0F, (remaining - partialTicks) / (float) fadeWindow));
            return t * t * (3.0F - 2.0F * t);
        }
    }
}
