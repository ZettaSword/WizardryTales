package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.data.chanting.SpellParams;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.entity.construct.EntityChantPortal;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;
import net.minecraft.world.DimensionType;

import java.util.List;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Server-side creation and safe destination selection for paired Chanting portals. */
public final class ChantPortalManager {
    private static final Map<String, Long> CLOSED_LINKS = new HashMap<>();

    private ChantPortalManager() { }

    public static boolean createPair(EntityLivingBase caster, SpellParams spell) {
        if (caster == null || spell == null || spell.world.isRemote
                || !(caster instanceof EntityPlayerMP)) return false;
        EntityPlayerMP player = (EntityPlayerMP) caster;
        MinecraftServer server = player.getServer();
        if (server == null || spell.ray == null || spell.ray.typeOfHit != RayTraceResult.Type.BLOCK
                || spell.ray.getBlockPos() == null) {
            player.sendMessage(new TextComponentString("Aim at a block surface to create the portal."));
            return false;
        }

        List<String> words = spell.originalWords;
        Integer portalDimension = portalDimensionParameter(words);
        if (hasPortalDimensionParameter(words) && portalDimension == null) {
            player.sendMessage(new TextComponentString("Use portal dim <dimension ID> for a random safe destination."));
            return false;
        }
        int[] coordinates = portalCoordinates(words);
        boolean randomDestination = portalDimension != null;
        if (coordinates == null && !randomDestination) {
            player.sendMessage(new TextComponentString(
                    "Portal needs coordinates (portal X Y Z) or a dimension (portal dim <ID>)."));
            return false;
        }
        int destinationDimension = portalDimension != null
                ? portalDimension : dimensionParameter(words, player.dimension);
        WorldServer sourceWorld = player.getServerWorld();
        BlockPos hitBlock = spell.ray.getBlockPos();
        EnumFacing face = spell.ray.sideHit == null ? EnumFacing.UP : spell.ray.sideHit;
        double sourceX;
        double sourceY;
        double sourceZ;
        float sourceYaw;
        if (face == EnumFacing.UP) {
            sourceX = spell.ray.hitVec == null ? hitBlock.getX() + 0.5D : spell.ray.hitVec.x;
            sourceY = hitBlock.getY() + 1.0D;
            sourceZ = spell.ray.hitVec == null ? hitBlock.getZ() + 0.5D : spell.ray.hitVec.z;
            sourceYaw = player.rotationYaw;
        } else if (face == EnumFacing.DOWN) {
            sourceX = hitBlock.getX() + 0.5D;
            sourceY = hitBlock.getY() - 2.2D;
            sourceZ = hitBlock.getZ() + 0.5D;
            sourceYaw = player.rotationYaw;
        } else {
            sourceX = hitBlock.getX() + 0.5D + face.getFrontOffsetX() * 0.55D;
            sourceY = (spell.ray.hitVec == null ? hitBlock.getY() + 0.5D : spell.ray.hitVec.y) - 1.5D;
            sourceZ = hitBlock.getZ() + 0.5D + face.getFrontOffsetZ() * 0.55D;
            sourceYaw = face.getHorizontalAngle();
        }
        float destinationYaw = sourceYaw + 180.0F;
        WorldServer destinationWorld = server.getWorld(destinationDimension);
        if (destinationWorld == null) {
            player.sendMessage(new TextComponentString("That portal destination dimension is unavailable."));
            return false;
        }

        boolean endDestination = destinationWorld.provider.getDimensionType() == DimensionType.THE_END;
        // Keep End arrivals on the main island, but spread them around the fountain instead of
        // resolving every request from the bedrock platform at the dimension origin.
        BlockPos requested = endDestination ? randomEndIslandAnchor(destinationWorld) : randomDestination
                ? randomDestinationAnchor(destinationWorld)
                : new BlockPos(coordinates[0], coordinates[1], coordinates[2]);
        BlockPos safeDestination = endDestination
                ? findRandomSafeEndIslandPosition(destinationWorld, destinationYaw, requested)
                : findSafePosition(destinationWorld, requested, destinationYaw, 24);
        if (safeDestination == null && !endDestination) {
            BlockPos spawn = destinationWorld.getSpawnPoint();
            safeDestination = findSafePosition(destinationWorld, spawn, destinationYaw);
            if (safeDestination != null) {
                player.sendMessage(new TextComponentString(randomDestination
                        ? "No safe random portal location was found; using the dimension spawn instead."
                        : "No safe portal location was found near the requested coordinates; using the dimension spawn instead."));
            }
        }
        if (safeDestination == null) {
            player.sendMessage(new TextComponentString("No safe open portal destination was found in that dimension."));
            return false;
        }

        int durationSeconds = spell.wasParameterSpecified("duration")
                ? Math.max(1, Math.round(spell.duration.num()))
                : spell.wasParameterSpecified("lifetime")
                ? Math.max(1, Math.round(spell.lifetime.num())) : 60;
        durationSeconds = Math.min(Math.max(1, Tales.chanting.portalMaximumLifetimeSeconds), durationSeconds);
        int lifetimeTicks = Math.max(20, durationSeconds * 20);
        double minimumScale = Math.max(0.25D, Math.min(8.0D, Tales.chanting.portalMinimumSizeScale));
        double maximumScale = Math.max(minimumScale, Math.min(8.0D, Tales.chanting.portalMaximumSizeScale));
        float portalScale = (float) Math.max(minimumScale, Math.min(maximumScale,
                Math.max(0.25D, spell.size.num() / 2.0D)));
        double destinationX = safeDestination.getX() + 0.5D;
        double destinationY = safeDestination.getY();
        double destinationZ = safeDestination.getZ() + 0.5D;
        String linkId = UUID.randomUUID().toString();

        EntityChantPortal source = new EntityChantPortal(sourceWorld);
        source.configure(destinationDimension, safeDestination, destinationYaw,
                sourceWorld.getTotalWorldTime() + lifetimeTicks, lifetimeTicks, portalScale, linkId);
        source.setLocationAndAngles(sourceX, sourceY, sourceZ, sourceYaw, 0.0F);
        EntityChantPortal destination = new EntityChantPortal(destinationWorld);
        destination.configure(sourceWorld.provider.getDimension(), new BlockPos(sourceX, sourceY, sourceZ), sourceYaw,
                destinationWorld.getTotalWorldTime() + lifetimeTicks, lifetimeTicks, portalScale, linkId);
        if (destinationDimension != sourceWorld.provider.getDimension()) {
            destination.setLinkedExit(sourceX, sourceY, sourceZ);
        }
        destination.setLocationAndAngles(destinationX, destinationY, destinationZ, destinationYaw, 0.0F);

        boolean sourceCreated = sourceWorld.spawnEntity(source);
        boolean destinationCreated = sourceCreated && destinationWorld.spawnEntity(destination);
        if (!destinationCreated) {
            if (sourceCreated) source.setDead();
            destination.setDead();
            player.sendMessage(new TextComponentString("Could not create both ends of the portal."));
            return false;
        }
        return true;
    }

