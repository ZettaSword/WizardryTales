package astramusfate.wizardry_tales.proxy;

import astramusfate.wizardry_tales.data.cap.*;
import astramusfate.wizardry_tales.data.commands.CommandCheckMana;
import astramusfate.wizardry_tales.data.commands.CommandSetMana;
import astramusfate.wizardry_tales.data.commands.CommandSetMaxMana;
import astramusfate.wizardry_tales.data.commands.CommandChanting;
import astramusfate.wizardry_tales.data.commands.CommandRacialConsent;
import astramusfate.wizardry_tales.data.packets.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.state.IBlockState;
import net.minecraft.world.World;
import net.minecraft.network.play.server.SPacketChunkData;
import java.util.List;
import java.util.Set;
import astramusfate.wizardry_tales.gui.ContainerStash;
import electroblob.wizardry.tileentity.TileEntityArcaneWorkbench;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class CommonProxy {
    public void preInit(FMLPreInitializationEvent event) {
        CapabilityManager.INSTANCE.register(ISoul.class, new SoulStorage(), Soul::new);
        //RuneMagic.regServer();
        //MinecraftForge.EVENT_BUS.register(new CapabilityHandler());
    }

    public void init(FMLInitializationEvent event) {
    }

    public void postInit(FMLPostInitializationEvent event) {

    }

    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandCheckMana());
        event.registerServerCommand(new CommandSetMana());
        event.registerServerCommand(new CommandSetMaxMana());
        event.registerServerCommand(new CommandChanting());
        event.registerServerCommand(new CommandRacialConsent());
    }

    public void initialiseLayers() {
    }

    public void handleSoulMana(PacketSoulMana message) {
    }

    public void handleSoulStat(PacketSyncStat message) {
    }

    public void handleSoulMaxMana(PacketSoulMaxMana message) {
    }

    public void handleCastingRingCooldown(PacketCastingRingCooldown message) {
    }

    public void handleDataToAll(PacketDataToAll message) {
    }

    public void handleSpellsLearning(PacketSyncLearning message) {
    }

    public void handleLearnSpell(PacketLearnSpell message) {
    }

    public void handleSyncMode(PacketSyncMode message) {
    }

    public void handleSyncRace(PacketSyncRace message) {
    }

    public void handleAbilitySwitch(PacketAbilityMode message) {
    }

    public void registerResourceReloadListeners() {
    }

    public void registerKeyBindings() {
    }

    public void registerParticles() {
    }

    public void registerExtraHandbookContent() {
    }

    public EntityPlayer getPlayerEntity(MessageContext ctx) {
        return ctx.getServerHandler().player;
    }

    public Object createStashGui(EntityPlayer player, ContainerStash container) {
        return null;
    }

    public Object createPortableArcaneGui(EntityPlayer player, TileEntityArcaneWorkbench workbench) {
        return null;
    }

    public void handleTransform(PacketTransform packet) {
    }

    public void handleMute(int entityId, int dimension, int durationTicks) {
    }

    public void handleMute(int entityId, int dimension, int durationTicks, boolean secondVoiceTheme) {
        handleMute(entityId, dimension, durationTicks);
    }

    public void handleChantEntityTheme(int entityId, int dimension, int durationTicks, boolean secondVoiceTheme) {
    }

    public void handleChantingCodex(PacketSyncChantingCodex packet) {
    }

    public void handleChantKeyword(PacketSyncChantKeyword packet) {
    }

    public void handleMagicLoad(PacketSyncMagicLoad packet) {
    }

    public void handleTelepathy(PacketOpenTelepathy packet) {
    }

    public void handleFrostCoating(PacketFrostCoating packet) {
    }

    public void handleFrostBlockStateSync(PacketFrostBlockStateSync packet) {
    }

    public void handleChantVisual(PacketChantVisual packet) {
    }

    public boolean isFrostCoated(World world, BlockPos pos) {
        return astramusfate.wizardry_tales.chanting.FrostCoatingManager.getActive(world, pos) != null;
    }

    public void handleTelekinesisState(boolean active, int remainingTicks, double distance, int targetEntityId,
                                       boolean blockTarget, double x, double y, double z) {
    }

    public void handleVoiceChantSync(PacketVoiceChantSync packet) {
    }

    public void handleBeamState(PacketBeamState packet) {
    }

    public void handleMagicalFlightState(PacketMagicalFlightState packet) {
    }

    public void handleSleepState(PacketSleepState packet) {
    }

    public void handleBlendInState(astramusfate.wizardry_tales.data.packets.PacketBlendInState packet) {
    }

    public void handlePortalViewState(net.minecraft.network.INetHandler sender, PacketPortalViewState packet) {
    }

    public void handlePortalViewChunkData(net.minecraft.network.INetHandler sender, long lease, int portalEntityId, int dimension, SPacketChunkData packet) {
    }

    public void handlePortalViewBlockUpdate(net.minecraft.network.INetHandler sender, PacketPortalViewBlockUpdate packet) {
    }

    public void handlePortalViewEntitySync(net.minecraft.network.INetHandler sender, PacketPortalViewEntitySync packet) {
    }

    public void handleChangeBlockBiome(BlockPos pos, int biomeId, Vec3d origin) {
    }

    public void handleLavaLureRune(int x, int y, int z, int dimension, int state) {
    }

    public void handleSenseMarkers(List<BlockPos> positions, Set<BlockPos> redPositions,
                                   int dimension, int durationTicks) {
    }

    public void handleDisguise(PacketDisguise packet) {
    }

    public void handleDimensionTransition(net.minecraft.network.INetHandler sender, int sourceDimension, int destinationDimension,
                                         int portalEntityId, long transitionId, double destinationX,
                                         double destinationY, double destinationZ,
                                         float destinationYaw, float destinationPitch) {
    }
}
