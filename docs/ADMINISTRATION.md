# Server administration

Wizardry Tales settings are in the Forge config file config/WizardryTales-2.0+.cfg, under the Chanting category. Permission and full-skill-tree grants are stored by player UUID in that save's Overworld saved data. They persist across restarts of that save, are shared across its dimensions, and do not carry to a different world save or server.

## Second Voice

Second Voice requires both the server toggle and an explicit per-player grant.

| Configuration name | Default | Effect |
| --- | --- | --- |
| Enable Second Voice (enableSecondVoice) | false | Enables the Second Voice modifier; it does not grant players access. |
| Second Voice infinite mana (secondVoiceInfiniteMana) | true | Authorized Second Voice chants do not spend mana. |
| Second Voice ignores strain (secondVoiceIgnoreStrain) | false | If enabled, authorized Second Voice chants skip strain checks and strain increase. |
| Second Voice ignores skill requirements (secondVoiceIgnoreSkillRequirements) | false | If enabled, an authorized Second Voice chant can bypass skill-tree requirements only. |
| Second Voice enhanced spell effects (secondVoiceEnhancedSpellEffects) | false | Enables the optional enhanced effects for authorized Second Voice chants. |

Administrators with permission level 2 can manage grants:

    /chanting secondvoice grant <player>
    /chanting secondvoice revoke <player>
    /chanting secondvoice list
    /chanting secondvoice status <player>

Use the existing Chanting syntax, for example: mana, second voice, power 100 apply speed. If the feature is disabled or the player lacks a grant, the server rejects the modifier. The server checks authorization; a client-side change alone cannot grant access. Current Second Voice and full-tree checks use explicit saved grants, not based on hard-coded account-name or UUID allowlists.

By default, Second Voice only removes mana cost. The separate strain and skill settings default to false. Even when an exemption is enabled, Second Voice does not override disabled Chanting powers, Silence, anti-magic, Silentstone, Spatial Anchors, targeting rules, or other server validation. The enhanced-effects option is also separate and off by default.

## Skill tree and progression configuration

Relevant Chanting configuration labels include:

| Configuration name | Default | Purpose |
| --- | --- | --- |
| Magical skill tree enabled (skillTreeEnabled) | true | Enables the shared Wand Casting/Chanting skill tree. |
| Maximum skill point pool (skillPointPool) | 30 | Caps ordinary earned points; allowed range is 20–200. |
| Magical Experience base threshold (magicalExperienceBaseThreshold) | 500 | Base cost of the first Skill Point. |
| Magical Experience growth per point (magicalExperienceGrowthPerPoint) | 0.08 | Later thresholds use `base × (1 + growth × points)^2`. |
| Wand Magical Experience multiplier (wandMagicalExperienceMultiplier) | 1.0 | Scales progression from successful wand casts. |
| Chanting Magical Experience multiplier (chantingMagicalExperienceMultiplier) | 1.0 | Scales progression from successful Chants. |
| Magical Experience strain multiplier (magicalExperienceStrainMultiplier) | 2.0 | Adds actual Chant strain to its experience reward. |
| Magical Experience maximum per action (magicalExperienceMaximumPerAction) | 200 | Caps one successful action's reward. |
| Automated Magical Experience multiplier (automatedMagicalExperienceMultiplier) | 0.2 | Scales rewards from automated or sustained magic. |
| Automated Magical Experience per minute cap (automatedMagicalExperiencePerMinuteCap) | 150 | Limits aggregate automated progression per player. |
| Experience levels per skill point (legacySkillPointExperienceLevelsPerPoint) | 5 | Migration-only setting for older saves without an XP-earned point snapshot. |
| Unlinked portal lifetime (portalPendingLifetimeSeconds) | 300 | Seconds before an unfinished two-point portal is cancelled; clamped to 30–1800. |
| Maximum pending magical operations (pendingMagicMaximumOperations) | 128 | Global cap on saved pending operations; clamped to 1–256. |
| Portal endpoint chunk limit (portalEndpointChunkLimit) | 16 | Cap on linked portal endpoint chunks retained by the existing portal system. Pending endpoints do not request tickets. |
| Frozen entity damage multiplier (frozenEntityDamageMultiplier) | 1.5 | Multiplies damage received while a Chanting Freeze effect is active; clamped to 1–5. |
| Skill tree reset enabled (skillTreeResetEnabled) | true | Allows a player to refund purchased ranks. |
| Skill tree bypass enabled (skillTreeBypass) | true | Enables the separate creative-only bypass setting. |
| Skill tree bypass for creative (skillTreeBypassCreative) | false | If also enabled, Creative players bypass skill-tree requirements. |
| Skill node cost overrides (skillNodeCostOverrides) | empty | Optional node rank-cost overrides. |
| Skill node prerequisite overrides (skillNodePrerequisiteOverrides) | empty | Optional prerequisite overrides. |
| Chanting feature node overrides (chantingFeatureNodeRequirements) | empty | Optional feature-to-node mapping overrides. |

Administrators with permission level 2 can use the following /chanting commands:

    /chanting skilltree grant <player>
    /chanting skilltree revoke <player>
    /chanting skilltree list
    /chanting skilltree status <player>
    /chanting points <player>
    /chanting points <player> <amount>
    /chanting enable <feature|everything>
    /chanting disable <feature|everything>
    /chanting strain <player> <value|clear>
    /chanting strainimmunity <player> <true|false>

The full-tree grant grants all Wand Casting and Chanting ranks; it is stored for the current save and can be revoked. Points, strain, and strain immunity commands target online players, while grant commands can resolve players by their online or cached profile. /chanting points and /chanting status without a target are player-facing status commands. Players purchase nodes with /chanting skill <node_id> and reset their own allocation with /chanting reset.

## TesterPerks

TesterPerks are cosmetic visuals only and grant no gameplay abilities or permissions. Default Tester Perk Element can optionally display the cosmetic halo for every player; by default it is empty and the configured tester/contributor visuals remain limited to their configured identities. This cosmetic setting does not affect Second Voice or skill-tree access.
