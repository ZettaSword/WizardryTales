package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketLavaLureRune;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.EntityUtils;
import electroblob.wizardry.util.MagicDamage;
import electroblob.wizardry.util.MagicDamage.DamageType;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lava Lure spell - Creates a glowing rune on the ground. After 2 seconds, it erupts into lava if a mob steps on it.
 * Fire, Apprentice tier spell.
 */
public class LavaLure extends Spell {

    private static final Map<RuneKey, RuneData> activeRunes = new ConcurrentHashMap<>();
    private static final Map<LavaBlockData, Integer> activeLavaBlocks = new ConcurrentHashMap<>();
    private static boolean eventHandlerRegistered = false;

    private static class LavaBlockData {
        public final BlockPos pos;
        public final int dimensionId;

        public LavaBlockData(BlockPos pos, int dimensionId) {
            this.pos = pos;
            this.dimensionId = dimensionId;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof LavaBlockData)) return false;
            LavaBlockData other = (LavaBlockData) obj;
            return pos.equals(other.pos) && dimensionId == other.dimensionId;
        }

        @Override
        public int hashCode() {
            return pos.hashCode() * 31 + dimensionId;
        }
    }

    private static class RuneKey {
        private final World world;
        private final BlockPos pos;

        private RuneKey(World world, BlockPos pos) {
            this.world = world;
            this.pos = pos.toImmutable();
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof RuneKey)) return false;
            RuneKey other = (RuneKey) obj;
            return world == other.world && pos.equals(other.pos);
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(world) * 31 + pos.hashCode();
        }
    }

    private static class RuneData {
        public final EntityPlayer caster;
        public final float damage;
        public final float radius;
        public final int burnDuration;
        public boolean triggered;
        public int eruptionDelay;

        public RuneData(EntityPlayer caster, float damage, float radius, int burnDuration) {
            this.caster = caster;
            this.damage = damage;
            this.radius = radius;
            this.burnDuration = burnDuration;
            this.triggered = false;
            this.eruptionDelay = 40;
        }
    }

    public LavaLure() {
        super(WizardryTales.MODID, "lava_lure", SpellActions.POINT, false);
        this.addProperties(RANGE, DAMAGE, BURN_DURATION, EFFECT_RADIUS);
        this.soundValues(1.0f, 0.8f, 0.3f);

        if (!eventHandlerRegistered) {
            // TickEvent is posted on FMLCommonHandler's bus in 1.12.2.
            FMLCommonHandler.instance().bus().register(this);
            eventHandlerRegistered = true;
        }
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("LavaLure", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (!SpellErrorHandler.validatePlayer(caster, this)) {
                return false;
            }

            float damage = SpellErrorHandler.safeGetSpellProperty(this, DAMAGE, 6.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
            float range = SpellErrorHandler.safeGetSpellProperty(this, RANGE, 15.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, "range", 1.0f);
            float effectRadius = SpellErrorHandler.safeGetSpellProperty(this, EFFECT_RADIUS, 3.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, "range", 1.0f);
            int burnDuration = (int) (SpellErrorHandler.safeGetSpellProperty(this, BURN_DURATION, 100.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, "duration", 1.0f));
            damage = Math.max(4.0f, Math.min(damage, 12.0f));
            range = Math.max(8.0f, Math.min(range, 25.0f));
            effectRadius = Math.max(2.0f, Math.min(effectRadius, 5.0f));
            burnDuration = Math.max(60, Math.min(burnDuration, 300));
            try {
                RayTraceResult rayTrace = null;
                try {
                    Vec3d eyePos = caster.getPositionEyes(1.0f);
                    Vec3d lookVec = caster.getLookVec();

                    if (eyePos == null || lookVec == null) {
                        SpellErrorHandler.logError("cast", "Could not get caster position or look vector", this);
                        return false;
                    }

                    Vec3d endPos = eyePos.add(lookVec.scale(range));
                    rayTrace = world.rayTraceBlocks(eyePos, endPos, false);
                } catch (Exception e) {
                    SpellErrorHandler.logError("cast", "Failed to perform ray trace: " + e.getMessage(), this, e);
                    return false;
                }

                BlockPos targetPos;
                if (rayTrace != null && rayTrace.typeOfHit == RayTraceResult.Type.BLOCK) {
                    targetPos = rayTrace.getBlockPos().up();
                } else {
                    try {
                        Vec3d eyePos = caster.getPositionEyes(1.0f);
                        Vec3d lookVec = caster.getLookVec();
                        Vec3d endPos = eyePos.add(lookVec.scale(range));
                        targetPos = new BlockPos(endPos.x, caster.posY, endPos.z);

                        while (targetPos.getY() > 0 && world.isAirBlock(targetPos.down())) {
                            targetPos = targetPos.down();
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logError("cast", "Failed to calculate target position: " + e.getMessage(), this, e);
                        return false;
                    }
                }

                if (!world.isAirBlock(targetPos) || world.isAirBlock(targetPos.down())) {
                    return false;
                }

                RuneKey runeKey = new RuneKey(world, targetPos);
                activeRunes.remove(runeKey);
                activeRunes.put(runeKey, new RuneData(caster, damage, effectRadius, burnDuration));

                if (world.isRemote) {
                    spawnRuneParticles(world, targetPos, true);
                }

                try {
                    world.playSound(null, targetPos.getX(), targetPos.getY(), targetPos.getZ(),
                            SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.PLAYERS, 0.8F, 1.2F);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play placement sound: " + e.getMessage(), this);
                }

                try {
                    this.playSound(world, caster, ticksInUse, -1, modifiers);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play spell sound: " + e.getMessage(), this);
                }

                return true;

            } catch (Exception e) {
                SpellErrorHandler.logError("cast", "Error in lava lure execution: " + e.getMessage(), this, e);
                return false;
            }
        });
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (activeLavaBlocks.isEmpty()) return;

        Map<LavaBlockData, Integer> updates = new HashMap<>();
        net.minecraft.server.MinecraftServer server = net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance();

        activeLavaBlocks.entrySet().removeIf(entry -> {
            LavaBlockData lavaData = entry.getKey();
            int ticksRemaining = entry.getValue() - 1;

            try {
                World world = server.getWorld(lavaData.dimensionId);

                if (ticksRemaining <= 0) {
                    if (world != null && world.isBlockLoaded(lavaData.pos) &&
                            (world.getBlockState(lavaData.pos).getBlock() == Blocks.LAVA ||
                                    world.getBlockState(lavaData.pos).getBlock() == Blocks.FLOWING_LAVA)) {
                        world.setBlockToAir(lavaData.pos);

                        world.playSound(null, lavaData.pos.getX(), lavaData.pos.getY(), lavaData.pos.getZ(),
                                SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.5F, 2.6F);
                    }
                    return true;
                } else {
                    updates.put(lavaData, ticksRemaining);
                    return false;
                }
            } catch (Exception e) {
                SpellErrorHandler.logWarning("onServerTick", "Error draining lava: " + e.getMessage(), this);
                return true;
            }
        });

        activeLavaBlocks.putAll(updates);
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || activeRunes.isEmpty()) return;
        World world = event.world;
        activeRunes.entrySet().removeIf(entry -> {
            RuneKey key = entry.getKey();
            if (key.world != world) return false;
            RuneData rune = entry.getValue();
            try {
                if (!rune.triggered && isMobOnRune(world, key.pos, rune)) {
                    rune.triggered = true;
                    rune.eruptionDelay = 40;
                    if (!world.isRemote) {
                        world.playSound(null, key.pos.getX(), key.pos.getY(), key.pos.getZ(),
                                SoundEvents.BLOCK_STONE_PRESSPLATE_CLICK_ON, SoundCategory.PLAYERS, 1.0F, 0.8F);
                        sendRuneState(world, key.pos, PacketLavaLureRune.TRIGGERED);
                    }
                }
                if (rune.triggered) {
                    rune.eruptionDelay--;
                    if (world.isRemote && rune.eruptionDelay % 3 == 0) {
                        spawnCountdownParticles(world, key.pos, rune.eruptionDelay);
                    }
                    if (rune.eruptionDelay <= 0) {
                        if (world.isRemote) spawnEruptionParticles(world, key.pos, rune.radius);
                        else {
                            eruptLava(world, key.pos, rune);
                            sendRuneState(world, key.pos, PacketLavaLureRune.REMOVE);
                        }
                        return true;
                    }
                }
                return false;
            } catch (Exception e) {
                SpellErrorHandler.logWarning("onWorldTick", "Error updating rune: " + e.getMessage(), this);
                return true;
            }
        });
    }

    /**
     * Keeps active sigils visible from the client tick, even when world tick handlers are delayed.
     */
    public static void spawnClientRuneParticles(World world) {
        if (world == null || !world.isRemote || world.getTotalWorldTime() % 6 != 0) return;

        int visibleRunes = 0;
        for (Map.Entry<RuneKey, RuneData> entry : activeRunes.entrySet()) {
            RuneKey key = entry.getKey();
            if (key.world != world || entry.getValue().triggered || !world.isBlockLoaded(key.pos)) continue;

            spawnRuneParticles(world, key.pos, false);
            if (++visibleRunes >= 16) break;
        }
    }

    public static void markClientRuneTriggered(World world, BlockPos pos) {
        if (world == null || !world.isRemote) return;
        RuneData rune = activeRunes.get(new RuneKey(world, pos));
        if (rune != null) {
            rune.triggered = true;
            rune.eruptionDelay = 40;
        }
    }

    public static void removeClientRune(World world, BlockPos pos) {
        if (world != null && world.isRemote) activeRunes.remove(new RuneKey(world, pos));
    }

    private static void sendRuneState(World world, BlockPos pos, int state) {
        int dimension = world.provider.getDimension();
        PacketMagic.net.sendToDimension(new PacketLavaLureRune(pos, dimension, state), dimension);
    }

    private boolean isMobOnRune(World world, BlockPos pos, RuneData rune) {
        try {
            if (!world.isBlockLoaded(pos)) return false;
            AxisAlignedBB runeBounds = new AxisAlignedBB(pos.getX(), pos.getY(), pos.getZ(),
                    pos.getX() + 1.0, pos.getY() + 1.25, pos.getZ() + 1.0);
            List<EntityLivingBase> entities = EntityUtils.getEntitiesWithinRadius(
                    2.0, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, world, EntityLivingBase.class
            );

            if (entities != null) {
                for (EntityLivingBase entity : entities) {
                    try {
                        if (entity == null || entity.isDead) continue;
                        if (entity.getEntityBoundingBox().intersects(runeBounds)) return true;
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("isMobOnRune", "Failed to check entity: " + e.getMessage(), this);
                    }
                }
            }
        } catch (Exception e) {
            SpellErrorHandler.logWarning("isMobOnRune", "Failed to check for mobs: " + e.getMessage(), this);
        }
        return false;
    }

    private void eruptLava(World world, BlockPos pos, RuneData rune) {
        try {
            int poolRadius = Math.max(1, Math.min(2, Math.round(rune.radius * 0.5f)));
            int lavaBlocksCreated = 0;
            int maxLavaBlocks = 5;
            int lavaDuration = 200; // Lava lasts for 10 seconds (200 ticks) before draining

            for (int x = -poolRadius; x <= poolRadius; x++) {
                for (int z = -poolRadius; z <= poolRadius; z++) {
                    if (lavaBlocksCreated >= maxLavaBlocks) break;

                    try {
                        double distance = Math.sqrt(x * x + z * z);
                        if (distance <= poolRadius) {
                            BlockPos lavaPos = pos.add(x, 0, z);
                            BlockPos belowPos = lavaPos.down();

                            if (world.isBlockLoaded(lavaPos) && world.isAirBlock(lavaPos) &&
                                    world.isBlockLoaded(belowPos) && !world.isAirBlock(belowPos)) {
                                world.setBlockState(lavaPos, Blocks.LAVA.getDefaultState());
                                activeLavaBlocks.put(new LavaBlockData(lavaPos, world.provider.getDimension()), lavaDuration);
                                lavaBlocksCreated++;
                            }
                        }
                    } catch (Exception e) {
                    }
                }
                if (lavaBlocksCreated >= maxLavaBlocks) break;
            }

            try {
                List<EntityLivingBase> entities = EntityUtils.getEntitiesWithinRadius(
                        rune.radius, pos.getX(), pos.getY(), pos.getZ(), world, EntityLivingBase.class
                );

                if (entities != null) {
                    for (EntityLivingBase entity : entities) {
                        try {
                            if (entity == null || entity.isDead || entity == rune.caster) continue;

                            entity.attackEntityFrom(MagicDamage.causeDirectMagicDamage(rune.caster, DamageType.FIRE), rune.damage);
                            entity.setFire(rune.burnDuration / 20);
                        } catch (Exception e) {
                            SpellErrorHandler.logWarning("eruptLava", "Failed to damage entity: " + e.getMessage(), this);
                        }
                    }
                }
            } catch (Exception e) {
                SpellErrorHandler.logWarning("eruptLava", "Failed to damage entities: " + e.getMessage(), this);
            }

            if (world.isRemote) {
                spawnEruptionParticles(world, pos, rune.radius);
            }

            try {
                world.playSound(null, pos.getX(), pos.getY(), pos.getZ(),
                        SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.PLAYERS, 1.5F, 0.7F);
            } catch (Exception e) {
                SpellErrorHandler.logWarning("eruptLava", "Failed to play eruption sound: " + e.getMessage(), this);
            }

        } catch (Exception e) {
            SpellErrorHandler.logWarning("eruptLava", "Failed to erupt lava: " + e.getMessage(), this);
        }
    }

    private static void spawnRuneParticles(World world, BlockPos pos, boolean initial) {
        try {
            int ringPoints = initial ? 32 : 24;
            for (int i = 0; i < ringPoints; i++) {
                try {
                    double angle = (double) i / ringPoints * Math.PI * 2.0
                            + world.getTotalWorldTime() * 0.012;
                    double radius = 1.45;
                    double x = pos.getX() + 0.5 + Math.cos(angle) * radius;
                    double y = pos.getY() + 0.08;
                    double z = pos.getZ() + 0.5 + Math.sin(angle) * radius;

                    if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                        ParticleBuilder.create(i % 3 == 0 ? Type.MAGIC_FIRE : Type.SPARKLE)
                                .pos(x, y, z)
                                .vel(0, 0.015, 0)
                                .clr(1.0f, 0.34f + (i % 2) * 0.18f, 0.02f)
                                .time(initial ? 36 : 24)
                                .spawn(world);
                    }
                } catch (Exception e) {
                    break;
                }
            }

            // A smaller inner ring makes the trap footprint easy to read before it erupts.
            for (int i = 0; i < 12; i++) {
                double angle = (double) i / 12.0 * Math.PI * 2.0 - world.getTotalWorldTime() * 0.018;
                double x = pos.getX() + 0.5 + Math.cos(angle) * 0.55;
                double z = pos.getZ() + 0.5 + Math.sin(angle) * 0.55;
                ParticleBuilder.create(Type.SPARKLE).pos(x, pos.getY() + 0.1, z)
                        .vel(0, 0.025, 0).clr(1.0f, 0.68f, 0.08f).time(18).spawn(world);
            }
        } catch (Exception e) {
            WizardryTales.log.warn("Failed to spawn Lava Lure sigil particles.", e);
        }
    }

    private void spawnCountdownParticles(World world, BlockPos pos, int remainingTicks) {
        try {
            int intensity = Math.max(1, 40 - remainingTicks);

            for (int i = 0; i < intensity; i++) {
                try {
                    double x = pos.getX() + 0.5 + (world.rand.nextDouble() - 0.5) * 2.0;
                    double y = pos.getY() + world.rand.nextDouble() * 1.5;
                    double z = pos.getZ() + 0.5 + (world.rand.nextDouble() - 0.5) * 2.0;

                    ParticleBuilder.create(Type.SPARK)
                            .pos(x, y, z)
                            .vel(0, 0.1, 0)
                            .clr(1.0f, 0.3f, 0.0f)
                            .time(15)
                            .spawn(world);
                } catch (Exception e) {
                    break;
                }
            }
        } catch (Exception e) {
            SpellErrorHandler.logWarning("spawnCountdownParticles", "Failed to spawn countdown particles: " + e.getMessage(), this);
        }
    }

    private void spawnEruptionParticles(World world, BlockPos pos, float radius) {
        try {
            for (int i = 0; i < 50; i++) {
                try {
                    double x = pos.getX() + 0.5 + (world.rand.nextDouble() - 0.5) * radius * 2;
                    double y = pos.getY() + world.rand.nextDouble() * 3;
                    double z = pos.getZ() + 0.5 + (world.rand.nextDouble() - 0.5) * radius * 2;

                    ParticleBuilder.create(Type.SPARK)
                            .pos(x, y, z)
                            .vel((world.rand.nextDouble() - 0.5) * 0.3,
                                    world.rand.nextDouble() * 0.4,
                                    (world.rand.nextDouble() - 0.5) * 0.3)
                            .clr(1.0f, 0.4f, 0.0f)
                            .time(40)
                            .spawn(world);
                } catch (Exception e) {
                    break;
                }
            }
        } catch (Exception e) {
            SpellErrorHandler.logWarning("spawnEruptionParticles", "Failed to spawn eruption particles: " + e.getMessage(), this);
        }
    }

    private void spawnDrainParticles(World world, BlockPos pos) {
        try {
            for (int i = 0; i < 15; i++) {
                try {
                    double x = pos.getX() + 0.5 + (world.rand.nextDouble() - 0.5);
                    double y = pos.getY() + world.rand.nextDouble();
                    double z = pos.getZ() + 0.5 + (world.rand.nextDouble() - 0.5);

                    ParticleBuilder.create(Type.CLOUD)
                            .pos(x, y, z)
                            .vel(0, 0.05, 0)
                            .clr(0.8f, 0.8f, 0.8f)
                            .time(30)
                            .spawn(world);
                } catch (Exception e) {
                    break;
                }
            }
        } catch (Exception e) {
            SpellErrorHandler.logWarning("spawnDrainParticles", "Failed to spawn drain particles: " + e.getMessage(), this);
        }
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }

    public static void clearAllRunes() {
        activeRunes.clear();
        activeLavaBlocks.clear();
    }
}
