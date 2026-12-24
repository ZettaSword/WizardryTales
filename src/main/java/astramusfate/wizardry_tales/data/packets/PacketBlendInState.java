package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server-authored block appearance for a player using the Blend In chant. */
public final class PacketBlendInState implements IMessage {
    private int dimension;
    private int entityId;
    private boolean active;
    private NBTTagCompound blockState;
    private long sourcePosition;
    private int remainingTicks;

    public PacketBlendInState() { }

    public PacketBlendInState(int dimension, int entityId, boolean active,
                              NBTTagCompound blockState, long sourcePosition, int remainingTicks) {
        this.dimension = dimension;
        this.entityId = entityId;
        this.active = active;
        this.blockState = blockState == null ? null : blockState.copy();
        this.sourcePosition = sourcePosition;
        this.remainingTicks = Math.max(0, remainingTicks);
    }

    public int getDimension() { return dimension; }
    public int getEntityId() { return entityId; }
    public boolean isActive() { return active; }
    public NBTTagCompound getBlockStateTag() { return blockState == null ? null : blockState.copy(); }
    public long getSourcePosition() { return sourcePosition; }
    public int getRemainingTicks() { return remainingTicks; }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeInt(dimension);
        buffer.writeInt(entityId);
        buffer.writeBoolean(active);
        ByteBufUtils.writeTag(buffer, blockState);
        buffer.writeLong(sourcePosition);
        buffer.writeInt(remainingTicks);
    }

    @Override public void fromBytes(ByteBuf buffer) {
        dimension = buffer.readInt();
        entityId = buffer.readInt();
        active = buffer.readBoolean();
        blockState = ByteBufUtils.readTag(buffer);
        sourcePosition = buffer.readLong();
        remainingTicks = Math.max(0, buffer.readInt());
    }

    public static final class Handler implements IMessageHandler<PacketBlendInState, IMessage> {
        @Override public IMessage onMessage(PacketBlendInState message, MessageContext context) {
            if (context.side.isClient()) WizardryTales.proxy.handleBlendInState(message);
            return null;
        }
    }
}
