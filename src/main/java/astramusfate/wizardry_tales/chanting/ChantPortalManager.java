package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.data.chanting.SpellParams;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.ChantWorker;
import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.entity.construct.EntityChantPortal;
import net.minecraft.nbt.NBTTagCompound;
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
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;
import net.minecraft.world.DimensionType;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;

import java.util.List;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/** Server-side creation and safe destination selection for paired Chanting portals. */
public final class ChantPortalManager {
    private static final Map<String, Long> CLOSED_LINKS = new HashMap<>();
    private static final String PENDING_ENTITY_UUID = "PortalEntity";
    private static final double DEFAULT_PORTAL_REACH = 4.0D;
    private static final double MAX_PORTAL_REACH = 128.0D;
    /** Maximum block positions examined by one safe-arrival search. */
    private static final int MAX_SAFE_POSITION_PROBES = 4096;
    /** Maximum previously generated chunks loaded by one safe-arrival search. */
    private static final int MAX_SAFE_SEARCH_CHUNKS = 8;
    /** Total bounded work when sampling multiple safe Nether destinations. */
    private static final int MAX_NETHER_SAFE_POSITION_PROBES = 32768;
    private static final int MAX_NETHER_SAFE_SEARCH_CHUNKS = 16;
    private static final int MAX_NETHER_ANCHORS = 8;
    private static final int NETHER_PROBES_PER_ORIENTATION = 2048;
    /** First-use Nether search generates at most a small 3-by-3 area around its spawn. */
    private static final int MAX_NETHER_GENERATED_SEARCH_CHUNKS = 9;

    private ChantPortalManager() { }

