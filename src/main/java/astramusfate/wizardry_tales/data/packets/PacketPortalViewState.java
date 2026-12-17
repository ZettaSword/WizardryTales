package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.entity.construct.EntityChantPortal;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.SPacketWorldBorder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/** Server-issued view lease. Only issued for a nearby, loaded portal.
 * It permits rendering only. The server independently checks the actual crossing. */
public final class PacketPortalViewState implements IMessage {
    public static final int MAX_COLUMNS = 169;
    public long lease;
    public int source, destination, portalId;
    public UUID portalUuid;
    public BlockPos exit;
    public boolean eligible;
    public long time, day;
    public float rain, thunder;
    public SPacketWorldBorder border;
    public long[] region;

    public PacketPortalViewState() { }

    PacketPortalViewState(EntityChantPortal portal, WorldServer target, long lease, boolean eligible,
                          List<ChunkPos> columns) {
        this.lease = lease;
        this.eligible = eligible;
        source = portal.world.provider.getDimension();
        destination = target.provider.getDimension();
        portalId = portal.getEntityId();
        portalUuid = portal.getUniqueID();
        exit = portal.getDestinationPosition();
        time = target.getTotalWorldTime();
        day = target.getWorldTime();
        if (!target.getGameRules().getBoolean("doDaylightCycle")) day = -Math.max(1L, day);
        rain = target.getRainStrength(1.0F);
        thunder = target.getThunderStrength(1.0F);
        // getThunderStrength includes the current rain factor.
        if (rain > 0) thunder /= rain;
        border = new SPacketWorldBorder(target.getWorldBorder(), SPacketWorldBorder.Action.INITIALIZE);
        region = new long[columns == null ? 0 : columns.size()];
        for (int i = 0; i < region.length; i++) {
            ChunkPos column = columns.get(i);
            region[i] = ChunkPos.asLong(column.x, column.z);
        }
    }

    @Override public void toBytes(ByteBuf buffer) {
        PacketBuffer out = new PacketBuffer(buffer);
        out.writeLong(lease);
        out.writeInt(source);
        out.writeInt(destination);
        out.writeInt(portalId);
        out.writeUniqueId(portalUuid);
        out.writeBlockPos(exit);
        out.writeBoolean(eligible);
        out.writeLong(time);
        out.writeLong(day);
        out.writeFloat(rain);
        out.writeFloat(thunder);
        out.writeByte(region.length);
        for (long column : region) out.writeLong(column);
        try {
            border.writePacketData(out);
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot write portal environment", failure);
        }
    }

    @Override public void fromBytes(ByteBuf buffer) {
        PacketBuffer in = new PacketBuffer(buffer);
        lease = in.readLong();
        source = in.readInt();
        destination = in.readInt();
        portalId = in.readInt();
        portalUuid = in.readUniqueId();
        exit = in.readBlockPos();
        eligible = in.readBoolean();
        time = in.readLong();
        day = in.readLong();
        rain = in.readFloat();
        thunder = in.readFloat();
        int count = in.readUnsignedByte();
        if (count > MAX_COLUMNS || lease <= 0 || !Float.isFinite(rain) || !Float.isFinite(thunder)
                || rain < 0 || rain > 1 || thunder < 0 || thunder > 1.001F) {
            throw new IllegalArgumentException("Invalid portal view header");
        }
        region = new long[count];
        for (int i = 0; i < count; i++) region[i] = in.readLong();
        border = new SPacketWorldBorder();
        try {
            border.readPacketData(in);
        } catch (IOException failure) {
            throw new IllegalArgumentException("Invalid portal environment", failure);
        }
    }

    public static final class Handler implements IMessageHandler<PacketPortalViewState, IMessage> {
        @Override public IMessage onMessage(PacketPortalViewState message, MessageContext context) {
            if (context.side.isClient()) WizardryTales.proxy.handlePortalViewState(context.netHandler, message);
            return null;
        }
    }
}
