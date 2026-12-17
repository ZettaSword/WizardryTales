package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketChangeBlockBiome implements IMessage {
    private BlockPos pos; // Position of the block
    private Vec3d origin; // Position of the player origin position
    private int biomeId;  // New biome ID

    public PacketChangeBlockBiome() {
    }

    public PacketChangeBlockBiome(BlockPos pos, int biomeId, Vec3d origin) {
        this.pos = pos;
        this.biomeId = biomeId;
        this.origin = origin;
    }

    public BlockPos getPos() {
        return pos;
    }

    public int getBiomeId() {
        return biomeId;
    }

    public Vec3d getOrigin() {
        return origin;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.pos = BlockPos.fromLong(buf.readLong());
        this.biomeId = buf.readInt();
        this.origin = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(this.pos.toLong());
        buf.writeInt(this.biomeId);
        buf.writeDouble(this.origin.x);
        buf.writeDouble(this.origin.y);
        buf.writeDouble(this.origin.z);
    }

    public static class PacketHandler implements IMessageHandler<PacketChangeBlockBiome, IMessage> {

        @Override
        public IMessage onMessage(PacketChangeBlockBiome message, MessageContext ctx) {
            if (ctx.side.isClient()) {
                WizardryTales.proxy.handleChangeBlockBiome(message.getPos(), message.getBiomeId(), message.getOrigin());
            }

            return null;
        }
    }


}