    public static void registerPendingHandler(FMLServerStartingEvent event) {
        PendingMagicOperations.registerHandler(PendingMagicOperations.PORTAL_TWO_POINT,
                new PendingMagicOperations.Handler() {
                    @Override public boolean validate(WorldServer world, PendingMagicOperations.Operation operation,
                                                      NBTTagCompound stage, EntityPlayerMP owner) {
                        if (stage == null || owner == null || !owner.isEntityAlive()) return false;
                        if (!stage.hasKey("Dimension") || stage.getInteger("Dimension") != owner.dimension) return false;
                        double x = stage.getDouble("X"), y = stage.getDouble("Y"), z = stage.getDouble("Z");
                        return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)
                                && y >= 0.0D && y < world.getActualHeight()
                                && world.getWorldBorder().contains(new BlockPos(x, y, z))
                                && validOrientation(stage) && distinctEndpoint(operation, stage);
                    }

                    @Override public boolean complete(WorldServer world, PendingMagicOperations.Operation operation,
                                                       EntityPlayerMP owner) {
                        return completePendingPortal(world, operation, owner);
                    }

                    @Override public void cancel(WorldServer world, PendingMagicOperations.Operation operation,
                                                 boolean loadStoredChunks) {
                        if (world == null || operation == null || world.getMinecraftServer() == null) return;
                        String operationId = operation.id.toString();
                        for (WorldServer dimension : world.getMinecraftServer().worlds) {
                            if (dimension == null) continue;
                            for (Entity entity : new java.util.ArrayList<>(dimension.loadedEntityList)) {
                                if (entity instanceof EntityChantPortal) {
                                    EntityChantPortal endpoint = (EntityChantPortal) entity;
                                    if (operationId.equals(endpoint.getPendingOperationId())) {
                                        endpoint.closePendingFromOperation();
                                    }
                                }
                            }
                        }
                        if (loadStoredChunks && operation.getStageCount() > 0) {
                            NBTTagCompound first = operation.getStage(0);
                            if (first != null && first.hasUniqueId(PENDING_ENTITY_UUID)) {
                                EntityChantPortal endpoint = loadPortalAt(world.getMinecraftServer(),
                                        first.getInteger("Dimension"), first.getDouble("X"), first.getDouble("Y"),
                                        first.getDouble("Z"), first.getUniqueId(PENDING_ENTITY_UUID));
                                if (endpoint != null && operationId.equals(endpoint.getPendingOperationId())) {
                                    endpoint.closePendingFromOperation();
                                }
                            }
                        }
                    }
                });
    }

    public static boolean createPair(EntityLivingBase caster, SpellParams spell) {
        return createPair(caster, spell, () -> true);
    }

    public static boolean createPair(EntityLivingBase caster, SpellParams spell, BooleanSupplier payMana) {
        if (caster == null || spell == null || spell.world.isRemote
                || !(caster instanceof EntityPlayerMP)) return false;
        EntityPlayerMP player = (EntityPlayerMP) caster;
        MinecraftServer server = player.getServer();
        if (server == null) return false;
        // Resolve `range` from the whole chant so a parameter written after
        // `portal` still controls placement and extended-range mana cost.
        ChantWorker.setRangeCostMultiplier((float) portalPlacementRange(spell));

        List<String> words = spell.originalWords;
        Integer portalDimension = portalDimensionParameter(words);
        if (hasPortalDimensionParameter(words) && portalDimension == null) {
            player.sendMessage(new TextComponentString("Use portal dim <dimension ID> for a random safe destination."));
            return false;
        }
        int[] coordinates = portalCoordinates(words);
        boolean randomDestination = portalDimension != null;
        if (coordinates == null && !randomDestination) {
            return createTwoPointEndpoint(player, spell, payMana);
        }
        int destinationDimension = portalDimension != null
                ? portalDimension : dimensionParameter(words, player.dimension);
        WorldServer sourceWorld = player.getServerWorld();
        // Coordinate destinations keep their original surface-targeted
        // entrance. `portal dim <id>` can instead use an aimed air point.
        PortalEndpointPlacement sourcePlacement = resolvePortalPlacement(player, spell, coordinates != null);
        if (sourcePlacement == null) {
            PortalTargetMode mode = coordinates != null ? PortalTargetMode.BLOCK : portalTargetMode(words);
            player.sendMessage(new TextComponentString(mode == PortalTargetMode.BLOCK || coordinates != null
                    ? "Aim at a block surface to create this portal."
                    : mode == PortalTargetMode.ENTITY
                    ? "Aim at an entity to create this portal."
                    : "That portal point is outside the world or its generated area."));
            return false;
        }
        PortalTransform.Vector sourceCenter = sourcePlacement.center;
        PortalTransform.Vector sourceNormal = sourcePlacement.normal;
        PortalTransform.Vector sourceUp = sourcePlacement.up;
        float sourceYaw = sourcePlacement.yaw;
        float destinationYaw = sourceYaw + 180.0F;
        WorldServer destinationWorld = server.getWorld(destinationDimension);
        if (destinationWorld == null) {
            player.sendMessage(new TextComponentString("That portal destination dimension is unavailable."));
            return false;
        }

        boolean endDestination = destinationWorld.provider.getDimensionType() == DimensionType.THE_END;
        boolean netherDestination = destinationWorld.provider.getDimensionType() == DimensionType.NETHER;
        // Keep End arrivals on the main island, but spread them around the fountain instead of
        // resolving every request from the bedrock platform at the dimension origin.
        BlockPos requested = endDestination ? randomEndIslandAnchor(destinationWorld) : randomDestination
                ? randomDestinationAnchor(destinationWorld)
                : new BlockPos(coordinates[0], coordinates[1], coordinates[2]);
        // Explicit coordinates may name a previously generated but currently unloaded chunk.
        // The bounded nearby search may load a few more generated chunks, but never creates terrain.
        if (!randomDestination && !endDestination && requested != null
                && !destinationWorld.isBlockLoaded(requested)
                && destinationWorld.getChunkProvider().isChunkGeneratedAt(requested.getX() >> 4,
                requested.getZ() >> 4)) {
            destinationWorld.getChunkFromBlockCoords(requested);
        }
        SafePortalDestination safeDestination;
        if (endDestination) {
            BlockPos safe = findRandomSafeEndIslandPosition(destinationWorld, destinationYaw, requested);
            safeDestination = safe == null ? null : new SafePortalDestination(safe, destinationYaw);
        } else if (netherDestination && randomDestination) {
            safeDestination = findRandomSafeNetherDestination(destinationWorld, destinationYaw, requested);
        } else {
            BlockPos safe = findSafePosition(destinationWorld, requested, destinationYaw, 24);
            safeDestination = safe == null ? null : new SafePortalDestination(safe, destinationYaw);
        }
        if (safeDestination == null && !endDestination && !(netherDestination && randomDestination)) {
            BlockPos spawn = destinationWorld.getSpawnPoint();
            BlockPos safe = findSafePosition(destinationWorld, spawn, destinationYaw);
            if (safe != null) {
                safeDestination = new SafePortalDestination(safe, destinationYaw);
                player.sendMessage(new TextComponentString(randomDestination
                        ? "No safe random portal location was found; using the dimension spawn instead."
                        : "No safe portal location was found near the requested coordinates; using the dimension spawn instead."));
            }
        }
        if (safeDestination == null) {
            player.sendMessage(new TextComponentString(netherDestination
                    ? "No safe Nether landing with clear space on both sides was found. Try the chant again for another location."
                    : "No safe open portal destination was found in that dimension."));
            return false;
        }
        float actualDestinationYaw = safeDestination.yaw;
        PortalTransform.Vector exitNormal = PortalTransform.normalForYaw(actualDestinationYaw);
        PortalTransform.Vector exitUp = new PortalTransform.Vector(0.0D, 1.0D, 0.0D);

        if (payMana != null && !payMana.getAsBoolean()) return false;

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
        double sourceX = sourceCenter.x, sourceY = sourceCenter.y, sourceZ = sourceCenter.z;
        double destinationX = safeDestination.position.getX() + 0.5D;
        double destinationY = safeDestination.position.getY();
        double destinationZ = safeDestination.position.getZ() + 0.5D;
        String linkId = UUID.randomUUID().toString();

        EntityChantPortal source = new EntityChantPortal(sourceWorld);
        source.configure(destinationDimension, safeDestination.position, actualDestinationYaw,
                sourceWorld.getTotalWorldTime() + lifetimeTicks, lifetimeTicks, portalScale, linkId);
        source.setPortalBasis(sourceNormal, sourceUp);
        source.setDestinationBasis(exitNormal, exitUp);
        source.setLocationAndAngles(sourceX, sourceY - source.height * 0.5D, sourceZ, sourceYaw, 0.0F);
        EntityChantPortal destination = new EntityChantPortal(destinationWorld);
        destination.configure(sourceWorld.provider.getDimension(), new BlockPos(sourceX, sourceY, sourceZ), sourceYaw,
                destinationWorld.getTotalWorldTime() + lifetimeTicks, lifetimeTicks, portalScale, linkId);
        destination.setPortalBasis(exitNormal, exitUp);
        destination.setDestinationBasis(sourceNormal, sourceUp);
        source.setLinkedExit(destinationX, destinationY, destinationZ);
        destination.setLinkedExit(sourceX, sourceY - source.height * 0.5D, sourceZ);
        destination.setLocationAndAngles(destinationX, destinationY, destinationZ, actualDestinationYaw, 0.0F);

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

    private static boolean createTwoPointEndpoint(EntityPlayerMP player, SpellParams spell, BooleanSupplier payMana) {
        if (spell.pendingPortalStageUsed) return false;
        spell.pendingPortalStageUsed = true;
        NBTTagCompound stage = captureEndpoint(player, spell);
        if (stage == null) {
            PortalTargetMode mode = portalTargetMode(spell.originalWords);
            player.sendMessage(new TextComponentString(mode == PortalTargetMode.BLOCK
                    ? "Aim at a block surface to place a portal endpoint."
                    : mode == PortalTargetMode.ENTITY
                    ? "Aim at an entity to place a portal endpoint."
                    : "Aim into open space within the generated world area to place a portal endpoint."));
            return false;
        }
        PendingMagicOperations.Operation pending = PendingMagicOperations.find(
                player.world, player.getUniqueID(), PendingMagicOperations.PORTAL_TWO_POINT);
        if (pending != null) {
            if (!validPendingStage(player, stage)) {
                player.sendMessage(new TextComponentString("That portal endpoint cannot be placed here."));
                return false;
            }
            if (payMana != null && !payMana.getAsBoolean()) return false;
            if (PendingMagicOperations.advance(player.getServerWorld(), pending.id, player.getUniqueID(),
                    PendingMagicOperations.PORTAL_TWO_POINT, stage, player)) {
                player.sendMessage(new TextComponentString("The two portal endpoints are now connected."));
                return true;
            }
            player.sendMessage(new TextComponentString("The pending portal could not be completed; its unlinked endpoint is closing."));
            return false;
        }

        WorldServer sourceWorld = player.getServerWorld();
        int lifetimeSeconds = Math.max(30, Math.min(1800, Tales.chanting.portalPendingLifetimeSeconds));
        long expiry = System.currentTimeMillis() + lifetimeSeconds * 1000L;
        EntityChantPortal endpoint = createEndpoint(sourceWorld, stage, "");
        UUID endpointId = endpoint.getUniqueID();
        stage.setUniqueId(PENDING_ENTITY_UUID, endpointId);
        PendingMagicOperations.Operation operation = PendingMagicOperations.start(sourceWorld,
                player.getUniqueID(), PendingMagicOperations.PORTAL_TWO_POINT, 2, expiry, stage, player);
        if (operation == null) {
            player.sendMessage(new TextComponentString("A pending portal could not be started. Try again after an existing operation expires."));
            return false;
        }

        if (!sourceWorld.spawnEntity(endpoint)) {
            PendingMagicOperations.cancel(sourceWorld, operation.id, false);
            player.sendMessage(new TextComponentString("Could not create the unlinked portal endpoint."));
            return false;
        }
        endpoint.setPendingOperation(operation.id, player.getUniqueID(), expiry);
        if (payMana != null && !payMana.getAsBoolean()) {
            PendingMagicOperations.cancel(sourceWorld, operation.id, false);
            return false;
        }
        // A first endpoint is pending preparation; award progression only when
        // its second endpoint completes the operation.
        spell.progressionEligible = false;
        player.sendMessage(new TextComponentString("Unlinked portal created. Cast `mana, portal` again at the second location to connect it."));
        return true;
    }

    private static NBTTagCompound captureEndpoint(EntityPlayerMP player, SpellParams spell) {
        if (player == null || spell == null || player.world == null) return null;
        PortalEndpointPlacement placement = resolvePortalPlacement(player, spell, false);
        if (placement == null) return null;
        PortalTransform.Vector center = placement.center;

        double minimumScale = Math.max(0.25D, Math.min(8.0D, Tales.chanting.portalMinimumSizeScale));
        double maximumScale = Math.max(minimumScale, Math.min(8.0D, Tales.chanting.portalMaximumSizeScale));
        double scale = Math.max(minimumScale, Math.min(maximumScale, Math.max(0.25D, spell.size.num() / 2.0D)));
        int durationSeconds = spell.wasParameterSpecified("duration")
                ? Math.max(1, Math.round(spell.duration.num()))
                : spell.wasParameterSpecified("lifetime") ? Math.max(1, Math.round(spell.lifetime.num())) : 60;
        durationSeconds = Math.min(Math.max(1, Tales.chanting.portalMaximumLifetimeSeconds), durationSeconds);

        NBTTagCompound stage = new NBTTagCompound();
        stage.setInteger("Dimension", player.dimension);
        stage.setDouble("X", center.x); stage.setDouble("Y", center.y); stage.setDouble("Z", center.z);
        stage.setDouble("NormalX", placement.normal.x); stage.setDouble("NormalY", placement.normal.y);
        stage.setDouble("NormalZ", placement.normal.z);
        stage.setDouble("UpX", placement.up.x); stage.setDouble("UpY", placement.up.y);
        stage.setDouble("UpZ", placement.up.z);
        stage.setFloat("Yaw", placement.yaw);
        stage.setFloat("Scale", (float) scale);
        stage.setInteger("DurationTicks", Math.max(20, durationSeconds * 20));
        return stage;
    }

    private enum PortalTargetMode { AIM, BLOCK, ENTITY }

    private static final class PortalEndpointPlacement {
        final PortalTransform.Vector center, normal, up;
        final float yaw;

        PortalEndpointPlacement(PortalTransform.Vector center, PortalTransform.Vector normal,
                                PortalTransform.Vector up, float yaw) {
            this.center = center;
            this.normal = normal;
            this.up = up;
            this.yaw = yaw;
        }
    }

    /** The last explicit shape controls portal targeting; no shape means aim into open space. */
    private static PortalTargetMode portalTargetMode(List<String> words) {
        PortalTargetMode mode = PortalTargetMode.AIM;
        if (words == null) return mode;
        for (int i = 0; i + 1 < words.size(); i++) {
            if (!"shape".equalsIgnoreCase(words.get(i))) continue;
            String shape = words.get(i + 1);
            if ("block".equalsIgnoreCase(shape) || "blocks".equalsIgnoreCase(shape)) {
                mode = PortalTargetMode.BLOCK;
            } else if ("entity".equalsIgnoreCase(shape) || "entities".equalsIgnoreCase(shape)) {
                mode = PortalTargetMode.ENTITY;
            } else {
                mode = PortalTargetMode.AIM;
            }
        }
        return mode;
    }

    /** Range is the distance along the caster's aim; the default preserves the old close placement. */
    private static double portalPlacementRange(SpellParams spell) {
        Double requested = null;
        List<String> words = spell == null ? null : spell.originalWords;
        if (words != null) {
            for (int i = 0; i + 1 < words.size(); i++) {
                if (!"range".equalsIgnoreCase(words.get(i))) continue;
                try {
                    double parsed = Double.parseDouble(words.get(i + 1));
                    if (Double.isFinite(parsed) && parsed > 0.0D) requested = parsed;
                } catch (NumberFormatException ignored) { }
            }
        }
        if (requested == null && spell != null && spell.wasParameterSpecified("range")) {
            requested = (double) spell.range.num();
        }
        double value = requested == null ? DEFAULT_PORTAL_REACH : requested;
        return Math.max(1.0D, Math.min(MAX_PORTAL_REACH, value));
    }

    private static PortalEndpointPlacement resolvePortalPlacement(EntityPlayerMP player, SpellParams spell,
                                                                   boolean requireBlockSurface) {
        if (player == null || spell == null || !(player.world instanceof WorldServer)) return null;
        WorldServer world = (WorldServer) player.world;
        PortalTargetMode mode = requireBlockSurface ? PortalTargetMode.BLOCK : portalTargetMode(spell.originalWords);
        double range = portalPlacementRange(spell);
        Vec3d start = player.getPositionEyes(1.0F);
        PortalTransform.Vector aim = PortalTransform.direction(player.rotationYaw, player.rotationPitch).normalize();

        if (mode == PortalTargetMode.ENTITY) {
            RayTraceResult entityHit = rayTracePortalEntity(world, player, spell, start, aim, range);
            if (entityHit == null || entityHit.entityHit == null) return null;
            Vec3d hit = entityHit.hitVec == null ? entityHit.entityHit.getPositionVector() : entityHit.hitVec;
            PortalTransform.Vector normal = aim.scale(-1.0D);
            PortalTransform.Vector center = new PortalTransform.Vector(hit.x, hit.y, hit.z)
                    .add(normal.scale(0.04D));
            return createEndpointPlacement(world, player, center, normal, aim);
        }

        RayTraceResult blockHit = rayTracePortalBlock(world, player, spell, start, aim, range);
        if (blockHit != null && blockHit.typeOfHit == RayTraceResult.Type.BLOCK
                && blockHit.getBlockPos() != null) {
            EnumFacing face = blockHit.sideHit == null ? EnumFacing.UP : blockHit.sideHit;
            PortalTransform.Vector normal = new PortalTransform.Vector(face.getFrontOffsetX(),
                    face.getFrontOffsetY(), face.getFrontOffsetZ());
            Vec3d hit = blockHit.hitVec == null
                    ? new Vec3d(blockHit.getBlockPos().getX() + 0.5D,
                    blockHit.getBlockPos().getY() + 0.5D, blockHit.getBlockPos().getZ() + 0.5D)
                    : blockHit.hitVec;
            PortalTransform.Vector center = new PortalTransform.Vector(hit.x, hit.y, hit.z)
                    .add(normal.scale(0.04D));
            return createEndpointPlacement(world, player, center, normal, aim);
        }
        if (mode == PortalTargetMode.BLOCK) return null;

        PortalTransform.Vector normal = aim.scale(-1.0D);
        PortalTransform.Vector center = new PortalTransform.Vector(start.x, start.y, start.z)
                .add(aim.scale(range));
        return createEndpointPlacement(world, player, center, normal, aim);
    }

    private static RayTraceResult rayTracePortalBlock(WorldServer world, EntityPlayerMP player, SpellParams spell,
                                                       Vec3d start, PortalTransform.Vector aim, double range) {
        RayTraceResult existing = spell == null ? null : spell.ray;
        if (existing != null && existing.typeOfHit == RayTraceResult.Type.BLOCK && existing.hitVec != null
                && start.squareDistanceTo(existing.hitVec) <= range * range) return existing;
        Vec3d end = start.addVector(aim.x * range, aim.y * range, aim.z * range);
        RayTraceResult hit = world.rayTraceBlocks(start, end, false, false, false);
        return hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK ? hit : null;
    }

    private static RayTraceResult rayTracePortalEntity(WorldServer world, EntityPlayerMP player, SpellParams spell,
                                                        Vec3d start, PortalTransform.Vector aim, double range) {
        RayTraceResult existing = spell == null ? null : spell.ray;
        if (existing != null && existing.typeOfHit == RayTraceResult.Type.ENTITY && existing.entityHit != null
                && existing.entityHit != player && existing.hitVec != null
                && start.squareDistanceTo(existing.hitVec) <= range * range) return existing;

        Vec3d end = start.addVector(aim.x * range, aim.y * range, aim.z * range);
        RayTraceResult blockHit = world.rayTraceBlocks(start, end, false, false, false);
        double closestDistance = blockHit != null && blockHit.typeOfHit == RayTraceResult.Type.BLOCK
                && blockHit.hitVec != null ? start.squareDistanceTo(blockHit.hitVec) : range * range;
        AxisAlignedBB search = player.getEntityBoundingBox().expand(aim.x * range,
                aim.y * range, aim.z * range).grow(1.0D);
        Entity closest = null;
        Vec3d closestHit = null;
        for (Entity candidate : world.getEntitiesInAABBexcluding(player, search,
                entity -> entity != null && entity.canBeCollidedWith() && !(entity instanceof EntityChantPortal))) {
            AxisAlignedBB bounds = candidate.getEntityBoundingBox().grow(candidate.getCollisionBorderSize());
            RayTraceResult intercept = bounds.calculateIntercept(start, end);
            Vec3d hit = intercept == null ? (bounds.contains(start) ? start : null) : intercept.hitVec;
            if (hit == null) continue;
            double distance = start.squareDistanceTo(hit);
            if (distance < closestDistance) {
                closestDistance = distance;
                closest = candidate;
                closestHit = hit;
            }
        }
        return closest == null ? null : new RayTraceResult(closest, closestHit);
    }

    private static PortalEndpointPlacement createEndpointPlacement(WorldServer world, EntityPlayerMP player,
                                                                    PortalTransform.Vector center,
                                                                    PortalTransform.Vector normal,
                                                                    PortalTransform.Vector aim) {
        if (world == null || player == null || center == null || normal == null || aim == null
                || !Double.isFinite(center.x) || !Double.isFinite(center.y) || !Double.isFinite(center.z)
                || center.y < 0.0D || center.y > world.getActualHeight() - 0.1D) return null;
        BlockPos position = new BlockPos(center.x, center.y, center.z);
        if (!world.getWorldBorder().contains(position)) return null;
        if (!world.isBlockLoaded(position)) {
            int chunkX = position.getX() >> 4;
            int chunkZ = position.getZ() >> 4;
            if (!world.getChunkProvider().isChunkGeneratedAt(chunkX, chunkZ)) return null;
            world.getChunkFromBlockCoords(position);
            if (!world.isBlockLoaded(position)) return null;
        }
        PortalTransform.Vector preferredUp = new PortalTransform.Vector(0.0D, 1.0D, 0.0D);
        if (Math.abs(normal.y) > 0.9D) {
            preferredUp = new PortalTransform.Vector(aim.x, 0.0D, aim.z);
            if (preferredUp.length() < 1.0E-6D) {
                preferredUp = PortalTransform.direction(player.rotationYaw, 0.0F);
            }
        }
        PortalTransform.Vector up = PortalTransform.orientationUp(normal, preferredUp);
        float yaw = (float) Math.toDegrees(Math.atan2(-normal.x, normal.z));
        return new PortalEndpointPlacement(center, normal.normalize(), up, yaw);
    }

    private static boolean validPendingStage(EntityPlayerMP player, NBTTagCompound stage) {
        return player != null && stage != null && stage.getInteger("Dimension") == player.dimension
                && Double.isFinite(stage.getDouble("X")) && Double.isFinite(stage.getDouble("Y"))
                && Double.isFinite(stage.getDouble("Z")) && stage.getDouble("Y") >= 0.0D
                && stage.getDouble("Y") < player.world.getActualHeight()
                && player.world.getWorldBorder().contains(new BlockPos(stage.getDouble("X"),
                stage.getDouble("Y"), stage.getDouble("Z"))) && validOrientation(stage);
    }

    private static boolean validOrientation(NBTTagCompound stage) {
        if (stage == null) return false;
        double nx = stage.getDouble("NormalX"), ny = stage.getDouble("NormalY"), nz = stage.getDouble("NormalZ");
        double ux = stage.getDouble("UpX"), uy = stage.getDouble("UpY"), uz = stage.getDouble("UpZ");
        if (!Double.isFinite(nx) || !Double.isFinite(ny) || !Double.isFinite(nz)
                || !Double.isFinite(ux) || !Double.isFinite(uy) || !Double.isFinite(uz)) return false;
        double normalLength = Math.sqrt(nx * nx + ny * ny + nz * nz);
        double upLength = Math.sqrt(ux * ux + uy * uy + uz * uz);
        double crossX = ny * uz - nz * uy, crossY = nz * ux - nx * uz, crossZ = nx * uy - ny * ux;
        double crossLength = Math.sqrt(crossX * crossX + crossY * crossY + crossZ * crossZ);
        return Double.isFinite(normalLength) && Double.isFinite(upLength) && Double.isFinite(crossLength)
                && normalLength > 1.0E-6D && upLength > 1.0E-6D && crossLength > 1.0E-6D;
    }

    private static boolean distinctEndpoint(PendingMagicOperations.Operation operation, NBTTagCompound stage) {
        if (operation == null || operation.getStageCount() == 0) return true;
        NBTTagCompound first = operation.getStage(0);
        if (first == null || first.getInteger("Dimension") != stage.getInteger("Dimension")) return true;
        double dx = stage.getDouble("X") - first.getDouble("X");
        double dy = stage.getDouble("Y") - first.getDouble("Y");
        double dz = stage.getDouble("Z") - first.getDouble("Z");
        return dx * dx + dy * dy + dz * dz >= 0.25D;
    }

    private static EntityChantPortal createEndpoint(WorldServer world, NBTTagCompound stage, String linkId) {
        double x = stage.getDouble("X"), centerY = stage.getDouble("Y"), z = stage.getDouble("Z");
        float yaw = stage.getFloat("Yaw");
        int ticks = stage.getInteger("DurationTicks");
        float scale = stage.getFloat("Scale");
        EntityChantPortal endpoint = new EntityChantPortal(world);
        endpoint.configure(stage.getInteger("Dimension"), new BlockPos(x, centerY, z), yaw,
                0L, Math.max(20, ticks), scale, linkId);
        endpoint.setPortalBasis(new PortalTransform.Vector(stage.getDouble("NormalX"),
                        stage.getDouble("NormalY"), stage.getDouble("NormalZ")),
                new PortalTransform.Vector(stage.getDouble("UpX"), stage.getDouble("UpY"), stage.getDouble("UpZ")));
        endpoint.setLocationAndAngles(x, centerY - endpoint.height * 0.5D, z, yaw, 0.0F);
        return endpoint;
    }

    private static boolean completePendingPortal(WorldServer currentWorld,
                                                 PendingMagicOperations.Operation operation,
                                                 EntityPlayerMP owner) {
        if (currentWorld == null || operation == null || operation.getStageCount() < 2) return false;
        MinecraftServer server = currentWorld.getMinecraftServer();
        NBTTagCompound firstStage = operation.getStage(0), secondStage = operation.getStage(1);
        if (server == null || firstStage == null || secondStage == null
                || !firstStage.hasUniqueId(PENDING_ENTITY_UUID)) return false;
        EntityChantPortal first = findPortal(server, firstStage.getUniqueId(PENDING_ENTITY_UUID));
        if (first == null) first = loadPortalAt(server, firstStage.getInteger("Dimension"),
                firstStage.getDouble("X"), firstStage.getDouble("Y"), firstStage.getDouble("Z"),
                firstStage.getUniqueId(PENDING_ENTITY_UUID));
        if (first == null || first.isClosing()
                || !operation.id.toString().equals(first.getPendingOperationId())) return false;

        WorldServer firstWorld = server.getWorld(firstStage.getInteger("Dimension"));
        WorldServer secondWorld = server.getWorld(secondStage.getInteger("Dimension"));
        if (firstWorld == null || secondWorld == null) return false;
        EntityChantPortal second = findPendingPortal(server, operation.id.toString(), secondStage);
        if (second == null) {
            second = createEndpoint(secondWorld, secondStage, "");
            second.setPendingOperation(operation.id, operation.owner,
                    operation.expiresAt);
            if (!secondWorld.spawnEntity(second)) return false;
        }

        int duration = Math.max(20, Math.min(firstStage.getInteger("DurationTicks"), secondStage.getInteger("DurationTicks")));
        float scale = Math.max(0.25F, Math.min(firstStage.getFloat("Scale"), secondStage.getFloat("Scale")));
        // The operation ID is a stable link ID. If the server stops between
        // configuring either endpoint, the saved operation can safely retry.
        String linkId = operation.id.toString();
        double firstX = firstStage.getDouble("X"), firstCenterY = firstStage.getDouble("Y"), firstZ = firstStage.getDouble("Z");
        double secondX = secondStage.getDouble("X"), secondCenterY = secondStage.getDouble("Y"), secondZ = secondStage.getDouble("Z");
        float firstYaw = firstStage.getFloat("Yaw"), secondYaw = secondStage.getFloat("Yaw");
        BlockPos secondAnchor = new BlockPos(secondX, secondCenterY - second.height * 0.5D, secondZ);
        BlockPos firstAnchor = new BlockPos(firstX, firstCenterY - first.height * 0.5D, firstZ);

        first.configure(secondWorld.provider.getDimension(), secondAnchor, secondYaw,
                firstWorld.getTotalWorldTime() + duration, duration, scale, linkId);
        first.setLocationAndAngles(firstX, firstCenterY - first.height * 0.5D, firstZ, firstYaw, 0.0F);
        first.setPortalBasis(stageNormal(firstStage), stageUp(firstStage));
        first.setDestinationBasis(stageNormal(secondStage), stageUp(secondStage));
        first.setLinkedExit(secondX, secondCenterY - second.height * 0.5D, secondZ);
        second.configure(firstWorld.provider.getDimension(), firstAnchor, firstYaw,
                secondWorld.getTotalWorldTime() + duration, duration, scale, linkId);
        second.setLocationAndAngles(secondX, secondCenterY - second.height * 0.5D, secondZ, secondYaw, 0.0F);
        second.setPortalBasis(stageNormal(secondStage), stageUp(secondStage));
        second.setDestinationBasis(stageNormal(firstStage), stageUp(firstStage));
        second.setLinkedExit(firstX, firstCenterY - first.height * 0.5D, firstZ);
        // Both endpoints are fully configured before either can be traversed.
        // The operation marker stays on the entities until this is complete,
        // allowing recovery to identify a partially finished pair.
        first.clearPendingOperation();
        second.clearPendingOperation();
        PortalEndpointTickets.attach(first);
        PortalEndpointTickets.attach(second);
        return true;
    }

    private static PortalTransform.Vector stageNormal(NBTTagCompound stage) {
        return new PortalTransform.Vector(stage.getDouble("NormalX"), stage.getDouble("NormalY"),
                stage.getDouble("NormalZ")).normalize();
    }

    private static PortalTransform.Vector stageUp(NBTTagCompound stage) {
        return new PortalTransform.Vector(stage.getDouble("UpX"), stage.getDouble("UpY"),
                stage.getDouble("UpZ"));
    }

    private static EntityChantPortal findPortal(MinecraftServer server, UUID id) {
        if (server == null || id == null) return null;
        for (WorldServer world : server.worlds) {
            if (world == null) continue;
            for (Entity entity : world.loadedEntityList) {
                if (entity instanceof EntityChantPortal && id.equals(entity.getUniqueID())) return (EntityChantPortal) entity;
            }
        }
        return null;
    }

    private static EntityChantPortal findPendingPortal(MinecraftServer server, String operationId,
                                                       NBTTagCompound stage) {
        if (server == null || operationId == null || stage == null) return null;
        for (WorldServer world : server.worlds) {
            if (world == null || world.provider.getDimension() != stage.getInteger("Dimension")) continue;
            for (Entity entity : world.loadedEntityList) {
                if (entity instanceof EntityChantPortal) {
                    EntityChantPortal portal = (EntityChantPortal) entity;
                    if (operationId.equals(portal.getPendingOperationId())
                            && Math.abs(portal.posX - stage.getDouble("X")) < 0.01D
                            && Math.abs(portal.getPortalCenterY() - stage.getDouble("Y")) < 0.01D
                            && Math.abs(portal.posZ - stage.getDouble("Z")) < 0.01D) return portal;
                }
            }
        }
        WorldServer targetWorld = server.getWorld(stage.getInteger("Dimension"));
        if (targetWorld != null) {
            BlockPos pos = new BlockPos(stage.getDouble("X"), stage.getDouble("Y"), stage.getDouble("Z"));
            if (!targetWorld.isBlockLoaded(pos)
                    && targetWorld.getChunkProvider().isChunkGeneratedAt(pos.getX() >> 4, pos.getZ() >> 4)) {
                targetWorld.getChunkFromChunkCoords(pos.getX() >> 4, pos.getZ() >> 4);
                for (Entity entity : targetWorld.loadedEntityList) {
                    if (entity instanceof EntityChantPortal) {
                        EntityChantPortal portal = (EntityChantPortal) entity;
                        if (operationId.equals(portal.getPendingOperationId())
                                && Math.abs(portal.posX - stage.getDouble("X")) < 0.01D
                                && Math.abs(portal.getPortalCenterY() - stage.getDouble("Y")) < 0.01D
                                && Math.abs(portal.posZ - stage.getDouble("Z")) < 0.01D) return portal;
                    }
                }
            }
        }
        return null;
    }

    private static EntityChantPortal loadPortalAt(MinecraftServer server, int dimension,
                                                   double x, double y, double z, UUID id) {
        if (server == null || id == null) return null;
        EntityChantPortal portal = findPortal(server, id);
        if (portal != null) return portal;
        WorldServer world = server.getWorld(dimension);
        if (world == null) return null;
        BlockPos pos = new BlockPos(x, y, z);
        if (!world.isBlockLoaded(pos)) {
            if (!world.getChunkProvider().isChunkGeneratedAt(pos.getX() >> 4, pos.getZ() >> 4)) return null;
            world.getChunkFromChunkCoords(pos.getX() >> 4, pos.getZ() >> 4);
        }
        return findPortal(server, id);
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
        // A random portal must not synchronously generate brand-new terrain.
        // Safe-floor resolution may load only a small bounded set of generated chunks.
        for (int attempt = 0; attempt < 64; attempt++) {
            int x = spawn.getX() + world.rand.nextInt(radius * 2 + 1) - radius;
            int z = spawn.getZ() + world.rand.nextInt(radius * 2 + 1) - radius;
            BlockPos candidate = new BlockPos(x, spawn.getY(), z);
            if (world.getWorldBorder().contains(candidate)
                    && world.getChunkProvider().isChunkGeneratedAt(x >> 4, z >> 4)) return candidate;
        }
        return spawn;
    }

    /** Chooses a random anchor in the End's central island, outside the bedrock fountain. */
    private static BlockPos randomEndIslandAnchor(WorldServer world) {
        int radius = 24 + world.rand.nextInt(41);
        double angle = world.rand.nextDouble() * Math.PI * 2.0D;
        int x = (int) Math.round(Math.cos(angle) * radius);
        int z = (int) Math.round(Math.sin(angle) * radius);
        BlockPos candidate = new BlockPos(x, 64, z);
        return world.getChunkProvider().isChunkGeneratedAt(x >> 4, z >> 4) ? candidate : null;
    }

    /** Retries a bounded number of central-island anchors until a safe arrival floor is found. */
    private static BlockPos findRandomSafeEndIslandPosition(WorldServer world, float exitYaw, BlockPos firstAnchor) {
        BlockPos anchor = firstAnchor;
        for (int attempt = 0; attempt < 8; attempt++) {
            if (anchor == null) anchor = randomEndIslandAnchor(world);
            if (anchor == null) continue;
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

    /**
     * Nether terrain and caves often only have a safe exit when the destination
     * portal faces along one of two perpendicular axes. Try several generated
     * locations and both axes under one shared search budget.
     */
    private static SafePortalDestination findRandomSafeNetherDestination(WorldServer world, float preferredYaw,
                                                                          BlockPos firstAnchor) {
        if (world == null) return null;
        SafeSearchBudget budget = new SafeSearchBudget(MAX_NETHER_SAFE_POSITION_PROBES,
                MAX_NETHER_SAFE_SEARCH_CHUNKS, MAX_NETHER_GENERATED_SEARCH_CHUNKS);
        java.util.Set<Long> visitedAnchors = new java.util.HashSet<>();
        BlockPos spawn = world.getSpawnPoint();
        for (int attempt = 0; attempt < MAX_NETHER_ANCHORS; attempt++) {
            BlockPos anchor = attempt == 0 && firstAnchor != null ? firstAnchor
                    : attempt <= 1 ? spawn : netherSearchAnchor(world, spawn, attempt);
            if (anchor == null || !visitedAnchors.add(anchor.toLong())) continue;

            for (int orientation = 0; orientation < 2; orientation++) {
                float yaw = preferredYaw + orientation * 90.0F;
                BlockPos safe = findSafePosition(world, anchor, yaw, 16, budget,
                        NETHER_PROBES_PER_ORIENTATION);
                if (safe != null) return new SafePortalDestination(safe, yaw);
                if (budget.positionProbes >= budget.maximumPositionProbes) return null;
            }
        }
        return null;
    }

    private static BlockPos netherSearchAnchor(WorldServer world, BlockPos spawn, int attempt) {
        if (world == null || spawn == null) return spawn;
        int radius = 16 * (1 + Math.max(0, attempt - 2) / 2);
        double angle = world.rand.nextDouble() * Math.PI * 2.0D;
        int x = spawn.getX() + (int) Math.round(Math.cos(angle) * radius);
        int z = spawn.getZ() + (int) Math.round(Math.sin(angle) * radius);
        BlockPos candidate = new BlockPos(x, spawn.getY(), z);
        return world.getWorldBorder().contains(candidate) ? candidate : spawn;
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
        SafeSearchBudget budget = new SafeSearchBudget();
        return findSafePosition(world, anchor, exitYaw, horizontalRadius, budget,
                budget.maximumPositionProbes);
    }

    private static BlockPos findSafePosition(WorldServer world, BlockPos anchor, float exitYaw,
                                             int horizontalRadius, SafeSearchBudget budget,
                                             int probeAllowance) {
        if (world == null || anchor == null) return null;
        BlockPos origin = anchor;
        int maxY = Math.max(3, world.getActualHeight() - 3);
        int centerY = Math.max(1, Math.min(maxY, origin.getY()));
        int maxVerticalOffset = Math.min(128, world.getActualHeight());
        int maxHorizontalRadius = Math.max(0, Math.min(128, horizontalRadius));
        int probeLimit = Math.min(budget.maximumPositionProbes,
                budget.positionProbes + Math.max(1, probeAllowance));
        for (int radius = 0; radius <= maxHorizontalRadius; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    int x = origin.getX() + dx;
                    int z = origin.getZ() + dz;
                    if (!ensureGeneratedChunkLoaded(world, new BlockPos(x, centerY, z), budget)) continue;
                    // Search by vertical distance from the requested Y. This lets
                    // an underground request prefer a nearby cave floor, while a
                    // sky request prefers a nearby surface floor instead of a
                    // much lower cave. At equal distance, prefer the spot above.
                    for (int offset = 0; offset <= maxVerticalOffset; offset++) {
                        int up = centerY + offset;
                        if (up <= maxY) {
                            if (++budget.positionProbes > probeLimit) return null;
                            BlockPos feet = new BlockPos(x, up, z);
                            if (isSafeFloor(world, feet, exitYaw, budget)) return feet;
                        }
                        int down = centerY - offset;
                        if (offset > 0 && down >= 1) {
                            if (++budget.positionProbes > probeLimit) return null;
                            BlockPos feet = new BlockPos(x, down, z);
                            if (isSafeFloor(world, feet, exitYaw, budget)) return feet;
                        }
                    }
                }
            }
        }
        return null;
    }

    private static boolean isSafeFloor(WorldServer world, BlockPos feet, float exitYaw, SafeSearchBudget budget) {
        BlockPos floor = feet.down();
        if (feet.getY() < 1 || feet.getY() >= world.getActualHeight() - 2
                || !world.getWorldBorder().contains(feet)) return false;

        if (!ensureGeneratedChunkLoaded(world, feet, budget)
                || !ensureGeneratedChunkLoaded(world, floor, budget)) return false;
        IBlockState floorState = world.getBlockState(floor);
        if (!floorState.getMaterial().blocksMovement() || floorState.getMaterial().isLiquid()
                || floorState.getBlock() == Blocks.MAGMA || floorState.getBlock() == Blocks.CACTUS
                || floorState.getBlock() == Blocks.FIRE || floorState.getBlock() == Blocks.LAVA) return false;
        // A 1.8-block-tall player fits in the normal two-block-high cave
        // clearance. Requiring a third full block here incorrectly rejects
        // safe underground destinations and sends the search up to the surface.
        for (int y = 0; y < 2; y++) {
            BlockPos clear = feet.up(y);
            if (!ensureGeneratedChunkLoaded(world, clear, budget)) return false;
            IBlockState state = world.getBlockState(clear);
            if (!(world.isAirBlock(clear) || state.getMaterial().isReplaceable()
                    || state.getBlock().isReplaceable(world, clear)) || state.getMaterial().isLiquid()) return false;
        }
        AxisAlignedBB arrival = new AxisAlignedBB(feet.getX() + 0.2D, feet.getY(), feet.getZ() + 0.2D,
                feet.getX() + 0.8D, feet.getY() + 1.8D, feet.getZ() + 0.8D);
        if (!ensureBoxChunksLoaded(world, arrival, budget)
                || !world.getCollisionBoxes(null, arrival).isEmpty()) return false;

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
            if (!ensureGeneratedChunkLoaded(world, exitFloor, budget)
                    || !isSafeArrivalFloor(world.getBlockState(exitFloor))) return false;

            AxisAlignedBB exitBox = new AxisAlignedBB(exitX - 0.3D, feet.getY(), exitZ - 0.3D,
                    exitX + 0.3D, feet.getY() + 1.8D, exitZ + 0.3D);
            if (!ensureBoxChunksLoaded(world, exitBox, budget)
                    || !world.getCollisionBoxes(null, exitBox).isEmpty()) return false;
            for (int y = 0; y < 2; y++) {
                if (world.getBlockState(new BlockPos(exitX, feet.getY() + y, exitZ))
                        .getMaterial().isLiquid()) return false;
            }
        }
        return true;
    }

    private static boolean ensureGeneratedChunkLoaded(WorldServer world, BlockPos pos,
                                                      SafeSearchBudget budget) {
        if (world.isBlockLoaded(pos)) return true;
        int chunkX = pos.getX() >> 4;
        int chunkZ = pos.getZ() >> 4;
        long key = ((long) chunkX << 32) ^ (chunkZ & 0xffffffffL);
        if (budget.loadedOrAttempted.contains(key)) return world.isBlockLoaded(pos);
        if (budget.loadedOrAttempted.size() >= budget.maximumLoadedChunks) return false;
        boolean alreadyGenerated = world.getChunkProvider().isChunkGeneratedAt(chunkX, chunkZ);
        if (!alreadyGenerated && budget.generatedChunks >= budget.maximumGeneratedChunks) return false;
        budget.loadedOrAttempted.add(key);
        if (!alreadyGenerated) budget.generatedChunks++;
        world.getChunkFromBlockCoords(pos);
        return world.isBlockLoaded(pos);
    }

    private static boolean ensureBoxChunksLoaded(WorldServer world, AxisAlignedBB box,
                                                 SafeSearchBudget budget) {
        int minChunkX = Math.floorDiv((int) Math.floor(box.minX), 16);
        int maxChunkX = Math.floorDiv((int) Math.floor(box.maxX), 16);
        int minChunkZ = Math.floorDiv((int) Math.floor(box.minZ), 16);
        int maxChunkZ = Math.floorDiv((int) Math.floor(box.maxZ), 16);
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                BlockPos sample = new BlockPos(chunkX * 16 + 8, Math.max(1, Math.min(250,
                        (int) Math.floor(box.minY))), chunkZ * 16 + 8);
                if (!ensureGeneratedChunkLoaded(world, sample, budget)) return false;
            }
        }
        return true;
    }

    private static final class SafeSearchBudget {
        final int maximumPositionProbes;
        final int maximumLoadedChunks;
        final int maximumGeneratedChunks;
        int positionProbes;
        int generatedChunks;
        final java.util.Set<Long> loadedOrAttempted = new java.util.HashSet<>();

        SafeSearchBudget() {
            this(MAX_SAFE_POSITION_PROBES, MAX_SAFE_SEARCH_CHUNKS, 0);
        }

        SafeSearchBudget(int maximumPositionProbes, int maximumLoadedChunks) {
            this(maximumPositionProbes, maximumLoadedChunks, 0);
        }

        SafeSearchBudget(int maximumPositionProbes, int maximumLoadedChunks,
                         int maximumGeneratedChunks) {
            this.maximumPositionProbes = Math.max(1, maximumPositionProbes);
            this.maximumLoadedChunks = Math.max(1, maximumLoadedChunks);
            this.maximumGeneratedChunks = Math.max(0, maximumGeneratedChunks);
        }
    }

    private static final class SafePortalDestination {
        final BlockPos position;
        final float yaw;

        SafePortalDestination(BlockPos position, float yaw) {
            this.position = position;
            this.yaw = yaw;
        }
    }

    /** Validate the actual exit without generating terrain at the crossing. */
    public static boolean canArrive(WorldServer world, net.minecraft.entity.player.EntityPlayerMP player,
                                    double x, double y, double z, double floorY) {
        AxisAlignedBB box = player.getEntityBoundingBox().offset(x - player.posX, y - player.posY, z - player.posZ);
        BlockPos feet = new BlockPos(x, y, z);
        return y >= 0.0D && box.minY >= 0.0D && box.maxY <= world.getActualHeight()
                && world.getWorldBorder().contains(feet)
                && world.isAreaLoaded(new BlockPos(box.minX, box.minY, box.minZ),
                        new BlockPos(box.maxX, box.maxY, box.maxZ))
                && world.getCollisionBoxes(null, box).isEmpty() && !world.containsAnyLiquid(box);
    }

    private static boolean isSafeArrivalFloor(IBlockState state) {
        return state.getMaterial().blocksMovement() && !state.getMaterial().isLiquid()
                && state.getBlock() != Blocks.MAGMA && state.getBlock() != Blocks.CACTUS
                && state.getBlock() != Blocks.FIRE && state.getBlock() != Blocks.LAVA;
    }
}
