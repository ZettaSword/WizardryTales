# Wizardry Tales 3.1.3

Wizardry Tales is a Minecraft 1.12.2 magic mod built around Electroblob's Wizardry. It adds Chanting, magical races, Wand Casting and Chanting specialization, magical strain, and optional offline voice casting.

- **Original creator:** ZettaSword
- **Current maintainer:** Konras
- **Minecraft:** 1.12.2
- **Forge runtime minimum:** 14.23.5.2847
- **Java:** 8
- **Repository:** https://github.com/ZettaSword/WizardryTales (development branch: 1.12.2-development)

## Features

- Chanting powers, shapes, parameters, conditions, arrays, sigils, beams, inscriptions, telepathy, telekinesis, aim-oriented portals, barricades, magical flight, and creature sleep/transport.
- A shared Wand Casting and Chanting skill tree with Magical Experience progression, specialization, and hybrid builds. Vanilla Minecraft XP is independent.
- Reworked Shield, Reflect, Locate, and Barricade powers; Light, Sleep, Fly, and Blend In are documented in the [Chanting progression guide](docs/CHANTING-PROGRESSION.md).
- Magical races, mana, strain, anti-magic mechanics, and progression.
- Optional offline, client-side voice casting.
- `disguise as` display disguises that can optionally retrieve a target's public skin after player consent, plus the `blend in` block disguise.

## Installation and dependencies

Install the Wizardry Tales 3.1.3 JAR and Minecraft Forge 1.12.2. Forge 14.23.5.2847 or later is the runtime minimum declared in mod metadata; the source build uses 14.23.5.2859. The following mods are required by the mod metadata:

| Required mod | Minimum version |
| --- | --- |
| Electroblob's Wizardry | 4.3.11 |
| Baubles | 1.5.2 |
| Potion Core | 1.9 |
| GeckoLib | 3.0.3 |
| Patchouli | 1.0-23.6 |
| ArtemisLib | 1.0.6 |

Optional compatibility integrations include Botania, Player Mana, Vampirism, Ancient Spellcraft, Real First Person 2 (rfp2), and RealRender (realrender). They are not listed as required runtime dependencies by Wizardry Tales. Their declared version bounds and source-build artifacts are documented in [Dependencies and build versions](docs/DEPENDENCIES.md).

The release JAR bundles Vosk 0.3.45 and JNA 5.7.0 for optional voice casting; these are Java libraries, not Minecraft mods. The Vosk English model is bundled as a resource. When voice casting is enabled, the client initializes it asynchronously on the first in-world tick; this does not open the microphone. See [Voice casting](docs/VOICE-CASTING.md) and the retained license notices.

## Chanting and progression

The Chanting Codex is an encyclopedia: its entries remain readable, while the skill tree and server settings determine what can be used. Wand Casting and Chanting spend from one shared point pool. Successful, paid magic earns Magical Experience toward permanent Skill Points; vanilla experience is not used. Players can specialize in one branch or split points for a hybrid build. The default 30-point pool is enough to complete either 30-point branch, but not both. See [Chanting progression and power behavior](docs/CHANTING-PROGRESSION.md) and [server administration](docs/ADMINISTRATION.md).

Affinity, Codex challenges, and magical attunement are retired systems. Old Affinity data is converted once during save migration; it is not an active progression currency. See [Chanting progression](docs/CHANTING-PROGRESSION.md).

## Administrator controls

Second Voice is disabled by default and requires both a server configuration toggle and an explicit administrator grant. Administrator grants for Second Voice and full skill trees are saved per world/server save. Configuration names, defaults, command syntax, and restrictions are in [Administration](docs/ADMINISTRATION.md).

TesterPerks remain available as cosmetic-only visuals; they do not grant gameplay abilities.

The `disguise as` power changes the displayed name without changing the player's account identity or UUID. Mojang skin lookups are off by default. A player can opt in for the current world with `/chanting skinlookup allow`; lookup details and revocation are in [Disguise skin lookup](docs/DISGUISE-SKINS.md).

`mana, blend in` makes the caster look like the visible block beneath them. The appearance updates as they walk onto different block types and ends when its `duration` expires, they leave anti-magic, or they use `undo magic`.

## Optional offline voice casting

Voice casting runs on the client with the bundled Vosk runtime and model. The microphone is used only while push-to-chant is held or during a player-started microphone or phrase test. PCM audio is processed locally and is not written to an audio file or sent to the game server. The recognized chant text is submitted to the current Minecraft server for normal validation. Details and setup steps are in [Voice casting](docs/VOICE-CASTING.md).

## Building from source

Use a Java 8 JDK. The Gradle wrapper is Gradle 4.9. From the project root, build the release JAR with:

    .\gradlew.bat clean reobfJar --no-daemon --console plain

On macOS or Linux:

    ./gradlew clean reobfJar --no-daemon --console plain

The output is build/libs/WizardryTales-3.1.3.jar. The build targets Forge 1.12.2-14.23.5.2859; this is newer than the minimum Forge version declared for runtime. ForgeGradle 3.0.197 is pinned to keep plugin resolution reproducible.

For client development, put the runtime mod jars in `run/mods` before running `.\gradlew.bat runClient --no-daemon --console plain`. The mod source is loaded directly by ForgeGradle, so do not put the built WizardryTales JAR in `run/mods`.

Gradle downloads the development dependencies declared in build.gradle and gradle.properties. Internet access is needed unless the artifacts are already cached.

## License and credits

Wizardry Tales retains its GNU General Public License version 3 terms in [LICENSE](LICENSE). Third-party notices and license texts remain in [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md), THIRD-PARTY-LICENSES/, and src/main/resources/VOICE-LICENSES.txt.

Credits recorded in mcmod.info include JadenR for textures; Lord of Ashes for structures; i love you579 and Elso for spell ideas; and Konras for spell ideas and testing. The original creator is ZettaSword, and the current maintainer is Konras. The source metadata remains the reference for the complete original acknowledgements.

## A note on development

I use AI to help bring my ideas to life through code. I design the mechanics, test new features and decide how everything should work in-game.

## Known limitations

- The bundled voice model is for English recognition. Voice casting is optional; text casting and the Chanting Wheel do not depend on microphone access.
- Optional mod integrations depend on the presence and compatibility of those mods.
- Documentation and source review do not replace in-game testing on each supported mod combination.
