package astramusfate.wizardry_tales.chanting.telekinesis;

import astramusfate.wizardry_tales.chanting.MagicalLoad;
import astramusfate.wizardry_tales.data.ChantWorker;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.chanting.SpellParams;
import astramusfate.wizardry_tales.data.packets.PacketTelekinesisState;
import astramusfate.wizardry_tales.api.wizardry.RacialData;
import astramusfate.wizardry_tales.entity.construct.sigils.EntitySpellCreator;
import electroblob.wizardry.util.BlockUtils;
import astramusfate.wizardry_tales.suppression.ChantingSuppression;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.util.text.TextComponentString;

import java.util.ArrayList;
import java.util.UUID;

/** Server-authoritative sustained entity and non-TileEntity block manipulation. */
public final class TelekinesisManager {
    private static final String PERSISTED = EntityPlayer.PERSISTED_NBT_TAG;
    private static final String ROOT = "wizardry_tales_telekinesis";
    private static final String HELD_BY = "wizardry_tales_telekinesis_owner";
    private static final String OLD_GRAVITY = "wizardry_tales_telekinesis_old_gravity";
    private static final String OLD_NOCLIP = "wizardry_tales_telekinesis_old_noclip";
    private static final String IS_BLOCK = "wizardry_tales_telekinesis_block";
    private static final String WORKLOAD = "wizardry_tales_telekinesis_workload";
    private static final String HELD_BLOCK_STATE = "wizardry_tales_telekinesis_block_state";
    private static int worldTickCounter;

    public TelekinesisManager() { }

    private static NBTTagCompound root(EntityPlayer player, boolean create) {
        NBTTagCompound entity = player.getEntityData();
        if (!entity.hasKey(PERSISTED, 10)) {
            if (!create) return new NBTTagCompound();
            entity.setTag(PERSISTED, new NBTTagCompound());
        }
        NBTTagCompound data = entity.getCompoundTag(PERSISTED);
        if (!data.hasKey(ROOT, 10)) {
            if (!create) return new NBTTagCompound();
            data.setTag(ROOT, new NBTTagCompound());
        }
        return data.getCompoundTag(ROOT);
    }

    public static boolean isActive(EntityPlayer player) {
        return player != null && root(player, false).getBoolean("Active");
    }

    public static int getRemainingTicks(EntityPlayer player) {
        if (!isActive(player)) return 0;
        return (int) Math.max(0L, root(player, false).getLong("ExpiresAt") - player.world.getTotalWorldTime());
    }

    /** Strain workload derived from real target dimensions and block properties. */
    public static double getWorkload(SpellParams spell) {
        if (spell == null) return 1.0D;
        Entity target = spell.target;
        if (target != null && target.getEntityData().hasKey(WORKLOAD)) {
            return clampWorkload(target.getEntityData().getDouble(WORKLOAD));
        }
        if (spell.castingTargeting == 1 && spell.ray != null
                && spell.ray.typeOfHit == RayTraceResult.Type.BLOCK && spell.world != null) {
            BlockPos pos = spell.ray.getBlockPos();
            if (pos != null && spell.world.isBlockLoaded(pos)) {
                IBlockState state = spell.world.getBlockState(pos);
                net.minecraft.util.math.AxisAlignedBB bounds = state.getBoundingBox(spell.world, pos);
                double volume = bounds == null ? 0.1D : Math.max(0.1D,
                        (bounds.maxX - bounds.minX) * (bounds.maxY - bounds.minY) * (bounds.maxZ - bounds.minZ));
                double hardness = Math.max(0.0D, state.getBlockHardness(spell.world, pos));
                double resistance = Math.max(0.0D, state.getBlock().getExplosionResistance(null));
                return clampWorkload((1.0D + volume + Math.sqrt(hardness) * 0.1D
                        + Math.sqrt(resistance) * 0.05D) * Tales.chanting.telekinesisWorkloadScale);
            }
        }
        if (target != null) {
            double volume = Math.max(0.1D, target.width * target.height * target.height);
            double healthFactor = target instanceof net.minecraft.entity.EntityLivingBase
                    ? Math.max(0.0D, ((net.minecraft.entity.EntityLivingBase) target).getMaxHealth() - 20.0D) * 0.01D : 0.0D;
            return clampWorkload((1.0D + volume + healthFactor) * Tales.chanting.telekinesisWorkloadScale);
        }
        return clampWorkload(Tales.chanting.telekinesisWorkloadScale);
    }

