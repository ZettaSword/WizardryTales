package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.events.RacialMechanics;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Requests the currently active race's ability. No client-supplied race or target is trusted. */
public final class PacketRacialAbility implements IMessage {
    @Override public void toBytes(ByteBuf buffer) {}
    @Override public void fromBytes(ByteBuf buffer) {}

    public static final class Handler implements IMessageHandler<PacketRacialAbility, IMessage> {
        @Override
        public IMessage onMessage(PacketRacialAbility message, MessageContext context) {
            final EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> RacialMechanics.useAbility(player));
            return null;
        }
    }
}
