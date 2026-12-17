package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.blocks.BlockChantFire;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.events.IgniteVisualManager;
import astramusfate.wizardry_tales.registry.TalesBlocks;
import astramusfate.wizardry_tales.data.SecondVoiceWorldData;
import electroblob.wizardry.registry.WizardryPotions;
import electroblob.wizardry.registry.WizardryBlocks;
import electroblob.wizardry.util.AllyDesignationSystem;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Server rules for administrator-enabled Second Voice persistent effects. */
@Mod.EventBusSubscriber
public final class SecondVoiceWorldRules {
    private static final String BURN_UNTIL_WATER = "wizardry_tales_second_voice_burn_until_water";
    private static final String LEGACY_BURN_UNTIL_WATER = "wizardry_tales_konras_chant_burn_until_water";
    public static final String THEMED_THUNDER = "wizardry_tales_second_voice_thunder";
    public static final String THUNDER_CASTER = "wizardry_tales_second_voice_thunder_caster";
    private static final String LEGACY_THEMED_THUNDER = "wizardry_tales_konras_chant_thunder";
    private static final String LEGACY_THUNDER_CASTER = "wizardry_tales_konras_chant_thunder_caster";
    private static final int TRACKED_BLOCKS_PER_TICK = 128;

    private SecondVoiceWorldRules() {}

    public static void markPersistentFire(World world, BlockPos pos) {
        if (world == null || world.isRemote || pos == null) return;
        SecondVoiceWorldData data = SecondVoiceWorldData.get(world);
        if (data != null) data.addPersistentFire(pos);
    }

    public static void markThemedLight(World world, BlockPos pos, int seconds) {
        if (world == null || world.isRemote || pos == null) return;
        SecondVoiceWorldData data = SecondVoiceWorldData.get(world);
        if (data != null) data.addThemedLight(pos, world.getTotalWorldTime() + Math.max(1, seconds) * 20L);
    }

    public static void markFrozenBlock(World world, BlockPos pos) {
        if (world == null || world.isRemote || pos == null) return;
        SecondVoiceWorldData data = SecondVoiceWorldData.get(world);
        if (data != null) data.addFrozenBlock(pos, Block.getStateId(world.getBlockState(pos)));
    }

    public static void markBurningUntilWater(EntityLivingBase entity) {
        if (entity == null || entity.world == null || entity.world.isRemote) return;
        entity.getEntityData().setBoolean(BURN_UNTIL_WATER, true);
        entity.getEntityData().removeTag(LEGACY_BURN_UNTIL_WATER);
        if (!entity.isInWater()) entity.setFire(4);
    }

    @SubscribeEvent
    public static void keepChantFireAndFreeze(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote
                || !(event.world instanceof WorldServer)) return;
        WorldServer world = (WorldServer) event.world;
        SecondVoiceWorldData data = SecondVoiceWorldData.get(world);
        if (data == null) return;

        int particleBudget = 8;
        for (BlockPos pos : data.nextPersistentFireBatch(TRACKED_BLOCKS_PER_TICK)) {
            if (!world.isBlockLoaded(pos)) continue;
            IBlockState state = world.getBlockState(pos);
            if (!isFireState(state)) {
                if (world.isAirBlock(pos) && Blocks.FIRE.canPlaceBlockAt(world, pos)) {
                    boolean animated = customFireVisualsEnabled();
                    world.setBlockState(pos, (animated ? TalesBlocks.chant_fire : Blocks.FIRE).getDefaultState(), 3);
                } else if (!world.isAirBlock(pos)) {
                    // A replacement block means the location was deliberately reused.
                    data.removePersistentFire(pos);
                    continue;
                }
            }
            IBlockState current = world.getBlockState(pos);
            if (BlockChantFire.isChantFire(current)) IgniteVisualManager.ensureBlockVisual(world, pos, 1);
            if (particleBudget > 0 && world.getTotalWorldTime() % 5L == 0L && isFireState(current)) {
                double x = pos.getX() + 0.2D + world.rand.nextDouble() * 0.6D;
                double y = pos.getY() + 0.1D + world.rand.nextDouble() * 0.8D;
                double z = pos.getZ() + 0.2D + world.rand.nextDouble() * 0.6D;
                world.spawnParticle(EnumParticleTypes.SPELL_MOB, true, x, y, z, 0,
                        ChantTheme.GOLD_RED, ChantTheme.GOLD_GREEN, ChantTheme.GOLD_BLUE, 1.0D);
                particleBudget--;
            }
        }

