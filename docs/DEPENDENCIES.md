# Dependencies and build versions

This list separates what the published mod requires at runtime from compatibility integrations and source-build artifacts. The runtime requirements below follow Wizardry Tales' Forge mod metadata; Gradle dependencies are not automatically runtime requirements.

## Required at runtime

| Requirement | Minimum |
| --- | --- |
| Minecraft | 1.12.2 |
| Minecraft Forge | 14.23.5.2847 |
| Electroblob's Wizardry | 4.3.11 |
| Baubles | 1.5.2 |
| GeckoLib | 3.0.3 |
| Patchouli | 1.0-23.6 |
| Potion Core | 1.9 |
| ArtemisLib | 1.0.6 |
| Java | 8 |

## Optional compatibility integrations

| Mod | Runtime declaration or version information |
| --- | --- |
| Botania | Optional; metadata requires r1.10-364 or newer when present. Source build uses r1.10-364.4. |
| Player Mana | Optional; metadata requires 1.0.0 or newer when present. Source build uses 1.0.0. |
| Vampirism | Optional integration; no minimum version is declared in Wizardry Tales mod metadata. |
| Ancient Spellcraft | Optional integration; no minimum version is declared in Wizardry Tales mod metadata. |
| Real First Person 2 (rfp2) | Optional compatibility; no minimum version is declared. |
| RealRender (realrender) | Optional compatibility; no minimum version is declared. |

The Gradle build still declares compile artifacts for optional integrations so their compatibility code can be compiled. Current CurseMaven project/file coordinates are in gradle.properties and build.gradle; the source build uses Vampirism file ID 2890062 and Ancient Spellcraft file ID 5236964. These development dependencies do not make those mods mandatory at runtime.

## Source build and bundled voice libraries

- Java 8 JDK and the included Gradle 4.9 wrapper.
- ForgeGradle is declared as 3.+ and resolved to 3.0.197 by the latest local buildEnvironment resolution recorded during the documentation review. The declaration is dynamic, so future dependency resolution may select a different 3.x release.
- The Minecraft development artifact is Forge 1.12.2-14.23.5.2859, with mappings snapshot 20171003-1.12.
- The required mod compile artifacts and versions are declared in build.gradle and gradle.properties. These include Electroblob's Wizardry 4.3.11, Potion Core 1.9, GeckoLib 3.0.31, Patchouli 1.0-23.6, Botania r1.10-364.4, ArtemisLib 1.0.6, and Player Mana 1.0.0. Baubles, Vampirism, and Ancient Spellcraft are pinned by their CurseMaven project/file IDs.
- Vosk 0.3.45 and JNA 5.7.0 are pulled by the voiceRuntime configuration and flattened into the release mod JAR; they are not separate Minecraft mods.
- The bundled Vosk English model is installed locally by the client. Voice model and library notices are in src/main/resources/VOICE-LICENSES.txt and src/main/resources/META-INF/licenses/.

The Forge runtime minimum (14.23.5.2847) is distinct from the Forge artifact used for source development (14.23.5.2859). Pinning the dynamic ForgeGradle declaration would improve build reproducibility, but no build configuration change was made during this documentation review.