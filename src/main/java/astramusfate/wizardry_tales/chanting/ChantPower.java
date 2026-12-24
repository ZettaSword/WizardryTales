package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.data.ChantWorker;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.events.PotionParticleControl;
import astramusfate.wizardry_tales.events.ChantBlockBreakManager;
import astramusfate.wizardry_tales.data.chanting.SpellParams;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketMute;
import astramusfate.wizardry_tales.api.wizardry.TalesArtemis;
import com.artemis.artemislib.compatibilities.sizeCap.ISizeCap;
import com.artemis.artemislib.compatibilities.sizeCap.SizeCapPro;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.block.BlockStatue;
import electroblob.wizardry.registry.WizardryBlocks;
import electroblob.wizardry.registry.WizardryPotions;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemTool;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemFlintAndSteel;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.common.IShearable;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * Standalone actions available to chanting shapes.
 */
public final class ChantPower {
    public static final List<String> POWERS = Collections.unmodifiableList(Arrays.asList(
            "explode", "thunder", "freeze", "break", "repair", "rust", "knockback", "mute", "shrink", "growth", "vaporize", "disguise", "blend", "enchant",
            "harvest", "grow", "light", "illuminate", "reflect", "extinguish", "shield", "barricade", "fortify", "spill", "color",
            "restore", "resurrect", "ressurect", "revive", "disarm", "transform", "locate", "stash", "sense",
            "telepathy", "telekinesis", "stasis", "tool", "portal", "fly", "sleep"));
    public static final String SILENCE_UNTIL = "wizardry_tales_silence_until";
    public static final String SILENCE_WAS_SILENT = "wizardry_tales_silence_was_silent";
    public static final String SIZE_UNTIL = "wizardry_tales_size_until";
    public static final String GROWTH_UNTIL = "wizardry_tales_growth_until";
    public static final String GROWTH_RANGE_BONUS = "wizardry_tales_growth_range_bonus";
    private static final String TEMP_ENCHANT = "wizardry_tales_temporary_enchant";
    private static final String SIZE_CAP_TRANS = "wizardry_tales_size_cap_trans";
    private static final String SIZE_BASE_WIDTH = "wizardry_tales_size_base_width";
    private static final String SIZE_BASE_HEIGHT = "wizardry_tales_size_base_height";
    private static final String SIZE_BASE_EYE_HEIGHT = "wizardry_tales_size_base_eye_height";
    private static final String GROWTH_JUMP_APPLIED = "wizardry_tales_growth_jump_applied";
    private static final String GROWTH_JUMP_AMPLIFIER = "wizardry_tales_growth_jump_amplifier";
    private static final UUID HEIGHT_MODIFIER = UUID.fromString("d5f08d22-e03c-4f5a-aee3-b3f777b7db4c");
    private static final UUID WIDTH_MODIFIER = UUID.fromString("f04270e4-d34a-4fc6-837e-57b6678c65af");
    private static final UUID GROWTH_REACH_MODIFIER = UUID.fromString("9de0c1ae-9b25-4b79-a21c-ea7a1694a4b8");
    private static final Pattern DISGUISE_CHANT = Pattern.compile("(?i)\\bdisguise\\s+as\\s+([A-Za-z0-9_]{1,16})");

    private ChantPower() {
    }

