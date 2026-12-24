package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server-authored flight authorization and wing appearance for the active dimension. */
public final class PacketMagicalFlightState implements IMessage {
    private int dimension;
    private int entityId;
    private boolean active;
    private int color;
    private float maximumSpeed;
    private float acceleration;
    private float braking;
    private boolean visualOnly;
    private boolean effects;
    private int flightMode;
    private boolean noGravity;

    public PacketMagicalFlightState() { }

    public PacketMagicalFlightState(int dimension, int entityId, boolean active, int color,
                                    float maximumSpeed, float acceleration, float braking,
                                    boolean visualOnly, boolean effects, int flightMode,
                                    boolean noGravity) {
        this.dimension = dimension;
        this.entityId = entityId;
        this.active = active;
        this.color = color & 0xFFFFFF;
        this.maximumSpeed = clamp(maximumSpeed, 0.0F, 1.5F);
        this.acceleration = clamp(acceleration, 0.001F, 0.5F);
        this.braking = clamp(braking, 0.001F, 0.5F);
        this.visualOnly = visualOnly;
        this.effects = effects;
        this.flightMode = active ? Math.max(0, Math.min(4, flightMode)) : 0;
        this.noGravity = noGravity;
    }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeInt(dimension);
        buffer.writeInt(entityId);
        buffer.writeBoolean(active);
        buffer.writeMedium(color & 0xFFFFFF);
        buffer.writeFloat(maximumSpeed);
        buffer.writeFloat(acceleration);
        buffer.writeFloat(braking);
        buffer.writeBoolean(visualOnly);
        buffer.writeBoolean(effects);
        buffer.writeByte(flightMode);
        buffer.writeBoolean(noGravity);
    }

    @Override public void fromBytes(ByteBuf buffer) {
        dimension = buffer.readInt();
        entityId = buffer.readInt();
        active = buffer.readBoolean();
        color = buffer.readUnsignedMedium() & 0xFFFFFF;
        maximumSpeed = clamp(buffer.readFloat(), 0.0F, 1.5F);
        acceleration = clamp(buffer.readFloat(), 0.001F, 0.5F);
        braking = clamp(buffer.readFloat(), 0.001F, 0.5F);
        visualOnly = buffer.readBoolean();
        effects = buffer.readBoolean();
        flightMode = Math.max(0, Math.min(4, buffer.readByte()));
        noGravity = buffer.readBoolean();
    }

    public int getDimension() { return dimension; }
    public int getEntityId() { return entityId; }
    public boolean isActive() { return active; }
    public int getColor() { return color; }
    public float getMaximumSpeed() { return maximumSpeed; }
    public float getAcceleration() { return acceleration; }
    public float getBraking() { return braking; }
    public boolean isVisualOnly() { return visualOnly; }
    public boolean hasEffects() { return effects; }
    public int getFlightMode() { return flightMode; }
    public boolean hasNoGravity() { return noGravity; }

    public static final class Handler implements IMessageHandler<PacketMagicalFlightState, IMessage> {
        @Override public IMessage onMessage(PacketMagicalFlightState message, MessageContext context) {
            if (context.side.isClient()) WizardryTales.proxy.handleMagicalFlightState(message);
            return null;
        }
    }

    private static float clamp(float value, float minimum, float maximum) {
        if (Float.isNaN(value) || Float.isInfinite(value)) return minimum;
        return Math.max(minimum, Math.min(maximum, value));
    }
}
