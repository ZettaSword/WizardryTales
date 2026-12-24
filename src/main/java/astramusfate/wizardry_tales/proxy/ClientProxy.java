package astramusfate.wizardry_tales.proxy;


import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.chanting.ChantTheme;
import astramusfate.wizardry_tales.chanting.DisguiseManager;
import astramusfate.wizardry_tales.api.Solver;
import astramusfate.wizardry_tales.api.wizardry.ParticleCreator;
import astramusfate.wizardry_tales.client.GuiDimensionTransition;
import astramusfate.wizardry_tales.client.ChantingCodexKeyHandler;
import astramusfate.wizardry_tales.client.ChantWheelKeyHandler;
import astramusfate.wizardry_tales.client.LavaLureVisualHandler;
import astramusfate.wizardry_tales.client.MuteVisualHandler;
import astramusfate.wizardry_tales.client.TransformRenderer;
import astramusfate.wizardry_tales.client.GuiRacialGuide;
import astramusfate.wizardry_tales.client.VoiceRuntimeBootstrap;
import astramusfate.wizardry_tales.renderers.SenseMarkerRenderer;
import astramusfate.wizardry_tales.gui.ContainerStash;
import astramusfate.wizardry_tales.gui.GuiStash;
import electroblob.wizardry.client.gui.GuiArcaneWorkbench;
import electroblob.wizardry.tileentity.TileEntityArcaneWorkbench;
import astramusfate.wizardry_tales.gui.GuiTelepathy;
import astramusfate.wizardry_tales.gui.GuiChantingCodex;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.chanting.ChantingCodex;
import astramusfate.wizardry_tales.chanting.ChantKeyword;
import astramusfate.wizardry_tales.data.cap.ISoul;
import astramusfate.wizardry_tales.data.cap.SoulProvider;
import astramusfate.wizardry_tales.api.wizardry.RacialData;
import astramusfate.wizardry_tales.data.packets.*;
import astramusfate.wizardry_tales.entity.construct.ParticleRing;
import astramusfate.wizardry_tales.renderers.GuiTalesSpellDisplay;
import astramusfate.wizardry_tales.renderers.layers.*;
import astramusfate.wizardry_tales.registry.TalesBlocks;
import astramusfate.wizardry_tales.registry.TalesItems;
import astramusfate.wizardry_tales.registry.TalesEntities;
import astramusfate.wizardry_tales.renderers.NullificationShieldRenderer;
import astramusfate.wizardry_tales.renderers.ChanterShieldRenderer;
import electroblob.wizardry.client.gui.handbook.GuiWizardHandbook;
import electroblob.wizardry.client.particle.*;
import electroblob.wizardry.util.ParticleBuilder;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import org.lwjgl.input.Keyboard;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ClientProxy extends CommonProxy {
    public static final KeyBinding CAST_SPELL = new KeyBinding("key." + WizardryTales.MODID + ".cast_spell", KeyConflictContext.IN_GAME, Keyboard.KEY_G, "key.categories." + WizardryTales.MODID);
    public static final KeyBinding RACIAL_ABILITY = new KeyBinding("key." + WizardryTales.MODID + ".racial_ability", KeyConflictContext.IN_GAME, Keyboard.KEY_P, "key.categories." + WizardryTales.MODID);
    public static final KeyBinding RACE_GUIDE = new KeyBinding("key." + WizardryTales.MODID + ".racial_guide", KeyConflictContext.IN_GAME, Keyboard.KEY_O, "key.categories." + WizardryTales.MODID);

    public static final KeyBinding MANUAL_CHANT = new KeyBinding("key." + WizardryTales.MODID + ".manual_chant", KeyConflictContext.IN_GAME, Keyboard.KEY_R, "key.categories." + WizardryTales.MODID);
    public static final KeyBinding CHANTING_CODEX = new KeyBinding("key." + WizardryTales.MODID + ".chanting_codex", KeyConflictContext.IN_GAME, Keyboard.KEY_K, "key.categories." + WizardryTales.MODID);
    public static final KeyBinding CHANT_WHEEL = new KeyBinding("key." + WizardryTales.MODID + ".chant_wheel", KeyConflictContext.IN_GAME, Keyboard.KEY_V, "key.categories." + WizardryTales.MODID);
    public static final KeyBinding VOICE_CHANT = new KeyBinding("key." + WizardryTales.MODID + ".voice_chant", KeyConflictContext.IN_GAME, Keyboard.KEY_B, "key.categories." + WizardryTales.MODID);
    public static final KeyBinding VOICE_CONFIRM = new KeyBinding("key." + WizardryTales.MODID + ".voice_confirm", KeyConflictContext.IN_GAME, Keyboard.KEY_NUMPADENTER, "key.categories." + WizardryTales.MODID);
    public static final KeyBinding VOICE_CANCEL = new KeyBinding("key." + WizardryTales.MODID + ".voice_cancel", KeyConflictContext.IN_GAME, Keyboard.KEY_NUMPAD0, "key.categories." + WizardryTales.MODID);
    public static final KeyBinding CANCEL_ACTIVE_CHANT = new KeyBinding("key." + WizardryTales.MODID + ".cancel_active_chant", KeyConflictContext.IN_GAME, Keyboard.KEY_X, "key.categories." + WizardryTales.MODID);
    public static final KeyBinding TELEKINESIS_RELEASE = new KeyBinding("key." + WizardryTales.MODID + ".telekinesis_release", KeyConflictContext.IN_GAME, Keyboard.KEY_H, "key.categories." + WizardryTales.MODID);
    public static final KeyBinding TELEKINESIS_PLACE = new KeyBinding("key." + WizardryTales.MODID + ".telekinesis_place", KeyConflictContext.IN_GAME, Keyboard.KEY_J, "key.categories." + WizardryTales.MODID);

    @Override
    public Object createStashGui(EntityPlayer player, ContainerStash container) {
        return new GuiStash(player.inventory, container.getStash());
    }

    @Override
    public Object createPortableArcaneGui(EntityPlayer player, TileEntityArcaneWorkbench workbench) {
        return new GuiArcaneWorkbench(player.inventory, workbench);
    }

    @Override
    public void handleTransform(PacketTransform packet) {
        Minecraft.getMinecraft().addScheduledTask(() ->
                TransformRenderer.setTransform(packet.getEntityId(), packet.getMobId(), packet.getDuration(),
                        packet.getOriginalWidth(), packet.getOriginalHeight(), packet.getOriginalEyeHeight()));
    }

    @Override
    public void handleMute(int entityId, int dimension, int durationTicks) {
        MuteVisualHandler.updateMarker(entityId, dimension, durationTicks);
    }

    @Override
    public void handleMute(int entityId, int dimension, int durationTicks, boolean secondVoiceTheme) {
        MuteVisualHandler.updateMarker(entityId, dimension, durationTicks, secondVoiceTheme);
    }

    @Override
    public void handleChantEntityTheme(int entityId, int dimension, int durationTicks, boolean secondVoiceTheme) {
        Minecraft minecraft = Minecraft.getMinecraft();
        minecraft.addScheduledTask(() -> {
            World world = minecraft.world;
            if (world == null || world.provider.getDimension() != dimension) return;
            ChantTheme.rememberClientEntityTheme(entityId, dimension,
                    world.getTotalWorldTime() + durationTicks, secondVoiceTheme);
        });
    }

    @Override
    public void handleChantingCodex(PacketSyncChantingCodex packet) {
        Minecraft.getMinecraft().addScheduledTask(() -> ChantingCodex.updateClientSnapshot(
                packet.getDisabledFeatures(),
                packet.isBypass(),
                packet.isChantingEnabled(), packet.getSkillPoints(), packet.getSkillPointsSpent(),
                packet.getMagicalExperience(), packet.getMagicalExperienceProgress(),
                packet.getMagicalExperienceRequired(),
                packet.getSkillRanks(), packet.isSkillBypass(), packet.getSkillConfig(),
                packet.isSecondVoiceEnabled(), packet.hasSecondVoiceGrant(),
                packet.hasSecondVoiceInfiniteMana(), packet.doesSecondVoiceIgnoreStrain(),
                packet.doesSecondVoiceIgnoreSkillRequirements(), packet.hasSecondVoiceEnhancedSpellEffects()));
    }

    @Override
    public void handleChantKeyword(PacketSyncChantKeyword packet) {
        Minecraft.getMinecraft().addScheduledTask(() -> ChantKeyword.setClient(packet.getKeyword()));
    }

    @Override
    public void handleMagicLoad(PacketSyncMagicLoad packet) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            astramusfate.wizardry_tales.chanting.MagicalLoad.updateClientStrain(packet.getStrain());
            astramusfate.wizardry_tales.client.MagicLoadHud.update(
                    packet.getStrain(), packet.getMaxStrain(), packet.getStage());
        });
    }

    @Override
    public void handleTelepathy(PacketOpenTelepathy packet) {
        Minecraft.getMinecraft().addScheduledTask(() -> Minecraft.getMinecraft().displayGuiScreen(new GuiTelepathy(packet)));
    }

    @Override
    public void handleFrostCoating(PacketFrostCoating packet) {
        Minecraft.getMinecraft().addScheduledTask(
                () -> astramusfate.wizardry_tales.client.FrostCoatingClientHandler.receive(packet));
    }

    @Override
    public void handleFrostBlockStateSync(PacketFrostBlockStateSync packet) {
        Minecraft.getMinecraft().addScheduledTask(
                () -> astramusfate.wizardry_tales.client.FrostCoatingClientHandler.synchronizeBlockState(packet));
    }

    @Override
    public void handleChantVisual(PacketChantVisual packet) {
        Minecraft.getMinecraft().addScheduledTask(
                () -> astramusfate.wizardry_tales.client.ChantVisualEffectManager.receive(packet));
    }

    @Override
    public boolean isFrostCoated(World world, BlockPos pos) {
        return astramusfate.wizardry_tales.client.FrostCoatingClientHandler.isCoated(world, pos);
    }

    @Override
    public void handleTelekinesisState(boolean active, int remainingTicks, double distance, int targetEntityId,
                                       boolean blockTarget, double x, double y, double z) {
        astramusfate.wizardry_tales.client.TelekinesisClientHandler.setState(active, remainingTicks, distance,
                targetEntityId, blockTarget, x, y, z);
    }

    @Override
    public void handleVoiceChantSync(PacketVoiceChantSync packet) {
        Minecraft.getMinecraft().addScheduledTask(() ->
                astramusfate.wizardry_tales.client.VoiceChantVisualManager.receive(packet));
    }

    @Override
    public void handleBeamState(PacketBeamState packet) {
        Minecraft.getMinecraft().addScheduledTask(() ->
                astramusfate.wizardry_tales.client.ChantBeamClientManager.receive(packet));
    }

    @Override
    public void handleMagicalFlightState(PacketMagicalFlightState packet) {
        Minecraft.getMinecraft().addScheduledTask(() ->
                astramusfate.wizardry_tales.client.MagicalFlightClientHandler.receive(packet));
    }

    @Override
    public void handleSleepState(PacketSleepState packet) {
        Minecraft.getMinecraft().addScheduledTask(() ->
                astramusfate.wizardry_tales.client.SleepClientVisuals.receive(packet));
    }

    @Override
    public void handleBlendInState(astramusfate.wizardry_tales.data.packets.PacketBlendInState packet) {
        Minecraft.getMinecraft().addScheduledTask(() ->
                astramusfate.wizardry_tales.client.BlendInClientRenderer.receive(packet));
    }

    /** Enqueue on the same thread and in the same order as vanilla clientbound packets. */
    private static void routePortalUpdate(net.minecraft.network.INetHandler sender, Runnable update) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (sender != null && mc.getConnection() == sender && mc.world != null) update.run();
        });
    }

    @Override
    public void handlePortalViewState(net.minecraft.network.INetHandler sender, PacketPortalViewState packet) {
        routePortalUpdate(sender, () ->
                astramusfate.wizardry_tales.client.PortalViewRenderer.receiveViewState(packet));
    }

    @Override
    public void handlePortalViewChunkData(net.minecraft.network.INetHandler sender, long lease, int portalEntityId, int dimension,
                                          net.minecraft.network.play.server.SPacketChunkData packet) {
        routePortalUpdate(sender, () ->
                astramusfate.wizardry_tales.client.PortalViewRenderer.receiveDestinationChunk(
                        lease, portalEntityId, dimension, packet));
    }

    @Override
    public void handlePortalViewBlockUpdate(net.minecraft.network.INetHandler sender, PacketPortalViewBlockUpdate packet) {
        routePortalUpdate(sender, () ->
                astramusfate.wizardry_tales.client.PortalViewRenderer.applyDestinationBlockUpdate(packet));
    }

    @Override
    public void handlePortalViewEntitySync(net.minecraft.network.INetHandler sender, PacketPortalViewEntitySync packet) {
        routePortalUpdate(sender, () ->
                astramusfate.wizardry_tales.client.PortalViewRenderer.applyDestinationEntitySync(packet));
    }

    public void handleChangeBlockBiome(BlockPos pos, int biomeId, Vec3d origin) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            World world = Minecraft.getMinecraft().world;
            if (world == null) return;

            Chunk chunk = world.getChunkFromBlockCoords(pos);
            byte[] biomes = chunk.getBiomeArray();
            Biome biome = Biome.getBiome(biomeId);
            if (biome == null) return;

            int resolvedBiomeId = Biome.getIdForBiome(biome);
            int biomeIndex = (pos.getZ() & 15) << 4 | (pos.getX() & 15);
            if (biomes[biomeIndex] == (byte) (resolvedBiomeId & 255)) return;

            biomes[biomeIndex] = (byte) (resolvedBiomeId & 255);
            chunk.setBiomeArray(biomes);
            if (origin != null) {
                ParticleBuilder.create(ParticleBuilder.Type.LEAF).time(80).pos(origin)
                        .vel(Solver.calculateVelocity(origin, new Vec3d(pos), 4))
                        .shaded(false).collide(true).spawn(world);
            }
        });
    }

    @Override
    public void handleLavaLureRune(int x, int y, int z, int dimension, int state) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            World world = Minecraft.getMinecraft().world;
            if (world == null || world.provider.getDimension() != dimension) return;

            BlockPos pos = new BlockPos(x, y, z);
            if (state == PacketLavaLureRune.TRIGGERED) {
                astramusfate.wizardry_tales.spells.list.LavaLure.markClientRuneTriggered(world, pos);
            } else if (state == PacketLavaLureRune.REMOVE) {
                astramusfate.wizardry_tales.spells.list.LavaLure.removeClientRune(world, pos);
            }
        });
    }

    @Override
    public void handleSenseMarkers(List<BlockPos> positions, Set<BlockPos> redPositions,
                                   int dimension, int durationTicks) {
        Minecraft.getMinecraft().addScheduledTask(
                () -> SenseMarkerRenderer.addMarkers(positions, redPositions, dimension, durationTicks));
    }

    @Override
    public void handleDisguise(PacketDisguise packet) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            Minecraft minecraft = Minecraft.getMinecraft();
            UUID playerId = UUID.fromString(packet.getUuid());
            Entity entity = minecraft.world == null ? null : minecraft.world.getEntityByID(packet.getEntityId());
            if (packet.isPresentationOnly()) {
                DisguiseManager.setClientDisplayName(playerId, packet.getName(), packet.isPresentationActive());
                GameProfile appearanceProfile = new GameProfile(playerId, packet.getName());
                if (!packet.getTextureValue().isEmpty()) {
                    Property texture = packet.getTextureSignature().isEmpty()
                            ? new Property("textures", packet.getTextureValue())
                            : new Property("textures", packet.getTextureValue(), packet.getTextureSignature());
                    appearanceProfile.getProperties().put("textures", texture);
                }
                try {
                    refreshSkinCache(minecraft, appearanceProfile);
                    if (entity instanceof AbstractClientPlayer) {
                        for (Field field : AbstractClientPlayer.class.getDeclaredFields()) {
                            if (NetworkPlayerInfo.class.isAssignableFrom(field.getType())) {
                                field.setAccessible(true);
                                field.set(entity, null);
                                break;
                            }
                        }
                    }
                } catch (Exception ignored) {
                    // The player's authenticated entity profile is deliberately left untouched.
                }
                return;
            }
            if (!(entity instanceof EntityPlayer) && minecraft.player != null
                    && minecraft.player.getUniqueID().equals(playerId)) {
                entity = minecraft.player;
            }
            if (!(entity instanceof EntityPlayer)) return;
            try {
                GameProfile profile = new GameProfile(playerId, packet.getName());
                if (!packet.getTextureValue().isEmpty()) {
                    Property texture = packet.getTextureSignature().isEmpty()
                            ? new Property("textures", packet.getTextureValue())
                            : new Property("textures", packet.getTextureValue(), packet.getTextureSignature());
                    profile.getProperties().put("textures", texture);
                }
                boolean replaced = false;
                for (Field field : EntityPlayer.class.getDeclaredFields()) {
                    if (GameProfile.class.isAssignableFrom(field.getType())) {
                        field.setAccessible(true);
                        field.set(entity, profile);
                        replaced = true;
                        break;
                    }
                }
                if (!replaced) throw new IllegalStateException("EntityPlayer GameProfile field was not found");
                if (entity instanceof AbstractClientPlayer) {
                    for (Field field : AbstractClientPlayer.class.getDeclaredFields()) {
                        if (NetworkPlayerInfo.class.isAssignableFrom(field.getType())) {
                            field.setAccessible(true);
                            field.set(entity, null);
                            break;
                        }
                    }
                }
                refreshSkinCache(minecraft, profile);
            } catch (Exception ignored) {
                // The server player-list packets remain a fallback if reflection is unavailable.
            }
        });
    }

    @SuppressWarnings("unchecked")
    private static void refreshSkinCache(Minecraft minecraft, GameProfile profile) throws IllegalAccessException {
        NetHandlerPlayClient connection = minecraft.getConnection();
        if (connection == null) return;

        UUID playerId = profile.getId();
        NetworkPlayerInfo info = connection.getPlayerInfo(playerId);
        if (info != null) {
            for (Field field : NetworkPlayerInfo.class.getDeclaredFields()) {
                field.setAccessible(true);
                if (GameProfile.class.isAssignableFrom(field.getType())) {
                    field.set(info, profile);
                } else if (Map.class.isAssignableFrom(field.getType())) {
                    field.set(info, new HashMap<>());
                } else if (field.getType() == boolean.class) {
                    field.setBoolean(info, false);
                } else if (field.getType() == String.class) {
                    field.set(info, null);
                }
            }
        } else {
            info = new NetworkPlayerInfo(profile);
            for (Field field : NetHandlerPlayClient.class.getDeclaredFields()) {
                if (!Map.class.isAssignableFrom(field.getType())) continue;
                field.setAccessible(true);
                Object value = field.get(connection);
                if (value instanceof Map) {
                    ((Map<Object, Object>) value).put(playerId, info);
                    break;
                }
            }
        }

        info.getLocationSkin();
    }

    @Override
    public void handleDimensionTransition(net.minecraft.network.INetHandler sender, int sourceDimension, int destinationDimension,
                                          int portalEntityId, long transitionId, double destinationX,
                                          double destinationY, double destinationZ,
                                          float destinationYaw, float destinationPitch) {
        routePortalUpdate(sender, () -> GuiDimensionTransition.armForPortal(sourceDimension,
                destinationDimension, portalEntityId, transitionId, destinationX, destinationY,
                destinationZ, destinationYaw, destinationPitch));
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        boolean voiceRuntimeReady = VoiceRuntimeBootstrap.initialize(event);
        super.preInit(event);

        FMLCommonHandler.instance().bus().register(
                new astramusfate.wizardry_tales.client.PortalTransitionClientLifecycle());
        FMLCommonHandler.instance().bus().register(new LavaLureVisualHandler());
        FMLCommonHandler.instance().bus().register(new ChantingCodexKeyHandler());
        FMLCommonHandler.instance().bus().register(new ChantWheelKeyHandler());
        astramusfate.wizardry_tales.client.TelekinesisClientHandler telekinesis = new astramusfate.wizardry_tales.client.TelekinesisClientHandler();
        FMLCommonHandler.instance().bus().register(telekinesis);
        MinecraftForge.EVENT_BUS.register(telekinesis);
        if (voiceRuntimeReady) {
            FMLCommonHandler.instance().bus().register(new astramusfate.wizardry_tales.client.VoiceChantKeyHandler());
            MinecraftForge.EVENT_BUS.register(new astramusfate.wizardry_tales.client.VoiceChantHud());
        }
        FMLCommonHandler.instance().bus().register(new astramusfate.wizardry_tales.client.ChantBeamCancelKeyHandler());
        MinecraftForge.EVENT_BUS.register(new astramusfate.wizardry_tales.client.MagicLoadHud());
        MinecraftForge.EVENT_BUS.register(new astramusfate.wizardry_tales.client.FrostCoatingClientHandler());
        MinecraftForge.EVENT_BUS.register(new astramusfate.wizardry_tales.client.FrostCoatingRenderer());
        MinecraftForge.EVENT_BUS.register(new astramusfate.wizardry_tales.client.ChantTransientEffectRenderer());
        astramusfate.wizardry_tales.client.VoiceChantVisualManager voiceVisuals =
                new astramusfate.wizardry_tales.client.VoiceChantVisualManager();
        MinecraftForge.EVENT_BUS.register(voiceVisuals);
        FMLCommonHandler.instance().bus().register(voiceVisuals);
        MinecraftForge.EVENT_BUS.register(new astramusfate.wizardry_tales.client.VoiceChantCircleRenderer());
        astramusfate.wizardry_tales.client.ChantBeamClientManager beamClient =
                new astramusfate.wizardry_tales.client.ChantBeamClientManager();
        MinecraftForge.EVENT_BUS.register(beamClient);
        FMLCommonHandler.instance().bus().register(beamClient);
        MinecraftForge.EVENT_BUS.register(new astramusfate.wizardry_tales.client.ChantBeamRenderer());
        MinecraftForge.EVENT_BUS.register(new astramusfate.wizardry_tales.client.ChantBeamHud());
        MinecraftForge.EVENT_BUS.register(new astramusfate.wizardry_tales.client.ClientConfigChangedHandler());
        astramusfate.wizardry_tales.client.MagicalFlightClientHandler flightClient =
                new astramusfate.wizardry_tales.client.MagicalFlightClientHandler();
        FMLCommonHandler.instance().bus().register(flightClient);
        MinecraftForge.EVENT_BUS.register(flightClient);
        MinecraftForge.EVENT_BUS.register(new astramusfate.wizardry_tales.client.MagicalFlightRenderer());
        astramusfate.wizardry_tales.client.SleepClientVisuals sleepVisuals =
                new astramusfate.wizardry_tales.client.SleepClientVisuals();
        MinecraftForge.EVENT_BUS.register(sleepVisuals);
        FMLCommonHandler.instance().bus().register(sleepVisuals);
        astramusfate.wizardry_tales.client.BlendInClientRenderer blendInRenderer =
                new astramusfate.wizardry_tales.client.BlendInClientRenderer();
        MinecraftForge.EVENT_BUS.register(blendInRenderer);
        FMLCommonHandler.instance().bus().register(blendInRenderer);
        TalesEntities.RegisterRenderers();
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        TalesBlocks.initRenders();
        TalesItems.nullification_shield.setTileEntityItemStackRenderer(new NullificationShieldRenderer());
        TalesItems.chanter_shield.setTileEntityItemStackRenderer(new ChanterShieldRenderer());

    }

    @Override
    public void handleSoulMana(PacketSoulMana message) {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        ISoul soul = player.getCapability(SoulProvider.SOUL_CAP, null);
        if (soul != null) {
            soul.setMP(message.mana);
        }
    }

    @Override
    public void handleSoulStat(PacketSyncStat message) {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        ISoul soul = player.getCapability(SoulProvider.SOUL_CAP, null);
        if (soul != null) {
            soul.setStat(player, message.id, message.stat);
        }
    }

    @Override
    public void handleSoulMaxMana(PacketSoulMaxMana message) {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        ISoul soul = player.getCapability(SoulProvider.SOUL_CAP, null);
        if (soul != null) {
            soul.setMaxMP(message.maxMana);
        }
    }

    @Override
    public void handleCastingRingCooldown(PacketCastingRingCooldown message) {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        ISoul soul = player.getCapability(SoulProvider.SOUL_CAP, null);
        if (soul != null) {
            soul.setCooldown(player, message.cooldown);
        }
    }

    @Override
    public void handleDataToAll(PacketDataToAll message) {

    }

    @Override
    public void handleSpellsLearning(PacketSyncLearning message) {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        ISoul soul = player.getCapability(SoulProvider.SOUL_CAP, null);
        if (soul != null) {
            if (Tales.addon.learning) soul.setLearnedSpells(player, message.spells);
        }
    }

    @Override
    public void handleLearnSpell(PacketLearnSpell message) {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        ISoul soul = player.getCapability(SoulProvider.SOUL_CAP, null);
        if (soul != null) {
            if (Tales.addon.learning) soul.learnSpell(player, message.spell);
        }
    }

    @Override
    public void handleSyncMode(PacketSyncMode message) {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        ISoul soul = player.getCapability(SoulProvider.SOUL_CAP, null);
        if (soul != null) {
            soul.setMode(player, message.mode);
        }
    }

    @Override
    public void handleSyncRace(PacketSyncRace message) {
        net.minecraft.world.World world = Minecraft.getMinecraft().world;
        Entity entity = world == null || message.entityId < 0 ? Minecraft.getMinecraft().player
                : world.getEntityByID(message.entityId);
        if (!(entity instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) entity;
        ISoul soul = player.getCapability(SoulProvider.SOUL_CAP, null);
        if (soul != null) soul.setRace(player, message.race);
        RacialData.applySync(player, message.flags, message.phaseTicks);
    }

    public void handleAbilitySwitch(PacketAbilityMode message) {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        ISoul soul = player.getCapability(SoulProvider.SOUL_CAP, null);
        if (soul != null) {
            soul.setMode(player, message.ability);
        }
    }


    @Override
    public void initialiseLayers() {
        TalesLayerTiledOverlay.initialiseLayers(LayerFrozenCoating::new);
        TalesLayerTiledOverlay.initialiseLayers(LayerRacialSkinOverlay::new);
        TalesLayerTiledOverlay.initialiseLayers(astramusfate.wizardry_tales.renderers.layers.LayerRacialFeatures::new);
        TalesLayerTiledOverlay.initialiseLayers(astramusfate.wizardry_tales.renderers.layers.LayerSuccubusHorns::new);
        TalesLayerTiledOverlay.initialiseLayers(LayerLeafDisguise::new);
        TalesLayerTiledOverlay.initialiseLayers(LayerBurningDisease::new);
        TalesLayerTiledOverlay.initialiseLayers(LayerStormArmor::new);
        TalesLayerTiledOverlay.initialiseLayers(LayerTenebriaCrown::new);
        TalesLayerTiledOverlay.initialiseLayers(LayerElfEars::new);
        TalesLayerTiledOverlay.initialiseLayers(LayerDwarfBeard::new);
        TalesLayerTiledOverlay.initialiseLayers(LayerDryadVines::new);
        TalesLayerTiledOverlay.initialiseLayers(LayerTangled::new);
    }

    @Override
    public void registerResourceReloadListeners() {
        IResourceManager manager = Minecraft.getMinecraft().getResourceManager();
        if (manager instanceof IReloadableResourceManager) {
            ((IReloadableResourceManager) manager).registerReloadListener(GuiTalesSpellDisplay::loadSkins);
        }
    }

    @Override
    public void registerKeyBindings() {
        ClientRegistry.registerKeyBinding(CAST_SPELL);
        ClientRegistry.registerKeyBinding(RACIAL_ABILITY);
        ClientRegistry.registerKeyBinding(RACE_GUIDE);
        ClientRegistry.registerKeyBinding(MANUAL_CHANT);
        ClientRegistry.registerKeyBinding(CHANTING_CODEX);
        ClientRegistry.registerKeyBinding(CHANT_WHEEL);
        ClientRegistry.registerKeyBinding(VOICE_CHANT);
        ClientRegistry.registerKeyBinding(VOICE_CONFIRM);
        ClientRegistry.registerKeyBinding(VOICE_CANCEL);
        ClientRegistry.registerKeyBinding(CANCEL_ACTIVE_CHANT);
        ClientRegistry.registerKeyBinding(TELEKINESIS_RELEASE);
        ClientRegistry.registerKeyBinding(TELEKINESIS_PLACE);
    }

    @Override
    public void registerParticles() {
        // I'll be a good programmer and use the API method rather than the one above. Lead by example, as they say...
        ParticleWizardry.registerParticle(ParticleCreator.Type.RING, ParticleRing::new);
    }

    @Override
    public void registerExtraHandbookContent() {
        GuiWizardHandbook.registerAddonHandbookContent(WizardryTales.MODID);
    }

    @Override
    public EntityPlayer getPlayerEntity(MessageContext ctx) {
        return (ctx.side.isClient() ? Minecraft.getMinecraft().player : super.getPlayerEntity(ctx));
    }
}
