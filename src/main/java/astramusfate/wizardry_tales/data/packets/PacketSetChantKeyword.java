package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.chanting.ChantKeyword;
import astramusfate.wizardry_tales.data.PacketMagic;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public final class PacketSetChantKeyword implements IMessage {
    private String keyword = "";

    public PacketSetChantKeyword() {}
    public PacketSetChantKeyword(String keyword) { this.keyword = keyword; }

    @Override public void toBytes(ByteBuf buffer) { ByteBufUtils.writeUTF8String(buffer, keyword); }
    @Override public void fromBytes(ByteBuf buffer) { keyword = ByteBufUtils.readUTF8String(buffer); }

    public static final class Handler implements IMessageHandler<PacketSetChantKeyword, IMessage> {
        @Override
        public IMessage onMessage(PacketSetChantKeyword message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                String keyword = ChantKeyword.normalize(message.keyword);
                if (keyword == null) return;
                ChantKeyword.set(player, keyword);
                PacketMagic.net.sendTo(new PacketSyncChantKeyword(keyword), player);
            });
            return null;
        }
    }
}
