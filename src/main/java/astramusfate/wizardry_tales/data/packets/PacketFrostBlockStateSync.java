package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server snapshot used to repair a client block state that is still air after a loaded chunk update. */
public final class PacketFrostBlockStateSync implements IMessage {
    private int dimension;
    private long position;
    private int stateId;
    private String blockId = "";

    public PacketFrostBlockStateSync() { }

    public PacketFrostBlockStateSync(int dimension, BlockPos position, IBlockState state) {
        this.dimension = dimension;
        this.position = position == null ? 0L : position.toLong();
        this.stateId = Block.getStateId(state);
        ResourceLocation id = state == null ? null : state.getBlock().getRegistryName();
        this.blockId = id == null ? "" : id.toString();
    }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeInt(dimension);
        buffer.writeLong(position);
        buffer.writeInt(stateId);
        ByteBufUtils.writeUTF8String(buffer, blockId);
    }

    @Override public void fromBytes(ByteBuf buffer) {
        dimension = buffer.readInt();
        position = buffer.readLong();
        stateId = buffer.readInt();
        blockId = ByteBufUtils.readUTF8String(buffer);
    }

    public int getDimension() { return dimension; }
    public BlockPos getPosition() { return BlockPos.fromLong(position); }
    public IBlockState getState() { return Block.getStateById(stateId); }
    public String getBlockId() { return blockId; }

    public static final class Handler implements IMessageHandler<PacketFrostBlockStateSync, IMessage> {
        @Override public IMessage onMessage(PacketFrostBlockStateSync message, MessageContext context) {
            if (context.side.isClient()) WizardryTales.proxy.handleFrostBlockStateSync(message);
            return null;
        }
    }
}
