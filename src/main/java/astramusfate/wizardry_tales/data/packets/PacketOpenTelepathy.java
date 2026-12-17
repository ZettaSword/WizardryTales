package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.chanting.telepathy.TelepathySnapshot;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Sanitized, bounded Telepathy data sent only to the caster who requested it. */
public final class PacketOpenTelepathy implements IMessage {
    private static final int MAX_SECTIONS = 16;
    private static final int MAX_LINES = 64;
    private static final int MAX_TOTAL_LINES = 512;
    private static final int MAX_TEXT = 512;
    private String title = "Telepathy";
    private String registryId = "";
    private Map<String, List<String>> sections = new LinkedHashMap<>();
    private Map<String, List<TelepathySnapshot.InventorySlot>> inventories = new LinkedHashMap<>();

    public PacketOpenTelepathy() { }

    public PacketOpenTelepathy(TelepathySnapshot snapshot) {
        if (snapshot == null) return;
        title = trim(snapshot.title);
        registryId = trim(snapshot.registryId);
        int sectionCount = 0;
        int totalLines = 0;
        for (Map.Entry<String, List<String>> entry : snapshot.sections.entrySet()) {
            if (sectionCount++ >= MAX_SECTIONS) break;
            List<String> lines = new ArrayList<>();
            for (String line : entry.getValue()) {
                if (lines.size() >= MAX_LINES || totalLines >= MAX_TOTAL_LINES) break;
                lines.add(trim(line));
                totalLines++;
            }
            sections.put(trim(entry.getKey()), lines);
        }
        int inventoryCount = 0;
        for (Map.Entry<String, List<TelepathySnapshot.InventorySlot>> entry : snapshot.inventories.entrySet()) {
            if (inventoryCount++ >= 4) break;
            List<TelepathySnapshot.InventorySlot> slots = new ArrayList<>();
            for (TelepathySnapshot.InventorySlot slot : entry.getValue()) {
                if (slots.size() >= 54) break;
                slots.add(slot);
            }
            inventories.put(trim(entry.getKey()), slots);
        }
    }

    public String getTitle() { return title; }
    public String getRegistryId() { return registryId; }
    public Map<String, List<String>> getSections() { return sections; }
    public Map<String, List<TelepathySnapshot.InventorySlot>> getInventories() { return inventories; }

    private static String trim(String value) {
        if (value == null) return "";
        return value.length() <= MAX_TEXT ? value : value.substring(0, MAX_TEXT);
    }

    @Override public void toBytes(ByteBuf buffer) {
        ByteBufUtils.writeUTF8String(buffer, title);
        ByteBufUtils.writeUTF8String(buffer, registryId);
        buffer.writeByte(Math.min(MAX_SECTIONS, sections.size()));
        int count = 0;
        for (Map.Entry<String, List<String>> entry : sections.entrySet()) {
            if (count++ >= MAX_SECTIONS) break;
            ByteBufUtils.writeUTF8String(buffer, trim(entry.getKey()));
            int lines = Math.min(MAX_LINES, entry.getValue().size());
            buffer.writeShort(lines);
            for (int i = 0; i < lines; i++) ByteBufUtils.writeUTF8String(buffer, trim(entry.getValue().get(i)));
        }
        buffer.writeByte(Math.min(4, inventories.size()));
        count = 0;
        for (Map.Entry<String, List<TelepathySnapshot.InventorySlot>> entry : inventories.entrySet()) {
            if (count++ >= 4) break;
            ByteBufUtils.writeUTF8String(buffer, trim(entry.getKey()));
            int slots = Math.min(54, entry.getValue().size());
            buffer.writeByte(slots);
            for (int i = 0; i < slots; i++) {
                TelepathySnapshot.InventorySlot slot = entry.getValue().get(i);
                buffer.writeByte(Math.max(0, Math.min(53, slot.index)));
                ByteBufUtils.writeUTF8String(buffer, trim(slot.itemId));
                buffer.writeInt(slot.metadata);
                buffer.writeInt(slot.count);
                buffer.writeInt(slot.damage);
                ByteBufUtils.writeUTF8String(buffer, trim(slot.displayName));
                int enchantments = Math.min(16, slot.enchantments.size());
                buffer.writeByte(enchantments);
                for (int e = 0; e < enchantments; e++) {
                    TelepathySnapshot.EnchantmentInfo enchantment = slot.enchantments.get(e);
                    ByteBufUtils.writeUTF8String(buffer, trim(enchantment.id));
                    buffer.writeByte(Math.max(0, Math.min(255, enchantment.level)));
                }
            }
        }
    }

    @Override public void fromBytes(ByteBuf buffer) {
        title = trim(ByteBufUtils.readUTF8String(buffer));
        registryId = trim(ByteBufUtils.readUTF8String(buffer));
        int sectionCount = Math.min(MAX_SECTIONS, buffer.readUnsignedByte());
        sections = new LinkedHashMap<>();
        int totalLines = 0;
        for (int s = 0; s < sectionCount; s++) {
            String name = trim(ByteBufUtils.readUTF8String(buffer));
            int lineCount = Math.min(MAX_LINES, buffer.readUnsignedShort());
            List<String> lines = new ArrayList<>(Math.min(lineCount, MAX_TOTAL_LINES - totalLines));
            for (int i = 0; i < lineCount; i++) {
                String line = trim(ByteBufUtils.readUTF8String(buffer));
                if (totalLines < MAX_TOTAL_LINES) { lines.add(line); totalLines++; }
            }
            sections.put(name, lines);
        }
        int inventoryCount = Math.min(4, buffer.readUnsignedByte());
        inventories = new LinkedHashMap<>();
        for (int inv = 0; inv < inventoryCount; inv++) {
            String name = trim(ByteBufUtils.readUTF8String(buffer));
            int slotCount = Math.min(54, buffer.readUnsignedByte());
            List<TelepathySnapshot.InventorySlot> slots = new ArrayList<>(slotCount);
            for (int i = 0; i < slotCount; i++) {
                int index = Math.min(53, buffer.readUnsignedByte());
                String itemId = trim(ByteBufUtils.readUTF8String(buffer));
                int metadata = buffer.readInt();
                int count = buffer.readInt();
                int damage = buffer.readInt();
                String displayName = trim(ByteBufUtils.readUTF8String(buffer));
                int enchantmentCount = Math.min(16, buffer.readUnsignedByte());
                List<TelepathySnapshot.EnchantmentInfo> enchantments = new ArrayList<>(enchantmentCount);
                for (int e = 0; e < enchantmentCount; e++) {
                    String enchantmentId = trim(ByteBufUtils.readUTF8String(buffer));
                    int level = buffer.readUnsignedByte();
                    enchantments.add(new TelepathySnapshot.EnchantmentInfo(enchantmentId, level));
                }
                slots.add(new TelepathySnapshot.InventorySlot(index, itemId, metadata,
                        Math.max(0, Math.min(64, count)), Math.max(0, damage), displayName, enchantments));
            }
            inventories.put(name, slots);
        }
    }

    public static final class Handler implements IMessageHandler<PacketOpenTelepathy, IMessage> {
        @Override public IMessage onMessage(PacketOpenTelepathy message, MessageContext context) {
            if (context.side.isClient()) WizardryTales.proxy.handleTelepathy(message);
            return null;
        }
    }
}
