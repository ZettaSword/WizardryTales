package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketDisguise;
import astramusfate.wizardry_tales.WizardryTales;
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

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Applies a valid Minecraft player name and reuses a matching cached skin when available.
 */
@Mod.EventBusSubscriber
public final class DisguiseManager {
    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static final Map<UUID, String> DISGUISED_NAMES = new ConcurrentHashMap<>();
    private static final Map<UUID, GameProfile> ORIGINAL_PROFILES = new ConcurrentHashMap<>();

    private DisguiseManager() {
    }

    /**
     * Checks the account's original name, even while the player is disguised.
     */
    public static boolean hasOriginalUsername(EntityPlayer player, String name) {
        if (player == null || name == null) return false;
        GameProfile original = ORIGINAL_PROFILES.get(player.getUniqueID());
        GameProfile current = original == null ? player.getGameProfile() : original;
        return current != null && current.getName() != null && current.getName().equalsIgnoreCase(name);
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
        ORIGINAL_PROFILES.remove(playerId);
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
            PacketMagic.net.sendTo(new PacketDisguise(player.getEntityId(), playerId,
                    originalProfile.getName() == null ? player.getName() : originalProfile.getName(), texture), player);
        } catch (Exception exception) {
            WizardryTales.log.warn("Could not refresh the player's original skin after login.", exception);
        }
    }

    public static boolean disguise(EntityPlayerMP player, String name) {
        if (player == null || name == null || !VALID_NAME.matcher(name).matches()) return false;
        MinecraftServer server = player.getServerWorld().getMinecraftServer();
        if (server == null) return false;

        GameProfile skinProfile = player.getGameProfile();
        boolean foundMatchingSkin = false;
        try {
            EntityPlayerMP onlinePlayer = server.getPlayerList().getPlayerByUsername(name);
            GameProfile matchingProfile = onlinePlayer == null
                    ? server.getPlayerProfileCache().getGameProfileForUsername(name)
                    : onlinePlayer.getGameProfile();
            if (matchingProfile != null) {
                Collection<Property> matchingTextures = matchingProfile.getProperties().get("textures");
                if (matchingTextures != null && !matchingTextures.isEmpty()) {
                    skinProfile = matchingProfile;
                    foundMatchingSkin = true;
                }
            }
        } catch (Exception ignored) {
            // A name does not need to belong to an online or premium account.
            // In that case the disguise keeps the caster's current skin.
        }

        Collection<Property> textures = skinProfile.getProperties().get("textures");
        Property texture = textures == null || textures.isEmpty() ? null : textures.iterator().next();

        try {
            UUID playerId = player.getUniqueID();
            ORIGINAL_PROFILES.putIfAbsent(playerId, player.getGameProfile());
            GameProfile disguisedProfile = new GameProfile(playerId, name);
            if (textures != null) {
                for (Property property : textures) {
                    disguisedProfile.getProperties().put("textures", property);
                }
            }

            PlayerList playerList = server.getPlayerList();
            try {
                playerList.sendPacketToAllPlayers(new SPacketPlayerListItem(
                        SPacketPlayerListItem.Action.REMOVE_PLAYER, player));
            } catch (Exception exception) {
                WizardryTales.log.warn("Could not refresh the player list before disguising.", exception);
            }

            DISGUISED_NAMES.put(playerId, name);
            player.setCustomNameTag(name);
            try {
                replaceGameProfile(player, disguisedProfile);
            } catch (Exception exception) {
                WizardryTales.log.warn("Could not replace the server player profile; using the disguise display name.", exception);
            }

            try {
                playerList.sendPacketToAllPlayers(new SPacketPlayerListItem(
                        SPacketPlayerListItem.Action.ADD_PLAYER, player));
                PacketMagic.net.sendToAll(new PacketDisguise(player.getEntityId(), playerId,
                        name, texture));
            } catch (Exception exception) {
                WizardryTales.log.warn("Could not synchronize the disguise to clients.", exception);
            }
            player.sendMessage(new TextComponentString(foundMatchingSkin
                    ? "Disguised as " + name + " using that account's skin."
                    : "Name changed to " + name + "; no cached skin is available, so your current skin is used."));
            return true;
        } catch (Exception exception) {
            WizardryTales.log.error("Failed to apply a player disguise.", exception);
            return false;
        }
    }

    public static boolean restore(EntityPlayerMP player) {
        if (player == null) return false;
        UUID playerId = player.getUniqueID();
        GameProfile originalProfile = ORIGINAL_PROFILES.remove(playerId);
        if (originalProfile == null) return false;

        PlayerList playerList = player.getServerWorld().getMinecraftServer().getPlayerList();
        try {
            playerList.sendPacketToAllPlayers(new SPacketPlayerListItem(
                    SPacketPlayerListItem.Action.REMOVE_PLAYER, player));
            replaceGameProfile(player, originalProfile);
            DISGUISED_NAMES.remove(playerId);
            player.setCustomNameTag("");
            playerList.sendPacketToAllPlayers(new SPacketPlayerListItem(
                    SPacketPlayerListItem.Action.ADD_PLAYER, player));
            Collection<Property> textures = originalProfile.getProperties().get("textures");
            Property texture = textures == null || textures.isEmpty() ? null : textures.iterator().next();
            PacketMagic.net.sendToAll(new PacketDisguise(player.getEntityId(), playerId,
                    originalProfile.getName(), texture));
            player.sendMessage(new TextComponentString("Your original nickname and skin have been restored."));
            return true;
        } catch (Exception exception) {
            ORIGINAL_PROFILES.putIfAbsent(playerId, originalProfile);
            WizardryTales.log.error("Failed to restore a player's original disguise profile.", exception);
            return false;
        }
    }

    private static void replaceGameProfile(EntityPlayer player, GameProfile profile) throws IllegalAccessException {
        for (Field field : EntityPlayer.class.getDeclaredFields()) {
            if (GameProfile.class.isAssignableFrom(field.getType())) {
                field.setAccessible(true);
                field.set(player, profile);
                return;
            }
        }
        throw new IllegalStateException("EntityPlayer GameProfile field was not found");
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
            GameProfile originalProfile = ORIGINAL_PROFILES.remove(playerId);
            DISGUISED_NAMES.remove(playerId);
            if (originalProfile != null) {
                try {
                    replaceGameProfile(player, originalProfile);
                    player.setCustomNameTag("");
                } catch (Exception exception) {
                    WizardryTales.log.warn("Could not restore the original player profile while logging out.", exception);
                }
            }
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
