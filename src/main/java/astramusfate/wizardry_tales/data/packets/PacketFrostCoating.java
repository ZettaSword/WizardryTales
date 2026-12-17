package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.List;

/** Small chunk-scoped frost sync packet. Chunks are sent in bounded batches. */
public final class PacketFrostCoating implements IMessage {
    private static final int MAX_ENTRIES = 512;
    private int dimension;
    private int chunkX;
    private int chunkZ;
    private boolean replaceChunk;
    private List<Entry> entries = new ArrayList<>();

    public PacketFrostCoating() { }

    public PacketFrostCoating(int dimension, int chunkX, int chunkZ, boolean replaceChunk, List<Entry> entries) {
        this.dimension = dimension;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.replaceChunk = replaceChunk;
        this.entries = entries == null ? new ArrayList<Entry>() : new ArrayList<>(entries.subList(0, Math.min(MAX_ENTRIES, entries.size())));
    }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeInt(dimension);
        buffer.writeInt(chunkX);
        buffer.writeInt(chunkZ);
        buffer.writeBoolean(replaceChunk);
        buffer.writeShort(entries.size());
        for (Entry entry : entries) {
            buffer.writeLong(entry.position.toLong());
            buffer.writeBoolean(entry.removed);
            ByteBufUtils.writeUTF8String(buffer, entry.blockId);
            if (entry.removed) continue;
            buffer.writeFloat(entry.potency);
            buffer.writeLong(entry.appliedAt);
            buffer.writeLong(entry.expiresAt);
            buffer.writeFloat(entry.hardnessReduction);
            buffer.writeFloat(entry.visualIntensity);
            buffer.writeBoolean(entry.effects);
        }
    }

    @Override public void fromBytes(ByteBuf buffer) {
        dimension = buffer.readInt();
        chunkX = buffer.readInt();
        chunkZ = buffer.readInt();
        replaceChunk = buffer.readBoolean();
        int count = Math.min(MAX_ENTRIES, buffer.readUnsignedShort());
        entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            BlockPos pos = BlockPos.fromLong(buffer.readLong());
            boolean removed = buffer.readBoolean();
            if (removed) entries.add(Entry.removed(pos, ByteBufUtils.readUTF8String(buffer)));
            else entries.add(new Entry(pos, false, ByteBufUtils.readUTF8String(buffer), buffer.readFloat(),
                    buffer.readLong(), buffer.readLong(), buffer.readFloat(), buffer.readFloat(), buffer.readBoolean()));
        }
    }

    public int getDimension() { return dimension; }
    public int getChunkX() { return chunkX; }
    public int getChunkZ() { return chunkZ; }
    public boolean replacesChunk() { return replaceChunk; }
    public List<Entry> getEntries() { return entries; }

    public static final class Entry {
        public final BlockPos position;
        public final boolean removed;
        public final String blockId;
        public final float potency;
        public final long appliedAt;
        public final long expiresAt;
        public final float hardnessReduction;
        public final float visualIntensity;
        public final boolean effects;

        public Entry(BlockPos position, boolean removed, String blockId, float potency, long appliedAt,
                     long expiresAt, float hardnessReduction, float visualIntensity, boolean effects) {
            this.position = position;
            this.removed = removed;
            this.blockId = blockId == null ? "" : blockId;
            this.potency = potency;
            this.appliedAt = appliedAt;
            this.expiresAt = expiresAt;
            this.hardnessReduction = hardnessReduction;
            this.visualIntensity = visualIntensity;
            this.effects = effects;
        }

        public static Entry removed(BlockPos pos, String currentBlockId) {
            return new Entry(pos, true, currentBlockId, 0, 0, 0, 0, 0, false);
        }
    }

    public static final class Handler implements IMessageHandler<PacketFrostCoating, IMessage> {
        @Override public IMessage onMessage(PacketFrostCoating message, MessageContext context) {
            if (context.side.isClient()) WizardryTales.proxy.handleFrostCoating(message);
            return null;
        }
    }
}
