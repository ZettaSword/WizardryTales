package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server-authored, bounded visual event. No gameplay state is carried by this packet. */
public final class PacketChantVisual implements IMessage {
    private int dimension;
    private int entityId;
    private int durationTicks;
    private int potency;
    private double x, y, z;
    private String visualId = "";
    private boolean blockTarget;
    private boolean removed;

    public PacketChantVisual() { }

    public PacketChantVisual(int dimension, String visualId, int entityId, boolean blockTarget,
                             double x, double y, double z, int durationTicks, int potency) {
        this(dimension, visualId, entityId, blockTarget, x, y, z, durationTicks, potency, false);
    }

    public PacketChantVisual(int dimension, String visualId, int entityId, boolean blockTarget,
                             double x, double y, double z, int durationTicks, int potency, boolean removed) {
        this.dimension = dimension;
        this.visualId = visualId == null ? "" : visualId.substring(0, Math.min(64, visualId.length()));
        this.entityId = entityId;
        this.blockTarget = blockTarget;
        this.x = x; this.y = y; this.z = z;
        this.durationTicks = Math.max(1, Math.min(6000, durationTicks));
        this.potency = Math.max(1, Math.min(10, potency));
        this.removed = removed;
    }

    @Override public void toBytes(ByteBuf buf) {
        buf.writeInt(dimension);
        ByteBufUtils.writeUTF8String(buf, visualId);
        buf.writeInt(entityId);
        buf.writeBoolean(blockTarget);
        buf.writeDouble(x); buf.writeDouble(y); buf.writeDouble(z);
        buf.writeShort(durationTicks);
        buf.writeByte(potency);
        buf.writeBoolean(removed);
    }

    @Override public void fromBytes(ByteBuf buf) {
        dimension = buf.readInt();
        visualId = ByteBufUtils.readUTF8String(buf);
        if (visualId.length() > 64) visualId = visualId.substring(0, 64);
        entityId = buf.readInt();
        blockTarget = buf.readBoolean();
        x = buf.readDouble(); y = buf.readDouble(); z = buf.readDouble();
        durationTicks = Math.max(1, Math.min(6000, buf.readUnsignedShort()));
        potency = Math.max(1, Math.min(10, buf.readUnsignedByte()));
        removed = buf.readBoolean();
    }

    public int getDimension() { return dimension; }
    public int getEntityId() { return entityId; }
    public int getDurationTicks() { return durationTicks; }
    public int getPotency() { return potency; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getZ() { return z; }
    public String getVisualId() { return visualId; }
    public boolean isBlockTarget() { return blockTarget; }
    public boolean isRemoved() { return removed; }

    public static final class Handler implements IMessageHandler<PacketChantVisual, IMessage> {
        @Override public IMessage onMessage(PacketChantVisual message, MessageContext context) {
            if (context.side.isClient()) {
                WizardryTales.proxy.handleChantVisual(message);
            }
            return null;
        }
    }
}