    public static void apply(String word, EntityLivingBase caster, SpellParams spell) {
        if (word != null) {
            word = word.toLowerCase(Locale.ROOT);
            if ("ressurect".equals(word) || "revive".equals(word)) word = "resurrect";
            if ("colour".equals(word)) word = "color";
        }
        if (!POWERS.contains(word)) return;
        if (ChantingCodex.isPowerDisabled(word)) return;
        Element circleElement = elementFor(word);
        if (spell.world.isRemote) {
            spell.element = circleElement;
            return;
        }
        // Portals are placed from their own aim/shape context. They are not
        // ordinary block effects, so coordinate-free and open-air casts must
        // still run when no block list or explicit block shape exists.
        if ("portal".equals(word)) {
            if (!spell.processingTargetedBlocks) {
                spell.actionSucceeded |= ChantPortalManager.createPair(caster, spell,
                        () -> useMana(spell, Math.max(10.0D, spell.potency.num() * 10.0D), true));
            }
            spell.element = circleElement;
            return;
        }
        if ("fly".equals(word)) {
            String shape = spell.shape == null ? "me" : spell.shape.val();
            EntityPlayer recipient = "me".equalsIgnoreCase(shape) && caster instanceof EntityPlayer
                    ? (EntityPlayer) caster
                    : (("entity".equalsIgnoreCase(shape) || "area".equalsIgnoreCase(shape))
                        && spell.target instanceof EntityPlayer ? (EntityPlayer) spell.target : null);
            if (recipient != null && recipient instanceof EntityPlayerMP
                    && FlyManager.canStart((EntityPlayerMP) recipient)
                    && useMana(spell, Math.max(0.0D, Tales.chanting.flyActivationManaCost), true)) {
                float power = Math.max(1.0F, spell.potency.num());
                int durationTicks = Math.max(1, Math.min(
                        Math.max(1, Tales.chanting.flyMaximumDurationSeconds),
                        Math.max(1, (int) spell.duration.num()))) * 20;
                int color = caster instanceof EntityPlayer
                        ? FlyManager.getChantColor((EntityPlayer) caster) : ChantTheme.GOLD;
                spell.actionSucceeded |= FlyManager.start((EntityPlayerMP) recipient, durationTicks,
                        power, color, spell.secondVoice, spell.hasEffects);
            }
            spell.element = circleElement;
            return;
        }
        if ("blend".equals(word)) {
            String next = spell.keys == null ? "" : spell.keys.get("next");
            if ("in".equalsIgnoreCase(next) && !spell.processingTargetedBlocks
                    && caster instanceof EntityPlayerMP) {
                int durationTicks = Math.max(1, Math.min(3600,
                        Math.max(1, (int) Math.round(spell.duration.num())))) * 20;
                spell.actionSucceeded |= BlendInManager.apply((EntityPlayerMP) caster, durationTicks,
                        () -> useMana(spell, 10.0D, true));
            }
            spell.element = circleElement;
            return;
        }
        if (spell.targetedBlocks != null && !spell.targetedBlocks.isEmpty()) {
            // Queue Restore once for the selected area instead of once per block.
            if ("restore".equals(word) || "resurrect".equals(word) || "sense".equals(word)) {
                ChantAdvancedPower.apply(word, caster, spell);
                spell.element = circleElement;
                return;
            }
            if ("break".equals(word) && spell.targetedBlocks.size() > 1) {
                List<BlockPos> blocks = spell.targetedBlocks;
                BlockPos originalPos = spell.pos == null ? null : new BlockPos(spell.pos);
                RayTraceResult originalRay = spell.ray;
                int originalTargeting = spell.castingTargeting;
                boolean wasProcessingBlocks = spell.processingTargetedBlocks;
                boolean wasManaPaid = spell.targetedBlocksPaid;
                float breakPower = Math.max(1.0F, spell.potency.num());
                spell.targetedBlocks = null;
                spell.castingTargeting = astramusfate.wizardry_tales.data.Lexicon.TARGET_BLOCKS;
                spell.processingTargetedBlocks = true;
                spell.targetedBlocksPaid = false;
                try {
                    List<ChantBlockBreakManager.PendingBlock> targets =
                            ChantBlockBreakManager.collect(spell.world, blocks, breakPower);
                    if (!targets.isEmpty() && useMana(spell, breakPower, true)) {
                        ChantBlockBreakManager.enqueue(spell.world, targets);
                    }
                } finally {
                    spell.targetedBlocks = blocks;
                    spell.pos = originalPos == null ? null
                            : new Vec3d(originalPos.getX(), originalPos.getY(), originalPos.getZ());
                    spell.ray = originalRay;
                    spell.castingTargeting = originalTargeting;
                    spell.processingTargetedBlocks = wasProcessingBlocks;
                    spell.targetedBlocksPaid = wasManaPaid;
                    spell.element = circleElement;
                }
                return;
            }
            List<BlockPos> blocks = spell.targetedBlocks;
            BlockPos originalPos = spell.pos == null ? null : new BlockPos(spell.pos);
            RayTraceResult originalRay = spell.ray;
            Element originalElement = spell.element;
            int originalTargeting = spell.castingTargeting;
            boolean wasProcessingBlocks = spell.processingTargetedBlocks;
            boolean wasManaPaid = spell.targetedBlocksPaid;
            int frostTargets = 0;
            int frostTargetLimit = Math.max(1, Math.min(32768, Tales.chanting.frostMaximumBlocksPerCast));
            spell.targetedBlocks = null;
            spell.castingTargeting = astramusfate.wizardry_tales.data.Lexicon.TARGET_BLOCKS;
            spell.processingTargetedBlocks = true;
            spell.targetedBlocksPaid = false;
            try {
                for (BlockPos block : blocks) {
                    if ("freeze".equals(word)) {
                        if (!FrostCoatingManager.isEligibleFreezeTarget(spell.world, block, caster)) continue;
                        if (frostTargets >= frostTargetLimit) break;
                        frostTargets++;
                    }
                    // Use the pre-power element for each operation, then set
                    // the requested circle element after the area has run.
                    spell.element = originalElement;
                    spell.pos = new Vec3d(block.getX() + 0.5, block.getY() + 1.5, block.getZ() + 0.5);
                    spell.ray = new RayTraceResult(RayTraceResult.Type.BLOCK,
                            new Vec3d(block.getX() + 0.5, block.getY() + 0.5, block.getZ() + 0.5),
                            EnumFacing.UP, block);
                    apply(word, caster, spell);
                }
            } finally {
                spell.targetedBlocks = blocks;
                spell.pos = originalPos == null ? null : new Vec3d(originalPos.getX(), originalPos.getY(), originalPos.getZ());
                spell.ray = originalRay;
                spell.castingTargeting = originalTargeting;
                spell.processingTargetedBlocks = wasProcessingBlocks;
                spell.targetedBlocksPaid = wasManaPaid;
            }
            spell.element = circleElement;
            return;
        }
        World world = spell.world;
        if (ChantAdvancedPower.handles(word)) {
            ChantAdvancedPower.apply(word, caster, spell);
            spell.element = elementFor(word);
            return;
        }
        Entity target = spell.target;
        if (target == null && ("rust".equals(word) || "mute".equals(word))) {
            target = caster;
        }
        BlockPos pos = spell.ray != null && spell.ray.typeOfHit == RayTraceResult.Type.BLOCK
                ? spell.ray.getBlockPos() : new BlockPos(spell.pos);
        double x = spell.castingTargeting == 2 && target != null ? target.posX : pos.getX() + 0.5;
        double y = spell.castingTargeting == 2 && target != null ? target.posY : pos.getY() + 0.5;
        double z = spell.castingTargeting == 2 && target != null ? target.posZ : pos.getZ() + 0.5;
        float power = Math.max(1, spell.potency.num());
        int duration = Math.max(1, (int) spell.duration.num() * 20);
        boolean secondVoiceEnhancements = ChantTheme.useSecondVoiceEnhancements(caster, spell);
        if (secondVoiceEnhancements && "explode".equals(word)) power = Math.max(5.0F, power);
        if (secondVoiceEnhancements && ("shrink".equals(word) || "growth".equals(word))
                && !spell.wasParameterSpecified("power")) power = 10.0F;
        boolean success = false;
        switch (word) {
            case "explode":
                if (useMana(spell, power * power, true)) {
                    world.newExplosion(caster, x, y, z, Math.min(power, 16), spell.element == Element.FIRE, true);
                    success = true;
                }
                break;
            case "thunder":
                if (useMana(spell, power * power, true)) {
                    EntityLightningBolt lightning = new EntityLightningBolt(world, x, y, z, false);
                    if (secondVoiceEnhancements && caster != null) {
                        lightning.getEntityData().setBoolean(SecondVoiceWorldRules.THEMED_THUNDER, true);
                        lightning.getEntityData().setUniqueId(SecondVoiceWorldRules.THUNDER_CASTER,
                                caster.getUniqueID());
                    }
                    world.addWeatherEffect(lightning);
                    success = true;
                }
                break;
            case "freeze":
                if (spell.castingTargeting == 1) {
                    Material material = world.getBlockState(pos).getMaterial();
                    if (material == Material.WATER || material == Material.LAVA) {
                        if (useMana(spell, power, true)) {
                            BlockPos frozenPos = null;
                            if (material == Material.WATER) {
                            success = world.setBlockState(pos, Blocks.ICE.getDefaultState(), 3);
                            if (success) frozenPos = pos;
                            } else {
                            success = world.setBlockState(pos, Blocks.OBSIDIAN.getDefaultState(), 3);
                            if (success) frozenPos = pos;
                            }
                            if (success && secondVoiceEnhancements && frozenPos != null) {
                                SecondVoiceWorldRules.markFrozenBlock(world, frozenPos);
                            }
                        }
                    } else if (FrostCoatingManager.isEligibleFreezeTarget(world, pos, caster)
                            && useMana(spell, power, true)) {
                        float coatingPotency = FrostCoatingManager.resolvePotency(spell, caster);
                        int coatingDuration = FrostCoatingManager.resolveDurationTicks(spell);
                        success = (spell.sustainedPulse
                                ? FrostCoatingManager.applyBeam(world, pos, coatingPotency, coatingDuration,
                                        spell.hasEffects)
                                : FrostCoatingManager.apply(world, pos, coatingPotency, coatingDuration,
                                        spell.hasEffects)) != null;
                        if (success) {
                            spell.element = Element.ICE;
                        }
                    }
                } else if (spell.castingTargeting == 2 && target instanceof EntityLiving
                        && useMana(spell, power, true)) {
                    int frostDuration = FrostCoatingManager.resolveDurationTicks(spell);
                    float frostPotency = FrostCoatingManager.resolvePotency(spell, caster);
                    success = FrozenEntityManager.freeze((EntityLivingBase) target, frostDuration,
                            Math.max(0, (int) frostPotency - 1));
                } else if (spell.castingTargeting == 2 && target instanceof EntityLivingBase
                        && useMana(spell, power, true)) {
                    int frostDuration = FrostCoatingManager.resolveDurationTicks(spell);
                    float frostPotency = FrostCoatingManager.resolvePotency(spell, caster);
                    success = FrozenEntityManager.freeze((EntityLivingBase) target, frostDuration,
                            Math.max(0, (int) frostPotency - 1));
                }
                break;
            case "break": {
                Block breakTarget = world.getBlockState(pos).getBlock();
                boolean protectedBlock = breakTarget == Blocks.BEDROCK || breakTarget == Blocks.COMMAND_BLOCK
                        || breakTarget == Blocks.REPEATING_COMMAND_BLOCK || breakTarget == Blocks.CHAIN_COMMAND_BLOCK;
                boolean canBreakObsidian = breakTarget != Blocks.OBSIDIAN || power >= 3.0F;
                if (spell.castingTargeting != 2 && !protectedBlock && canBreakObsidian
                        && !world.isAirBlock(pos) && useMana(spell, power, true)) {
                    success = world.destroyBlock(pos, true);
                }
                break;
            }
            case "tool":
                applyTool(caster, spell, pos, target, power);
                break;
            case "repair":
                EntityLivingBase repairTarget = target instanceof EntityLivingBase
                        ? (EntityLivingBase) target : caster;
                ItemStack heldForRepair = repairTarget instanceof EntityPlayer
                        ? ((EntityPlayer) repairTarget).getHeldItemMainhand() : ItemStack.EMPTY;
                List<ItemStack> armorForRepair = new ArrayList<>();
                boolean hasDamagedEquipment = !heldForRepair.isEmpty() && heldForRepair.isItemDamaged();
                if (secondVoiceEnhancements && repairTarget instanceof EntityPlayer) {
                    EntityPlayer playerToRepair = (EntityPlayer) repairTarget;
                    armorForRepair.addAll(playerToRepair.inventory.mainInventory);
                    armorForRepair.addAll(playerToRepair.inventory.armorInventory);
                    armorForRepair.addAll(playerToRepair.inventory.offHandInventory);
                    for (ItemStack stack : armorForRepair) {
                        hasDamagedEquipment |= !stack.isEmpty() && stack.isItemDamaged();
                    }
                } else if (repairTarget != null) {
                    for (ItemStack armor : repairTarget.getArmorInventoryList()) {
                        armorForRepair.add(armor);
                        hasDamagedEquipment |= !armor.isEmpty() && armor.isItemDamaged();
                    }
                }
                if (hasDamagedEquipment && useMana(spell, power, true)) {
                    if (!heldForRepair.isEmpty() && heldForRepair.isItemDamaged()) {
                        heldForRepair.setItemDamage(secondVoiceEnhancements ? 0
                                : Math.max(0, heldForRepair.getItemDamage() - Math.max(1, (int) power * 36)));
                    }
                    for (ItemStack armor : armorForRepair) {
                        if (!armor.isEmpty() && armor.isItemDamaged()) {
                            armor.setItemDamage(secondVoiceEnhancements ? 0
                                    : Math.max(0, armor.getItemDamage() - Math.max(1, (int) power * 36)));
                        }
                    }
                    success = true;
                }
                break;
            case "rust": {
                EntityLivingBase rustTarget = target instanceof EntityLivingBase
                        ? (EntityLivingBase) target : caster;
                int damage = Math.max(1, (int) power * 36);
                boolean hasEquipment = rustTarget != null && (hasDamageable(rustTarget.getHeldItemMainhand())
                        || hasDamageable(rustTarget.getHeldItemOffhand()));
                if (rustTarget != null) {
                    for (ItemStack armor : rustTarget.getArmorInventoryList()) hasEquipment |= hasDamageable(armor);
                }
                if (!hasEquipment && caster != null && rustTarget != caster) {
                    rustTarget = caster;
                    hasEquipment = hasDamageable(caster.getHeldItemMainhand());
                }
                if (hasEquipment && useMana(spell, power, true)) {
                    damageLivingEquipment(rustTarget, damage);
                    success = true;
                }
                break;
            }
            case "knockback":
                Entity knockbackEntity = isMeShape(spell) ? caster
                        : target instanceof EntityLivingBase || target instanceof EntityBoat ? target : null;
                if (knockbackEntity != null && useMana(spell, power, true)) {
                    if (knockbackEntity == caster) {
                        Vec3d look = caster.getLookVec();
                        Vec3d away = new Vec3d(-look.x, 0.0D, -look.z);
                        if (away.lengthSquared() < 1.0E-4D) {
                            away = new Vec3d(-Math.sin(Math.toRadians(caster.rotationYaw)), 0.0D,
                                    Math.cos(Math.toRadians(caster.rotationYaw)));
                        } else {
                            away = away.normalize();
                        }
                        knockbackEntity.addVelocity(away.x * power, Math.max(0.25D, power * 0.15D), away.z * power);
                    } else {
                        Entity origin = spell.focal == null ? caster : spell.focal;
                        Vec3d difference = origin == null ? new Vec3d(0.0D, 0.0D, 0.0D)
                                : knockbackEntity.getPositionVector().subtract(origin.getPositionVector());
                        Vec3d away = knockbackEntity instanceof EntityBoat
                                ? new Vec3d(difference.x, 0.0D, difference.z) : difference;
                        if (away.lengthSquared() < 1.0E-4D && caster != null) {
                            Vec3d look = caster.getLookVec();
                            away = new Vec3d(-look.x, 0.0D, -look.z);
                        }
                        away = away.normalize();
                        knockbackEntity.addVelocity(away.x * power,
                                Math.max(0.25D, away.y * power + 0.2D), away.z * power);
                    }
                    knockbackEntity.velocityChanged = true;
                    success = true;
                }
                break;
            case "mute":
                if (target instanceof EntityLivingBase && useMana(spell, power, true)) {
                    EntityLivingBase muted = (EntityLivingBase) target;
                    NBTTagCompound data = muted.getEntityData();
                    long now = world.getTotalWorldTime();
                    long until = now + duration;
                    if (!data.hasKey(SILENCE_UNTIL) || data.getLong(SILENCE_UNTIL) <= now) {
                        data.setBoolean(SILENCE_WAS_SILENT, muted.isSilent());
                    }
                    data.setLong(SILENCE_UNTIL, Math.max(until,
                            data.hasKey(SILENCE_UNTIL) ? data.getLong(SILENCE_UNTIL) : until));
                    muted.setSilent(true);
                    PacketMagic.net.sendToDimension(new PacketMute(muted.getEntityId(),
                            world.provider.getDimension(), duration, ChantTheme.isSecondVoiceCastActive(caster)),
                            world.provider.getDimension());
                    success = true;
                }
                break;
            case "shrink":
                if (target instanceof EntityLivingBase && useMana(spell, power, true))
                    success = changeSize((EntityLivingBase) target, spell, false, power);
                break;
            case "growth":
                if (target instanceof EntityLivingBase && useMana(spell, power, true))
                    success = changeSize((EntityLivingBase) target, spell, true, power);
                break;
            case "vaporize":
                if (spell.castingTargeting == 1 && useMana(spell, power, true)) {
                    IBlockState hitState = world.getBlockState(pos);
                    if (hitState.getBlock() == Blocks.SPONGE
                            && hitState.getValue(net.minecraft.block.BlockSponge.WET)) {
                        success = world.setBlockState(pos, Blocks.SPONGE.getDefaultState()
                                .withProperty(net.minecraft.block.BlockSponge.WET, false), 3);
                    } else if (hitState.getMaterial().isLiquid()) {
                        success = vaporizeConnectedLiquid(world, pos, Math.max(1, (int) power));
                    }
                }
                break;
            case "spill": {
                if (spell.castingTargeting == 2) break;
                Block fluidBlock = resolveFluidBlock(getSpillFluidName(spell));
                if (fluidBlock == null) {
                    if (!spell.processingTargetedBlocks && caster != null) {
                        caster.sendMessage(new TextComponentString("Unknown fluid. Use a registered fluid name or registry id."));
                    }
                    break;
                }
                if (!useMana(spell, power, true)) break;
                BlockPos spillPos = spell.pos == null ? pos : new BlockPos(spell.pos);
                IBlockState existing = world.getBlockState(spillPos);
                if (existing.getMaterial().isLiquid() || existing.getMaterial().isReplaceable()
                        || existing.getBlock().isReplaceable(world, spillPos)) {
                    success = world.setBlockState(spillPos, fluidBlock.getDefaultState(), 3);
                }
                break;
            }
            case "color": {
                EnumDyeColor dye = getDyeColor(spell.keys == null ? null : spell.keys.get("next"));
                if (dye == null && spell.keys != null) {
                    String shade = spell.keys.get("next");
                    String base = spell.keys.get("next2");
                    if (shade != null && base != null
                            && ("light".equalsIgnoreCase(shade) || "dark".equalsIgnoreCase(shade))) {
                        dye = getDyeColor(shade + "_" + base);
                    }
                }
                if (dye == null) break;
                if (!useMana(spell, power, true)) break;
                if (spell.castingTargeting == 2 && target instanceof EntitySheep) {
                    ((EntitySheep) target).setFleeceColor(dye);
                    success = true;
                } else if (spell.castingTargeting != 2) {
                    IBlockState colored = recolorBlock(world.getBlockState(pos), dye);
                    if (colored != null) success = world.setBlockState(pos, colored, 3);
                }
                break;
            }
            case "disguise":
                if (caster instanceof EntityPlayerMP) {
                    String disguiseName = getDisguiseName(spell);
                    if (disguiseName != null && useMana(spell, 10, true)) {
                        success = DisguiseManager.disguise((EntityPlayerMP) caster, disguiseName);
                        if (!success) caster.sendMessage(new TextComponentString(
                                "Could not apply the disguise name '" + disguiseName + "'."));
                    }
                }
                break;
            case "enchant":
                if (caster instanceof EntityPlayer) {
                    success = applyTemporaryEnchant((EntityPlayer) caster, spell);
                }
                break;
            default:
                break;
        }
        spell.actionSucceeded |= success;
        spell.element = circleElement;
    }

