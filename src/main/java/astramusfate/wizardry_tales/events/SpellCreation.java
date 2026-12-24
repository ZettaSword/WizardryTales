package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.api.*;
import astramusfate.wizardry_tales.api.classes.IInscribed;
import astramusfate.wizardry_tales.api.wizardry.ArcaneColor;
import astramusfate.wizardry_tales.api.wizardry.ParticleCreator;
import astramusfate.wizardry_tales.api.wizardry.Race;
import astramusfate.wizardry_tales.api.wizardry.TalesTeleporter;
import astramusfate.wizardry_tales.chanting.Chanting;
import astramusfate.wizardry_tales.chanting.ChantKeyword;
import astramusfate.wizardry_tales.chanting.ChantPower;
import astramusfate.wizardry_tales.chanting.ChantTheme;
import astramusfate.wizardry_tales.chanting.SecondVoiceWorldRules;
import astramusfate.wizardry_tales.chanting.ChantAdvancedPower;
import astramusfate.wizardry_tales.chanting.ChantingCodex;
import astramusfate.wizardry_tales.chanting.ChantSkillTree;
import astramusfate.wizardry_tales.chanting.MagicalLoad;
import astramusfate.wizardry_tales.events.RacialMechanics;
import astramusfate.wizardry_tales.chanting.ChantPowerVisuals;
import astramusfate.wizardry_tales.events.IgniteVisualManager;
import astramusfate.wizardry_tales.chanting.DisguiseManager;
import astramusfate.wizardry_tales.chanting.SpellPart;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.ChantWorker;
import astramusfate.wizardry_tales.data.ChantingPermissions;
import astramusfate.wizardry_tales.data.ChantActivationData;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.registry.TalesBlocks;
import astramusfate.wizardry_tales.data.cap.ISoul;
import astramusfate.wizardry_tales.data.cap.Mana;
import astramusfate.wizardry_tales.data.chanting.SpellParams;
import astramusfate.wizardry_tales.data.packets.PacketMute;
import astramusfate.wizardry_tales.entity.construct.EntityMagic;
import astramusfate.wizardry_tales.entity.construct.EntityMagicCircle;
import astramusfate.wizardry_tales.entity.construct.EntityMagicScaled;
import astramusfate.wizardry_tales.entity.construct.EntityChantPortal;
import astramusfate.wizardry_tales.entity.construct.EntityRitual;
import astramusfate.wizardry_tales.items.ChantStartingTrader;
import astramusfate.wizardry_tales.entity.construct.sigils.EntityMagicCircleVertical;
import astramusfate.wizardry_tales.entity.construct.sigils.EntitySpellCreator;
import astramusfate.wizardry_tales.entity.construct.sigils.chanting.EntityCircleAreaOnceCast;
import astramusfate.wizardry_tales.entity.construct.sigils.chanting.EntityCircleArray;
import astramusfate.wizardry_tales.entity.construct.sigils.chanting.EntityCustomSigil;
import astramusfate.wizardry_tales.entity.construct.sigils.chanting.EntityCropFarm;
import astramusfate.wizardry_tales.entity.construct.sigils.chanting.EntityZoneArray;
import astramusfate.wizardry_tales.entity.projectile.EntityChantingArrow;
import astramusfate.wizardry_tales.registry.TalesEffects;
import astramusfate.wizardry_tales.potion.EntangledEffect;
import astramusfate.wizardry_tales.suppression.ChantingSuppression;
import astramusfate.wizardry_tales.registry.TalesItems;
import com.google.common.collect.Lists;
import electroblob.wizardry.block.BlockPedestal;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.data.WizardData;
import electroblob.wizardry.entity.construct.EntityForcefield;
import electroblob.wizardry.entity.construct.EntityMagicConstruct;
import electroblob.wizardry.entity.construct.EntityScaledConstruct;
import electroblob.wizardry.entity.living.EntityEvilWizard;
import electroblob.wizardry.entity.living.EntityWizard;
import electroblob.wizardry.entity.living.ISummonedCreature;
import electroblob.wizardry.event.SpellCastEvent;
import electroblob.wizardry.item.ISpellCastingItem;
import electroblob.wizardry.packet.PacketCastSpell;
import electroblob.wizardry.packet.WizardryPacketHandler;
import electroblob.wizardry.potion.Curse;
import electroblob.wizardry.registry.Spells;
import electroblob.wizardry.registry.WizardryBlocks;
import electroblob.wizardry.registry.WizardrySounds;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.tileentity.TileEntityTimer;
import electroblob.wizardry.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockPressurePlate;
import net.minecraft.block.BlockRedstoneDiode;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.BlockPistonExtension;
import net.minecraft.block.BlockPistonMoving;
import net.minecraft.block.IGrowable;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.*;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemDye;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.*;


@Mod.EventBusSubscriber
public class SpellCreation extends SpellCreationHelper {
    private static final ThreadLocal<Boolean> BEAM_PULSE = new ThreadLocal<>();

    @SubscribeEvent
    public static void spellCreationServerEvent(ServerChatEvent event) {
        String msg = getMsg(event.getComponent().getUnformattedText());
        EntityPlayerMP player = event.getPlayer();
        List<String> spell = getSpell(msg);

        if (!contains(spell, ChantKeyword.get(player))) return;
        if (isBeamShape(spell) && astramusfate.wizardry_tales.chanting.beam.ChantBeamManager
                .toggleIfSame(player, spell)) {
            event.setCanceled(true);
            return;
        }
        List<ChantingCodex.Feature> locked = ChantingCodex.lockedFeatures(player, spell);
        if (!locked.isEmpty()) {
            ChantingCodex.Feature feature = locked.get(0);
            String node = ChantSkillTree.getFeatureNodeRequirement(feature);
            player.sendMessage(new net.minecraft.util.text.TextComponentString(feature.name
                    + " requires Chanting specialization. Invest in "
                    + (node == null ? "the Chanting tree" : node.replace('_', ' '))
                    + " skill, then try again."));
            event.setCanceled(true);
            return;
        }
        createSpell(spell, player, player, true, event.getMessage());
        Style style = event.getComponent().getStyle().setColor(TextFormatting.GOLD);
        event.setComponent(event.getComponent().setStyle(style));

        if (contains(spell, "hide hidden")) {
            player.sendMessage(event.getComponent().setStyle(style));
            event.setCanceled(true);
        }
    }

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public static void spellCreationClientEvent(ClientChatEvent event) {
        String msg = getMsg(event.getOriginalMessage());
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        List<String> spell = getSpell(msg);
        if (!contains(spell, ChantKeyword.getClient())) return;
        if (!ChantingCodex.allows(player, spell)) return;
        createSpell(spell, player, player, false, event.getOriginalMessage());
    }

    public static void createSpell(List<String> words, Entity focal, @Nullable Entity target, boolean isServer) {
        createSpell(words, focal, target, isServer, null);
    }

    /** Executes an inscribed chant activated by a shape-adjusted condition. */
    public static void createConditionSpell(List<String> words, Entity focal,
                                           @Nullable Entity target, boolean isServer) {
        createSpell(words, focal, target, isServer, null, false, false,
                null, TARGET_ALL, null, true);
    }

    /**
     * Handles actions of spell:
     * <br>1) Handle targets externally, if you need.<br/>
     * <br>2) Use this<br/>
     **/
    public static void createSpell(List<String> words, Entity focal, @Nullable Entity target, boolean isServer, @Nullable String original) {
        createSpell(words, focal, target, isServer, original, false, false, null, TARGET_ALL);
    }

    /** Executes the queued portion of a chant while retaining its captured target mode. */
    public static void createDelayedSpell(List<String> words, Entity focal, @Nullable Entity target,
                                          boolean isServer, int targeting) {
        createDelayedSpell(words, focal, target, isServer, targeting, null);
    }

    /** Executes a delayed chant while retaining its original impact location, when present. */
    public static void createDelayedSpell(List<String> words, Entity focal, @Nullable Entity target,
                                          boolean isServer, int targeting, @Nullable RayTraceResult impact) {
        createDelayedSpell(words, focal, target, isServer, targeting, impact, false);
    }

    /** Executes a queued chant while retaining whether an adjusted condition activated it. */
    public static void createDelayedSpell(List<String> words, Entity focal, @Nullable Entity target,
                                          boolean isServer, int targeting, @Nullable RayTraceResult impact,
                                          boolean conditionTriggered) {
        // The casting cue already played when this delayed segment was queued.
        createSpell(words, focal, target, isServer, null, false, true, impact, targeting,
                null, conditionTriggered);
    }

    /** Replays an array-zone chant at its captured block target. */
    public static void createZoneArrayPulse(List<String> words, EntityLivingBase caster, BlockPos center) {
        Vec3d hitPoint = new Vec3d(center.getX() + 0.5D, center.getY() + 0.5D, center.getZ() + 0.5D);
        RayTraceResult impact = new RayTraceResult(RayTraceResult.Type.BLOCK, hitPoint, EnumFacing.UP, center);
        createSpell(new ArrayList<>(words), caster, caster, !caster.world.isRemote, null,
                false, true, impact, TARGET_BLOCKS);
    }

    /**
     * Creates an area-targeted spell for a specific entity found by a shape.
     */
    public static void createSpell(List<String> words, Entity focal, @Nullable Entity target, boolean isServer,
                                   @Nullable String original, boolean entityAreaTarget) {
        createSpell(words, focal, target, isServer, original, entityAreaTarget, false, null, TARGET_ALL);
    }

    public static void createProjectileImpact(List<String> words, EntityLivingBase caster,
                                              @Nullable Entity hitEntity, RayTraceResult hit) {
        createProjectileImpact(words, caster, hitEntity, hit, false);
    }

    /** Projectile impact for a projectile whose chant was activated by shape adjust. */
    public static void createConditionProjectileImpact(List<String> words, EntityLivingBase caster,
                                                       @Nullable Entity hitEntity, RayTraceResult hit) {
        createProjectileImpact(words, caster, hitEntity, hit, true);
    }

    private static void createProjectileImpact(List<String> words, EntityLivingBase caster,
                                              @Nullable Entity hitEntity, RayTraceResult hit,
                                              boolean conditionTriggered) {
        if (caster == null || hit == null) return;
        List<String> actions = new ArrayList<>(words);
        for (int i = 0; i < actions.size(); i++) {
            if (findIn(actions.get(i), par_shape)) {
                actions.remove(i);
                if (i < actions.size()) actions.remove(i);
                break;
            }
        }

        boolean hitLivingTarget = hit.typeOfHit == RayTraceResult.Type.ENTITY && hitEntity != null;
        int targeting = hitLivingTarget ? TARGET_ENTITIES : TARGET_BLOCKS;
        Entity target = hitLivingTarget ? hitEntity : caster;
        createSpell(actions, caster, target, !caster.world.isRemote, null, false, true, hit,
                targeting, null, conditionTriggered);
    }

    private static void createSpell(List<String> words, Entity focal, @Nullable Entity target, boolean isServer,
                                    @Nullable String original, boolean entityAreaTarget, boolean suppressVisual,
                                    @Nullable RayTraceResult forcedImpact, int forcedTargeting) {
        createSpell(words, focal, target, isServer, original, entityAreaTarget, suppressVisual,
                forcedImpact, forcedTargeting, null, false);
    }

    private static void createSpell(List<String> words, Entity focal, @Nullable Entity target, boolean isServer,
                                    @Nullable String original, boolean entityAreaTarget, boolean suppressVisual,
                                    @Nullable RayTraceResult forcedImpact, int forcedTargeting,
                                    @Nullable DelayedTargetContext delayedTargetCapture,
                                    boolean conditionTriggered) {
        java.util.UUID previousSecondVoiceContext = ChantWorker.beginSecondVoiceContext(
                focal, containsChantPhrase(words, "second voice"));
        try {
            createSpellInternal(words, focal, target, isServer, original, entityAreaTarget, suppressVisual,
                    forcedImpact, forcedTargeting, delayedTargetCapture, conditionTriggered);
        } finally {
            ChantWorker.restoreSecondVoiceContext(previousSecondVoiceContext);
        }
    }

    private static void createSpellInternal(List<String> words, Entity focal, @Nullable Entity target, boolean isServer,
                                    @Nullable String original, boolean entityAreaTarget, boolean suppressVisual,
                                    @Nullable RayTraceResult forcedImpact, int forcedTargeting,
                                    @Nullable DelayedTargetContext delayedTargetCapture,
                                    boolean conditionTriggered) {
        boolean secondVoice = containsChantPhrase(words, "second voice");
        World world = focal.world;
        if (world == null) return;
        EntityLivingBase caster = getCaster(focal);
        if (caster == null && focal instanceof astramusfate.wizardry_tales.entity.projectile.EntityCustomArrow) {
            caster = ((astramusfate.wizardry_tales.entity.projectile.EntityCustomArrow) focal).getCaster();
        }
        if (isServer && secondVoice && caster instanceof EntityPlayer
                && !ChantingPermissions.canUseSecondVoice((EntityPlayer) caster)) {
            caster.sendMessage(new net.minecraft.util.text.TextComponentString(
                    ChantingPermissions.denialMessage((EntityPlayer) caster)));
            return;
        }
        if (!Tales.chanting.chanting) return;
        if (isServer && caster instanceof EntityPlayerMP && isBeamShape(words)
                && astramusfate.wizardry_tales.chanting.beam.ChantBeamManager
                .toggleIfSame((EntityPlayerMP) caster, words)) return;
        if (isServer && ChantingSuppression.blocksCast(world, caster, target, null, words,
                focal instanceof EntitySpellCreator)) {
            reportSuppressedCast(caster, original);
            return;
        }

        String[] spell = words.toArray(new String[0]);
        SpellParams mods = new SpellParams();
        mods.originalWords = new ArrayList<>(words);
        mods.secondVoice = secondVoice;
        mods.conditionTriggered = conditionTriggered;
        mods.sustainedPulse = Boolean.TRUE.equals(BEAM_PULSE.get());
        if (caster instanceof EntityPlayer) {
            mods.potency.setNumber(ChantSkillTree.getChantPotencyMultiplier((EntityPlayer) caster));
        }
        // Setting up parameters
        mods.world = world;
        mods.focal = focal;
        mods.isServer = isServer;
        mods.original = original;
        mods.target = target;
        mods.castingTargeting = forcedTargeting;
        mods.sealOwner = containsChantPhrase(words, "seal owner");
        mods.durationSpecified = hasChantParameter(words, "duration");
        if (mods.durationSpecified) {
            mods.duration.setNumber(getLastChantNumber(words, "duration", mods.duration.num()));
            mods.markParameterSpecified("duration");
        }
        // Shapes such as Area are created as soon as their shape token is read,
        // so resolve chant-wide visual options before the normal word loop.
        mods.hasEffects = !hasOffFxCommand(words);
        if (focal instanceof EntityCircleAreaOnceCast) {
            EntityCircleAreaOnceCast area = (EntityCircleAreaOnceCast) focal;
            mods.element = area.getCircleElement();
            // A cast-level `off fx` always wins; the area carries its own
            // visual preference, but must never re-enable disabled effects.
            mods.hasEffects = mods.hasEffects && area.hasSpellEffectsEnabled();
        }
        if (entityAreaTarget) {
            mods.castingTargeting = TARGET_ENTITIES;
            mods.entityAreaTarget = true;
        }
        if (forcedImpact != null) {
            mods.ray = forcedImpact;
            mods.isRay = true;
            mods.castingTargeting = forcedTargeting;
            if (forcedTargeting == TARGET_BLOCKS && forcedImpact.typeOfHit == RayTraceResult.Type.BLOCK) {
                mods.blockImpactAcquired = true;
                // Block powers read the actual collision from mods.ray. Legacy
                // placement powers use mods.pos, which needs to be the adjacent
                // cell (for example, the air cell where ignite places fire).
                BlockPos placementPos = beamFreezeUsesHitBlock(mods)
                        ? forcedImpact.getBlockPos()
                        : forcedImpact.getBlockPos().offset(forcedImpact.sideHit);
                mods.pos = new Vec3d(placementPos.getX(), placementPos.getY(), placementPos.getZ());
            } else if (target != null) {
                mods.pos = target.getPositionVector();
                if (forcedImpact.typeOfHit == RayTraceResult.Type.ENTITY) mods.entityTargetAcquired = true;
            }
        }
        ChantingCodex.Feature disabledFeature = ChantingCodex.findDisabledNonPowerFeature(
                words, !(focal instanceof EntitySpellCreator));
        if (disabledFeature != null) {
            if (isServer && caster instanceof EntityPlayer) {
                caster.sendMessage(new net.minecraft.util.text.TextComponentString(
                        "This chanting feature has been disabled: " + disabledFeature.name + "."));
            }
            return;
        }
        if (isServer && ChantingCodex.containsObsoleteShowPotions(words)) {
            if (caster instanceof EntityPlayer) caster.sendMessage(new net.minecraft.util.text.TextComponentString(
                    "The saved chant uses the removed Show Potions power. It was not converted to Sleep; edit or remove that power in the saved chant."));
            return;
        }
        if (isServer && caster instanceof EntityPlayer && !ChantingCodex.allows((EntityPlayer) caster, words)) {
            if (original != null) {
                List<ChantingCodex.Feature> locked = ChantingCodex.lockedFeatures((EntityPlayer) caster, words);
                if (!locked.isEmpty()) {
                    ChantingCodex.Feature feature = locked.get(0);
                    String node = ChantSkillTree.getFeatureNodeRequirement(feature);
                    caster.sendMessage(new net.minecraft.util.text.TextComponentString(feature.name
                            + " requires Chanting specialization: "
                            + (node == null ? "Chanting" : node.replace('_', ' ')) + "."));
                } else {
                    List<ChantingCodex.Feature> unavailable = ChantingCodex.unavailableFeatures((EntityPlayer) caster, words);
                    if (!unavailable.isEmpty()) {
                        ChantingCodex.Feature feature = unavailable.get(0);
                        String reason = ChantSkillTree.getFeatureRequirement((EntityPlayer) caster, feature);
                        caster.sendMessage(new net.minecraft.util.text.TextComponentString(
                                feature.name + " is not currently available: " + reason));
                    }
                }
            }
            return;
        }

        // Beam owns a sustained server-side lifecycle. Intercept before the one-shot shape parser.
        if (isBeamShape(words)) {
            if (isServer && caster instanceof EntityPlayerMP) {
                astramusfate.wizardry_tales.chanting.beam.ChantBeamManager.activate(
                        (EntityPlayerMP) caster, words);
            }
            return;
        }

        // Adjustments edit the held item's inscription directly. Handle this as
        // one command before the normal per-word spell loop, whose evolving
        // parameter state can otherwise consume the adjustment tokens before
        // the condition/parameter action is reached.
        if (applyShapeAdjustment(words, caster, original)) return;

        int delayIndex = findDelayIndex(words);
        if (isCropFarmChant(words, delayIndex)) {
            startCropFarm(world, focal, caster, words, delayIndex);
            return;
        }
        if (isZoneArrayChant(words)) {
            startZoneArray(world, focal, caster, words, delayIndex);
            return;
        }
        if (delayIndex >= 0) {
            float delaySeconds = getFloat(words.get(delayIndex + 1), 0.0F);
            List<String> prefix = new ArrayList<>(words.subList(0, delayIndex));
            List<String> delayedWords = new ArrayList<>(words.subList(delayIndex + 2, words.size()));
            if (secondVoice) {
                if (!prefix.isEmpty() && !containsChantPhrase(prefix, "second voice")) {
                    prefix.add("second");
                    prefix.add("voice");
                }
                if (!delayedWords.isEmpty() && !containsChantPhrase(delayedWords, "second voice")) {
                    delayedWords.add("second");
                    delayedWords.add("voice");
                }
            }
            boolean suppressDelayVisual = hasOffFxCommand(words);
            if (suppressDelayVisual && !hasOffFxCommand(delayedWords)) {
                // Keep `off fx` active when the queued part runs, even when the
                // option appeared before the delay parameter.
                delayedWords.add("off");
                delayedWords.add("fx");
            }

            // Commands before the delay run now; only the words after it are queued.
            DelayedTargetContext capturedTarget = new DelayedTargetContext(target, forcedTargeting, forcedImpact);
            if (!prefix.isEmpty()) {
                createSpell(prefix, focal, target, isServer, original, entityAreaTarget, true,
                        forcedImpact, forcedTargeting, capturedTarget, conditionTriggered);
            }
            if (!world.isRemote && caster instanceof EntityPlayer) {
                EntitySpellCreator delayedSpell = new EntitySpellCreator(world, delayedWords,
                        Element.MAGIC.func_176610_l());
                delayedSpell.setCaster(caster);
                delayedSpell.setDelayedTarget(capturedTarget.target, capturedTarget.targeting);
                delayedSpell.setDelayedImpact(capturedTarget.impact);
                delayedSpell.setConditionStrainExempt(conditionTriggered);
                delayedSpell.setLifetime(Math.max(1, Solver.asTicks(delaySeconds)));
                delayedSpell.setPosition(focal.posX, focal.posY, focal.posZ);
                Tenebria.create(world, delayedSpell);
            }
            if (!suppressDelayVisual && delaySeconds > 0.0F && !delayedWords.isEmpty() && caster != null) {
                attachDelayCastingVisual(world, caster, target, words);
            }
            return;
        }

        if (caster instanceof EntityPlayer) {
            mods.playerCaster = (EntityPlayer) caster;
        }

        if (caster != null && caster.isPotionActive(TalesEffects.magic_exhaust)) {
            return;
        }

        if (isWizardTraderChant(words)) {
            if (caster instanceof EntityPlayer) {
                ChantStartingTrader.activate(world, (EntityPlayer) caster);
            }
            return;
        }

        mods.set = Lists.newArrayList();
        mods.set.addAll(Arrays.asList(spell));
        mods.stopCast = false;

        String previous = "";
        try {
            for (int i = 0; i < spell.length; i++) {
                String next = getWord(spell, i, 1), next2 = getWord(spell, i, 2),
                        next3 = getWord(spell, i, 3), next4 = getWord(spell, i, 4), word = spell[i];

                if ("second".equalsIgnoreCase(word) && "voice".equalsIgnoreCase(next)) {
                    i++;
                    continue;
                }

                HashMap<String, String> keys = new HashMap<>();
                keys.put("word", word);
                keys.put("next", next);
                keys.put("next2", next2);
                keys.put("next3", next3);
                keys.put("next4", next4);
                keys.put("previous", previous);
                mods.keys = keys;

                // ? Raycast Entity && Raycast Block
                // Area casts have already resolved their exact target list on
                // the server. Re-raycasting from the circle would replace each
                // selected target with whatever happens to be under the caster's
                // crosshair (or reject the cast if nothing is there).
                if (forcedImpact == null && !(entityAreaTarget && target != null)) {
                    raycast(world, caster, mods.shape.val(), mods);
                }

                if (delayedTargetCapture != null) {
                    if (mods.stopCast && (findIn(mods.shape.val(), shape_entity)
                            || findIn(mods.shape.val(), shape_surround))) {
                        delayedTargetCapture.target = null;
                    } else {
                        delayedTargetCapture.capture(mods);
                    }
                }

                if (mods.stopCast) {
                    // Let block powers finish their own liquid-aware ray check. The
                    // generic block ray can miss water in some Forge block states.
                    boolean waitingForBlockPower = findIn(mods.shape.val(), shape_block)
                            && mods.set != null
                            && (mods.set.contains("freeze") || mods.set.contains("vaporize"));
                    if (waitingForBlockPower) mods.stopCast = false;
                    else break;
                }

                // ? Position changes, etc.
                calcMods(caster, mods);
                RacialMechanics.applyChantPotency(caster, mods);
                // Resolve block targeting as soon as the shape token is parsed. The
                // ordinary loop raycasts before parsing each word, which otherwise
                // misses a block when `delay` immediately follows `shape block`.
                if (forcedImpact == null && !entityAreaTarget && !mods.blockImpactAcquired
                        && (findIn(mods.shape.val(), shape_block) || findInSmart(mods.shape.val(), shape_zone)
                        || findIn(mods.shape.val(), shape_surround))) {
                    raycast(world, caster, mods.shape.val(), mods);
                }
                if (delayedTargetCapture != null && mods.target != null) {
                    delayedTargetCapture.capture(mods);
                }

                if (mods.pos == null) {
                    if (!mods.isRay)
                        mods.pos = focal.getPositionVector();
                    else return;
                }
                mods.pos.add(mods.change);

                BlockPos suppressionPosition = new BlockPos(mods.pos);
                String currentPower = mods.keys == null ? "" : mods.keys.get("word");
                if (("telepathy".equalsIgnoreCase(currentPower) || "telekinesis".equalsIgnoreCase(currentPower))
                        && mods.ray != null && mods.ray.typeOfHit == RayTraceResult.Type.BLOCK) {
                    suppressionPosition = mods.ray.getBlockPos();
                }
                if (isServer && ChantingSuppression.blocksCast(world, caster, mods.target,
                        suppressionPosition, words, focal instanceof EntitySpellCreator)) {
                    reportSuppressedCast(caster, original);
                    return;
                }

                //if (mods.pos == null) mods.pos = focal.getPositionVector();

                // ? If we apply cool shapes like Sigil, we could return!

                // We remove this for a reason, to make Shapes be better.
                try {
                    if (next.isEmpty()) mods.set.remove(word);
                    mods.set.remove(previous);
                } catch (Exception ignore) {
                }

                ChantWorker.setRangeCostMultiplier(mods.range.num());
                try {
                    // Conditions select which branch runs, but a filter belongs to
                    // each effect target. It must not prevent a shape from being
                    // created (for example `filter mobs, shape area` when the caster
                    // is a player).
                    boolean conditionMatches = mods.condition.test(mods.target);
                    boolean filterApplies = mods.entityAreaTarget || mods.castingTargeting == TARGET_ENTITIES;
                    boolean targetMatches = !filterApplies || mods.filter.test(mods.target);
                    boolean alliedTarget = caster != null && mods.target instanceof EntityLivingBase
                            && mods.target != caster
                            && AllyDesignationSystem.isAllied(caster, (EntityLivingBase) mods.target);
                    boolean actionMatches = conditionMatches && targetMatches
                            && (!mods.entityAreaTarget || !alliedTarget || mods.canAlly);
                    if (conditionMatches) shaping(caster, mods);
                    // Standalone powers also target blocks and may have no entity target;
                    // execute them before the legacy entity-condition check.
                    // Repeat this action while the caster can continue paying its cost.
                    int count = Math.max(1, Math.min(128, Math.round(mods.count.num())));
                    int attempts = mods.stopCast ? 1 : count;
                    for (int attempt = 0; actionMatches && attempt < attempts; attempt++) {
                        MagicalLoad.Assessment resourceAssessment = null;
                        if (isServer && caster != null) {
                            resourceAssessment = mods.sustainedPulse
                                    ? MagicalLoad.assessBeamApplication(caster, word, mods)
                                    : MagicalLoad.assessChant(caster, word, mods);
                            if (!resourceAssessment.allowed) {
                                MagicalLoad.reject(caster, resourceAssessment);
                                mods.stopCast = true;
                                break;
                            }
                        }
                        ChantWorker.beginCountedAttempt();
                        ChantWorker.CountedResult countedResult;
                        try {
                            mods.actionSucceeded = false;
                            mods.progressionEligible = true;
                            mods.visualPotionApplied = null;
                            ChantPower.apply(word, caster, mods);
                            if (!mods.stopCast) applyActions(caster, mods);
                        } finally {
                            countedResult = ChantWorker.endCountedAttemptDetailed();
                        }
                        if (!countedResult.paid) break;
                        if (isServer && resourceAssessment != null) {
                            if (mods.sustainedPulse) MagicalLoad.commitSustained(caster, resourceAssessment);
                            else MagicalLoad.commit(caster, resourceAssessment);
                            if (caster instanceof EntityPlayerMP && original != null && mods.hasEffects) {
                                astramusfate.wizardry_tales.chanting.voice.VoiceChantServerState
                                        .onChantAccepted((EntityPlayerMP) caster);
                            }
                        }
                        if (isServer && caster instanceof EntityPlayerMP && mods.actionSucceeded
                                && mods.progressionEligible) {
                            ChantingCodex.Feature feature = ChantingCodex.findPowerFeature(word);
                            int complexity = feature == null ? 0 : feature.difficulty.ordinal();
                            boolean automated = isAutomatedMagicalAction(mods);
                            ChantSkillTree.recordMagicalAction((EntityPlayerMP) caster,
                                    countedResult.manaSpent,
                                    resourceAssessment == null ? 0.0D : resourceAssessment.strainToAdd,
                                    complexity, automated, "chant:" + word);
                        }
                        // Beam pulses normally avoid one-shot Chant visuals. Stasis is a
                        // maintained entity restraint, so publish its existing chain visual
                        // after each successful application; clients refresh the same entity
                        // record instead of creating duplicate overlays.
                        if (!mods.stopCast && (!mods.sustainedPulse || "stasis".equalsIgnoreCase(word))) {
                            ChantPowerVisuals.emit(word, mods);
                        }
                    }
                    if (mods.stopCast) break;

                    previous = word;
                } finally {
                    ChantWorker.clearRangeCostMultiplier();
                }
            }
        } catch (Exception exception) {
            WizardryTales.log.error("---- [Wizardry Tales] - problem occurred when Chanting! ----");
            exception.printStackTrace();
            WizardryTales.log.error("---- [Wizardry Tales] - problem occurred when Chanting! ----");

            if (caster instanceof EntityPlayer)
                Aterna.messageBar((EntityPlayer) caster, "Spell is broken!");

        }

        if (!suppressVisual) attachCastingVisual(world, caster, mods);
    }

