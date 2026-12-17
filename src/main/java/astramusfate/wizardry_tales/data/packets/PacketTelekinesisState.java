package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Updates only the local caster's HUD/control state. */
public final class PacketTelekinesisState implements IMessage {
    private boolean active;
    private int remainingTicks;
    private double distance;
    private int targetEntityId = -1;
    private boolean blockTarget;
    private double targetX, targetY, targetZ;
    public PacketTelekinesisState() { }
    public PacketTelekinesisState(boolean active, int remainingTicks, double distance) {
        this.active = active; this.remainingTicks = Math.max(0, remainingTicks); this.distance = Math.max(0.0D, distance);
    }
    public PacketTelekinesisState(boolean active, int remainingTicks, double distance, int targetEntityId,
                                  boolean blockTarget, double targetX, double targetY, double targetZ) {
        this.active = active;
        this.remainingTicks = Math.max(0, remainingTicks);
        this.distance = Math.max(0.0D, distance);
        this.targetEntityId = targetEntityId;
        this.blockTarget = blockTarget;
        this.targetX = targetX;
        this.targetY = targetY;
        this.targetZ = targetZ;
    }
    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeBoolean(active); buffer.writeInt(remainingTicks); buffer.writeDouble(distance);
        buffer.writeInt(targetEntityId); buffer.writeBoolean(blockTarget);
        buffer.writeDouble(targetX); buffer.writeDouble(targetY); buffer.writeDouble(targetZ);
    }
    @Override public void fromBytes(ByteBuf buffer) {
        active = buffer.readBoolean(); remainingTicks = Math.max(0, buffer.readInt()); distance = Math.max(0.0D, buffer.readDouble());
        targetEntityId = buffer.readInt(); blockTarget = buffer.readBoolean();
        targetX = buffer.readDouble(); targetY = buffer.readDouble(); targetZ = buffer.readDouble();
    }
    public static final class Handler implements IMessageHandler<PacketTelekinesisState, IMessage> {
        @Override public IMessage onMessage(PacketTelekinesisState message, MessageContext context) {
            if (context.side.isClient()) WizardryTales.proxy.handleTelekinesisState(message.active, message.remainingTicks,
                    message.distance, message.targetEntityId, message.blockTarget,
                    message.targetX, message.targetY, message.targetZ);
            return null;
        }
    }
}
