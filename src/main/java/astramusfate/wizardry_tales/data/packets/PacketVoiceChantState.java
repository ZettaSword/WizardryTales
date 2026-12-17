package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.chanting.voice.VoiceChantServerState;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Client request for a cosmetic voice-casting state; it never triggers a chant. */
public final class PacketVoiceChantState implements IMessage {
    public static final int PREPARING = 0;
    public static final int SPEAKING = 1;
    public static final int ENDING = 2;
    public static final int SUBMITTED = 3;
    public static final int KEEPALIVE = 4;

    private int action;
    private float intensity;
    private boolean beamCharging;

    public PacketVoiceChantState() { }

    public PacketVoiceChantState(int action, float intensity) {
        this(action, intensity, false);
    }

    public PacketVoiceChantState(int action, float intensity, boolean beamCharging) {
        this.action = Math.max(PREPARING, Math.min(KEEPALIVE, action));
        this.intensity = Float.isNaN(intensity) || Float.isInfinite(intensity)
                ? 0.0F : Math.max(0.0F, Math.min(1.0F, intensity));
        this.beamCharging = beamCharging;
    }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeByte(action);
        buffer.writeFloat(intensity);
        buffer.writeBoolean(beamCharging);
    }

    @Override public void fromBytes(ByteBuf buffer) {
        action = Math.max(PREPARING, Math.min(KEEPALIVE, buffer.readUnsignedByte()));
        float value = buffer.readFloat();
        intensity = Float.isNaN(value) || Float.isInfinite(value)
                ? 0.0F : Math.max(0.0F, Math.min(1.0F, value));
        beamCharging = buffer.readBoolean();
    }

    public static final class Handler implements IMessageHandler<PacketVoiceChantState, IMessage> {
        @Override public IMessage onMessage(PacketVoiceChantState message, MessageContext context) {
            EntityPlayerMP sender = context.getServerHandler().player;
            sender.getServerWorld().addScheduledTask(() ->
                    VoiceChantServerState.handle(sender, message.action, message.intensity, message.beamCharging));
            return null;
        }
    }
}
