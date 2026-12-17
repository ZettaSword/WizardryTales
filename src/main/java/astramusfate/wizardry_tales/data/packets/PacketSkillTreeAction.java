package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.chanting.ChantSkillTree;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Client requests to buy a skill rank or reset a build; all rules run on the server. */
public final class PacketSkillTreeAction implements IMessage {
    private static final int BUY_NODE = 0;
    private static final int RESET = 1;
    private int action;
    private String nodeId = "";

    public PacketSkillTreeAction() {}

    public PacketSkillTreeAction(String nodeId) {
        this.action = BUY_NODE;
        this.nodeId = nodeId == null ? "" : nodeId;
    }

    private PacketSkillTreeAction(int action) { this.action = action; }

    public static PacketSkillTreeAction reset() { return new PacketSkillTreeAction(RESET); }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeByte(action);
        ByteBufUtils.writeUTF8String(buffer, nodeId);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        action = buffer.readByte();
        nodeId = ByteBufUtils.readUTF8String(buffer);
    }

    public static final class Handler implements IMessageHandler<PacketSkillTreeAction, IMessage> {
        @Override
        public IMessage onMessage(PacketSkillTreeAction message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (message.action == BUY_NODE) {
                    if (!ChantSkillTree.purchase(player, message.nodeId)) {
                        player.sendMessage(new TextComponentString("That skill rank is unavailable. Check its prerequisites and your available skill points."));
                        ChantSkillTree.sync(player);
                    }
                } else if (message.action == RESET) {
                    if (!ChantSkillTree.reset(player)) {
                        player.sendMessage(new TextComponentString("Your skill tree could not be reset. Check the reset setting and required XP levels."));
                        ChantSkillTree.sync(player);
                    }
                }
            });
            return null;
        }
    }
}
