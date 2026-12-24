package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.blocks.BlockChantFire;
import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.api.Solver;
import astramusfate.wizardry_tales.chanting.ChantTheme;
import astramusfate.wizardry_tales.data.ChantWorker;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.packets.PacketSenseMarkers;
import astramusfate.wizardry_tales.data.chanting.SpellParams;
import astramusfate.wizardry_tales.data.packets.PacketTransform;
import astramusfate.wizardry_tales.entity.construct.sigils.chanting.EntityCircleAreaOnceCast;
import astramusfate.wizardry_tales.entity.construct.EntityChantShieldVisual;
import astramusfate.wizardry_tales.events.ExplosionRepairManager;
import astramusfate.wizardry_tales.events.IgniteVisualManager;
import astramusfate.wizardry_tales.events.ResurrectionManager;
import astramusfate.wizardry_tales.gui.StashGuiHandler;
import astramusfate.wizardry_tales.registry.TalesEffects;
import astramusfate.wizardry_tales.potion.EntangledEffect;
import electroblob.wizardry.util.AllyDesignationSystem;
import electroblob.wizardry.registry.WizardryBlocks;
import electroblob.wizardry.tileentity.TileEntityTimer;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockNetherWart;
import net.minecraft.block.BlockOre;
import net.minecraft.block.IGrowable;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.play.server.SPacketEntityVelocity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;

/** Additional world and entity actions exposed by the chant grammar. */
public final class ChantAdvancedPower {
    static final String REFLECT_UNTIL = "wizardry_tales_reflect_until";
    static final String REFLECT_RADIUS = "wizardry_tales_reflect_radius";
    static final String REFLECT_POWER = "wizardry_tales_reflect_power";
    static final String REFLECT_FX = "wizardry_tales_reflect_fx";
    static final String REFLECT_CASTER = "wizardry_tales_reflect_caster";
    static final String SHIELD_UNTIL = "wizardry_tales_shield_until";
    static final String SHIELD_RADIUS = "wizardry_tales_shield_radius";
    static final String SHIELD_POWER = "wizardry_tales_shield_power";
    static final String SHIELD_FX = "wizardry_tales_shield_fx";
    static final String SHIELD_ALLOW_ALLIES = "wizardry_tales_shield_allow_allies";
    static final String SHIELD_CASTER = "wizardry_tales_shield_caster";
    private static final String TRANSFORM_UNTIL = "wizardry_tales_transform_until";
    private static final String TRANSFORM_STATE = "wizardry_tales_transform_state";
    private static final String TRANSFORM_SLOW_FALL = "wizardry_tales_transform_slow_fall";
    private static final String TRANSFORM_FLYING = "wizardry_tales_transform_flying";
    private static final String TRANSFORM_GLIDING = "wizardry_tales_transform_gliding";
    private static final String TRANSFORM_AQUATIC = "wizardry_tales_transform_aquatic";
    private static final String TRANSFORM_RESTORE_PENDING = "wizardry_tales_transform_restore_size";
    private static final String DISARM_UNTIL = "wizardry_tales_disarm_until";
    private static final String DISARM_ITEMS = "wizardry_tales_disarmed_items";
    private static final String SPAWNER_UNTIL = "wizardry_tales_disarm_until";
    private static final String SPAWNER_DELAY = "wizardry_tales_original_spawn_delay";
    private static final String STASIS_UNTIL = "wizardry_tales_stasis_until";
    private static final String STASIS_X = "wizardry_tales_stasis_x";
    private static final String STASIS_Y = "wizardry_tales_stasis_y";
    private static final String STASIS_Z = "wizardry_tales_stasis_z";
    private static final String STASIS_NO_AI_SAVED = "wizardry_tales_stasis_no_ai_saved";
    private static final String STASIS_OLD_NO_AI = "wizardry_tales_stasis_old_no_ai";
    private static final Map<World, Map<Integer, WeakReference<Entity>>> STASIS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Class<?>, Boolean> INTERACTIVE_BLOCKS = new HashMap<>();
    private static final int MAX_SENSE_RADIUS = 24;

    private ChantAdvancedPower() {}

    public static boolean handles(String word) {
        switch (word) {
            case "harvest": case "grow": case "light": case "illuminate": case "reflect": case "extinguish":
            case "shield": case "barricade": case "fortify": case "restore": case "resurrect": case "disarm":
            case "transform": case "locate": case "stash": case "sense": case "sleep":
            case "telepathy": case "telekinesis": case "stasis":
                return true;
            default: return false;
        }
    }

    public static void apply(String word, EntityLivingBase caster, SpellParams spell) {
        if (!handles(word) || spell.world.isRemote) return;
        if ("locate".equals(word) && spell.processingTargetedBlocks) return;
        World world = spell.world;
        Entity target = spell.target;
        BlockPos pos = spell.castingTargeting == 2 && target != null ? target.getPosition()
                : spell.ray != null && spell.ray.typeOfHit == net.minecraft.util.math.RayTraceResult.Type.BLOCK
                ? spell.ray.getBlockPos() : spell.pos == null ? caster.getPosition() : new BlockPos(spell.pos);
        int power = Math.max(1, Math.round(spell.potency.num()));
        int seconds = Math.max(1, Math.round(spell.duration.num()));

        switch (word) {
            case "harvest":
                harvest(world, pos, spell);
                break;
            case "grow":
                grow(world, caster, pos, spell);
                break;
            case "sense":
                sense(caster, spell);
                break;
            case "telepathy":
                astramusfate.wizardry_tales.chanting.telepathy.TelepathyService.inspect(caster, spell);
                break;
            case "telekinesis":
                astramusfate.wizardry_tales.chanting.telekinesis.TelekinesisManager.start(caster, spell);
                break;
            case "stasis":
                if (!(target instanceof EntityPlayer) && target != null && pay(spell, power)) {
                    beginStasis(target, seconds);
                    spell.actionSucceeded = true;
                }
                break;
            case "sleep":
                if (target instanceof EntityLivingBase
                        && astramusfate.wizardry_tales.chanting.SleepManager.canSleep((EntityLivingBase) target)
                        && pay(spell, power * 1.5D)) {
                    spell.actionSucceeded = astramusfate.wizardry_tales.chanting.SleepManager.sleep(
                            (EntityLivingBase) target, caster, seconds);
                }
                break;
            case "light":
            case "illuminate": // Saved chants from before the Light rename remain valid.
                if (pay(spell, power) && placeLight(world, caster, pos, spell.ray, seconds, power,
                        ChantTheme.useSecondVoiceEnhancements(caster, spell), ChantTheme.isSecondVoiceCastActive(caster))) {
                    spell.actionSucceeded = true;
                }
                break;
            case "extinguish":
                if (pay(spell, power) && extinguish(world, target, pos,
                        Math.max(1, Math.min(8, Math.round(spell.size.num()))))) spell.actionSucceeded = true;
                break;
            case "reflect": {
                EntityLivingBase subject = target instanceof EntityLivingBase ? (EntityLivingBase) target : caster;
                if (subject != null && pay(spell, power)) {
                    activateField(subject, false, Math.max(1, Math.min(16, Math.round(spell.size.num()))), power, seconds,
                            spell.hasEffects, false, caster);
                    spell.actionSucceeded = true;
                }
                break;
            }
            case "shield": {
                EntityLivingBase subject = target instanceof EntityLivingBase ? (EntityLivingBase) target : caster;
                if (subject != null && pay(spell, power * 1.5D)) {
                    activateField(subject, true, Math.max(1, Math.min(16, Math.round(spell.size.num()))), power,
                            seconds, spell.hasEffects,
                            spell.allowAllies, caster);
                    spell.actionSucceeded = true;
                }
                break;
            }
            case "barricade":
                boolean customDuration = spell.wasParameterSpecified("duration");
                boolean customLifetime = spell.wasParameterSpecified("lifetime");
                int lifetime = customDuration ? Math.max(1, Math.round(spell.duration.num()))
                        : customLifetime ? Math.max(1, Math.round(spell.lifetime.num())) : 30;
                if (spell.castingTargeting == 2 && target != null) {
                    spell.actionSucceeded = astramusfate.wizardry_tales.chanting.BarricadeManager.buildCage(
                            world, caster, target, Math.max(1, Math.round(spell.size.num())),
                            Math.max(1, Math.round(spell.range.num())), power, lifetime,
                            () -> pay(spell, power * 2.0D));
                } else {
                    spell.actionSucceeded = astramusfate.wizardry_tales.chanting.BarricadeManager.buildBlock(
                            world, caster, pos, spell.ray, Math.max(1, Math.round(spell.size.num())),
                            Math.max(1, Math.round(spell.range.num())), power, lifetime,
                            () -> pay(spell, power * 2.0D));
                }
                break;
            case "fortify":
                if (spell.castingTargeting == 1 && pay(spell, power * 1.5D)) {
                    if (!world.isAirBlock(pos)) {
                        ExplosionRepairManager.fortifyBlock(world, pos, seconds);
                        spell.actionSucceeded = true;
                    }
                }
                break;
            case "restore":
                if (caster instanceof EntityPlayer) {
                    spell.actionSucceeded = ExplosionRepairManager.queueRestore((EntityPlayer) caster, spell);
                }
                break;
            case "resurrect":
                if (caster instanceof EntityPlayer) spell.actionSucceeded =
                        ResurrectionManager.resurrect((EntityPlayer) caster, spell);
                break;
            case "disarm":
                if (spell.castingTargeting == 2 && target instanceof EntityTNTPrimed && pay(spell, power)) {
                    defuseTnt((EntityTNTPrimed) target);
                    spell.actionSucceeded = true;
                } else if (spell.castingTargeting == 2 && target instanceof EntityLivingBase && pay(spell, power)) {
                    spell.actionSucceeded = disarm((EntityLivingBase) target, seconds);
                } else if (world.getTileEntity(pos) instanceof TileEntityMobSpawner
                        && pay(spell, power)) spell.actionSucceeded = disarmSpawner(world, pos, seconds);
                break;
            case "transform":
                transform(caster, target, spell, power, seconds);
                Entity transformSubject = target instanceof EntityLivingBase ? target : caster;
                spell.actionSucceeded |= transformSubject != null
                        && transformSubject.getEntityData().getLong(TRANSFORM_UNTIL) > world.getTotalWorldTime();
                break;
            case "locate":
                spell.actionSucceeded |= locate(caster, spell);
                break;
            case "stash": {
                boolean openStash = spell.keys != null && "open".equals(spell.keys.get("previous"))
                        || spell.set != null && spell.set.contains("open");
                if (openStash && caster instanceof EntityPlayer
                        && pay(spell, 5)) {
                    ((EntityPlayer) caster).openGui(WizardryTales.instance, StashGuiHandler.GUI_ID,
                            world, 0, 0, 0);
                    spell.actionSucceeded = true;
                }
                break;
            }
            default: break;
        }
    }

