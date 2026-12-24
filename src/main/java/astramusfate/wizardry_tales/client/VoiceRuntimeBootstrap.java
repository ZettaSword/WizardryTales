package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.WizardryTales;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Uses the voice libraries bundled in the mod and installs only local model data. */
public final class VoiceRuntimeBootstrap {
    public static final String VOICE_PACK_NAME = "WizardryTales-3.1.3-voice-pack.zip";
    private static final String MODEL_NAME = "WizardryTales-3.1.3-voice-model.zip";
    private static final String MODEL_FOLDER_ARCHIVE = "vosk-model-small-en-us-0.15.zip";
    private static final String MODEL_CACHE_NAME = "wizardry_tales_vosk-model-small-en-us-0.15.zip";
    private static final String MODEL_RESOURCE =
            "/assets/wizardry_tales/voice/vosk-model-small-en-us-0.15.zip";
    private static final String MODEL_SHA256 = "30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498";
    private static final long MAX_MODEL_ARCHIVE_BYTES = 128L * 1024L * 1024L;

    private static File configDirectory;
    private static File modDirectory;
    private static File voicePack;
    private static boolean initialized;
    private static boolean runtimeAvailable;
    private static volatile boolean setupWorking;
    private static volatile int setupPercent;
    private static volatile String setupStatus = "";
    private static String status = "Bundled offline voice libraries are ready.";

    private VoiceRuntimeBootstrap() { }

    public static synchronized boolean initialize(FMLPreInitializationEvent event) {
        if (initialized) return true;
        initialized = true;
        configDirectory = event.getModConfigurationDirectory();
        modDirectory = findModDirectory();
        voicePack = findVoicePack();
        runtimeAvailable = classesAreBundled();
        if (!runtimeAvailable) {
            status = "Bundled voice libraries are missing. Reinstall Wizardry Tales.";
            event.getModLog().warn(status);
        }
        return true;
    }

    public static boolean isRuntimeAvailable() {
        return runtimeAvailable;
    }

    public static String getStatus() {
        return status;
    }

    public static boolean isSetupWorking() {
        return setupWorking;
    }

    public static String getModelStatus() {
        if (setupWorking) return setupStatus;
        if (hasInstalledDefaultModel()) return "English speech model is installed and ready.";
        return "Bundled English speech model installs locally on first use (~40 MB).";
    }

    public static String getVoiceSetupStatus() {
        if (setupWorking) return setupStatus;
        if (!runtimeAvailable) return status;
        if (hasInstalledDefaultModel()) return "Voice setup is ready.";
        return "Bundled English speech model installs locally on first use (~40 MB).";
    }

    /** Verifies that required classes are present in this mod's own class loader. */
    public static synchronized void ensureRuntimeAvailable() throws IOException {
        if (runtimeAvailable && classesAreBundled()) return;
        runtimeAvailable = classesAreBundled();
        if (!runtimeAvailable) {
            status = "Bundled voice libraries are missing. Reinstall Wizardry Tales.";
            throw new IOException(status);
        }
        status = "Bundled offline voice libraries are ready.";
    }

    /** Opens the bundled model, or a locally supplied copy; this method never accesses the network. */
    public static synchronized InputStream openModelArchive() throws IOException {
        File cache = modelCacheFile();
        if (cache != null && cache.isFile()) {
            if (hasExpectedHash(cache, MODEL_SHA256, MAX_MODEL_ARCHIVE_BYTES)) {
                return new BufferedInputStream(new FileInputStream(cache));
            }
            Files.deleteIfExists(cache.toPath());
        }

        File[] standalone = new File[] {
                configFile(MODEL_NAME),
                findVersionedVoiceAsset(configDirectory, "-voice-model.zip"),
                configFile(MODEL_FOLDER_ARCHIVE),
                modFile(MODEL_NAME),
                findVersionedVoiceAsset(modDirectory, "-voice-model.zip"),
                modFile(MODEL_FOLDER_ARCHIVE)
        };
        for (File candidate : standalone) {
            if (candidate == null || !candidate.isFile()) continue;
            copyVerifiedModel(candidate, cache);
            return new BufferedInputStream(new FileInputStream(cache));
        }

        File pack = voicePack != null && voicePack.isFile() ? voicePack : findVoicePack();
        if (pack != null) {
            extractVerifiedModelFromPack(pack, cache);
            return new BufferedInputStream(new FileInputStream(cache));
        }

        InputStream bundledModel = VoiceRuntimeBootstrap.class.getResourceAsStream(MODEL_RESOURCE);
        if (bundledModel != null) {
            copyVerifiedModel(bundledModel, cache);
            return new BufferedInputStream(new FileInputStream(cache));
        }

        throw new IOException("The bundled English speech model is missing. Reinstall Wizardry Tales.");
    }

