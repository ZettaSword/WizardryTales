package astramusfate.wizardry_tales.data.packets;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import astramusfate.wizardry_tales.WizardryTales;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

import java.util.UUID;

/**
 * Updates a client's player profile after the server changes a disguise.
 */
public class PacketDisguise implements IMessage {
    private int entityId;
    private String uuid;
    private String name;
    private String textureValue;
    private String textureSignature;

    public PacketDisguise() {
    }

    public PacketDisguise(int entityId, UUID uuid, String name, Property texture) {
        this.entityId = entityId;
        this.uuid = uuid.toString();
        this.name = name;
        this.textureValue = texture == null ? "" : texture.getValue();
        this.textureSignature = texture == null || !texture.hasSignature() ? "" : texture.getSignature();
    }

    public int getEntityId() { return entityId; }
    public String getUuid() { return uuid; }
    public String getName() { return name; }
    public String getTextureValue() { return textureValue; }
    public String getTextureSignature() { return textureSignature; }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(entityId);
        ByteBufUtils.writeUTF8String(buf, uuid);
        ByteBufUtils.writeUTF8String(buf, name);
        ByteBufUtils.writeUTF8String(buf, textureValue);
        ByteBufUtils.writeUTF8String(buf, textureSignature);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        entityId = buf.readInt();
        uuid = ByteBufUtils.readUTF8String(buf);
        name = ByteBufUtils.readUTF8String(buf);
        textureValue = ByteBufUtils.readUTF8String(buf);
        textureSignature = ByteBufUtils.readUTF8String(buf);
    }

    public static class Handler implements IMessageHandler<PacketDisguise, IMessage> {
        @Override
        public IMessage onMessage(PacketDisguise message, MessageContext context) {
            if (context.side.isClient()) WizardryTales.proxy.handleDisguise(message);
            return null;
        }
    }
}