    private static double clampWorkload(double workload) {
        if (Double.isNaN(workload) || Double.isInfinite(workload)) return 1.0D;
        return Math.max(0.1D, Math.min(100.0D, workload));
    }

    public static void start(Entity caster, SpellParams spell) {
        if (!(caster instanceof EntityPlayerMP) || spell == null || caster.world.isRemote) return;
        EntityPlayerMP player = (EntityPlayerMP) caster;
        if (isActive(player)) release(player, false, "Your previous telekinetic hold was released.");
        double requestedSeconds = spell.duration.num();
        if (Double.isNaN(requestedSeconds) || Double.isInfinite(requestedSeconds)) requestedSeconds = 1.0D;
        int durationTicks = (int) (Math.max(1.0D, Math.min(600.0D, requestedSeconds)) * 20.0D);
        double maxRange = Math.max(2.0D, Math.min(64.0D, Tales.chanting.telekinesisMaximumRange));
        Entity target = null;
        BlockPos origin = null;
        IBlockState heldBlockState = null;
        boolean blockTarget = spell.castingTargeting == 1;

        if (blockTarget) {
            if (spell.ray == null || spell.ray.typeOfHit != RayTraceResult.Type.BLOCK) {
                fail(player, "Telekinesis needs a visible block target."); return;
            }
            origin = spell.ray.getBlockPos();
            if (origin == null || !player.world.isBlockLoaded(origin)) { fail(player, "That block is not loaded."); return; }
            IBlockState state = player.world.getBlockState(origin);
            heldBlockState = state;
            TileEntity tile = player.world.getTileEntity(origin);
            if (state.getBlock() == Blocks.AIR || state.getBlockHardness(player.world, origin) < 0.0F
                    || tile != null || state.getBlock().hasTileEntity(state)) {
                fail(player, "This block cannot be moved safely. TileEntities and unbreakable blocks are not supported."); return;
            }
            if (!player.world.isBlockModifiable(player, origin)) { fail(player, "You cannot move a protected block."); return; }
            if (!BlockUtils.canBreakBlock(player, player.world, origin)) { fail(player, "Block protection denied telekinesis."); return; }
            double dx = origin.getX() + 0.5D - player.posX;
            double dy = origin.getY() + 0.5D - player.posY;
            double dz = origin.getZ() + 0.5D - player.posZ;
            if (dx * dx + dy * dy + dz * dz > maxRange * maxRange) { fail(player, "That block is outside telekinesis range."); return; }
            if (!visibleBlock(player, origin, spell.ray.hitVec)) { fail(player, "Telekinesis cannot pass through an obstructing block."); return; }
        } else {
            target = spell.ray != null && spell.ray.typeOfHit == RayTraceResult.Type.ENTITY ? spell.ray.entityHit : spell.target;
            if (target == null || target == player || target.isDead || target.isInvisible()) {
                fail(player, "Telekinesis needs a visible entity target."); return;
            }
            NBTTagCompound existingHold = target.getEntityData();
            if (existingHold.hasUniqueId(HELD_BY)) {
                UUID ownerId = existingHold.getUniqueId(HELD_BY);
                if (isActivelyHeldBy(player.world, target, ownerId)) {
                    fail(player, "That entity is already under telekinetic control."); return;
                }
                // A previous caster can disconnect or a saved target UUID can become stale.
                // Clear orphaned entity state before rejecting a new valid cast.
                if (existingHold.getBoolean(IS_BLOCK)) {
                    fail(player, "That lifted block is being recovered; try again in a moment."); return;
                }
                restoreEntityAfterHold(target, existingHold);
            }
            if (target.getDistanceSq(player) > maxRange * maxRange || !visibleEntity(player, target)) {
                fail(player, "That entity is outside clear telekinesis range."); return;
            }
            if (target instanceof EntityPlayer) {
                EntityPlayer other = (EntityPlayer) target;
                if (Tales.chanting.telekinesisPlayerConsentRequired && !RacialData.getFlag(other, "AllowTelekinesis")) {
                    fail(player, "That player has not enabled /racialconsent telekinesis on."); return;
                }
                if (player.getServer().isPVPEnabled() == false) { fail(player, "Player manipulation is disabled while server PvP is off."); return; }
            }
        }

        if (ChantingSuppression.blocksCast(player.world, player, target, origin,
                spell.set, spell.focal instanceof EntitySpellCreator)) {
            fail(player, "Magical suppression prevents telekinesis here."); return;
        }
        double workload = getWorkload(spell);
        Entity held = target;
        if (blockTarget) {
            IBlockState state = player.world.getBlockState(origin);
            EntityFallingBlock falling = new EntityFallingBlock(player.world, origin.getX() + 0.5D,
                    origin.getY() + 0.5D, origin.getZ() + 0.5D, state);
            // Vanilla checks for the source block on fallTime == 0 and kills the entity if the
            // block was already removed. This entity is a held visual carrier, so skip that
            // vanilla source-removal check; we remove the source atomically below instead.
            falling.fallTime = 1;
            falling.setNoGravity(true);
            falling.noClip = true;
            falling.getEntityData().setBoolean(IS_BLOCK, true);
            falling.getEntityData().setUniqueId(HELD_BY, player.getUniqueID());
            falling.getEntityData().setLong("wizardry_tales_telekinesis_origin", origin.toLong());
            falling.getEntityData().setTag(HELD_BLOCK_STATE, NBTUtil.writeBlockState(new NBTTagCompound(), state));
            if (!player.world.setBlockToAir(origin)) { fail(player, "The block could not be lifted."); return; }
            if (!player.world.spawnEntity(falling)) {
                player.world.setBlockState(origin, state, 3);
                fail(player, "The block could not be held; it was restored."); return;
            }
            if (!ChantWorker.useMana(player, 4.0D, true)) {
                falling.setDead();
                if (!player.world.setBlockState(origin, state, 3)) dropBlock(player.world, origin, state);
                return;
            }
            held = falling;
        } else {
            if (!ChantWorker.useMana(player, 4.0D, true)) return;
            NBTTagCompound targetData = held.getEntityData();
            targetData.setUniqueId(HELD_BY, player.getUniqueID());
            targetData.setBoolean(OLD_GRAVITY, held.hasNoGravity());
            targetData.setBoolean(OLD_NOCLIP, held.noClip);
            held.setNoGravity(true);
            held.noClip = true;
        }
        held.getEntityData().setDouble(WORKLOAD, workload);

        NBTTagCompound data = root(player, true);
        data.setBoolean("Active", true);
        data.setBoolean("Block", blockTarget);
        data.setUniqueId("Target", held.getUniqueID());
        data.setLong("ExpiresAt", player.world.getTotalWorldTime() + durationTicks);
        data.setInteger("Dimension", player.dimension);
        data.setBoolean("Effects", spell.hasEffects);
        data.setDouble("Distance", blockTarget ? 3.0D : Math.max(2.5D, Math.min(6.0D, player.getDistance(held))));
        data.setLong("NextUpkeep", player.world.getTotalWorldTime() + 20L);
        data.setLong("NextFx", player.world.getTotalWorldTime());
        if (blockTarget) {
            data.setLong("Origin", origin.toLong());
            data.setTag("BlockState", NBTUtil.writeBlockState(new NBTTagCompound(), heldBlockState));
        }
        data.setDouble("LastX", held.posX);
        data.setDouble("LastY", held.posY);
        data.setDouble("LastZ", held.posZ);
        spell.actionSucceeded = true;
        player.sendMessage(new TextComponentString("Telekinesis active. Mouse wheel adjusts distance; sneak for precision; H releases; J places a block."));
        sync(player, true);
    }