    private static boolean isBeamShape(List<String> words) {
        if (words == null) return false;
        for (int i = 0; i + 1 < words.size(); i++) {
            if ("shape".equalsIgnoreCase(words.get(i)) && "beam".equalsIgnoreCase(words.get(i + 1))) return true;
        }
        return false;
    }

    private static boolean isAutomatedMagicalAction(SpellParams spell) {
        if (spell == null || spell.sustainedPulse || spell.conditionTriggered) return true;
        if (spell.focal != null && !(spell.focal instanceof EntityPlayer)) return true;
        String shape = spell.shape == null ? "" : spell.shape.val().toLowerCase(Locale.ROOT);
        if (shape.contains("array") || shape.contains("sigil") || shape.contains("inscribe")
                || shape.contains("beam")) return true;
        if (spell.originalWords != null) {
            for (String token : spell.originalWords) {
                if ("array".equalsIgnoreCase(token) || "sigil".equalsIgnoreCase(token)
                        || "inscribe".equalsIgnoreCase(token) || "beam".equalsIgnoreCase(token)) return true;
            }
        }
        return false;
    }

    /** Executes one server-selected beam impact through the existing Chanting power pipeline. */
    public static void createBeamPulse(List<String> definition, EntityPlayerMP caster, RayTraceResult hit,
                                       int maximumPotency, int effectivePotency) {
        createBeamPulse(definition, caster, hit, maximumPotency, effectivePotency,
                Collections.<String>emptySet(), 0);
    }

    /** One-shot world constructs are emitted once each while ordinary powers keep their beam interval. */
    public static Set<String> createBeamPulse(List<String> definition, EntityPlayerMP caster, RayTraceResult hit,
                                              int maximumPotency, int effectivePotency,
                                              Set<String> constructsAlreadyExecuted,
                                              int channelRemainingTicks) {
        return createBeamPulse(definition, caster, hit, maximumPotency, effectivePotency,
                constructsAlreadyExecuted, channelRemainingTicks, channelRemainingTicks);
    }

    /**
     * The client-side construct renderer receives its lifetime in entity spawn data. Give it the full channel
     * duration there, while the server separately shortens the construct to the channel's actual remaining time.
     */
    public static Set<String> createBeamPulse(List<String> definition, EntityPlayerMP caster, RayTraceResult hit,
                                              int maximumPotency, int effectivePotency,
                                              Set<String> constructsAlreadyExecuted,
                                              int channelRemainingTicks, int channelMaximumTicks) {
        if (definition == null || caster == null || hit == null || caster.world.isRemote)
            return Collections.emptySet();
        Set<String> alreadyExecuted = constructsAlreadyExecuted == null
                ? Collections.<String>emptySet() : constructsAlreadyExecuted;
        int targeting = hit.typeOfHit == RayTraceResult.Type.ENTITY
                ? TARGET_ENTITIES : TARGET_BLOCKS;
        List<String> pulse = new ArrayList<>();
        Set<String> constructsToExecute = new LinkedHashSet<>();
        boolean potencyWritten = false;
        for (int i = 0; i < definition.size(); i++) {
            String token = definition.get(i);
            if (isOneShotBeamConstruct(token)) {
                String construct = beamConstructId(token);
                boolean targetMatches = !"portal".equals(construct) || hit.typeOfHit == RayTraceResult.Type.BLOCK;
                if (alreadyExecuted.contains(construct) || !targetMatches) {
                    i = skipConstructArguments(definition, token, i);
                    continue;
                }
                constructsToExecute.add(construct);
            }
            if (containsWord(definition, "portal") && "change".equalsIgnoreCase(token) && i + 1 < definition.size()
                    && ("dim".equalsIgnoreCase(definition.get(i + 1))
                    || "dimension".equalsIgnoreCase(definition.get(i + 1)))) {
                i = Math.min(definition.size() - 1, i + 2);
                continue;
            }
            if ("shape".equalsIgnoreCase(token) && i + 1 < definition.size()
                    && "beam".equalsIgnoreCase(definition.get(i + 1))) {
                pulse.add("shape");
                pulse.add(targeting == TARGET_ENTITIES ? "entity" : "block");
                i++;
            } else if ("interval".equalsIgnoreCase(token) || "delay".equalsIgnoreCase(token)) {
                if (i + 1 < definition.size()) i++;
            } else if (("power".equalsIgnoreCase(token) || "potency".equalsIgnoreCase(token))
                    && i + 1 < definition.size() && isNumber(definition.get(i + 1))) {
                if (!potencyWritten) {
                    pulse.add("power");
                    pulse.add(Integer.toString(Math.max(1, Math.min(maximumPotency, effectivePotency))));
                    potencyWritten = true;
                }
                i++;
            } else {
                pulse.add(token);
            }
        }
        if (!potencyWritten) {
            pulse.add("power");
            pulse.add(Integer.toString(Math.max(1, Math.min(maximumPotency, effectivePotency))));
        }
        if (!containsExecutablePower(pulse)) return Collections.emptySet();
        if (!constructsToExecute.isEmpty()) {
            int remainingSeconds = (int) Math.max(1L, (Math.max(1L, channelRemainingTicks) + 19L) / 20L);
            int visualLifetimeSeconds = (int) Math.max(1L, (Math.max(1L, channelMaximumTicks) + 19L) / 20L);
            // Ordinary power duration follows the remaining Beam channel. Constructs also send their initial
            // full Beam duration to clients because Wizardry renderers use the spawn-data lifetime to fade out.
            replaceParameterValue(pulse, "duration", remainingSeconds);
            // Chant parameters are applied in token order. If lifetime is appended after `summon`, the
            // construct is spawned with SpellParams' ordinary 5-second default; its client renderer then
            // fades out even though maintainBeamConstructs keeps the server entity alive. Put it immediately
            // before the one-shot construct action so the spawn packet contains the full Beam lifetime.
            setBeamConstructLifetime(pulse, visualLifetimeSeconds);
        }
        Entity target = hit.typeOfHit == RayTraceResult.Type.ENTITY && hit.entityHit != null
                ? hit.entityHit : caster;
        BEAM_PULSE.set(Boolean.TRUE);
        try {
            createSpell(pulse, caster, target, true, null, false, true, hit, targeting);
        } finally {
            BEAM_PULSE.remove();
        }
        return constructsToExecute;
    }

    private static boolean isOneShotBeamConstruct(String token) {
        if (token == null) return false;
        String value = token.toLowerCase(Locale.ROOT).replace(' ', '_');
        return "portal".equals(value) || "shield".equals(value) || "barricade".equals(value)
                || "summon".equals(value) || "replica".equals(value) || "create".equals(value);
    }