    private static boolean classesAreBundled() {
        ClassLoader loader = VoiceRuntimeBootstrap.class.getClassLoader();
        try {
            Class.forName("com.sun.jna.Native", false, loader);
            Class.forName("org.vosk.Model", false, loader);
            return true;
        } catch (ClassNotFoundException | LinkageError exception) {
            return false;
        }
    }

    private static void copyVerifiedModel(File source, File destination) throws IOException {
        try (InputStream input = new BufferedInputStream(new FileInputStream(source))) {
            copyVerifiedModel(input, destination);
        }
    }

    private static void copyVerifiedModel(InputStream source, File destination) throws IOException {
        if (destination == null) throw new IOException("Minecraft's config folder is unavailable.");
        File temporary = temporaryFile(destination);
        MessageDigest digest = newSha256();
        long copied = 0L;
        setupWorking = true;
        setupPercent = 0;
        setupStatus = "Installing the bundled English speech model...";
        try (InputStream input = new BufferedInputStream(source);
             BufferedOutputStream output = new BufferedOutputStream(new FileOutputStream(temporary))) {
            byte[] buffer = new byte[16384];
            int read;
            while ((read = input.read(buffer)) != -1) {
                copied += read;
                if (copied > MAX_MODEL_ARCHIVE_BYTES) {
                    throw new IOException("The English model archive is larger than expected.");
                }
                digest.update(buffer, 0, read);
                output.write(buffer, 0, read);
                setupPercent = (int) Math.min(99L, copied * 100L / 41_205_931L);
            }
        } catch (IOException exception) {
            Files.deleteIfExists(temporary.toPath());
            setupStatus = "Could not install the bundled speech model: " + safeMessage(exception);
            throw exception;
        } finally {
            setupWorking = false;
        }
        if (!MODEL_SHA256.equals(hexDigest(digest.digest()))) {
            Files.deleteIfExists(temporary.toPath());
            throw new IOException("The English model checksum did not match; the file was discarded.");
        }
        replaceFile(temporary, destination);
        setupPercent = 100;
        setupStatus = "Bundled English speech model installed.";
    }