    private static boolean visibleBlock(EntityPlayer player, BlockPos target, Vec3d actualHit) {
        if (actualHit == null) return false;
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d center = new Vec3d(target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D);
        Vec3d inward = center.subtract(actualHit);
        Vec3d end = inward.lengthVector() > 0.001D
                ? actualHit.add(inward.normalize().scale(Math.min(0.02D, inward.lengthVector()))) : actualHit;
        // Validate the same surface point hit by the authoritative cast ray. A center-point
        // ray can cross a neighboring block when the target is tucked between other blocks.
        RayTraceResult result = player.world.rayTraceBlocks(eye, end, false, false, true);
        return result != null && result.typeOfHit == RayTraceResult.Type.BLOCK && target.equals(result.getBlockPos());
    }

    private static boolean visibleEntity(EntityPlayer player, Entity target) {
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d end = new Vec3d(target.posX, target.posY + target.height * 0.5D, target.posZ);
        RayTraceResult result = player.world.rayTraceBlocks(eye, end, false, true, false);
        return result == null || result.typeOfHit == RayTraceResult.Type.MISS;
    }

    public static void tickWorld(World world) {
        if (world == null || world.isRemote) return;
        long now = world.getTotalWorldTime();
        for (EntityPlayer player : world.playerEntities) {
            if (!(player instanceof EntityPlayerMP) || !isActive(player)) continue;
            tickPlayer((EntityPlayerMP) player, now);
        }
        if ((++worldTickCounter % 20) == 0) recoverOrphaned(world);
    }

