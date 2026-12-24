package astramusfate.wizardry_tales.api.wizardry;

import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketDimensionTransition;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.WizardryTales;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.SPacketEntityEffect;
import net.minecraft.network.play.server.SPacketPlayerAbilities;
import net.minecraft.network.play.server.SPacketRespawn;
import net.minecraft.network.play.server.SPacketSetExperience;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.PlayerList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.fml.common.FMLCommonHandler;

import javax.annotation.Nonnull;
import java.util.concurrent.atomic.AtomicLong;

public class TalesTeleporter extends Teleporter {
    private static final AtomicLong PORTAL_TRANSITION_IDS = new AtomicLong(System.currentTimeMillis() * 1000L);


    public TalesTeleporter(WorldServer world, double x, double y, double z) {
        super(world);
        this.worldServer = world;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    private final WorldServer worldServer;
    private double x;
    private double y;
    private double z;

    @Override
    public void placeInPortal(@Nonnull Entity entity, float rotationYaw) {
        // The main purpose of this function is to *not* create a nether portal
        this.worldServer.getBlockState(new BlockPos((int) this.x, (int) this.y, (int) this.z));

        entity.setPosition(this.x, this.y, this.z);
        entity.motionX = 0.0f;
        entity.motionY = 0.0f;
        entity.motionZ = 0.0f;
    }

    public static void teleportPlayer(EntityPlayerMP player, int targetDim, double x, double y, double z) {
        if (ForgeHooks.onTravelToDimension(player, targetDim)) {
            teleportPlayerToDimension(player, targetDim, new BlockPos(x, y, z), player.cameraYaw);
        }
    }

    /** Marks only a validated Chanting Portal crossing for the client portal transition path. */
    public static void teleportPlayerThroughChantPortal(EntityPlayerMP player, int targetDim,
                                                         double x, double y, double z, float yaw, float pitch,
                                                         int portalEntityId) {
        if (ForgeHooks.onTravelToDimension(player, targetDim)) {
            long transitionId = PORTAL_TRANSITION_IDS.incrementAndGet();
            int sourceDimension = player.dimension;
            player.rotationPitch = player.prevRotationPitch = pitch;
            PacketMagic.net.sendTo(new PacketDimensionTransition(sourceDimension, targetDim,
                    portalEntityId, transitionId, x, y, z, yaw, pitch), player);
            teleportPlayerToDimension(player, targetDim, x, y, z, yaw, transitionId);
        }
    }


    /**
     * This method is based on the work of Zarathul and licensed under the MIT license
     * Author: Zarathul
     * License: MIT License - https://github.com/Zarathul/simpleportals/blob/1.12.2/LICENSE.md
     * https://github.com/Zarathul/simpleportals/blob/1.12.2/src/main/java/net/zarathul/simpleportals/common/Utils.java
     *
     * @param player      The player to teleport.
     * @param dimension   The dimension to port to.
     * @param destination The position to port to.
     * @param yaw         The rotation yaw the entity should have after porting.
     */
    private static void teleportPlayerToDimension(EntityPlayerMP player, int dimension, BlockPos destination, float yaw) {
        teleportPlayerToDimension(player, dimension, destination.getX() + 0.5D,
                destination.getY(), destination.getZ() + 0.5D, yaw);
    }

    /** Transfers to the exact portal exit so the client receives one final position packet. */
    private static void teleportPlayerToDimension(EntityPlayerMP player, int dimension,
                                                   double x, double y, double z, float yaw) {
        teleportPlayerToDimension(player, dimension, x, y, z, yaw, 0L);
    }

    private static void teleportPlayerToDimension(EntityPlayerMP player, int dimension,
                                                   double x, double y, double z, float yaw,
                                                   long portalTransitionId) {
        int startDimension = player.dimension;
        MinecraftServer server = player.getServer();
        PlayerList playerList = server.getPlayerList();
        WorldServer startWorld = server.getWorld(startDimension);
        WorldServer destinationWorld = server.getWorld(dimension);
        if (portalTransitionId > 0L) {
            // PlayerChunkMapEntry.removePlayer sends dimensionless UnloadChunk
            // packets. Drain them between the validated marker and Respawn,
            // while the network handler still points at the source world.
            startWorld.getPlayerChunkMap().removePlayer(player);
        }
        player.dimension = dimension;
        player.connection.sendPacket(new SPacketRespawn(
                dimension,
                destinationWorld.getDifficulty(),
                destinationWorld.getWorldInfo().getTerrainType(),
                player.interactionManager.getGameType()));
        playerList.updatePermissionLevel(player);
        startWorld.removeEntityDangerously(player);
        player.isDead = false;

        player.setLocationAndAngles(x, y, z, yaw, player.rotationPitch);

        destinationWorld.spawnEntity(player);
        destinationWorld.updateEntityWithOptionalForce(player, false);
        player.setWorld(destinationWorld);

        if (portalTransitionId > 0L) {
            // The destination WorldClient and its exit chunks are already prepared for
            // validated portal transitions. Send the authoritative position directly
            // after Respawn/world assignment, before PlayerChunkMap queues its normal
            // chunk stream. The client can leave its transition overlay and resume
            // movement while the server finishes registering the chunk subscription.
            // The server remains authoritative: the player has already been moved into
            // destinationWorld above, and all later vanilla synchronization is retained.
            player.connection.setPlayerLocation(x, y, z, yaw, player.rotationPitch);
        }

        // Keep vanilla's dimension criteria. Its second remove is idempotent
        // because no source entry contains this player any more.
        if (portalTransitionId > 0L) {
            astramusfate.wizardry_tales.chanting.PortalChunkHandoff.register(playerList, player, startWorld);
        } else {
            playerList.preparePlayer(player, startWorld);
        }
        if (portalTransitionId == 0L) {
            // Preserve vanilla ordering for the non-portal dimension-change path.
            player.connection.setPlayerLocation(x, y, z, yaw, player.rotationPitch);
        }

        player.interactionManager.setWorld(destinationWorld);
        player.connection.sendPacket(new SPacketPlayerAbilities(player.capabilities));
        playerList.updateTimeAndWeatherForPlayer(player, destinationWorld);
        playerList.syncPlayerInventory(player);

        // Reapply potion effects

        for (PotionEffect potionEffect : player.getActivePotionEffects()) {
            player.connection.sendPacket(new SPacketEntityEffect(player.getEntityId(), potionEffect));
        }

        // Resend player XP otherwise the XP bar won't show up until XP is either gained or lost

        player.connection.sendPacket(new SPacketSetExperience(player.experience, player.experienceTotal, player.experienceLevel));
        // Remove the ender dragon hp bar when porting out of the End, otherwise if the dragon is still alive
        // the hp bar won't go away and if you then reenter the End, you will have multiple boss hp bars.

        FMLCommonHandler.instance().firePlayerChangedDimensionEvent(player, startDimension, dimension);
    }

    public static void teleportEntity(EntityLivingBase entityLivingBase, int targetDim, double x, double y, double z) {
        MinecraftServer server = entityLivingBase.getEntityWorld().getMinecraftServer();
        // WizardryTales.log.warn("1) Got entity world to change dim.");
        if (server != null) {
            //WizardryTales.log.warn("2) Server is not null.");
            WorldServer worldServer = server.getWorld(targetDim);
            BlockPos pos = new BlockPos(x, y, z);
            if (!worldServer.isAreaLoaded(pos, 1)) {
                //WizardryTales.log.warn("3) Area is not loaded!");
                ForgeChunkManager.Ticket tk = ForgeChunkManager.requestTicket(WizardryTales.MODID, worldServer, ForgeChunkManager.Type.ENTITY);
                ForgeChunkManager.forceChunk(tk, new ChunkPos(pos));
            }
            //WizardryTales.log.warn("4) Changed entity position.");
            entityLivingBase.setPositionAndUpdate(x, y, z);
            entityLivingBase.dimension = targetDim;
            entityLivingBase.setWorld(worldServer);
            worldServer.spawnEntity(entityLivingBase);
        }
    }

}
