package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.chanting.telekinesis.TelekinesisManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Client request for a limited Telekinesis control action; target identity stays server-side. */
public final class PacketTelekinesisControl implements IMessage {
    public static final int RELEASE = 0;
    public static final int PLACE = 1;
    public static final int DISTANCE = 2;
    private int action;
    private int steps;

    public PacketTelekinesisControl() { }
    public PacketTelekinesisControl(int action, int steps) { this.action = action; this.steps = Math.max(-8, Math.min(8, steps)); }
    @Override public void toBytes(ByteBuf buffer) { buffer.writeByte(action); buffer.writeByte(steps); }
    @Override public void fromBytes(ByteBuf buffer) { action = buffer.readUnsignedByte(); steps = buffer.readByte(); }

    public static final class Handler implements IMessageHandler<PacketTelekinesisControl, IMessage> {
        @Override public IMessage onMessage(PacketTelekinesisControl message, MessageContext context) {
            if (context.side.isServer()) {
                EntityPlayerMP player = context.getServerHandler().player;
                player.getServerWorld().addScheduledTask(() -> TelekinesisManager.control(player, message.action, message.steps));
            }
            return null;
        }
    }
}