    public static Element elementFor(String power) {
        switch (power) {
            case "explode":
            case "vaporize":
                return Element.FIRE;
            case "thunder":
                return Element.LIGHTNING;
            case "break":
            case "rust":
                return Element.EARTH;
            case "freeze":
                return Element.ICE;
            case "repair":
            case "knockback":
            case "shrink":
            case "growth":
            case "light":
            case "illuminate":
            case "reflect":
            case "extinguish":
            case "shield":
            case "barricade":
            case "spill":
            case "color":
            case "sense":
                return Element.SORCERY;
            case "fortify":
            case "restore":
                return Element.EARTH;
            case "disarm":
            case "transform":
                return Element.SORCERY;
            case "harvest":
            case "grow":
                return Element.EARTH;
            case "locate":
                return Element.NECROMANCY;
            case "resurrect":
                return Element.NECROMANCY;
            case "mute":
            case "disguise":
            case "blend":
            default:
                return Element.SORCERY;
        }
    }

    private static boolean isMeShape(SpellParams spell) {
        return spell.shape != null && "me".equalsIgnoreCase(spell.shape.val());
    }

    /** Performs vanilla item use with a temporary virtual tool; player inventory is never edited. */
    private static void applyTool(EntityLivingBase caster, SpellParams spell, BlockPos pos,
                                  Entity target, float potency) {
        if (!(caster instanceof EntityPlayerMP) || spell == null || spell.world.isRemote) return;
        EntityPlayerMP player = (EntityPlayerMP) caster;
        Item tool = resolveTool(spell);
        if (tool == null) {
            player.sendMessage(new TextComponentString("Unknown tool. Try hoe, shears, axe, pickaxe, shovel, or sword."));
            return;
        }

        boolean entityTarget = spell.castingTargeting == astramusfate.wizardry_tales.data.Lexicon.TARGET_ENTITIES;
        if (entityTarget) {
            if (!(target instanceof EntityLivingBase) || target == caster) return;
            if (!useMana(spell, Math.max(1.0D, potency * potency), true)) return;
            ItemStack virtualTool = new ItemStack(tool);
            ItemStack original = player.getHeldItemMainhand();
            player.setHeldItem(EnumHand.MAIN_HAND, virtualTool);
            boolean used = false;
            try {
                used = tool.itemInteractionForEntity(virtualTool, player, (EntityLivingBase) target, EnumHand.MAIN_HAND);
                if (!used && !(tool instanceof ItemShears)) {
                    player.attackTargetEntityWithCurrentItem(target);
                    used = true;
                }
                if (used) player.swingArm(EnumHand.MAIN_HAND);
            } finally {
                player.setHeldItem(EnumHand.MAIN_HAND, original);
            }
            return;
        }

        if (spell.castingTargeting != astramusfate.wizardry_tales.data.Lexicon.TARGET_BLOCKS) return;
        if (tool instanceof ItemShears) {
            ItemStack shearTool = new ItemStack(tool);
            IBlockState initialState = pos != null && spell.world.isBlockLoaded(pos)
                    ? spell.world.getBlockState(pos) : Blocks.AIR.getDefaultState();
            if (initialState.getBlock() == Blocks.AIR
                    || !canShearBlock((ItemShears) tool, shearTool, spell, pos, initialState)) {
                RayTraceResult shearHit = traceShearableBlock(spell, shearTool);
                if (shearHit == null || shearHit.getBlockPos() == null) return;
                pos = shearHit.getBlockPos();
                spell.ray = shearHit;
            }
        }
        if (pos == null || !spell.world.isBlockLoaded(pos) || !spell.world.isBlockModifiable(player, pos)
                || !player.canPlayerEdit(pos, spell.ray == null || spell.ray.sideHit == null
                ? EnumFacing.UP : spell.ray.sideHit, new ItemStack(tool))) return;
        if (spell.world.isAirBlock(pos)) return;
        IBlockState blockState = spell.world.getBlockState(pos);
        ItemStack virtualTool = new ItemStack(tool);
        if (tool instanceof ItemShears && !canShearBlock((ItemShears) tool, virtualTool, spell, pos, blockState)) return;
        if (!useMana(spell, Math.max(1.0D, potency * potency), true)) return;

        ItemStack original = player.getHeldItemMainhand();
        TileEntity blockTile = spell.world.getTileEntity(pos);
        boolean creativeHarvest = false;
        List<ItemStack> creativeShearDrops = null;
        if (player.isCreative() && tool instanceof ItemShears && blockState.getBlock() instanceof IShearable) {
            IShearable shearable = (IShearable) blockState.getBlock();
            if (shearable.isShearable(virtualTool, spell.world, pos)) {
                creativeShearDrops = shearable.onSheared(virtualTool, spell.world, pos, 0);
            }
        }
        player.setHeldItem(EnumHand.MAIN_HAND, virtualTool);
        boolean succeeded = false;
        try {
            creativeHarvest = player.isCreative()
                    && blockState.getBlock().canHarvestBlock(spell.world, pos, player);
            EnumFacing face = spell.ray == null || spell.ray.sideHit == null
                    ? EnumFacing.UP : spell.ray.sideHit;
            if (tool instanceof ItemHoe || tool instanceof ItemSpade || tool instanceof ItemFlintAndSteel) {
                float hitX = spell.ray == null || spell.ray.hitVec == null ? 0.5F
                        : (float) (spell.ray.hitVec.x - pos.getX());
                float hitY = spell.ray == null || spell.ray.hitVec == null ? 0.5F
                        : (float) (spell.ray.hitVec.y - pos.getY());
                float hitZ = spell.ray == null || spell.ray.hitVec == null ? 0.5F
                        : (float) (spell.ray.hitVec.z - pos.getZ());
                EnumActionResult result = tool.onItemUse(player, spell.world, pos,
                        EnumHand.MAIN_HAND, face, hitX, hitY, hitZ);
                succeeded = result == EnumActionResult.SUCCESS;
            }
            if (!succeeded && (tool instanceof ItemTool || tool instanceof ItemShears)
                    && !(tool instanceof ItemHoe)) {
                succeeded = player.interactionManager.tryHarvestBlock(pos);
            }
            // Shears' vanilla onBlockStartBreak hook removes shearable blocks and
            // returns false from tryHarvestBlock to stop the ordinary block harvest.
            if (!succeeded && !spell.world.isRemote && spell.world.isAirBlock(pos)) succeeded = true;
            // Minecraft intentionally skips harvestBlock drops in Creative. Tool
            // chants still perform a harvesting action, so preserve the tool's
            // normal loot result after the server confirms the block was removed.
            if (succeeded && player.isCreative() && spell.world.isAirBlock(pos)) {
                if (tool instanceof ItemPickaxe && creativeHarvest) {
                    blockState.getBlock().harvestBlock(spell.world, player, pos, blockState, blockTile,
                            virtualTool.copy());
                } else if (tool instanceof ItemShears && creativeShearDrops != null) {
                    for (ItemStack drop : creativeShearDrops) {
                        if (drop != null && !drop.isEmpty()) Block.spawnAsEntity(spell.world, pos, drop);
                    }
                }
            }
            if (succeeded) player.swingArm(EnumHand.MAIN_HAND);
        } finally {
            player.setHeldItem(EnumHand.MAIN_HAND, original);
        }
    }

