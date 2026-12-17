package astramusfate.wizardry_tales.entity.construct.sigils.chanting;

import astramusfate.wizardry_tales.chanting.ChantPower;
import astramusfate.wizardry_tales.chanting.ChantAdvancedPower;
import astramusfate.wizardry_tales.chanting.MagicalLoad;
import astramusfate.wizardry_tales.data.ChantWorker;
import astramusfate.wizardry_tales.data.ChantingPermissions;
import astramusfate.wizardry_tales.data.Lexicon;
import astramusfate.wizardry_tales.data.chanting.SpellParams;
import astramusfate.wizardry_tales.entity.construct.EntityMagicCircle;
import astramusfate.wizardry_tales.suppression.ChantingSuppression;
import electroblob.wizardry.constants.Element;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockNetherWart;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Runs a repeating grow, wait, harvest cycle over a zone of crops. */
public class EntityCropFarm extends EntityMagicCircle {
    private int centerX;
    private int centerY;
    private int centerZ;
    private int radius = 1;
    private int intervalTicks = 200;
    private int ticksUntilAction;
    private boolean harvestNext;
    private boolean visualsEnabled = true;
    private boolean secondVoice;

    public EntityCropFarm(World world) {
        super(world);
        setChantingVisual(true);
        this.noClip = true;
        this.lifetime = -1;
        this.setLocation(Element.EARTH.func_176610_l());
    }

    public void configure(EntityLivingBase caster, BlockPos center, int radius, int intervalTicks,
                          int lifetimeTicks, boolean visualsEnabled, boolean secondVoice) {
        this.centerX = center.getX();
        this.centerY = center.getY();
        this.centerZ = center.getZ();
        this.radius = Math.max(1, Math.min(16, radius));
        this.intervalTicks = Math.max(1, intervalTicks);
        this.ticksUntilAction = 0;
        this.harvestNext = false;
        this.visualsEnabled = visualsEnabled;
        this.secondVoice = secondVoice;
        this.setCaster(caster);
        this.setLifetime(lifetimeTicks);
        this.setLocation(Element.EARTH.func_176610_l());
        this.setSizeMultiplier(this.radius * 2.0F);
        this.setPosition(centerX + 0.5D, centerY + 1.01D, centerZ + 0.5D);
    }

    public boolean hasVisuals() {
        return visualsEnabled;
    }

    @Override
    public void onUpdate() {
        boolean suppressed = ChantingSuppression.suppressesPersistentConstruct(world, getCaster(),
                new BlockPos(centerX, centerY, centerZ), true, false);
        if (suppressed && lifetime > 0) lifetime++;
        super.onUpdate();
        if (this.isDead || this.world.isRemote) return;
        if (secondVoice && getCaster() instanceof EntityPlayer
                && !ChantingPermissions.canUseSecondVoice((EntityPlayer) getCaster())) {
            setDead();
            return;
        }
        if (suppressed) return;

        if (ticksUntilAction > 0) {
            ticksUntilAction--;
            if (ticksUntilAction > 0) return;
        }

        EntityLivingBase caster = getCaster();
        if (caster == null) {
            ticksUntilAction = 20;
            return;
        }

        if (harvestNext) {
            if (!runAction("harvest", caster)) return;
            harvestNext = false;
            ticksUntilAction = 1;
        } else {
            if (!runAction("grow", caster)) return;
            harvestNext = true;
            ticksUntilAction = intervalTicks;
        }
    }

    private boolean runAction(String action, EntityLivingBase caster) {
        if (secondVoice && (!(caster instanceof EntityPlayer)
                || !ChantingPermissions.canUseSecondVoice((EntityPlayer) caster))) {
            setDead();
            return false;
        }
        List<BlockPos> crops = findCropsInZone(action);
        if (crops.isEmpty()) return true;

        SpellParams spell = new SpellParams();
        spell.world = world;
        spell.focal = this;
        spell.target = caster;
        spell.pos = new Vec3d(centerX + 0.5D, centerY + 1.5D, centerZ + 0.5D);
        spell.castingTargeting = Lexicon.TARGET_BLOCKS;
        spell.targetedBlocks = crops;
        spell.processingTargetedBlocks = true;
        spell.targetedBlocksPaid = false;
        spell.secondVoice = secondVoice;
        spell.set = new ArrayList<>();
        spell.set.add(action);
        spell.keys = new HashMap<>();
        spell.keys.put("word", action);
        spell.keys.put("next", "");
        spell.keys.put("next2", "");
        spell.keys.put("next3", "");
        spell.keys.put("next4", "");
        spell.keys.put("previous", "");

        MagicalLoad.Assessment assessment = MagicalLoad.assessChant(caster, action, spell);
        if (!assessment.allowed) {
            MagicalLoad.reject(caster, assessment);
            ticksUntilAction = 20;
            return false;
        }

        ChantWorker.beginCountedAttempt();
        boolean paid;
        java.util.UUID previousSecondVoiceContext = ChantWorker.beginSecondVoiceContext(this, secondVoice);
        try {
            ChantPower.apply(action, caster, spell);
        } finally {
            ChantWorker.restoreSecondVoiceContext(previousSecondVoiceContext);
            paid = ChantWorker.endCountedAttempt();
        }
        if (!paid) {
            ticksUntilAction = 20;
            return false;
        }
        MagicalLoad.commit(caster, assessment);
        return !this.isDead;
    }

