package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Synchronizes the client visual when a Lava Lure rune triggers or finishes.
 */
public class PacketLavaLureRune implements IMessage {
    public static final int TRIGGERED = 0;
    public static final int REMOVE = 1;

    private int x;
    private int y;
    private int z;
    private int dimension;
    private int state;

    public PacketLavaLureRune() {
    }

    public PacketLavaLureRune(BlockPos pos, int dimension, int state) {
        this.x = pos.getX();
        this.y = pos.getY();
        this.z = pos.getZ();
        this.dimension = dimension;
        this.state = state;
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public int getZ() { return z; }
    public int getDimension() { return dimension; }
    public int getState() { return state; }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(x);
        buffer.writeInt(y);
        buffer.writeInt(z);
        buffer.writeInt(dimension);
        buffer.writeByte(state);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        x = buffer.readInt();
        y = buffer.readInt();
        z = buffer.readInt();
        dimension = buffer.readInt();
        state = buffer.readUnsignedByte();
    }

    public static class Handler implements IMessageHandler<PacketLavaLureRune, IMessage> {
        @Override
        public IMessage onMessage(PacketLavaLureRune message, MessageContext context) {
            if (context.side.isClient()) WizardryTales.proxy.handleLavaLureRune(
                    message.x, message.y, message.z, message.dimension, message.state);
            return null;
        }
    }
}
