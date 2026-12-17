package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.io.IOException;

/** Incremental block and tile-entity update for a leased remote portal world. */
public final class PacketPortalViewBlockUpdate implements IMessage {
    private int portalEntityId;
    private long lease;
    public long getLease() { return lease; }
    private int dimension;
    private long position;
    private int stateId;
    private NBTTagCompound tileData;

    public PacketPortalViewBlockUpdate() { }

    public PacketPortalViewBlockUpdate(long lease, int portalEntityId, int dimension, BlockPos position,
                                       IBlockState state, NBTTagCompound tileData) {
        this.lease = lease;
        this.portalEntityId = portalEntityId;
        this.dimension = dimension;
        this.position = position.toLong();
        this.stateId = Block.getStateId(state);
        this.tileData = tileData == null ? null : tileData.copy();
    }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeLong(lease);
        buffer.writeInt(portalEntityId);
        buffer.writeInt(dimension);
        buffer.writeLong(position);
        buffer.writeInt(stateId);
        buffer.writeBoolean(tileData != null);
        if (tileData != null) {
            new PacketBuffer(buffer).writeCompoundTag(tileData);
        }
    }

    @Override public void fromBytes(ByteBuf buffer) {
        lease = buffer.readLong();
        portalEntityId = buffer.readInt();
        dimension = buffer.readInt();
        position = buffer.readLong();
        stateId = buffer.readInt();
        if (buffer.readBoolean()) {
            try {
                tileData = new PacketBuffer(buffer).readCompoundTag();
            } catch (IOException exception) {
                throw new IllegalStateException("Could not deserialize portal-view tile data.", exception);
            }
        } else {
            tileData = null;
        }
    }

    public int getPortalEntityId() { return portalEntityId; }
    public int getDimension() { return dimension; }
    public BlockPos getPosition() { return BlockPos.fromLong(position); }
    public IBlockState getState() { return Block.getStateById(stateId); }
    public NBTTagCompound getTileData() { return tileData == null ? null : tileData.copy(); }

    public static final class Handler implements IMessageHandler<PacketPortalViewBlockUpdate, IMessage> {
        @Override public IMessage onMessage(PacketPortalViewBlockUpdate message, MessageContext context) {
            if (context.side.isClient()) WizardryTales.proxy.handlePortalViewBlockUpdate(context.netHandler, message);
            return null;
        }
    }
}
