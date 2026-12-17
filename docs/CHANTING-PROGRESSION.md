# Chanting progression

## The Codex and skill tree

The Chanting Codex documents powers, shapes, parameters, conditions, filters, and examples. Entries remain readable even when a player has not met the relevant skill requirement. The Codex shows whether a feature is available, requires specialization, or is disabled by server configuration.

Capability and specialization come from two branches in one shared skill-point pool:

- **Wand Casting** improves wand mana cost, charge-up time, potency, and cooldown through ranked nodes.
- **Chanting** unlocks capability tiers and provides ranks that improve chant mana cost, potency, and strain efficiency.
- **Hybrid builds** split the same points across both branches.

The default point pool is 30. Each complete branch costs 30 points at default node costs. The server can change the pool, node costs, prerequisites, and feature-to-node requirements.

## Earning points

By default, players earn one skill point for every five **current experience levels**. The interval is configurable with the configuration name Experience levels per skill point. It is not based on the highest level ever reached: spending levels can reduce the XP-earned points and the number available for future purchases. Already purchased ranks are not automatically removed by losing levels.

The pool is capped by Maximum skill point pool (default 30; configurable from 20 to 200). Administrators can set a player's earned point total with /chanting points <player> <amount>. Administrator-granted full skill trees are separate from ordinary point progression.

## Node requirements and purchases

Each node displays its cost, current rank, maximum rank, and prerequisites in the Magical Specialization screen opened from the Codex. Nodes form a progression: later Wand Casting nodes depend on earlier ranks; the Chanting capability nodes progress from Foundation to Practice, Expertise, and Mastery. Feature difficulty maps to a required Chanting node by default:

| Codex difficulty | Default skill requirement |
| --- | --- |
| Novice | None |
| Apprentice | Chanting Foundation |
| Adept | Chanting Practice |
| Expert | Chanting Expertise |
| Master | Chanting Mastery |

Server configuration can override feature requirements. The central server-side Chanting checks enforce skill requirements as well as disabled-feature settings and other restrictions. The optional Second Voice skill exemption is separately configured and never enables a feature disabled by the server.

Players buy a rank with /chanting skill <node_id>. Use /chanting status to see current point totals and branch spending. Reset ranks from the skill screen or with /chanting reset; resets can be disabled or given an XP-level cost by the server.

## Legacy saves

Affinity and attunement are not active mechanics in this version. During the one-time migration of older player data, legacy Affinity or retired Codex challenge progress is converted into initial earned skill points. Legacy attunement state is retired. The migration does not make the old progression systems active again.