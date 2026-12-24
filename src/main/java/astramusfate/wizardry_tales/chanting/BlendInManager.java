package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.packets.PacketBlendInState;
import astramusfate.wizardry_tales.suppression.ChantingSuppression;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Collections;
import java.util.function.BooleanSupplier;

/** Server-owned, temporary block appearance for Blend In. */
public final class BlendInManager {
    private static final String UNTIL = "wizardry_tales_blend_in_until";
    private static final String STATE = "wizardry_tales_blend_in_state";
    private static final String SOURCE_POSITION = "wizardry_tales_blend_in_source_position";
    private static final int MAX_DURATION_SECONDS = 3600;
    private static final double SYNC_RANGE = 128.0D;

    public static boolean apply(EntityPlayerMP player, int durationTicks, BooleanSupplier pay) {
        if (player == null || player.world == null || player.world.isRemote || pay == null) return false;
        IBlockState state = standingOn(player);
        if (state == null) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString(
                    "Stand on a visible block to blend in."));
            return false;
        }
        if (!isRenderable(player.world, state, standingPosition(player))) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString(
                    "You cannot blend in with that block."));
            return false;
        }
        if (!pay.getAsBoolean()) return false;
        NBTTagCompound data = player.getEntityData();
        BlockPos sourcePosition = standingPosition(player);
        data.setLong(UNTIL, player.world.getTotalWorldTime() + Math.max(1, durationTicks));
        data.setTag(STATE, NBTUtil.writeBlockState(new NBTTagCompound(), state));
        data.setLong(SOURCE_POSITION, sourcePosition.toLong());
        sync(player, true);
        return true;
    }

    public static boolean cancel(EntityLivingBase subject) {
        if (!(subject instanceof EntityPlayerMP) || subject.world == null || subject.world.isRemote) return false;
        NBTTagCompound data = subject.getEntityData();
        if (!data.hasKey(UNTIL) && !data.hasKey(STATE)) return false;
        data.removeTag(UNTIL);
        data.removeTag(STATE);
        data.removeTag(SOURCE_POSITION);
        sync((EntityPlayerMP) subject, false);
        return true;
    }

    /** Expires or updates a disguise when the player walks onto a different block. */
    public static void tick(EntityLivingBase subject) {
        if (!(subject instanceof EntityPlayerMP) || subject.world == null || subject.world.isRemote) return;
        EntityPlayerMP player = (EntityPlayerMP) subject;
        NBTTagCompound data = player.getEntityData();
        if (!data.hasKey(UNTIL)) return;
        long now = player.world.getTotalWorldTime();
        if (now >= data.getLong(UNTIL) || ChantingCodex.isPowerDisabled("blend")
                || ChantingSuppression.blocksCast(player.world, player, player, player.getPosition(),
                Collections.singletonList("blend"))) {
            cancel(player);
            return;
        }
        if (!player.onGround) return;
        BlockPos pos = standingPosition(player);
        IBlockState current = standingOn(player);
        if (!isRenderable(player.world, current, pos)) return;
        IBlockState previous = NBTUtil.readBlockState(data.getCompoundTag(STATE));
        BlockPos previousPosition = data.hasKey(SOURCE_POSITION)
                ? BlockPos.fromLong(data.getLong(SOURCE_POSITION)) : null;
        if (!current.equals(previous) || !pos.equals(previousPosition)) {
            data.setTag(STATE, NBTUtil.writeBlockState(new NBTTagCompound(), current));
            data.setLong(SOURCE_POSITION, pos.toLong());
            sync(player, true);
        }
    }

    private static BlockPos standingPosition(EntityPlayer player) {
        return new BlockPos(player.posX, player.getEntityBoundingBox().minY - 0.01D, player.posZ);
    }

    private static IBlockState standingOn(EntityPlayer player) {
        if (player == null || !player.onGround || player.world == null) return null;
        BlockPos pos = standingPosition(player);
        if (!player.world.isBlockLoaded(pos)) return null;
        IBlockState state = player.world.getBlockState(pos);
        return state.getMaterial().isReplaceable() ? null : state;
    }

    private static boolean isRenderable(World world, IBlockState state, BlockPos pos) {
        return world != null && state != null && pos != null && world.isBlockLoaded(pos)
                && world.getTileEntity(pos) == null && state.getRenderType() == EnumBlockRenderType.MODEL;
    }

    private static void sync(EntityPlayerMP player, boolean active) {
        NBTTagCompound data = player.getEntityData();
        NBTTagCompound state = active && data.hasKey(STATE) ? data.getCompoundTag(STATE).copy() : null;
        long sourcePosition = active && data.hasKey(SOURCE_POSITION) ? data.getLong(SOURCE_POSITION) : 0L;
        int remaining = active ? (int) Math.min(Integer.MAX_VALUE,
                Math.max(0L, data.getLong(UNTIL) - player.world.getTotalWorldTime())) : 0;
        PacketBlendInState packet = new PacketBlendInState(player.dimension, player.getEntityId(), active,
                state, sourcePosition, remaining);
        PacketMagic.net.sendToAllAround(packet, new NetworkRegistry.TargetPoint(player.dimension,
                player.posX, player.posY, player.posZ, SYNC_RANGE));
    }

    private static void syncTo(EntityPlayerMP player, EntityPlayerMP recipient) {
        if (player == null || recipient == null || player.world != recipient.world) return;
        NBTTagCompound data = player.getEntityData();
        if (!data.hasKey(UNTIL) || player.world.getTotalWorldTime() >= data.getLong(UNTIL)) return;
        PacketMagic.net.sendTo(new PacketBlendInState(player.dimension, player.getEntityId(), true,
                data.hasKey(STATE) ? data.getCompoundTag(STATE).copy() : null,
                data.hasKey(SOURCE_POSITION) ? data.getLong(SOURCE_POSITION) : 0L,
                (int) Math.min(Integer.MAX_VALUE,
                Math.max(0L, data.getLong(UNTIL) - player.world.getTotalWorldTime()))), recipient);
    }

    @SubscribeEvent public void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof EntityPlayerMP && event.getEntityPlayer() instanceof EntityPlayerMP) {
            syncTo((EntityPlayerMP) event.getTarget(), (EntityPlayerMP) event.getEntityPlayer());
        }
    }

    @SubscribeEvent public void onLogin(PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) syncTo((EntityPlayerMP) event.player, (EntityPlayerMP) event.player);
    }

    @SubscribeEvent public void onDimensionChange(PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP) syncTo((EntityPlayerMP) event.player, (EntityPlayerMP) event.player);
    }

    @SubscribeEvent public void onLogout(PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP) cancel(event.player);
    }

    @SubscribeEvent public void onDeath(LivingDeathEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP) cancel(event.getEntityLiving());
    }
}
