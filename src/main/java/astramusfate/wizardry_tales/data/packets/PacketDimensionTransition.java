package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Arms the client-side portal loading screen before a chant dimension change.
 */
public class PacketDimensionTransition implements IMessage {
    private int sourceDimension;
    private int destinationDimension;
    private int portalEntityId;
    private long transitionId;
    private double destinationX;
    private double destinationY;
    private double destinationZ;
    private float destinationYaw;
    private float destinationPitch;

    public PacketDimensionTransition() { }

    public PacketDimensionTransition(int sourceDimension, int destinationDimension, int portalEntityId,
                                     long transitionId, double destinationX, double destinationY,
                                     double destinationZ, float destinationYaw, float destinationPitch) {
        this.sourceDimension = sourceDimension;
        this.destinationDimension = destinationDimension;
        this.portalEntityId = portalEntityId;
        this.transitionId = transitionId;
        this.destinationX = destinationX;
        this.destinationY = destinationY;
        this.destinationZ = destinationZ;
        this.destinationYaw = destinationYaw;
        this.destinationPitch = destinationPitch;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(sourceDimension);
        buffer.writeInt(destinationDimension);
        buffer.writeInt(portalEntityId);
        buffer.writeLong(transitionId);
        buffer.writeDouble(destinationX);
        buffer.writeDouble(destinationY);
        buffer.writeDouble(destinationZ);
        buffer.writeFloat(destinationYaw);
        buffer.writeFloat(destinationPitch);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        sourceDimension = buffer.readInt();
        destinationDimension = buffer.readInt();
        portalEntityId = buffer.readInt();
        transitionId = buffer.readLong();
        destinationX = buffer.readDouble();
        destinationY = buffer.readDouble();
        destinationZ = buffer.readDouble();
        destinationYaw = buffer.readFloat();
        destinationPitch = buffer.readFloat();
    }

    public static class Handler implements IMessageHandler<PacketDimensionTransition, IMessage> {
        @Override
        public IMessage onMessage(PacketDimensionTransition message, MessageContext context) {
            if (context.side.isClient()) {
                WizardryTales.proxy.handleDimensionTransition(context.netHandler, message.sourceDimension,
                        message.destinationDimension, message.portalEntityId, message.transitionId,
                        message.destinationX, message.destinationY, message.destinationZ,
                        message.destinationYaw, message.destinationPitch);
            }
            return null;
        }
    }
}