    private static boolean pay(SpellParams spell, double amount) {
        if (!spell.processingTargetedBlocks) {
            return ChantWorker.useMana(spell.focal, amount, true);
        }
        if (spell.targetedBlocksPaid) return true;
        boolean paid = ChantWorker.useMana(spell.focal, amount, true);
        if (paid) {
            spell.targetedBlocksPaid = true;
        }
        return paid;
    }

    private static void harvest(World world, BlockPos pos, SpellParams spell) {
        if (spell.castingTargeting == 2) return;
        BlockPos cropPos = findCrop(world, pos);
        if (cropPos == null || !isMature(world.getBlockState(cropPos))) return;
        if (!pay(spell, 2)) return;
        IBlockState state = world.getBlockState(cropPos);
        state.getBlock().dropBlockAsItem(world, cropPos, state, 0);
        world.setBlockState(cropPos, state.getBlock().getDefaultState(), 3);
        spell.actionSucceeded = true;
    }

    private static void grow(World world, EntityLivingBase caster, BlockPos pos, SpellParams spell) {
        if (spell.castingTargeting != 2) {
            BlockPos aimedBlock = spell.ray != null
                    && spell.ray.typeOfHit == RayTraceResult.Type.BLOCK
                    ? spell.ray.getBlockPos() : pos;
            BlockPos growPos = findGrowable(world, aimedBlock, pos);
            if (growPos != null) {
                IBlockState state = world.getBlockState(growPos);
                IGrowable plant = (IGrowable) state.getBlock();
                if (plant.canGrow(world, growPos, state, false) && pay(spell, 2)) {
                    boolean growCropFully = ChantTheme.useSecondVoiceEnhancements(caster, spell)
                            && (state.getBlock() instanceof BlockCrops || state.getBlock() instanceof BlockNetherWart);
                    int growthPasses = 0;
                    do {
                        state = world.getBlockState(growPos);
                        if (!plant.canGrow(world, growPos, state, false)) break;
                        plant.grow(world, world.rand, growPos, state);
                        growthPasses++;
                    } while (growCropFully && growthPasses < 32);
                    world.playEvent(2005, growPos, 0);
                    spell.actionSucceeded |= growthPasses > 0;
                }
            }
        }

        Entity target = "me".equalsIgnoreCase(spell.shape.val()) ? caster
                : spell.ray != null && spell.ray.typeOfHit == RayTraceResult.Type.ENTITY
                ? spell.ray.entityHit : spell.target;
        if (spell.castingTargeting != 1 && target instanceof EntityLivingBase) {
            boolean aimedAtEntity = spell.castingTargeting == 2;
            boolean nearbySelectedEntity = target.getDistanceSq(pos.getX() + 0.5D, pos.getY(),
                    pos.getZ() + 0.5D) < 4.0D;
            if (((aimedAtEntity || nearbySelectedEntity) && target.isEntityAlive()) && pay(spell,
                    Math.max(1, Math.round(spell.duration.num())) * 2.0D)) {
                EntangledEffect.applyAndSyncToTrackers((EntityLivingBase) target,
                        Solver.asTicks(Math.max(1, Math.round(spell.duration.num()))), 2,
                        spell.hasEffects);
                spell.actionSucceeded = true;
            }
        }
    }

    private static BlockPos findGrowable(World world, BlockPos aimedBlock, BlockPos castPosition) {
        BlockPos[] candidates = {aimedBlock, aimedBlock.up(), aimedBlock.down(),
                castPosition, castPosition.up(), castPosition.down()};
        for (BlockPos candidate : candidates) {
            if (world.isBlockLoaded(candidate)
                    && world.getBlockState(candidate).getBlock() instanceof IGrowable) return candidate;
        }
        return null;
    }

    private static void sense(EntityLivingBase caster, SpellParams spell) {
        if (!(caster instanceof EntityPlayerMP)) return;
        World world = caster.world;
        List<BlockPos> found = spell.sensedBlocks == null
                ? findSenseTargets(caster, spell) : new ArrayList<>(spell.sensedBlocks);
        Set<BlockPos> filled = new HashSet<>();
        for (BlockPos candidate : found) if (hasContainerContents(world, candidate)) filled.add(candidate);
        if (found.isEmpty()) return;
        double cost = 4.0D + found.size() / 128.0D;
        if (!pay(spell, cost)) return;
        // Sense markers are the power's result, rather than generic chant FX,
        // so keep them visible when the caster uses `off fx`.
        PacketMagic.net.sendTo(new PacketSenseMarkers(found, filled, world.provider.getDimension(),
                Math.max(1, Math.min(60, Math.round(spell.duration.num()))) * 20),
                (EntityPlayerMP) caster);
    }

    /** Counts the same capped set of blocks that Sense will actually outline. */
    public static int countSenseTargets(EntityLivingBase caster, SpellParams spell) {
        if (caster == null || spell == null || caster.world.isRemote) return 0;
        if (spell.sensedBlocks == null) spell.sensedBlocks = findSenseTargets(caster, spell);
        return spell.sensedBlocks.size();
    }

