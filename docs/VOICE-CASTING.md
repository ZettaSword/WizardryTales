# Optional offline voice casting

Voice casting is optional and runs on the Minecraft client. The release JAR contains Vosk 0.3.45, JNA 5.7.0, and a bundled small US-English Vosk model. When voice casting is enabled, the client verifies and extracts the model archive to config/vosk-model-small-en-us-0.15 by default on its first in-world tick. This background initialization does not open the microphone. This is local setup; the code opens bundled or locally supplied model files and does not download the recognition runtime or model from a speech service.

## Enable and use

Voice casting is enabled in client settings by default. Open the Chanting Codex and choose Voice settings to disable it or change preferences. The default push-to-chant key is B and can be rebound in Minecraft Controls. While a world is open and no GUI is active, holding the key starts microphone capture; releasing it stops capture and finalizes recognition. Disabling voice casting in Voice settings prevents this input handler from starting capture.

Trigger-only mode is enabled by default. Add a binding to config/wizardry_tales_voice_triggers.txt, one spoken phrase = full chant entry per line, then speak the saved phrase. The Chanting Codex's Voice settings can manage the bindings. If trigger-only mode is turned off, recognized speech is normalized as a chant instead. Every submitted chant still uses the normal server-side Chanting parser and validation.

Voice settings are stored locally in config/wizardry_tales_voice.properties. The model directory and microphone can be selected in Voice settings. If confirmation mode is enabled, use the configured confirmation or cancel keys before a pending chant is submitted. Named Chant Wheel slots can also be selected by voice with cast Name or Mana cast Name.

## Microphone and data handling

The voice key handler only listens for push-to-chant input when a player is in a world, no screen is open, and voice casting is enabled. Loading or extracting the offline model in the background does not open the microphone. Microphone capture begins when the push-to-chant worker opens the selected input device and ends on key release, cancellation, or capture failure.

The device and phrase tests are separately started by the player. The microphone-level test captures for about 0.7 seconds. A saved-phrase recognition test captures for up to 4 seconds and reports a match; it does not cast the result.

Audio is read into transient memory buffers and passed to the local Vosk recognizer. The voice-casting source does not write microphone audio to a file or send PCM audio to the server. When a chant is recognized, its text is sent to the current Minecraft server through the normal chat submission path for authoritative validation. The client also sends small voice-animation status/intensity updates for presentation; these are not audio or transcripts. The reviewed voice code contains no speech-recognition web service or model downloader. This statement is based on source inspection, not network packet capture.

Dedicated servers use the common proxy and do not initialize client microphone capture or the client Vosk recognizer. The Vosk/JNA classes are bundled in the universal mod JAR for client use.

## Recognition limits and licenses

The included model is small US English. Other local Vosk model directories can be selected, but recognition quality and compatibility depend on that model. When voice setup fails, text chanting and the Chanting Wheel remain usable.

Vosk and JNA license details are preserved in src/main/resources/VOICE-LICENSES.txt and src/main/resources/META-INF/licenses/.