    private static void extractVerifiedModelFromPack(File pack, File destination) throws IOException {
        try (ZipFile zip = new ZipFile(pack)) {
            ZipEntry entry = zip.getEntry(MODEL_NAME);
            if (entry == null || entry.isDirectory()) {
                java.util.Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry candidate = entries.nextElement();
                    if (!candidate.isDirectory() && candidate.getName().startsWith("WizardryTales-")
                            && candidate.getName().endsWith("-voice-model.zip")) {
                        entry = candidate;
                        break;
                    }
                }
            }
            if (entry == null || entry.isDirectory()) {
                entry = zip.getEntry(MODEL_FOLDER_ARCHIVE);
            }
            if (entry == null || entry.isDirectory()) {
                throw new IOException("The local voice pack does not contain its English model.");
            }
            copyVerifiedModel(zip.getInputStream(entry), destination);
        }
    }

    private static void replaceFile(File temporary, File destination) throws IOException {
        try {
            Files.move(temporary.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicMoveUnavailable) {
            Files.move(temporary.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static File temporaryFile(File destination) throws IOException {
        File parent = destination.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException("Could not create the voice asset folder.");
        }
        return new File(parent, destination.getName() + ".installing");
    }

    private static boolean hasExpectedHash(File file, String expectedHash, long maxBytes) throws IOException {
        if (!file.isFile() || file.length() <= 0L || file.length() > maxBytes) return false;
        MessageDigest digest = newSha256();
        try (InputStream input = new BufferedInputStream(new FileInputStream(file))) {
            byte[] buffer = new byte[16384];
            int read;
            while ((read = input.read(buffer)) != -1) digest.update(buffer, 0, read);
        }
        return expectedHash.equals(hexDigest(digest.digest()));
    }

    private static MessageDigest newSha256() throws IOException {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IOException("SHA-256 is unavailable.", exception);
        }
    }

    private static String hexDigest(byte[] digest) {
        StringBuilder result = new StringBuilder(digest.length * 2);
        for (byte value : digest) result.append(String.format(Locale.ROOT, "%02x", value & 0xff));
        return result.toString();
    }

    private static String safeMessage(Throwable exception) {
        return exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
    }

    private static File modelCacheFile() {
        if (configDirectory == null) return null;
        return new File(new File(configDirectory, "wizardry_tales_voice"), MODEL_CACHE_NAME);
    }

    private static boolean hasInstalledDefaultModel() {
        if (configDirectory == null) return false;
        File directory = new File(configDirectory, "vosk-model-small-en-us-0.15");
        return new File(directory, "am").isDirectory()
                && new File(directory, "conf").isDirectory()
                && new File(directory, "graph").isDirectory();
    }

    private static File findVoicePack() {
        File besideMod = modFile(VOICE_PACK_NAME);
        if (besideMod != null && besideMod.isFile()) return besideMod;
        File inConfig = configFile(VOICE_PACK_NAME);
        if (inConfig != null && inConfig.isFile()) return inConfig;
        File versionedBesideMod = findVersionedVoiceAsset(modDirectory, "-voice-pack.zip");
        if (versionedBesideMod != null) return versionedBesideMod;
        File versionedInConfig = findVersionedVoiceAsset(configDirectory, "-voice-pack.zip");
        if (versionedInConfig != null) return versionedInConfig;
        File gameDirectory = configDirectory == null ? null : configDirectory.getParentFile();
        if (gameDirectory == null) return null;
        File modsDirectory = new File(gameDirectory, "mods");
        File[] searchDirectories = new File[] {modsDirectory, new File(modsDirectory, "1.12.2")};
        for (File directory : searchDirectories) {
            File candidate = new File(directory, VOICE_PACK_NAME);
            if (candidate.isFile()) return candidate;
            candidate = findVersionedVoiceAsset(directory, "-voice-pack.zip");
            if (candidate != null) return candidate;
            File[] children = directory.listFiles();
            if (children == null) continue;
            for (File child : children) {
                if (!child.isDirectory()) continue;
                candidate = new File(child, VOICE_PACK_NAME);
                if (candidate.isFile()) return candidate;
                candidate = findVersionedVoiceAsset(child, "-voice-pack.zip");
                if (candidate != null) return candidate;
            }
        }
        return null;
    }

    private static File findVersionedVoiceAsset(File directory, String suffix) {
        if (directory == null || !directory.isDirectory()) return null;
        File[] files = directory.listFiles();
        if (files == null) return null;
        for (File file : files) {
            String name = file.getName();
            if (file.isFile() && name.startsWith("WizardryTales-") && name.endsWith(suffix)) return file;
        }
        return null;
    }

    private static File findModDirectory() {
        try {
            ModContainer container = Loader.instance().getIndexedModList().get(WizardryTales.MODID);
            if (container != null && container.getSource() != null) {
                File source = container.getSource();
                return source.isDirectory() ? source : source.getParentFile();
            }
        } catch (Throwable ignored) {
        }
        try {
            File codeSource = new File(WizardryTales.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            return codeSource.isDirectory() ? codeSource : codeSource.getParentFile();
        } catch (Exception ignored) {
            return null;
        }
    }

    private static File configFile(String name) {
        return configDirectory == null ? null : new File(configDirectory, name);
    }

    private static File modFile(String name) {
        return modDirectory == null ? null : new File(modDirectory, name);
    }
}