    private static boolean canShearBlock(ItemShears shears, ItemStack stack, SpellParams spell,
                                         BlockPos pos, IBlockState state) {
        Block block = state.getBlock();
        if (block instanceof IShearable) {
            return ((IShearable) block).isShearable(stack, spell.world, pos);
        }
        return shears.canHarvestBlock(state);
    }

    /** Finds the first visible shearable outline, including plants vanilla ray tracing skips. */
    private static RayTraceResult traceShearableBlock(SpellParams spell, ItemStack shearTool) {
        Entity focal = spell.focal;
        if (focal == null || spell.world == null) return null;
        double range = spell.range == null ? 5.0D : spell.range.num();
        range += growthChantRangeBonus(focal);
        if (range <= 0.0D) return null;
        Vec3d start = focal.getPositionEyes(1.0F);
        Vec3d end = start.add(focal.getLookVec().scale(range));
        // Entity.rayTrace is client-only in 1.12.2; trace the obstruction through the world
        // directly so this server-side shearing path works on dedicated servers as well.
        RayTraceResult obstruction = spell.world.rayTraceBlocks(start, end, false, false, false);
        double obstructionDistance = obstruction != null && obstruction.typeOfHit == RayTraceResult.Type.BLOCK
                && obstruction.hitVec != null ? start.squareDistanceTo(obstruction.hitVec) : range * range;
        double closestDistance = Double.POSITIVE_INFINITY;
        RayTraceResult closest = null;
        Set<BlockPos> checked = new HashSet<>();
        int samples = Math.max(1, (int) Math.ceil(range * 20.0D));
        for (int i = 0; i <= samples; i++) {
            double distance = range * i / samples;
            Vec3d point = start.add(focal.getLookVec().scale(distance));
            BlockPos candidate = new BlockPos(point.x, point.y, point.z);
            if (!checked.add(candidate) || !spell.world.isBlockLoaded(candidate)) continue;
            IBlockState state = spell.world.getBlockState(candidate);
            if (!canShearBlock((ItemShears) shearTool.getItem(), shearTool, spell, candidate, state)) continue;
            AxisAlignedBB bounds = state.getSelectedBoundingBox(spell.world, candidate);
            if (bounds == null) continue;
            RayTraceResult intercept = bounds.calculateIntercept(start, end);
            if (intercept == null || intercept.hitVec == null) continue;
            double hitDistance = start.squareDistanceTo(intercept.hitVec);
            if (hitDistance > obstructionDistance + 1.0E-4D || hitDistance >= closestDistance) continue;
            closestDistance = hitDistance;
            closest = new RayTraceResult(RayTraceResult.Type.BLOCK, intercept.hitVec,
                    intercept.sideHit, candidate);
        }
        return closest;
    }

