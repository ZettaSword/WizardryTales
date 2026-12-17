package astramusfate.wizardry_tales.client;

import com.google.gson.JsonArray;
import net.minecraft.client.Minecraft;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Local spoken phrase to chant bindings. Microphone recordings are never stored. */
public final class VoiceChantTriggers {
    private static final Map<String, String> BINDINGS = new LinkedHashMap<>();
    private static long loadedLastModified = Long.MIN_VALUE;
    private static long loadedLength = Long.MIN_VALUE;

    private VoiceChantTriggers() { }

    public static final class Binding {
        public final String phrase;
        public final String chant;
        private Binding(String phrase, String chant) { this.phrase = phrase; this.chant = chant; }
    }

    public static synchronized void load() {
        File file = getFile();
        if (!file.isFile()) createTemplate(file);
        if (!file.isFile()) return;
        if (file.lastModified() == loadedLastModified && file.length() == loadedLength) return;

        Map<String, String> loaded = new LinkedHashMap<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                int separator = trimmed.indexOf('=');
                if (separator < 1) continue;
                String phrase = normalizePhrase(trimmed.substring(0, separator));
                String chant = trimmed.substring(separator + 1).trim();
                if (!isValidPhrase(phrase) || !isValidChant(chant)) continue;
                // First definition wins; duplicate spoken phrases stay deterministic.
                if (!loaded.containsKey(phrase)) loaded.put(phrase, chant);
            }
        } catch (Exception ignored) {
            // A malformed or temporarily locked file does not affect normal voice casting.
        }

        BINDINGS.clear();
        BINDINGS.putAll(loaded);
        loadedLastModified = file.lastModified();
        loadedLength = file.length();
    }

    private static void createTemplate(File file) {
        File parent = file.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) return;
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write("# English spoken phrase = exact chant text. One binding per line.\n");
            writer.write("# Example: bike = mana, shape me, apply speed\n");
            writer.write("# Voice recognition uses English only. Phrase hints should be written and spoken in English.\n");
            writer.write("# Set Trigger-only in Voice settings to allow only phrases listed here to cast.\n");
        } catch (Exception ignored) {
            // User can create the file manually if the config directory is read-only.
        }
    }

    private static File getFile() {
        File config = new File(Minecraft.getMinecraft().mcDataDir, "config");
        return new File(config, "wizardry_tales_voice_triggers.txt");
    }

    private static String normalizePhrase(String phrase) {
        if (phrase == null) return "";
        String normalized = Normalizer.normalize(phrase, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        normalized = Normalizer.normalize(normalized, Normalizer.Form.NFKC).replace('_', ' ');
        return normalized.replaceAll("[^\\p{L}\\p{M}\\p{N}]+", " ")
                .replaceAll("\\s+", " ").trim();
    }

    public static synchronized String find(String recognizedText) {
        load();
        return BINDINGS.get(normalizePhrase(recognizedText));
    }

    /** True for a live Vosk prefix that can resolve to a saved Beam chant. */
    public static synchronized boolean isBeamCommandPrefix(String recognizedText) {
        String partial = normalizePhrase(recognizedText);
        if (partial.isEmpty()) return false;
        load();
        if (containsBeamShape(partial)) return true;
        // Raw chants are spoken directly when trigger-only mode is disabled.
        for (String token : partial.split(" ")) if ("beam".equals(token)) return true;
        for (Map.Entry<String, String> binding : BINDINGS.entrySet()) {
            if (!containsBeamShape(binding.getValue())) continue;
            String phrase = binding.getKey();
            if (phrase.startsWith(partial) || partial.startsWith(phrase)) return true;
        }
        return false;
    }

    /** Whether the local trigger file contains at least one saved Beam chant. */
    public static synchronized boolean hasBeamBinding() {
        load();
        for (String chant : BINDINGS.values()) {
            if (containsBeamShape(chant)) return true;
        }
        return false;
    }

    private static boolean containsBeamShape(String chant) {
        String normalized = normalizePhrase(chant);
        return (" " + normalized + " ").contains(" shape beam ");
    }

    public static synchronized boolean hasBindings() {
        load();
        return !BINDINGS.isEmpty();
    }

    public static synchronized List<String> phrases() {
        load();
        return new ArrayList<>(BINDINGS.keySet());
    }

    public static synchronized List<Binding> bindings() {
        load();
        List<Binding> result = new ArrayList<>();
        for (Map.Entry<String, String> entry : BINDINGS.entrySet()) result.add(new Binding(entry.getKey(), entry.getValue()));
        return result;
    }

    public static synchronized String getBinding(String spokenPhrase) {
        load();
        return BINDINGS.get(normalizePhrase(spokenPhrase));
    }

    /** Saves immediately to config/wizardry_tales_voice_triggers.txt. */
    public static synchronized void setBinding(String spokenPhrase, String chant) throws IOException {
        updateBinding(null, spokenPhrase, chant);
    }

    /** Replaces an existing entry and can rename its spoken trigger in the same file write. */
    public static synchronized void updateBinding(String oldSpokenPhrase, String spokenPhrase, String chant) throws IOException {
        load();
        String oldPhrase = oldSpokenPhrase == null ? null : normalizePhrase(oldSpokenPhrase);
        String phrase = normalizePhrase(spokenPhrase);
        String command = chant == null ? "" : chant.trim();
        if (!isValidPhrase(phrase)) throw new IllegalArgumentException("Use an English phrase with letters, numbers, and spaces.");
        if (!isValidChant(command)) throw new IllegalArgumentException("Enter a one-line chant of up to 256 characters. Chat commands are not allowed.");
        if (updatedContainsDifferentEntry(oldPhrase, phrase)) {
            throw new IllegalArgumentException("That spoken phrase is already assigned. Choose it in the list to edit its chant.");
        }
        Map<String, String> updated = new LinkedHashMap<>(BINDINGS);
        if (oldPhrase != null && !oldPhrase.equals(phrase)) updated.remove(oldPhrase);
        updated.put(phrase, command);
        writeBindings(updated);
        BINDINGS.clear();
        BINDINGS.putAll(updated);
        rememberFileState();
    }

    private static boolean updatedContainsDifferentEntry(String oldPhrase, String newPhrase) {
        return BINDINGS.containsKey(newPhrase) && (oldPhrase == null || !oldPhrase.equals(newPhrase));
    }

    public static synchronized void removeBinding(String spokenPhrase) throws IOException {
        load();
        String phrase = normalizePhrase(spokenPhrase);
        if (!BINDINGS.containsKey(phrase)) return;
        Map<String, String> updated = new LinkedHashMap<>(BINDINGS);
        updated.remove(phrase);
        writeBindings(updated);
        BINDINGS.clear();
        BINDINGS.putAll(updated);
        rememberFileState();
    }

    public static String normalizeForLookup(String phrase) { return normalizePhrase(phrase); }

    private static boolean isValidPhrase(String phrase) {
        return phrase != null && !phrase.isEmpty() && phrase.length() <= 80 && phrase.matches("[a-z0-9 ]+");
    }

    private static boolean isValidChant(String chant) {
        return chant != null && !chant.isEmpty() && chant.length() <= 256
                && chant.indexOf('\n') < 0 && chant.indexOf('\r') < 0 && !chant.startsWith("/");
    }

    private static void writeBindings(Map<String, String> bindings) throws IOException {
        File file = getFile();
        File parent = file.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) throw new IOException("Could not create the config folder.");
        File temp = new File(file.getParentFile(), file.getName() + ".tmp");
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(temp), StandardCharsets.UTF_8))) {
            writer.write("# Spoken English phrase = exact chant text. One binding per line.\n");
            writer.write("# Example: bike = mana, shape me, apply speed\n");
            writer.write("# Trigger phrases only affect local voice recognition; the server validates every chant.\n");
            for (Map.Entry<String, String> entry : bindings.entrySet()) {
                writer.write(entry.getKey());
                writer.write(" = ");
                writer.write(entry.getValue());
                writer.write('\n');
            }
        }
        try {
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ignored) {
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void rememberFileState() {
        File file = getFile();
        loadedLastModified = file.lastModified();
        loadedLength = file.length();
    }

    /** Restricts Vosk's grammar to the configured English trigger phrases. */
    public static synchronized String grammarJson() {
        load();
        JsonArray phrases = new JsonArray();
        for (String phrase : BINDINGS.keySet()) phrases.add(phrase);
        return phrases.toString();
    }
}
