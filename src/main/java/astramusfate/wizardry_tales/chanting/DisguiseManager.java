package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketDisguise;
import astramusfate.wizardry_tales.data.DisguiseSkinConsentData;
import astramusfate.wizardry_tales.WizardryTales;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.SPacketPlayerListItem;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.PlayerList;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Applies a valid Minecraft player name and reuses a matching cached skin when available.
 */
@Mod.EventBusSubscriber
public final class DisguiseManager {
    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static final Pattern VALID_MOJANG_ID = Pattern.compile("[0-9a-fA-F]{32}");
    private static final String MOJANG_PROFILE_ENDPOINT = "https://api.mojang.com/users/profiles/minecraft/";
    private static final String MOJANG_SESSION_ENDPOINT = "https://sessionserver.mojang.com/session/minecraft/profile/";
    private static final int MAX_RESPONSE_BYTES = 64 * 1024;
    private static final long FAILED_LOOKUP_COOLDOWN_MS = 60_000L;
    private static final Map<UUID, String> DISGUISED_NAMES = new ConcurrentHashMap<>();
    private static final Map<String, Property> MOJANG_TEXTURE_CACHE = Collections.synchronizedMap(
            new LinkedHashMap<String, Property>(32, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Property> eldest) {
                    return size() > 256;
                }
            });
    private static final Map<String, Long> LOOKUP_RETRY_AFTER = Collections.synchronizedMap(
            new LinkedHashMap<String, Long>(32, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Long> eldest) {
                    return size() > 256;
                }
            });
    private static final ConcurrentMap<MinecraftServer, ConcurrentMap<String, PendingLookup>> PENDING_LOOKUPS =
            new ConcurrentHashMap<>();
    private static final ThreadPoolExecutor PROFILE_LOOKUP_EXECUTOR = new ThreadPoolExecutor(
            1, 1, 0L, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(16), runnable -> {
                Thread thread = new Thread(runnable, "WizardryTales-MojangSkinLookup");
                thread.setDaemon(true);
                return thread;
            }, new ThreadPoolExecutor.AbortPolicy());

    private DisguiseManager() {
    }

    /**
     * Checks the account's original name, even while the player is disguised.
     */
    public static boolean hasOriginalUsername(EntityPlayer player, String name) {
        if (player == null || name == null) return false;
        GameProfile profile = player.getGameProfile();
        return profile != null && profile.getName() != null && profile.getName().equalsIgnoreCase(name);
    }

    /** Applies a client-side display-name override without changing the entity profile or UUID. */
    public static void setClientDisplayName(UUID playerId, String name, boolean active) {
        if (playerId == null) return;
        if (active && name != null && !name.isEmpty()) DISGUISED_NAMES.put(playerId, name);
        else DISGUISED_NAMES.remove(playerId);
    }

    public static void registerLogoutHandler() {
        FMLCommonHandler.instance().bus().register(new LogoutHandler());
    }

    private static void restoreSkinOnLogin(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        MinecraftServer server = player.getServerWorld().getMinecraftServer();
        if (server == null) return;

        UUID playerId = player.getUniqueID();
        DISGUISED_NAMES.remove(playerId);
        player.setCustomNameTag("");

        try {
            GameProfile originalProfile = player.getGameProfile();
            Collection<Property> textures = originalProfile.getProperties().get("textures");
            Property texture = textures == null || textures.isEmpty() ? null : textures.iterator().next();
            if (texture != null) {
                server.getPlayerList().sendPacketToAllPlayers(new SPacketPlayerListItem(
                        SPacketPlayerListItem.Action.REMOVE_PLAYER, player));
                server.getPlayerList().sendPacketToAllPlayers(new SPacketPlayerListItem(
                        SPacketPlayerListItem.Action.ADD_PLAYER, player));
            }
            PacketMagic.net.sendToAll(new PacketDisguise(player.getEntityId(), playerId,
                    originalProfile.getName() == null ? player.getName() : originalProfile.getName(), texture,
                    true, false));
        } catch (Exception exception) {
            WizardryTales.log.warn("Could not refresh the player's original skin after login.", exception);
        }
    }

    public static boolean disguise(EntityPlayerMP player, String name) {
        if (player == null || name == null || !VALID_NAME.matcher(name).matches()) return false;
        MinecraftServer server = player.getServerWorld().getMinecraftServer();
        if (server == null) return false;

        Property texture = null;
        try {
            texture = findCachedTexture(server, name);
        } catch (Exception ignored) {
            // Continue with the caster's current skin if the local profile cache is unavailable.
        }
        boolean foundMatchingSkin = texture != null;
        try {
            if (texture == null) {
                texture = firstTexture(findCachedProfile(server, name));
                foundMatchingSkin = texture != null;
            }
        } catch (Exception ignored) {
            // A name does not need to belong to an online or premium account.
            // In that case the disguise keeps the caster's current skin.
        }

        if (texture == null) texture = firstTexture(player.getGameProfile());
        boolean consented = false;
        if (!foundMatchingSkin) {
            DisguiseSkinConsentData consent = DisguiseSkinConsentData.get(server);
            consented = consent != null && consent.hasConsent(player.getUniqueID());
        }

        try {
            UUID playerId = player.getUniqueID();
            DISGUISED_NAMES.put(playerId, name);
            player.setCustomNameTag(name);
            PacketMagic.net.sendToAll(new PacketDisguise(player.getEntityId(), playerId,
                    name, texture, true, true));
            if (foundMatchingSkin) {
                player.sendMessage(new TextComponentString("Display disguise set to " + name
                        + " using that account's skin. Your account identity is unchanged."));
            } else if (consented) {
                if (requestMojangSkin(server, player, name)) {
                    player.sendMessage(new TextComponentString("Display name changed to " + name
                            + "; requesting its public skin from Mojang. Your current skin remains until the lookup completes."));
                } else {
                    player.sendMessage(new TextComponentString("Display name changed to " + name
                            + "; a skin lookup could not be started right now, so your current skin is used."));
                }
            } else {
                player.sendMessage(new TextComponentString("Display name changed to " + name
                        + "; no local skin is available, so your current skin is used. To allow this world to request the target's public skin from Mojang, use /chanting skinlookup allow. Your account identity is unchanged."));
            }
            return true;
        } catch (Exception exception) {
            WizardryTales.log.error("Failed to apply a player disguise.", exception);
            return false;
        }
    }

    private static GameProfile findCachedProfile(MinecraftServer server, String name) {
        EntityPlayerMP onlinePlayer = server.getPlayerList().getPlayerByUsername(name);
        return onlinePlayer == null
                ? server.getPlayerProfileCache().getGameProfileForUsername(name)
                : onlinePlayer.getGameProfile();
    }

    private static Property findCachedTexture(MinecraftServer server, String name) {
        Property texture = MOJANG_TEXTURE_CACHE.get(name.toLowerCase(java.util.Locale.ROOT));
        return texture != null ? texture : firstTexture(findCachedProfile(server, name));
    }

    private static Property firstTexture(GameProfile profile) {
        if (profile == null) return null;
        Collection<Property> textures = profile.getProperties().get("textures");
        return textures == null || textures.isEmpty() ? null : textures.iterator().next();
    }

    private static boolean requestMojangSkin(MinecraftServer server, EntityPlayerMP player, String name) {
        String cacheKey = name.toLowerCase(java.util.Locale.ROOT);
        Long retryAfter = LOOKUP_RETRY_AFTER.get(cacheKey);
        if (retryAfter != null && retryAfter > System.currentTimeMillis()) return false;

        ConcurrentMap<String, PendingLookup> serverLookups = PENDING_LOOKUPS.computeIfAbsent(server,
                ignored -> new ConcurrentHashMap<>());
        PendingLookup pending = serverLookups.get(cacheKey);
        if (pending != null) return pending.add(player.getUniqueID());

        PendingLookup created = new PendingLookup();
        created.add(player.getUniqueID());
        PendingLookup existing = serverLookups.putIfAbsent(cacheKey, created);
        if (existing != null) return existing.add(player.getUniqueID());

        try {
            PROFILE_LOOKUP_EXECUTOR.execute(() -> {
                Property result = null;
                try {
                    result = lookupMojangTexture(name);
                } catch (Exception ignored) {
                    // Fail closed to the player's current skin; never block gameplay on an external lookup.
                }
                if (result != null) MOJANG_TEXTURE_CACHE.put(cacheKey, result);
                else LOOKUP_RETRY_AFTER.put(cacheKey, System.currentTimeMillis() + FAILED_LOOKUP_COOLDOWN_MS);

                Property resolved = result;
                try {
                    server.addScheduledTask(() -> completeMojangLookup(server, cacheKey, name, resolved));
                } catch (RuntimeException ignored) {
                    removePendingLookup(server, cacheKey, created);
                }
            });
            return true;
        } catch (RejectedExecutionException exception) {
            removePendingLookup(server, cacheKey, created);
            return false;
        }
    }

    private static Property lookupMojangTexture(String name) throws Exception {
        // The name is constrained to ASCII letters, digits and underscore by VALID_NAME.
        String profileJson = readMojangResponse(MOJANG_PROFILE_ENDPOINT + name, true);
        if (profileJson == null || profileJson.isEmpty()) return null;

        JsonObject profile = new JsonParser().parse(profileJson).getAsJsonObject();
        JsonElement idValue = profile.get("id");
        if (idValue == null || !idValue.isJsonPrimitive()) return null;
        String id = idValue.getAsString();
        if (!VALID_MOJANG_ID.matcher(id).matches()) return null;

        String sessionJson = readMojangResponse(MOJANG_SESSION_ENDPOINT + id + "?unsigned=false", false);
        if (sessionJson == null || sessionJson.isEmpty()) return null;
        JsonObject sessionProfile = new JsonParser().parse(sessionJson).getAsJsonObject();
        JsonArray properties = sessionProfile.getAsJsonArray("properties");
        if (properties == null) return null;
        for (JsonElement element : properties) {
            if (!element.isJsonObject()) continue;
            JsonObject property = element.getAsJsonObject();
            if (!property.has("name") || !"textures".equals(property.get("name").getAsString())) continue;
            if (!property.has("value") || !property.has("signature")) return null;
            String value = property.get("value").getAsString();
            String signature = property.get("signature").getAsString();
            if (value.isEmpty() || value.length() > 16_384 || signature.isEmpty() || signature.length() > 4_096) {
                return null;
            }
            return new Property("textures", value, signature);
        }
        return null;
    }

    private static String readMojangResponse(String endpoint, boolean allowNoContent) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(3500);
        connection.setReadTimeout(3500);
        connection.setInstanceFollowRedirects(false);
        connection.setUseCaches(false);
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("User-Agent", "WizardryTales/3.1.3 Minecraft/1.12.2");
        try {
            int status = connection.getResponseCode();
            if (allowNoContent && status == HttpURLConnection.HTTP_NO_CONTENT) return null;
            if (status != HttpURLConnection.HTTP_OK) return null;
            try (InputStream input = connection.getInputStream();
                 ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                int total = 0;
                int read;
                while ((read = input.read(buffer)) != -1) {
                    total += read;
                    if (total > MAX_RESPONSE_BYTES) return null;
                    output.write(buffer, 0, read);
                }
                return new String(output.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally {
            connection.disconnect();
        }
    }

    private static void completeMojangLookup(MinecraftServer server, String cacheKey, String requestedName,
                                               Property texture) {
        ConcurrentMap<String, PendingLookup> lookups = PENDING_LOOKUPS.get(server);
        PendingLookup pending = lookups == null ? null : lookups.remove(cacheKey);
        if (lookups != null && lookups.isEmpty()) PENDING_LOOKUPS.remove(server, lookups);
        if (pending == null) return;

        for (UUID playerId : pending.complete()) {
            EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(playerId);
            if (player == null || !requestedName.equalsIgnoreCase(DISGUISED_NAMES.get(playerId))) continue;
            DisguiseSkinConsentData consent = DisguiseSkinConsentData.get(server);
            if (consent == null || !consent.hasConsent(playerId)) continue;

            if (texture == null) {
                player.sendMessage(new TextComponentString("Mojang did not provide a public skin for " + requestedName
                        + "; the display disguise remains active with your current skin."));
                continue;
            }
            try {
                PacketMagic.net.sendToAll(new PacketDisguise(player.getEntityId(), playerId,
                        requestedName, texture, true, true));
                player.sendMessage(new TextComponentString("Mojang's public skin for " + requestedName
                        + " has been applied to your display disguise."));
            } catch (RuntimeException exception) {
                WizardryTales.log.warn("Could not apply a resolved public disguise skin.", exception);
            }
        }
    }

    private static void removePendingLookup(MinecraftServer server, String cacheKey, PendingLookup pending) {
        ConcurrentMap<String, PendingLookup> lookups = PENDING_LOOKUPS.get(server);
        if (lookups == null) return;
        lookups.remove(cacheKey, pending);
        if (lookups.isEmpty()) PENDING_LOOKUPS.remove(server, lookups);
    }

    private static final class PendingLookup {
        private final Set<UUID> players = ConcurrentHashMap.newKeySet();
        private boolean completed;

        synchronized boolean add(UUID player) {
            if (completed) return false;
            players.add(player);
            return true;
        }

        synchronized Set<UUID> complete() {
            completed = true;
            return new java.util.HashSet<>(players);
        }
    }

    public static boolean restore(EntityPlayerMP player) {
        if (player == null) return false;
        UUID playerId = player.getUniqueID();
        if (DISGUISED_NAMES.remove(playerId) == null) return false;

        PlayerList playerList = player.getServerWorld().getMinecraftServer().getPlayerList();
        try {
            player.setCustomNameTag("");
            GameProfile originalProfile = player.getGameProfile();
            Collection<Property> textures = originalProfile.getProperties().get("textures");
            Property texture = textures == null || textures.isEmpty() ? null : textures.iterator().next();
            PacketMagic.net.sendToAll(new PacketDisguise(player.getEntityId(), playerId,
                    originalProfile.getName(), texture, true, false));
            player.sendMessage(new TextComponentString("Your original display name and skin have been restored."));
            return true;
        } catch (Exception exception) {
            WizardryTales.log.error("Failed to restore a player's original disguise profile.", exception);
            return false;
        }
    }

    private static final class LogoutHandler {
        @SubscribeEvent
        public void onPlayerLogin(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent event) {
            restoreSkinOnLogin(event);
        }

        @SubscribeEvent
        public void onPlayerLogout(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent event) {
            if (!(event.player instanceof EntityPlayerMP)) return;
            EntityPlayerMP player = (EntityPlayerMP) event.player;
            UUID playerId = player.getUniqueID();
            DISGUISED_NAMES.remove(playerId);
            player.setCustomNameTag("");
        }
    }

    @SubscribeEvent
    public static void formatDisguisedName(PlayerEvent.NameFormat event) {
        String name = DISGUISED_NAMES.get(event.getEntityPlayer().getUniqueID());
        if (name != null) event.setDisplayname(name);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void formatDisguisedChat(ServerChatEvent event) {
        String name = DISGUISED_NAMES.get(event.getPlayer().getUniqueID());
        if (name != null) {
            event.setComponent(new TextComponentTranslation("chat.type.text",
                    new TextComponentString(name), event.getMessage()).setStyle(event.getComponent().getStyle()));
        }
    }

}
