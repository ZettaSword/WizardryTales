package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.chanting.FlyManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Syncs the client's selected Chanting color for server-created player effects. */
public final class PacketChantColor implements IMessage {
    private int color;

    public PacketChantColor() { }
    public PacketChantColor(int color) { this.color = color & 0xFFFFFF; }

    @Override public void toBytes(ByteBuf buffer) { buffer.writeMedium(color & 0xFFFFFF); }
    @Override public void fromBytes(ByteBuf buffer) { color = buffer.readUnsignedMedium() & 0xFFFFFF; }

    public static final class Handler implements IMessageHandler<PacketChantColor, IMessage> {
        @Override public IMessage onMessage(PacketChantColor message, MessageContext context) {
            if (context.side.isServer()) {
                EntityPlayerMP player = context.getServerHandler().player;
                player.getServerWorld().addScheduledTask(() ->
                        FlyManager.setChantColorPreference(player, message.color));
            }
            return null;
        }
    }
}
