package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public final class PacketTransform implements IMessage {
    private int entityId;
    private String mobId;
    private int duration;
    private float originalWidth;
    private float originalHeight;
    private float originalEyeHeight;

    public PacketTransform() {}

    public PacketTransform(int entityId, String mobId, int duration, float originalWidth, float originalHeight) {
        this(entityId, mobId, duration, originalWidth, originalHeight, -1.0F);
    }

    public PacketTransform(int entityId, String mobId, int duration, float originalWidth, float originalHeight,
                           float originalEyeHeight) {
        this.entityId = entityId;
        this.mobId = mobId;
        this.duration = duration;
        this.originalWidth = originalWidth;
        this.originalHeight = originalHeight;
        this.originalEyeHeight = originalEyeHeight;
    }

    public int getEntityId() { return entityId; }
    public String getMobId() { return mobId; }
    public int getDuration() { return duration; }
    public float getOriginalWidth() { return originalWidth; }
    public float getOriginalHeight() { return originalHeight; }
    public float getOriginalEyeHeight() { return originalEyeHeight; }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(entityId);
        ByteBufUtils.writeUTF8String(buffer, mobId);
        buffer.writeInt(duration);
        buffer.writeFloat(originalWidth);
        buffer.writeFloat(originalHeight);
        buffer.writeFloat(originalEyeHeight);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        entityId = buffer.readInt();
        mobId = ByteBufUtils.readUTF8String(buffer);
        duration = buffer.readInt();
        originalWidth = buffer.readFloat();
        originalHeight = buffer.readFloat();
        originalEyeHeight = buffer.readFloat();
    }

    public static final class Handler implements IMessageHandler<PacketTransform, IMessage> {
        @Override
        public IMessage onMessage(PacketTransform message, MessageContext context) {
            WizardryTales.proxy.handleTransform(message);
            return null;
        }
    }
}
