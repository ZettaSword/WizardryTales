package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.chanting.ChantTheme;
import net.minecraft.client.Minecraft;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;

/** Client-local voice preferences; only the selected Chanting color syncs for effect visuals. */
public final class VoiceChantSettings {
    public static final String DEFAULT_MODEL_PATH = "config/vosk-model-small-en-us-0.15";
    private static final Properties VALUES = new Properties();
    private static boolean loaded;

    public static boolean enabled = true;
    public static boolean confirmation = false;
    public static boolean shortcuts = true;
    public static boolean hud = true;
    public static boolean triggerOnly = true;
    public static int inputDevice = 0;
    public static float confidence = 0.8F;
    public static String modelPath = DEFAULT_MODEL_PATH;
    public static String beamCancelPhrase = "End the beam";

    // Voice casting cosmetics live in this client-local properties file. They never affect casting.
    public static boolean handAnimation = true;
    public static boolean thirdPersonAnimation = true;
    public static boolean magicCircle = true;
    /** Shared client-side tint for Chanting visuals that use the default magic color. */
    public static int chantColor = ChantTheme.GOLD;
    public static int circleColor = ChantTheme.GOLD;
    public static float circleDiameter = 0.78F;
    public static float circleDistance = 0.15F;
    public static float circleOpacity = 0.88F;
    public static float circleRotationSpeed = 24.0F;
    public static int armExtensionTicks = 5;
    public static int circleManifestationTicks = 8;
    public static int circleFadeTicks = 6;
    public static float speechDetectionThreshold = 0.055F;
    public static int silenceGraceMillis = 750;
    public static float voiceReactiveBrightness = 0.22F;
    public static float voiceReactiveIntensity = 0.25F;
    public static float emissiveIntensity = 0.72F;
    public static float releaseIntensity = 1.0F;
    public static boolean reducedFlashing = false;
    public static boolean beamHud = true;
    public static float remoteVisualDistance = 64.0F;

    private VoiceChantSettings() {}

    public static synchronized void load() {
        if (loaded) return;
        loaded = true;
        File file = getFile();
        if (file.isFile()) {
            try (FileInputStream input = new FileInputStream(file)) {
                VALUES.load(input);
                enabled = bool("enabled", enabled);
                confirmation = bool("confirmation", confirmation);
                shortcuts = bool("shortcuts", shortcuts);
                hud = bool("hud", hud);
                triggerOnly = bool("triggerOnly", triggerOnly);
                beamCancelPhrase = VALUES.getProperty("beamCancelPhrase", beamCancelPhrase).trim();
                if (beamCancelPhrase.isEmpty()) beamCancelPhrase = "End the beam";
                inputDevice = Math.max(0, integer("inputDevice", inputDevice));
                confidence = Math.max(0.0F, Math.min(1.0F, decimal("confidence", confidence)));
                handAnimation = bool("handAnimation", handAnimation);
                thirdPersonAnimation = bool("thirdPersonAnimation", thirdPersonAnimation);
                magicCircle = bool("magicCircle", magicCircle);
                // Preserve an existing per-circle color when upgrading old settings, then
                // make the new general Chanting color the single source for the circle too.
                int savedCircleColor = color("circleColor", circleColor);
                chantColor = color("chantColor", savedCircleColor);
                circleColor = chantColor;
                circleDiameter = clamp(decimal("circleDiameter", circleDiameter), 0.25F, 1.5F);
                circleDistance = clamp(decimal("circleDistance", circleDistance), 0.02F, 0.6F);
                circleOpacity = clamp(decimal("circleOpacity", circleOpacity), 0.1F, 1.0F);
                circleRotationSpeed = clamp(decimal("circleRotationSpeed", circleRotationSpeed), 0.0F, 180.0F);
                armExtensionTicks = clamp(integer("armExtensionTicks", armExtensionTicks), 1, 20);
                circleManifestationTicks = clamp(integer("circleManifestationTicks", circleManifestationTicks), 1, 40);
                circleFadeTicks = clamp(integer("circleFadeTicks", circleFadeTicks), 1, 40);
                speechDetectionThreshold = clamp(decimal("speechDetectionThreshold", speechDetectionThreshold), 0.005F, 0.5F);
                silenceGraceMillis = clamp(integer("silenceGraceMillis", silenceGraceMillis), 100, 3000);
                voiceReactiveBrightness = clamp(decimal("voiceReactiveBrightness", voiceReactiveBrightness), 0.0F, 1.0F);
                voiceReactiveIntensity = clamp(decimal("voiceReactiveIntensity", voiceReactiveIntensity), 0.0F, 1.0F);
                emissiveIntensity = clamp(decimal("emissiveIntensity", emissiveIntensity), 0.0F, 1.0F);
                releaseIntensity = clamp(decimal("releaseIntensity", releaseIntensity), 0.0F, 1.0F);
                reducedFlashing = bool("reducedFlashing", reducedFlashing);
                beamHud = bool("beamHud", beamHud);
                remoteVisualDistance = clamp(decimal("remoteVisualDistance", remoteVisualDistance), 8.0F, 128.0F);
                String savedModelPath = VALUES.getProperty("modelPath", modelPath).trim();
                String normalizedModelPath = savedModelPath.replace('\\', '/');
                // Whisper weight files cannot be used as Vosk model directories.
                String lowerModelPath = normalizedModelPath.toLowerCase(java.util.Locale.ROOT);
                if (lowerModelPath.contains("ggml") || lowerModelPath.contains("/whisper/")) {
                    savedModelPath = DEFAULT_MODEL_PATH;
                }
                modelPath = savedModelPath.isEmpty() ? DEFAULT_MODEL_PATH : savedModelPath;
            } catch (Exception ignored) {
                // Invalid preferences fall back to safe defaults without stopping Minecraft.
            }
        }
    }

