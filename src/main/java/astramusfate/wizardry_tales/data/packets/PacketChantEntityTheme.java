package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Syncs whether a chant-applied entity effect uses the Second Voice color theme. */
public class PacketChantEntityTheme implements IMessage {
    private int entityId;
    private int dimension;
    private int durationTicks;
    private boolean secondVoiceTheme;

    public PacketChantEntityTheme() {}

    public PacketChantEntityTheme(int entityId, int dimension, int durationTicks, boolean secondVoiceTheme) {
        this.entityId = entityId;
        this.dimension = dimension;
        this.durationTicks = Math.max(1, durationTicks);
        this.secondVoiceTheme = secondVoiceTheme;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(entityId);
        buffer.writeInt(dimension);
        buffer.writeInt(durationTicks);
        buffer.writeBoolean(secondVoiceTheme);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        entityId = buffer.readInt();
        dimension = buffer.readInt();
        durationTicks = Math.max(1, buffer.readInt());
        secondVoiceTheme = buffer.readBoolean();
    }

    public static class Handler implements IMessageHandler<PacketChantEntityTheme, IMessage> {
        @Override
        public IMessage onMessage(PacketChantEntityTheme message, MessageContext context) {
            if (context.side.isClient()) {
                WizardryTales.proxy.handleChantEntityTheme(message.entityId, message.dimension,
                        message.durationTicks, message.secondVoiceTheme);
            }
            return null;
        }
    }
}
