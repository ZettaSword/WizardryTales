package astramusfate.wizardry_tales.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.TargetDataLine;
import net.minecraft.client.Minecraft;

public final class VoiceChantClient {
   private static volatile String status = "Ready";
   private static volatile String liveText = "";
   private static volatile float inputLevel;
   private static volatile String pendingCommand;
   private static volatile long statusExpiresAt;
   private static volatile boolean stopRequested;
   private static volatile boolean discardRecording;
   private static volatile TargetDataLine activeLine;
   private static volatile Thread worker;
   private static volatile String microphoneTest = "";
   private static volatile boolean incantationTestRunning;
   private static volatile boolean cancelIncantationTest;
   private static volatile TargetDataLine incantationTestLine;
   private static volatile VoiceVoskAdapter.Model cachedModel;
   private static volatile String cachedModelPath = "";
   private static volatile boolean warmupRunning;
   private static volatile boolean modelSetupRunning;
   private static final String MODEL_DIRECTORY_NAME = "vosk-model-small-en-us-0.15";
   private static final String MODEL_ARCHIVE_RESOURCE = "/assets/wizardry_tales/voice/vosk-model-small-en-us-0.15.zip";
   private static final long MAX_EXTRACTED_MODEL_BYTES = 536870912L;
   private static final AudioFormat FORMAT = new AudioFormat(16000.0F, 16, 1, true, false);

   private VoiceChantClient() {
   }

   public static synchronized void warmup() {
      VoiceChantSettings.load();
      VoiceChantTriggers.load();
      if (VoiceChantSettings.enabled && !warmupRunning) {
         File configuredDirectory = resolveModelDirectory();
         if (hasModelFiles(configuredDirectory) || usesDefaultModelPath()) {
            try {
               if (cachedModel != null && configuredDirectory.getCanonicalPath().equals(cachedModelPath)) {
                  return;
               }
            } catch (Exception var2) {
            }

            warmupRunning = true;
            modelSetupRunning = true;
            status = hasModelFiles(configuredDirectory) ? "Loading offline speech model..." : "Preparing English speech model...";
            statusExpiresAt = 0L;
            Thread loader = new Thread(() -> {
               try {
                  File directory = ensureModelDirectory();
                  if (hasModelFiles(directory)) {
                     getOrLoadModel(directory);
                     show("Offline speech model ready.");
                  }
               } catch (Throwable exception) {
                  show("Offline model setup failed: " + safeMessage(exception));
               } finally {
                  modelSetupRunning = false;
                  warmupRunning = false;
               }

            }, "WizardryTales-Vosk-Model-Load");
            loader.setDaemon(true);
            loader.start();
         }
      }
   }

   public static synchronized void start() {
      VoiceChantSettings.load();
      VoiceChantTriggers.load();
      if (!VoiceChantSettings.enabled) {
         show("Voice casting is disabled in its settings.");
      } else if (VoiceChantSettings.triggerOnly && !VoiceChantTriggers.hasBindings()) {
         show("Trigger-only mode has no phrases. Add one in Voice settings > Manage Spoken Incantations.");
      } else if (worker == null || !worker.isAlive()) {
         stopRequested = false;
         discardRecording = false;
         pendingCommand = null;
         liveText = "";
         inputLevel = 0.0F;
         status = "Loading offline speech model...";
         worker = new Thread(VoiceChantClient::recordAndRecognize, "WizardryTales-Vosk-Voice");
         worker.setDaemon(true);
         worker.start();
      }
   }

   public static void stop() {
      stopRequested = true;
      TargetDataLine line = activeLine;
      if (line != null) {
         try {
            line.stop();
         } catch (RuntimeException var3) {
         }

         try {
            line.close();
         } catch (RuntimeException var2) {
         }
      }

      if ("Listening".equals(status)) {
         status = "Recognizing...";
      }

   }

   public static void cancelRecording() {
      discardRecording = true;
      pendingCommand = null;
      stop();
      show("Voice recording cancelled.");
   }