        for (java.util.Map.Entry<BlockPos, Integer> entry : data.nextFrozenBlockBatch(TRACKED_BLOCKS_PER_TICK)) {
            BlockPos pos = entry.getKey();
            if (!world.isBlockLoaded(pos)) continue;
            IBlockState current = world.getBlockState(pos);
            IBlockState frozen = Block.getStateById(entry.getValue());
            if (frozen == null || current.equals(frozen)) continue;
            // Ice melts into water and snow melts into air. Restore only those natural thaw results;
            // a different placed block is treated as a deliberate replacement and left alone.
            boolean naturalThaw = current.getBlock() == Blocks.AIR
                    || frozen.getBlock() == Blocks.ICE && current.getMaterial().isLiquid();
            if (naturalThaw) world.setBlockState(pos, frozen, 3);
            else data.removeFrozenBlock(pos);
        }

        int lightParticleBudget = 8;
        long now = world.getTotalWorldTime();
        for (java.util.Map.Entry<BlockPos, Long> entry : data.nextThemedLightBatch(TRACKED_BLOCKS_PER_TICK)) {
            BlockPos pos = entry.getKey();
            if (entry.getValue() <= now) {
                data.removeThemedLight(pos);
                continue;
            }
            if (!world.isBlockLoaded(pos)) continue;
            if (world.getBlockState(pos).getBlock() != WizardryBlocks.magic_light) {
                data.removeThemedLight(pos);
                continue;
            }
            if (lightParticleBudget > 0 && now % 5L == 0L) {
                double x = pos.getX() + 0.2D + world.rand.nextDouble() * 0.6D;
                double y = pos.getY() + 0.15D + world.rand.nextDouble() * 0.7D;
                double z = pos.getZ() + 0.2D + world.rand.nextDouble() * 0.6D;
                world.spawnParticle(EnumParticleTypes.SPELL_MOB, true, x, y, z, 0,
                        ChantTheme.GOLD_RED, ChantTheme.GOLD_GREEN, ChantTheme.GOLD_BLUE, 1.0D);
                lightParticleBudget--;
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void forgetBrokenRules(BlockEvent.BreakEvent event) {
        if (event.isCanceled() || event.getWorld().isRemote) return;
        SecondVoiceWorldData data = SecondVoiceWorldData.get(event.getWorld());
        if (data != null) data.removeBlockRules(event.getPos());
    }

    /** Left-clicking a persistent fire block releases it normally. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void releaseFireOnLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getWorld().isRemote || !(event.getWorld() instanceof WorldServer)) return;
        releasePersistentFire(event.getWorld(), event.getPos());
    }

    public static void releasePersistentFire(World world, BlockPos pos) {
        if (world == null || world.isRemote || pos == null) return;
        SecondVoiceWorldData data = SecondVoiceWorldData.get(world);
        if (data != null) data.removePersistentFire(pos);
    }

    @SubscribeEvent
    public static void maintainChantBurning(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity.world.isRemote) return;

        net.minecraft.nbt.NBTTagCompound entityData = entity.getEntityData();
        if (!entityData.getBoolean(BURN_UNTIL_WATER) && entityData.getBoolean(LEGACY_BURN_UNTIL_WATER)) {
            entityData.setBoolean(BURN_UNTIL_WATER, true);
            entityData.removeTag(LEGACY_BURN_UNTIL_WATER);
        }
        if (entity.isBurning() && entity.ticksExisted % 10 == 0
                && !entityData.getBoolean(BURN_UNTIL_WATER)
                && isNearPersistentFire(entity)) {
            entityData.setBoolean(BURN_UNTIL_WATER, true);
        }
        if (!entityData.getBoolean(BURN_UNTIL_WATER)) return;

        if (entity.isInWater()) {
            entityData.removeTag(BURN_UNTIL_WATER);
            entity.extinguish();
        } else if (!entity.isBurning()) {
            entity.setFire(4);
        }
    }

    /** Marks victims hit by themed lightning and leaves harmless allies alone. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void paralyzeVictimsOfChantThunder(LivingHurtEvent event) {
        EntityLivingBase victim = event.getEntityLiving();
        if (victim.world.isRemote || event.getSource() == null
                || !event.getSource().damageType.toLowerCase(Locale.ROOT).contains("lightning")) return;

        AxisAlignedBB search = victim.getEntityBoundingBox().grow(4.0D);
        List<EntityLightningBolt> bolts = victim.world.getEntitiesWithinAABB(EntityLightningBolt.class, search);
        for (EntityLightningBolt bolt : bolts) {
            net.minecraft.nbt.NBTTagCompound boltData = bolt.getEntityData();
            boolean legacyTheme = boltData.getBoolean(LEGACY_THEMED_THUNDER);
            String casterTag = boltData.hasUniqueId(THUNDER_CASTER) ? THUNDER_CASTER : LEGACY_THUNDER_CASTER;
            if (!(boltData.getBoolean(THEMED_THUNDER) || legacyTheme)
                    || !boltData.hasUniqueId(casterTag)) continue;
            UUID casterId = boltData.getUniqueId(casterTag);
            if (casterId.equals(victim.getUniqueID())) return;
            Entity owner = null;
            for (Entity loaded : victim.world.loadedEntityList) {
                if (casterId.equals(loaded.getUniqueID())) {
                    owner = loaded;
                    break;
                }
            }
            if (owner instanceof EntityLivingBase
                    && AllyDesignationSystem.isAllied((EntityLivingBase) owner, victim)) return;

            victim.addPotionEffect(new PotionEffect(WizardryPotions.paralysis, 40, 0));
            if (victim.world instanceof WorldServer) {
                WorldServer world = (WorldServer) victim.world;
                for (int i = 0; i < 10; i++) {
                    double x = victim.posX + (world.rand.nextDouble() - 0.5D) * victim.width;
                    double y = victim.posY + world.rand.nextDouble() * victim.height;
                    double z = victim.posZ + (world.rand.nextDouble() - 0.5D) * victim.width;
                    world.spawnParticle(EnumParticleTypes.SPELL_MOB, true, x, y, z, 0,
                            ChantTheme.GOLD_RED, ChantTheme.GOLD_GREEN, ChantTheme.GOLD_BLUE, 1.0D);
                }
            }
            return;
        }
    }

    private static boolean isNearPersistentFire(EntityLivingBase entity) {
        SecondVoiceWorldData data = SecondVoiceWorldData.get(entity.world);
        if (data == null) return false;
        AxisAlignedBB box = entity.getEntityBoundingBox().grow(3.0D, 2.0D, 3.0D);
        int minX = (int) Math.floor(box.minX);
        int minY = (int) Math.floor(box.minY);
        int minZ = (int) Math.floor(box.minZ);
        int maxX = (int) Math.floor(box.maxX);
        int maxY = (int) Math.floor(box.maxY);
        int maxZ = (int) Math.floor(box.maxZ);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = cursor.setPos(x, y, z);
                    if (entity.world.isBlockLoaded(pos) && data.isPersistentFire(pos)
                            && isFireState(entity.world.getBlockState(pos))) return true;
                }
            }
        }
        return false;
    }

    private static boolean isFireState(IBlockState state) {
        return state != null && (state.getBlock() == Blocks.FIRE || BlockChantFire.isChantFire(state));
    }

    private static boolean customFireVisualsEnabled() {
        return IgniteVisualManager.customFlamesEnabled() && TalesBlocks.chant_fire != null;
    }
}