    private static void tickPlayer(EntityPlayerMP player, long now) {
        NBTTagCompound data = root(player, true);
        UUID targetId = data.getUniqueId("Target");
        Entity target = findLoadedEntity(player.world, targetId);
        if (target == null) {
            target = findHeldByOwner(player.world, player.getUniqueID());
            if (target != null) data.setUniqueId("Target", target.getUniqueID());
        }
        if (target == null && data.getBoolean("Block")) {
            BlockPos last = new BlockPos(data.getDouble("LastX"), data.getDouble("LastY"), data.getDouble("LastZ"));
            // Never load chunks to recover a missing entity. Wait until every chunk within the
            // allowed control radius is already loaded, so an entity saved just across a chunk
            // boundary cannot be mistaken for a lost block and duplicated at its origin.
            long missingSince = data.hasKey("MissingSince") ? data.getLong("MissingSince") : now;
            data.setLong("MissingSince", missingSince);
            if (now < data.getLong("NextRecoveryCheck")) return;
            data.setLong("NextRecoveryCheck", now + 20L);
            if (now - missingSince >= 40L && recoveryAreaLoaded(player)) recoverMissingBlock(player, data, last);
            return;
        }
        data.removeTag("MissingSince");
        data.removeTag("NextRecoveryCheck");
        if (target == null || target.isDead || target.world != player.world) {
            release(player, false, "The telekinetic target is no longer available."); return;
        }
        if (player.isDead || data.getInteger("Dimension") != player.dimension || now >= data.getLong("ExpiresAt")) {
            release(player, false, "Telekinesis ended."); return;
        }
        double maxRange = Math.max(2.0D, Math.min(64.0D, Tales.chanting.telekinesisMaximumRange));
        if (target.getDistanceSq(player) > maxRange * maxRange) { release(player, false, "Telekinesis ended: target left its range."); return; }
        BlockPos pos = target.getPosition();
        if (ChantingSuppression.blocksCast(player.world, player, data.getBoolean("Block") ? null : target,
                data.getBoolean("Block") ? pos : null, java.util.Collections.singletonList("telekinesis"))) {
            release(player, false, "Magical suppression ended telekinesis."); return;
        }
        if (!data.getBoolean("Block") && target instanceof EntityPlayer && Tales.chanting.telekinesisPlayerConsentRequired
                && !RacialData.getFlag((EntityPlayer) target, "AllowTelekinesis")) {
            release(player, false, "The target withdrew telekinesis consent."); return;
        }
        if (!data.getBoolean("Block") && target instanceof EntityPlayer
                && !player.getServer().isPVPEnabled()) {
            release(player, false, "Server PvP was disabled; player telekinesis ended."); return;
        }
        double distance = Math.max(2.0D, Math.min(maxRange, data.getDouble("Distance")));
        Vec3d look = player.getLookVec();
        Vec3d desired = player.getPositionEyes(1.0F).add(look.scale(distance));
        Vec3d current = target.getPositionVector().addVector(0, target.height * 0.5D, 0);
        Vec3d delta = desired.subtract(current);
        double length = delta.lengthVector();
        double speed = player.isSneaking() ? 0.25D : 0.65D;
        double amount = Math.min(1.0D, speed / Math.max(0.001D, length));
        Vec3d next = current.add(delta.scale(amount));
        double y = next.y - target.height * 0.5D;
        if (next.y > 0.0D && next.y < 255.0D && player.world.isBlockLoaded(new BlockPos(next.x, y, next.z))) {
            target.setPosition(next.x, y, next.z);
            data.setDouble("LastX", target.posX);
            data.setDouble("LastY", target.posY);
            data.setDouble("LastZ", target.posZ);
            target.motionX = target.motionY = target.motionZ = 0.0D;
            target.setNoGravity(true);
            target.noClip = true;
        }
        if (now >= data.getLong("NextUpkeep")) {
            if (Tales.chanting.telekinesisManaPerSecond > 0.0D
                    && !ChantWorker.useMana(player, Tales.chanting.telekinesisManaPerSecond, false)) {
                release(player, false, "Telekinesis ended because you could not maintain its mana cost."); return;
            }
            SpellParams strainSpell = new SpellParams();
            strainSpell.world = player.world;
            strainSpell.focal = player;
            strainSpell.target = target;
            strainSpell.castingTargeting = data.getBoolean("Block") ? 1 : 2;
            strainSpell.range.setNumber(Math.max(1.0D, distance));
            strainSpell.duration.setNumber(5.0D);
            MagicalLoad.Assessment assessment = MagicalLoad.assessChant(player, "telekinesis", strainSpell);
            if (!assessment.allowed) {
                MagicalLoad.reject(player, assessment);
                release(player, false, "Magical exhaustion released the target."); return;
            }
            MagicalLoad.commitSustained(player, assessment);
            data.setLong("NextUpkeep", now + 20L);
        }
        if (data.getBoolean("Effects") && now >= data.getLong("NextFx")) {
            if (player.world instanceof WorldServer) {
                ((WorldServer) player.world).spawnParticle(EnumParticleTypes.SPELL_MOB, true,
                        target.posX, target.posY + target.height * 0.5D, target.posZ,
                        3, 0.25D, 0.25D, 0.25D, 0.02D);
            }
            data.setLong("NextFx", now + 5L);
        }
        if (data.getBoolean("Block") || now % 10L == 0L) sync(player, true);
    }