    /** Mirrors zone's flat surface selection, then keeps only supported crops. */
    private List<BlockPos> findCropsInZone(String action) {
        Set<BlockPos> crops = new HashSet<>();
        int minY = Math.max(0, centerY - Math.max(3, Math.min(8, radius)));
        int maxY = Math.min(world.getActualHeight() - 1, centerY + 2);

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radius * radius) continue;
                BlockPos column = new BlockPos(centerX + x, centerY, centerZ + z);
                if (!world.isBlockLoaded(column)) continue;

                for (int y = maxY; y >= minY; y--) {
                    BlockPos surface = new BlockPos(column.getX(), y, column.getZ());
                    IBlockState state = world.getBlockState(surface);
                    Material material = state.getMaterial();
                    if (material.blocksMovement() || material.isLiquid()
                            || state.getBlock().isLeaves(state, world, surface)) {
                        BlockPos crop = findCrop(surface);
                        if (crop != null && canApply(action, crop)) crops.add(crop);
                        break;
                    }
                }
            }
        }
        return new ArrayList<>(crops);
    }

    private BlockPos findCrop(BlockPos surface) {
        BlockPos[] candidates = {surface, surface.up(), surface.down()};
        for (BlockPos candidate : candidates) {
            Block block = world.getBlockState(candidate).getBlock();
            if (block instanceof BlockCrops || block instanceof BlockNetherWart) return candidate;
        }
        return null;
    }

    private boolean canApply(String action, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if ("harvest".equals(action)) return ChantAdvancedPower.isMatureBlock(state);
        Block block = state.getBlock();
        return block instanceof IGrowable && ((IGrowable) block).canGrow(world, pos, state, false);
    }

    @Override
    protected void writeEntityToNBT(@Nonnull NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("FarmCenterX", centerX);
        tag.setInteger("FarmCenterY", centerY);
        tag.setInteger("FarmCenterZ", centerZ);
        tag.setInteger("FarmRadius", radius);
        tag.setInteger("FarmInterval", intervalTicks);
        tag.setInteger("FarmActionDelay", ticksUntilAction);
        tag.setBoolean("FarmHarvestNext", harvestNext);
        tag.setBoolean("FarmVisuals", visualsEnabled);
        tag.setBoolean("FarmSecondVoice", secondVoice);
    }

    @Override
    protected void readEntityFromNBT(@Nonnull NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        centerX = tag.getInteger("FarmCenterX");
        centerY = tag.getInteger("FarmCenterY");
        centerZ = tag.getInteger("FarmCenterZ");
        radius = Math.max(1, Math.min(16, tag.getInteger("FarmRadius")));
        intervalTicks = Math.max(1, tag.getInteger("FarmInterval"));
        ticksUntilAction = Math.max(0, tag.getInteger("FarmActionDelay"));
        harvestNext = tag.getBoolean("FarmHarvestNext");
        visualsEnabled = !tag.hasKey("FarmVisuals") || tag.getBoolean("FarmVisuals");
        secondVoice = tag.getBoolean("FarmSecondVoice");
        this.noClip = true;
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        super.writeSpawnData(buffer);
        buffer.writeBoolean(visualsEnabled);
        buffer.writeBoolean(secondVoice);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        super.readSpawnData(buffer);
        visualsEnabled = buffer.readBoolean();
        secondVoice = buffer.readBoolean();
        this.noClip = true;
    }

    @Override
    public boolean canRenderOnFire() {
        return false;
    }
}
