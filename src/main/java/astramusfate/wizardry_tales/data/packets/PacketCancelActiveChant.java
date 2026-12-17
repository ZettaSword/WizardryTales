package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.chanting.beam.ChantBeamManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Empty client request: the server only cancels a channel owned by the sender. */
public final class PacketCancelActiveChant implements IMessage {
    public PacketCancelActiveChant() { }
    @Override public void toBytes(ByteBuf buffer) { }
    @Override public void fromBytes(ByteBuf buffer) { }

    public static final class Handler implements IMessageHandler<PacketCancelActiveChant, IMessage> {
        @Override public IMessage onMessage(PacketCancelActiveChant message, MessageContext context) {
            if (!context.side.isServer()) return null;
            EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> ChantBeamManager.cancel(player));
            return null;
        }
    }
}
