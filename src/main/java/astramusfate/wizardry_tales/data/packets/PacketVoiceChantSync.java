package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server-authored, low-bandwidth cosmetic state for nearby player trackers. */
public final class PacketVoiceChantSync implements IMessage {
    public static final int SUPPRESSED = 4;
    private int dimension;
    private int entityId;
    private int action;
    private float intensity;
    private boolean beamCharging;

    public PacketVoiceChantSync() { }

    public PacketVoiceChantSync(int dimension, int entityId, int action, float intensity) {
        this(dimension, entityId, action, intensity, false);
    }

    public PacketVoiceChantSync(int dimension, int entityId, int action, float intensity, boolean beamCharging) {
        this.dimension = dimension;
        this.entityId = entityId;
        this.action = Math.max(PacketVoiceChantState.PREPARING,
                Math.min(SUPPRESSED, action));
        this.intensity = Float.isNaN(intensity) || Float.isInfinite(intensity)
                ? 0.0F : Math.max(0.0F, Math.min(1.0F, intensity));
        this.beamCharging = beamCharging;
    }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeInt(dimension);
        buffer.writeInt(entityId);
        buffer.writeByte(action);
        buffer.writeFloat(intensity);
        buffer.writeBoolean(beamCharging);
    }

    @Override public void fromBytes(ByteBuf buffer) {
        dimension = buffer.readInt();
        entityId = buffer.readInt();
        action = Math.max(PacketVoiceChantState.PREPARING,
                Math.min(SUPPRESSED, buffer.readUnsignedByte()));
        float value = buffer.readFloat();
        intensity = Float.isNaN(value) || Float.isInfinite(value)
                ? 0.0F : Math.max(0.0F, Math.min(1.0F, value));
        beamCharging = buffer.readBoolean();
    }

    public int getDimension() { return dimension; }
    public int getEntityId() { return entityId; }
    public int getAction() { return action; }
    public float getIntensity() { return intensity; }
    public boolean isBeamCharging() { return beamCharging; }

    public static final class Handler implements IMessageHandler<PacketVoiceChantSync, IMessage> {
        @Override public IMessage onMessage(PacketVoiceChantSync message, MessageContext context) {
            if (context.side.isClient()) WizardryTales.proxy.handleVoiceChantSync(message);
            return null;
        }
    }
}