    /** Closing either entrance also starts the linked entrance's closing animation. */
    public static void closeLinkedPortals(EntityChantPortal portal) {
        if (portal == null || portal.world.isRemote || portal.getLinkId().isEmpty()) return;
        rememberClosedLink(portal.getLinkId());
        MinecraftServer server = portal.getServer();
        if (server == null) return;
        String linkId = portal.getLinkId();
        for (WorldServer world : server.worlds) {
            if (world == null) continue;
            for (Entity entity : world.loadedEntityList) {
                if (entity instanceof EntityChantPortal && entity != portal) {
                    EntityChantPortal linked = (EntityChantPortal) entity;
                    if (linkId.equals(linked.getLinkId())) linked.closeFromPair();
                }
            }
        }
    }

    /** Keeps a close request valid if the far entrance's chunk is unloaded when Undo Magic is cast. */
    public static boolean isLinkClosed(String linkId) {
        if (linkId == null || linkId.isEmpty()) return false;
        long now = System.currentTimeMillis();
        Long until = CLOSED_LINKS.get(linkId);
        if (until == null) return false;
        if (now >= until) {
            CLOSED_LINKS.remove(linkId);
            return false;
        }
        return true;
    }

    private static void rememberClosedLink(String linkId) {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, Long>> iterator = CLOSED_LINKS.entrySet().iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getValue() <= now) iterator.remove();
        }
        long retentionMillis = Math.max(60_000L,
                Math.min(3_600_000L, Math.max(1L, Tales.chanting.portalMaximumLifetimeSeconds) * 1000L));
        CLOSED_LINKS.put(linkId, now + retentionMillis);
    }

    private static int[] portalCoordinates(List<String> words) {
        if (words == null) return null;
        for (int i = 0; i + 1 < words.size(); i++) {
            if (!"portal".equalsIgnoreCase(words.get(i))) continue;
            try {
                return new int[]{Integer.parseInt(words.get(i + 1)), Integer.parseInt(words.get(i + 2)),
                        Integer.parseInt(words.get(i + 3))};
            } catch (RuntimeException ignored) {
                return null;
            }
        }
        return null;
    }

    private static boolean hasPortalDimensionParameter(List<String> words) {
        if (words == null) return false;
        for (int i = 0; i + 1 < words.size(); i++) {
            if ("portal".equalsIgnoreCase(words.get(i)) && "dim".equalsIgnoreCase(words.get(i + 1))) return true;
        }
        return false;
    }

    private static Integer portalDimensionParameter(List<String> words) {
        if (words == null) return null;
        for (int i = 0; i + 2 < words.size(); i++) {
            if ("portal".equalsIgnoreCase(words.get(i)) && "dim".equalsIgnoreCase(words.get(i + 1))) {
                try { return Integer.parseInt(words.get(i + 2)); }
                catch (NumberFormatException ignored) { return null; }
            }
        }
        return null;
    }

    /** Chooses a bounded random anchor near the dimension spawn; safe-floor resolution handles terrain and void. */
    private static BlockPos randomDestinationAnchor(WorldServer world) {
        BlockPos spawn = world.getSpawnPoint();
        if (spawn == null) return null;
        final int radius = 512;
        for (int attempt = 0; attempt < 16; attempt++) {
            int x = spawn.getX() + world.rand.nextInt(radius * 2 + 1) - radius;
            int z = spawn.getZ() + world.rand.nextInt(radius * 2 + 1) - radius;
            BlockPos candidate = new BlockPos(x, spawn.getY(), z);
            if (world.getWorldBorder().contains(candidate)) return candidate;
        }
        return spawn;
    }

    /** Chooses a random anchor in the End's central island, outside the bedrock fountain. */
    private static BlockPos randomEndIslandAnchor(WorldServer world) {
        int radius = 24 + world.rand.nextInt(41);
        double angle = world.rand.nextDouble() * Math.PI * 2.0D;
        int x = (int) Math.round(Math.cos(angle) * radius);
        int z = (int) Math.round(Math.sin(angle) * radius);
        return new BlockPos(x, 64, z);
    }

    /** Retries a bounded number of central-island anchors until a safe arrival floor is found. */
    private static BlockPos findRandomSafeEndIslandPosition(WorldServer world, float exitYaw, BlockPos firstAnchor) {
        BlockPos anchor = firstAnchor;
        for (int attempt = 0; attempt < 16; attempt++) {
            if (anchor == null) anchor = randomEndIslandAnchor(world);
            BlockPos safe = findSafePosition(world, anchor, exitYaw, 8);
            if (safe != null) {
                int distanceSquared = safe.getX() * safe.getX() + safe.getZ() * safe.getZ();
                // The inner bound excludes the fountain; the outer bound keeps arrivals on the
                // central island even when the local safe-floor search moves away from its anchor.
                if (distanceSquared >= 20 * 20 && distanceSquared <= 80 * 80) return safe;
            }
            anchor = null;
        }
        return null;
    }

    private static int dimensionParameter(List<String> words, int fallback) {
        if (words == null) return fallback;
        for (int i = 0; i + 2 < words.size(); i++) {
            if ("change".equalsIgnoreCase(words.get(i)) && "dim".equalsIgnoreCase(words.get(i + 1))) {
                try { return Integer.parseInt(words.get(i + 2)); }
                catch (NumberFormatException ignored) { return fallback; }
            }
        }
        return fallback;
    }

    /** Finds a solid floor with a collision-free 0.6 by 1.8 player-sized arrival volume. */
    private static BlockPos findSafePosition(WorldServer world, BlockPos anchor, float exitYaw) {
        return findSafePosition(world, anchor, exitYaw, 24);
    }

    /** Finds a safe floor within a bounded horizontal search around the requested anchor. */
    private static BlockPos findSafePosition(WorldServer world, BlockPos anchor, float exitYaw,
                                             int horizontalRadius) {
        if (world == null || anchor == null) return null;
        BlockPos origin = anchor;
        int maxY = Math.max(3, world.getActualHeight() - 3);
        int centerY = Math.max(1, Math.min(maxY, origin.getY()));
        int maxVerticalOffset = Math.min(128, world.getActualHeight());
        int maxHorizontalRadius = Math.max(0, Math.min(128, horizontalRadius));
        for (int radius = 0; radius <= maxHorizontalRadius; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    // Search by vertical distance from the requested Y. This lets
                    // an underground request prefer a nearby cave floor, while a
                    // sky request prefers a nearby surface floor instead of a
                    // much lower cave. At equal distance, prefer the spot above.
                    for (int offset = 0; offset <= maxVerticalOffset; offset++) {
                        int up = centerY + offset;
                        if (up <= maxY) {
                            BlockPos feet = new BlockPos(origin.getX() + dx, up, origin.getZ() + dz);
                            if (isSafeFloor(world, feet, exitYaw)) return feet;
                        }
                        int down = centerY - offset;
                        if (offset > 0 && down >= 1) {
                            BlockPos feet = new BlockPos(origin.getX() + dx, down, origin.getZ() + dz);
                            if (isSafeFloor(world, feet, exitYaw)) return feet;
                        }
                    }
                }
            }
        }
        return null;
    }

    private static boolean isSafeFloor(WorldServer world, BlockPos feet, float exitYaw) {
        BlockPos floor = feet.down();
        if (feet.getY() < 1 || feet.getY() >= world.getActualHeight() - 2
                || !world.getWorldBorder().contains(feet)) return false;

        // A far portal destination is normally outside the player's loaded chunk radius.
        // Load only the candidate chunk as the bounded radius search reaches it; otherwise
        // the search falsely reports no safe spot and silently falls back to the world spawn.
        if (!world.isBlockLoaded(feet)) world.getChunkFromBlockCoords(feet);
        if (!world.isBlockLoaded(feet) || !world.isBlockLoaded(floor)) return false;
        IBlockState floorState = world.getBlockState(floor);
        if (!floorState.getMaterial().blocksMovement() || floorState.getMaterial().isLiquid()
                || floorState.getBlock() == Blocks.MAGMA || floorState.getBlock() == Blocks.CACTUS
                || floorState.getBlock() == Blocks.FIRE || floorState.getBlock() == Blocks.LAVA) return false;
        // A 1.8-block-tall player fits in the normal two-block-high cave
        // clearance. Requiring a third full block here incorrectly rejects
        // safe underground destinations and sends the search up to the surface.
        for (int y = 0; y < 2; y++) {
            BlockPos clear = feet.up(y);
            if (!world.isBlockLoaded(clear)) return false;
            IBlockState state = world.getBlockState(clear);
            if (!(world.isAirBlock(clear) || state.getMaterial().isReplaceable()
                    || state.getBlock().isReplaceable(world, clear)) || state.getMaterial().isLiquid()) return false;
        }
        AxisAlignedBB arrival = new AxisAlignedBB(feet.getX() + 0.2D, feet.getY(), feet.getZ() + 0.2D,
                feet.getX() + 0.8D, feet.getY() + 1.8D, feet.getZ() + 0.8D);
        if (!world.getCollisionBoxes(null, arrival).isEmpty()) return false;

        // The traveller exits just beyond the portal plane, not at its center.
        // Validate both actual rotated exit points used by EntityChantPortal.transfer.
        // Checking unrelated cardinal directions can reject a safe floor near a slope
        // or shoreline and send the player to a much lower cave instead.
        for (int side : new int[]{-1, 1}) {
            double exitDistance = side * 0.95D; // player width (0.6) / 2 + transfer clearance (0.65)
            double yawRadians = Math.toRadians(exitYaw);
            double exitX = feet.getX() + 0.5D - Math.sin(yawRadians) * exitDistance;
            double exitZ = feet.getZ() + 0.5D + Math.cos(yawRadians) * exitDistance;
            BlockPos exitFloor = new BlockPos(exitX, feet.getY() - 1, exitZ);
            if (!world.getWorldBorder().contains(exitFloor)) return false;
            if (!world.isBlockLoaded(exitFloor)) world.getChunkFromBlockCoords(exitFloor);
            if (!world.isBlockLoaded(exitFloor)
                    || !isSafeArrivalFloor(world.getBlockState(exitFloor))) return false;

            AxisAlignedBB exitBox = new AxisAlignedBB(exitX - 0.3D, feet.getY(), exitZ - 0.3D,
                    exitX + 0.3D, feet.getY() + 1.8D, exitZ + 0.3D);
            if (!world.getCollisionBoxes(null, exitBox).isEmpty()) return false;
            for (int y = 0; y < 2; y++) {
                if (world.getBlockState(new BlockPos(exitX, feet.getY() + y, exitZ))
                        .getMaterial().isLiquid()) return false;
            }
        }
        return true;
    }

    /** Validate the actual exit without generating terrain at the crossing. */
    public static boolean canArrive(WorldServer world, net.minecraft.entity.player.EntityPlayerMP player,
                                    double x, double y, double z, double floorY) {
        AxisAlignedBB box = player.getEntityBoundingBox().offset(x - player.posX, y - player.posY, z - player.posZ);
        BlockPos feet = new BlockPos(x, y, z);
        if (y < 0 || box.maxY > world.getActualHeight() || !world.getWorldBorder().contains(feet)
                || !world.isAreaLoaded(new BlockPos(box.minX, box.minY, box.minZ),
                        new BlockPos(box.maxX, box.maxY, box.maxZ))
                || !world.getCollisionBoxes(null, box).isEmpty() || world.containsAnyLiquid(box)) return false;
        if (player.capabilities.isFlying) return true;
        // A jumping player may have air below them. Check for safe footing all
        // the way down to the chosen exit floor, never a void or lava landing.
        int bottom = Math.max(0, Math.min(feet.getY() - 1, (int) Math.floor(floorY) - 1));
        for (int h = feet.getY(); h >= bottom; h--) {
            IBlockState state = world.getBlockState(new BlockPos(x, h, z));
            if (state.getMaterial().isLiquid() || state.getBlock() == Blocks.FIRE) return false;
            if (state.getMaterial().blocksMovement()) return isSafeArrivalFloor(state);
        }
        return false;
    }

    private static boolean isSafeArrivalFloor(IBlockState state) {
        return state.getMaterial().blocksMovement() && !state.getMaterial().isLiquid()
                && state.getBlock() != Blocks.MAGMA && state.getBlock() != Blocks.CACTUS
                && state.getBlock() != Blocks.FIRE && state.getBlock() != Blocks.LAVA;
    }
}
