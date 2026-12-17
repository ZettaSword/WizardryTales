package astramusfate.wizardry_tales.chanting.voice;

import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketVoiceChantState;
import astramusfate.wizardry_tales.data.packets.PacketVoiceChantSync;
import astramusfate.wizardry_tales.suppression.ChantingSuppression;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Collections;

/** Server validation and relay for cosmetic PTT states; voice data never leaves the client. */
public final class VoiceChantServerState {
    private static final Map<UUID, State> STATES = new HashMap<>();
    private static final double TRACKING_RANGE = 64.0D;

    private VoiceChantServerState() { }

    public static void register() {
        Events events = new Events();
        MinecraftForge.EVENT_BUS.register(events);
        FMLCommonHandler.instance().bus().register(events);
    }

    public static void handle(EntityPlayerMP player, int action, float intensity, boolean beamCharging) {
        if (player == null || player.isDead) return;
        long now = player.world.getTotalWorldTime();
        UUID id = player.getUniqueID();
        State state = STATES.get(id);
        if (action == PacketVoiceChantState.PREPARING) {
            if (player.isPlayerSleeping() || player.isRiding()) return;
            state = new State(player.dimension, now);
            state.active = true;
            state.speaking = false;
            state.beamCharging = false;
            STATES.put(id, state);
            broadcast(player, PacketVoiceChantState.PREPARING, 0.0F);
        } else if (action == PacketVoiceChantState.SPEAKING) {
            if (state == null || !state.active || state.dimension != player.dimension
                    || now - state.lastStateBroadcast < 4L) return;
            state.lastStateBroadcast = now;
            state.lastUpdate = now;
            if (ChantingSuppression.blocksCast(player.world, player, null, null,
                    Collections.<String>emptyList())) {
                state.speaking = false;
                broadcast(player, PacketVoiceChantSync.SUPPRESSED, 0.0F);
                return;
            }
            state.intensity = clamp(intensity);
            state.speaking = true;
            state.beamCharging = beamCharging;
            broadcast(player, PacketVoiceChantState.SPEAKING, state.intensity, state.beamCharging);
        } else if (action == PacketVoiceChantState.ENDING) {
            if (state == null || state.dimension != player.dimension) return;
            if (state.active) broadcast(player, PacketVoiceChantState.ENDING, 0.0F, false);
            state.active = false;
            state.speaking = false;
            state.beamCharging = false;
            state.endedAt = now;
            state.lastUpdate = now;
        } else if (action == PacketVoiceChantState.SUBMITTED) {
            if (state == null || state.dimension != player.dimension
                    || (state.active && now - state.lastUpdate > 120L)
                    || (!state.active && now - state.endedAt > 120L)) return;
            state.pendingCastUntil = now + 100L;
            state.lastUpdate = now;
        } else if (action == PacketVoiceChantState.KEEPALIVE) {
            if (state != null && state.active && state.dimension == player.dimension) {
                state.lastUpdate = now;
                state.beamCharging = beamCharging && state.speaking;
            }
        }
    }

    /** Called only after the server has committed the first successful Chanting action. */
    public static void onChantAccepted(EntityPlayerMP player) {
        State state = STATES.get(player.getUniqueID());
        if (state == null || state.dimension != player.dimension) return;
        long now = player.world.getTotalWorldTime();
        if (state.pendingCastUntil < now) return;
        state.pendingCastUntil = 0L;
        broadcast(player, PacketVoiceChantState.SUBMITTED, 1.0F, false);
    }

    private static void broadcast(EntityPlayerMP player, int action, float intensity) {
        broadcast(player, action, intensity, false);
    }

    private static void broadcast(EntityPlayerMP player, int action, float intensity, boolean beamCharging) {
        PacketMagic.net.sendToAllAround(new PacketVoiceChantSync(player.dimension, player.getEntityId(), action, intensity, beamCharging),
                new NetworkRegistry.TargetPoint(player.dimension, player.posX, player.posY, player.posZ, TRACKING_RANGE));
    }

    private static void sendState(EntityPlayerMP tracker, EntityPlayerMP subject, State state) {
        int action = state.speaking ? PacketVoiceChantState.SPEAKING : PacketVoiceChantState.PREPARING;
        PacketMagic.net.sendTo(new PacketVoiceChantSync(subject.dimension, subject.getEntityId(), action,
                state.speaking ? state.intensity : 0.0F, state.beamCharging), tracker);
    }

    private static float clamp(float value) {
        return Float.isNaN(value) || Float.isInfinite(value) ? 0.0F : Math.max(0.0F, Math.min(1.0F, value));
    }

    private static void clear(EntityPlayerMP player) {
        State state = STATES.remove(player.getUniqueID());
        if (state != null && state.active) broadcast(player, PacketVoiceChantState.ENDING, 0.0F);
    }

    private static final class State {
        final int dimension;
        long lastUpdate;
        long lastStateBroadcast = Long.MIN_VALUE / 2L;
        long endedAt;
        long pendingCastUntil;
        boolean active;
        boolean speaking;
        boolean beamCharging;
        float intensity;

        State(int dimension, long now) {
            this.dimension = dimension;
            this.lastUpdate = now;
            this.endedAt = now;
        }
    }

    public static final class Events {
        @SubscribeEvent public void onPlayerTick(TickEvent.PlayerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || event.player.world.isRemote
                    || !(event.player instanceof EntityPlayerMP)) return;
            EntityPlayerMP player = (EntityPlayerMP) event.player;
            State state = STATES.get(player.getUniqueID());
            if (state == null) return;
            long now = player.world.getTotalWorldTime();
            if (state.dimension != player.dimension || now - state.lastUpdate > 120L
                    || (!state.active && state.pendingCastUntil == 0L && now - state.endedAt > 120L)) {
                clear(player);
            }
        }

        @SubscribeEvent public void onLogout(PlayerLoggedOutEvent event) {
            if (event.player instanceof EntityPlayerMP) clear((EntityPlayerMP) event.player);
        }

        @SubscribeEvent public void onDeath(LivingDeathEvent event) {
            if (event.getEntityLiving() instanceof EntityPlayerMP) clear((EntityPlayerMP) event.getEntityLiving());
        }

        @SubscribeEvent public void onDimensionChange(PlayerChangedDimensionEvent event) {
            if (event.player instanceof EntityPlayerMP) clear((EntityPlayerMP) event.player);
        }

        @SubscribeEvent public void onStartTracking(StartTracking event) {
            if (!(event.getEntityPlayer() instanceof EntityPlayerMP) || !(event.getTarget() instanceof EntityPlayerMP)) return;
            EntityPlayerMP tracker = (EntityPlayerMP) event.getEntityPlayer();
            EntityPlayerMP subject = (EntityPlayerMP) event.getTarget();
            State state = STATES.get(subject.getUniqueID());
            if (state != null && state.active && state.dimension == subject.dimension) {
                sendState(tracker, subject, state);
            }
        }
    }
}
