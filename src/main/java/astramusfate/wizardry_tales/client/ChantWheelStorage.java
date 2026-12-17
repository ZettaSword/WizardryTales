package astramusfate.wizardry_tales.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSyntaxException;
import net.minecraft.client.Minecraft;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

/** Stores the local player's saved chant playlists in the Minecraft config directory. */
public final class ChantWheelStorage {
    public static final int PLAYLIST_COUNT = 10;
    public static final int SLOTS_PER_PLAYLIST = 10;
    public static final int MAX_CHANT_LENGTH = 256;
    public static final int MAX_EDIT_LENGTH = 320;

    private static final String[][] CHANTS = new String[PLAYLIST_COUNT][SLOTS_PER_PLAYLIST];
    private static final String[][] NAMES = new String[PLAYLIST_COUNT][SLOTS_PER_PLAYLIST];
    private static final String[][] ICONS = new String[PLAYLIST_COUNT][SLOTS_PER_PLAYLIST];
    private static int selectedPlaylist;
    private static boolean loaded;

    static {
        for (int playlist = 0; playlist < PLAYLIST_COUNT; playlist++) {
            for (int slot = 0; slot < SLOTS_PER_PLAYLIST; slot++) {
                CHANTS[playlist][slot] = "";
                NAMES[playlist][slot] = "";
                ICONS[playlist][slot] = "";
            }
        }
    }

    private ChantWheelStorage() {}

    public static synchronized String get(int playlist, int slot) {
        load();
        return CHANTS[playlist][slot];
    }

    public static synchronized void set(int playlist, int slot, String chant) {
        load();
        String value = normalizeEdit(chant);
        int separator = value.indexOf('|');
        if (separator >= 0) {
            NAMES[playlist][slot] = normalizeName(value.substring(0, separator));
            CHANTS[playlist][slot] = normalize(value.substring(separator + 1));
        } else {
            NAMES[playlist][slot] = "";
            CHANTS[playlist][slot] = normalize(value);
        }
        save();
    }

    public static synchronized String getName(int playlist, int slot) {
        load();
        return NAMES[playlist][slot];
    }

    /** Returns a unique named chant, null if absent or ambiguous in the playlist. */
    public static synchronized String findByName(int playlist, String name) {
        load();
        if (name == null || name.trim().isEmpty()) return null;
        String match = null;
        for (int slot = 0; slot < SLOTS_PER_PLAYLIST; slot++) {
            if (!NAMES[playlist][slot].equalsIgnoreCase(name.trim())) continue;
            if (match != null) return null;
            match = CHANTS[playlist][slot];
        }
        return match == null || match.isEmpty() ? null : match;
    }

    public static synchronized String getIcon(int playlist, int slot) {
        load();
        return ICONS[playlist][slot];
    }

    public static synchronized ItemStack getIconStack(int playlist, int slot) {
        String iconName = getIcon(playlist, slot);
        if (iconName.isEmpty()) return ItemStack.EMPTY;
        try {
            Item item = Item.REGISTRY.getObject(new ResourceLocation(iconName));
            return item == null ? ItemStack.EMPTY : new ItemStack(item);
        } catch (RuntimeException ignored) {
            return ItemStack.EMPTY;
        }
    }

    public static synchronized void setIcon(int playlist, int slot, String iconName) {
        load();
        ICONS[playlist][slot] = iconName == null ? "" : iconName;
        save();
    }

    public static synchronized int getSelectedPlaylist() {
        load();
        return selectedPlaylist;
    }

