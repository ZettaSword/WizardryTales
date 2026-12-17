package astramusfate.wizardry_tales.chanting.telepathy;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Small, sanitized snapshot sent to the client for the Telepathy screen. */
public final class TelepathySnapshot {
    private static final int MAX_SECTIONS = 16;
    private static final int MAX_LINES_PER_SECTION = 64;
    private static final int MAX_TOTAL_LINES = 512;
    private static final int MAX_LINE_LENGTH = 512;
    private static final int MAX_INVENTORY_SLOTS = 54;
    public final String title;
    public final String registryId;
    public final Map<String, List<String>> sections = new LinkedHashMap<>();
    /** Bounded item display data; deliberately excludes arbitrary ItemStack NBT. */
    public final Map<String, List<InventorySlot>> inventories = new LinkedHashMap<>();
    private int lineCount;

    public TelepathySnapshot(String title, String registryId) {
        this.title = safe(title, 128);
        this.registryId = safe(registryId, 256);
    }

    public void add(String section, String line) {
        if (section == null || line == null || line.isEmpty()) return;
        String safeSection = safe(section, 64);
        List<String> lines = sections.get(safeSection);
        if (lines == null) {
            if (sections.size() >= MAX_SECTIONS) return;
            lines = new ArrayList<>();
            sections.put(safeSection, lines);
        }
        if (lines.size() < MAX_LINES_PER_SECTION && lineCount < MAX_TOTAL_LINES) {
            lines.add(safe(line, MAX_LINE_LENGTH));
            lineCount++;
        }
    }