   private static void recordAndRecognize() {
      VoiceVoskAdapter.Recognizer recognizer = null;
      TargetDataLine line = null;

      try {
         File modelDirectory = ensureModelDirectory();
         if (hasModelFiles(modelDirectory)) {
            VoiceVoskAdapter.Model model = getOrLoadModel(modelDirectory);
            if (VoiceChantSettings.triggerOnly && VoiceChantTriggers.hasBindings()) {
               try {
                  recognizer = new VoiceVoskAdapter.Recognizer(model, FORMAT.getSampleRate(), VoiceChantTriggers.grammarJson());
               } catch (Throwable var50) {
                  recognizer = new VoiceVoskAdapter.Recognizer(model, FORMAT.getSampleRate(), null);
                  show("This Vosk model cannot limit recognition; exact trigger filtering remains on.");
               }
            } else {
               recognizer = new VoiceVoskAdapter.Recognizer(model, FORMAT.getSampleRate(), null);
            }

            recognizer.setMaxAlternatives(5);
            line = openInputLine();
            activeLine = line;
            if (stopRequested) {
               return;
            }

            line.open(FORMAT, 8192);
            line.start();
            status = "Listening";
            byte[] buffer = new byte[4096];

            while(!stopRequested) {
               int length;
               try {
                  length = line.read(buffer, 0, buffer.length);
               } catch (IllegalStateException var51) {
                  break;
               }

               if (length <= 0) {
                  if (stopRequested) {
                     break;
                  }
               } else {
                  inputLevel = measureInputLevel(buffer, length, line);
                  if (recognizer.acceptWaveForm(buffer, length)) {
                     updateLiveText(selectTranscript(recognizer.getResult()).text);
                  } else {
                     updateLiveText(readText(recognizer.getPartialResult(), "partial"));
                  }
               }
            }

            if (!stopRequested) {
               return;
            }

            status = "Recognizing...";
            if (discardRecording) {
               return;
            }

            String finalJson = recognizer.getFinalResult();
            TranscriptCandidate candidate = selectTranscript(finalJson);
            finalTranscript(candidate.text, candidate.confidence);
            return;
         }

         show("Offline model folder missing: " + modelDirectory.getPath());
      } catch (Throwable exception) {
         String message = exception.getMessage();
         if (!(exception instanceof UnsatisfiedLinkError) && !(exception instanceof NoClassDefFoundError)) {
            show(message != null && !message.trim().isEmpty() ? "Voice capture failed: " + message : "Voice capture failed. Check your microphone and model folder.");
         } else {
            show("Offline voice runtime is unavailable on this system.");
         }

         return;
      } finally {
         activeLine = null;
         if (line != null) {
            try {
               line.stop();
            } catch (RuntimeException var49) {
            }

            try {
               line.close();
            } catch (RuntimeException var48) {
            }
         }

         if (recognizer != null) {
            try {
               recognizer.close();
            } catch (Exception var47) {
            }
         }

         inputLevel = 0.0F;
         synchronized(VoiceChantClient.class) {
            worker = null;
         }
      }

   }

