# Disguise skins and Mojang lookup consent

The Chanting power `disguise as <name>` changes the visible display name while leaving the player's authenticated profile and UUID unchanged. Wizardry Tales first checks profiles already available to the server. If no target skin is locally available, the disguise still applies with the caster's current skin.

## Optional Mojang lookup

External lookup is off by default. Each player can enable or revoke consent for the current world save:

    /chanting skinlookup allow
    /chanting skinlookup deny
    /chanting skinlookup status
    /chanting skinlookup info

These commands are player-specific and do not require operator permission. Consent is saved by player UUID in that world's save data and applies across that save's dimensions. It does not carry to a different world or server.

When a player has opted in and casts a disguise for a name with no local skin profile, the server sends that selected target name to Mojang's public profile endpoint at `https://api.mojang.com/users/profiles/minecraft/<name>`, then requests public texture properties from `https://sessionserver.mojang.com/session/minecraft/profile/<uuid>?unsigned=false`. The server's network address is visible to Mojang. Wizardry Tales sends no Minecraft login or session token. No request is made before the player opts in. These URLs are fixed in the mod; server configuration does not supply endpoints.

Requests run asynchronously with short timeouts, a bounded queue and a small in-memory cache. The disguise name applies immediately; if Mojang returns a signed public skin, the client appearance updates when the response arrives. If the profile has no public skin, the service is unavailable, or the queue is full, the player's current skin remains. Revoke consent with `/chanting skinlookup deny`; any pending response is ignored after revocation.

To use it:

1. Run `/chanting skinlookup info` to review the data flow.
2. Run `/chanting skinlookup allow` in the world where you want to enable it.
3. Cast, for example, `mana, disguise as Notch`.
4. The display name changes immediately. The public skin appears after the lookup succeeds; a first lookup can take a moment.

This feature looks up a public Minecraft profile by its current name. It cannot retrieve skins for names that do not resolve to a public Java Edition profile, and the API may be unavailable or rate-limited.
