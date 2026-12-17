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
 * Synchronizes disguise presentation. Cosmetic Chanting disguises leave the authenticated profile unchanged;
 * legacy racial disguises use the original profile-update behavior.
 */
public class PacketDisguise implements IMessage {
    private int entityId;
    private String uuid;
    private String name;
    private String textureValue;
    private String textureSignature;
    private boolean presentationOnly;
    private boolean presentationActive;

    public PacketDisguise() {
    }

    public PacketDisguise(int entityId, UUID uuid, String name, Property texture) {
        this(entityId, uuid, name, texture, false, false);
    }

    /**
     * Creates a disguise update that changes only the displayed name and rendered skin.
     * The supplied UUID remains the player's real, authenticated UUID.
     */
    public PacketDisguise(int entityId, UUID uuid, String name, Property texture,
                          boolean presentationOnly, boolean presentationActive) {
        this.entityId = entityId;
        this.uuid = uuid.toString();
        this.name = name;
        this.textureValue = texture == null ? "" : texture.getValue();
        this.textureSignature = texture == null || !texture.hasSignature() ? "" : texture.getSignature();
        this.presentationOnly = presentationOnly;
        this.presentationActive = presentationActive;
    }

    public int getEntityId() { return entityId; }
    public String getUuid() { return uuid; }
    public String getName() { return name; }
    public String getTextureValue() { return textureValue; }
    public String getTextureSignature() { return textureSignature; }
    public boolean isPresentationOnly() { return presentationOnly; }
    public boolean isPresentationActive() { return presentationActive; }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(entityId);
        ByteBufUtils.writeUTF8String(buf, uuid);
        ByteBufUtils.writeUTF8String(buf, name);
        ByteBufUtils.writeUTF8String(buf, textureValue);
        ByteBufUtils.writeUTF8String(buf, textureSignature);
        buf.writeBoolean(presentationOnly);
        buf.writeBoolean(presentationActive);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        entityId = buf.readInt();
        uuid = ByteBufUtils.readUTF8String(buf);
        name = ByteBufUtils.readUTF8String(buf);
        textureValue = ByteBufUtils.readUTF8String(buf);
        textureSignature = ByteBufUtils.readUTF8String(buf);
        presentationOnly = buf.readBoolean();
        presentationActive = buf.readBoolean();
    }

    public static class Handler implements IMessageHandler<PacketDisguise, IMessage> {
        @Override
        public IMessage onMessage(PacketDisguise message, MessageContext context) {
            if (context.side.isClient()) WizardryTales.proxy.handleDisguise(message);
            return null;
        }
    }
}