   private static synchronized File ensureModelDirectory() throws IOException {
      VoiceRuntimeBootstrap.ensureRuntimeAvailable();
      File configured = resolveModelDirectory();
      if (!hasModelFiles(configured) && usesDefaultModelPath()) {
         File gameDirectory = Minecraft.getMinecraft().mcDataDir;
         File configDirectory = new File(gameDirectory, "config");
         if (!configDirectory.isDirectory() && !configDirectory.mkdirs()) {
            throw new IOException("Could not create the Minecraft config folder.");
         } else {
            File destination = new File(configDirectory, "vosk-model-small-en-us-0.15");
            File staging = new File(configDirectory, ".vosk-model-small-en-us-0.15.installing");
            File backup = new File(configDirectory, ".vosk-model-small-en-us-0.15.previous");
            if (staging.exists()) {
               deleteRecursively(staging);
            }

            if (backup.exists()) {
               deleteRecursively(backup);
            }

            if (!staging.mkdirs()) {
               throw new IOException("Could not prepare the model installation folder.");
            } else {
               boolean movedExistingFolder = false;

               try {
                  InputStream resource = openModelArchive();
                  ZipInputStream archive = new ZipInputStream(new BufferedInputStream(resource));
                  Throwable var9 = null;

                  try {
                     String expectedPrefix = "vosk-model-small-en-us-0.15/";
                     byte[] buffer = new byte[8192];
                     long extractedBytes = 0L;
                     String stagingRoot = staging.getCanonicalPath() + File.separator;

                     ZipEntry entry;
                     while((entry = archive.getNextEntry()) != null) {
                        String entryName = entry.getName().replace('\\', '/');
                        if (!entryName.startsWith(expectedPrefix)) {
                           archive.closeEntry();
                        } else {
                           String relativePath = entryName.substring(expectedPrefix.length());
                           if (relativePath.isEmpty()) {
                              archive.closeEntry();
                           } else {
                              for(String segment : relativePath.split("/")) {
                                 if ("..".equals(segment) || ".".equals(segment)) {
                                    throw new IOException("The speech model pack contains an invalid path.");
                                 }
                              }

                              File output = new File(staging, relativePath);
                              String canonicalOutput = output.getCanonicalPath();
                              if (!canonicalOutput.startsWith(stagingRoot)) {
                                 throw new IOException("The speech model pack contains an invalid path.");
                              }

                              if (entry.isDirectory()) {
                                 if (!output.isDirectory() && !output.mkdirs()) {
                                    throw new IOException("Could not create a speech model subfolder.");
                                 }
                              } else {
                                 File parent = output.getParentFile();
                                 if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                                    throw new IOException("Could not create a speech model subfolder.");
                                 }

                                 FileOutputStream file = new FileOutputStream(output);
                                 Throwable var22 = null;

                                 try {
                                    int read;
                                    try {
                                       while((read = archive.read(buffer)) != -1) {
                                          extractedBytes += (long)read;
                                          if (extractedBytes > 536870912L) {
                                             throw new IOException("The speech model archive exceeds the safe extraction limit.");
                                          }

                                          file.write(buffer, 0, read);
                                       }
                                    } catch (Throwable var53) {
                                       var22 = var53;
                                       throw var53;
                                    }
                                 } finally {
                                    if (file != null) {
                                       if (var22 != null) {
                                          try {
                                             file.close();
                                          } catch (Throwable var51) {
                                             var22.addSuppressed(var51);
                                          }
                                       } else {
                                          file.close();
                                       }
                                    }

                                 }
                              }

                              archive.closeEntry();
                           }
                        }
                     }
                  } catch (Throwable var55) {
                     var9 = var55;
                     throw var55;
                  } finally {
                     if (archive != null) {
                        if (var9 != null) {
                           try {
                              archive.close();
                           } catch (Throwable var50) {
                              var9.addSuppressed(var50);
                           }
                        } else {
                           archive.close();
                        }
                     }

                  }

                  if (!hasModelFiles(staging)) {
                     throw new IOException("The speech model pack did not contain the required Vosk files.");
                  } else {
                     if (destination.exists()) {
                        if (!destination.renameTo(backup)) {
                           throw new IOException("Could not replace the incomplete default model folder.");
                        }

                        movedExistingFolder = true;
                     }

                     if (!staging.renameTo(destination)) {
                        if (movedExistingFolder) {
                           backup.renameTo(destination);
                        }

                        throw new IOException("Could not finish installing the offline speech model.");
                     } else {
                        if (movedExistingFolder) {
                           try {
                              deleteRecursively(backup);
                           } catch (IOException var52) {
                           }
                        }

                        return destination;
                     }
                  }
               } catch (RuntimeException | IOException exception) {
                  if (movedExistingFolder && !destination.exists() && backup.exists()) {
                     backup.renameTo(destination);
                  }

                  if (staging.exists()) {
                     try {
                        deleteRecursively(staging);
                     } catch (IOException var49) {
                     }
                  }

                  throw exception;
               }
            }
         }
      } else {
         return configured;
      }
   }

   private static InputStream openModelArchive() throws IOException {
      InputStream resource = VoiceChantClient.class.getResourceAsStream("/assets/wizardry_tales/voice/vosk-model-small-en-us-0.15.zip");
      if (resource != null) {
         return resource;
      }
      return VoiceRuntimeBootstrap.openModelArchive();
   }

   private static boolean usesDefaultModelPath() {
      String path = VoiceChantSettings.modelPath == null ? "" : VoiceChantSettings.modelPath.trim();
      path = path.replace('\\', '/');
      if (path.startsWith("./")) {
         path = path.substring(2);
      }

      return "config/vosk-model-small-en-us-0.15".equals(path);
   }

   private static void deleteRecursively(File target) throws IOException {
      if (target.exists()) {
         if (target.isDirectory()) {
            File[] children = target.listFiles();
            if (children == null) {
               throw new IOException("Could not inspect an existing model folder.");
            }

            for(File child : children) {
               deleteRecursively(child);
            }
         }

         if (!target.delete() && target.exists()) {
            throw new IOException("Could not clean up a model installation folder.");
         }
      }
   }

   private static File resolveModelDirectory() {
      File supplied = new File(VoiceChantSettings.modelPath);
      File configured = supplied.isAbsolute() ? supplied : new File(Minecraft.getMinecraft().mcDataDir, VoiceChantSettings.modelPath);
      if (hasModelFiles(configured)) {
         return configured;
      } else {
         File sameNameChild = new File(configured, configured.getName());
         if (hasModelFiles(sameNameChild)) {
            return sameNameChild;
         } else {
            File[] children = configured.listFiles(File::isDirectory);
            return children != null && children.length == 1 && hasModelFiles(children[0]) ? children[0] : configured;
         }
      }
   }

   private static boolean hasModelFiles(File directory) {
      return directory.isDirectory() && (new File(directory, "am")).isDirectory() && (new File(directory, "conf")).isDirectory() && (new File(directory, "graph")).isDirectory();
   }

   private static synchronized VoiceVoskAdapter.Model getOrLoadModel(File directory) throws Exception {
      String path = directory.getCanonicalPath();
      if (cachedModel != null && path.equals(cachedModelPath)) {
         return cachedModel;
      } else {
         VoiceVoskAdapter.Model replacement = new VoiceVoskAdapter.Model(path);
         VoiceVoskAdapter.Model previous = cachedModel;
         cachedModel = replacement;
         cachedModelPath = path;
         if (previous != null) {
            try {
               previous.close();
            } catch (Exception var5) {
            }
         }

         return replacement;
      }
   }

   private static TargetDataLine openInputLine() throws Exception {
      List<Mixer.Info> devices = getInputDevices();
      int selected = VoiceChantSettings.inputDevice;
      if (selected >= 0 && selected < devices.size()) {
         Mixer mixer = AudioSystem.getMixer((Mixer.Info)devices.get(selected));
         return (TargetDataLine)mixer.getLine(new DataLine.Info(TargetDataLine.class, FORMAT));
      } else {
         return (TargetDataLine)AudioSystem.getLine(new DataLine.Info(TargetDataLine.class, FORMAT));
      }
   }

   public static List<String> getInputDeviceNames() {
      List<String> names = new ArrayList();

      try {
         for(Mixer.Info info : getInputDevices()) {
            names.add(info.getName());
         }
      } catch (Throwable var3) {
      }

      return names;
   }

   private static List<Mixer.Info> getInputDevices() {
      List<Mixer.Info> devices = new ArrayList();

      for(Mixer.Info info : AudioSystem.getMixerInfo()) {
         try {
            Mixer mixer = AudioSystem.getMixer(info);
            if (mixer.isLineSupported(new DataLine.Info(TargetDataLine.class, FORMAT))) {
               devices.add(info);
            }
         } catch (RuntimeException var6) {
         }
      }

      return devices;
   }

   public static void testMicrophone() {
      VoiceChantSettings.load();
      microphoneTest = "Testing microphone...";
      Thread test = new Thread(() -> {
         TargetDataLine line = null;

         try {
            line = openInputLine();
            line.open(FORMAT, 4096);
            line.start();
            byte[] data = new byte[2048];
            float peak = 0.0F;
            long end = System.currentTimeMillis() + 700L;

            while(System.currentTimeMillis() < end) {
               int length = line.read(data, 0, data.length);
               if (length > 0) {
                  peak = Math.max(peak, line.getLevel());
               }
            }

            microphoneTest = "Microphone test complete (peak " + Math.round(peak * 100.0F) + "%).";
         } catch (Throwable exception) {
            microphoneTest = "Microphone unavailable: " + safeMessage(exception);
         } finally {
            if (line != null) {
               try {
                  line.stop();
               } catch (RuntimeException var17) {
               }

               try {
                  line.close();
               } catch (RuntimeException var16) {
               }
            }

         }

      }, "WizardryTales-Microphone-Test");
      test.setDaemon(true);
      test.start();
   }

   /** Performs a short local recognition check for a saved phrase and never casts the result. */
   public static synchronized void testIncantation(String expectedPhrase) {
      VoiceChantSettings.load();
      VoiceChantTriggers.load();
      String expected = VoiceChantTriggers.normalizeForLookup(expectedPhrase);
      String expectedChant = VoiceChantTriggers.getBinding(expected);
      if (expected.isEmpty() || expectedChant == null) {
         microphoneTest = "Save this phrase binding before testing it.";
         return;
      }
      if (incantationTestRunning || isActive()) {
         microphoneTest = "Voice capture is already running.";
         return;
      }
      cancelIncantationTest = false;
      incantationTestRunning = true;
      microphoneTest = "Speak '" + expected + "' now. Testing for 4 seconds...";
      Thread test = new Thread(() -> {
         VoiceVoskAdapter.Recognizer recognizer = null;
         TargetDataLine line = null;
         try {
            File directory = ensureModelDirectory();
            if (!hasModelFiles(directory)) throw new IOException("English speech model is not ready.");
            VoiceVoskAdapter.Model model = getOrLoadModel(directory);
            try {
               recognizer = new VoiceVoskAdapter.Recognizer(model, FORMAT.getSampleRate(), VoiceChantTriggers.grammarJson());
            } catch (Throwable ignored) {
               recognizer = new VoiceVoskAdapter.Recognizer(model, FORMAT.getSampleRate(), null);
            }
            recognizer.setMaxAlternatives(5);
            line = openInputLine();
            incantationTestLine = line;
            line.open(FORMAT, 8192);
            line.start();
            byte[] buffer = new byte[4096];
            long end = System.currentTimeMillis() + 4000L;
            String lastText = "";
            while (!cancelIncantationTest && System.currentTimeMillis() < end) {
               int length = line.read(buffer, 0, buffer.length);
               if (length <= 0) continue;
               inputLevel = measureInputLevel(buffer, length, line);
               String recognized;
               if (recognizer.acceptWaveForm(buffer, length)) recognized = selectTranscript(recognizer.getResult()).text;
               else recognized = readText(recognizer.getPartialResult(), "partial");
               if (recognized != null && !recognized.trim().isEmpty()) {
                  lastText = recognized.trim();
                  microphoneTest = "Testing phrase; heard: " + lastText;
               }
            }
            if (cancelIncantationTest) {
               microphoneTest = "Phrase test cancelled.";
               return;
            }
            TranscriptCandidate finalResult = selectTranscript(recognizer.getFinalResult());
            String heard = finalResult.text == null || finalResult.text.trim().isEmpty() ? lastText : finalResult.text.trim();
            String binding = VoiceChantTriggers.find(heard);
            if (heard.isEmpty()) {
               microphoneTest = "No phrase recognized. Check the microphone level and try again.";
            } else if (expected.equals(VoiceChantTriggers.normalizeForLookup(heard)) && binding != null) {
               microphoneTest = "Match: '" + heard + "' -> " + binding + " (" + Math.round(finalResult.confidence * 100.0F) + "% confidence). No chant was cast.";
            } else if (binding != null) {
               microphoneTest = "Heard '" + heard + "', which matches another phrase -> " + binding + ". No chant was cast.";
            } else {
               microphoneTest = "Heard '" + heard + "', but no saved phrase matched it. No chant was cast.";
            }
         } catch (Throwable exception) {
            microphoneTest = cancelIncantationTest
                  ? "Phrase test cancelled."
                  : "Phrase test failed: " + safeMessage(exception);
         } finally {
            incantationTestLine = null;
            if (line != null) {
               try { line.stop(); } catch (RuntimeException ignored) { }
               try { line.close(); } catch (RuntimeException ignored) { }
            }
            if (recognizer != null) {
               try { recognizer.close(); } catch (Exception ignored) { }
            }
            incantationTestRunning = false;
         }
      }, "WizardryTales-Incantation-Test");
      test.setDaemon(true);
      test.start();
   }

   public static void cancelIncantationTest() {
      cancelIncantationTest = true;
      TargetDataLine line = incantationTestLine;
      if (line != null) {
         try { line.stop(); } catch (RuntimeException ignored) { }
         try { line.close(); } catch (RuntimeException ignored) { }
      }
   }

   public static boolean isIncantationTestRunning() { return incantationTestRunning; }

   private static String safeMessage(Throwable exception) {
      return exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
   }

   private static String readText(String json, String key) {
      try {
         JsonObject object = (new JsonParser()).parse(json).getAsJsonObject();
         JsonElement value = object.get(key);
         return value != null && !value.isJsonNull() ? value.getAsString() : "";
      } catch (RuntimeException var4) {
         return "";
      }
   }

   private static TranscriptCandidate selectTranscript(String json) {
      try {
         JsonObject object = (new JsonParser()).parse(json).getAsJsonObject();
         JsonArray alternatives = object.getAsJsonArray("alternatives");
         if (alternatives != null && alternatives.size() > 0) {
            TranscriptCandidate best = null;

            for(JsonElement element : alternatives) {
               if (element.isJsonObject()) {
                  JsonObject alternative = element.getAsJsonObject();
                  String text = alternative.has("text") ? alternative.get("text").getAsString() : "";
                  float confidence = alternative.has("confidence") ? alternative.get("confidence").getAsFloat() : 1.0F;
                  int score = VoiceChantNormalizer.scoreTranscript(text);
                  if (VoiceChantTriggers.find(text) != null) {
                     score += 10000;
                  } else if (VoiceChantSettings.triggerOnly) {
                     score = -2147483647;
                  }

                  TranscriptCandidate candidate = new TranscriptCandidate(text, confidence, score);
                  if (best == null || candidate.chantScore > best.chantScore || candidate.chantScore == best.chantScore && candidate.confidence > best.confidence) {
                     best = candidate;
                  }
               }
            }

            if (best != null) {
               return best;
            }
         }
      } catch (RuntimeException var11) {
      }

      return new TranscriptCandidate(readText(json, "text"), readConfidence(json), 0);
   }

   private static float readConfidence(String json) {
      try {
         JsonObject object = (new JsonParser()).parse(json).getAsJsonObject();
         JsonArray result = object.getAsJsonArray("result");
         if (result != null && result.size() != 0) {
            float total = 0.0F;
            int count = 0;

            for(JsonElement element : result) {
               if (element.isJsonObject() && element.getAsJsonObject().has("conf")) {
                  total += element.getAsJsonObject().get("conf").getAsFloat();
                  ++count;
               }
            }

            return count == 0 ? 1.0F : total / (float)count;
         } else {
            return 1.0F;
         }
      } catch (RuntimeException var7) {
         return 1.0F;
      }
   }

   private static void updateLiveText(String text) {
      if (text != null && !text.trim().isEmpty()) {
         liveText = text.trim();
      }

   }

   private static void finalTranscript(String transcript, float confidence) {
      Minecraft.getMinecraft().addScheduledTask(() -> {
         if (matchesBeamCancellationPhrase(transcript)) {
            pendingCommand = null;
            liveText = transcript == null ? "" : transcript;
            ChantBeamCancelKeyHandler.requestCancel();
            show("Beam cancellation requested.");
            return;
         }
         String boundChant = VoiceChantTriggers.find(transcript);
         if (boundChant != null) {
            submit(boundChant);
         } else if (VoiceChantSettings.triggerOnly) {
            liveText = transcript == null ? "" : transcript;
            show("No saved phrase matched. Edit phrases in Voice settings > Manage Spoken Incantations.");
         } else {
            VoiceChantNormalizer.Result result = VoiceChantNormalizer.normalize(transcript);
            if (result.command == null) {
               show("Voice chant rejected: " + result.message);
               liveText = transcript == null ? "" : transcript;
            } else if (confidence < VoiceChantSettings.confidence) {
               show("Voice recognition was uncertain (" + Math.round(confidence * 100.0F) + "%); chant cancelled.");
               liveText = transcript;
            } else if (VoiceChantSettings.confirmation) {
               pendingCommand = result.command;
               liveText = transcript + "  ->  " + result.command;
               show("Review the chant, then press the voice confirm or cancel key.");
            } else {
               submit(result.command);
            }
         }
      });
   }

   private static boolean matchesBeamCancellationPhrase(String transcript) {
      String phrase = normalizeControlPhrase(VoiceChantSettings.beamCancelPhrase);
      String spoken = normalizeControlPhrase(transcript);
      return !phrase.isEmpty() && phrase.equals(spoken);
   }

   private static String normalizeControlPhrase(String value) {
      if (value == null) return "";
      return value.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9 ]", " ")
            .trim().replaceAll("\\s+", " ");
   }

   public static void confirm() {
      String command = pendingCommand;
      pendingCommand = null;
      if (command != null) {
         submit(command);
      }
   }

   public static void cancel() {
      if (pendingCommand != null) {
         pendingCommand = null;
         show("Voice chant cancelled.");
      }
   }

   private static void submit(String command) {
      Minecraft minecraft = Minecraft.getMinecraft();
      if (minecraft.player != null && minecraft.world != null) {
         VoiceChantVisualManager.voiceCommandSubmitted();
         minecraft.player.sendChatMessage(command);
         liveText = command;
         show("Voice chant sent for server validation.");
      } else {
         show("Voice chant discarded because no world is open.");
      }
   }

   private static void show(String message) {
      status = message == null ? "Voice status unavailable" : message;
      statusExpiresAt = System.currentTimeMillis() + 5000L;
   }

   public static String getStatus() {
      if (VoiceRuntimeBootstrap.isSetupWorking()) {
         return VoiceRuntimeBootstrap.getVoiceSetupStatus();
      }
      if (pendingCommand != null) {
         return "Awaiting confirmation";
      } else {
         return !isActive() && !modelSetupRunning && System.currentTimeMillis() >= statusExpiresAt ? "" : status;
      }
   }

   public static String getLiveText() {
      return pendingCommand == null && !isActive() && System.currentTimeMillis() >= statusExpiresAt ? "" : liveText;
   }

   public static float getInputLevel() {
      return inputLevel;
   }

   /** Measures the already-open Vosk PCM stream; no second microphone capture is created. */
   private static float measureInputLevel(byte[] pcm, int length, TargetDataLine line) {
      long squares = 0L;
      int samples = 0;
      for (int i = 0; i + 1 < length; i += 2) {
         int raw = (pcm[i] & 255) | (pcm[i + 1] << 8);
         short sample = (short) raw;
         squares += (long) sample * (long) sample;
         samples++;
      }
      float rms = samples == 0 ? 0.0F : (float) Math.sqrt((double) squares / samples) / 32768.0F;
      // Boost normal speech amplitudes into a useful 0..1 cosmetic range; this never affects spell strength.
      float pcmLevel = Math.max(0.0F, Math.min(1.0F, rms * 5.0F));
      float deviceLevel = 0.0F;
      try {
         float measured = line == null ? 0.0F : line.getLevel();
         if (!Float.isNaN(measured) && !Float.isInfinite(measured)) {
            deviceLevel = Math.max(0.0F, Math.min(1.0F, measured));
         }
      } catch (RuntimeException ignored) { }
      return Math.max(pcmLevel, deviceLevel);
   }

   public static boolean isActive() {
      return worker != null && worker.isAlive();
   }

   public static boolean hasPendingCommand() {
      return pendingCommand != null;
   }

   public static String getMicrophoneTest() {
      return microphoneTest;
   }

   private static final class TranscriptCandidate {
      final String text;
      final float confidence;
      final int chantScore;

      TranscriptCandidate(String text, float confidence, int chantScore) {
         this.text = text;
         this.confidence = confidence;
         this.chantScore = chantScore;
      }
   }
}
