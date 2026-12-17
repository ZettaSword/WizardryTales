package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Sends the temporary block highlights produced by the sense chant to its caster. */
public class PacketSenseMarkers implements IMessage {
    private static final int MAX_MARKERS = 1024;
    private int dimension;
    private int durationTicks;
    private List<BlockPos> positions = new ArrayList<>();
    private Set<BlockPos> redPositions = new HashSet<>();

    public PacketSenseMarkers() {
    }

    public PacketSenseMarkers(List<BlockPos> positions, Set<BlockPos> redPositions,
                              int dimension, int durationTicks) {
        this.dimension = dimension;
        this.durationTicks = durationTicks;
        int count = Math.min(MAX_MARKERS, positions == null ? 0 : positions.size());
        Set<BlockPos> red = redPositions == null ? new HashSet<>() : new HashSet<>(redPositions);
        for (int i = 0; i < count; i++) {
            BlockPos pos = positions.get(i).toImmutable();
            this.positions.add(pos);
            if (red.contains(pos)) this.redPositions.add(pos);
        }
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(dimension);
        buffer.writeInt(durationTicks);
        buffer.writeShort(positions.size());
        for (BlockPos pos : positions) {
            buffer.writeInt(pos.getX());
            buffer.writeInt(pos.getY());
            buffer.writeInt(pos.getZ());
            buffer.writeBoolean(redPositions.contains(pos));
        }
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        dimension = buffer.readInt();
        durationTicks = buffer.readInt();
        int count = Math.min(MAX_MARKERS, buffer.readUnsignedShort());
        positions = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            BlockPos pos = new BlockPos(buffer.readInt(), buffer.readInt(), buffer.readInt());
            positions.add(pos);
            if (buffer.readBoolean()) redPositions.add(pos);
        }
    }

    public static class Handler implements IMessageHandler<PacketSenseMarkers, IMessage> {
        @Override
        public IMessage onMessage(PacketSenseMarkers message, MessageContext context) {
            if (context.side.isClient()) {
                WizardryTales.proxy.handleSenseMarkers(message.positions, message.redPositions,
                        message.dimension, message.durationTicks);
            }
            return null;
        }
    }
}