    private static String beamConstructId(String token) {
        return token == null ? "" : token.toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    private static int skipConstructArguments(List<String> words, String token, int index) {
        String construct = beamConstructId(token);
        if ("portal".equals(construct)) return Math.min(words.size() - 1, index + 3);
        if (("summon".equals(construct) || "create".equals(construct) || "replica".equals(construct))
                && index + 1 < words.size()) return index + 1;
        return index;
    }

    private static boolean containsExecutablePower(List<String> words) {
        StringBuilder joined = new StringBuilder(" ");
        for (String word : words) {
            if (word != null) joined.append(word.toLowerCase(Locale.ROOT).replace('_', ' ')).append(' ');
        }
        String chantText = joined.toString().replaceAll("\\s+", " ");
        for (ChantingCodex.Feature feature : ChantingCodex.getFeatures(ChantingCodex.Category.POWERS)) {
            if (feature.match != ChantingCodex.Match.POWER) continue;
            String id = feature.id.substring(feature.id.indexOf('.') + 1).replace('_', ' ').toLowerCase(Locale.ROOT);
            if (containsPhrase(chantText, id) || containsPhrase(chantText, feature.name)) return true;
            for (String alias : feature.aliases) if (containsPhrase(chantText, alias)) return true;
        }
        return false;
    }

    private static boolean containsPhrase(String text, String phrase) {
        if (phrase == null || phrase.trim().isEmpty()) return false;
        String normalized = phrase.toLowerCase(Locale.ROOT).replace('_', ' ').trim().replaceAll("\\s+", " ");
        return text.contains(" " + normalized + " ");
    }

    private static boolean replaceParameterValue(List<String> words, String parameter, int value) {
        for (int i = 0; i + 1 < words.size(); i++) {
            if (!parameter.equalsIgnoreCase(words.get(i))) continue;
            words.set(i + 1, Integer.toString(value));
            return true;
        }
        return false;
    }

    private static void setBeamConstructLifetime(List<String> words, int lifetimeSeconds) {
        for (int i = 0; i < words.size();) {
            if (!"lifetime".equalsIgnoreCase(words.get(i))) {
                i++;
                continue;
            }
            words.remove(i);
            if (i < words.size()) words.remove(i);
        }

        int actionIndex = words.size();
        for (int i = 0; i < words.size(); i++) {
            if (isOneShotBeamConstruct(words.get(i))) {
                actionIndex = i;
                break;
            }
        }
        words.add(actionIndex, "lifetime");
        words.add(actionIndex + 1, Integer.toString(lifetimeSeconds));
    }

    private static boolean containsWord(List<String> words, String expected) {
        if (words == null || expected == null) return false;
        for (String word : words) if (expected.equalsIgnoreCase(word)) return true;
        return false;
    }

    /** Resolves by registry metadata first; never constructs every registered entity as a name search. */
    @Nullable
    private static EntityEntry findSummonEntry(String requested, boolean livingSummon) {
        if (requested == null || requested.trim().isEmpty()) return null;
        String normalized = requested.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        String path = normalized.indexOf(':') >= 0 ? normalized.substring(normalized.indexOf(':') + 1) : normalized;

        EntityEntry direct = null;
        try {
            direct = ForgeRegistries.ENTITIES.getValue(Tales.toResourceLocation(requested));
        } catch (RuntimeException ignored) {
            // Spoken aliases are not always valid resource locations.
        }
        if (matchesSummonType(direct, livingSummon)) return direct;

        for (ResourceLocation location : ForgeRegistries.ENTITIES.getKeys()) {
            if (!path.equals(location.getResourcePath().toLowerCase(Locale.ROOT))) continue;
            EntityEntry entry = ForgeRegistries.ENTITIES.getValue(location);
            if (matchesSummonType(entry, livingSummon)) return entry;
        }
        Set<String> requestedWords = entityNameWords(path);
        for (ResourceLocation location : ForgeRegistries.ENTITIES.getKeys()) {
            EntityEntry entry = ForgeRegistries.ENTITIES.getValue(location);
            if (!matchesSummonType(entry, livingSummon)) continue;
            if (requestedWords.equals(entityNameWords(location.getResourcePath()))) return entry;
            if (requestedWords.equals(entityNameWords(entry.getEntityClass().getSimpleName()))) return entry;
        }
        for (ResourceLocation location : ForgeRegistries.ENTITIES.getKeys()) {
            if (!location.getResourcePath().toLowerCase(Locale.ROOT).contains(path)) continue;
            EntityEntry entry = ForgeRegistries.ENTITIES.getValue(location);
            if (matchesSummonType(entry, livingSummon)) return entry;
        }
        return null;
    }

    private static Set<String> entityNameWords(String value) {
        if (value == null) return Collections.emptySet();
        String words = value.replaceAll("([a-z])([A-Z])", "$1 $2")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
        if (words.startsWith("entity ")) words = words.substring("entity ".length());
        Set<String> result = new HashSet<>();
        if (!words.isEmpty()) Collections.addAll(result, words.split("\\s+"));
        return result;
    }

    private static boolean matchesSummonType(@Nullable EntityEntry entry, boolean livingSummon) {
        if (entry == null || entry.getEntityClass() == null) return false;
        Class<? extends Entity> entityClass = entry.getEntityClass();
        return livingSummon ? EntityLiving.class.isAssignableFrom(entityClass)
                : !EntityLivingBase.class.isAssignableFrom(entityClass);
    }

    private static BlockPos findSummonPosition(World world, Entity summon, Entity target, SpellParams spell) {
        if (spell != null && spell.processingTargetedBlocks && spell.shape != null
                && shape_surround.equalsIgnoreCase(spell.shape.val()) && spell.ray != null
                && spell.ray.typeOfHit == RayTraceResult.Type.BLOCK && spell.ray.getBlockPos() != null) {
            BlockPos support = spell.ray.getBlockPos();
            BlockPos feet = support.up();
            if (!world.isBlockLoaded(support) || !world.isBlockLoaded(feet)) return null;
            IBlockState floor = world.getBlockState(support);
            if (!floor.getMaterial().blocksMovement() || floor.getMaterial().isLiquid()
                    || floor.getCollisionBoundingBox(world, support) == null) return null;
            double halfWidth = Math.max(0.1D, summon.width * 0.5D);
            AxisAlignedBB box = new AxisAlignedBB(feet.getX() + 0.5D - halfWidth, feet.getY(),
                    feet.getZ() + 0.5D - halfWidth, feet.getX() + 0.5D + halfWidth,
                    feet.getY() + summon.height, feet.getZ() + 0.5D + halfWidth);
            if (!world.isBlockLoaded(new BlockPos(box.minX, box.minY, box.minZ))
                    || !world.isBlockLoaded(new BlockPos(box.maxX, box.maxY, box.maxZ))
                    || world.containsAnyLiquid(box) || !world.getCollisionBoxes(summon, box).isEmpty()) return null;
            return feet;
        }
        return target == null ? null
                : BlockUtils.findNearbyFloorSpace(target, (int) (2 + spell.range.num() / 10), 4);
    }

    private static boolean isNumber(String value) {
        try { Float.parseFloat(value); return true; }
        catch (RuntimeException ignored) { return false; }
    }

    private static void reportSuppressedCast(@Nullable EntityLivingBase caster, @Nullable String original) {
        // Delayed, array, projectile and inscription rechecks can happen often;
        // feedback is limited to a directly submitted chat chant.
        if (caster instanceof EntityPlayer && original != null) {
            caster.sendMessage(new net.minecraft.util.text.TextComponentString(
                    "The Silence or a protected field suppresses this chant."));
        }
    }

    private static boolean isWizardTraderChant(List<String> words) {
        boolean mentionsWizard = words.contains("wizard") || words.contains("wizards");
        boolean mentionsTrader = words.contains("trader") || words.contains("traders");
        return mentionsWizard && mentionsTrader
                && (words.contains("summon") || words.contains("ritual"));
    }

    private static boolean hasOffFxCommand(List<String> words) {
        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i);
            if (!word.equalsIgnoreCase("fx") && !word.equalsIgnoreCase("effects")
                    && !word.equalsIgnoreCase("particles")) continue;
            if (i > 0 && isFxDisableWord(words.get(i - 1))) return true;
            if (i + 1 < words.size() && isFxDisableWord(words.get(i + 1))) return true;
        }
        return false;
    }

    /** Applies the item edit once, independently of the ordered power parser. */
    private static boolean applyShapeAdjustment(List<String> words, @Nullable EntityLivingBase caster,
                                                @Nullable String original) {
        if (!(caster instanceof EntityPlayer) || original == null || words == null) return false;
        int adjustIndex = -1;
        for (int i = 0; i + 1 < words.size(); i++) {
            if ("shape".equalsIgnoreCase(words.get(i))
                    && findInSmart(words.get(i + 1), shape_adjust)) {
                adjustIndex = i;
                break;
            }
        }
        if (adjustIndex < 0) return false;

        EntityPlayer player = (EntityPlayer) caster;
        // getInHands prefers the main hand and only falls back to offhand when
        // the main hand is empty. It never searches the hotbar or inventory.
        ItemStack stack = Thief.getInHands(player);
        if (stack == null || stack.isEmpty()) {
            Aterna.messageBar(player, "Hold the inscribed item you want to adjust.");
            return true;
        }

        int commandEnd = words.size();
        for (int i = adjustIndex + 2; i < words.size(); i++) {
            if ("shape".equalsIgnoreCase(words.get(i)) && i + 1 < words.size()) {
                commandEnd = i;
                break;
            }
        }

        int conditionIndex = -1;
        int parameterIndex = -1;
        for (int i = adjustIndex + 2; i < commandEnd; i++) {
            String word = words.get(i);
            if ("condition".equalsIgnoreCase(word)) conditionIndex = i;
            if ("parameter".equalsIgnoreCase(word)) parameterIndex = i;
        }

        String condition = "";
        boolean addCondition = conditionIndex >= 0 && conditionIndex > adjustIndex + 2
                && findIn(words.get(conditionIndex - 1), "add set");
        if (addCondition) {
            String[] conditionWords = words.subList(conditionIndex + 1, commandEnd).toArray(new String[0]);
            condition = findWithin(conditions, "", conditionWords);
            if (condition.isEmpty()) {
                Aterna.messageBar(player, "Specify a condition to add, such as 'on use' or 'on hit'.");
                return true;
            }
            if (stack.getItem() instanceof IInscribed
                    && !((IInscribed) stack.getItem()).applyConditions()) {
                Aterna.messageBar(player, "This item cannot store chanting conditions.");
                return true;
            }
            if (!SpellcastingHandler.checkCondition(stack, condition)) {
                Aterna.messageBar(player, "This item does not support that condition.");
                return true;
            }
        }

        boolean addParameter = parameterIndex >= 0 && parameterIndex > adjustIndex + 2
                && findIn(words.get(parameterIndex - 1), "add set");
        float parameterValue = Float.NaN;
        if (addParameter) {
            for (int i = parameterIndex + 1; i < commandEnd; i++) {
                try {
                    parameterValue = Float.parseFloat(words.get(i));
                    break;
                } catch (NumberFormatException ignored) {
                    // A multiword parameter phrase may precede its numeric value.
                }
            }
            if (Float.isNaN(parameterValue) || Float.isInfinite(parameterValue)) {
                Aterna.messageBar(player, "Specify a numeric parameter value.");
                return true;
            }
            if (stack.getItem() instanceof IInscribed
                    && !((IInscribed) stack.getItem()).applyParameters()) {
                Aterna.messageBar(player, "This item cannot store chanting parameters.");
                return true;
            }
        }

        if (addCondition) {
            ItemStack reagent = Thief.getItem(player, item -> item.getItem() == TalesItems.chanting_stone,
                    new ItemStack(TalesItems.chanting_stone));
            if (reagent == null) {
                Aterna.messageBar(player, "You need one Chanting Stone in inventory!");
                return true;
            }
            if (!player.world.isRemote) reagent.shrink(1);
        }

        if (addCondition || addParameter) {
            NBTTagCompound tag = getOrCreateTagCompound(stack);
            if (addCondition) tag.setString("condition", condition);
            if (addParameter) {
                if (parameterValue == 0.0F) tag.removeTag("parameter");
                else tag.setFloat("parameter", parameterValue);
            }
            attachShapeAdjustmentVisual(player, words);
            return true;
        }

        Aterna.messageBar(player, "Use 'shape adjust, add condition ...' or 'shape adjust, add parameter <number>'.");
        return true;
    }

    private static void attachShapeAdjustmentVisual(EntityPlayer player, List<String> words) {
        SpellParams visual = new SpellParams();
        visual.world = player.world;
        visual.focal = player;
        visual.target = player;
        visual.originalWords = new ArrayList<>(words);
        visual.element = getChantElement(words, Element.MAGIC);
        visual.hasEffects = !hasOffFxCommand(words);
        attachCastingVisual(player.world, player, visual);
    }

    private static boolean isFxDisableWord(String word) {
        return word.equalsIgnoreCase("off") || word.equalsIgnoreCase("disable")
                || word.equalsIgnoreCase("remove");
    }

    private static int findDelayIndex(List<String> words) {
        for (int i = 0; i < words.size(); i++) {
            if (findInSmart(words.get(i), par_delay) && i + 1 < words.size()) {
                if (getFloat(words.get(i + 1), 0.0F) > 0.0F) return i;
            }
        }
        return -1;
    }

    private static boolean isCropFarmChant(List<String> words, int delayIndex) {
        if (delayIndex < 0 || !hasChantParameter(words, "lifetime")) return false;

        String lastShape = "";
        for (int i = 0; i + 1 < words.size(); i++) {
            if ("shape".equalsIgnoreCase(words.get(i))) lastShape = words.get(i + 1);
        }
        if (!"zone".equalsIgnoreCase(lastShape)) return false;

        boolean growsBeforeDelay = false;
        for (int i = 0; i < delayIndex; i++) {
            if ("grow".equalsIgnoreCase(words.get(i))) {
                growsBeforeDelay = true;
                break;
            }
        }
        if (!growsBeforeDelay) return false;

        for (ChantingCodex.Feature feature : ChantingCodex.getAllFeatures()) {
            if (feature.category != ChantingCodex.Category.POWERS
                    || feature.match != ChantingCodex.Match.POWER
                    || "powers.grow".equals(feature.id) || "powers.harvest".equals(feature.id)) continue;
            for (String alias : feature.aliases) {
                if (containsChantPhrase(words, alias)) return false;
            }
        }

        for (int i = delayIndex + 2; i < words.size(); i++) {
            if ("harvest".equalsIgnoreCase(words.get(i))) return true;
        }
        return false;
    }

    private static boolean containsChantPhrase(List<String> words, String phrase) {
        String[] phraseWords = phrase.toLowerCase(Locale.ROOT).split(" ");
        for (int i = 0; i + phraseWords.length <= words.size(); i++) {
            boolean matches = true;
            for (int j = 0; j < phraseWords.length; j++) {
                if (!phraseWords[j].equalsIgnoreCase(words.get(i + j))) {
                    matches = false;
                    break;
                }
            }
            if (matches) return true;
        }
        return false;
    }

    private static boolean isZoneArrayChant(List<String> words) {
        boolean hasArray = false;
        boolean hasZone = false;
        for (int i = 0; i + 1 < words.size(); i++) {
            if (!"shape".equalsIgnoreCase(words.get(i))) continue;
            String shape = words.get(i + 1);
            if ("array".equalsIgnoreCase(shape)) hasArray = true;
            if ("zone".equalsIgnoreCase(shape)) hasZone = true;
        }
        return hasArray && hasZone;
    }

    private static boolean hasChantParameter(List<String> words, String name) {
        for (String word : words) {
            if (name.equalsIgnoreCase(word)) return true;
        }
        return false;
    }

    private static float getLastChantNumber(List<String> words, String name, float defaultValue) {
        float value = defaultValue;
        for (int i = 0; i + 1 < words.size(); i++) {
            if (!name.equalsIgnoreCase(words.get(i))) continue;
            try {
                value = Float.parseFloat(words.get(i + 1));
            } catch (NumberFormatException ignored) {
                // Keep the last valid value, matching the parameter parser.
            }
        }
        return value;
    }

    private static void startCropFarm(World world, Entity focal, @Nullable EntityLivingBase caster,
                                      List<String> words, int delayIndex) {
        if (caster == null) return;

        int range = Math.max(1, Math.round(getLastChantNumber(words, "range", 12.0F)));
        RayTraceResult hit = rayTraceChantBlock(world, focal, range);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            if (!world.isRemote && caster instanceof EntityPlayer) {
                caster.sendMessage(new net.minecraft.util.text.TextComponentString(
                        "Aim at the farmland area to start crop automation."));
            }
            return;
        }

        BlockPos center = hit.getBlockPos();
        int radius = Math.max(1, Math.min(16,
                Math.round(getLastChantNumber(words, "size", 2.0F))));
        float delaySeconds = Math.max(0.05F, getFloat(words.get(delayIndex + 1), 10.0F));
        int intervalTicks = Math.max(1, Solver.asTicks(delaySeconds));
        float lifetimeSeconds = getLastChantNumber(words, "lifetime", -1.0F);
        int lifetimeTicks = lifetimeSeconds < 0 ? -1 : Solver.asTicks(Math.max(1.0F, lifetimeSeconds));
        boolean visualsEnabled = !hasOffFxCommand(words);

        if (!world.isRemote) {
            EntityCropFarm farm = new EntityCropFarm(world);
            farm.configure(caster, center, radius, intervalTicks, lifetimeTicks, visualsEnabled,
                    containsChantPhrase(words, "second voice"));
            Tenebria.create(world, farm);
            if (caster instanceof EntityPlayer) {
                caster.sendMessage(new net.minecraft.util.text.TextComponentString(
                        "Crop automation started. Sneak and right-click its circle with a wand to stop it."));
            }
        }

        if (visualsEnabled) {
            caster.playSound(WizardrySounds.BLOCK_ARCANE_WORKBENCH_SPELLBIND,
                    0.4F, 1.2F + Solver.randFloat(-0.2F, 0.4F));
        }
    }

    private static void startZoneArray(World world, Entity focal, @Nullable EntityLivingBase caster,
                                       List<String> words, int delayIndex) {
        if (caster == null || world.isRemote) return;

        int range = Math.max(1, Math.round(getLastChantNumber(words, "range", 12.0F)));
        RayTraceResult hit = rayTraceChantBlock(world, focal, range);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            if (caster instanceof EntityPlayer) {
                caster.sendMessage(new net.minecraft.util.text.TextComponentString(
                        "Aim at the block area where the zone array should repeat."));
            }
            return;
        }

        BlockPos center = hit.getBlockPos();
        int radius = Math.max(1, Math.min(16,
                Math.round(getLastChantNumber(words, "size", 2.0F))));
        float delaySeconds = delayIndex >= 0 ? Math.max(0.0F,
                getFloat(words.get(delayIndex + 1), 0.0F)) : 0.0F;
        int intervalTicks = delaySeconds > 0.0F ? Math.max(1, Solver.asTicks(delaySeconds)) : 5;
        float lifetimeSeconds = getLastChantNumber(words, "lifetime", 5.0F);
        int lifetimeTicks = lifetimeSeconds < 0.0F ? -1
                : Solver.asTicks(Math.max(1.0F, lifetimeSeconds));
        boolean visualsEnabled = !hasOffFxCommand(words);

        double castCost = Math.max(1.0D, focal.getDistance(center.getX() + 0.5D,
                center.getY() + 0.5D, center.getZ() + 0.5D));
        if (!useMana(focal, castCost)) return;

        List<String> pulseWords = removeArrayAndDelayParameters(words);
        EntityZoneArray zoneArray = new EntityZoneArray(world);
        Element circleElement = getChantElement(words, Element.SORCERY);
        zoneArray.configure(caster, center, radius, intervalTicks, lifetimeTicks, visualsEnabled,
                circleElement, pulseWords);
        Tenebria.create(world, zoneArray);

        if (visualsEnabled) {
            world.playSound(null, center, WizardrySounds.BLOCK_ARCANE_WORKBENCH_SPELLBIND,
                    SoundCategory.PLAYERS, 0.4F, 1.2F + Solver.randFloat(-0.2F, 0.4F));
        }
    }

    private static List<String> removeArrayAndDelayParameters(List<String> words) {
        List<String> result = new ArrayList<>();
        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i);
            if ("shape".equalsIgnoreCase(word) && i + 1 < words.size()
                    && "array".equalsIgnoreCase(words.get(i + 1))) {
                i++;
            } else if (findInSmart(word, par_delay) && i + 1 < words.size()) {
                i++;
            } else {
                result.add(word);
            }
        }
        return result;
    }

    public static int stopCasting(String[] spell, int spellIndex) {
        for (int i = spellIndex; i < spell.length; i++) {
            String next = getWord(spell, i, 1), word = spell[i];
            if (findIn(word, "new") && findIn(next, "spell")) {
                if (i + 2 < spell.length) return i + 2;
            }
        }
        return -1;
    }

    public static void shaping(@Nullable EntityLivingBase caster, SpellParams m) {
        String shape = m.shape.val();
        World world = m.world;
        String word = m.keys.get("word");
        String next = m.keys.get("next");
        String next2 = m.keys.get("next2");
        String next3 = m.keys.get("next3");
        String next4 = m.keys.get("next4");
        List<String> set = m.set;
        if (set == null) return;
        if (m.pos == null) {
            if (!m.isRay)
                m.pos = m.focal.getPositionVector();
            else return;
        }

        double dist = m.pos.distanceTo(m.focal.getPositionVector());
        BlockPos pos = new BlockPos(m.pos);

        int dynamicLifetime = m.lifetime.num() < 0 ? -1 : Solver.asTicks(m.lifetime.num());

        // Surround selects a one-block-wide ring of exposed ground around the
        // entity under the crosshair. The entity's footprint is deliberately
        // excluded, so Ignite and other block powers never affect its standing
        // position. The selected surfaces are then passed through the same
        // ordinary block-power execution path used by Zone.
        if (findIn(shape, shape_surround) && !m.surroundResolved
                && "shape".equalsIgnoreCase(word)) {
            m.surroundResolved = true;
            if (m.target == null || m.target.isDead) {
                m.stopCast = true;
                return;
            }
            int ringDistance = m.wasParameterSpecified("size")
                    ? Math.max(1, Math.min(16, Math.round(m.size.num()))) : 1;
            List<BlockPos> ring = collectSurroundBlocks(world, m.target, ringDistance);
            if (ring.isEmpty()) {
                m.stopCast = true;
                return;
            }
            m.targetedBlocks = ring;
            m.castingTargeting = TARGET_BLOCKS;
        }

        // A projectile shape defers the remaining chant until the arrow hits.
        if (findInSmart(shape, shape_projectile)) {
            m.set.remove("shape");
            m.set.remove("projectile");
            m.stopCast = true;
            if (caster == null || world.isRemote) return;

            List<String> arrowWords = new ArrayList<>(set);
            arrowWords.remove("shape");
            arrowWords.remove("projectile");
            if (!useMana(m.focal, Math.max(1.0F, m.potency.num() * m.potency.num()), true)) return;

            EntityChantingArrow arrow = new EntityChantingArrow(world, arrowWords);
            arrow.setElement(m.element);
            int projectileLifetime = dynamicLifetime < 1 ? 100 : dynamicLifetime;
            arrow.setLifetime(projectileLifetime);
            arrow.setDamageMultiplier(m.potency.num());
            arrow.setCaster(caster);
            // Match Electroblob's Wizardry SpellProjectile fallback speed for
            // no-gravity projectiles: 1.5 blocks/tick. EntityCustomArrow.aim
            // applies its historical 1.5 multiplier internally.
            arrow.aim(caster, 1.0F);
            Tenebria.create(world, arrow);
            return;
        }

        // ? Area
        if (findIn(shape, shape_area)) {
            // Area selects a set of targets here. The follow-up execution for
            // each selected target must retain an explicit entity shape;
            // removing only "area" left a dangling "shape" token, which made
            // SpellParams fall back to its default "me" shape and cast powers
            // such as knockback on the caster instead of the selected target.
            for (int i = 0; i + 1 < m.set.size(); i++) {
                if ("shape".equalsIgnoreCase(m.set.get(i))
                        && shape_area.equalsIgnoreCase(m.set.get(i + 1))) {
                    m.set.set(i + 1, "entity");
                    break;
                }
            }
            EntityCircleAreaOnceCast entity = new EntityCircleAreaOnceCast(world, set);
            entity.setLocation(m.element.func_176610_l());
            entity.setSpellEffectsEnabled(m.hasEffects);
            entity.setCaster(caster);
            if (m.canAlly) entity.onlyAllies();
            entity.filter = m.filter;
            entity.setTargetCondition(m.condition);
            entity.words = m.set;
            entity.setLifetime(Solver.asTicks(1));
            entity.setPositionAndRotation(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, m.focal.rotationYaw, m.focal.rotationPitch);
            // The area shape's size parameter is its radius, while the entity
            // width is a diameter used by its renderer and target scan.
            entity.setSizeMultiplier(Math.max(1.0F, m.size.num() * 2.0F));
            if (m.isServer && caster instanceof EntityPlayer) {
                MagicalLoad.Assessment resourceAssessment = MagicalLoad.assessArea(caster, m.set, m,
                        entity.countEligibleTargets(areaTarget -> !ChantingSuppression.blocksCast(world, caster,
                                areaTarget, pos, m.set, false)));
                if (!resourceAssessment.allowed) {
                    MagicalLoad.reject(caster, resourceAssessment);
                    m.stopCast = true;
                    return;
                }
                if (!useMana(m.focal, dist)) {
                    m.stopCast = true;
                    return;
                }
                MagicalLoad.commitArea(caster, resourceAssessment, entity);
            } else if (!useMana(m.focal, dist)) {
                m.stopCast = true;
                return;
            }
            Tenebria.create(world, entity);
            m.stopCast = true;
            return;
        }

        // Zone shapes select the ground surface in a horizontal circle.
        // A chant containing Break extends its selected blocks downward by size.
        if (findInSmart(shape, shape_zone)) {
            BlockPos center = m.ray != null && m.ray.typeOfHit == RayTraceResult.Type.BLOCK
                    ? m.ray.getBlockPos() : pos;
            float zoneSize = m.size.num();
            if (m.originalWords != null && hasChantParameter(m.originalWords, "size")) {
                zoneSize = getLastChantNumber(m.originalWords, "size", zoneSize);
                if (caster instanceof EntityPlayer && Race.is(caster, Race.dragonborn)) zoneSize *= 2.0F;
            }
            int radius = Math.max(1, Math.min(16, (int) zoneSize));
            int excavationDepth = Math.max(1, Math.min(40, (int) zoneSize));
            // `set` is a progressively consumed list: when the loop reaches
            // the final power token, that token has already been removed.
            // Check the active word as well so Break still gets its full volume.
            String activeWord = m.keys == null ? "" : m.keys.get("word");
            boolean excavationPower = "break".equalsIgnoreCase(activeWord);
            for (String chantWord : set) {
                if ("break".equalsIgnoreCase(chantWord.trim())) {
                    excavationPower = true;
                    break;
                }
            }
            List<BlockPos> blocks = new ArrayList<>();
            Set<BlockPos> uniqueBlocks = new LinkedHashSet<>();
            boolean liquidPower = findIn(word, "freeze vaporize");
            for (String chantWord : set) {
                if (findIn(chantWord, "freeze vaporize")) {
                    liquidPower = true;
                    break;
                }
            }
            EnumFacing hitFace = m.ray != null && m.ray.typeOfHit == RayTraceResult.Type.BLOCK
                    ? m.ray.sideHit : null;
            boolean faceZone = !excavationPower && hitFace != null && hitFace != EnumFacing.UP;
            if (faceZone) {
                // A Zone is a disk of exposed blocks on the face that was
                // actually aimed at. The old X/Z-column scan always selected
                // top surfaces, so aiming at a wall produced thin horizontal
                // rows instead of a patch across that wall.
                collectFaceZone(world, center, hitFace, radius, uniqueBlocks);
            } else {
                for (int x = -radius; x <= radius; x++) {
                    for (int z = -radius; z <= radius; z++) {
                        if (x * x + z * z > radius * radius) continue;
                        BlockPos column = center.add(x, 0, z);
                        if (!world.isBlockLoaded(column)) continue;
                        int maxSurfaceY = Math.min(world.getActualHeight() - 1, center.getY() + 2);
                        int verticalReach = excavationPower
                                ? excavationDepth : Math.max(3, Math.min(8, radius));
                        int minSurfaceY = Math.max(0, center.getY() - verticalReach);
                        BlockPos selectedSurface = null;
                        for (int y = maxSurfaceY; y >= minSurfaceY; y--) {
                            BlockPos surface = new BlockPos(column.getX(), y, column.getZ());
                            IBlockState surfaceState = world.getBlockState(surface);
                            Material surfaceMaterial = surfaceState.getMaterial();
                            if (surfaceMaterial.blocksMovement() || surfaceMaterial.isLiquid()
                                    || surfaceState.getBlock().isLeaves(surfaceState, world, surface)) {
                                selectedSurface = surface;
                                break;
                            }
                        }

                        if (selectedSurface != null) {
                            if (excavationPower) {
                                int bottomY = Math.max(0, selectedSurface.getY() - excavationDepth + 1);
                                // Add lower layers first and skip air in the selected column.
                                for (int y = bottomY; y <= selectedSurface.getY()
                                        && uniqueBlocks.size() < 32768; y++) {
                                    BlockPos blockPos = new BlockPos(column.getX(), y, column.getZ());
                                    if (world.isBlockLoaded(blockPos) && !world.isAirBlock(blockPos)) {
                                        uniqueBlocks.add(blockPos);
                                    }
                                }
                            } else {
                                uniqueBlocks.add(selectedSurface);
                            }
                        }

                        // On an upward-facing ground Zone, liquid powers also
                        // include liquids beneath the selected surface.
                        if (liquidPower) {
                            int maxY = Math.min(world.getActualHeight() - 1, 255);
                            for (int y = 0; y <= maxY && uniqueBlocks.size() < 32768; y++) {
                                BlockPos blockPos = new BlockPos(column.getX(), y, column.getZ());
                                if (world.getBlockState(blockPos).getMaterial().isLiquid()) uniqueBlocks.add(blockPos);
                            }
                        }
                    }
                }
            }
            blocks.addAll(uniqueBlocks);
            m.targetedBlocks = blocks;
            m.castingTargeting = TARGET_BLOCKS;
        }

        // ? Array
        if (findIn(shape, shape_array) && useMana(m.focal, dist)) {
            m.set.remove(shape);
            EntityCircleArray entity = new EntityCircleArray(world, set);
            if (m.wasParameterSpecified("interval")) {
                entity.setIntervalTicks(Math.max(1, Math.min(1200, (int) m.interval.num())));
            }
            entity.setLocation(m.element.func_176610_l());
            entity.hasOwner = m.hasOwner;
            entity.setSealOwner(m.sealOwner);
            entity.setCaster(caster);
            if (m.canAlly) entity.onlyAllies();
            entity.filter = m.filter;
            entity.words = m.set;
            entity.setLifetime(dynamicLifetime);
            entity.setPositionAndRotation(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, m.focal.rotationYaw, m.focal.rotationPitch);
            entity.setSizeMultiplier((m.size.num()));
            Tenebria.create(world, entity);
            m.stopCast = true;
            return;
        }

        // ? Sigil
        if (findIn(shape, shape_sigil) && useMana(m.focal, dist)) {
            m.set.remove(shape);
            EntityCustomSigil entity = new EntityCustomSigil(world, set);
            entity.setLocation(m.element.func_176610_l());
            entity.hasOwner = m.hasOwner;
            entity.setSealOwner(m.sealOwner);
            entity.setCaster(caster);
            entity.setLifetime(dynamicLifetime);
            if (m.canAlly) entity.onlyAllies();
            entity.filter = m.filter;
            entity.words = m.set;
            entity.setPositionAndRotation(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, m.focal.rotationYaw, m.focal.rotationPitch);
            entity.setSizeMultiplier(m.size.num());
            if (world.getEntitiesWithinAABB(entity.getClass(), entity.getEntityBoundingBox()).isEmpty())
                Tenebria.create(world, entity);
            m.stopCast = true;
            return;
        }

        Number number = getInteger(next, Integer.MAX_VALUE);
        if (number.floatValue() == Integer.MAX_VALUE) number = 0;

        // ? Inscribe
        if (findInSmart(shape, shape_inscribe) && caster instanceof EntityPlayer && m.original != null) {
            ItemStack stack = Thief.getInHands((EntityPlayer) caster);
            if (stack == null) return;

            ItemStack reagent = Thief.getItem((EntityPlayer) caster, p -> p.getItem() == TalesItems.chanting_stone,
                    new ItemStack(TalesItems.chanting_stone));
            if (reagent == null) {
                m.stopCast = true;
                Aterna.messageBar((EntityPlayer) caster, "You need one Chanting Stone in inventory!");
                return;
            }
            reagent.shrink(1);

            NBTTagCompound tag = getOrCreateTagCompound(stack);
            if (stack.getItem() instanceof ISpellCastingItem) {
                int id = getChosenSpellIndex(stack);
                tag.setString("spell" + id, m.original);
            } else {
                tag.setString("spell", m.original);
            }

            if ((m.sealOwner || containsChantPhrase(set, "seal owner")) && caster instanceof EntityPlayer) {
                tag.setUniqueId("wizardry_tales_seal_owner", caster.getUniqueID());
            } else {
                tag.removeTag("wizardry_tales_seal_owner");
            }

            if (containsAny(set, Lists.newArrayList("hide", "hidden"))) {
                tag.setBoolean("hidden", true);
            }

            m.stopCast = true;
            return;
        }

        // ? Adjust
        if (findInSmart(shape, shape_adjust) && caster instanceof EntityPlayer && m.original != null &&
                findIn(m.keys.get("previous"), "add set")
                && (findIn(word, "parameter") || findIn(word, "condition"))) {
            if (findIn(word, "parameter")) {
                ItemStack stack = Thief.getInHands((EntityPlayer) caster, (s -> !(s.getItem() instanceof IInscribed) || (s.getItem() instanceof IInscribed && ((IInscribed) s.getItem()).applyParameters())));
                if (stack == null) return;
                NBTTagCompound tag = getOrCreateTagCompound(stack);
                if ((number.intValue() == 0 && tag.hasKey("parameter"))) tag.removeTag("parameter");
                else tag.setFloat("parameter", number.floatValue());

                return;
            }

            if (findIn(word, "condition")) {
                try {
                    set.remove("add");
                    set.remove("condition");
                } catch (Exception ignore) {
                }
                ItemStack stack = Thief.getInHands((EntityPlayer) caster, (s -> !(s.getItem() instanceof IInscribed) || (s.getItem() instanceof IInscribed && ((IInscribed) s.getItem()).applyConditions())));
                if (stack == null) return;
                ItemStack reagent = Thief.getItem((EntityPlayer) caster, p -> p.getItem() == TalesItems.chanting_stone,
                        new ItemStack(TalesItems.chanting_stone));
                if (reagent == null) {
                    Aterna.messageBar((EntityPlayer) caster, "You need one Chanting Stone in inventory!");
                    return;
                }
                reagent.shrink(1);
                String condition = findWithin(conditions, "", next, next2, next3, next4);
                if (!condition.isEmpty() && SpellcastingHandler.checkCondition(stack, condition)) {
                    NBTTagCompound tag = getOrCreateTagCompound(stack);
                    tag.setString("condition", condition);
                }

            }
        }

        // ? Finds nearest entity.
        if (findIn(shape, shape_nearest)) {
            double radius = m.range.num();
            List<Entity> targets = EntityUtils.getEntitiesWithinRadius(radius, m.focal.posX, m.focal.posY, m.focal.posZ, world, Entity.class);
            if (targets.isEmpty()) return;
            // Sort by distance from the origin for consistency in ordering for spells with a limit
            targets.sort(Comparator.comparingDouble(e -> e.getDistanceSq(m.focal.posX, m.focal.posY, m.focal.posZ)));
            if (caster != null) {
                targets.removeIf(e -> (AllyDesignationSystem.isAllied(caster, (EntityLivingBase) e) && !m.canAlly));
                targets.removeIf(e -> e == caster);
            }
            m.target = targets.get(0);
            m.isRay = true;
            m.castingTargeting = TARGET_ENTITIES;
        }
    }

    /** Collects the first exposed block on each cell of a disk aligned to a hit face. */
    private static void collectFaceZone(World world, BlockPos center, EnumFacing face, int radius,
                                        Set<BlockPos> selected) {
        int ux, uy, uz, vx, vy, vz;
        switch (face.getAxis()) {
            case X:
                ux = 0; uy = 0; uz = 1;
                vx = 0; vy = 1; vz = 0;
                break;
            case Y:
                ux = 1; uy = 0; uz = 0;
                vx = 0; vy = 0; vz = 1;
                break;
            case Z:
            default:
                ux = 1; uy = 0; uz = 0;
                vx = 0; vy = 1; vz = 0;
                break;
        }

        int nx = face.getDirectionVec().getX();
        int ny = face.getDirectionVec().getY();
        int nz = face.getDirectionVec().getZ();
        // A small depth tolerance lets the selected patch follow uneven rock
        // without turning the surface Zone into a large volume selection.
        int depth = Math.max(2, Math.min(4, radius));
        for (int u = -radius; u <= radius && selected.size() < 32768; u++) {
            for (int v = -radius; v <= radius && selected.size() < 32768; v++) {
                if (u * u + v * v > radius * radius) continue;
                for (int d = depth; d >= -depth; d--) {
                    BlockPos candidate = center.add(ux * u + vx * v + nx * d,
                            uy * u + vy * v + ny * d, uz * u + vz * v + nz * d);
                    if (!world.isBlockLoaded(candidate)) break;
                    IBlockState state = world.getBlockState(candidate);
                    Material material = state.getMaterial();
                    if (material.blocksMovement() || material.isLiquid()
                            || state.getBlock().isLeaves(state, world, candidate)) {
                        selected.add(candidate);
                        break;
                    }
                }
            }
        }
    }

    /** Selects a single perimeter of exposed ground, leaving the target's footprint untouched. */
    private static List<BlockPos> collectSurroundBlocks(World world, Entity target, int ringDistance) {
        if (world == null || target == null) return Collections.emptyList();
        AxisAlignedBB box = target.getEntityBoundingBox();
        int minX = (int) Math.floor(box.minX + 1.0E-4D);
        int maxX = (int) Math.floor(box.maxX - 1.0E-4D);
        int minZ = (int) Math.floor(box.minZ + 1.0E-4D);
        int maxZ = (int) Math.floor(box.maxZ - 1.0E-4D);
        int baseY = (int) Math.floor(box.minY + 1.0E-4D) - 1;
        int outerMinX = minX - ringDistance;
        int outerMaxX = maxX + ringDistance;
        int outerMinZ = minZ - ringDistance;
        int outerMaxZ = maxZ + ringDistance;
        Set<BlockPos> selected = new LinkedHashSet<>();

        for (int x = outerMinX; x <= outerMaxX; x++) {
            for (int z = outerMinZ; z <= outerMaxZ; z++) {
                boolean perimeter = x == outerMinX || x == outerMaxX
                        || z == outerMinZ || z == outerMaxZ;
                boolean insideTarget = x >= minX && x <= maxX && z >= minZ && z <= maxZ;
                if (!perimeter || insideTarget) continue;

                for (int y = baseY; y >= Math.max(0, baseY - 5); y--) {
                    BlockPos support = new BlockPos(x, y, z);
                    if (!world.isBlockLoaded(support)) break;
                    IBlockState state = world.getBlockState(support);
                    if (!state.getMaterial().blocksMovement() || state.getMaterial().isLiquid()) continue;
                    selected.add(support.toImmutable());
                    break;
                }
            }
        }
        return new ArrayList<>(selected);
    }

    public static void raycast(World world, @Nullable EntityLivingBase caster, String shape, SpellParams m) {
        // Keep the first legitimate crosshair selection stable while the chant
        // words continue to parse. This is especially important when a focus
        // teleport moves the target out of sight before a later delayed action.
        if ((findIn(shape, shape_entity) || findIn(shape, shape_surround)) && m.entityTargetAcquired
                && m.target != null && !m.target.isDead) {
            m.ray = new RayTraceResult(m.target);
            m.pos = m.target.getPositionVector();
            m.isRay = true;
            m.castingTargeting = TARGET_ENTITIES;
            return;
        }
        if ((findIn(shape, shape_block) || findInSmart(shape, shape_zone)) && m.blockImpactAcquired
                && m.ray != null && m.ray.typeOfHit == RayTraceResult.Type.BLOCK) {
            BlockPos impact = m.ray.getBlockPos();
            m.pos = new Vec3d(beamFreezeUsesHitBlock(m) || m.ray.sideHit == null
                    ? impact : impact.offset(m.ray.sideHit));
            m.isRay = true;
            m.castingTargeting = TARGET_BLOCKS;
            return;
        }
        m.ray = null;
        // ? Raycast Entity
        if (findIn(shape, shape_entity) || findIn(shape, shape_surround)) {
            boolean finalCanAlly = m.canAlly;
            String activePower = m.keys == null ? "" : m.keys.get("word");
            final boolean inspectOrManipulate = "telepathy".equalsIgnoreCase(activePower)
                    || "telekinesis".equalsIgnoreCase(activePower)
                    || (m.set != null && m.set.stream().anyMatch(token -> "telepathy".equalsIgnoreCase(token)
                    || "telekinesis".equalsIgnoreCase(token)));
            final boolean stasisTargeting = "stasis".equalsIgnoreCase(activePower)
                    || (m.set != null && m.set.stream().anyMatch(token -> "stasis".equalsIgnoreCase(token)));
            final boolean knockbackTargeting = "knockback".equalsIgnoreCase(activePower)
                    || (m.set != null && m.set.stream().anyMatch(token -> "knockback".equalsIgnoreCase(token)));
            final boolean disarmTntTargeting = "disarm".equalsIgnoreCase(activePower)
                    || (m.set != null && m.set.stream().anyMatch(token -> "disarm".equalsIgnoreCase(token)));
            final boolean undoMagicTargeting = containsUndoMagicCommand(m.originalWords);
            RayTraceResult ray;
            if (isSizeChant(m)) {
                ray = rayTraceSizeTarget(world, m.focal, caster,
                        m.range.num() + ChantPower.growthChantRangeBonus(m.focal), finalCanAlly);
            } else {
                ray = rayTraceChantEntity(world, m.focal,
                        m.range.num() + ChantPower.growthChantRangeBonus(m.focal),
                        e -> {
                            if (e == caster || e == m.focal) {
                                return true;
                            }
                            // Arrays, sigils, and forcefields are non-living entities.
                            // Ordinary Chanting rays exclude those, so explicitly let
                            // Undo Magic select them before the action is dispatched.
                            if (undoMagicTargeting && isMagicalConstruct(e)) {
                                return e.isInvisible();
                            }
                            // Telepathy and Telekinesis can target non-living entities too,
                            // but never reveal or select an invisible target through the
                            // ordinary crosshair ray.
                            if (stasisTargeting) {
                                return e instanceof EntityPlayer || e.isInvisible()
                                        || (e instanceof EntityLivingBase && ((EntityLivingBase) e).deathTime > 0);
                            }
                            if (inspectOrManipulate) {
                                return e.isInvisible() || (e instanceof EntityLivingBase
                                        && ((EntityLivingBase) e).deathTime > 0);
                            }
                            if (disarmTntTargeting && e instanceof net.minecraft.entity.item.EntityTNTPrimed) return false;
                            // Knockback supports boats as single ray targets as well as area targets.
                            if (e instanceof net.minecraft.entity.item.EntityBoat) return !knockbackTargeting;
                            if (e instanceof EntityLivingBase) {
                                return (AllyDesignationSystem.isAllied(caster, (EntityLivingBase) e) && !finalCanAlly)
                                        || (((EntityLivingBase) e).deathTime > 0);
                            }
                            return true;
                        });
            }
            if (undoMagicTargeting) {
                ray = includeUndoMagicConstructs(world, m.focal,
                        m.range.num() + ChantPower.growthChantRangeBonus(m.focal), ray);
            }
            if ((ray != null && ray.typeOfHit == RayTraceResult.Type.ENTITY && ray.entityHit != null)) {
                m.target = ray.entityHit;
                m.ray = ray;
                m.pos = ray.entityHit.getPositionVector();
                m.entityTargetAcquired = true;
            } else if (caster != null && ("rust".equals(m.keys.get("word")) || "mute".equals(m.keys.get("word"))
                    || (m.set != null && (m.set.contains("rust") || m.set.contains("mute"))))) {
                // These powers target the caster when the entity ray finds no enemy.
                m.target = caster;
                m.pos = caster.getPositionVector();
            } else {
                m.stopCast = true;
            }
            m.isRay = true;
            m.castingTargeting = TARGET_ENTITIES;
            return;
        }

        // ? Raycast Block
        if (findIn(shape, shape_block) || findInSmart(shape, shape_zone)) {
            RayTraceResult blockRay;
            // Use the same eye-position ray as Minecraft's crosshair. Returning
            // the "last uncollidable" result makes a miss select a block near
            // the end of the ray, which sent zone and block powers to the wrong
            // position when the crosshair was not actually on a solid surface.
            boolean includeLiquids = m.originalWords != null && m.originalWords.stream()
                    .anyMatch(token -> "freeze".equalsIgnoreCase(token));
            blockRay = rayTraceChantBlock(world, m.focal,
                    m.range.num() + ChantPower.growthChantRangeBonus(m.focal), includeLiquids);
            m.ray = blockRay;
            if (blockRay != null) {
                if (blockRay.typeOfHit == RayTraceResult.Type.BLOCK) {
                    m.pos = new Vec3d(blockRay.getBlockPos().offset(blockRay.sideHit));
                    m.blockImpactAcquired = true;
                }
                if (blockRay.typeOfHit == RayTraceResult.Type.ENTITY && blockRay.entityHit != null) {
                    m.pos = blockRay.entityHit.getPositionVector();
                }
            }

            if (blockRay == null || blockRay.typeOfHit == RayTraceResult.Type.MISS) {
                m.stopCast = true;
            }
            m.isRay = true;
            m.castingTargeting = TARGET_BLOCKS;
            return;
        }
    }

    private static boolean isSizeChant(SpellParams mods) {
        if (mods.set == null) return false;
        for (String word : mods.set) {
            if ("shrink".equalsIgnoreCase(word) || "growth".equalsIgnoreCase(word)) return true;
        }
        return false;
    }

    /** Freeze coats the surface actually struck by a Beam; it is not a placement power. */
    private static boolean beamFreezeUsesHitBlock(SpellParams mods) {
        if (mods == null || !mods.sustainedPulse || mods.originalWords == null) return false;
        for (String token : mods.originalWords) {
            if ("freeze".equalsIgnoreCase(token)) return true;
        }
        return false;
    }

    /** Resolves a block exactly as the vanilla crosshair does, then falls back to liquid targeting. */
    @Nullable
    private static RayTraceResult rayTraceChantBlock(World world, Entity focal, double range) {
        return rayTraceChantBlock(world, focal, range, false);
    }

    /** Freeze includes liquids in the crosshair ray, even when a solid block is directly behind them. */
    @Nullable
    private static RayTraceResult rayTraceChantBlock(World world, Entity focal, double range,
                                                     boolean includeLiquids) {
        if (world == null || focal == null || range <= 0.0D) return null;
        // Entity.rayTrace is client-only in 1.12.2 and throws NoSuchMethodError on a dedicated
        // server. Build the same eye-to-look ray with common Entity methods and trace it in the world.
        Vec3d start = focal.getPositionEyes(1.0F);
        Vec3d end = start.add(focal.getLookVec().scale((double) (float) range));
        RayTraceResult hit = world.rayTraceBlocks(start, end, false, false, false);
        if (includeLiquids) {
            RayTraceResult liquid = traceLiquidBlock(world, focal, range);
            if (liquid != null && liquid.hitVec != null) {
                Vec3d origin = focal.getPositionEyes(1.0F);
                if (hit == null || hit.typeOfHit == RayTraceResult.Type.MISS || hit.hitVec == null
                        || origin.squareDistanceTo(liquid.hitVec) < origin.squareDistanceTo(hit.hitVec)) {
                    return liquid;
                }
            }
            return hit;
        }
        if (hit == null || hit.typeOfHit == RayTraceResult.Type.MISS) {
            hit = traceLiquidBlock(world, focal, range);
        }
        return hit;
    }

    /** Minecraft crosshair-style entity ray, clipped by the first block hit. */
    @Nullable
    private static RayTraceResult rayTraceChantEntity(World world, Entity focal, double range,
                                                       java.util.function.Predicate<Entity> ignore) {
        if (world == null || focal == null || range <= 0.0D) return null;
        Vec3d start = focal.getPositionEyes(1.0F);
        Vec3d look = focal.getLookVec();
        Vec3d end = start.add(look.scale(range));
        RayTraceResult blockHit = rayTraceChantBlock(world, focal, range);
        double closestDistance = blockHit != null && blockHit.typeOfHit == RayTraceResult.Type.BLOCK
                && blockHit.hitVec != null ? start.squareDistanceTo(blockHit.hitVec) : range * range;
        AxisAlignedBB search = focal.getEntityBoundingBox()
                .expand(look.x * range, look.y * range, look.z * range).grow(1.0D);
        Entity closest = null;
        Vec3d closestHit = null;
        for (Entity candidate : world.getEntitiesInAABBexcluding(focal, search, entity ->
                entity != null && entity != focal && entity.canBeCollidedWith()
                        && (ignore == null || !ignore.test(entity)))) {
            AxisAlignedBB bounds = candidate.getEntityBoundingBox().grow(candidate.getCollisionBorderSize());
            RayTraceResult targetHit = bounds.calculateIntercept(start, end);
            Vec3d intercept = targetHit == null ? (bounds.contains(start) ? start : null) : targetHit.hitVec;
            if (intercept == null) continue;
            double distance = start.squareDistanceTo(intercept);
            if (distance < closestDistance) {
                closestDistance = distance;
                closest = candidate;
                closestHit = intercept;
            }
        }
        return closest == null ? blockHit : new RayTraceResult(closest, closestHit);
    }

    private static boolean containsUndoMagicCommand(@Nullable List<String> words) {
        if (words == null) return false;
        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i);
            if ("undo".equalsIgnoreCase(word) || "cancel".equalsIgnoreCase(word)) {
                if (i + 1 < words.size() && "magic".equalsIgnoreCase(words.get(i + 1))) return true;
                if ("undo".equalsIgnoreCase(word) && i + 2 < words.size()
                        && "cancel".equalsIgnoreCase(words.get(i + 1))
                        && "magic".equalsIgnoreCase(words.get(i + 2))) return true;
            }
        }
        return false;
    }

    private static boolean isMagicalConstruct(Entity entity) {
        return entity instanceof EntityMagic || entity instanceof EntityMagicConstruct
                || entity instanceof EntityForcefield || entity instanceof ISummonedCreature
                || entity instanceof EntityChantPortal;
    }

    /** Undo Magic can select visible magical constructs even when their entity is non-collidable. */
    @Nullable
    private static RayTraceResult includeUndoMagicConstructs(World world, Entity focal, double range,
                                                              @Nullable RayTraceResult existing) {
        if (world == null || focal == null || range <= 0.0D) return existing;
        Vec3d origin = focal.getPositionEyes(1.0F);
        Vec3d look = focal.getLookVec();
        Vec3d endpoint = origin.add(look.scale(range));
        double nearestDistanceSq = range * range;

        RayTraceResult blockHit = world.rayTraceBlocks(origin, endpoint, false, false, true);
        if (blockHit != null && blockHit.hitVec != null) {
            nearestDistanceSq = Math.min(nearestDistanceSq, origin.squareDistanceTo(blockHit.hitVec));
        }
        if (existing != null && existing.typeOfHit == RayTraceResult.Type.ENTITY && existing.hitVec != null) {
            nearestDistanceSq = Math.min(nearestDistanceSq, origin.squareDistanceTo(existing.hitVec));
        }

        AxisAlignedBB rayBounds = new AxisAlignedBB(origin.x, origin.y, origin.z,
                endpoint.x, endpoint.y, endpoint.z).grow(1.0D);
        Entity nearest = null;
        Vec3d nearestIntercept = null;
        for (EntityForcefield forcefield : world.getEntitiesWithinAABB(EntityForcefield.class, rayBounds)) {
            if (forcefield.isDead || forcefield.isInvisible()) continue;
            Vec3d intercept = forcefield.calculateIntercept(origin, endpoint, 0.0F);
            if (intercept == null) continue;
            double alongRay = intercept.subtract(origin).dotProduct(look);
            if (alongRay < 0.0D || alongRay > range) continue;
            double distanceSq = origin.squareDistanceTo(intercept);
            if (distanceSq < nearestDistanceSq) {
                nearestDistanceSq = distanceSq;
                nearest = forcefield;
                nearestIntercept = intercept;
            }
        }
        for (EntityChantPortal portal : world.getEntitiesWithinAABB(EntityChantPortal.class, rayBounds)) {
            if (portal.isDead || portal.isInvisible()) continue;
            RayTraceResult intercept = portal.getEntityBoundingBox().calculateIntercept(origin, endpoint);
            if (intercept == null || intercept.hitVec == null) continue;
            double alongRay = intercept.hitVec.subtract(origin).dotProduct(look);
            if (alongRay < 0.0D || alongRay > range) continue;
            double distanceSq = origin.squareDistanceTo(intercept.hitVec);
            if (distanceSq < nearestDistanceSq) {
                nearestDistanceSq = distanceSq;
                nearest = portal;
                nearestIntercept = intercept.hitVec;
            }
        }

        // Arrays and sigils derive from EntityMagic, whose default collision method
        // returns false. Trace their bounded construct hitboxes explicitly.
        for (Entity construct : world.getEntitiesInAABBexcluding(focal, rayBounds, candidate ->
                candidate != null && isMagicalConstruct(candidate)
                        && !(candidate instanceof EntityForcefield)
                        && !(candidate instanceof EntityChantPortal))) {
            if (construct.isDead || construct.isInvisible()) continue;
            AxisAlignedBB bounds = construct.getEntityBoundingBox()
                    .grow(Math.max(0.15D, construct.getCollisionBorderSize()));
            RayTraceResult intercept = bounds.calculateIntercept(origin, endpoint);
            if (intercept == null || intercept.hitVec == null) continue;
            double alongRay = intercept.hitVec.subtract(origin).dotProduct(look);
            if (alongRay < 0.0D || alongRay > range) continue;
            double distanceSq = origin.squareDistanceTo(intercept.hitVec);
            if (distanceSq < nearestDistanceSq) {
                nearestDistanceSq = distanceSq;
                nearest = construct;
                nearestIntercept = intercept.hitVec;
            }
        }
        return nearest == null ? existing : new RayTraceResult(nearest, nearestIntercept);
    }

    @Nullable
    private static RayTraceResult rayTraceSizeTarget(World world, Entity focal, EntityLivingBase caster,
                                                     double range, boolean canAlly) {
        Vec3d origin = focal.getPositionEyes(1.0F);
        Vec3d look = focal.getLookVec();
        Vec3d endpoint = origin.add(look.scale(range));
        RayTraceResult blockHit = Solver.standardBlockRayTrace(world, focal, range, false);
        double maximumDistance = blockHit != null && blockHit.hitVec != null
                ? Math.min(range, origin.distanceTo(blockHit.hitVec)) : range;
        AxisAlignedBB searchBox = focal.getEntityBoundingBox()
                .expand(look.x * range, look.y * range, look.z * range).grow(1.0D);
        EntityLivingBase closest = null;
        Vec3d closestHit = null;
        double closestDistance = maximumDistance * maximumDistance;

        for (Entity entity : world.getEntitiesInAABBexcluding(focal, searchBox, candidate -> {
            if (!(candidate instanceof EntityLivingBase) || candidate == caster) return false;
            EntityLivingBase living = (EntityLivingBase) candidate;
            return living.deathTime <= 0 && (canAlly || !AllyDesignationSystem.isAllied(caster, living));
        })) {
            EntityLivingBase living = (EntityLivingBase) entity;
            double horizontalPadding = Math.max(0.25D, living.width * 0.15D);
            double verticalPadding = Math.max(0.45D, living.height * 0.08D);
            AxisAlignedBB targetBox = living.getEntityBoundingBox()
                    .grow(horizontalPadding, verticalPadding, horizontalPadding);
            RayTraceResult intercept = targetBox.calculateIntercept(origin, endpoint);
            Vec3d hit = intercept == null ? null : intercept.hitVec;
            if (hit == null && origin.x >= targetBox.minX && origin.x <= targetBox.maxX
                    && origin.y >= targetBox.minY && origin.y <= targetBox.maxY
                    && origin.z >= targetBox.minZ && origin.z <= targetBox.maxZ) {
                hit = origin;
            }
            if (hit == null) continue;

            double distance = origin.squareDistanceTo(hit);
            if (distance <= closestDistance) {
                closest = living;
                closestHit = hit;
                closestDistance = distance;
            }
        }

        return closest == null ? null : new RayTraceResult(closest, closestHit);
    }

    /**
     * Fallback block ray trace for liquid blocks that vanilla ray tracing skips in some states.
     */
    @Nullable
    private static RayTraceResult traceLiquidBlock(World world, Entity focal, double range) {
        Vec3d origin = focal.getPositionEyes(1.0F);
        Vec3d direction = focal.getLookVec();
        int steps = Math.max(1, (int) Math.ceil(range * 20.0D));
        BlockPos previousPos = null;
        for (int i = 1; i <= steps; i++) {
            double distance = range * i / steps;
            Vec3d point = origin.add(direction.scale(distance));
            BlockPos pos = new BlockPos(point);
            if (pos.equals(previousPos)) continue;
            previousPos = pos;
            IBlockState state = world.getBlockState(pos);
            if (state.getMaterial().isLiquid()) {
                return new RayTraceResult(RayTraceResult.Type.BLOCK, point, EnumFacing.UP, pos);
            }
            if (!state.getBlock().isPassable(world, pos)) return null;
        }
        return null;
    }

    private static BlockPos getActionBlockPos(SpellParams mods, BlockPos fallback) {
        if (mods.ray != null && mods.ray.typeOfHit == RayTraceResult.Type.BLOCK) {
            return mods.ray.getBlockPos();
        }
        return fallback;
    }

    /** Moves a block without mining drops and transfers supported TileEntity NBT atomically. */
    private static boolean moveBlock(World world, EntityLivingBase caster, BlockPos source, BlockPos destination) {
        if (world == null || source == null || destination == null || source.equals(destination)
                || !world.isBlockLoaded(source) || !world.isBlockLoaded(destination)
                || astramusfate.wizardry_tales.chanting.BarricadeManager.isManagedPosition(world, source)
                || astramusfate.wizardry_tales.chanting.BarricadeManager.isManagedPosition(world, destination)) return false;
        IBlockState state = world.getBlockState(source);
        Block block = state.getBlock();
        if (world.isAirBlock(source) || block == Blocks.BEDROCK || block == Blocks.COMMAND_BLOCK
                || block == Blocks.REPEATING_COMMAND_BLOCK || block == Blocks.CHAIN_COMMAND_BLOCK
                || block.getBlockHardness(state, world, source) < 0.0F) return false;
        IBlockState destinationState = world.getBlockState(destination);
        if (!(world.isAirBlock(destination) || destinationState.getMaterial().isReplaceable()
                || destinationState.getBlock().isReplaceable(world, destination))) return false;
        if (caster instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) caster;
            if (!world.isBlockModifiable(player, source) || !BlockUtils.canBreakBlock(player, world, source)
                    || !world.isBlockModifiable(player, destination)
                    || !BlockUtils.canPlaceBlock(player, world, destination)) return false;
        }

        TileEntity sourceTile = world.getTileEntity(source);
        NBTTagCompound tileData = sourceTile == null ? null : sourceTile.writeToNBT(new NBTTagCompound());
        if (sourceTile != null && !block.hasTileEntity(state)) return false;
        if (!world.setBlockToAir(source)) return false;
        if (!world.setBlockState(destination, state, 3)) {
            world.setBlockState(source, state, 3);
            restoreMovedTile(world, source, tileData);
            return false;
        }
        if (tileData != null) {
            TileEntity destinationTile = world.getTileEntity(destination);
            if (destinationTile == null || !destinationTile.getClass().equals(sourceTile.getClass())) {
                world.setBlockToAir(destination);
                world.setBlockState(source, state, 3);
                restoreMovedTile(world, source, tileData);
                return false;
            }
            tileData.setInteger("x", destination.getX());
            tileData.setInteger("y", destination.getY());
            tileData.setInteger("z", destination.getZ());
            try {
                destinationTile.readFromNBT(tileData);
                destinationTile.setPos(destination);
                destinationTile.markDirty();
                world.notifyBlockUpdate(destination, state, state, 3);
            } catch (RuntimeException exception) {
                world.setBlockToAir(destination);
                world.setBlockState(source, state, 3);
                restoreMovedTile(world, source, tileData);
                return false;
            }
        }
        world.notifyBlockUpdate(source, state, Blocks.AIR.getDefaultState(), 3);
        return true;
    }

    private static void restoreMovedTile(World world, BlockPos pos, NBTTagCompound tileData) {
        if (tileData == null) return;
        TileEntity tile = world.getTileEntity(pos);
        if (tile == null) return;
        NBTTagCompound restored = tileData.copy();
        restored.setInteger("x", pos.getX());
        restored.setInteger("y", pos.getY());
        restored.setInteger("z", pos.getZ());
        tile.readFromNBT(restored);
        tile.setPos(pos);
        tile.markDirty();
        world.notifyBlockUpdate(pos, world.getBlockState(pos), world.getBlockState(pos), 3);
    }

    private static boolean useTargetedBlockMana(SpellParams mods, Entity focal, double amount, boolean addProgress) {
        if (!mods.processingTargetedBlocks) {
            boolean paid = useMana(focal, amount, addProgress);
            mods.actionSucceeded |= paid;
            return paid;
        }
        if (mods.targetedBlocksPaid) return true;
        boolean paid = useMana(focal, amount, addProgress);
        if (paid) {
            mods.targetedBlocksPaid = true;
            mods.actionSucceeded = true;
        }
        return paid;
    }

    private static boolean useTargetedBlockMana(SpellParams mods, Entity focal, double amount) {
        return useTargetedBlockMana(mods, focal, amount, false);
    }

    /**
     * Redstone actions must address the moving mechanism's controller block.
     */
    private static BlockPos getRedstoneTargetPos(World world, SpellParams mods, BlockPos fallback) {
        BlockPos pos = getActionBlockPos(mods, fallback);
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BlockDoor && state.getValue(BlockDoor.HALF) == BlockDoor.EnumDoorHalf.UPPER) {
            return pos.down();
        }
        if (state.getBlock() instanceof BlockPistonExtension || state.getBlock() instanceof BlockPistonMoving) {
            BlockPos base = pos.offset(state.getValue(BlockPistonExtension.FACING).getOpposite());
            if (world.getBlockState(base).getBlock() instanceof BlockPistonBase) return base;
        }
        return pos;
    }

    private static IBlockState setRedstoneProperties(IBlockState state, boolean enabled) {
        IBlockState result = state;
        for (IProperty<?> property : state.getPropertyKeys()) {
            String name = property.getName();
            if (property instanceof PropertyBool
                    && ("powered".equals(name) || "triggered".equals(name) || "lit".equals(name)
                    || "open".equals(name))) {
                result = setBooleanProperty(result, (PropertyBool) property, enabled);
            } else if (property instanceof PropertyInteger && ("power".equals(name) || "powered".equals(name))) {
                PropertyInteger integer = (PropertyInteger) property;
                int maxPower = Collections.max(integer.getAllowedValues());
                result = result.withProperty(integer, enabled ? maxPower : 0);
            }
        }
        return result;
    }

    private static IBlockState setBooleanProperty(IBlockState state, PropertyBool property, boolean value) {
        return state.getValue(property) == value ? state : state.withProperty(property, value);
    }

    private static boolean hasBooleanProperty(IBlockState state, String name, boolean value) {
        for (IProperty<?> property : state.getPropertyKeys()) {
            if (property instanceof PropertyBool && name.equals(property.getName())
                    && state.getValue((PropertyBool) property) == value) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasPositivePowerProperty(IBlockState state) {
        for (IProperty<?> property : state.getPropertyKeys()) {
            if (property instanceof PropertyInteger && "power".equals(property.getName())
                    && state.getValue((PropertyInteger) property) > 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Calculates parameters of the spell.
     *
     * @param caster - Caster of the spell
     * @param mods   - Spell parameters
     */
    public static void calcMods(@Nullable EntityLivingBase caster, SpellParams mods) {
        // Initial setup!
        String word = mods.keys.get("word");
        String next = mods.keys.get("next");
        String next2 = mods.keys.get("next2");
        String next3 = mods.keys.get("next3");
        String next4 = mods.keys.get("next4");
        String previous = mods.keys.get("previous");

        // Starting
        Number number = getFloat(next, next2, next3, Float.MAX_VALUE);

        if (findInSmart(word, par_duration)) mods.durationSpecified = true;

        if (number.intValue() != Integer.MAX_VALUE) {
            if (caster instanceof EntityPlayer && findInSmart(word, par_potency)) {
                number = number.floatValue() * ChantSkillTree.getChantPotencyMultiplier((EntityPlayer) caster);
            }
            mods.calcParam(word, number);
        }
        mods.calcParam(word, next);

        if (findIn(word, "focus")) {
            if (findIn(next, "caster") && caster != null) mods.target = caster;
            if (findIn(next, "focal") && mods.focal != null) mods.target = mods.focal;
            if (findIn(next, "block blocks")) mods.castingTargeting = TARGET_BLOCKS;
            if (findIn(next, "entity entities")) mods.castingTargeting = TARGET_ENTITIES;
            if (findIn(next, "minion") && mods.last_summon != null) mods.target = mods.last_summon;
        }

        if (findIn(word, "owner")) {
            if (findIn(previous, "add")) mods.hasOwner = true;
            if (findIn(previous, "remove")) mods.hasOwner = false;
            if (findIn(previous, "seal")) mods.sealOwner = true;
        }

        if (findIn(word, "allies ally")) {
            if (findIn(previous, "allow") && !findIn(previous, "disallow remove")) {
                mods.canAlly = true;
                mods.allowAllies = true;
            }
            if (findIn(previous, "disallow remove")) {
                mods.canAlly = false;
                mods.allowAllies = false;
            }
        }

        if (findIn(word, "filter") && !findIn(previous, "no")) {
            if (findIn(next, "mobs")) mods.filter = e -> e instanceof IMob;
            else if (findIn(next, "summon summons construct constructs magic"))
                mods.filter = e -> e instanceof ISummonedCreature
                        || e.getEntityData().getBoolean("wizardry_tales_chant_summon");
            else if (findIn(next, "player players human humans"))
                mods.filter = e -> e instanceof EntityPlayer || e instanceof EntityWizard || e instanceof EntityEvilWizard
                        || e instanceof net.minecraft.entity.passive.EntityVillager;
            else if (findIn(next, "undead undeads"))
                mods.filter = e -> e instanceof EntityLivingBase && ((EntityLivingBase) e).isEntityUndead();
            else if (findIn(next, "creature creatures")) mods.filter = e -> e instanceof EntityCreature;
            else if (findIn(next, "living")) mods.filter = e -> e instanceof EntityLivingBase
                    && !((EntityLivingBase) e).isEntityUndead();
            else if (findIn(next, "entity entities")) mods.filter = e -> !(e instanceof EntityLivingBase);
            else if (findIn(next, "ally allies")) {
                mods.filter = e -> e == caster || (e instanceof EntityLivingBase
                        && AllyDesignationSystem.isAllied(caster, ((EntityLivingBase) e)));
                mods.canAlly = true;
            }
        }

        if (findIn(word, "no") && findIn(next, "filter")) {
            mods.condition = Objects::nonNull;
            mods.filter = Objects::nonNull;
            mods.canAlly = false;
        }


        // This plays role in does spell continues after this word.
        if (findIn(word, "if") && !findIn(previous, "no")) {
            int value = -1;
            try {
                value = Integer.parseInt(next2);
            } catch (Exception ignore) {
            }
            if (findIn(next, "mob mobs")) mods.condition = e -> e instanceof IMob;
            else if (findIn(next, "summon summons construct constructs magic"))
                mods.condition = e -> e instanceof ISummonedCreature
                        || e.getEntityData().getBoolean("wizardry_tales_chant_summon");
            else if (findIn(next, "player players human humans"))
                mods.condition = e -> e instanceof EntityPlayer || e instanceof EntityWizard || e instanceof EntityEvilWizard
                        || e instanceof net.minecraft.entity.passive.EntityVillager;
            else if (findIn(next, "undead undeads"))
                mods.condition = e -> e instanceof EntityLivingBase && ((EntityLivingBase) e).isEntityUndead();
            else if (findIn(next, "creature creatures")) mods.condition = e -> e instanceof EntityCreature;
            else if (findIn(next, "living livings")) mods.condition = e -> e instanceof EntityLivingBase
                    && !((EntityLivingBase) e).isEntityUndead();
            else if (findIn(next, "entity entities")) mods.condition = e -> !(e instanceof EntityLivingBase);
            else if (findIn(next, "ally allies")) {
                mods.condition = e -> e == caster || (e instanceof EntityLivingBase
                        && AllyDesignationSystem.isAllied(caster, ((EntityLivingBase) e)));
                mods.canAlly = true;
            } else if (findIn(next, "health") && value > 0) {
                mods.condition = e -> e instanceof EntityLivingBase && ((EntityLivingBase) e).getHealth() <= Integer.parseInt(next2);
            } else if (findIn(next, condition_sneak)) mods.condition = Entity::isSneaking;
            else if (findIn(next, condition_day)) mods.condition = entity -> entity.getEntityWorld().isDaytime();
            else if (findIn(next, condition_night)) mods.condition = entity -> !entity.getEntityWorld().isDaytime();
            else if (findIn(next, condition_light_level) && value >= 0) {
                int finalValue = value;
                mods.condition = entity -> entity.getBrightness() <= Math.max(finalValue, 0.0F) / 100F;
            }
        }

        if (findIn(word, "no") && findIn(next, "if")) {
            mods.condition = Objects::nonNull;
        }

        if (findIn(word, "vector")) {
            float x;
            float y;
            float z;
            if (!findIn(next, ignore)) {
                x = getInteger(next, 0);
                y = getInteger(next2, 0);
                z = getInteger(next3, 0);
            } else {
                x = getInteger(next2, 0);
                y = getInteger(next3, 0);
                z = getInteger(next4, 0);
            }
            mods.vector = new Vec3d(x, y, z);
        }

        if (findIn(word, "element")) {
            if (findIn(next, "magic arcane")) mods.element = Element.MAGIC;
            else if (findIn(next, "fire blaze")) mods.element = Element.FIRE;
            else if (findIn(next, "ice frost")) mods.element = Element.ICE;
            else if (findIn(next, "earth nature wind water")) mods.element = Element.EARTH;
            else if (findIn(next, "lightning storm thunder")) mods.element = Element.LIGHTNING;
            else if (findIn(next, "necromancy darkness")) mods.element = Element.NECROMANCY;
            else if (findIn(next, "healing heal light")) mods.element = Element.HEALING;
            else if (findIn(next, "sorcery time")) mods.element = Element.SORCERY;
        }

        if (findIn(word, "effects fx particles")) {
            if (findInSmart(previous + " " + next, "off disable remove")) {
                mods.hasEffects = false;
            }
            if (findInSmart(previous + " " + next, "on enable add")) {
                mods.hasEffects = true;
            }
        }

        for (SpellPart param : Chanting.params) {
            param.useParam(caster, mods);
        }
    }

    /**
     * Creates visual representation of spell creation for Caster.
     *
     * @param world  - World
     * @param caster - Caster of spell
     * @param mods   - Parameters of spell
     */
    public static void attachCastingVisual(World world, @Nullable EntityLivingBase caster, SpellParams mods) {
        boolean delayedSpell = mods.focal instanceof EntitySpellCreator;
        if (caster != null && (mods.focal == caster || delayedSpell) && mods.hasEffects) {
            caster.playSound(WizardrySounds.BLOCK_ARCANE_WORKBENCH_SPELLBIND, 0.4F, 1.2F + Solver.randFloat(-0.2F, 0.4F));

            String location = mods.element == Element.MAGIC ? "construct" : mods.element.func_176610_l();
            if (!world.isRemote && Tales.effects.enabled) {
                if (mods.isRay) {
                    EntityMagicCircleVertical circle = Wizard.getVerticalCircle(world, location, caster.getPositionVector(), caster);
                    circle.setChantingVisual(mods.originalWords != null);
                    circle.setSizeMultiplier(2);
                    Tenebria.create(world, circle);
                } else {
                    EntityMagicCircle circle = Wizard.getCircle(world, location, caster.getPositionVector());
                    circle.setChantingVisual(mods.originalWords != null);
                    circle.setSizeMultiplier(3);
                    Tenebria.create(world, circle);
                }
            }
        }
    }

    /** Plays the normal casting cue immediately while the chant actions wait. */
    private static void attachDelayCastingVisual(World world, EntityLivingBase caster,
                                                  @Nullable Entity target, List<String> words) {
        SpellParams visual = new SpellParams();
        visual.world = world;
        visual.focal = caster;
        visual.target = target == null ? caster : target;
        visual.originalWords = new ArrayList<>(words);
        // Delay is a neutral chant cue unless the chant explicitly selects a
        // power or element. Do not make every delayed chant look sorcerous.
        visual.element = getChantElement(words, Element.MAGIC);

        attachCastingVisual(world, caster, visual);
    }

    private static Element getChantElement(List<String> words, Element defaultElement) {
        Element element = defaultElement;
        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i).toLowerCase(Locale.ROOT);
            if ("element".equals(word) && i + 1 < words.size()) {
                String elementName = words.get(i + 1).toLowerCase(Locale.ROOT);
                if ("fire".equals(elementName) || "blaze".equals(elementName)) element = Element.FIRE;
                else if ("ice".equals(elementName) || "frost".equals(elementName)) element = Element.ICE;
                else if ("earth".equals(elementName) || "nature".equals(elementName)
                        || "wind".equals(elementName) || "water".equals(elementName)) element = Element.EARTH;
                else if ("lightning".equals(elementName) || "storm".equals(elementName)
                        || "thunder".equals(elementName)) element = Element.LIGHTNING;
                else if ("necromancy".equals(elementName) || "darkness".equals(elementName)) element = Element.NECROMANCY;
                else if ("healing".equals(elementName) || "heal".equals(elementName)
                        || "light".equals(elementName)) element = Element.HEALING;
                else if ("sorcery".equals(elementName) || "time".equals(elementName)) element = Element.SORCERY;
                else if ("magic".equals(elementName) || "arcane".equals(elementName)) element = Element.MAGIC;
            } else if (ChantPower.POWERS.contains(word)) {
                element = ChantPower.elementFor(word);
            }
        }
        return element;
    }

    /**
     * Apply actions to the target.
     **/
    public static void applyActions(@Nullable EntityLivingBase caster, SpellParams m) throws Exception {
        if (m.targetedBlocks != null && !m.targetedBlocks.isEmpty()) {
            List<BlockPos> blocks = m.targetedBlocks;
            Vec3d originalPos = m.pos;
            RayTraceResult originalRay = m.ray;
            int originalTargeting = m.castingTargeting;
            boolean wasProcessingBlocks = m.processingTargetedBlocks;
            boolean wasManaPaid = m.targetedBlocksPaid;
            m.targetedBlocks = null;
            m.castingTargeting = TARGET_BLOCKS;
            m.processingTargetedBlocks = true;
            m.targetedBlocksPaid = false;
            try {
                for (BlockPos block : blocks) {
                    // Keep the action position in the air above the ground;
                    // the ray hit remains the solid surface block.
                    m.pos = new Vec3d(block.getX() + 0.5, block.getY() + 1.5, block.getZ() + 0.5);
                    m.ray = new RayTraceResult(RayTraceResult.Type.BLOCK, m.pos, EnumFacing.UP, block);
                    applyActions(caster, m);
                }
            } finally {
                m.targetedBlocks = blocks;
                m.pos = originalPos;
                m.ray = originalRay;
                m.castingTargeting = originalTargeting;
                m.processingTargetedBlocks = wasProcessingBlocks;
                m.targetedBlocksPaid = wasManaPaid;
            }
            return;
        }
        // Initial setup
        World world = m.focal.world;
        if (world == null) world = m.target.world;
        if (world == null) return;
        String word = m.keys.get("word");
        String next = m.keys.get("next");
        String next2 = m.keys.get("next2");
        String next3 = m.keys.get("next3");
        String next4 = m.keys.get("next4");
        String previous = m.keys.get("previous");

        if (ChantingCodex.isDisabledPowerPhrase(word, next, next2, next3, next4)) return;

        // Assign the circle's element on both sides; the world changes below
        // remain server-only as before.
        if (findIn(word, "weather")) m.element = Element.LIGHTNING;
        else if (findIn(word, "time")) m.element = Element.SORCERY;
        else if (findIn(word, "locate locateplayer findplayer")) m.element = Element.NECROMANCY;

        Entity focal = m.focal;
        Entity target = m.target;
        if (target == null) return;
        Vec3d pos = m.pos;
        BlockPos spellBlock = new BlockPos(pos);
        EntityPlayer playerCaster = m.playerCaster;

        float potency = m.potency.num();
        float duration = m.duration.num();
        float lifetime = m.lifetime.num();
        boolean secondVoiceEnhancements = ChantTheme.useSecondVoiceEnhancements(caster, m);
        if (secondVoiceEnhancements && findIn(word, "replicate replica") && !m.wasParameterSpecified("power")) {
            potency = 3.0F;
        }
        if (secondVoiceEnhancements && findIn(word, "apply")) {
            potency = Math.max(4.0F, potency);
            duration = Math.max(600.0F, duration);
        }

        float dynamicDuration = m.duration.num() < 0 ? -1 : Solver.asTicks(m.duration.num());

        // ? Starting
        // ! This section made specifically for Replication, so we wouldn't suffer from same wording
        // * Allows replication of known spell
        if (findIn(word, "replicate replica") && target instanceof EntityPlayer) {
            Spell spell = findSpellByIdOrPath(next);
            if (spell != null && spell != Spells.none) {
                ResourceLocation spellId = spell.getRegistryName();
                boolean blacklisted = Arrays.stream(Tales.chanting.replicationBlacklist)
                        .anyMatch(id -> id.equalsIgnoreCase(spellId.toString())
                                || id.equalsIgnoreCase(spellId.getResourcePath()));
                if (blacklisted) spell = Spells.none;
            }


            if (spell != null && spell != Spells.none) {
                EntityPlayer player = (EntityPlayer) target;
                ISoul soul = Mana.getSoul(player);
                SpellModifiers modifiers = new SpellModifiers();
                int seconds = Math.round(duration);
                int ticks = seconds * 20;

                modifiers.set(Sage.POTENCY, 1 + potency / 10, false);
                modifiers.set(Sage.BLAST, 1 + potency / 10, false);
                modifiers.set(Sage.RANGE, 1 + m.range.num() / 10, false);

                // If spell isn't discovered - return
                if (WizardData.get(player) != null && !WizardData.get(player).hasSpellBeenDiscovered(spell) && !player.isCreative()) {
                    Aterna.messageBar(player, TextFormatting.DARK_RED + "Spell isn't discovered!");
                    return;
                }

                // If spell isn't learned - return
                if (soul != null && soul.getLearned(spell) < 10 && Tales.addon.learning && !player.isCreative()) {
                    Aterna.messageBar(player, TextFormatting.DARK_RED + "Spell isn't learned!");
                    return;
                }

                // Mana cost
                int cost = (int) (spell.getCost() * modifiers.get(SpellModifiers.COST) + 0.1f); // Weird floaty rounding
                if (spell.isContinuous) cost = cost * seconds;

                // If anything stops the spell working at this point, nothing else happens.
                if (MinecraftForge.EVENT_BUS.post(new SpellCastEvent.Pre(SpellCastEvent.Source.OTHER, spell, (EntityLivingBase) target, modifiers)))
                    return;

                cost = (int) (cost * modifiers.get(Sage.CHANT_COST) + 0.1f);

                cost *= (int) ((m.potency.num() * m.potency.num()) + (m.duration.num() / 10)); // Range is charged separately by the chant mana worker.

                if (spell.isContinuous) {

                    WizardData data = WizardData.get(player);

                    // Events/packets for continuous spell casting via commands are dealt with in WizardData.
                    if (data != null) {
                        if (data.isCasting()) {
                            data.stopCastingContinuousSpell(); // I think on balance this is quite a nice feature to leave in
                        }

                        if (!useMana(target, cost)) return;
                        data.startCastingContinuousSpell(spell, modifiers, ticks);
                    }
                } else {
                    if (!useMana(target, cost)) return;

                    if (spell.cast(world, (EntityPlayer) target, EnumHand.MAIN_HAND, 0, modifiers)) {

                        MinecraftForge.EVENT_BUS.post(new SpellCastEvent
                                .Post(SpellCastEvent.Source.OTHER, spell, (EntityLivingBase) target, modifiers));

                        if (spell.requiresPacket()) {
                            // Sends a packet to all players in dimension to tell them to spawn particles.
                            // Only sent if the spell succeeded, because if the spell failed, you wouldn't
                            // need to spawn any particles!
                            IMessage msg = new PacketCastSpell.Message(target.getEntityId(), null, spell, modifiers);
                            WizardryPacketHandler.net.sendToDimension(msg, target.world.provider.getDimension());
                        }
                    }
                }
            }
        }

        if (findIn(previous, "replicate replica")) return;

        if (findIn(word, "become choose") && caster instanceof EntityPlayerMP) {
            EntityPlayerMP playerMP = (EntityPlayerMP) caster;
            if (!Tales.races.allowPublicRaceTransforms && !playerMP.canUseCommand(3, "wizardry_tales.transform")) {
                playerMP.sendMessage(new net.minecraft.util.text.TextComponentString("Race transformation chants require operator permission."));
                return;
            }
            String requestedRace = (next + " " + next2).trim();
            if (!Race.isKnown(requestedRace)) {
                playerMP.sendMessage(new net.minecraft.util.text.TextComponentString("Unknown race: " + requestedRace));
                return;
            }
            String normalizedRace = Race.normalize(requestedRace);
            if (!Tales.races.isRaceEnabled(normalizedRace)) {
                playerMP.sendMessage(new net.minecraft.util.text.TextComponentString("That race is disabled by server configuration."));
                return;
            }
            Race.set(playerMP, normalizedRace);
            playerMP.sendMessage(new net.minecraft.util.text.TextComponentString("Race changed to " + Race.info(requestedRace).displayName + "."));

        }

        // ! No living required:

        // * Summon Minion
        if (findIn(word, "summon") && !world.isRemote) {
            float summonLifetime = secondVoiceEnhancements ? 60.0F : lifetime;
            float summonHealth = secondVoiceEnhancements ? 20.0F : m.health.num();
            float summonAttackPower = secondVoiceEnhancements ? 7.0F : potency;
            //if (next.split(":").length <= 1) next = "ebwizardry:" + next;

            Entity summon = null;
            EntityLiving entity = null;
            try {
                EntityEntry entry = findSummonEntry(next, true);
                if (entry != null) summon = entry.newInstance(world);
                if (Arrays.asList(Tales.chanting.minionBlacklist).contains(next))
                    summon = null;

                if (summon instanceof EntityLiving) {
                    entity = (EntityLiving) summon;
                }

            } catch (Exception exception) {
                WizardryTales.log.error("---- [Wizardry Tales] - While summoning! ----");
                exception.printStackTrace();
                WizardryTales.log.error("---- [Wizardry Tales] - While summoning! ----");
            }

            if (entity instanceof EntityTameable || entity instanceof AbstractHorse) {
                m.element = Element.NECROMANCY;
                if (caster instanceof EntityPlayer && m.hasOwner) {
                    if (entity instanceof EntityTameable) {
                        ((EntityTameable) entity).setTamedBy((EntityPlayer) caster);
                    } else {
                        ((AbstractHorse) entity).setTamedBy((EntityPlayer) caster);
                        ((AbstractHorse) entity).setHorseSaddled(true);
                    }
                }
                entity.getEntityData().setInteger("lifetime", summonLifetime < 0.0F ? 1 :
                        Solver.asTicks(summonLifetime));

                NBTTagCompound nbt = entity.writeToNBT(new NBTTagCompound());
                nbt.setInteger("lifetime", summonLifetime < 0.0F ? 1 :
                        Solver.asTicks(summonLifetime));
                entity.readFromNBT(nbt);

                BlockPos position = findSummonPosition(world, entity, target, m);
                if (position != null && useTargetedBlockMana(m, focal,
                        ((summonLifetime / 10F) * (summonHealth / 2F) * summonAttackPower)
                        , true)) {
                    entity.setPosition(position.getX() + 0.5, position.getY(), position.getZ() + 0.5);
                    entity.onInitialSpawn(world.getDifficultyForLocation(new BlockPos(position)), null);
                    // To not get hammered!
                    try {
                        entity.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(summonHealth);
                        entity.setHealth(entity.getMaxHealth()); // Need to set this because we may have just modified the value

                        // We do this on the end for a reason - Entity can not have Attack Damage as example!
                        entity.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(summonAttackPower);
                    } catch (Exception ignore) {
                    }
                    entity.getEntityData().setBoolean("wizardry_tales_chant_summon", true);
                    Tenebria.create(world, entity);
                    entity.playLivingSound();
                    world.playSound(focal.posX, focal.posY, focal.posZ, WizardrySounds.ENTITY_ZOMBIE_SPAWNER_SPAWN,
                            SoundCategory.PLAYERS, 0.7f, 1.0f, true);

                    return;
                }
            }

            if (entity instanceof ISummonedCreature) {
                m.element = Element.NECROMANCY;
                if (m.hasOwner) ((ISummonedCreature) entity).setCaster(caster);
                ((ISummonedCreature) entity).setLifetime(summonLifetime < 0.0F ? 1 :
                        Solver.asTicks(summonLifetime));
                BlockPos position = findSummonPosition(world, entity, target, m);
                if (position != null && useTargetedBlockMana(m, focal,
                        ((summonLifetime / 10F) * (summonHealth / 2F) * summonAttackPower)
                        , true)) {
                    entity.setPosition(position.getX() + 0.5, position.getY(), position.getZ() + 0.5);
                    entity.onInitialSpawn(world.getDifficultyForLocation(new BlockPos(position)), null);
                    ((ISummonedCreature) entity).onSpawn();
                    try {
                        entity.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(summonHealth);
                        entity.setHealth(entity.getMaxHealth()); // Need to set this because we may have just modified the value
                        entity.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(summonAttackPower);
                    } catch (Exception ignore) {
                    }
                    ;
                    entity.getEntityData().setBoolean("wizardry_tales_chant_summon", true);
                    Tenebria.create(world, entity);
                    m.last_summon = entity;
                    world.playSound(focal.posX, focal.posY, focal.posZ, WizardrySounds.ENTITY_ZOMBIE_SPAWNER_SPAWN,
                            SoundCategory.PLAYERS, 0.7f, 1.0f, true);
                    ParticleCreator.createSmoke(world, entity);
                    return;
                }
            }

            // Some supported summons (including decoys in certain Wizardry
            // builds) are ordinary EntityLiving instances rather than
            // ISummonedCreature. They still need to go through the same
            // target-specific placement and spawn path for Shape Surround.
            if (entity != null && !(entity instanceof ISummonedCreature)) {
                BlockPos position = findSummonPosition(world, entity, target, m);
                if (position != null && useTargetedBlockMana(m, focal,
                        ((summonLifetime / 10F) * (summonHealth / 2F) * summonAttackPower), true)) {
                    entity.setPosition(position.getX() + 0.5D, position.getY(), position.getZ() + 0.5D);
                    entity.onInitialSpawn(world.getDifficultyForLocation(position), null);
                    try {
                        entity.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(summonHealth);
                        entity.setHealth(entity.getMaxHealth());
                        entity.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(summonAttackPower);
                    } catch (Exception ignored) { }
                    entity.getEntityData().setBoolean("wizardry_tales_chant_summon", true);
                    Tenebria.create(world, entity);
                    m.last_summon = entity;
                    entity.playLivingSound();
                    world.playSound(focal.posX, focal.posY, focal.posZ,
                            WizardrySounds.ENTITY_ZOMBIE_SPAWNER_SPAWN,
                            SoundCategory.PLAYERS, 0.7F, 1.0F, true);
                    ParticleCreator.createSmoke(world, entity);
                    return;
                }
            }
        }

        // * Summon Construct
        if (findIn(word, "summon") && !world.isRemote) {
            float constructLifetime = secondVoiceEnhancements ? 60.0F : lifetime;
            float constructSize = secondVoiceEnhancements ? 3.0F : m.size.num();
            //if (next.split(":").length <= 1) next = "ebwizardry:" + next; - No need since we auto-search now!

            Entity entity = null;
            try {
                EntityEntry entry = findSummonEntry(next, false);
                if (entry != null) entity = entry.newInstance(world);
                if (Arrays.asList(Tales.chanting.constructBlacklist).contains(next))
                    entity = null;
                if (entity instanceof EntityRitual)
                    entity = null;


            } catch (Exception exception) {
                WizardryTales.log.error("---- [Wizardry Tales] - While summoning! ----");
                exception.printStackTrace();
                WizardryTales.log.error("---- [Wizardry Tales] - While summoning! ----");
            }

            if (entity != null) {
                boolean summon = false;
                if (entity instanceof EntityMagicConstruct) {
                    if (m.hasOwner) ((EntityMagicConstruct) entity).setCaster(caster);
                    ((EntityMagicConstruct) entity).lifetime = (constructLifetime < 0.0F ? 20 : Solver.asTicks(constructLifetime));
                    ((EntityMagicConstruct) entity).damageMultiplier = potency / 100F;
                    summon = true;
                } else if (entity instanceof EntityMagic) {
                    if (m.hasOwner) ((EntityMagic) entity).setCaster(caster);
                    ((EntityMagic) entity).setLifetime(constructLifetime < 0.0F ? 1 : Solver.asTicks(constructLifetime));
                    ((EntityMagic) entity).damageMultiplier = potency / 100F;
                    summon = true;
                }
                int type = 0;
                if (entity instanceof EntityScaledConstruct) {
                    type = 1;
                    ((EntityScaledConstruct) entity).setSizeMultiplier(secondVoiceEnhancements ? constructSize
                            : 2 + constructSize);
                } else if (entity instanceof EntityMagicScaled) {
                    type = 2;
                    ((EntityMagicScaled) entity).setSizeMultiplier(secondVoiceEnhancements ? constructSize
                            : 2 + constructSize);
                } else if (entity instanceof EntityForcefield) {
                    type = 3;
                    ((EntityForcefield) entity).setRadius(secondVoiceEnhancements ? constructSize : 2 + constructSize);
                }
                if (!summon) return;
                m.element = Element.MAGIC;
                entity.setPositionAndRotation(spellBlock.getX() + 0.5, spellBlock.getY(),
                        spellBlock.getZ() + 0.5, m.focal.rotationYaw, m.focal.rotationPitch);

                if (useTargetedBlockMana(m, focal, type > 0 ? constructLifetime * constructSize * potency
                        : constructLifetime * potency, true)) {
                    entity.getEntityData().setBoolean("wizardry_tales_chant_summon", true);
                    Tenebria.create(world, entity);
                    m.last_summon = entity;
                    world.playSound(focal.posX, focal.posY, focal.posZ, WizardrySounds.ENTITY_ZOMBIE_SPAWNER_SPAWN,
                            SoundCategory.PLAYERS, 0.7f, 1.0f, true);
                    ParticleCreator.createSmoke(world, entity);
                }
            }
        }

        // * Ignites target or block
        boolean actionSucceededBeforeIgnite = m.actionSucceeded;
        if (findIn(word, "ignite") && useTargetedBlockMana(m, focal, 2 * duration, true)) {
            // Paying for an attempted ignition is not enough for Magical XP; keep
            // progress only if something was actually ignited or a web was burned.
            m.actionSucceeded = actionSucceededBeforeIgnite;
            if (m.castingTargeting != TARGET_BLOCKS) {
                target.setFire((int) duration);
                m.actionSucceeded |= target.isBurning();
                if (!world.isRemote && target.isBurning()) {
                    IgniteVisualManager.igniteEntity(target, Math.max(1, (int) duration) * 20,
                            Math.round(potency), m.hasEffects);
                }
                if (secondVoiceEnhancements && target instanceof EntityLivingBase) {
                    SecondVoiceWorldRules.markBurningUntilWater((EntityLivingBase) target);
                }
            }

            m.element = Element.FIRE;
            BlockPos ignitePosition = spellBlock;
            if (m.castingTargeting == TARGET_BLOCKS && m.ray != null
                    && m.ray.typeOfHit == RayTraceResult.Type.BLOCK && m.ray.getBlockPos() != null) {
                BlockPos struckBlock = m.ray.getBlockPos();
                if (world.isBlockLoaded(struckBlock) && world.getBlockState(struckBlock).getBlock() == Blocks.WEB
                        && !world.isRemote && BlockUtils.canBreakBlock(caster, world, struckBlock)) {
                    // Burn webs without drops, then let the usual ignition path place visible fire beside them.
                    if (world.destroyBlock(struckBlock, false) && m.ray.sideHit != null) {
                        m.actionSucceeded = true;
                        ignitePosition = struckBlock.offset(m.ray.sideHit);
                    }
                }
            }
            if (m.sustainedPulse && m.castingTargeting == TARGET_BLOCKS) {
                // Beam impacts carry the authoritative collision result. Do not
                // infer the fire cell from the parser's mutable `pos`: Ignite
                // places fire in the air cell on the struck face, never in the
                // block the beam hit (which would replace it with invisible
                // BlockChantFire and look like the target vanished).
                if (m.ray == null || m.ray.typeOfHit != RayTraceResult.Type.BLOCK
                        || m.ray.getBlockPos() == null || m.ray.sideHit == null) {
                    ignitePosition = null;
                } else {
                    BlockPos struckBlock = m.ray.getBlockPos();
                    ignitePosition = struckBlock.offset(m.ray.sideHit);
                    if (ignitePosition.equals(struckBlock)) ignitePosition = null;
                }
            }
            if (m.castingTargeting == TARGET_BLOCKS && ignitePosition != null
                    && world.isBlockLoaded(ignitePosition) && world.isAirBlock(ignitePosition)) {
                if (!world.isRemote && BlockUtils.canPlaceBlock(caster, world, ignitePosition)) {
                    // Persistent flame appearance is gameplay feedback. `off fx`
                    // suppresses the ignition cue, not the flame's only visible form.
                    boolean animatedFlame = IgniteVisualManager.customFlamesEnabled()
                            && TalesBlocks.chant_fire != null;
                    IBlockState fireState = (animatedFlame ? TalesBlocks.chant_fire : Blocks.FIRE).getDefaultState();
                    if (world.setBlockState(ignitePosition, fireState, 3)) {
                        m.actionSucceeded = true;
                        if (secondVoiceEnhancements) SecondVoiceWorldRules.markPersistentFire(world, ignitePosition);
                        if (animatedFlame) IgniteVisualManager.igniteBlock(world, ignitePosition,
                                Math.round(potency), m.hasEffects);
                    }
                }
            }
        }

        // * Accelerates block
        if (findIn(word, "accelerate")) {
            BlockPos tickPos = getActionBlockPos(m, spellBlock);
            IBlockState state = world.getBlockState(tickPos);
            int acceleratedTicks = Math.max(1, Math.min(600, Math.round(100.0F * duration * potency)));

            if (m.castingTargeting == TARGET_ENTITIES && target instanceof EntityAgeable
                    && ((EntityAgeable) target).isChild() && useTargetedBlockMana(m, focal, 10, true)) {
                if (!world.isRemote) {
                    EntityAgeable ageable = (EntityAgeable) target;
                    int ageIncrease = Math.max(1, Math.round(5000.0F * duration * potency));
                    ageable.setGrowingAge(Math.min(0, ageable.getGrowingAge() + ageIncrease));
                }
                m.element = Element.SORCERY;
            } else if (m.castingTargeting != TARGET_ENTITIES && state.getBlock() != Blocks.AIR
                    && useTargetedBlockMana(m, focal, 10, true)) {
                if (!world.isRemote) {
                    if (state.getBlock() == Blocks.REEDS) {
                        BlockPos top = tickPos;
                        int height = 1;
                        while (height < 3 && world.getBlockState(top.up()).getBlock() == Blocks.REEDS) {
                            top = top.up();
                            height++;
                        }
                        for (int i = 0; i < 48 && height < 3; i++) {
                            IBlockState cane = world.getBlockState(top);
                            cane.getBlock().updateTick(world, top, cane, world.rand);
                            if (world.getBlockState(top.up()).getBlock() == Blocks.REEDS) {
                                top = top.up();
                                height++;
                            }
                        }
                    }
                    if (state.getBlock() == Blocks.CACTUS) {
                        // Only the upper segment can grow. When the ray hits the side of
                        // a cactus column, advance its current top instead of ticking the
                        // selected lower segment for hundreds of ineffective updates.
                        BlockPos cactusTop = tickPos;
                        int cactusHeight = 1;
                        while (cactusHeight < 3
                                && world.getBlockState(cactusTop.up()).getBlock() == Blocks.CACTUS) {
                            cactusTop = cactusTop.up();
                            cactusHeight++;
                        }
                        for (int i = 0; i < acceleratedTicks && cactusHeight < 3; i++) {
                            IBlockState cactus = world.getBlockState(cactusTop);
                            if (cactus.getBlock() != Blocks.CACTUS) break;
                            cactus.getBlock().updateTick(world, cactusTop, cactus, world.rand);
                            if (world.getBlockState(cactusTop).getBlock() == Blocks.CACTUS
                                    && world.getBlockState(cactusTop.up()).getBlock() == Blocks.CACTUS) {
                                cactusTop = cactusTop.up();
                                cactusHeight++;
                            }
                        }
                    }
                    if (state.getBlock() != Blocks.CACTUS) {
                        TileEntity tile = world.getTileEntity(tickPos);
                        for (int i = 0; i < acceleratedTicks; i++) {
                            if (tile instanceof ITickable && !tile.isInvalid() && world.getTileEntity(tickPos) == tile) {
                                ((ITickable) tile).update();
                            }

                            IBlockState currentState = world.getBlockState(tickPos);
                            Block currentBlock = currentState.getBlock();
                            if (currentBlock == Blocks.AIR) break;
                            currentBlock.updateTick(world, tickPos, currentState, world.rand);
                            if (currentBlock.getTickRandomly()) {
                                currentBlock.randomTick(world, tickPos, currentState, world.rand);
                            }
                        }
                    }
                    world.markAndNotifyBlock(tickPos, null, state, world.getBlockState(tickPos), 3);
                }
                m.element = Element.SORCERY;
            }
        }

        // * Places conjured block
        if (findIn(word, "place")) {
            IBlockState state = world.getBlockState(spellBlock);
            m.element = Element.SORCERY;

            if (caster != null && caster.isSneaking() && state.getBlock() == WizardryBlocks.spectral_block && useTargetedBlockMana(m, focal, 5)) {

                if (!world.isRemote) {
                    // Dispelling of blocks
                    world.setBlockToAir(spellBlock);
                } else {
                    ParticleBuilder.create(ParticleBuilder.Type.FLASH).pos(spellBlock.getX() + 0.5, spellBlock.getY() + 0.5, spellBlock.getZ() + 0.5).scale(3)
                            .clr(0.75f, 1, 0.85f).spawn(world);
                }

                return;
            }

            if (world.isRemote) {
                ParticleBuilder.create(ParticleBuilder.Type.FLASH).pos(spellBlock.getX() + 0.5, spellBlock.getY() + 0.5, spellBlock.getZ() + 0.5).scale(3)
                        .clr(0.75f, 1, 0.85f).spawn(world);
            }

            if (BlockUtils.canBlockBeReplaced(world, spellBlock) && useTargetedBlockMana(m, focal, 10)) {
                if (!world.isRemote) {
                    boolean isCreative = caster instanceof EntityPlayer && ((EntityPlayer) caster).isCreative();
                    Block block = WizardryBlocks.spectral_block;
                    if (caster instanceof EntityPlayer) {
                        ItemStack stack = Thief.getInHands((EntityPlayer) caster, i -> i.getItem() instanceof ItemBlock);
                        if (stack != null) {
                            block = Block.getBlockFromItem(stack.getItem());
                            if (!isCreative) stack.shrink(1);
                        }
                    }
                    world.setBlockState(spellBlock, block.getBlockState().getBaseState());

                    if (world.getTileEntity(spellBlock) instanceof TileEntityTimer) {
                        float durate = dynamicDuration < 0 && isCreative ? -1.0F : dynamicDuration;
                        ((TileEntityTimer) Objects.requireNonNull(world.getTileEntity(spellBlock)))
                                .setLifetime(Solver.asTicks(durate));
                    }
                }

                return;
            }
        }

        // * Removes conjured block
        if (findIn(word, "remove")) {
            BlockPos removePos = getActionBlockPos(m, spellBlock);
            IBlockState state = world.getBlockState(removePos);

            if (m.castingTargeting != TARGET_ENTITIES
                    && !astramusfate.wizardry_tales.chanting.BarricadeManager.isManagedPosition(world, removePos)
                    && state.getBlock() == WizardryBlocks.spectral_block
                    && useTargetedBlockMana(m, focal, 10)) {

                if (!world.isRemote) {
                    // Dispelling of blocks
                    world.setBlockToAir(removePos);
                } else {
                    ParticleBuilder.create(ParticleBuilder.Type.FLASH).pos(removePos.getX() + 0.5, removePos.getY() + 0.5, removePos.getZ() + 0.5).scale(3)
                            .clr(0.75f, 1, 0.85f).spawn(world);
                }
                m.element = Element.SORCERY;
                return;
            }
        }

        // Toggles a hidden power source so vanilla redstone mechanics handle every target block.
        if (findIn(word, "toggle") && m.castingTargeting != TARGET_ENTITIES && !world.isRemote) {
            BlockPos activatePos = getRedstoneTargetPos(world, m, spellBlock);
            IBlockState targetState = world.getBlockState(activatePos);
            if (targetState.getBlock() instanceof BlockPedestal) {
                boolean activatePedestal = !targetState.getValue(BlockPedestal.NATURAL);
                if (useTargetedBlockMana(m, focal, 10, true)) {
                    world.setBlockState(activatePos, targetState.withProperty(BlockPedestal.NATURAL, activatePedestal), 3);
                    world.notifyNeighborsOfStateChange(activatePos, targetState.getBlock(), true);
                    m.element = Element.SORCERY;
                }
            } else {
                List<BlockPos> existingSources = new ArrayList<>();
                for (EnumFacing side : EnumFacing.values()) {
                    BlockPos sourcePos = activatePos.offset(side);
                    if (world.getBlockState(sourcePos).getBlock() == TalesBlocks.chant_redstone_source) {
                        existingSources.add(sourcePos);
                    }
                }

                ChantActivationData activationData = ChantActivationData.get(world);
                boolean hasSource = !existingSources.isEmpty();
                boolean requiresSignalSource = targetState.getBlock() instanceof BlockPistonBase
                        || targetState.getBlock() instanceof BlockDoor
                        || targetState.getBlock() instanceof BlockRedstoneWire
                        || targetState.getBlock() instanceof BlockRedstoneDiode
                        || targetState.getBlock() == Blocks.REDSTONE_LAMP
                        || targetState.getBlock() == Blocks.LIT_REDSTONE_LAMP;
                boolean enabled = hasSource ? false : !activationData.isActive(activatePos);
                IBlockState activeState = setRedstoneProperties(targetState, enabled);

                if ((hasSource || requiresSignalSource || !activeState.equals(targetState))
                        && useTargetedBlockMana(m, focal, 10, true)) {
                    if (requiresSignalSource) {
                        if (hasSource) {
                            for (BlockPos sourcePos : existingSources) {
                                world.setBlockToAir(sourcePos);
                                world.notifyNeighborsOfStateChange(sourcePos, TalesBlocks.chant_redstone_source, true);
                            }
                        } else {
                            List<EnumFacing> sides = new ArrayList<>();
                            if (targetState.getBlock() instanceof BlockRedstoneDiode) {
                                sides.add(targetState.getValue(BlockRedstoneDiode.FACING).getOpposite());
                            } else if (targetState.getBlock() instanceof BlockPistonBase) {
                                // Never put the power source in the piston's extension path.
                                sides.add(targetState.getValue(BlockPistonBase.FACING).getOpposite());
                            }
                            for (EnumFacing side : EnumFacing.values()) {
                                if (targetState.getBlock() instanceof BlockPistonBase
                                        && side == targetState.getValue(BlockPistonBase.FACING)) continue;
                                if (!sides.contains(side)) sides.add(side);
                            }
                            for (EnumFacing side : sides) {
                                BlockPos sourcePos = activatePos.offset(side);
                                if (!world.isAirBlock(sourcePos) || !BlockUtils.canPlaceBlock(caster, world, sourcePos))
                                    continue;
                                if (world.setBlockState(sourcePos, TalesBlocks.chant_redstone_source.getDefaultState(), 3)) {
                                    world.notifyNeighborsOfStateChange(sourcePos, TalesBlocks.chant_redstone_source, true);
                                    activationData.setActive(activatePos, true);
                                    break;
                                }
                            }
                        }

                        if (targetState.getBlock() instanceof BlockRedstoneWire
                                || targetState.getBlock() instanceof BlockRedstoneDiode) {
                            IBlockState poweredState = setRedstoneProperties(targetState, enabled);
                            if (!poweredState.equals(targetState)) world.setBlockState(activatePos, poweredState, 3);
                        }
                        if (hasSource) activationData.setActive(activatePos, false);
                    } else {
                        if (!activeState.equals(targetState)) {
                            world.setBlockState(activatePos, activeState, 3);
                            world.notifyNeighborsOfStateChange(activatePos, activeState.getBlock(), true);
                            if (enabled && (targetState.getBlock() instanceof BlockButton
                                    || targetState.getBlock() instanceof BlockPressurePlate)) {
                                world.scheduleUpdate(activatePos, activeState.getBlock(), 20);
                            } else if (enabled && hasBooleanProperty(activeState, "triggered", true)) {
                                world.scheduleUpdate(activatePos, activeState.getBlock(), 4);
                            }
                        }
                        activationData.setActive(activatePos, enabled);
                    }
                    m.element = Element.SORCERY;
                }
            }
        }

        // Deactivate
        if (findIn(word, "deactivate") && m.castingTargeting != TARGET_ENTITIES && !world.isRemote) {
            BlockPos deactivatePos = getRedstoneTargetPos(world, m, spellBlock);
            ChantActivationData.get(world).setActive(deactivatePos, false);
            for (EnumFacing side : EnumFacing.values()) {
                BlockPos sourcePos = deactivatePos.offset(side);
                if (world.getBlockState(sourcePos).getBlock() == TalesBlocks.chant_redstone_source) {
                    world.setBlockToAir(sourcePos);
                    world.notifyNeighborsOfStateChange(sourcePos, TalesBlocks.chant_redstone_source, true);
                }
            }
            IBlockState state = world.getBlockState(deactivatePos);
            IBlockState deactivatedState = setRedstoneProperties(state, false);
            if (state.getBlock() instanceof BlockPedestal) {
                deactivatedState = state.getBlock().getDefaultState()
                        .withProperty(BlockPedestal.NATURAL, false);
            }

            if (!deactivatedState.equals(state) && useTargetedBlockMana(m, focal, 10, true)) {
                world.setBlockState(deactivatePos, deactivatedState, 3);
                world.notifyNeighborsOfStateChange(deactivatePos, deactivatedState.getBlock(), true);
                m.element = Element.SORCERY;
            }
        }

        // * Pulls target in or out
        if (findIn(word, "pull") && target != null && target != focal) {
            boolean pullIn = findIn(next, "in");
            boolean pullOut = findIn(next, "out");
            if ((pullIn || pullOut) && !world.isRemote) {
                float distance = target.getDistance(focal);
                double cost = Math.max(2.0D, m.potency.num() * 2.0D + distance * 0.25D);
                if (useTargetedBlockMana(m, focal, cost, true)) {
                    Vec3d away = target.getPositionVector().subtract(focal.getPositionVector());
                    Vec3d horizontal = new Vec3d(away.x, 0.0D, away.z);
                    if (horizontal.lengthSquared() < 1.0E-4D) {
                        Vec3d look = focal.getLookVec();
                        horizontal = new Vec3d(look.x, 0.0D, look.z);
                    }
                    if (horizontal.lengthSquared() < 1.0E-4D) horizontal = new Vec3d(0.0D, 0.0D, 1.0D);
                    Vec3d direction = horizontal.normalize();
                    if (pullIn) direction = direction.scale(-1.0D);

                    double strength = Math.max(0.75D, Math.min(3.0D, 0.9D + m.potency.num() * 0.3D));
                    double vertical = Math.max(-0.25D, Math.min(0.25D,
                            (focal.posY - target.posY) * 0.08D));
                    if (target.onGround) vertical = Math.max(0.22D, vertical);
                    target.motionX = direction.x * strength;
                    target.motionY = vertical + (pullOut && target.onGround ? 0.15D : 0.0D);
                    target.motionZ = direction.z * strength;
                    target.isAirBorne = true;
                    target.velocityChanged = true;
                    if (target instanceof EntityLiving) ((EntityLiving) target).getNavigator().clearPath();
                    m.element = Element.SORCERY;
                }
            }
        }


        // * Removes gravity for target. Removes fall damage.
        if (findIn(word, "undo") && findIn(next, "gravity") && useTargetedBlockMana(m, focal, 5)) {
            EntityUtils.undoGravity(target);
            target.fallDistance = 0;
            if (!world.isRemote && !target.onGround) {
                target.getEntityData().setBoolean(UndoGravityEvents.PROTECT_FALL_KEY, true);
            }
        }

        // * Undo Magic allows to remove magical entities
        if (findIn(word, "undo cancel") && findIn(next, "magic") && useTargetedBlockMana(m, focal, 10)) {
            if (target instanceof EntityChantPortal && !world.isRemote) {
                ((EntityChantPortal) target).closePortal();
            } else if (target instanceof EntityMagic) {
                ((EntityMagic) target).despawn();
            } else if (target instanceof EntityMagicConstruct) {
                ((EntityMagicConstruct) target).despawn();
            }

            if (m.castingTargeting != TARGET_ENTITIES && m.ray != null
                    && m.ray.typeOfHit == RayTraceResult.Type.BLOCK && !world.isRemote) {
                astramusfate.wizardry_tales.chanting.BarricadeManager.cancelAt(world, m.ray.getBlockPos());
                astramusfate.wizardry_tales.chanting.FrostCoatingManager.remove(world, m.ray.getBlockPos());
            } else if (!world.isRemote && caster != null) {
                astramusfate.wizardry_tales.chanting.BarricadeManager.cancelOwned(world, caster.getUniqueID());
            }

            if (target instanceof ISummonedCreature) {
                ((ISummonedCreature) target).onDespawn();
                ((ISummonedCreature) target).setLifetime(0);
            }

            if (caster instanceof EntityPlayerMP) {
                DisguiseManager.restore((EntityPlayerMP) caster);
                astramusfate.wizardry_tales.chanting.BlendInManager.cancel((EntityPlayerMP) caster);
            }
        }

        // * Moves target towards vector
        if (findIn(word, "move")) {
            float x;
            float y;
            float z;
            if (!findIn(next, ignore)) {
                x = getInteger(next, 0);
                y = getInteger(next2, 0);
                z = getInteger(next3, 0);
            } else {
                x = getInteger(next2, 0);
                y = getInteger(next3, 0);
                z = getInteger(next4, 0);
            }
            float distance = Math.abs(x) + Math.abs(y) + Math.abs(z);
            if (distance == 0.0F) {
                if (findIn(next, "look")) {
                    x = (float) target.getLookVec().x * potency;
                    y = (float) target.getLookVec().y * potency;
                    z = (float) target.getLookVec().z * potency;
                }
                if (findIn(next, "caster") && findIn(next2, "look") && caster != null) {
                    x = (float) caster.getLookVec().x * potency;
                    y = (float) caster.getLookVec().y * potency;
                    z = (float) caster.getLookVec().z * potency;
                }
                if (findIn(next, "caster") && findIn(next2, "inverted invert inv")
                        && findIn(next3, "look") && caster != null) {
                    x = (float) -caster.getLookVec().x * potency;
                    y = (float) -caster.getLookVec().y * potency;
                    z = (float) -caster.getLookVec().z * potency;
                }
                if (findIn(next, "inverted invert inv") && findIn(next2, "look")) {
                    x = (float) -target.getLookVec().x * potency;
                    y = (float) -target.getLookVec().y * potency;
                    z = (float) -target.getLookVec().z * potency;
                }
                distance = Math.abs(x) + Math.abs(y) + Math.abs(z);
            }

            boolean blockTarget = m.castingTargeting == TARGET_BLOCKS && m.ray != null
                    && m.ray.typeOfHit == RayTraceResult.Type.BLOCK;
            BlockPos sourceBlock = blockTarget ? getActionBlockPos(m, spellBlock) : null;

            if (blockTarget && distance > 0.0F) {
                BlockPos destinationBlock = sourceBlock.add(Math.round(x), Math.round(y), Math.round(z));
                if (useTargetedBlockMana(m, focal, Math.max(distance * distance, 1.0D), true)
                        && !world.isRemote && moveBlock(world, caster, sourceBlock, destinationBlock)) {
                    Wizard.conjureCircle(world, Element.SORCERY,
                            new Vec3d(destinationBlock.getX() + 0.5D, destinationBlock.getY() + 0.5D,
                                    destinationBlock.getZ() + 0.5D));
                }
            } else if (!blockTarget && distance > 0
                    && useTargetedBlockMana(m, focal, Math.max(distance * (target == caster ? 0.2D : 2.0D), 1.0D), true)
                    && !world.isRemote) {
                target.motionX = x * 0.1f;
                target.motionY = y * 0.1f;
                target.motionZ = z * 0.1f;
                target.velocityChanged = true;
                target.fallDistance = 0;
            }

        }

        // * Teleports target towards vector
        if (findIn(word, "teleport teleportation tp")) {
            float x;
            float y;
            float z;
            float additionalCost = 1.0F;
            boolean blockTarget = m.castingTargeting == TARGET_BLOCKS && m.ray != null
                    && m.ray.typeOfHit == RayTraceResult.Type.BLOCK;
            BlockPos sourceBlock = blockTarget ? getActionBlockPos(m, spellBlock) : null;
            if (findIn(previous, "focus focused") && findIn(next, "tp teleport")) {
                x = getInteger(next2, 0);
                y = getInteger(next3, 0);
                z = getInteger(next4, 0);
            } else if (!findIn(next, ignore)) {
                x = getInteger(next, 0);
                y = getInteger(next2, 0);
                z = getInteger(next3, 0);
            } else {
                x = getInteger(next2, 0);
                y = getInteger(next3, 0);
                z = getInteger(next4, 0);
            }
            // Let's allow some things like we do in commands?
            if (next.equals("~")) x = blockTarget ? sourceBlock.getX() : target.getPosition().getX();
            if (next2.equals("~")) y = blockTarget ? sourceBlock.getY() : target.getPosition().getY();
            if (next3.equals("~")) z = blockTarget ? sourceBlock.getZ() : target.getPosition().getZ();

            float distance = Math.abs(x) + Math.abs(y) + Math.abs(z);
            boolean isFocused = false;
            if (findIn(previous, "focus focused")) {
                distance = (float) target.getPosition().getDistance(Math.round(x), Math.round(y), Math.round(z));
                additionalCost = 1.15F;
                isFocused = true;
            }
            if (distance == 0.0F) {
                if (findIn(next, "look")) {
                    x = (float) target.getLookVec().x * potency;
                    y = (float) target.getLookVec().y * potency;
                    z = (float) target.getLookVec().z * potency;
                }
                if (findIn(next, "caster") && findIn(next2, "look") && caster != null) {
                    x = (float) caster.getLookVec().x * potency;
                    y = (float) (caster.getLookVec().y * potency) + 1.0F;
                    z = (float) caster.getLookVec().z * potency;
                }
                if (findIn(next, "caster") && findIn(next2, "inverted invert inv")
                        && findIn(next3, "look") && caster != null) {
                    x = (float) -caster.getLookVec().x * potency;
                    y = (float) (-caster.getLookVec().y * potency) + 1.0F;
                    z = (float) -caster.getLookVec().z * potency;
                }
                if (findIn(next, "inverted invert inv") && findIn(next2, "look")) {
                    x = (float) -target.getLookVec().x * potency;
                    y = (float) -target.getLookVec().y * potency;
                    z = (float) -target.getLookVec().z * potency;
                }
                distance = Math.abs(x) + Math.abs(y) + Math.abs(z);
            }

            double isCaster = target == caster ? 0.2 : 1.5;
            Element teleportElement = m.element == Element.MAGIC ? Element.SORCERY : m.element;

            if (blockTarget && distance > 0.0F) {
                BlockPos destinationBlock = isFocused
                        ? new BlockPos((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z))
                        : sourceBlock.add(Math.round(x), Math.round(y), Math.round(z));
                double blockDistance = Math.sqrt(sourceBlock.distanceSq(destinationBlock));
                if (useTargetedBlockMana(m, focal,
                        Math.max(blockDistance * 1.5D * additionalCost, 1.0D), true)
                        && !world.isRemote && moveBlock(world, caster, sourceBlock, destinationBlock)) {
                    Wizard.conjureCircle(world, teleportElement,
                            new Vec3d(sourceBlock.getX() + 0.5D, sourceBlock.getY() + 0.5D, sourceBlock.getZ() + 0.5D));
                    Wizard.conjureCircle(world, teleportElement,
                            new Vec3d(destinationBlock.getX() + 0.5D, destinationBlock.getY() + 0.5D,
                                    destinationBlock.getZ() + 0.5D));
                }
            } else if (!blockTarget && distance > 0
                    && useTargetedBlockMana(m, focal, Math.max(distance * isCaster * additionalCost, 1), true) && !world.isRemote) {
                if (!isFocused)
                    target.setPositionAndUpdate(target.posX + x, target.posY + y,
                            target.posZ + z);
                else
                    target.setPositionAndUpdate(x, y,
                            z);

                // A boat teleported below the waterline otherwise receives
                // buoyancy on its next update and can immediately float back
                // to its old level. Preserve a small downward impulse for
                // relative downward teleports such as `teleport 0 -1 0`.
                if (!isFocused && target instanceof EntityBoat && y < 0.0F) {
                    target.motionY = Math.min(target.motionY, y * 0.1D);
                    target.velocityChanged = true;
                }

                target.fallDistance = 0;
                Wizard.conjureCircle(world, teleportElement, target.getPositionVector());
                if (target instanceof EntityItem && m.hasEffects) {
                    world.playSound(null, target.getPosition(), WizardrySounds.BLOCK_ARCANE_WORKBENCH_SPELLBIND,
                            SoundCategory.PLAYERS, 0.4F, 1.2F + Solver.randFloat(-0.2F, 0.4F));
                }
            }
        }

        if (findIn(word, "change") && findIn(next, "dimension dimensions dims dim")
                && !containsWord(m.originalWords, "portal") &&
                target.world != null) {
            int init = target.world.provider.getDimension();
            int dimension = getInteger(next2, init);
            int cost = caster == target ? 100 : 1000;
            // All this to make things work properly
            if (dimension != init && !world.isRemote && target.getServer() != null) {
                if (target instanceof EntityPlayerMP) {
                    if (useTargetedBlockMana(m, focal, cost)) {
                        TalesTeleporter.teleportPlayer((EntityPlayerMP) target, dimension, target.posX, target.posY, target.posZ);
                        return;
                    }
                }
                if (target instanceof EntityLiving) {
                    if (useTargetedBlockMana(m, focal, cost)) {
                        TalesTeleporter.teleportEntity((EntityLivingBase) target, dimension, target.posX, target.posY, target.posZ);
                    }
                }
            }
        }

        // ! World-level Chanting actions. These are deliberately server-side.
        // * Changes the weather in the current dimension.
        if (findIn(word, "weather") && !world.isRemote) {
            String weather = next;
            boolean validWeather = findIn(weather, "clear sunny sun rain rainy thunder storm stormy");
            if (validWeather && world.getWorldInfo() != null && useTargetedBlockMana(m, focal, 25, true)) {
                if (findIn(weather, "clear sunny sun")) {
                    world.getWorldInfo().setRaining(false);
                    world.getWorldInfo().setThundering(false);
                    world.getWorldInfo().setRainTime(12000);
                    world.getWorldInfo().setThunderTime(12000);
                } else if (findIn(weather, "rain rainy")) {
                    world.getWorldInfo().setRaining(true);
                    world.getWorldInfo().setThundering(false);
                    world.getWorldInfo().setRainTime(12000);
                    world.getWorldInfo().setThunderTime(0);
                } else if (findIn(weather, "thunder storm stormy")) {
                    world.getWorldInfo().setRaining(true);
                    world.getWorldInfo().setThundering(true);
                    world.getWorldInfo().setRainTime(12000);
                    world.getWorldInfo().setThunderTime(12000);
                }
            }
        }

        // * Sets the time in the current dimension: day, night, or an explicit tick value.
        if (findIn(word, "time") && !world.isRemote) {
            long requestedTime = -1L;
            if (findIn(next, "day morning")) requestedTime = 1000L;
            else if (findIn(next, "noon midday")) requestedTime = 6000L;
            else if (findIn(next, "sunset evening")) requestedTime = 12000L;
            else if (findIn(next, "night midnight")) requestedTime = 18000L;
            else {
                int parsedTime = getInteger(next, -1);
                if (parsedTime >= 0) requestedTime = parsedTime;
            }
            if (requestedTime >= 0 && useTargetedBlockMana(m, focal, 20, true)) {
                world.setWorldTime(requestedTime);
            }
        }

        // ! Only Living ones:
        if (!(target instanceof EntityLivingBase)) return;
        EntityLivingBase living = (EntityLivingBase) target;

        // * Undo Magic allows to remove magical effects
        if (findIn(word, "undo cancel") && findIn(next, "magic")) {
            if (!world.isRemote) {
                ChantAdvancedPower.dispelReflectShieldTransform(living);
                NBTTagCompound data = living.getEntityData();
                if (data.hasKey(ChantPower.SILENCE_UNTIL)
                        && useTargetedBlockMana(m, focal, 10, true)) {
                    living.setSilent(data.getBoolean(ChantPower.SILENCE_WAS_SILENT));
                    data.removeTag(ChantPower.SILENCE_UNTIL);
                    data.removeTag(ChantPower.SILENCE_WAS_SILENT);
                    int dimension = living.world.provider.getDimension();
                    PacketMagic.net.sendToDimension(new PacketMute(living.getEntityId(), dimension, 0), dimension);
                }
            }
            if (!world.isRemote && living.getEntityData().hasKey(ChantPower.SIZE_UNTIL)
                    && useTargetedBlockMana(m, focal, 10, true)) {
                ChantPower.expireSize(living);
            }
            if (living instanceof EntityPlayerMP
                    && astramusfate.wizardry_tales.chanting.FlyManager.isActive((EntityPlayerMP) living)
                    && useTargetedBlockMana(m, focal, 10, true)) {
                astramusfate.wizardry_tales.chanting.FlyManager.stop((EntityPlayerMP) living, true);
            }
            boolean chantFrozen = astramusfate.wizardry_tales.chanting.FrozenEntityManager.isFrozen(living);
            boolean frostEffectPresent = living.isPotionActive(electroblob.wizardry.registry.WizardryPotions.frost);
            if (chantFrozen && !frostEffectPresent
                    && useTargetedBlockMana(m, focal, 10, true)) {
                // The manager owns a separate server-side movement lock; clear it even
                // if another effect already removed the frost potion.
                astramusfate.wizardry_tales.chanting.FrozenEntityManager.unfreeze(living);
            }
            for (PotionEffect effect : Lists.newArrayList(living.getActivePotionEffects())) {
                if (chantFrozen && effect.getPotion() == electroblob.wizardry.registry.WizardryPotions.frost) {
                    // For a Chanting freeze, remove the potion and movement lock together
                    // so the world tick cannot immediately pin the entity again.
                    double dispelCost = (Solver.asSeconds(effect.getDuration()) / 5)
                            + (effect.getAmplifier() * effect.getAmplifier());
                    if (useTargetedBlockMana(m, focal, dispelCost)) {
                        astramusfate.wizardry_tales.chanting.FrozenEntityManager.unfreeze(living);
                    }
                    continue;
                }
                if (!(effect.getPotion() instanceof Curse) && useTargetedBlockMana(m, focal, (Solver.asSeconds(effect.getDuration()) / 5) + (effect.getAmplifier() * effect.getAmplifier()))) {
                    living.removePotionEffect(effect.getPotion());
                }
            }
        }

        // * Applies potion effect
        if (findIn(word, "apply")) {
            //if (next.split(":").length <= 1) next = "minecraft:" + next;
            Potion potion = null;
            int specificCost = 0;
            try {
                potion = Potion.getPotionFromResourceLocation(next);
                if (potion == null) {
                    for (ResourceLocation location : Potion.REGISTRY.getKeys()) {
                        Potion p = Potion.getPotionFromResourceLocation(location.toString());
                        if (p != null && findIn(next, Objects.requireNonNull(p.getRegistryName()).getResourcePath().replace(":", " ").replace(".", " "))) {
                            potion = p;
                        }
                    }

                }
                Potion finalPotion = potion;
                if (Arrays.stream(Tales.chanting.applyBlacklist)
                        .anyMatch(p -> p.equals(finalPotion != null ?
                                Objects.requireNonNull(finalPotion.getRegistryName()).toString() : null))) {
                    potion = null;
                }
            } catch (Exception ignore) {
                Aterna.chant((EntityPlayer) caster, "Effect is not found!");
            }
            if (potion != null) {
                ResourceLocation resource = potion.getRegistryName();
                if (resource != null) {
                    for (String value : Tales.chanting.applySpecificCost.clone()) {
                        String id = value.split(" ")[0];
                        String number = value.split(" ")[1];
                        if (id.equalsIgnoreCase(resource.toString())) {
                            specificCost = getInteger(number, 0);
                        }
                    }
                }
                PotionEffect activeEffect = living.getActivePotionEffect(potion);
                int effectDuration = Solver.asTicks(duration);
                int effectAmplifier = Math.max((int) (potency - 1), 0);
                if (secondVoiceEnhancements && activeEffect != null) {
                    effectDuration = Math.max(effectDuration, activeEffect.getDuration());
                    effectAmplifier = Math.max(effectAmplifier, activeEffect.getAmplifier());
                } else if (m.sustainedPulse && activeEffect != null
                        && effectAmplifier > activeEffect.getAmplifier()) {
                    // A Beam's increasing power should upgrade its own weaker
                    // previous pulse even while that potion effect has plenty
                    // of time left. Preserve the remaining time on upgrade.
                    effectDuration = Math.max(effectDuration, activeEffect.getDuration());
                }
                // Apply uses vanilla potion swirls; off fx remains the explicit way to hide them.
                boolean showPotionParticles = m.hasEffects;
                PotionEffect effect = new PotionEffect(potion, effectDuration, effectAmplifier,
                        false, showPotionParticles);
                if (!secondVoiceEnhancements && activeEffect != null
                        && !(m.sustainedPulse && effectAmplifier > activeEffect.getAmplifier())
                        && (activeEffect.getAmplifier() > effect.getAmplifier()
                        || activeEffect.getDuration() > effect.getDuration() / 2)) {
                    return;
                }
                if (living.isPotionApplicable(effect) && useTargetedBlockMana(m, focal, ((potency * potency) * (duration / 10))
                        + specificCost, true)) {
                    if (!world.isRemote) {
                        if (potion == TalesEffects.entangled) {
                            EntangledEffect.applyAndSyncToTrackers(living, effectDuration, effectAmplifier,
                                    showPotionParticles);
                        } else {
                            living.addPotionEffect(effect);
                        }
                        m.visualPotionApplied = resource.toString();
                        if (m.hasEffects) ChantPowerVisuals.emitApplySurround(living, m.element);
                    }
                    m.isBuff = true;
                }
            }
        }

        // * Attacks with Magic of some said type. A block impact in a mixed
        // Beam chant uses the caster as the legacy fallback target; never let
        // that fallback turn an entity-only Attack into self-damage.
        boolean validBeamAttackTarget = !m.sustainedPulse
                || (m.castingTargeting == TARGET_ENTITIES
                && m.ray != null
                && m.ray.typeOfHit == RayTraceResult.Type.ENTITY
                && m.ray.entityHit != null
                && m.ray.entityHit != caster
                && m.ray.entityHit == living);
        if (findIn(word, "attack") && validBeamAttackTarget &&
                useTargetedBlockMana(m, focal, potency * potency, true)) {
            Sage.smartDamage("magic", caster, living, potency * 5.0F);
            m.element = Element.SORCERY;
        }

        // * Heals for certain amount of HP
        if (findIn(word, "heal")) {
            if (useTargetedBlockMana(m, focal, potency * potency, true)) {
                if (secondVoiceEnhancements) {
                    living.setHealth(living.getMaxHealth());
                } else if (!TalesEffects.isUndeadInclMobs(living)) {
                    living.heal(potency);
                } else {
                    Sage.causeDamage(MagicDamage.DamageType.RADIANT, caster, living, potency * 2);
                    living.setFire(2);
                }
                if (secondVoiceEnhancements && living instanceof EntityPlayer) {
                    EntityPlayer healedPlayer = (EntityPlayer) living;
                    healedPlayer.getFoodStats().setFoodLevel(20);
                    healedPlayer.getFoodStats().setFoodSaturationLevel(20.0F);
                }
                m.element = Element.HEALING;
                m.isBuff = true;
            }
        }

        // * Satiates target for some Food points with Magic
        if (findIn(word, "saturate satiate satiety")) {
            if (target instanceof EntityPlayer && useTargetedBlockMana(m, focal, potency * potency, true)) {
                EntityPlayer player = (EntityPlayer) target;
                player.getFoodStats().addStats(m.potency.getNumber().intValue(), 0.1F);
                m.element = Element.HEALING;
                m.isBuff = true;
            }
        }

        // * Show feature! Requires player caster since we need to show things to someone.
        if (findIn(word, "show") && playerCaster != null) {
            if (findIn(next, "potion potions")) {
                Collection<PotionEffect> potions = living.getActivePotionEffects();

                if (!potions.isEmpty()) {
                    StringBuilder builder = new StringBuilder();
                    potions.forEach(pot -> {
                        if (pot.getPotion().getRegistryName() != null)
                            builder.append(pot.getPotion().getRegistryName().toString()).append(" ");
                    });
                    String result = builder.toString();
                    if (!world.isRemote)
                        Aterna.message(playerCaster, result);
                }
            }
        }

        // * Create wood item!
        if (findIn(word, "create") && living instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) living;
            Item item = findItemByIdOrPath(next);
            ResourceLocation resource = null;
            if (item != null) resource = Item.REGISTRY.getNameForObject(item);
            if (item == null) {
                Block block = findBlockByIdOrPath(next);
                if (block != null) {
                    Item blockItem = Item.getItemFromBlock(block);
                    if (blockItem != null && blockItem != Items.AIR) {
                        item = blockItem;
                        resource = Block.REGISTRY.getNameForObject(block);
                    }
                }
            }
            int cost = -1;
            try {
                if (item == null) {
                    for (ResourceLocation location : Item.REGISTRY.getKeys()) {
                        Item i = Item.REGISTRY.getObject(location);
                        if (i != null && findIn(next, String.valueOf(location))) {
                            item = i;
                            resource = location;
                        }
                    }
                }
                if (item == null) {
                    for (ResourceLocation location : Block.REGISTRY.getKeys()) {
                        Block b = Block.REGISTRY.getObject(location);
                        if (b != Blocks.AIR) {
                            Item i = Item.getItemFromBlock(b);
                            if (findIn(next, i.getUnlocalizedName().replace(":", " "))) {
                                item = i;
                                resource = location;
                            }
                        }
                    }
                }
            } catch (Exception ignore) {
            }
            if (resource != null) {
                if (Tales.chanting.createUsesBlacklist) {
                    cost = Math.max(0, Tales.chanting.createDefaultCost);
                    final String resourceName = resource.toString();
                    if (Arrays.stream(Tales.chanting.createBlacklist)
                            .anyMatch(id -> id.equalsIgnoreCase(resourceName))) {
                        item = null;
                    }
                } else {
                    for (String value : Tales.chanting.createCostList.clone()) {
                        String[] entry = value.trim().split("\\s+");
                        if (entry.length >= 2 && entry[0].equalsIgnoreCase(resource.toString())) {
                            int configuredCost = getInteger(entry[1], -1);
                            if (configuredCost >= 0) cost = configuredCost;
                            break;
                        }
                    }
                    if (cost < 0) item = null;
                }
            }
            if (item != null && cost >= 0 && useTargetedBlockMana(m, focal, cost, true)) {
                Thief.addItem(player, Thief.stack(item));
            }
            m.element = Element.EARTH;
        }
    }

    @Nullable
    private static Spell findSpellByIdOrPath(String input) {
        if (input == null || input.trim().isEmpty()) return Spells.none;
        String requested = input.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        if (requested.indexOf(':') >= 0) {
            Spell exact = Spell.get(requested);
            return exact == null ? Spells.none : exact;
        }

        List<Spell> matches = new ArrayList<>();
        for (Spell candidate : Spell.registry.getValuesCollection()) {
            ResourceLocation id = candidate.getRegistryName();
            if (id != null && id.getResourcePath().equalsIgnoreCase(requested)) matches.add(candidate);
        }
        for (Spell candidate : matches) {
            ResourceLocation id = candidate.getRegistryName();
            if (id != null && "ancientspellcraft".equalsIgnoreCase(id.getResourceDomain())) return candidate;
        }
        return matches.isEmpty() ? Spells.none : matches.get(0);
    }

    @Nullable
    private static Item findItemByIdOrPath(String input) {
        if (input == null || input.trim().isEmpty()) return null;
        String requested = input.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        ResourceLocation resource = new ResourceLocation(requested);
        Item exact = Item.REGISTRY.getObject(resource);
        if (exact != null) return exact;
        if (requested.indexOf(':') < 0) {
            for (ResourceLocation id : Item.REGISTRY.getKeys()) {
                if (id.getResourcePath().equalsIgnoreCase(requested)) {
                    Item item = Item.REGISTRY.getObject(id);
                    if (item != null) return item;
                }
            }
        }
        return null;
    }

    @Nullable
    private static Block findBlockByIdOrPath(String input) {
        if (input == null || input.trim().isEmpty()) return null;
        String requested = input.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        ResourceLocation resource = new ResourceLocation(requested);
        Block exact = Block.REGISTRY.getObject(resource);
        if (exact != null && exact != Blocks.AIR) return exact;
        if (requested.indexOf(':') < 0) {
            for (ResourceLocation id : Block.REGISTRY.getKeys()) {
                if (id.getResourcePath().equalsIgnoreCase(requested)) {
                    Block block = Block.REGISTRY.getObject(id);
                    if (block != null && block != Blocks.AIR) return block;
                }
            }
        }
        return null;
    }

    /**
     * @param spell - whole spell, containing all words
     * @param i     - index on which word we are
     * @param x     - index we will try to get
     * @return returns Word at x position further then i
     */
    public static String getWord(String[] spell, int i, int x) {
        return i + x < spell.length ? spell[i + x] : "";
    }

    /**
     * @param spell - whole spell, containing all words
     * @param i     - index on which word we are
     * @param x     - index we will try to get
     * @return returns Word at x position further then i
     */
    public static String getWord(List<String> spell, int i, int x) {
        return i + x < spell.size() ? spell.get(i + x) : "";
    }

    /*
    public static void applyActions(List<String> words, SpellParams mods, List<String> set){
        // Initial setup!
        String word = words.get(0);
        String next = words.get(1);
        String next2 = words.get(2);
        String next3 = words.get(3);
        String next4 = words.get(4);
        String previous = words.get(5);

        World world = mods.focal.world;
        if(world == null){
            world = mods.target.world;
            if (world == null){
                throw new RuntimeException("World is null!");
            }
        }

        String shape = mods.shape.val();
        Entity focal = mods.focal;
        BlockPos spellBlock = mods.spellBlock;
        if (spellBlock == null) spellBlock = focal.getPosition();
        EntityLivingBase caster = getCaster(focal);
        Entity target = mods.target;
        boolean isServer = mods.isServer;
        int castingTargeting = mods.castingTargeting;

        float potency = mods.potency.num();
        float duration = mods.duration.num();
        float range = mods.range.num();
        float lifetime = mods.lifetime.num();

        if (target == null) return;

        if(findIn(word, "ignite") && useMana(focal, 2 * duration, true)){
            if (mods.castingTargeting != 1 && target instanceof EntityLivingBase) {
                target.setFire((int) duration);
            }
            if (mods.castingTargeting != 2) {
                BlockPos pos;
                if(mods.spellBlock == null) pos = spellBlock;
                else pos = mods.spellBlock.offset(mods.ray.sideHit.getOpposite());

                if (world.isAirBlock(pos)) {
                    if (!world.isRemote && BlockUtils.canPlaceBlock(caster, world, pos)) {
                        world.setBlockState(pos, Blocks.FIRE.getDefaultState());
                    }
                }
            }

        }

        if (findIn(word, "attack") && findIn(next, "with")){
            if (useMana(focal, potency * potency, true)) {
                Sage.smartDamage(next2, caster, target, potency);
            }
        }

        if (findIn(word, "accelerate")){
            IBlockState state = world.getBlockState(spellBlock);

            if(mods.castingTargeting != 2 && state.getBlock() == Blocks.AIR){

                TileEntity tile = world.getTileEntity(spellBlock);
                if (tile instanceof ITickable){
                    ITickable tickable = (ITickable) tile;
                    tickable.update();
                }

                if(state.getBlock().getTickRandomly()){
                    state.getBlock().randomTick(world, spellBlock,state, world.rand);
                }
            }
        }

        if (findIn(word, "remove") && mods.castingTargeting != 2){
            IBlockState state = world.getBlockState(spellBlock);

            if(state.getBlock() == WizardryBlocks.spectral_block){

                if(isServer){
                    // Dispelling of blocks
                    world.setBlockToAir(spellBlock);
                }else{
                    ParticleBuilder.create(ParticleBuilder.Type.FLASH).pos(spellBlock.getX() + 0.5, spellBlock.getY() + 0.5, spellBlock.getZ() + 0.5).scale(3)
                            .clr(0.75f, 1, 0.85f).spawn(world);
                }

                return;
            }
        }

        if (findIn(word, "place") && mods.castingTargeting != 2){
            IBlockState state = world.getBlockState(spellBlock);

            if(caster != null && caster.isSneaking() && state.getBlock() == WizardryBlocks.spectral_block){

                if(isServer){
                    // Dispelling of blocks
                    world.setBlockToAir(spellBlock);
                }else{
                    ParticleBuilder.create(ParticleBuilder.Type.FLASH).pos(spellBlock.getX() + 0.5, spellBlock.getY() + 0.5, spellBlock.getZ() + 0.5).scale(3)
                            .clr(0.75f, 1, 0.85f).spawn(world);
                }

                return;
            }

            if(!isServer){
                ParticleBuilder.create(ParticleBuilder.Type.FLASH).pos(spellBlock.getX() + 0.5, spellBlock.getY() + 0.5, spellBlock.getZ() + 0.5).scale(3)
                        .clr(0.75f, 1, 0.85f).spawn(world);
            }

            if(BlockUtils.canBlockBeReplaced(world, spellBlock)){

                if(isServer){

                    world.setBlockState(spellBlock, WizardryBlocks.spectral_block.getDefaultState());

                    if(world.getTileEntity(spellBlock) instanceof TileEntityTimer){
                        ((TileEntityTimer) Objects.requireNonNull(world.getTileEntity(spellBlock))).setLifetime(Solver.asTicks(duration));
                    }
                }

                return;
            }
        }

        if (findIn(word, "grow")){
            IBlockState state = world.getBlockState(spellBlock);

            if(mods.castingTargeting != 2 && state.getBlock() instanceof IGrowable){

                IGrowable plant = (IGrowable)state.getBlock();

                if(plant.canGrow(world, spellBlock, state, !isServer) && useMana(focal, 10, true)){
                    if(isServer){
                        if(plant.canUseBonemeal(world, world.rand, spellBlock, state)){
                            plant.grow(world, world.rand, spellBlock, state);
                        }
                    }else{
                        // Yes, it's meant to be 0, and it automatically changes it to 15.
                        ItemDye.spawnBonemealParticles(world, spellBlock, 0);
                    }
                }
            }

            if (mods.castingTargeting != TARGET_BLOCKS
                    && (mods.castingTargeting == TARGET_ENTITIES
                    || target.getDistanceSq(spellBlock.getX() + 0.5D, spellBlock.getY(),
                    spellBlock.getZ() + 0.5D) < 4.0D)) {
                if (target instanceof EntityLivingBase && useMana(focal, duration * 2)){
                    astramusfate.wizardry_tales.potion.EntangledEffect.applyAndSyncToTrackers(
                            (EntityLivingBase) target, Solver.asTicks(duration), 2);
                }
            }
        }


        if (findIn(word, "heal")){
            if (useMana(focal, potency * potency, true)) {
                if (target instanceof EntityLivingBase) {
                    EntityLivingBase living = (EntityLivingBase) target;
                    if (!living.isEntityUndead()) {
                        living.heal(potency);
                    } else {
                        Sage.causeDamage(MagicDamage.DamageType.RADIANT, caster, living, potency * 2);
                        living.setFire(2);
                    }

                }
            }
        }

        if (findIn(word, "disarm") && useMana(focal, 10, true)){
            if (target instanceof EntityPlayer){
                EntityPlayer living = (EntityPlayer) target;
                if(!living.getHeldItemMainhand().isEmpty()){
                    if(isServer){
                        EntityItem item = living.entityDropItem(living.getHeldItemMainhand(), 0);
                        // Makes the item move towards the caster
                        if (item != null) {
                            Tenebria.moveTowards(item, focal.posX, focal.posZ);
                        }
                    }
                    living.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
                }
            }
        }

        if(findIn(word, "turn") && findIn(next, "around") && useMana(focal, potency, true)){
            target.turn(potency * 2, potency * 2);
        }

        if (findIn(word, "apply") && target instanceof EntityLivingBase){
                if (next.split(":").length <= 1) next= "minecraft:"+next;
                Potion potion = null;
                try {
                    potion = Potion.getPotionFromResourceLocation(next);
                    Potion finalPotion = potion;
                    if (Arrays.stream(Tales.chanting.applyBlacklist)
                            .anyMatch(p -> p.equals(finalPotion != null ?
                                    Objects.requireNonNull(finalPotion.getRegistryName()).toString() : null))){
                        potion = null;
                    }

                }catch (Exception ignore){}

                if (potion != null && useMana(focal, potency * (duration/10), true)) {
                    if (isServer) {
                        int ticks = Solver.asTicks(duration);
                        int amplifier = Math.max((int) (potency - 1), 0);
                        ResourceLocation potionId = potion.getRegistryName();
                        PotionEffect effect = new PotionEffect(potion, ticks, amplifier, false, m.hasEffects);
                        ((EntityLivingBase) target).addPotionEffect(effect);
                        if (m.hasEffects) ChantPowerVisuals.emitApplySurround((EntityLivingBase) target, m.element);
                        if (potionId != null) {
                            m.visualPotionApplied = potionId.toString();
                        }
                    }
                }

                //Wizard.conjureCircle(world, "construct", target.getPositionVector());

        }

        if (findIn(word, "undo") && findIn(next, "gravity") && useMana(focal, 5)){
            EntityUtils.undoGravity(target);
        }

        if(findIn(word, "move")){
            float x;
            float y;
            float z;
            if(!findIn(next, ignore)) {
                x = getFloat(next, 0.0F);
                y = getFloat(next2, 0.0F);
                z = getFloat(next3, 0.0F);
            }else{
                x = getFloat(next2, 0.0F);
                y = getFloat(next3, 0.0F);
                z = getFloat(next4, 0.0F);
            }
            float distance = Math.abs(x) + Math.abs(y) + Math.abs(z);
            if(useMana(focal, distance * distance, true)) {
                target.setVelocity(x * 0.1f, y * 0.1f, z * 0.1f);
                target.velocityChanged = true;
                target.fallDistance = 0;
            }

        }

        // Depends on shape
        if (shape.equals(shape_minion) && findIn(word, "summon") && isServer) {
            try {
                set.remove("summon");
                set.remove(next);
            }catch (Exception ignore){}

            if (next.split(":").length <= 1) next= "ebwizardry:"+ next;

            EntityLiving entity = null;
            try {
                entity = (EntityLiving) Objects.requireNonNull(ForgeRegistries.ENTITIES.getValue(Tales.toResourceLocation(next)))
                        .newInstance(world);
                if (Arrays.asList(Tales.chanting.minionBlacklist).contains(next))
                    entity = null;

            }catch (Exception ignore){}

            if (entity instanceof ISummonedCreature) {
                if (mods.hasOwner) ((ISummonedCreature) entity).setCaster(caster);
                ((ISummonedCreature) entity).setLifetime(mods.lifetime.num() < 0.0F ? 1 :
                        Solver.asTicks(mods.lifetime.num()));
                BlockPos pos = BlockUtils.findNearbyFloorSpace(focal, (int) (2 + mods.range.num()/4), 4);
                if (pos != null && useMana(focal, ((mods.lifetime.num()/10F) * (mods.health.num()/2F) * mods.potency.num())/5F
                        , true)) {
                    entity.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                    entity.onInitialSpawn(world.getDifficultyForLocation(new BlockPos(pos)), null);
                    ((ISummonedCreature) entity).onSpawn();
                    entity.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(mods.health.num());
                    entity.setHealth(entity.getMaxHealth()); // Need to set this because we may have just modified the value
                    entity.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(mods.potency.num());
                    entity.getEntityData().setBoolean("wizardry_tales_chant_summon", true);
                    Tenebria.create(world, entity);

                    world.playSound(focal.posX, focal.posY, focal.posZ, WizardrySounds.ENTITY_ZOMBIE_SPAWNER_SPAWN,
                            SoundCategory.PLAYERS, 0.7f, 1.0f, true);
                }
            }
        }

        if (findIn(shape, shape_construct)){
            if(findIn(word, "teleport")){
                float x;
                float y;
                float z;
                if(!findIn(next, ignore)) {
                    x = getFloat(next, 0.0F);
                    y = getFloat(next2, 0.0F);
                    z = getFloat(next3, 0.0F);
                }else{
                    x = getFloat(next2, 0.0F);
                    y = getFloat(next3, 0.0F);
                    z = getFloat(next4, 0.0F);
                }

                if (Math.abs(x + y + z) == 0.0F){
                    x = (float) ((spellBlock.getX() + 0.5) - target.getPositionVector().x);
                    y = (float) (spellBlock.getY() - target.getPositionVector().y);
                    z = (float) ((spellBlock.getZ() + 0.5) - target.getPositionVector().z);
                }

                Vec3d pos = target.getPositionVector();
                Vec3d targetPos = target.getPositionVector().add(new Vec3d(x,y,z));

                if(lifetime != 0.0F){
                    EntityCircleTeleportation circle1 = new EntityCircleTeleportation(world);
                    circle1.setLocation("u_sorcery");
                    circle1.setSizeMultiplier(5.0f);
                    EntityCircleTeleportation circle2 = new EntityCircleTeleportation(world);
                    circle2.setLocation("u_sorcery");
                    circle2.setSizeMultiplier(5.0f);

                    if (mods.hasOwner) {
                        circle1.setCaster(caster);
                        circle2.setCaster(caster);
                    }

                    if (mods.canAlly){ circle1.workOnAllies(); circle2.workOnAllies();}

                    circle1.setPosition(pos.x, pos.y, pos.z);
                    circle1.setStoredPosition(new Vec3d(targetPos.x, targetPos.y + 0.1, targetPos.z));
                    circle1.setLifetime(Solver.asTicks(lifetime));

                    //circle2.setPosition(targetPos.x, targetPos.y, targetPos.z);
                    //circle2.setStoredPosition(new Vec3d(pos.x, pos.y + 0.1, pos.z));
                    //circle2.setLifetime(Solver.asTicks(lifetime));

                    Tenebria.create(world, circle1);
                    //target.setPositionAndUpdate(targetPos.x, targetPos.y, targetPos.z);
                    //Tenebria.create(world, circle2);


                    world.playSound(target.posX, target.posY, target.posZ, SoundEvents.ITEM_CHORUS_FRUIT_TELEPORT,
                            SoundCategory.PLAYERS, 0.7f, 1.0f, true);
                }
            }

            if (findIn(word, "summon") && isServer) {
                try {
                    set.remove("summon");
                    set.remove(next);
                }catch (Exception ignore){}

                if (next.split(":").length <= 1) next= "ebwizardry:"+ next;

                Entity entity = null;
                try {
                    entity = Objects.requireNonNull(ForgeRegistries.ENTITIES.getValue(Tales.toResourceLocation(next)))
                            .newInstance(world);
                    if (Arrays.asList(Tales.chanting.constructBlacklist).contains(next))
                        entity = null;

                }catch (Exception ignore){}

                if (entity != null) {
                    if (entity instanceof EntityMagicConstruct) {
                        if (mods.hasOwner)((EntityMagicConstruct) entity).setCaster(caster);
                        ((EntityMagicConstruct) entity).lifetime = (lifetime < 0.0F ? 1 : Solver.asTicks(lifetime));
                        ((EntityMagicConstruct) entity).damageMultiplier = potency / 100F;
                    }else if (entity instanceof EntityMagic){
                        if (mods.hasOwner) ((EntityMagic) entity).setCaster(caster);
                        ((EntityMagic) entity).setLifetime(lifetime < 0.0F ? 1 : Solver.asTicks(lifetime));
                        ((EntityMagic) entity).damageMultiplier = potency / 100F;
                    }
                    int type = 0;
                    if (entity instanceof EntityScaledConstruct){
                        type = 1;
                        ((EntityScaledConstruct) entity).setSizeMultiplier(2 + mods.size.num());
                    }else if (entity instanceof EntityMagicScaled){
                        type = 2;
                        ((EntityMagicScaled) entity).setSizeMultiplier(2 +  mods.size.num());
                    }

                    entity.setPosition(spellBlock.getX() + 0.5, spellBlock.getY(), spellBlock.getZ() + 0.5);


                    if (useMana(focal, type > 0 ? lifetime *  mods.size.num() * (potency/100F) : lifetime * (potency/100F), true)) {
                        entity.getEntityData().setBoolean("wizardry_tales_chant_summon", true);
                        Tenebria.create(world, entity);
                        world.playSound(focal.posX, focal.posY, focal.posZ, WizardrySounds.ENTITY_ZOMBIE_SPAWNER_SPAWN,
                                SoundCategory.PLAYERS, 0.7f, 1.0f, true);
                    }
                }
            }
        }else {
            if (findIn(word, "teleport")) {
                float x;
                float y;
                float z;
                if (!findIn(next, ignore)) {
                    x = getFloat(next, 0.0F);
                    y = getFloat(next2, 0.0F);
                    z = getFloat(next3, 0.0F);
                } else {
                    x = getFloat(next2, 0.0F);
                    y = getFloat(next3, 0.0F);
                    z = getFloat(next4, 0.0F);
                }

                if (Math.abs(x + y + z) == 0.0F) {
                    x = (float) ((spellBlock.getX() + 0.5) - target.getPositionVector().x);
                    y = (float) (spellBlock.getY() - target.getPositionVector().y);
                    z = (float) ((spellBlock.getZ() + 0.5) - target.getPositionVector().z);
                }

                Vec3d pos = target.getPositionVector();
                Vec3d targetPos = target.getPositionVector().add(new Vec3d(x, y, z));
                float distance = (float) pos.distanceTo(targetPos);

                if (lifetime > 0.0F && SpellCreation.useMana(focal, (distance * distance) / 100F)) {
                    EntityMagicCircle circle1 = new EntityMagicCircle(world);
                    circle1.setChantingVisual(true);
                    circle1.setLocation("u_sorcery");
                    circle1.setSizeMultiplier(5.0f);
                    EntityMagicCircle circle2 = new EntityMagicCircle(world);
                    circle2.setChantingVisual(true);
                    circle2.setLocation("u_sorcery");
                    circle2.setSizeMultiplier(5.0f);

                    if (mods.hasOwner) {
                        circle1.setCaster(caster);
                        circle2.setCaster(caster);
                    }

                    circle1.setPosition(pos.x, pos.y, pos.z);
                    circle1.setLifetime(Solver.asTicks(2));

                    circle2.setPosition(targetPos.x, targetPos.y, targetPos.z);
                    circle2.setLifetime(Solver.asTicks(2));

                    Tenebria.create(world, circle1);
                    target.setPositionAndUpdate(targetPos.x, targetPos.y + 0.1, targetPos.z);
                    target.fallDistance = 0;
                    Tenebria.create(world, circle2);


                    world.playSound(target.posX, target.posY, target.posZ, SoundEvents.ITEM_CHORUS_FRUIT_TELEPORT,
                            SoundCategory.PLAYERS, 0.7f, 1.0f, true);
                }
            }
        }
    }
    */

    private static final class DelayedTargetContext {
        @Nullable private Entity target;
        private int targeting;
        @Nullable private RayTraceResult impact;

        private DelayedTargetContext(@Nullable Entity target, int targeting, @Nullable RayTraceResult impact) {
            this.target = target;
            this.targeting = targeting;
            this.impact = impact;
        }

        private void capture(SpellParams params) {
            if (params.target != null) target = params.target;
            targeting = params.castingTargeting;
            if (params.ray != null && params.ray.typeOfHit != RayTraceResult.Type.MISS) {
                impact = params.ray;
            }
        }
    }

    @Nullable
    public static EntityLivingBase getCaster(Entity focal) {
        if (focal instanceof EntityLivingBase) return (EntityLivingBase) focal;
        if (focal instanceof EntityMagic) return ((EntityMagic) focal).getCaster();
        return null;
    }


}