    public static synchronized void save() {
        load();
        VALUES.setProperty("enabled", Boolean.toString(enabled));
        VALUES.setProperty("confirmation", Boolean.toString(confirmation));
        VALUES.setProperty("shortcuts", Boolean.toString(shortcuts));
        VALUES.setProperty("hud", Boolean.toString(hud));
        VALUES.setProperty("triggerOnly", Boolean.toString(triggerOnly));
        VALUES.setProperty("beamCancelPhrase", beamCancelPhrase == null || beamCancelPhrase.trim().isEmpty()
                ? "End the beam" : beamCancelPhrase.trim());
        VALUES.setProperty("inputDevice", Integer.toString(Math.max(0, inputDevice)));
        VALUES.setProperty("confidence", Float.toString(Math.max(0.0F, Math.min(1.0F, confidence))));
        VALUES.setProperty("modelPath", modelPath == null ? "" : modelPath.trim());
        VALUES.setProperty("handAnimation", Boolean.toString(handAnimation));
        VALUES.setProperty("thirdPersonAnimation", Boolean.toString(thirdPersonAnimation));
        VALUES.setProperty("magicCircle", Boolean.toString(magicCircle));
        chantColor &= 0xFFFFFF;
        circleColor = chantColor;
        String savedChantColor = String.format(java.util.Locale.ROOT, "%06X", chantColor);
        VALUES.setProperty("chantColor", savedChantColor);
        VALUES.setProperty("circleColor", savedChantColor);
        VALUES.setProperty("circleDiameter", Float.toString(circleDiameter));
        VALUES.setProperty("circleDistance", Float.toString(circleDistance));
        VALUES.setProperty("circleOpacity", Float.toString(circleOpacity));
        VALUES.setProperty("circleRotationSpeed", Float.toString(circleRotationSpeed));
        VALUES.setProperty("armExtensionTicks", Integer.toString(armExtensionTicks));
        VALUES.setProperty("circleManifestationTicks", Integer.toString(circleManifestationTicks));
        VALUES.setProperty("circleFadeTicks", Integer.toString(circleFadeTicks));
        VALUES.setProperty("speechDetectionThreshold", Float.toString(speechDetectionThreshold));
        VALUES.setProperty("silenceGraceMillis", Integer.toString(silenceGraceMillis));
        VALUES.setProperty("voiceReactiveBrightness", Float.toString(voiceReactiveBrightness));
        VALUES.setProperty("voiceReactiveIntensity", Float.toString(voiceReactiveIntensity));
        VALUES.setProperty("emissiveIntensity", Float.toString(emissiveIntensity));
        VALUES.setProperty("releaseIntensity", Float.toString(releaseIntensity));
        VALUES.setProperty("reducedFlashing", Boolean.toString(reducedFlashing));
        VALUES.setProperty("beamHud", Boolean.toString(beamHud));
        VALUES.setProperty("remoteVisualDistance", Float.toString(remoteVisualDistance));
        File file = getFile();
        File parent = file.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) return;
        try (FileOutputStream output = new FileOutputStream(file)) {
            VALUES.store(output, "Wizardry Tales local voice chanting settings; audio is never saved");
        } catch (Exception ignored) {
            // Settings remain active in memory if the configuration directory is read-only.
        }
    }

    private static boolean bool(String key, boolean fallback) {
        return Boolean.parseBoolean(VALUES.getProperty(key, Boolean.toString(fallback)));
    }

    private static int integer(String key, int fallback) {
        try { return Integer.parseInt(VALUES.getProperty(key, Integer.toString(fallback))); }
        catch (NumberFormatException ignored) { return fallback; }
    }

    private static float decimal(String key, float fallback) {
        try { return Float.parseFloat(VALUES.getProperty(key, Float.toString(fallback))); }
        catch (NumberFormatException ignored) { return fallback; }
    }

    private static int color(String key, int fallback) {
        try {
            String value = VALUES.getProperty(key, String.format(java.util.Locale.ROOT, "%06X", fallback & 0xFFFFFF))
                    .trim().replace("#", "");
            return Integer.parseInt(value, 16) & 0xFFFFFF;
        } catch (RuntimeException ignored) { return fallback; }
    }

    public static synchronized void setChantColor(int color) {
        load();
        chantColor = color & 0xFFFFFF;
        circleColor = chantColor;
        if (Minecraft.getMinecraft().getConnection() != null) {
            astramusfate.wizardry_tales.data.PacketMagic.net.sendToServer(
                    new astramusfate.wizardry_tales.data.packets.PacketChantColor(chantColor));
        }
    }

    private static float clamp(float value, float min, float max) {
        if (Float.isNaN(value) || Float.isInfinite(value)) return min;
        return Math.max(min, Math.min(max, value));
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static File getFile() {
        return new File(new File(Minecraft.getMinecraft().mcDataDir, "config"), "wizardry_tales_voice.properties");
    }
}