    public static synchronized void setSelectedPlaylist(int playlist) {
        load();
        selectedPlaylist = Math.max(0, Math.min(PLAYLIST_COUNT - 1, playlist));
        save();
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        File file = getFile();
        if (!file.isFile()) return;
        try (FileReader reader = new FileReader(file)) {
            JsonElement root = new JsonParser().parse(reader);
            if (!root.isJsonObject()) return;
            JsonObject rootObject = root.getAsJsonObject();
            JsonElement selectedPlaylistElement = rootObject.get("selectedPlaylist");
            if (selectedPlaylistElement != null && selectedPlaylistElement.isJsonPrimitive()
                    && selectedPlaylistElement.getAsJsonPrimitive().isNumber()) {
                selectedPlaylist = Math.max(0, Math.min(PLAYLIST_COUNT - 1,
                        selectedPlaylistElement.getAsInt()));
            }
            JsonElement playlistsElement = rootObject.get("playlists");
            if (playlistsElement != null && playlistsElement.isJsonArray()) {
                JsonArray playlists = playlistsElement.getAsJsonArray();
                for (int p = 0; p < Math.min(PLAYLIST_COUNT, playlists.size()); p++) {
                    JsonElement playlistElement = playlists.get(p);
                    if (!playlistElement.isJsonArray()) continue;
                    JsonArray slots = playlistElement.getAsJsonArray();
                    for (int s = 0; s < Math.min(SLOTS_PER_PLAYLIST, slots.size()); s++) {
                        JsonElement chant = slots.get(s);
                        if (chant.isJsonPrimitive() && chant.getAsJsonPrimitive().isString()) {
                            CHANTS[p][s] = normalize(chant.getAsString());
                        }
                    }
                }
            }
            JsonElement iconsElement = rootObject.get("icons");
            if (iconsElement != null && iconsElement.isJsonArray()) {
                JsonArray icons = iconsElement.getAsJsonArray();
                for (int p = 0; p < Math.min(PLAYLIST_COUNT, icons.size()); p++) {
                    JsonElement playlistElement = icons.get(p);
                    if (!playlistElement.isJsonArray()) continue;
                    JsonArray slots = playlistElement.getAsJsonArray();
                    for (int s = 0; s < Math.min(SLOTS_PER_PLAYLIST, slots.size()); s++) {
                        JsonElement icon = slots.get(s);
                        if (icon.isJsonPrimitive() && icon.getAsJsonPrimitive().isString()) {
                            ICONS[p][s] = icon.getAsString();
                        }
                    }
                }
            }
            JsonElement namesElement = rootObject.get("names");
            if (namesElement != null && namesElement.isJsonArray()) {
                JsonArray names = namesElement.getAsJsonArray();
                for (int p = 0; p < Math.min(PLAYLIST_COUNT, names.size()); p++) {
                    JsonElement playlistElement = names.get(p);
                    if (!playlistElement.isJsonArray()) continue;
                    JsonArray slots = playlistElement.getAsJsonArray();
                    for (int s = 0; s < Math.min(SLOTS_PER_PLAYLIST, slots.size()); s++) {
                        JsonElement name = slots.get(s);
                        if (name.isJsonPrimitive() && name.getAsJsonPrimitive().isString()) {
                            NAMES[p][s] = normalizeName(name.getAsString());
                        }
                    }
                }
            }
        } catch (IOException | IllegalStateException | JsonSyntaxException ignored) {
            // A malformed local file should not prevent the game from starting.
        }
    }

    private static void save() {
        File file = getFile();
        File parent = file.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) return;
        JsonArray playlists = new JsonArray();
        JsonArray icons = new JsonArray();
        JsonArray names = new JsonArray();
        for (String[] playlist : CHANTS) {
            JsonArray slots = new JsonArray();
            for (String chant : playlist) slots.add(new JsonPrimitive(normalize(chant)));
            playlists.add(slots);
        }
        for (String[] playlist : ICONS) {
            JsonArray slots = new JsonArray();
            for (String icon : playlist) slots.add(new JsonPrimitive(icon == null ? "" : icon));
            icons.add(slots);
        }
        for (String[] playlist : NAMES) {
            JsonArray slots = new JsonArray();
            for (String name : playlist) slots.add(new JsonPrimitive(name == null ? "" : name));
            names.add(slots);
        }
        JsonObject root = new JsonObject();
        root.add("playlists", playlists);
        root.add("icons", icons);
        root.add("names", names);
        root.addProperty("selectedPlaylist", selectedPlaylist);
        try (FileWriter writer = new FileWriter(file)) {
            writer.write(root.toString());
        } catch (IOException ignored) {
            // Keep the in-memory playlist usable if the disk is read-only.
        }
    }

    private static File getFile() {
        return new File(new File(Minecraft.getMinecraft().mcDataDir, "config"), "wizardry_tales_chants.json");
    }

    private static String normalize(String chant) {
        if (chant == null) return "";
        String singleLine = chant.replace('\n', ' ').replace('\r', ' ');
        return singleLine.length() > MAX_CHANT_LENGTH
                ? singleLine.substring(0, MAX_CHANT_LENGTH) : singleLine;
    }

    private static String normalizeEdit(String chant) {
        if (chant == null) return "";
        String singleLine = chant.replace('\n', ' ').replace('\r', ' ').trim();
        return singleLine.length() > MAX_EDIT_LENGTH ? singleLine.substring(0, MAX_EDIT_LENGTH) : singleLine;
    }

    private static String normalizeName(String name) {
        if (name == null) return "";
        String singleLine = name.replace('\n', ' ').replace('\r', ' ').trim();
        return singleLine.length() > 32 ? singleLine.substring(0, 32) : singleLine;
    }
}
