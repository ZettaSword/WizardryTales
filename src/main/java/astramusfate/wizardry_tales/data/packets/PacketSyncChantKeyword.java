package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public final class PacketSyncChantKeyword implements IMessage {
    private String keyword = "mana";

    public PacketSyncChantKeyword() {}
    public PacketSyncChantKeyword(String keyword) { this.keyword = keyword; }
    public String getKeyword() { return keyword; }

    @Override public void toBytes(ByteBuf buffer) { ByteBufUtils.writeUTF8String(buffer, keyword); }
    @Override public void fromBytes(ByteBuf buffer) { keyword = ByteBufUtils.readUTF8String(buffer); }

    public static final class Handler implements IMessageHandler<PacketSyncChantKeyword, IMessage> {
        @Override
        public IMessage onMessage(PacketSyncChantKeyword message, MessageContext context) {
            WizardryTales.proxy.handleChantKeyword(message);
            return null;
        }
    }
}
