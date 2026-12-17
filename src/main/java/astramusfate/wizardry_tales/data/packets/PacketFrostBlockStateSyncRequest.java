package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.chanting.FrostCoatingManager;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.Tales;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.Map;
import java.util.WeakHashMap;

/** Requests an authoritative block-state correction after frost sync finds a client/server mismatch. */
public final class PacketFrostBlockStateSyncRequest implements IMessage {
    private static final Map<EntityPlayerMP, RequestBudget> REQUEST_BUDGETS = new WeakHashMap<>();
    private static final int MAX_REQUESTS_PER_TICK = 64;
    private int dimension;
    private long position;
    private String expectedBlockId = "";

    public PacketFrostBlockStateSyncRequest() { }

    public PacketFrostBlockStateSyncRequest(int dimension, BlockPos position, String expectedBlockId) {
        this.dimension = dimension;
        this.position = position == null ? 0L : position.toLong();
        this.expectedBlockId = expectedBlockId == null ? "" : expectedBlockId;
    }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeInt(dimension);
        buffer.writeLong(position);
        ByteBufUtils.writeUTF8String(buffer, expectedBlockId);
    }

    @Override public void fromBytes(ByteBuf buffer) {
        dimension = buffer.readInt();
        position = buffer.readLong();
        expectedBlockId = ByteBufUtils.readUTF8String(buffer);
    }

    public static final class Handler implements IMessageHandler<PacketFrostBlockStateSyncRequest, IMessage> {
        @Override public IMessage onMessage(PacketFrostBlockStateSyncRequest message, MessageContext context) {
            if (!context.side.isServer()) return null;
            final EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (player.isDead || !(player.world instanceof WorldServer)
                        || player.world.provider.getDimension() != message.dimension) return;
                WorldServer world = (WorldServer) player.world;
                BlockPos pos = BlockPos.fromLong(message.position);
                double syncDistance = Math.max(16.0D, Tales.chanting.frostRenderingDistance + 16.0D);
                if (player.getDistanceSq(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D)
                        > syncDistance * syncDistance || !world.isBlockLoaded(pos)
                        || !FrostCoatingManager.isPlayerWatchingChunk(player, pos.getX() >> 4, pos.getZ() >> 4)) return;
                if (!allowRequest(player, world.getTotalWorldTime())) return;
                // The client can finish receiving a frost removal after its coating
                // record has expired. Accept a correction only when the current
                // server block still matches the expected ID carried by that record.
                net.minecraft.util.ResourceLocation actualId = world.getBlockState(pos).getBlock().getRegistryName();
                if (message.expectedBlockId.isEmpty() || actualId == null
                        || !message.expectedBlockId.equals(actualId.toString())) return;
                IBlockState authoritative = world.getBlockState(pos);
                PacketMagic.net.sendTo(new PacketFrostBlockStateSync(message.dimension, pos, authoritative), player);
            });
            return null;
        }
    }

    private static boolean allowRequest(EntityPlayerMP player, long tick) {
        RequestBudget budget = REQUEST_BUDGETS.computeIfAbsent(player, ignored -> new RequestBudget());
        if (budget.tick != tick) {
            budget.tick = tick;
            budget.count = 0;
        }
        return budget.count++ < MAX_REQUESTS_PER_TICK;
    }

    private static final class RequestBudget {
        long tick = Long.MIN_VALUE;
        int count;
    }
}
