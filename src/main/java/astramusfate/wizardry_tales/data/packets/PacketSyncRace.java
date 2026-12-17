package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.api.wizardry.RacialData;
import net.minecraft.entity.player.EntityPlayer;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketSyncRace implements IMessage {
    public String race;
    public int entityId = -1;
    public int flags;
    public int phaseTicks;

    public PacketSyncRace() {
    }

    public PacketSyncRace(String race) {
        this.race = race;
    }

    public PacketSyncRace(EntityPlayer player, String race) {
        this.race = race;
        this.entityId = player == null ? -1 : player.getEntityId();
        this.flags = RacialData.syncFlags(player);
        this.phaseTicks = RacialData.getInt(player, "PhaseTicks");
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, this.race);
        buf.writeInt(entityId);
        buf.writeInt(flags);
        buf.writeInt(phaseTicks);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.race = ByteBufUtils.readUTF8String(buf);
        this.entityId = buf.readInt();
        this.flags = buf.readInt();
        this.phaseTicks = buf.readInt();
    }

    public static class PacketHandler implements IMessageHandler<PacketSyncRace, IMessage> {

        @Override
        public IMessage onMessage(PacketSyncRace message, MessageContext ctx) {
            if (ctx.side.isClient()) {
                Minecraft.getMinecraft().addScheduledTask(() -> WizardryTales.proxy.handleSyncRace(message));
            }

            return null;
        }
    }


}
