package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.SPacketChunkData;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Sends a remote-dimension chunk packet to the isolated client-side portal world. */
public final class PacketPortalViewChunkData implements IMessage {
    private int portalEntityId;
    private long lease;
    public long getLease() { return lease; }
    private int dimension;
    private SPacketChunkData chunkData;

    public PacketPortalViewChunkData() { }

    public PacketPortalViewChunkData(long lease, int portalEntityId, int dimension, SPacketChunkData chunkData) {
        this.lease = lease;
        this.portalEntityId = portalEntityId;
        this.dimension = dimension;
        this.chunkData = chunkData;
    }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeLong(lease);
        buffer.writeInt(portalEntityId);
        buffer.writeInt(dimension);
        try {
            chunkData.writePacketData(new PacketBuffer(buffer));
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Could not serialize portal destination chunk.", exception);
        }
    }

    @Override public void fromBytes(ByteBuf buffer) {
        lease = buffer.readLong();
        portalEntityId = buffer.readInt();
        dimension = buffer.readInt();
        chunkData = new SPacketChunkData();
        try {
            chunkData.readPacketData(new PacketBuffer(buffer));
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Could not deserialize portal destination chunk.", exception);
        }
    }

    public static final class Handler implements IMessageHandler<PacketPortalViewChunkData, IMessage> {
        @Override public IMessage onMessage(PacketPortalViewChunkData message, MessageContext context) {
            if (context.side.isClient()) {
                WizardryTales.proxy.handlePortalViewChunkData(context.netHandler, message.lease, message.portalEntityId,
                        message.dimension, message.chunkData);
            }
            return null;
        }
    }
}
