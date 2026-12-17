package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public final class PacketSyncMagicLoad implements IMessage {
    private float strain;
    private float maxStrain;
    private int stage;

    public PacketSyncMagicLoad() {}

    public PacketSyncMagicLoad(float strain, float maxStrain, int stage) {
        this.strain = strain;
        this.maxStrain = maxStrain;
        this.stage = stage;
    }

    public float getStrain() { return strain; }
    public float getMaxStrain() { return maxStrain; }
    public int getStage() { return stage; }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeFloat(strain);
        buffer.writeFloat(maxStrain);
        buffer.writeInt(stage);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        strain = buffer.readFloat();
        maxStrain = buffer.readFloat();
        stage = buffer.readInt();
    }

    public static final class Handler implements IMessageHandler<PacketSyncMagicLoad, IMessage> {
        @Override
        public IMessage onMessage(PacketSyncMagicLoad message, MessageContext context) {
            WizardryTales.proxy.handleMagicLoad(message);
            return null;
        }
    }
}
