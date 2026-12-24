# Changelog

## 3.1.3

### New features

- Added Magical Experience progression shared by Wand Casting and Chanting. Successful paid magic awards experience toward permanent Skill Points, independently of vanilla Minecraft XP.
- Added Master-level magical flight with powered gliding, braking, hovering, landing, and synchronized wing visuals.
- Added the `blend in` power, which disguises the caster as the visible block beneath them.
- Added two-cast portal pairing for manually selected endpoints, with independently stored portal planes and a persistent, expiring pending-operation record.
- Added sleeping-creature pickup and short-range magical transportation.
- Added configurable Magical Experience, frozen-entity damage, pending-operation, and portal settings.

### Reworked powers and improvements

- Expanded portal placement and traversal to use three-dimensional portal planes; free-space casts follow aim, while block-targeted casts use the targeted surface. The Codex documents the range and destination rules.
- Reworked Shield and Reflect as distinct defensive fields, Barricade to rearrange nearby physical blocks, and Locate to provide bounded directional tracking.
- Replaced Show Potions with Sleep. Telepathy remains the potion-effect inspection power, and saved `show potions` chants are reported as obsolete rather than converted.
- Renamed `illuminate` to `light`; increased power extends the illuminated area around its single visible light block. The old word remains a saved-chant alias.
- Extended Freeze to eligible entities, with a synchronized coating and configurable increased damage while frozen.
- Made multi-block Break work progressively and allowed Ignite to burn cobwebs.
- Updated the Chanting Codex, specialization and Magical Experience display, racial guide, color picker, and related visual effects.

### Compatibility and technical changes

- Kept the shared skill tree, point pool, feature requirements, and administrative grants; added one-time migration for existing progression without changing vanilla XP.
- Added dedicated-server packet and lifecycle handling for flight, Sleep, Blend In, portal operations, and related visuals.
- Kept external versioned voice packs discoverable without tying lookup to one release filename.
- Updated project, mod metadata, and build output version to 3.1.3.

### Validation

- The clean Java 8 `clean reobfJar` build completed successfully. This confirms compilation and JAR generation, not in-game or dedicated-server behavior.
- `testClasses` also compiled successfully; the self-test programs were not executed.

### Known issues requiring in-game verification

- Fly still needs follow-up for reported W-boost and landing-pose/shaking behavior.
- Barricade restoration needs follow-up; moved blocks were reported left floating after the effect expired.
- Sleep portal handoff needs follow-up; carried mobs were reported left behind or visibly shaking after portal travel.
