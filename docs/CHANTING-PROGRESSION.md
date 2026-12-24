# Chanting progression

## The Codex and skill tree

The Chanting Codex documents powers, shapes, parameters, conditions, filters, and examples. Entries remain readable even when a player has not met the relevant skill requirement. The Codex shows whether a feature is available, requires specialization, or is disabled by server configuration.

Capability and specialization come from two branches in one shared skill-point pool:

- **Wand Casting** improves wand mana cost, charge-up time, potency, and cooldown through ranked nodes.
- **Chanting** unlocks capability tiers and provides ranks that improve chant mana cost, potency, and strain efficiency.
- **Hybrid builds** split the same points across both branches.

The default point pool is 30. Each complete branch costs 30 points at default node costs. The server can change the pool, node costs, prerequisites, and feature-to-node requirements.

## Earning points

Wand Casting and Chanting award **Magical Experience** for successful actions that consume mana. Wand spells contribute from their adjusted mana cost. Chants also contribute from the strain actually generated, with higher difficulty and workload reflected in the reward. At the defaults, the cost of the next point is `ceil(500 × (1 + 0.08 × points already earned)^2)`. A shared, gradually increasing threshold awards each permanent Skill Point. Spending vanilla experience on enchanting or repairs never changes Magical Experience or earned points.

The skill screen shows total Magical Experience, progress toward the next point, earned points, and unspent points. Reaching the configured Maximum skill point pool (default 30; configurable from 20 to 200) stops further progression. Creative casts, failed actions, free casts, and replicated spell events do not award progression. Arrays, sigils, inscriptions, condition casts, and sustained magic receive reduced rewards with a configurable per-minute cap.

Administrators can set a player's earned point total with /chanting points <player> <amount>. That command adjusts Magical Experience and the administrative bonus as needed; it never changes vanilla experience. Administrator-granted full skill trees are separate from ordinary point progression. Skill resets refund ranks without charging vanilla experience.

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

Players buy a rank with /chanting skill <node_id>. Use /chanting status to see current point totals and branch spending. Reset ranks from the skill screen or with /chanting reset; resets can be disabled by the server.

## Legacy saves

Older player data is migrated once. Saved earned and spent points, administrator bonuses, and node selections are retained. The XP-derived portion is converted to the corresponding Magical Experience threshold, including its saved partial progress where available. Migration never consumes or modifies vanilla experience and does not award duplicate points. Affinity and attunement are not active mechanics; old affinity data is converted only for saves that have no existing earned-point record.

## Portal casting

Portals placed against a block use the struck face as their plane; free-space placement follows the caster's aim. The saved plane normal and local up direction allow vertical, horizontal, and diagonal portal surfaces, and each end in a manually paired portal keeps its own orientation. Existing coordinate and `portal dim` casts remain standalone.

To connect two manually selected locations, cast `mana, portal` at the first location, then cast it again at the second. The first endpoint appears as an unlinked, non-traversable portal while the operation is pending. Other chants can be used between the two casts. The operation belongs to the caster and expires after the configured Unlinked portal lifetime. `undo magic` on its endpoint cancels the operation and removes that endpoint. When the two casts choose different sizes or durations, the pair uses the smaller size and shorter active duration; active duration begins when pairing succeeds. The Maximum pending magical operations setting limits server-wide saved operations.

## Defensive and utility powers

- **Shield** absorbs compatible projectiles, intercepts hostile beam pulses, and reduces supported incoming damage. `power` sets the reduction strength and `duration` controls the field lifetime. When Shield and Reflect overlap, Reflect gets the first chance to redirect a compatible projectile; Shield absorbs projectiles Reflect cannot redirect and still reduces other supported damage.
- **Reflect** changes the velocity of supported incoming projectiles and keeps the original projectile. It does not duplicate the projectile or apply a damage effect to its shooter. Hostile Chanting beam pulses are intercepted at the protected target before their power dispatch; the current Beam system represents each channel as repeated target pulses rather than a persistent ray entity, so those pulses do not re-target a second entity after reflection.
- **Barricade** moves eligible nearby physical blocks into a temporary wall or enclosure. `size` sets the layout, `range` bounds the material search, `power` caps block hardness, and `duration` sets the maintained time. Entity-targeted casts preflight and build all four sides together; if eligible blocks or safe destinations are insufficient, they leave the world unchanged and report the failure. Containers, tile entities, liquids, unbreakable blocks, protected blocks, and positions occupied by entities are excluded. Tracked blocks return to an empty original position on expiry or cancellation; if that position was filled, a nearby empty location is tried without replacing a block. This can leave restoration pending while nearby positions are obstructed or chunks are unloaded.
- **Locate** searches only the selected `range`, then gives an approximate compass direction and distance at most once per second until `duration` expires. Entity tracking uses already-loaded entities; player tracking is limited to connected players in the same dimension. Biome lookup uses the biome provider without requesting portal-style chunk tickets. `power` improves the distance bands.
- **Sleep** disables a supported creature's ordinary AI while gravity continues. Damage, expiry, anti-magic, `undo magic`, death, or a disabled Chanting power ends the effect and restores the saved AI, gravity, and orientation. Right-click a sleeping creature with an empty main hand to carry it at a collision-checked position in front of you; right-click again to release it. Carried entities are not copied. Portal handoff attempts to move a carried creature with its owner; this path still needs in-game verification.

The removed **Show Potions** power is not converted into Sleep. Existing chants that still contain `show potions` are rejected with an edit-the-saved-chant message so voice aliases, inscriptions, arrays, and other saved data are not silently changed. Telepathy remains the potion-effect inspection power.

## Flight and visual powers

- **Fly** is a Master-level power for the caster or an aimed player. `duration` sets the effect lifetime and `power` sets the speed limit. Walk normally on the ground; Space takes off. While airborne, W adds propulsion, releasing W preserves glide momentum, S brakes toward a hover, A/D strafe, and Space/Shift control altitude. The wings use the player's selected Chanting color. Landing does not end the effect; another Space press can take off again before the duration expires.
- **Light** creates one visible Wizardry magic-light block. Higher `power` extends the illuminated area with invisible temporary support lights, and `duration` controls cleanup. The old `illuminate` word remains a compatibility alias for saved chants.
- **Blend In** makes the caster resemble the visible block beneath them. It follows the surface as the player walks and ends on expiry, anti-magic, or `undo magic`.
- **Freeze** can hold eligible entities as well as coat blocks. Frozen entities remain damageable and take the configured frozen-entity damage multiplier; the coating is synchronized to clients. `undo magic`, expiry, or anti-magic removes the effect.
- **Break** processes multi-block targets over time instead of removing the entire selection in one burst. **Ignite** can burn cobwebs as well as ignite compatible targets.

For `break`, `color`, `disguise`, and `disarm`, the generic geometric chant overlay is suppressed; their gameplay result remains visible through the affected block, entity, or power-specific effect.

## Known issues requiring in-game verification

- Fly has reported W-boost and landing-pose/shaking issues.
- Barricade has left moved blocks floating after expiration in a reported test; restoration needs another check.
- Carried sleeping mobs have been reported left behind or visibly shaking after portal travel.

The Java build does not validate these gameplay behaviors. Recheck them in the development client and on a dedicated server before treating them as resolved.