    private static List<BlockPos> findSenseTargets(EntityLivingBase caster, SpellParams spell) {
        World world = spell.world;
        BlockPos center = spell.ray != null && spell.ray.typeOfHit == RayTraceResult.Type.BLOCK
                ? spell.ray.getBlockPos()
                : spell.castingTargeting == 2 && spell.target != null
                ? spell.target.getPosition() : new BlockPos(caster.posX, caster.posY, caster.posZ);
        int radius = Math.max(1, Math.min(MAX_SENSE_RADIUS, Math.round(spell.range.num())));
        if (spell.set != null && spell.set.stream().anyMatch(token -> "size".equalsIgnoreCase(token))) {
            radius = Math.max(1, Math.min(MAX_SENSE_RADIUS, Math.round(spell.size.num())));
        }

        List<BlockPos> found = new ArrayList<>();
        int radiusSquared = radius * radius;
        int minY = Math.max(0, center.getY() - radius);
        int maxY = Math.min(world.getActualHeight() - 1, center.getY() + radius);
        for (int x = -radius; x <= radius; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + (y - center.getY()) * (y - center.getY()) + z * z > radiusSquared) continue;
                    BlockPos candidate = center.add(x, y - center.getY(), z);
                    if (!world.isBlockLoaded(candidate) || !isSenseTarget(world, candidate)) continue;
                    found.add(candidate.toImmutable());
                }
            }
        }
        Collections.sort(found, (first, second) -> Double.compare(first.distanceSq(center), second.distanceSq(center)));
        if (found.size() > 1024) return new ArrayList<>(found.subList(0, 1024));
        return found;
    }

    /** True for ore, tile entities, and blocks that implement a right-click action. */
    public static boolean isSenseTarget(World world, BlockPos pos) {
        if (world == null || pos == null || !world.isBlockLoaded(pos)) return false;
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        ResourceLocation id = block.getRegistryName();
        if (block instanceof BlockOre || id != null && id.getResourcePath().toLowerCase().contains("ore")) {
            return true;
        }
        if (block instanceof BlockContainer || block instanceof ITileEntityProvider || block.hasTileEntity(state)) {
            return true;
        }
        // Pressure plates activate from entity contact rather than a right-click override,
        // and a few vanilla toggle blocks rely on state handling outside Block.onBlockActivated.
        if (isVanillaToggleBlock(id)) return true;
        return overridesBlockActivation(block);
    }

    private static boolean isVanillaToggleBlock(ResourceLocation id) {
        if (id == null || !"minecraft".equals(id.getResourceDomain())) return false;
        String path = id.getResourcePath().toLowerCase(java.util.Locale.ROOT);
        return path.contains("lever") || path.contains("button") || path.contains("pressure_plate")
                || path.contains("trapdoor") || path.endsWith("_door") || path.endsWith("_fence_gate")
                || path.contains("repeater") || path.contains("comparator");
    }

    private static boolean hasContainerContents(World world, BlockPos pos) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile == null) return false;
        if (tile instanceof IInventory) {
            IInventory inventory = (IInventory) tile;
            for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (stack != null && !stack.isEmpty()) return true;
            }
        }
        if (hasItems(tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null))) return true;
        for (EnumFacing side : EnumFacing.values()) {
            if (hasItems(tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side))) return true;
        }
        return false;
    }

    private static boolean hasItems(IItemHandler inventory) {
        if (inventory == null) return false;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack != null && !stack.isEmpty()) return true;
        }
        return false;
    }

    private static boolean overridesBlockActivation(Block block) {
        Class<?> blockClass = block.getClass();
        Boolean cached = INTERACTIVE_BLOCKS.get(blockClass);
        if (cached != null) return cached;
        boolean interactive = false;
        try {
            Method method = blockClass.getMethod("onBlockActivated", World.class, BlockPos.class,
                    IBlockState.class, EntityPlayer.class, EnumHand.class, EnumFacing.class,
                    float.class, float.class, float.class);
            interactive = method.getDeclaringClass() != Block.class;
        } catch (NoSuchMethodException ignored) {
            // A block without the vanilla activation hook is not interactable by right-click.
        }
        INTERACTIVE_BLOCKS.put(blockClass, interactive);
        return interactive;
    }

    private static BlockPos findCrop(World world, BlockPos pos) {
        BlockPos[] candidates = {pos, pos.up(), pos.down()};
        for (BlockPos candidate : candidates) {
            Block block = world.getBlockState(candidate).getBlock();
            if (block instanceof BlockCrops || block instanceof BlockNetherWart) return candidate;
        }
        return null;
    }

    private static boolean isMature(IBlockState state) {
        for (Map.Entry<net.minecraft.block.properties.IProperty<?>, Comparable<?>> entry : state.getProperties().entrySet()) {
            if (!"age".equals(entry.getKey().getName()) || !(entry.getValue() instanceof Integer)) continue;
            int max = 0;
            for (Object allowed : entry.getKey().getAllowedValues()) {
                if (allowed instanceof Integer) max = Math.max(max, (Integer) allowed);
            }
            return ((Integer) entry.getValue()) >= max;
        }
        return false;
    }

    /** Shared crop maturity check for persistent farm constructs and grow/harvest chants. */
    public static boolean isMatureBlock(IBlockState state) {
        return state != null && isMature(state);
    }

    private static boolean placeLight(World world, EntityLivingBase caster, BlockPos hit,
                                      net.minecraft.util.math.RayTraceResult ray, int seconds, int power,
                                      boolean enhanced, boolean secondVoiceTheme) {
        BlockPos lightPos = ray != null && ray.typeOfHit == net.minecraft.util.math.RayTraceResult.Type.BLOCK
                ? hit.offset(ray.sideHit) : hit;
        if (!world.isBlockLoaded(lightPos)) return false;
        IBlockState state = world.getBlockState(lightPos);
        if (!state.getMaterial().isReplaceable() && state.getBlock() != WizardryBlocks.magic_light) return false;
        if (state.getBlock() != WizardryBlocks.magic_light
                && !world.setBlockState(lightPos, WizardryBlocks.magic_light.getDefaultState(), 3)) return false;

        TileEntity tile = world.getTileEntity(lightPos);
        if (tile instanceof TileEntityTimer) ((TileEntityTimer) tile).setLifetime(Solver.asTicks(seconds));
        if (secondVoiceTheme) SecondVoiceWorldRules.markThemedLight(world, lightPos, seconds);

        // A single Wizardry Magic Light already emits Minecraft's maximum light
        // value. Higher power extends its actual lit reach with invisible air
        // light points; only the one source block gets Wizardry's visible flare.
        int radius = Math.max(0, Math.min(8, Math.max(1, power) - 1 + (enhanced ? 1 : 0)));
        if (radius > 0) {
            int lifetimeTicks = Solver.asTicks(seconds);
            for (BlockPos offset : lightFieldOffsets(radius)) {
                BlockPos supportPos = lightPos.add(offset);
                if (supportPos.equals(lightPos) || !world.isBlockLoaded(supportPos)
                        || !world.isAirBlock(supportPos) || world.getTileEntity(supportPos) != null) continue;
                astramusfate.wizardry_tales.api.classes.ITemporaryBlock.placeTemporaryBlock(
                        caster, world, astramusfate.wizardry_tales.registry.TalesBlocks.chant_light_support,
                        supportPos, lifetimeTicks, true);
            }
        }
        return true;
    }

    /** Returns 26 evenly distributed points on a power-scaled shell. */
    private static java.util.Set<BlockPos> lightFieldOffsets(int radius) {
        java.util.Set<BlockPos> offsets = new java.util.LinkedHashSet<>();
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    if (x == 0 && y == 0 && z == 0) continue;
                    double length = Math.sqrt(x * x + y * y + z * z);
                    offsets.add(new BlockPos(Math.round((float) (x * radius / length)),
                            Math.round((float) (y * radius / length)),
                            Math.round((float) (z * radius / length))));
                }
            }
        }
        return offsets;
    }

    private static boolean extinguish(World world, Entity target, BlockPos center, int radius) {
        boolean affected = false;
        AxisAlignedBB area = new AxisAlignedBB(center).grow(radius, Math.max(2, radius / 2), radius);
        for (EntityLivingBase entity : world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            if (entity.isBurning()) { entity.extinguish(); affected = true; }
        }
        if (target instanceof EntityLivingBase && ((EntityLivingBase) target).isBurning()) {
            ((EntityLivingBase) target).extinguish();
            affected = true;
        }
        for (BlockPos blockPos : BlockPos.getAllInBox(center.add(-radius, -2, -radius), center.add(radius, 2, radius))) {
            IBlockState state = world.getBlockState(blockPos);
            if (state.getBlock() == Blocks.FIRE || BlockChantFire.isChantFire(state)) {
                if (world.setBlockToAir(blockPos)) {
                    // A Zone extinguish can remove many adjacent light sources
                    // in one cast. Queue a post-batch relight for both ordinary
                    // fire and the invisible custom fire block, since vanilla's
                    // immediate check may skip positions at unloaded chunk
                    // boundaries or be overwhelmed by a dense removal batch.
                    IgniteVisualManager.requestBlockLightRefresh(world, blockPos);
                    SecondVoiceWorldRules.releasePersistentFire(world, blockPos);
                    affected = true;
                }
            }
        }
        return affected;
    }

    private static void activateField(EntityLivingBase subject, boolean shield, int radius, int power, int seconds,
                                      boolean particles, boolean allowAllies, EntityLivingBase caster) {
        NBTTagCompound data = subject.getEntityData();
        String until = shield ? SHIELD_UNTIL : REFLECT_UNTIL;
        String size = shield ? SHIELD_RADIUS : REFLECT_RADIUS;
        String fx = shield ? SHIELD_FX : REFLECT_FX;
        data.setLong(until, subject.world.getTotalWorldTime() + seconds * 20L);
        data.setInteger(size, radius);
        data.setInteger(shield ? SHIELD_POWER : REFLECT_POWER, power);
        data.setBoolean(fx, particles);
        if (caster != null) data.setUniqueId(shield ? SHIELD_CASTER : REFLECT_CASTER, caster.getUniqueID());
        else data.removeTag(shield ? SHIELD_CASTER : REFLECT_CASTER);
        if (shield) {
            data.setBoolean(SHIELD_ALLOW_ALLIES, allowAllies);
        }
        // The shield and reflect meshes are part of the power itself, not optional FX.
        // `off fx` suppresses the chant's sound and transient cast particles only.
        int color = astramusfate.wizardry_tales.chanting.FlyManager.getChantColor(
                caster instanceof EntityPlayer ? (EntityPlayer) caster : null);
        updateFieldVisual(subject, radius, seconds, true, !shield, caster, color);
    }

    private static void updateFieldVisual(EntityLivingBase subject, int radius, int seconds,
                                          boolean visible, boolean reflectVisual,
                                          EntityLivingBase caster, int color) {
        List<EntityChantShieldVisual> matching = subject.world.getEntitiesWithinAABB(
                EntityChantShieldVisual.class, subject.getEntityBoundingBox().grow(40.0D));
        EntityChantShieldVisual active = null;
        for (EntityChantShieldVisual visual : matching) {
            if (visual.getShieldOwner() != subject || visual.isReflectVisual() != reflectVisual) continue;
            if (active == null) active = visual;
            else visual.setDead();
        }

        if (!visible) {
            if (active != null) active.setDead();
            return;
        }

        if (active == null) {
            active = new EntityChantShieldVisual(subject.world);
            active.setReflectVisual(reflectVisual);
            active.setShieldOwner(subject);
            active.setRadius(radius);
            active.setCaster(caster);
            active.setChantColor(color);
            active.setLifetimeTicks(seconds * 20);
            subject.world.spawnEntity(active);
        } else {
            active.setReflectVisual(reflectVisual);
            active.setShieldOwner(subject);
            active.setRadius(radius);
            active.setCaster(caster);
            active.setChantColor(color);
            active.setLifetimeTicks(seconds * 20);
        }
    }

    private static boolean removeFieldVisuals(EntityLivingBase subject) {
        boolean removed = false;
        List<EntityChantShieldVisual> matching = subject.world.getEntitiesWithinAABB(
                EntityChantShieldVisual.class, subject.getEntityBoundingBox().grow(40.0D));
        for (EntityChantShieldVisual visual : matching) {
            if (visual.getShieldOwner() == subject) {
                visual.setDead();
                removed = true;
            }
        }
        return removed;
    }

    static void showFieldImpact(EntityLivingBase subject, boolean reflectVisual, Vec3d impact) {
        if (subject == null || subject.world.isRemote || impact == null) return;
        List<EntityChantShieldVisual> matching = subject.world.getEntitiesWithinAABB(
                EntityChantShieldVisual.class, subject.getEntityBoundingBox().grow(40.0D));
        for (EntityChantShieldVisual visual : matching) {
            if (visual.getShieldOwner() == subject && visual.isReflectVisual() == reflectVisual) {
                visual.setImpact(impact);
                return;
            }
        }
    }

    public static void tickEntity(EntityLivingBase subject) {
        if (subject.world.isRemote) return;
        NBTTagCompound data = subject.getEntityData();
        long now = subject.world.getTotalWorldTime();
        tickField(subject, data, now, false);
        tickField(subject, data, now, true);
        astramusfate.wizardry_tales.chanting.LocateManager.tick(subject);
        if (data.hasKey(TRANSFORM_UNTIL)) {
            if (now >= data.getLong(TRANSFORM_UNTIL)) {
                clearTransform(subject, data);
            } else {
                migrateLegacyTransformState(subject, data);
                if (data.getBoolean(TRANSFORM_FLYING)) {
                    subject.setNoGravity(true);
                    subject.fallDistance = 0;
                }
            }
        }
        if (data.hasKey(DISARM_UNTIL) && now >= data.getLong(DISARM_UNTIL)) restoreDisarm(subject, data);
    }

    /** Clears active defensive fields and a temporary mob appearance. */
    public static boolean dispelReflectShieldTransform(EntityLivingBase target) {
        if (target == null || target.world.isRemote) return false;
        NBTTagCompound data = target.getEntityData();
        boolean changed = false;
        for (String key : new String[]{REFLECT_UNTIL, REFLECT_RADIUS, REFLECT_POWER, REFLECT_FX,
                REFLECT_CASTER,
                SHIELD_UNTIL, SHIELD_RADIUS, SHIELD_POWER, SHIELD_FX, SHIELD_ALLOW_ALLIES, SHIELD_CASTER}) {
            if (data.hasKey(key)) {
                data.removeTag(key);
                changed = true;
            }
        }
        changed |= removeFieldVisuals(target);
        changed |= astramusfate.wizardry_tales.chanting.LocateManager.cancel(target);
        changed |= astramusfate.wizardry_tales.chanting.SleepManager.cancel(target);
        changed |= astramusfate.wizardry_tales.chanting.BlendInManager.cancel(target);
        if (data.hasKey(TRANSFORM_UNTIL)) {
            clearTransform(target, data);
            changed = true;
        }
        return changed;
    }

    private static void clearTransform(EntityLivingBase target, NBTTagCompound data) {
        NBTTagCompound state = data.getCompoundTag(TRANSFORM_STATE);
        NBTTagList savedAttributes = state.getTagList("Attributes", Constants.NBT.TAG_COMPOUND);
        restoreTransformAttributes(target, savedAttributes);
        if (state.hasKey("NoGravity")) target.setNoGravity(state.getBoolean("NoGravity"));
        if (state.hasKey("Health") && state.hasKey("Attributes")) {
            target.setHealth((float) Math.min(state.getDouble("Health"), target.getMaxHealth()));
        }
        if (target instanceof EntityPlayer && state.hasKey("EyeHeight")) {
            ((EntityPlayer) target).eyeHeight = state.getFloat("EyeHeight");
        }
        ChantPower.restoreTransformSize(target, state);
        if (state.hasKey("Width") && state.hasKey("Height")) {
            ChantPower.setEntityDimensions(target, state.getFloat("Width"), state.getFloat("Height"));
            data.setFloat("wizardry_tales_transform_restore_width", state.getFloat("Width"));
            data.setFloat("wizardry_tales_transform_restore_height", state.getFloat("Height"));
            data.setBoolean(TRANSFORM_RESTORE_PENDING, true);
        }
        if (target instanceof EntityPlayerMP && state.hasKey("PlayerAllowFlying")) {
            EntityPlayerMP player = (EntityPlayerMP) target;
            player.capabilities.allowFlying = state.getBoolean("PlayerAllowFlying");
            player.capabilities.isFlying = state.getBoolean("PlayerIsFlying");
            player.capabilities.setFlySpeed(state.getFloat("PlayerFlySpeed"));
            player.sendPlayerAbilities();
        }
        data.removeTag(TRANSFORM_STATE);
        data.removeTag(TRANSFORM_SLOW_FALL);
        data.removeTag(TRANSFORM_FLYING);
        data.removeTag(TRANSFORM_GLIDING);
        data.removeTag(TRANSFORM_AQUATIC);
        data.removeTag(TRANSFORM_UNTIL);
        PacketMagic.net.sendToDimension(new PacketTransform(target.getEntityId(), "", 0,
                state.getFloat("Width"), state.getFloat("Height"), state.hasKey("EyeHeight")
                ? state.getFloat("EyeHeight") : target instanceof EntityPlayer
                ? ((EntityPlayer) target).eyeHeight : -1.0F), target.dimension);
    }

    private static void restoreTransformAttributes(EntityLivingBase target, NBTTagList savedAttributes) {
        for (IAttributeInstance instance : target.getAttributeMap().getAllAttributes()) {
            String name = instance.getAttribute().getName();
            for (int i = 0; i < savedAttributes.tagCount(); i++) {
                NBTTagCompound saved = savedAttributes.getCompoundTagAt(i);
                if (name.equals(saved.getString("Name"))) {
                    instance.removeAllModifiers();
                    if (saved.getBoolean("Added")) {
                        instance.setBaseValue(instance.getAttribute().getDefaultValue());
                    } else {
                        instance.setBaseValue(saved.getDouble("Base"));
                        NBTTagList savedModifiers = saved.getTagList("Modifiers", Constants.NBT.TAG_COMPOUND);
                        for (int modifierIndex = 0; modifierIndex < savedModifiers.tagCount(); modifierIndex++) {
                            NBTTagCompound modifier = savedModifiers.getCompoundTagAt(modifierIndex);
                            AttributeModifier restored = new AttributeModifier(
                                    java.util.UUID.fromString(modifier.getString("Id")), modifier.getString("Name"),
                                    modifier.getDouble("Amount"), modifier.getInteger("Operation"));
                            restored.setSaved(modifier.getBoolean("Saved"));
                            instance.applyModifier(restored);
                        }
                    }
                    break;
                }
            }
        }
    }

    /** Removes mob attributes and collision changes saved by earlier transform versions. */
    private static void migrateLegacyTransformState(EntityLivingBase target, NBTTagCompound data) {
        NBTTagCompound state = data.getCompoundTag(TRANSFORM_STATE);
        boolean hadAttributes = state.hasKey("Attributes") && !state.getBoolean("HealthOnly");
        boolean hadFormSize = state.hasKey("FormWidth") || state.hasKey("FormHeight");
        boolean hadArtemisSize = state.hasKey("ArtemisDefaultWidth") || state.hasKey("ArtemisDefaultHeight");
        if (!hadAttributes && !hadFormSize && !hadArtemisSize) return;

        if (hadAttributes) {
            restoreTransformAttributes(target, state.getTagList("Attributes", Constants.NBT.TAG_COMPOUND));
            if (state.hasKey("Health")) {
                target.setHealth((float) Math.min(state.getDouble("Health"), target.getMaxHealth()));
            }
        }
        ChantPower.restoreTransformSize(target, state);
        if (state.hasKey("Width") && state.hasKey("Height")) {
            ChantPower.setEntityDimensions(target, state.getFloat("Width"), state.getFloat("Height"));
        }
        if (!data.getBoolean(TRANSFORM_FLYING)) target.setNoGravity(false);
        for (String key : new String[]{"Attributes", "Health", "FormWidth", "FormHeight",
                "ArtemisTrans", "ArtemisDefaultWidth", "ArtemisDefaultHeight"}) {
            state.removeTag(key);
        }
        data.removeTag(TRANSFORM_SLOW_FALL);
        data.removeTag(TRANSFORM_GLIDING);
        data.removeTag(TRANSFORM_AQUATIC);
        data.setTag(TRANSFORM_STATE, state);
    }

    /** Reapplies collision dimensions after ArtemisLib's own tick handlers run. */
    public static void enforceTransformDimensions(EntityLivingBase target, boolean finalPlayerPass) {
        if (target == null || target.world == null || target.world.isRemote) return;
        NBTTagCompound data = target.getEntityData();
        if (data.hasKey(TRANSFORM_UNTIL)) {
            NBTTagCompound state = data.getCompoundTag(TRANSFORM_STATE);
            if (target instanceof EntityPlayer && state.hasKey("FormEyeHeight")) {
                ((EntityPlayer) target).eyeHeight = state.getFloat("FormEyeHeight");
            }
        } else if (data.getBoolean(TRANSFORM_RESTORE_PENDING)) {
            ChantPower.setEntityDimensions(target,
                    data.getFloat("wizardry_tales_transform_restore_width"),
                    data.getFloat("wizardry_tales_transform_restore_height"));
            if (!(target instanceof EntityPlayer) || finalPlayerPass) {
                data.removeTag(TRANSFORM_RESTORE_PENDING);
                data.removeTag("wizardry_tales_transform_restore_width");
                data.removeTag("wizardry_tales_transform_restore_height");
            }
        }
    }

    private static void tickField(EntityLivingBase subject, NBTTagCompound data, long now, boolean shield) {
        String untilKey = shield ? SHIELD_UNTIL : REFLECT_UNTIL;
        if (!data.hasKey(untilKey)) return;
        if (now >= data.getLong(untilKey)) {
            data.removeTag(untilKey);
            data.removeTag(shield ? SHIELD_RADIUS : REFLECT_RADIUS);
            data.removeTag(shield ? SHIELD_POWER : REFLECT_POWER);
            data.removeTag(shield ? SHIELD_FX : REFLECT_FX);
            if (shield) {
                data.removeTag(SHIELD_ALLOW_ALLIES);
                data.removeTag(SHIELD_CASTER);
            } else data.removeTag(REFLECT_CASTER);
            removeFieldVisual(subject, !shield);
            return;
        }
        String casterKey = shield ? SHIELD_CASTER : REFLECT_CASTER;
        EntityLivingBase fieldCaster = null;
        if (data.hasUniqueId(casterKey)) {
            UUID casterId = data.getUniqueId(casterKey);
            fieldCaster = subject.world.getPlayerEntityByUUID(casterId);
            if (fieldCaster == null) {
                for (Entity entity : subject.world.loadedEntityList) {
                    if (casterId.equals(entity.getUniqueID()) && entity instanceof EntityLivingBase) {
                        fieldCaster = (EntityLivingBase) entity;
                        break;
                    }
                }
            }
        }
        String fieldPower = shield ? "shield" : "reflect";
        if (ChantingCodex.isPowerDisabled(fieldPower)
                || Tales.chanting.antiChantingEnabled
                && (astramusfate.wizardry_tales.suppression.AntiMagicFieldRegistry.blocksChanting(
                        subject.world, subject.getPosition())
                || astramusfate.wizardry_tales.suppression.ChantingSuppression.blocksCast(subject.world,
                        fieldCaster, subject, subject.getPosition(), java.util.Collections.singletonList(fieldPower)))) {
            data.removeTag(untilKey);
            data.removeTag(shield ? SHIELD_RADIUS : REFLECT_RADIUS);
            data.removeTag(shield ? SHIELD_POWER : REFLECT_POWER);
            data.removeTag(shield ? SHIELD_FX : REFLECT_FX);
            if (shield) {
                data.removeTag(SHIELD_ALLOW_ALLIES);
                data.removeTag(SHIELD_CASTER);
            } else data.removeTag(REFLECT_CASTER);
            removeFieldVisual(subject, !shield);
            return;
        }
        int radius = Math.max(1, data.getInteger(shield ? SHIELD_RADIUS : REFLECT_RADIUS));
        astramusfate.wizardry_tales.chanting.DefensiveMagicManager.interceptNearField(subject, radius, shield);
    }

    private static void removeFieldVisual(EntityLivingBase subject, boolean reflectVisual) {
        List<EntityChantShieldVisual> matching = subject.world.getEntitiesWithinAABB(
                EntityChantShieldVisual.class, subject.getEntityBoundingBox().grow(40.0D));
        for (EntityChantShieldVisual visual : matching) {
            if (visual.getShieldOwner() == subject && visual.isReflectVisual() == reflectVisual) visual.setDead();
        }
    }

    private static EntityLivingBase findShieldCaster(World world, NBTTagCompound data) {
        if (!data.hasUniqueId(SHIELD_CASTER)) return null;
        UUID casterId = data.getUniqueId(SHIELD_CASTER);
        EntityPlayer playerCaster = world.getPlayerEntityByUUID(casterId);
        if (playerCaster != null) return playerCaster;
        for (Entity entity : world.loadedEntityList) {
            if (casterId.equals(entity.getUniqueID()) && entity instanceof EntityLivingBase) {
                return (EntityLivingBase) entity;
            }
        }
        return null;
    }

    private static boolean disarm(EntityLivingBase target, int seconds) {
        NBTTagCompound data = target.getEntityData();
        if (!data.hasKey(DISARM_ITEMS)) {
            NBTTagList saved = new NBTTagList();
            for (net.minecraft.inventory.EntityEquipmentSlot slot : new net.minecraft.inventory.EntityEquipmentSlot[]{
                    net.minecraft.inventory.EntityEquipmentSlot.MAINHAND, net.minecraft.inventory.EntityEquipmentSlot.OFFHAND}) {
                net.minecraft.item.ItemStack stack = target.getItemStackFromSlot(slot);
                if (stack.isEmpty()) continue;
                NBTTagCompound item = new NBTTagCompound();
                item.setInteger("slot", slot.getIndex());
                item.setTag("stack", stack.writeToNBT(new NBTTagCompound()));
                saved.appendTag(item);
                target.setItemStackToSlot(slot, net.minecraft.item.ItemStack.EMPTY);
            }
            if (saved.tagCount() == 0) return false;
            data.setTag(DISARM_ITEMS, saved);
        }
        data.setLong(DISARM_UNTIL, target.world.getTotalWorldTime() + seconds * 20L);
        return true;
    }

    private static void restoreDisarm(EntityLivingBase target, NBTTagCompound data) {
        NBTTagList saved = data.getTagList(DISARM_ITEMS, Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < saved.tagCount(); i++) {
            NBTTagCompound item = saved.getCompoundTagAt(i);
            net.minecraft.inventory.EntityEquipmentSlot slot = net.minecraft.inventory.EntityEquipmentSlot.values()[item.getInteger("slot")];
            net.minecraft.item.ItemStack stack = new net.minecraft.item.ItemStack(item.getCompoundTag("stack"));
            if (target.getItemStackFromSlot(slot).isEmpty()) target.setItemStackToSlot(slot, stack);
            else if (target instanceof EntityPlayer && ((EntityPlayer) target).inventory.addItemStackToInventory(stack)) { /* restored */ }
            else target.entityDropItem(stack, 0.25F);
        }
        data.removeTag(DISARM_ITEMS);
        data.removeTag(DISARM_UNTIL);
    }

    private static boolean disarmSpawner(World world, BlockPos pos, int seconds) {
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof TileEntityMobSpawner)) return false;
        TileEntityMobSpawner spawner = (TileEntityMobSpawner) tile;
        NBTTagCompound data = tile.getTileData();
        if (!data.hasKey(SPAWNER_DELAY)) {
            NBTTagCompound state = spawner.writeToNBT(new NBTTagCompound());
            data.setInteger(SPAWNER_DELAY, state.getShort("Delay"));
        }
        data.setLong(SPAWNER_UNTIL, world.getTotalWorldTime() + seconds * 20L);
        NBTTagCompound state = spawner.writeToNBT(new NBTTagCompound());
        state.setShort("Delay", (short) 32767);
        spawner.readFromNBT(state);
        tile.markDirty();
        return true;
    }

    private static void defuseTnt(EntityTNTPrimed tnt) {
        if (tnt == null || tnt.world == null || tnt.world.isRemote || tnt.isDead) return;
        World world = tnt.world;
        BlockPos pos = tnt.getPosition();
        // Return a live TNT block when there is room; otherwise safely dissipate
        // the primed entity instead of allowing its fuse to finish.
        if (world.isBlockLoaded(pos) && world.getBlockState(pos).getMaterial().isReplaceable()) {
            world.setBlockState(pos, Blocks.TNT.getDefaultState(), 3);
        }
        tnt.setDead();
    }

    private static void beginStasis(Entity target, int seconds) {
        if (target == null || target.world == null || target.world.isRemote || target instanceof EntityPlayer) return;
        World world = target.world;
        NBTTagCompound data = target.getEntityData();
        long now = world.getTotalWorldTime();
        long until = now + Math.max(1, seconds) * 20L;
        if (!data.hasKey(STASIS_UNTIL) || data.getLong(STASIS_UNTIL) <= now) {
            data.setDouble(STASIS_X, target.posX);
            data.setDouble(STASIS_Y, target.posY);
            data.setDouble(STASIS_Z, target.posZ);
            if (target instanceof EntityLiving) {
                EntityLiving living = (EntityLiving) target;
                data.setBoolean(STASIS_NO_AI_SAVED, true);
                data.setBoolean(STASIS_OLD_NO_AI, living.isAIDisabled());
                living.setNoAI(true);
            } else {
                data.removeTag(STASIS_NO_AI_SAVED);
                data.removeTag(STASIS_OLD_NO_AI);
            }
        }
        data.setLong(STASIS_UNTIL, Math.max(until, data.getLong(STASIS_UNTIL)));
        registerStasisEntity(target);
    }

    /** Re-registers persistent stasis when an affected entity is loaded from a chunk. */
    public static void onEntityJoinWorld(Entity entity) {
        if (entity == null || entity.world == null || entity.world.isRemote || entity instanceof EntityPlayer) return;
        NBTTagCompound data = entity.getEntityData();
        if (!data.hasKey(STASIS_UNTIL)) return;
        if (entity.world.getTotalWorldTime() >= data.getLong(STASIS_UNTIL)) {
            clearStasis(entity, data);
            return;
        }
        registerStasisEntity(entity);
    }

    private static void registerStasisEntity(Entity entity) {
        synchronized (STASIS) {
            STASIS.computeIfAbsent(entity.world, key -> new HashMap<Integer, WeakReference<Entity>>())
                    .put(entity.getEntityId(), new WeakReference<Entity>(entity));
        }
    }

    private static void tickStasis(World world) {
        Map<Integer, WeakReference<Entity>> active;
        synchronized (STASIS) { active = STASIS.get(world); }
        if (active == null || active.isEmpty()) return;
        long now = world.getTotalWorldTime();
        synchronized (active) {
            Iterator<Map.Entry<Integer, WeakReference<Entity>>> iterator = active.entrySet().iterator();
            while (iterator.hasNext()) {
                Entity entity = iterator.next().getValue().get();
                if (entity == null || entity.isDead) {
                    iterator.remove();
                    continue;
                }
                NBTTagCompound data = entity.getEntityData();
                if (entity.world != world || entity instanceof EntityPlayer) {
                    clearStasis(entity, data);
                    iterator.remove();
                    continue;
                }
                if (!data.hasKey(STASIS_UNTIL) || now >= data.getLong(STASIS_UNTIL)) {
                    clearStasis(entity, data);
                    iterator.remove();
                    continue;
                }
                if (entity instanceof EntityLiving) ((EntityLiving) entity).setNoAI(true);
                entity.setPosition(data.getDouble(STASIS_X), data.getDouble(STASIS_Y), data.getDouble(STASIS_Z));
                entity.motionX = 0.0D;
                entity.motionY = 0.0D;
                entity.motionZ = 0.0D;
                entity.fallDistance = 0.0F;
                entity.velocityChanged = true;
            }
            if (active.isEmpty()) synchronized (STASIS) { STASIS.remove(world); }
        }
    }

    private static void clearStasis(Entity entity, NBTTagCompound data) {
        if (entity instanceof EntityLiving && data.getBoolean(STASIS_NO_AI_SAVED)) {
            ((EntityLiving) entity).setNoAI(data.getBoolean(STASIS_OLD_NO_AI));
        }
        data.removeTag(STASIS_UNTIL);
        data.removeTag(STASIS_X);
        data.removeTag(STASIS_Y);
        data.removeTag(STASIS_Z);
        data.removeTag(STASIS_NO_AI_SAVED);
        data.removeTag(STASIS_OLD_NO_AI);
    }

    public static void tickWorld(World world) {
        if (world.isRemote) return;
        tickStasis(world);
        astramusfate.wizardry_tales.chanting.BarricadeManager.tickWorld(world);
        // Timed spawner restoration is not tick-sensitive. Scan once per second and walk
        // the server-owned list directly instead of allocating a copy every world tick.
        if (world.getTotalWorldTime() % 20L != 0L) return;
        List<TileEntity> loadedTiles = world.loadedTileEntityList;
        for (int i = 0; i < loadedTiles.size(); i++) {
            TileEntity tile = loadedTiles.get(i);
            if (!(tile instanceof TileEntityMobSpawner)) continue;
            NBTTagCompound data = tile.getTileData();
            if (!data.hasKey(SPAWNER_UNTIL) || world.getTotalWorldTime() < data.getLong(SPAWNER_UNTIL)) continue;
            NBTTagCompound state = tile.writeToNBT(new NBTTagCompound());
            state.setShort("Delay", (short) Math.max(20, data.getInteger(SPAWNER_DELAY)));
            tile.readFromNBT(state);
            data.removeTag(SPAWNER_UNTIL);
            data.removeTag(SPAWNER_DELAY);
            tile.markDirty();
        }
    }

    private static void transform(EntityLivingBase caster, Entity target, SpellParams spell, int power, int seconds) {
        Entity subject = target instanceof EntityLivingBase ? target : caster;
        if (!(subject instanceof EntityLivingBase)) return;
        String name = spell.keys == null ? "" : spell.keys.get("next");
        if (name == null || name.isEmpty()) return;
        EntityEntry entry = resolveEntityEntry(name);
        if (entry == null || !EntityLivingBase.class.isAssignableFrom(entry.getEntityClass())) {
            if (caster != null) caster.sendMessage(new net.minecraft.util.text.TextComponentString("Unknown mob: " + name));
            return;
        }
        EntityLivingBase transformed = (EntityLivingBase) subject;
        EntityLivingBase model;
        try {
            Entity sample = entry.newInstance(subject.world);
            if (!(sample instanceof EntityLivingBase)) return;
            model = (EntityLivingBase) sample;
        } catch (Exception exception) {
            return;
        }
        if (!pay(spell, power * 2.0)) return;

        NBTTagCompound data = transformed.getEntityData();
        if (data.hasKey(TRANSFORM_UNTIL)) clearTransform(transformed, data);
        data.removeTag(TRANSFORM_RESTORE_PENDING);
        data.removeTag("wizardry_tales_transform_restore_width");
        data.removeTag("wizardry_tales_transform_restore_height");
        NBTTagCompound state = new NBTTagCompound();
        state.setString("MobId", entry.getRegistryName().toString());
        state.setBoolean("NoGravity", transformed.hasNoGravity());
        state.setFloat("Width", transformed.width);
        state.setFloat("Height", transformed.height);
        state.setFloat("FormEyeHeight", model.getEyeHeight());
        IAttributeInstance targetHealth = transformed.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH);
        IAttributeInstance modelHealth = model.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH);
        if (targetHealth != null && modelHealth != null) {
            state.setTag("Attributes", saveTransformAttribute(targetHealth));
            state.setBoolean("HealthOnly", true);
        }
        if (transformed instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) transformed;
            state.setFloat("EyeHeight", player.eyeHeight);
            state.setBoolean("PlayerAllowFlying", player.capabilities.allowFlying);
            state.setBoolean("PlayerIsFlying", player.capabilities.isFlying);
            state.setFloat("PlayerFlySpeed", player.capabilities.getFlySpeed());
        }
        data.setTag(TRANSFORM_STATE, state);
        ResourceLocation mobId = entry.getRegistryName();
        boolean flyingForm = isFlyingForm(model, mobId);
        if (targetHealth != null && modelHealth != null) {
            targetHealth.removeAllModifiers();
            targetHealth.setBaseValue(modelHealth.getBaseValue());
            for (AttributeModifier modifier : modelHealth.getModifiers()) {
                targetHealth.applyModifier(new AttributeModifier(modifier.getID(), modifier.getName(),
                        modifier.getAmount(), modifier.getOperation()).setSaved(modifier.isSaved()));
            }
            transformed.setHealth(Math.min(transformed.getHealth(), transformed.getMaxHealth()));
        }
        transformed.setNoGravity(flyingForm);
        if (transformed instanceof EntityPlayer) {
            ((EntityPlayer) transformed).eyeHeight = model.getEyeHeight();
        }
        if (flyingForm && transformed instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) transformed;
            player.capabilities.allowFlying = true;
            player.capabilities.isFlying = true;
            player.sendPlayerAbilities();
        }

        long expires = subject.world.getTotalWorldTime() + Solver.asTicks(seconds);
        data.setLong(TRANSFORM_UNTIL, expires);
        data.setBoolean(TRANSFORM_FLYING, flyingForm);
        data.setTag(TRANSFORM_STATE, state);
        PacketMagic.net.sendToDimension(new PacketTransform(subject.getEntityId(), entry.getRegistryName().toString(),
                        Solver.asTicks(seconds), state.getFloat("Width"), state.getFloat("Height"),
                        state.hasKey("EyeHeight") ? state.getFloat("EyeHeight") : -1.0F),
                subject.dimension);
    }

    /** Resolves the active form's hurt or death sound for a transformed player. */
    public static SoundEvent getTransformedFormSound(EntityLivingBase transformed, boolean death) {
        if (transformed == null || transformed.world == null) return null;
        NBTTagCompound data = transformed.getEntityData();
        if (!data.hasKey(TRANSFORM_UNTIL)
                || data.getLong(TRANSFORM_UNTIL) <= transformed.world.getTotalWorldTime()) return null;
        NBTTagCompound state = data.getCompoundTag(TRANSFORM_STATE);
        String mobId = state.getString("MobId");
        if (mobId.isEmpty()) return null;
        EntityEntry entry = resolveEntityEntry(mobId);
        if (entry == null) return null;
        try {
            Entity sample = entry.newInstance(transformed.world);
            if (!(sample instanceof EntityLivingBase)) return null;
            String[] methodNames = death
                    ? new String[]{"getDeathSound", "func_184615_bR"}
                    : new String[]{"getHurtSound", "func_184601_bQ"};
            for (Class<?> type = sample.getClass(); type != null; type = type.getSuperclass()) {
                for (String methodName : methodNames) {
                    try {
                        java.lang.reflect.Method method = death
                                ? type.getDeclaredMethod(methodName)
                                : type.getDeclaredMethod(methodName, DamageSource.class);
                        method.setAccessible(true);
                        Object result = death ? method.invoke(sample) : method.invoke(sample, DamageSource.GENERIC);
                        if (result instanceof SoundEvent) return (SoundEvent) result;
                    } catch (NoSuchMethodException ignored) {
                        // Try the mapped name on this class, then its superclass.
                    }
                }
            }
        } catch (Exception exception) {
            WizardryTales.log.debug("Could not resolve a transformed form sound", exception);
        }
        return null;
    }

    /** Resolves a form-specific melee attack sound when the transformed player swings. */
    public static SoundEvent getTransformedFormAttackSound(EntityLivingBase transformed) {
        if (transformed == null || transformed.world == null) return null;
        NBTTagCompound data = transformed.getEntityData();
        if (!data.hasKey(TRANSFORM_UNTIL)
                || data.getLong(TRANSFORM_UNTIL) <= transformed.world.getTotalWorldTime()) return null;
        String mobId = data.getCompoundTag(TRANSFORM_STATE).getString("MobId");
        if (mobId.isEmpty()) return null;
        EntityEntry entry = resolveEntityEntry(mobId);
        if (entry == null) return null;
        try {
            Entity sample = entry.newInstance(transformed.world);
            if (!(sample instanceof EntityLivingBase)) return null;
            EntityLivingBase form = (EntityLivingBase) sample;
            for (Class<?> type = form.getClass(); type != null; type = type.getSuperclass()) {
                for (String name : new String[]{"getAttackSound", "getAttackingSound"}) {
                    try {
                        Method method = type.getDeclaredMethod(name);
                        method.setAccessible(true);
                        Object result = method.invoke(form);
                        if (result instanceof SoundEvent) return (SoundEvent) result;
                    } catch (NoSuchMethodException ignored) {
                        // Continue through the entity hierarchy before checking registered sound IDs.
                    }
                }
            }
            ResourceLocation registeredId = entry.getRegistryName();
            String path = registeredId.getResourcePath();
            String className = form.getClass().getSimpleName();
            if (className.startsWith("Entity")) className = className.substring("Entity".length());
            for (String candidate : new String[]{"entity." + path + ".attack",
                    "entity." + path.replace("_", "") + ".attack",
                    "entity." + className.toLowerCase(java.util.Locale.ROOT) + ".attack"}) {
                ResourceLocation soundId = new ResourceLocation(registeredId.getResourceDomain(), candidate);
                SoundEvent sound = SoundEvent.REGISTRY.getObject(soundId);
                if (sound != null && soundId.equals(SoundEvent.REGISTRY.getNameForObject(sound))) return sound;
            }
        } catch (Exception exception) {
            WizardryTales.log.debug("Could not resolve a transformed form attack sound", exception);
        }
        return null;
    }

    private static NBTTagList saveTransformAttribute(IAttributeInstance instance) {
        NBTTagList attributes = new NBTTagList();
        NBTTagCompound attribute = new NBTTagCompound();
        attribute.setString("Name", instance.getAttribute().getName());
        attribute.setDouble("Base", instance.getBaseValue());
        attribute.setBoolean("Added", false);
        NBTTagList modifiers = new NBTTagList();
        for (AttributeModifier modifier : instance.getModifiers()) {
            NBTTagCompound savedModifier = new NBTTagCompound();
            savedModifier.setString("Id", modifier.getID().toString());
            savedModifier.setString("Name", modifier.getName());
            savedModifier.setDouble("Amount", modifier.getAmount());
            savedModifier.setInteger("Operation", modifier.getOperation());
            savedModifier.setBoolean("Saved", modifier.isSaved());
            modifiers.appendTag(savedModifier);
        }
        attribute.setTag("Modifiers", modifiers);
        attributes.appendTag(attribute);
        return attributes;
    }

    private static boolean isFlyingForm(EntityLivingBase model, ResourceLocation mobId) {
        if (model.hasNoGravity()) return true;
        for (Class<?> type = model.getClass(); type != null; type = type.getSuperclass()) {
            if ("EntityFlying".equals(type.getSimpleName())) return true;
        }
        if (mobId == null) return false;
        String path = mobId.getResourcePath().toLowerCase(java.util.Locale.ROOT);
        return "bat".equals(path) || "wither".equals(path) || "ghast".equals(path)
                || "blaze".equals(path) || "vex".equals(path) || path.contains("dragon");
    }

    private static EntityEntry resolveEntityEntry(String name) {
        ResourceLocation id;
        try {
            id = name.indexOf(':') >= 0 ? new ResourceLocation(name) : new ResourceLocation("minecraft", name.toLowerCase());
        } catch (RuntimeException exception) {
            return null;
        }
        EntityEntry entry = ForgeRegistries.ENTITIES.getValue(id);
        if (entry != null || name.indexOf(':') >= 0) return entry;
        for (ResourceLocation candidate : ForgeRegistries.ENTITIES.getKeys()) {
            if (candidate.getResourcePath().equalsIgnoreCase(name)) {
                return ForgeRegistries.ENTITIES.getValue(candidate);
            }
        }
        return null;
    }

    private static boolean locate(EntityLivingBase caster, SpellParams spell) {
        if (!(caster instanceof EntityPlayer) || spell.keys == null) return false;
        String type = spell.keys.get("next");
        String query = spell.keys.get("next2");
        if (type == null) type = "";
        if (query == null) query = "";

        // Preserve the shorthand `locate <player name>` while recognizing the
        // explicit player, mob, and biome forms.
        if (!"player".equalsIgnoreCase(type) && !"mob".equalsIgnoreCase(type)
                && !"biome".equalsIgnoreCase(type)) {
            query = type;
            type = "player";
        }
        int range = Math.max(1, Math.min(512, Math.round(spell.range.num())));
        int duration = Math.max(1, Math.min(3600, Math.round(spell.duration.num())));
        int power = Math.max(1, Math.min(100, Math.round(spell.potency.num())));

        if (spell.focal instanceof EntityCircleAreaOnceCast
                && ("player".equalsIgnoreCase(type) || "mob".equalsIgnoreCase(type))) {
            Entity found = spell.target;
            if ("player".equalsIgnoreCase(type) && found instanceof EntityPlayer
                    && found != caster && (query.isEmpty() || found.getName().equalsIgnoreCase(query))) {
                if (found.getDistanceSq(caster) <= (double) range * range && pay(spell, 10)) {
                    return astramusfate.wizardry_tales.chanting.LocateManager.track(caster, found,
                            found.getName(), range, duration, power);
                }
            } else if ("mob".equalsIgnoreCase(type) && found instanceof EntityLivingBase
                    && !(found instanceof EntityPlayer) && matchesMob(found, query)) {
                if (found.getDistanceSq(caster) <= (double) range * range && pay(spell, 5)) {
                    return astramusfate.wizardry_tales.chanting.LocateManager.track(caster, found,
                            found.getName(), range, duration, power);
                }
            }
            return false;
        }

        if (type.equalsIgnoreCase("player")) {
            if (query.isEmpty()) {
                caster.sendMessage(new net.minecraft.util.text.TextComponentString(
                        "Use 'locate player <name>' or pair 'locate player' with shape area."));
                return false;
            }
            if (caster.world.getMinecraftServer() == null) return false;
            EntityPlayer found = caster.world.getMinecraftServer().getPlayerList().getPlayerByUsername(query);
            if (found == null || found.dimension != caster.dimension
                    || found.getDistanceSq(caster) > (double) range * range) {
                caster.sendMessage(new net.minecraft.util.text.TextComponentString(
                        "No player named " + query + " is within Locate range in this dimension."));
                return false;
            }
            return pay(spell, 25) && astramusfate.wizardry_tales.chanting.LocateManager.track(
                    caster, found, found.getName(), range, duration, power);
        } else if (type.equalsIgnoreCase("mob")) {
            if (query.isEmpty()) {
                caster.sendMessage(new net.minecraft.util.text.TextComponentString(
                        "Use 'locate mob <name>' or pair 'locate mob' with shape area."));
                return false;
            }
            Entity nearest = null;
            double nearestDistance = Double.MAX_VALUE;
            AxisAlignedBB box = caster.getEntityBoundingBox().grow(range);
            for (Entity entity : caster.world.getEntitiesWithinAABB(Entity.class, box)) {
                if (!(entity instanceof EntityLivingBase) || entity instanceof EntityPlayer) continue;
                if (!matchesMob(entity, query)) continue;
                double distance = entity.getDistanceSq(caster);
                if (distance < nearestDistance) { nearest = entity; nearestDistance = distance; }
            }
            if (nearest == null) caster.sendMessage(new net.minecraft.util.text.TextComponentString("No nearby mob named " + query + " was found."));
            else return pay(spell, 15) && astramusfate.wizardry_tales.chanting.LocateManager.track(
                    caster, nearest, nearest.getName(), range, duration, power);
            return false;
        } else if (type.equalsIgnoreCase("biome")) {
            if (query.isEmpty()) {
                caster.sendMessage(new net.minecraft.util.text.TextComponentString("Specify a biome name to locate."));
                return false;
            }
            List<net.minecraft.world.biome.Biome> matches = new ArrayList<>();
            for (ResourceLocation key : net.minecraft.world.biome.Biome.REGISTRY.getKeys()) {
                net.minecraft.world.biome.Biome biome = net.minecraft.world.biome.Biome.REGISTRY.getObject(key);
                if (biome != null && (key.getResourcePath().equalsIgnoreCase(query)
                        || biome.getBiomeName().equalsIgnoreCase(query.replace('_', ' ')))) matches.add(biome);
            }
            BlockPos origin = caster.getPosition();
            BlockPos found = matches.isEmpty() ? null : caster.world.getBiomeProvider().findBiomePosition(
                    origin.getX(), origin.getZ(), range, matches, caster.world.rand);
            if (found == null) caster.sendMessage(new net.minecraft.util.text.TextComponentString("Could not find biome " + query + " nearby."));
            else {
                return pay(spell, 20) && astramusfate.wizardry_tales.chanting.LocateManager.trackPosition(
                        caster, found, "biome " + query, range, duration, power);
            }
            return false;
        }
        return false;
    }

    private static boolean matchesMob(Entity entity, String query) {
        if (query == null || query.isEmpty()) return true;
        ResourceLocation key = EntityList.getKey(entity);
        String registry = key == null ? "" : key.getResourcePath();
        String simple = entity.getClass().getSimpleName().replace("Entity", "");
        return registry.equalsIgnoreCase(query) || simple.equalsIgnoreCase(query)
                || entity.getName().equalsIgnoreCase(query);
    }

}
