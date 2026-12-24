package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server-authored sleeping pose and carried-mob appearance. */
public final class PacketSleepState implements IMessage {
    private int dimension;
    private int entityId;
    private boolean sleeping;
    private boolean carried;
    private int color;
    private int remainingTicks;

    public PacketSleepState() { }

    public PacketSleepState(int dimension, int entityId, boolean sleeping, boolean carried,
                            int color, int remainingTicks) {
        this.dimension = dimension;
        this.entityId = entityId;
        this.sleeping = sleeping;
        this.carried = sleeping && carried;
        this.color = color & 0xFFFFFF;
        this.remainingTicks = Math.max(0, remainingTicks);
    }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeInt(dimension);
        buffer.writeInt(entityId);
        buffer.writeBoolean(sleeping);
        buffer.writeBoolean(carried);
        buffer.writeMedium(color & 0xFFFFFF);
        buffer.writeInt(remainingTicks);
    }

    @Override public void fromBytes(ByteBuf buffer) {
        dimension = buffer.readInt();
        entityId = buffer.readInt();
        sleeping = buffer.readBoolean();
        carried = buffer.readBoolean();
        color = buffer.readUnsignedMedium() & 0xFFFFFF;
        remainingTicks = Math.max(0, buffer.readInt());
    }

    public int getDimension() { return dimension; }
    public int getEntityId() { return entityId; }
    public boolean isSleeping() { return sleeping; }
    public boolean isCarried() { return carried; }
    public int getColor() { return color; }
    public int getRemainingTicks() { return remainingTicks; }

    public static final class Handler implements IMessageHandler<PacketSleepState, IMessage> {
        @Override public IMessage onMessage(PacketSleepState message, MessageContext context) {
            if (context.side.isClient()) WizardryTales.proxy.handleSleepState(message);
            return null;
        }
    }
}
