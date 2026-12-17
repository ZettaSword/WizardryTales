package astramusfate.wizardry_tales.blocks.tile;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Stores one potion's effects and reapplies them to nearby living entities. */
public class TileEntityCandle extends TileEntity implements ITickable {
    private static final int EFFECT_RADIUS = 8;
    private static final int EFFECT_REFRESH_TICKS = 40;
    private final List<PotionEffect> effects = new ArrayList<>();

    public void setEffects(List<PotionEffect> newEffects) {
        effects.clear();
        for (PotionEffect effect : newEffects) {
            if (effect != null) effects.add(new PotionEffect(effect));
        }
        markDirty();
        if (world != null) world.notifyBlockUpdate(pos, world.getBlockState(pos), world.getBlockState(pos), 3);
    }

    @Override
    public void update() {
        if (world == null || world.isRemote || effects.isEmpty() || world.getTotalWorldTime() % 20 != 0) return;
        AxisAlignedBB area = new AxisAlignedBB(pos).grow(EFFECT_RADIUS);
        for (EntityLivingBase entity : world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            if (entity.getDistanceSq(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D)
                    > EFFECT_RADIUS * EFFECT_RADIUS) continue;
            for (PotionEffect stored : effects) {
                int refreshDuration = stored.getPotion().isInstant() ? 1 : EFFECT_REFRESH_TICKS;
                PotionEffect refresh = new PotionEffect(stored.getPotion(), refreshDuration,
                        stored.getAmplifier(), stored.getIsAmbient(), stored.doesShowParticles());
                if (entity.isPotionApplicable(refresh)) entity.addPotionEffect(refresh);
            }
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        NBTTagList list = new NBTTagList();
        for (PotionEffect effect : effects) list.appendTag(effect.writeCustomPotionEffectToNBT(new NBTTagCompound()));
        compound.setTag("PotionEffects", list);
        return compound;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        effects.clear();
        NBTTagList list = compound.getTagList("PotionEffects", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            PotionEffect effect = PotionEffect.readCustomPotionEffectFromNBT(list.getCompoundTagAt(i));
            if (effect != null) effects.add(effect);
        }
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Nullable
    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
        readFromNBT(packet.getNbtCompound());
    }
}