    private static Item resolveTool(SpellParams spell) {
        if (spell.keys == null) return null;
        String first = spell.keys.get("next");
        String second = spell.keys.get("next2");
        if (first == null || first.trim().isEmpty()) return null;
        String requested = first.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        if (("wooden".equals(requested) || "stone".equals(requested) || "iron".equals(requested)
                || "golden".equals(requested) || "gold".equals(requested) || "diamond".equals(requested))
                && second != null && !second.trim().isEmpty()) {
            requested = ("gold".equals(requested) ? "golden" : requested) + "_"
                    + second.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        }
        if ("spade".equals(requested)) requested = "iron_shovel";
        if ("axe".equals(requested)) requested = "iron_axe";
        if ("pickaxe".equals(requested)) requested = "iron_pickaxe";
        if ("shovel".equals(requested)) requested = "iron_shovel";
        if ("hoe".equals(requested)) requested = "iron_hoe";
        if ("sword".equals(requested)) requested = "iron_sword";
        if ("shear".equals(requested)) requested = "shears";
        if ("flint_and_steel".equals(requested) || "flintsteel".equals(requested)) {
            return Items.FLINT_AND_STEEL;
        }
        if (requested.indexOf(':') < 0) requested = "minecraft:" + requested;
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(requested));
        if (item == null || item == Items.AIR) return null;
        return item instanceof ItemTool || item instanceof ItemHoe || item instanceof ItemShears
                || item instanceof ItemSword || item instanceof ItemFlintAndSteel ? item : null;
    }

    private static String getSpillFluidName(SpellParams spell) {
        if (spell.keys == null) return "";
        String name = spell.keys.get("next");
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }

    private static Block resolveFluidBlock(String requestedName) {
        if (requestedName == null || requestedName.isEmpty()) return null;
        if ("water".equals(requestedName) || "minecraft:water".equals(requestedName)) return Blocks.WATER;
        if ("lava".equals(requestedName) || "minecraft:lava".equals(requestedName)) return Blocks.LAVA;

        Fluid fluid = FluidRegistry.getFluid(requestedName);
        if (fluid == null && requestedName.indexOf(':') >= 0) {
            fluid = FluidRegistry.getFluid(requestedName.substring(requestedName.indexOf(':') + 1));
        }
        return fluid == null ? null : fluid.getBlock();
    }

    private static EnumDyeColor getDyeColor(String requestedName) {
        if (requestedName == null) return null;
        String name = requestedName.toLowerCase(Locale.ROOT).replace(' ', '_');
        if ("grey".equals(name)) name = "gray";
        if ("light_gray".equals(name) || "light_grey".equals(name)) name = "silver";
        for (EnumDyeColor color : EnumDyeColor.values()) {
            if (color.getName().equalsIgnoreCase(name)) return color;
        }
        return null;
    }

    private static IBlockState recolorBlock(IBlockState state, EnumDyeColor color) {
        for (IProperty<?> property : state.getPropertyKeys()) {
            if ("color".equalsIgnoreCase(property.getName()) && property.getAllowedValues().contains(color)) {
                return withColor(state, property, color);
            }
        }
        return null;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static IBlockState withColor(IBlockState state, IProperty<?> property, EnumDyeColor color) {
        return state.withProperty((IProperty) property, color);
    }

    private static boolean useMana(SpellParams spell, double amount, boolean addProgress) {
        if (!spell.processingTargetedBlocks) return ChantWorker.useMana(spell.focal, amount, addProgress);
        if (spell.targetedBlocksPaid) return true;
        boolean paid = ChantWorker.useMana(spell.focal, amount, addProgress);
        if (paid) spell.targetedBlocksPaid = true;
        return paid;
    }

    private static boolean applyTemporaryEnchant(EntityPlayer player, SpellParams spell) {
        Enchantment enchantment = findEnchantment(getEnchantName(spell));
        if (enchantment == null) {
            player.sendMessage(new TextComponentString("Unknown enchantment. Use its name or registry id."));
            return false;
        }

        ItemStack stack = player.getHeldItemMainhand();
        if (stack.isEmpty()) stack = player.getHeldItemOffhand();
        if (stack.isEmpty()) {
            player.sendMessage(new TextComponentString("Hold an item to enchant it."));
            return false;
        }

        boolean permanent = ChantTheme.useSecondVoiceEnhancements(player, spell);
        if (permanent) restoreExpiredEnchantments(stack, Long.MAX_VALUE);

        int level = Math.max(1, Math.min(Short.MAX_VALUE, Math.round(spell.potency.num())));
        int durationSeconds = Math.max(1, (int) spell.duration.num());
        if (!useMana(spell, level * (double) level, true)) return false;

        NBTTagCompound root = stack.getTagCompound();
        if (root == null) root = new NBTTagCompound();
        NBTTagCompound state = new NBTTagCompound();
        if (!permanent) {
            state = root.hasKey(TEMP_ENCHANT, 10)
                    ? root.getCompoundTag(TEMP_ENCHANT) : new NBTTagCompound();
            if (!state.hasKey("expires")) saveOriginalEnchantments(root, state);
            state.setLong("expires", spell.world.getTotalWorldTime() + durationSeconds * 20L);
        }

        int enchantmentId = Enchantment.REGISTRY.getIDForObject(enchantment);
        if (enchantmentId < 0 || enchantmentId > Short.MAX_VALUE) return false;
        NBTTagList enchantments = root.getTagList("ench", 10);
        boolean updated = false;
        for (int i = 0; i < enchantments.tagCount(); i++) {
            NBTTagCompound entry = enchantments.getCompoundTagAt(i);
            if (entry.getShort("id") == (short) enchantmentId) {
                entry.setShort("lvl", (short) level);
                updated = true;
                break;
            }
        }
        if (!updated) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setShort("id", (short) enchantmentId);
            entry.setShort("lvl", (short) level);
            enchantments.appendTag(entry);
        }
        root.setTag("ench", enchantments);
        if (permanent) root.removeTag(TEMP_ENCHANT);
        else root.setTag(TEMP_ENCHANT, state);
        stack.setTagCompound(root);
        return true;
    }

    private static void saveOriginalEnchantments(NBTTagCompound root, NBTTagCompound state) {
        boolean hadEnchantments = root.hasKey("ench", 9);
        state.setBoolean("had_ench", hadEnchantments);
        if (hadEnchantments) state.setTag("original_ench", root.getTag("ench").copy());
    }

    private static String getEnchantName(SpellParams spell) {
        if (spell.original != null) {
            Matcher matcher = Pattern.compile("(?i)\\benchant\\s+([^,]+)").matcher(spell.original);
            if (matcher.find()) {
                String requested = trimEnchantParameters(matcher.group(1).trim());
                if (!requested.isEmpty()) return requested;
            }
        }

        if (spell.set != null) {
            StringBuilder requested = new StringBuilder();
            boolean afterEnchant = false;
            for (String token : spell.set) {
                if (!afterEnchant) {
                    afterEnchant = "enchant".equalsIgnoreCase(token);
                    continue;
                }
                String lower = token.toLowerCase(Locale.ROOT);
                if (isEnchantParameter(lower) || POWERS.contains(lower)) break;
                if (requested.length() > 0) requested.append(' ');
                requested.append(token);
            }
            if (requested.length() > 0) return requested.toString();
        }

        String next = spell.keys.get("next");
        return next == null ? "" : trimEnchantParameters(next);
    }

    private static String trimEnchantParameters(String requested) {
        return requested.replaceFirst("(?i)\\s+(power|potency|duration|range|size|delay|shape)\\b.*$", "").trim();
    }

    private static boolean isEnchantParameter(String word) {
        return "power".equals(word) || "potency".equals(word) || "duration".equals(word)
                || "range".equals(word) || "size".equals(word) || "delay".equals(word)
                || "shape".equals(word);
    }

    private static Enchantment findEnchantment(String input) {
        if (input == null || input.trim().isEmpty()) return null;
        String requested = input.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        if (requested.indexOf(':') >= 0) {
            return Enchantment.REGISTRY.getObject(new ResourceLocation(requested));
        }

        Enchantment enchantment = Enchantment.REGISTRY.getObject(new ResourceLocation("minecraft", requested));
        if (enchantment != null) return enchantment;
        for (ResourceLocation id : Enchantment.REGISTRY.getKeys()) {
            if (id.getResourcePath().equalsIgnoreCase(requested)) {
                enchantment = Enchantment.REGISTRY.getObject(id);
                if (enchantment != null && "minecraft".equalsIgnoreCase(id.getResourceDomain())) return enchantment;
                if (enchantment != null) return enchantment;
            }
        }
        return null;
    }

    public static void restoreExpiredEnchantments(EntityPlayer player) {
        if (player.world.isRemote) return;
        long now = player.world.getTotalWorldTime();
        for (ItemStack stack : player.inventory.mainInventory) restoreExpiredEnchantments(stack, now);
        for (ItemStack stack : player.inventory.armorInventory) restoreExpiredEnchantments(stack, now);
        for (ItemStack stack : player.inventory.offHandInventory) restoreExpiredEnchantments(stack, now);
    }

    private static void restoreExpiredEnchantments(ItemStack stack, long now) {
        if (stack.isEmpty() || !stack.hasTagCompound()) return;
        NBTTagCompound root = stack.getTagCompound();
        if (!root.hasKey(TEMP_ENCHANT, 10)) return;
        NBTTagCompound state = root.getCompoundTag(TEMP_ENCHANT);
        if (now < state.getLong("expires")) return;

        if (state.getBoolean("had_ench") && state.hasKey("original_ench")) {
            NBTBase original = state.getTag("original_ench");
            root.setTag("ench", original.copy());
        } else {
            root.removeTag("ench");
        }
        root.removeTag(TEMP_ENCHANT);
        stack.setTagCompound(root.hasNoTags() ? null : root);
    }

    private static boolean hasDamageable(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.isItemStackDamageable() && stack.getItemDamage() < stack.getMaxDamage();
    }

    private static String getDisguiseName(SpellParams spell) {
        if (spell.original != null) {
            Matcher matcher = DISGUISE_CHANT.matcher(spell.original);
            if (matcher.find()) return matcher.group(1);
        }
        String next = spell.keys.get("next");
        String next2 = spell.keys.get("next2");
        String name = "as".equalsIgnoreCase(next) ? next2 : next;
        return name == null || name.isEmpty() ? null : name;
    }

    private static void damageItem(ItemStack stack, EntityLivingBase owner, int damage) {
        if (!hasDamageable(stack)) return;
        int newDamage = stack.getItemDamage() + damage;
        if (newDamage >= stack.getMaxDamage()) {
            stack.shrink(1);
        } else {
            // Set damage directly so creative-mode owners are affected too.
            stack.setItemDamage(newDamage);
        }
    }

    private static void damageLivingEquipment(EntityLivingBase living, int damage) {
        damageItem(living.getHeldItemMainhand(), living, damage);
        damageItem(living.getHeldItemOffhand(), living, damage);
        for (ItemStack armor : living.getArmorInventoryList()) damageItem(armor, living, damage);
    }

    private static boolean vaporizeConnectedLiquid(World world, BlockPos start, int radius) {
        Material liquid = world.getBlockState(start).getMaterial();
        ArrayDeque<BlockPos> pending = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        pending.add(start);
        visited.add(start);
        int maxBlocks = 16384;
        while (!pending.isEmpty() && visited.size() < maxBlocks) {
            BlockPos current = pending.removeFirst();
            for (EnumFacing face : EnumFacing.values()) {
                BlockPos next = current.offset(face);
                if (visited.contains(next) || Math.abs(next.getX() - start.getX()) > radius
                        || Math.abs(next.getY() - start.getY()) > radius
                        || Math.abs(next.getZ() - start.getZ()) > radius) continue;
                Material nextMaterial = world.getBlockState(next).getMaterial();
                if (nextMaterial == liquid && nextMaterial.isLiquid()) {
                    visited.add(next);
                    pending.addLast(next);
                }
            }
        }
        boolean removed = false;
        for (BlockPos liquidPos : visited) removed |= world.setBlockToAir(liquidPos);
        return removed;
    }

    private static boolean changeSize(EntityLivingBase target, SpellParams spell, boolean grow) {
        return changeSize(target, spell, grow, spell.potency.num());
    }

    private static boolean changeSize(EntityLivingBase target, SpellParams spell, boolean grow, float requestedPower) {
        if (!TalesArtemis.enabled()) {
            if (!(target instanceof EntityAgeable)) return false;
            ((EntityAgeable) target).setGrowingAge(grow ? 0 : -Math.max(1, (int) requestedPower) * 24000);
            return true;
        }
        if (!grow) clearGrowthBonuses(target);
        if (!target.getEntityData().hasKey(SIZE_CAP_TRANS)) {
            target.getEntityData().setFloat(SIZE_BASE_WIDTH, target.width);
            target.getEntityData().setFloat(SIZE_BASE_HEIGHT, target.height);
            if (target instanceof EntityPlayer) {
                target.getEntityData().setFloat(SIZE_BASE_EYE_HEIGHT, ((EntityPlayer) target).eyeHeight);
            }
            if (target.hasCapability(SizeCapPro.sizeCapability, null)) {
                ISizeCap cap = target.getCapability(SizeCapPro.sizeCapability, null);
                target.getEntityData().setBoolean(SIZE_CAP_TRANS, cap.getTrans());
                cap.setTrans(true);
            }
        }
        double power = Math.max(1.0D, Math.min(20.0D, requestedPower));
        double magnitude = Math.min(20.0D, Math.pow(1.15D, power));
        double scale = grow ? Math.min(8.0D, magnitude) : Math.max(0.05D, 1.0D / magnitude);
        net.minecraft.entity.ai.attributes.IAttribute heightAttribute = TalesArtemis.getHeightAttribute();
        net.minecraft.entity.ai.attributes.IAttribute widthAttribute = TalesArtemis.getWidthAttribute();
        net.minecraft.entity.ai.attributes.IAttributeInstance height = heightAttribute == null ? null
                : target.getAttributeMap().getAttributeInstance(heightAttribute);
        net.minecraft.entity.ai.attributes.IAttributeInstance width = widthAttribute == null ? null
                : target.getAttributeMap().getAttributeInstance(widthAttribute);
        if (height == null || width == null) return false;
        height.removeModifier(HEIGHT_MODIFIER);
        width.removeModifier(WIDTH_MODIFIER);
        height.applyModifier(new AttributeModifier(HEIGHT_MODIFIER, "chant entity size", scale - 1.0D, 2));
        width.applyModifier(new AttributeModifier(WIDTH_MODIFIER, "chant entity size", scale - 1.0D, 2));
        long expires = spell.world.getTotalWorldTime() + Math.max(1, (int) spell.duration.num()) * 20L;
        target.getEntityData().setLong(SIZE_UNTIL, expires);
        if (grow) applyGrowthBonuses(target, power, expires);
        return true;
    }

    private static void applyGrowthBonuses(EntityLivingBase target, double sizePower, long expires) {
        NBTTagCompound data = target.getEntityData();
        double rangeBonus = Math.min(6.0D, Math.max(2.0D, sizePower * 0.35D));
        data.setLong(GROWTH_UNTIL, expires);
        data.setFloat(GROWTH_RANGE_BONUS, (float) rangeBonus);

        if (target instanceof EntityPlayer) {
            net.minecraft.entity.ai.attributes.IAttributeInstance reach =
                    target.getEntityAttribute(EntityPlayer.REACH_DISTANCE);
            if (reach != null) {
                reach.removeModifier(GROWTH_REACH_MODIFIER);
                reach.applyModifier(new AttributeModifier(GROWTH_REACH_MODIFIER,
                        "chant growth reach", rangeBonus, 0));
            }
        }

        int amplifier = Math.max(0, Math.min(3, (int) sizePower / 5));
        PotionEffect existing = target.getActivePotionEffect(MobEffects.JUMP_BOOST);
        boolean growthOwned = data.getBoolean(GROWTH_JUMP_APPLIED);
        if (existing == null || growthOwned) {
            target.addPotionEffect(new PotionEffect(MobEffects.JUMP_BOOST,
                    Math.max(1, (int) (expires - target.world.getTotalWorldTime())), amplifier, false, false));
            data.setBoolean(GROWTH_JUMP_APPLIED, true);
            data.setInteger(GROWTH_JUMP_AMPLIFIER, amplifier);
        }
        if (target instanceof EntityPlayer && data.hasKey(SIZE_BASE_EYE_HEIGHT)) {
            ((EntityPlayer) target).eyeHeight = data.getFloat(SIZE_BASE_EYE_HEIGHT) * (float) sizePowerScale(sizePower, true);
        }
    }

    private static double sizePowerScale(double power, boolean grow) {
        double magnitude = Math.min(20.0D, Math.pow(1.15D, Math.max(1.0D, Math.min(20.0D, power))));
        return grow ? Math.min(8.0D, magnitude) : Math.max(0.05D, 1.0D / magnitude);
    }

    /** Adds a temporary Chanting ray bonus only while Growth is actually active. */
    public static double growthChantRangeBonus(Entity entity) {
        if (!(entity instanceof EntityLivingBase) || entity.world == null) return 0.0D;
        NBTTagCompound data = entity.getEntityData();
        return data.getLong(GROWTH_UNTIL) > entity.world.getTotalWorldTime()
                ? Math.max(0.0D, Math.min(6.0D, data.getFloat(GROWTH_RANGE_BONUS))) : 0.0D;
    }

    private static void clearGrowthBonuses(EntityLivingBase entity) {
        if (entity == null) return;
        NBTTagCompound data = entity.getEntityData();
        if (entity instanceof EntityPlayer) {
            net.minecraft.entity.ai.attributes.IAttributeInstance reach =
                    entity.getEntityAttribute(EntityPlayer.REACH_DISTANCE);
            if (reach != null) reach.removeModifier(GROWTH_REACH_MODIFIER);
        }
        if (data.getBoolean(GROWTH_JUMP_APPLIED)) {
            PotionEffect current = entity.getActivePotionEffect(MobEffects.JUMP_BOOST);
            if (current != null && current.getAmplifier() <= data.getInteger(GROWTH_JUMP_AMPLIFIER)) {
                entity.removePotionEffect(MobEffects.JUMP_BOOST);
            }
        }
        data.removeTag(GROWTH_UNTIL);
        data.removeTag(GROWTH_RANGE_BONUS);
        data.removeTag(GROWTH_JUMP_APPLIED);
        data.removeTag(GROWTH_JUMP_AMPLIFIER);
    }

    public static void expireSize(EntityLivingBase entity) {
        net.minecraft.entity.ai.attributes.IAttribute heightAttribute = TalesArtemis.getHeightAttribute();
        net.minecraft.entity.ai.attributes.IAttribute widthAttribute = TalesArtemis.getWidthAttribute();
        if (heightAttribute != null) {
            net.minecraft.entity.ai.attributes.IAttributeInstance height = entity.getAttributeMap().getAttributeInstance(heightAttribute);
            if (height != null) height.removeModifier(HEIGHT_MODIFIER);
        }
        if (widthAttribute != null) {
            net.minecraft.entity.ai.attributes.IAttributeInstance width = entity.getAttributeMap().getAttributeInstance(widthAttribute);
            if (width != null) width.removeModifier(WIDTH_MODIFIER);
        }
        ISizeCap cap = entity.hasCapability(SizeCapPro.sizeCapability, null)
                ? entity.getCapability(SizeCapPro.sizeCapability, null) : null;
        float restoredWidth = entity.getEntityData().hasKey(SIZE_BASE_WIDTH)
                ? entity.getEntityData().getFloat(SIZE_BASE_WIDTH)
                : cap == null ? entity.width : cap.getDefaultWidth();
        float restoredHeight = entity.getEntityData().hasKey(SIZE_BASE_HEIGHT)
                ? entity.getEntityData().getFloat(SIZE_BASE_HEIGHT)
                : cap == null ? entity.height : cap.getDefaultHeight();
        setEntityDimensions(entity, restoredWidth, restoredHeight);
        if (entity instanceof EntityPlayer && entity.getEntityData().hasKey(SIZE_BASE_EYE_HEIGHT)) {
            ((EntityPlayer) entity).eyeHeight = entity.getEntityData().getFloat(SIZE_BASE_EYE_HEIGHT);
        }
        if (cap != null) cap.setTrans(entity.getEntityData().getBoolean(SIZE_CAP_TRANS));
        clearGrowthBonuses(entity);
        entity.getEntityData().removeTag(SIZE_UNTIL);
        entity.getEntityData().removeTag(SIZE_CAP_TRANS);
        entity.getEntityData().removeTag(SIZE_BASE_WIDTH);
        entity.getEntityData().removeTag(SIZE_BASE_HEIGHT);
        entity.getEntityData().removeTag(SIZE_BASE_EYE_HEIGHT);
    }

    /** Applies transformed collision dimensions and configures ArtemisLib to maintain them. */
    public static boolean applyTransformSize(EntityLivingBase target, EntityLivingBase model, NBTTagCompound state) {
        if (target == null || model == null || target.width <= 0 || target.height <= 0
                || model.width <= 0 || model.height <= 0) return false;
        float originalWidth = target.width;
        float originalHeight = target.height;
        if (TalesArtemis.enabled() && target.hasCapability(SizeCapPro.sizeCapability, null)) {
            ISizeCap cap = target.getCapability(SizeCapPro.sizeCapability, null);
            if (!state.hasKey("ArtemisTrans")) state.setBoolean("ArtemisTrans", cap.getTrans());
            if (!state.hasKey("ArtemisDefaultWidth")) {
                state.setFloat("ArtemisDefaultWidth", cap.getDefaultWidth() > 0 ? cap.getDefaultWidth() : originalWidth);
            }
            if (!state.hasKey("ArtemisDefaultHeight")) {
                state.setFloat("ArtemisDefaultHeight", cap.getDefaultHeight() > 0 ? cap.getDefaultHeight() : originalHeight);
            }
            net.minecraft.entity.ai.attributes.IAttribute heightAttribute = TalesArtemis.getHeightAttribute();
            net.minecraft.entity.ai.attributes.IAttribute widthAttribute = TalesArtemis.getWidthAttribute();
            net.minecraft.entity.ai.attributes.IAttributeInstance height = target.getAttributeMap().getAttributeInstance(heightAttribute);
            net.minecraft.entity.ai.attributes.IAttributeInstance width = target.getAttributeMap().getAttributeInstance(widthAttribute);
            double heightScale = height == null || height.getAttributeValue() <= 0 ? 1.0D : height.getAttributeValue();
            double widthScale = width == null || width.getAttributeValue() <= 0 ? 1.0D : width.getAttributeValue();
            cap.setDefaultHeight((float) (model.height / heightScale));
            cap.setDefaultWidth((float) (model.width / widthScale));
            cap.setTrans(true);
        }
        setEntityDimensions(target, model.width, model.height);
        return true;
    }

    public static void restoreTransformSize(EntityLivingBase target, NBTTagCompound state) {
        if (!TalesArtemis.enabled() || !target.hasCapability(SizeCapPro.sizeCapability, null)
                || !state.hasKey("ArtemisDefaultWidth") || !state.hasKey("ArtemisDefaultHeight")) return;
        ISizeCap cap = target.getCapability(SizeCapPro.sizeCapability, null);
        cap.setDefaultWidth(state.getFloat("ArtemisDefaultWidth"));
        cap.setDefaultHeight(state.getFloat("ArtemisDefaultHeight"));
        cap.setTrans(state.getBoolean("ArtemisTrans"));
    }

    public static void updateSize(EntityLivingBase entity) {
        if (!TalesArtemis.enabled() || !entity.hasCapability(SizeCapPro.sizeCapability, null)) return;
        net.minecraft.entity.ai.attributes.IAttribute heightAttribute = TalesArtemis.getHeightAttribute();
        net.minecraft.entity.ai.attributes.IAttribute widthAttribute = TalesArtemis.getWidthAttribute();
        net.minecraft.entity.ai.attributes.IAttributeInstance height = entity.getAttributeMap().getAttributeInstance(heightAttribute);
        net.minecraft.entity.ai.attributes.IAttributeInstance width = entity.getAttributeMap().getAttributeInstance(widthAttribute);
        ISizeCap cap = entity.getCapability(SizeCapPro.sizeCapability, null);
        AttributeModifier heightModifier = height == null ? null : height.getModifier(HEIGHT_MODIFIER);
        AttributeModifier widthModifier = width == null ? null : width.getModifier(WIDTH_MODIFIER);
        if (heightModifier != null && widthModifier != null) {
            if (!entity.getEntityData().hasKey(SIZE_CAP_TRANS)) {
                entity.getEntityData().setBoolean(SIZE_CAP_TRANS, cap.getTrans());
                entity.getEntityData().setFloat(SIZE_BASE_WIDTH, cap.getDefaultWidth());
                entity.getEntityData().setFloat(SIZE_BASE_HEIGHT, cap.getDefaultHeight());
            }
            cap.setTrans(true);
        } else if (entity.getEntityData().hasKey(SIZE_CAP_TRANS)) {
            cap.setTrans(entity.getEntityData().getBoolean(SIZE_CAP_TRANS));
            entity.getEntityData().removeTag(SIZE_CAP_TRANS);
            float restoredWidth = entity.getEntityData().hasKey(SIZE_BASE_WIDTH)
                    ? entity.getEntityData().getFloat(SIZE_BASE_WIDTH) : cap.getDefaultWidth();
            float restoredHeight = entity.getEntityData().hasKey(SIZE_BASE_HEIGHT)
                    ? entity.getEntityData().getFloat(SIZE_BASE_HEIGHT) : cap.getDefaultHeight();
            setEntityDimensions(entity, restoredWidth, restoredHeight);
            entity.getEntityData().removeTag(SIZE_BASE_WIDTH);
            entity.getEntityData().removeTag(SIZE_BASE_HEIGHT);
            return;
        } else {
            return;
        }
        double heightScale = heightModifier == null ? 1.0D : 1.0D + heightModifier.getAmount();
        double widthScale = widthModifier == null ? 1.0D : 1.0D + widthModifier.getAmount();
        float baseWidth = entity.getEntityData().hasKey(SIZE_BASE_WIDTH)
                ? entity.getEntityData().getFloat(SIZE_BASE_WIDTH) : cap.getDefaultWidth();
        float baseHeight = entity.getEntityData().hasKey(SIZE_BASE_HEIGHT)
                ? entity.getEntityData().getFloat(SIZE_BASE_HEIGHT) : cap.getDefaultHeight();
        setEntityDimensions(entity, (float) (baseWidth * widthScale), (float) (baseHeight * heightScale));
        if (entity instanceof EntityPlayer && entity.getEntityData().hasKey(SIZE_BASE_EYE_HEIGHT)) {
            ((EntityPlayer) entity).eyeHeight = entity.getEntityData().getFloat(SIZE_BASE_EYE_HEIGHT)
                    * (float) heightScale;
        }
    }

    /**
     * ArtemisLib adjusts the entity fields and collision box separately from its render scale.
     */
    public static void setEntityDimensions(EntityLivingBase entity, float width, float height) {
        if (entity == null || width <= 0 || height <= 0) return;
        invokeEntitySetSize(entity, width, height);
        double halfWidth = width / 2.0D;
        double minY = entity.getEntityBoundingBox().minY;
        entity.setEntityBoundingBox(new AxisAlignedBB(
                entity.posX - halfWidth, minY, entity.posZ - halfWidth,
                entity.posX + halfWidth, minY + height, entity.posZ + halfWidth));
    }

    private static void invokeEntitySetSize(Entity entity, float width, float height) {
        try {
            EntitySizeInvoker.SET_SIZE.invoke(entity, width, height);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Could not access Entity#setSize.", e);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) throw (RuntimeException) cause;
            if (cause instanceof Error) throw (Error) cause;
            throw new IllegalStateException("Entity#setSize failed.", cause);
        }
    }

    private static final class EntitySizeInvoker {
        private static final Method SET_SIZE = findEntitySetSizeMethod();

        private static Method findEntitySetSizeMethod() {
            for (String name : new String[] {"setSize", "func_70105_a"}) {
                try {
                    Method method = Entity.class.getDeclaredMethod(name, float.class, float.class);
                    method.setAccessible(true);
                    return method;
                } catch (NoSuchMethodException ignored) {
                    // The development and obfuscated runtime names differ.
                }
            }
            throw new ExceptionInInitializerError("Could not find Entity#setSize(float, float).");
        }
    }
}
