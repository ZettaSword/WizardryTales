package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server-authored, throttled beam pose, endpoint, buildup and lifetime snapshot. */
public final class PacketBeamState implements IMessage {
    public static final int ACTIVE = 0;
    public static final int END = 1;

    private int action, dimension, casterEntityId;
    private String power = "";
    private double x, y, z;
    private int maximumTicks, remainingTicks, buildup, maximumPotency, fadeTicks;
    private float visualScale = 1.0F;
    private boolean targetValid;

    public PacketBeamState() { }

    public PacketBeamState(int action, int dimension, int casterEntityId, String power,
                           double x, double y, double z, int maximumTicks, int remainingTicks,
                           int buildup, int maximumPotency, float visualScale, int fadeTicks,
                           boolean targetValid) {
        this.action = action;
        this.dimension = dimension;
        this.casterEntityId = casterEntityId;
        this.power = power == null ? "" : power;
        this.x = x; this.y = y; this.z = z;
        this.maximumTicks = Math.max(1, maximumTicks);
        this.remainingTicks = Math.max(0, remainingTicks);
        this.buildup = Math.max(0, buildup);
        this.maximumPotency = Math.max(1, maximumPotency);
        this.visualScale = clampVisualScale(visualScale);
        this.fadeTicks = Math.max(0, fadeTicks);
        this.targetValid = targetValid;
    }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeByte(action); buffer.writeInt(dimension); buffer.writeInt(casterEntityId);
        ByteBufUtils.writeUTF8String(buffer, power);
        buffer.writeDouble(x); buffer.writeDouble(y); buffer.writeDouble(z);
        buffer.writeInt(maximumTicks); buffer.writeInt(remainingTicks);
        buffer.writeInt(buildup); buffer.writeInt(maximumPotency); buffer.writeFloat(visualScale);
        buffer.writeInt(fadeTicks);
        buffer.writeBoolean(targetValid);
    }

    @Override public void fromBytes(ByteBuf buffer) {
        action = buffer.readUnsignedByte() == END ? END : ACTIVE;
        dimension = buffer.readInt(); casterEntityId = buffer.readInt();
        power = ByteBufUtils.readUTF8String(buffer);
        x = buffer.readDouble(); y = buffer.readDouble(); z = buffer.readDouble();
        maximumTicks = Math.max(1, buffer.readInt()); remainingTicks = Math.max(0, buffer.readInt());
        buildup = Math.max(0, buffer.readInt()); maximumPotency = Math.max(1, buffer.readInt());
        visualScale = clampVisualScale(buffer.readFloat());
        fadeTicks = Math.max(0, buffer.readInt());
        targetValid = buffer.readBoolean();
    }

    public int getAction() { return action; }
    public int getDimension() { return dimension; }
    public int getCasterEntityId() { return casterEntityId; }
    public String getPower() { return power; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getZ() { return z; }
    public int getMaximumTicks() { return maximumTicks; }
    public int getRemainingTicks() { return remainingTicks; }
    public int getBuildup() { return buildup; }
    public int getMaximumPotency() { return maximumPotency; }
    public float getVisualScale() { return visualScale; }
    public int getFadeTicks() { return fadeTicks; }
    public boolean hasValidTarget() { return targetValid; }

    private static float clampVisualScale(float value) {
        if (Float.isNaN(value) || Float.isInfinite(value)) return 1.0F;
        return Math.max(0.5F, Math.min(4.0F, value));
    }

    public static final class Handler implements IMessageHandler<PacketBeamState, IMessage> {
        @Override public IMessage onMessage(PacketBeamState message, MessageContext context) {
            if (context.side.isClient()) WizardryTales.proxy.handleBeamState(message);
            return null;
        }
    }
}