    public static void control(EntityPlayerMP player, int action, int steps) {
        if (player == null || !isActive(player)) return;
        if (action == astramusfate.wizardry_tales.data.packets.PacketTelekinesisControl.RELEASE) release(player, false, "Telekinesis released.");
        else if (action == astramusfate.wizardry_tales.data.packets.PacketTelekinesisControl.PLACE) release(player, true, "Telekinesis released.");
        else if (action == astramusfate.wizardry_tales.data.packets.PacketTelekinesisControl.DISTANCE) {
            NBTTagCompound data = root(player, true);
            double max = Math.max(2.0D, Math.min(64.0D, Tales.chanting.telekinesisMaximumRange));
            data.setDouble("Distance", Math.max(2.0D, Math.min(max, data.getDouble("Distance") + steps * 0.5D)));
            sync(player, true);
        }
    }

    private static void release(EntityPlayerMP player, boolean placeAtLook, String message) {
        if (player == null) return;
        NBTTagCompound data = root(player, false);
        if (!data.getBoolean("Active")) return;
        Entity target = player.world.provider.getDimension() == data.getInteger("Dimension")
                ? findLoadedEntity(player.world, data.getUniqueId("Target")) : null;
        if (target == null && player.world.provider.getDimension() == data.getInteger("Dimension")) {
            // The UUID record may be missing or stale, while the entity still carries its owner tag.
            target = findHeldByOwner(player.world, player.getUniqueID());
        }
        if (target != null && data.getBoolean("Block")) {
            NBTTagCompound targetData = target.getEntityData();
            IBlockState state = data.hasKey("BlockState", 10)
                    ? NBTUtil.readBlockState(data.getCompoundTag("BlockState"))
                    : targetData.hasKey(HELD_BLOCK_STATE, 10) ? NBTUtil.readBlockState(targetData.getCompoundTag(HELD_BLOCK_STATE)) : null;
            if (state != null && state.getBlock() != Blocks.AIR) {
                BlockPos origin = data.hasKey("Origin") ? BlockPos.fromLong(data.getLong("Origin"))
                        : BlockPos.fromLong(targetData.getLong("wizardry_tales_telekinesis_origin"));
                BlockPos destination = placeAtLook ? lookDestination(player) : new BlockPos(target.posX, target.posY, target.posZ);
                boolean placed = placeBlock(player.world, player, destination, state);
                if (!placed) placed = placeBlock(player.world, player, origin, state);
                if (!placed) dropBlock(player.world, origin, state);
            }
            target.setDead();
        } else if (target != null) {
            NBTTagCompound targetData = target.getEntityData();
            if (targetData.hasUniqueId(HELD_BY) && player.getUniqueID().equals(targetData.getUniqueId(HELD_BY)))
                restoreEntityAfterHold(target, targetData);
        }
        data.setBoolean("Active", false);
        data.removeTag("Target");
        data.removeTag("BlockState");
        data.removeTag("Origin");
        sync(player, false);
        if (message != null && !message.isEmpty()) player.sendMessage(new TextComponentString(message));
    }

