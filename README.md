# Wizardry Tales 3.1.1

Wizardry Tales is a magic mod for Electroblob's Wizardry with Chanting, magical races, progression systems, and optional offline voice casting.

- **Original creator:** ZettaSword
- **Current maintainer:** Konras
- **Minecraft:** 1.12.2
- **Forge:** 14.23.5.2859 (as pinned in this project's build)
- **Java:** 8
- **Original repository:** https://github.com/ZettaSword/WizardryTales

## Build

Use a Java 8 JDK. From this directory, build the reobfuscated mod jar with:

```powershell
.\gradlew.bat clean reobfJar --no-daemon --console plain
```

On macOS or Linux, use `./gradlew clean reobfJar --no-daemon --console plain`. The output is `build/libs/WizardryTales-3.1.1.jar`.

The build resolves dependencies from the Maven repositories declared in `build.gradle`; an internet connection is required unless they are already cached. ForgeGradle is declared as `3.+`, so the plugin version is resolved from the configured repository rather than pinned to a single patch release.

## Required mod dependencies

The project declares these Minecraft mod dependencies for development and runtime: Electroblob's Wizardry 4.3.11, Baubles, Potion Core 1.9 for 1.12.2, GeckoLib 1.12.2:3.0.31, Patchouli 1.0-23.6, Botania r1.10-364.4, ArtemisLib 1.0.6, PlayerMana 1.0.0, Vampirism, and Ancient Spellcraft. CurseMaven dependencies use the project and file IDs recorded in `gradle.properties`. The exact Forge and dependency coordinates are in `build.gradle` and `gradle.properties`.

Vosk and JNA are build-time voice-casting runtime dependencies that are flattened into the mod jar; they are not separate Minecraft mods. The offline voice model and third-party license notices are included under `src/main/resources`.

## License and credits

The project is distributed under GNU GPL version 3; see [LICENSE](LICENSE). Third-party code and bundled voice dependencies retain their notices; see [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) and `src/main/resources/VOICE-LICENSES.txt`. Contributor credits remain in `src/main/resources/mcmod.info`.

## Chanting mastery and counterplay

The Chanting Codex tracks knowledge separately from Affinity. The default gain is 2 Affinity for a completed challenge, 0.75 for the first successful use of a Codex feature, and 0.5 for a new combination of at least three features. At most 20 unique combinations grant Affinity by default. Repeating an already recorded feature or combination does not grant more while anti-grinding is enabled. All gains and the multiplier are configurable.

Ranks are Citizen (0%), Listener (20%), Chanter (40%), Practitioner (60%), Expert Chanter (80%), and Master Chanter (100%). Each Codex entry shows its unlock state, Affinity requirement, and attunement state. Advanced powers may require attunement. Change an attunement with `/chanting attune <power>`; the defaults allow two powers at the start and add one slot per 20 Affinity. Changing it costs 3 experience levels and starts a 30-minute cooldown. `/chanting status` shows your rank and active attunements. Operators can inspect or adjust another player's Affinity and attunements.

This update uses magical attunement rather than splitting a fixed dedication between Chanting and wand magic. Attunement fits the existing Codex progression and lets players specialize in advanced Chanting without taking away their wand-magic capability. It is a changeable gameplay commitment, not a permanent class or race choice.

Existing Codex unlocks and challenge records are kept. On first use of the new system, old challenge progress migrates to Affinity, while unlock-only progress is capped at 40% so a legacy fully unlocked Codex does not automatically become Master. Creative players can use the configured Affinity bypass. Account names and UUIDs do not grant Chanting privileges.

Server owners can configure Affinity thresholds, gains, attunement, Silence, anti-magic fields, and protection in the Chanting section of Forge config. Operators can use `/chanting status`, `/chanting affinity <player> [0-100]`, `/chanting mastery <player> [rank|value]`, and `/chanting attune <player> <power> <on|off>`.

Silentstone and the Silence effect provide counters that do not require Chanting. The Silence Obelisk suppresses supported chants in its configured field. The Spatial Anchor restricts magical transportation. The Nullification Shield absorbs supported hostile effects while raised and spends durability based on chant power. Anti-magic does not bypass the server's normal casting validation.

## Second Voice and administrator grants

Second Voice is an optional magical modifier with no identity-based grants. It is disabled by default. A server administrator must enable `Enable Second Voice` in the server's Chanting config and explicitly grant players access. Grants use player UUIDs in that save's world data, so they do not carry to a different world or server. Older saves do not automatically grant the ability to anyone.

Operators can run `/chanting secondvoice grant <player>`, `revoke <player>`, `list`, and `status <player>`. Authorized players can use the existing `second voice` chant modifier. By default, Second Voice only prevents mana consumption when `Second Voice infinite mana` is enabled. It does not bypass disabled powers, Silence, anti-magic, Silentstone, Spatial Anchors, targeting rules, or skill requirements. `Second Voice ignores strain` and `Second Voice ignores skill requirements` are separate, default-off server options; skill exemption still respects disabled powers and all other server restrictions. Optional legacy enhanced spell effects are controlled separately by `Second Voice enhanced spell effects`, also default off.

The former account-specific full skill tree is now an operator-managed save grant: `/chanting skilltree grant <player>`, `revoke <player>`, `list`, and `status <player>`. This grants all Wand Casting and Chanting ranks and can be removed at any time. The old account-specific unlock is not migrated. TesterPerks remain a cosmetic halo for testers and contributors; they grant no gameplay abilities or permissions. The `Default Tester Perk Element` config can optionally show a halo element to every player; leave it empty to retain the configured tester/contributor list.

Spatial Anchor's optional `Spatial Anchor blocks Forge teleport events` setting covers Forge's `EnderTeleportEvent` hook, including ender pearls and vanilla teleporting mobs; other mods using that hook may also be affected. `Spatial Anchor blocks dimension travel` checks an entity's starting position before a Forge dimension-travel event. These options are off by default. Chorus fruit and mod teleports that bypass these Forge hooks are not covered.

The Visual Effects config is applied immediately when changed in the client config screen. Disabling `Is Enabled?` now also suppresses the spell-cast particles that previously bypassed the circle settings.

## Optional offline voice casting

Players install only `WizardryTales-3.1.1.jar`. Hold **B** by default, speak one chant, and release. The mod includes the Vosk and JNA runtime libraries and the English speech model; on first use, it verifies and installs the model locally at `.minecraft/config/vosk-model-small-en-us-0.15`. Voice casting makes no network downloads. Dedicated servers do not load microphone or speech-recognition libraries.

You can select a different local Vosk model directory in Chanting Codex > Voice settings. If local model setup fails, text chanting and the Chanting Wheel remain available.

Voice preferences are stored client-side in `config/wizardry_tales_voice.properties`. Change the model path, microphone, confidence threshold, confirmation mode, saved chant shortcuts, and HUD in Voice settings. Audio recognition runs locally. Microphone capture starts only while the player holds the push-to-chant key or starts a one-shot device/phrase test; the HUD shows voice-casting activity. Audio is held in memory and is not saved or sent to the server. Only the recognized chant text is submitted to the normal server-authoritative Chanting parser. Continuous listening is not implemented. English is the initial Chanting language; the chosen local Vosk model supplies recognition language.

For short, familiar spoken aliases, edit `config/wizardry_tales_voice_triggers.txt`, one `spoken phrase = full chant` per line. For example, `bike = mana, shape me, apply speed` makes "bike" send that exact chant. Voice settings has a Trigger-only toggle; when enabled, only phrases in this file may cast. Vosk uses the phrase list as a recognition grammar when the selected model supports it, and the client still checks for an exact saved phrase before sending. The file stores text bindings only, never audio. Every mapped chant still goes through normal server validation.

Saved wheel slots accept `Name | chant text`. Old playlist files without names remain compatible. Spoken shortcuts use `Mana cast <Name>` in the selected playlist; names must be unique there. Vosk/JNA notices are in `src/main/resources/VOICE-LICENSES.txt`.

## Player disguises

Disguise names can use a skin texture already present in the server's online-player profile or profile cache. The mod does not contact Mojang to look up uncached skin profiles. If no cached texture exists, the disguise changes the displayed name and keeps the player's current skin.

## Build validation

Build the distributable jar with Java 8 using `./gradlew.bat clean reobfJar --no-daemon --console plain`. This packages the release classes and resources; it does not run the source self-checks or replace in-game verification. Microphone hardware, model loading on each operating system, and dedicated-server behavior still require runtime verification.
