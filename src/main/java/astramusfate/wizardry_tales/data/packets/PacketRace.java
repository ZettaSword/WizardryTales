package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.cap.ISoul;
import astramusfate.wizardry_tales.data.cap.SoulProvider;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketRace implements IMessage {
    public String race;

    public PacketRace() {
    }

    public PacketRace(String race) {
        this.race = race;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, this.race);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.race = ByteBufUtils.readUTF8String(buf);
    }

    public static class PacketHandler implements IMessageHandler<PacketRace, IMessage> {

        @Override
        public IMessage onMessage(PacketRace message, MessageContext ctx) {
            if (ctx.side.isClient()) {
                Minecraft.getMinecraft().addScheduledTask(() -> WizardryTales.proxy.handleSyncRace(new PacketSyncRace(message.race)));
            }

            return null;
        }
    }


}