    private static BlockPos lookDestination(EntityPlayerMP player) {
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d end = eye.add(player.getLookVec().scale(6.0D));
        RayTraceResult ray = player.world.rayTraceBlocks(eye, end, false, true, false);
        if (ray == null || ray.typeOfHit != RayTraceResult.Type.BLOCK) return null;
        return ray.getBlockPos().offset(ray.sideHit);
    }

    private static boolean placeBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state) {
        if (pos == null || pos.getY() < 0 || pos.getY() >= 256 || !world.isBlockLoaded(pos)
                || !world.isBlockModifiable(player, pos) || !BlockUtils.canPlaceBlock(player, world, pos)) return false;
        IBlockState current = world.getBlockState(pos);
        if (!current.getMaterial().isReplaceable() && current.getBlock() != Blocks.AIR) return false;
        if (world.getTileEntity(pos) != null) return false;
        return world.setBlockState(pos, state, 3);
    }

    private static void dropBlock(World world, BlockPos pos, IBlockState state) {
        if (pos == null || !world.isBlockLoaded(pos)) return;
        ItemStack stack = new ItemStack(state.getBlock(), 1, state.getBlock().damageDropped(state));
        if (!stack.isEmpty()) world.spawnEntity(new EntityItem(world, pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D, stack));
    }

    private static void recoverMissingBlock(EntityPlayerMP player, NBTTagCompound data, BlockPos last) {
        IBlockState state = data.hasKey("BlockState", 10) ? NBTUtil.readBlockState(data.getCompoundTag("BlockState")) : null;
        if (state != null && state.getBlock() != Blocks.AIR) {
            for (Entity entity : new ArrayList<>(player.world.loadedEntityList)) {
                NBTTagCompound heldData = entity.getEntityData();
                if (heldData.hasUniqueId(HELD_BY) && player.getUniqueID().equals(heldData.getUniqueId(HELD_BY))
                        && entity instanceof EntityFallingBlock && heldData.getBoolean(IS_BLOCK)) entity.setDead();
            }
            BlockPos origin = BlockPos.fromLong(data.getLong("Origin"));
            if (!placeBlock(player.world, player, origin, state)) {
                BlockPos safeDrop = player.world.isBlockLoaded(last) ? last : player.getPosition();
                dropBlock(player.world, safeDrop, state);
            }
        }
        data.setBoolean("Active", false);
        data.removeTag("Target"); data.removeTag("BlockState"); data.removeTag("Origin");
        sync(player, false);
        player.sendMessage(new TextComponentString("A missing telekinetic block was recovered safely."));
    }

    private static void sync(EntityPlayerMP player, boolean active) {
        NBTTagCompound data = root(player, false);
        int left = active ? (int) Math.max(0L, data.getLong("ExpiresAt") - player.world.getTotalWorldTime()) : 0;
        double distance = active ? data.getDouble("Distance") : 0.0D;
        Entity target = active && data.hasUniqueId("Target") ? findLoadedEntity(player.world, data.getUniqueId("Target")) : null;
        boolean block = target != null && active && data.getBoolean("Block");
        PacketMagic.net.sendTo(new PacketTelekinesisState(active, left, distance,
                target == null ? -1 : target.getEntityId(), block,
                target == null ? 0.0D : target.posX,
                target == null ? 0.0D : target.posY,
                target == null ? 0.0D : target.posZ), player);
    }

    private static void fail(EntityPlayer player, String text) { player.sendMessage(new TextComponentString(text)); }

    /** Searches only entities already loaded in this world and never forces a chunk load. */
    private static Entity findLoadedEntity(World world, UUID id) {
        if (world == null || id == null) return null;
        for (Entity entity : world.loadedEntityList) if (id.equals(entity.getUniqueID())) return entity;
        return null;
    }

    private static Entity findHeldByOwner(World world, UUID ownerId) {
        if (world == null || ownerId == null) return null;
        for (Entity entity : new ArrayList<>(world.loadedEntityList)) {
            NBTTagCompound data = entity.getEntityData();
            if (data.hasUniqueId(HELD_BY) && ownerId.equals(data.getUniqueId(HELD_BY))) return entity;
        }
        return null;
    }

    private static boolean isActivelyHeldBy(World world, Entity target, UUID ownerId) {
        if (world == null || target == null || ownerId == null) return false;
        for (EntityPlayer player : world.playerEntities) {
            if (!ownerId.equals(player.getUniqueID()) || !isActive(player)) continue;
            NBTTagCompound data = root(player, false);
            if (data.hasUniqueId("Target") && target.getUniqueID().equals(data.getUniqueId("Target"))) return true;
        }
        return false;
    }

    private static void restoreEntityAfterHold(Entity target, NBTTagCompound data) {
        if (target == null || data == null || data.getBoolean(IS_BLOCK)) return;
        if (data.hasKey(OLD_GRAVITY)) target.setNoGravity(data.getBoolean(OLD_GRAVITY));
        else target.setNoGravity(false);
        if (data.hasKey(OLD_NOCLIP)) target.noClip = data.getBoolean(OLD_NOCLIP);
        else target.noClip = false;
        target.motionX = target.motionY = target.motionZ = 0.0D;
        data.removeTag(HELD_BY);
        data.removeTag(OLD_GRAVITY);
        data.removeTag(OLD_NOCLIP);
        data.removeTag(WORKLOAD);
    }

    private static boolean recoveryAreaLoaded(EntityPlayerMP player) {
        double radius = Math.max(2.0D, Math.min(64.0D, Tales.chanting.telekinesisMaximumRange));
        int minChunkX = MathHelper.floor(player.posX - radius) >> 4;
        int maxChunkX = MathHelper.floor(player.posX + radius) >> 4;
        int minChunkZ = MathHelper.floor(player.posZ - radius) >> 4;
        int maxChunkZ = MathHelper.floor(player.posZ + radius) >> 4;
        int y = Math.max(0, Math.min(255, MathHelper.floor(player.posY)));
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                BlockPos probe = new BlockPos((chunkX << 4) + 8, y, (chunkZ << 4) + 8);
                if (!player.world.isBlockLoaded(probe)) return false;
            }
        }
        return true;
    }

    private static void recoverOrphaned(World world) {
        for (Entity entity : new ArrayList<>(world.loadedEntityList)) {
            NBTTagCompound data = entity.getEntityData();
            if (!data.hasUniqueId(HELD_BY)) continue;
            UUID ownerId = data.getUniqueId(HELD_BY);
            EntityPlayer owner = null;
            for (EntityPlayer player : world.playerEntities) if (ownerId.equals(player.getUniqueID())) { owner = player; break; }
            if (owner != null && isActive(owner) && root(owner, false).hasUniqueId("Target")
                    && entity.getUniqueID().equals(root(owner, false).getUniqueId("Target"))) continue;
            // A crash can save the held entity but not the owning player's login data. Keep it suspended while
            // the owner is offline; releasing it now could duplicate a block that the player's recovery record
            // later restores when that chunk is loaded.
            if (owner == null) continue;
            if (isActive(owner)) continue;
            if (entity instanceof EntityFallingBlock && data.getBoolean(IS_BLOCK)) {
                IBlockState state = data.hasKey(HELD_BLOCK_STATE, 10)
                        ? NBTUtil.readBlockState(data.getCompoundTag(HELD_BLOCK_STATE)) : null;
                BlockPos origin = BlockPos.fromLong(data.getLong("wizardry_tales_telekinesis_origin"));
                boolean recovered = state != null && state.getBlock() != Blocks.AIR
                        && placeBlock(world, owner, origin, state);
                if (!recovered && state != null && state.getBlock() != Blocks.AIR) {
                    BlockPos last = new BlockPos(entity.posX, entity.posY, entity.posZ);
                    dropBlock(world, last, state);
                }
                entity.setDead();
            } else {
                entity.setNoGravity(data.getBoolean(OLD_GRAVITY));
                entity.noClip = data.getBoolean(OLD_NOCLIP);
                data.removeTag(HELD_BY);
                data.removeTag(OLD_GRAVITY);
                data.removeTag(OLD_NOCLIP);
                data.removeTag(WORKLOAD);
            }
        }
    }

    private static void releaseOwnerForTarget(Entity entity) {
        if (entity == null || !entity.getEntityData().hasUniqueId(HELD_BY)) return;
        UUID ownerId = entity.getEntityData().getUniqueId(HELD_BY);
        for (EntityPlayer player : entity.world.playerEntities) {
            if (ownerId.equals(player.getUniqueID()) && player instanceof EntityPlayerMP && isActive(player)) {
                release((EntityPlayerMP) player, false, "The telekinetic target is leaving the world.");
                return;
            }
        }
    }

    @SubscribeEvent public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP) release((EntityPlayerMP) event.player, false, "");
        releaseOwnerForTarget(event.player);
    }
    @SubscribeEvent public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP && isActive(event.player)) sync((EntityPlayerMP) event.player, true);
    }
    @SubscribeEvent public void onDeath(LivingDeathEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP) release((EntityPlayerMP) event.getEntityLiving(), false, "");
        releaseOwnerForTarget(event.getEntityLiving());
    }
    @SubscribeEvent public void onDimensionChange(EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof EntityPlayerMP) release((EntityPlayerMP) event.getEntity(), false, "");
        releaseOwnerForTarget(event.getEntity());
    }
}