    public void addInventory(String section, net.minecraft.inventory.IInventory inventory) {
        if (section == null || inventory == null) return;
        List<InventorySlot> slots = new ArrayList<>();
        int count = Math.min(MAX_INVENTORY_SLOTS, inventory.getSizeInventory());
        for (int i = 0; i < count; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack == null || stack.isEmpty()) {
                slots.add(new InventorySlot(i, "", 0, 0, 0, ""));
                continue;
            }
            ResourceLocation id = Item.REGISTRY.getNameForObject(stack.getItem());
            String registryId = id == null ? "" : id.toString();
            String displayName = safe(stack.getDisplayName(), 128);
            List<EnchantmentInfo> enchantments = new ArrayList<>();
            for (Map.Entry<Enchantment, Integer> entry : EnchantmentHelper.getEnchantments(stack).entrySet()) {
                if (enchantments.size() >= 16) break;
                ResourceLocation enchantmentId = Enchantment.REGISTRY.getNameForObject(entry.getKey());
                if (enchantmentId != null) enchantments.add(new EnchantmentInfo(enchantmentId.toString(), entry.getValue()));
            }
            slots.add(new InventorySlot(i, registryId, stack.getMetadata(), stack.getCount(),
                    stack.isItemStackDamageable() ? stack.getItemDamage() : 0, displayName, enchantments));
        }
        inventories.put(safe(section, 64), slots);
    }

    public static final class InventorySlot {
        public final int index;
        public final String itemId;
        public final int metadata;
        public final int count;
        public final int damage;
        public final String displayName;
        public final List<EnchantmentInfo> enchantments;

        public InventorySlot(int index, String itemId, int metadata, int count, int damage, String displayName) {
            this(index, itemId, metadata, count, damage, displayName, new ArrayList<EnchantmentInfo>());
        }

        public InventorySlot(int index, String itemId, int metadata, int count, int damage, String displayName,
                             List<EnchantmentInfo> enchantments) {
            this.index = index;
            this.itemId = safe(itemId, 256);
            this.metadata = metadata;
            this.count = count;
            this.damage = damage;
            this.displayName = safe(displayName, 128);
            this.enchantments = new ArrayList<>();
            if (enchantments != null) {
                for (EnchantmentInfo enchantment : enchantments) {
                    if (this.enchantments.size() >= 16) break;
                    this.enchantments.add(enchantment);
                }
            }
        }
    }

    public static final class EnchantmentInfo {
        public final String id;
        public final int level;

        public EnchantmentInfo(String id, int level) {
            this.id = safe(id, 256);
            this.level = Math.max(0, Math.min(255, level));
        }
    }

    public static String safe(String value) { return safe(value, MAX_LINE_LENGTH); }

    /** Converts registry names into readable labels for the information screen. */
    public static String readableIdentifier(String value) {
        if (value == null || value.isEmpty()) return "Unknown";
        int colon = value.indexOf(':');
        String domain = colon >= 0 ? value.substring(0, colon) : "";
        String path = colon >= 0 ? value.substring(colon + 1) : value;
        String name = humanize(path);
        return domain.isEmpty() || "minecraft".equalsIgnoreCase(domain)
                ? name : name + " (" + readableModName(domain) + ")";
    }

    public static String readableModName(String id) {
        if (id == null || id.isEmpty()) return "Unknown";
        if ("minecraft".equalsIgnoreCase(id) || "generic".equalsIgnoreCase(id)) return "Minecraft";
        if ("wizardry_tales".equalsIgnoreCase(id)) return "Wizardry Tales";
        if ("ebwizardry".equalsIgnoreCase(id)) return "Electroblob's Wizardry";
        if ("potioncore".equalsIgnoreCase(id)) return "Potion Core";
        if ("artemislib".equalsIgnoreCase(id)) return "ArtemisLib";
        if ("geckolib3".equalsIgnoreCase(id)) return "GeckoLib";
        return humanize(id);
    }

    public static String readableClassName(String value) {
        if (value == null || value.isEmpty()) return "Unknown type";
        int dot = value.lastIndexOf('.');
        String name = dot >= 0 ? value.substring(dot + 1) : value;
        if (name.startsWith("Entity")) name = name.substring(6);
        else if (name.startsWith("TileEntity")) name = name.substring(10);
        return humanize(name);
    }

    public static String readableAttributeName(String value) {
        if (value == null || value.isEmpty()) return "Unknown attribute";
        int dot = value.lastIndexOf('.');
        String domain = dot >= 0 ? value.substring(0, dot) : "";
        String key = dot >= 0 ? value.substring(dot + 1) : value;
        String name;
        if ("maxHealth".equalsIgnoreCase(key)) name = "Maximum Health";
        else if ("movementSpeed".equalsIgnoreCase(key)) name = "Movement Speed";
        else if ("attackDamage".equalsIgnoreCase(key)) name = "Attack Damage";
        else if ("attackSpeed".equalsIgnoreCase(key)) name = "Attack Speed";
        else if ("armorToughness".equalsIgnoreCase(key)) name = "Armor Toughness";
        else if ("knockbackResistance".equalsIgnoreCase(key)) name = "Knockback Resistance";
        else if ("followRange".equalsIgnoreCase(key)) name = "Follow Range";
        else name = humanize(key);
        if (domain.isEmpty() || "generic".equalsIgnoreCase(domain)) return name;
        return name + " (" + readableModName(domain) + ")";
    }

    private static String humanize(String value) {
        if (value == null || value.isEmpty()) return "Unknown";
        String words = value.replaceAll("([a-z0-9])([A-Z])", "$1 $2")
                .replaceAll("([A-Z])([A-Z][a-z])", "$1 $2")
                .replace('.', ' ').replace('_', ' ').replace('-', ' ');
        StringBuilder result = new StringBuilder(words.length());
        boolean capitalize = true;
        for (int i = 0; i < words.length(); i++) {
            char c = words.charAt(i);
            if (Character.isWhitespace(c)) {
                result.append(c);
                capitalize = true;
            } else {
                result.append(capitalize ? Character.toUpperCase(c) : c);
                capitalize = false;
            }
        }
        return result.toString().trim();
    }

    private static String safe(String value, int maxLength) {
        if (value == null) return "Unavailable";
        String cleaned = value.replace('\n', ' ').replace('\r', ' ').replace('\u00a7', ' ');
        return cleaned.length() <= maxLength ? cleaned : cleaned.substring(0, maxLength - 3) + "...";
    }
}
