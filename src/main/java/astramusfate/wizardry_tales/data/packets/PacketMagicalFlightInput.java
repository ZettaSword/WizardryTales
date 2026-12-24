package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.chanting.FlyManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Small, bounded flight-control sample. The server remains responsible for velocity and duration. */
public final class PacketMagicalFlightInput implements IMessage {
    private byte forward;
    private byte strafe;
    private byte vertical;

    public PacketMagicalFlightInput() { }

    public PacketMagicalFlightInput(float forward, float strafe, float vertical) {
        this.forward = encode(forward);
        this.strafe = encode(strafe);
        this.vertical = encode(vertical);
    }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeByte(forward);
        buffer.writeByte(strafe);
        buffer.writeByte(vertical);
    }

    @Override public void fromBytes(ByteBuf buffer) {
        forward = buffer.readByte();
        strafe = buffer.readByte();
        vertical = buffer.readByte();
    }

    public static final class Handler implements IMessageHandler<PacketMagicalFlightInput, IMessage> {
        @Override public IMessage onMessage(PacketMagicalFlightInput message, MessageContext context) {
            if (context.side.isServer()) {
                EntityPlayerMP player = context.getServerHandler().player;
                player.getServerWorld().addScheduledTask(() -> FlyManager.updateInput(player,
                        decode(message.forward), decode(message.strafe), decode(message.vertical)));
            }
            return null;
        }
    }

    private static byte encode(float value) {
        if (Float.isNaN(value) || Float.isInfinite(value)) return 0;
        return (byte) Math.round(Math.max(-1.0F, Math.min(1.0F, value)) * 127.0F);
    }

    private static float decode(byte value) { return Math.max(-127, Math.min(127, (int) value)) / 127.0F; }
}
