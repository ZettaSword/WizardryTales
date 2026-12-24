package astramusfate.wizardry_tales.chanting.telepathy;

import astramusfate.wizardry_tales.api.wizardry.Race;
import astramusfate.wizardry_tales.api.wizardry.RacialData;
import astramusfate.wizardry_tales.chanting.ChantSkillTree;
import astramusfate.wizardry_tales.chanting.MagicalLoad;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.ChantWorker;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.cap.ISoul;
import astramusfate.wizardry_tales.data.cap.Mana;
import astramusfate.wizardry_tales.data.chanting.SpellParams;
import astramusfate.wizardry_tales.data.packets.PacketOpenTelepathy;
import astramusfate.wizardry_tales.events.ExplosionRepairManager;
import astramusfate.wizardry_tales.data.ExplosionRepairData;
import astramusfate.wizardry_tales.entity.construct.EntityChantShieldVisual;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockFarmland;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Server-side extraction and privacy filtering for Telepathy. Raw NBT is never sent. */
public final class TelepathyService {
    private static final Logger LOGGER = LogManager.getLogger(TelepathyService.class);
    public interface EntityInfoProvider { void append(Entity entity, TelepathySnapshot snapshot); }
    public interface BlockInfoProvider { void append(World world, BlockPos pos, IBlockState state, TelepathySnapshot snapshot); }
    private static final List<EntityInfoProvider> ENTITY_PROVIDERS = new CopyOnWriteArrayList<>();
    private static final List<BlockInfoProvider> BLOCK_PROVIDERS = new CopyOnWriteArrayList<>();

    private TelepathyService() { }

    /** Compatibility hook for other mods; providers should add sanitized, gameplay-relevant lines only. */
    public static void registerEntityProvider(EntityInfoProvider provider) {
        if (provider != null && !ENTITY_PROVIDERS.contains(provider)) ENTITY_PROVIDERS.add(provider);
    }

    /** Compatibility hook for other mods; providers should not include arbitrary NBT. */
    public static void registerBlockProvider(BlockInfoProvider provider) {
        if (provider != null && !BLOCK_PROVIDERS.contains(provider)) BLOCK_PROVIDERS.add(provider);
    }

    public static int informationUnits(SpellParams spell) {
        if (spell == null) return 1;
        try {
            if (spell.castingTargeting == 1 && spell.ray != null && spell.ray.typeOfHit == RayTraceResult.Type.BLOCK) {
                BlockPos pos = spell.ray.getBlockPos();
                if (pos == null || !spell.world.isBlockLoaded(pos)) return 1;
                TileEntity tile = spell.world.getTileEntity(pos);
                return 3 + (tile instanceof IInventory ? 4 : 0)
                        + (tile != null && tile.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null) ? 4 : 0)
                        + (tile != null && tile.hasCapability(CapabilityEnergy.ENERGY, null) ? 2 : 0)
                        + (tile != null && tile.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null) ? 2 : 0);
            }
            Entity target = spell.target;
            int units = 3;
            if (target instanceof EntityLivingBase) {
                EntityLivingBase living = (EntityLivingBase) target;
                units += living.getActivePotionEffects().size();
                units += living.getAttributeMap().getAllAttributes().size();
                for (ItemStack stack : living.getArmorInventoryList()) if (stack != null && !stack.isEmpty()) units += 2;
                if (living instanceof EntityPlayer) units += 8;
            }
            return Math.max(1, Math.min(256, units));
        } catch (RuntimeException ignored) { return 1; }
    }

    public static void inspect(EntityLivingBase caster, SpellParams spell) {
        if (!(caster instanceof EntityPlayerMP) || spell == null || caster.world.isRemote) return;
        EntityPlayerMP player = (EntityPlayerMP) caster;
        int maxRange = Math.max(1, Math.min(64, Tales.chanting.telepathySightRange));
        double range = Math.max(1.0D, Math.min(maxRange, spell.range.num()));
        RayTraceResult hit = spell.ray;
        if (spell.castingTargeting == 1) {
            if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
                player.sendMessage(new net.minecraft.util.text.TextComponentString("Telepathy needs a visible block target."));
                return;
            }
            BlockPos pos = hit.getBlockPos();
            double dx = pos == null ? Double.MAX_VALUE : pos.getX() + 0.5D - player.posX;
            double dy = pos == null ? Double.MAX_VALUE : pos.getY() + 0.5D - player.posY;
            double dz = pos == null ? Double.MAX_VALUE : pos.getZ() + 0.5D - player.posZ;
            if (pos == null || !player.world.isBlockLoaded(pos) || dx * dx + dy * dy + dz * dz > range * range
                    || !hasLineOfSightToBlock(player, pos)) {
                player.sendMessage(new net.minecraft.util.text.TextComponentString("That block is outside your clear sight range."));
                return;
            }
            TelepathySnapshot snapshot;
            try { snapshot = blockSnapshot(player.world, pos); }
            catch (RuntimeException error) {
                player.sendMessage(new net.minecraft.util.text.TextComponentString("Telepathy could not safely read this block's available data."));
                return;
            }
            if (!ChantWorker.useMana(player, 4.0D + informationUnits(spell) * 0.25D, true)) return;
            PacketMagic.net.sendTo(new PacketOpenTelepathy(snapshot), player);
            spell.actionSucceeded = true;
            if (spell.hasEffects) scanEffect(player, new Vec3d(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D));
            return;
        }
        Entity target = hit != null && hit.typeOfHit == RayTraceResult.Type.ENTITY ? hit.entityHit : spell.target;
        if (target == null || target == player || target.isDead || target.isInvisible()
                || target.getDistanceSq(player) > range * range || !hasLineOfSightToEntity(player, target)) {
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Telepathy needs a visible entity in your clear sight range."));
            return;
        }
        boolean privatePlayerInfo = target instanceof EntityPlayer
                && (player.canUseCommand(2, "telepathy") || !Tales.chanting.telepathyPlayerConsentRequired
                || RacialData.getFlag((EntityPlayer) target, "AllowTelepathy"));
        TelepathySnapshot snapshot;
        try { snapshot = entitySnapshot(target, privatePlayerInfo); }
        catch (RuntimeException error) {
            LOGGER.warn("Entity detail extraction failed during Telepathy; falling back to basic information", error);
            snapshot = basicEntitySnapshot(target);
        }
        if (!ChantWorker.useMana(player, 4.0D + informationUnits(spell) * 0.25D, true)) return;
        PacketMagic.net.sendTo(new PacketOpenTelepathy(snapshot), player);
        spell.actionSucceeded = true;
        if (spell.hasEffects) scanEffect(player, target.getPositionVector().addVector(0, target.height * 0.5D, 0));
    }

    private static boolean hasLineOfSightToBlock(EntityPlayer player, BlockPos target) {
        Vec3d start = player.getPositionEyes(1.0F);
        Vec3d end = new Vec3d(target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D);
        RayTraceResult obstruction = player.world.rayTraceBlocks(start, end, false, true, false);
        return obstruction != null && obstruction.typeOfHit == RayTraceResult.Type.BLOCK
                && target.equals(obstruction.getBlockPos());
    }

    private static boolean hasLineOfSightToEntity(EntityPlayer player, Entity target) {
        Vec3d start = player.getPositionEyes(1.0F);
        Vec3d end = new Vec3d(target.posX, target.posY + target.height * 0.5D, target.posZ);
        RayTraceResult obstruction = player.world.rayTraceBlocks(start, end, false, true, false);
        return obstruction == null || obstruction.typeOfHit == RayTraceResult.Type.MISS;
    }

    private static TelepathySnapshot entitySnapshot(Entity target, boolean privatePlayerInfo) {
        try {
            return detailedEntitySnapshot(target, privatePlayerInfo);
        } catch (RuntimeException error) {
            LOGGER.warn("Optional entity information failed during Telepathy; returning safe basic details for {}",
                    target.getClass().getName(), error);
            return basicEntitySnapshot(target);
        }
    }

    private static TelepathySnapshot basicEntitySnapshot(Entity target) {
        String title = "Unknown entity";
        String registry = "Unknown registry ID";
        try { title = target.getDisplayName().getUnformattedText(); } catch (RuntimeException ignored) { }
        try {
            ResourceLocation id = net.minecraft.entity.EntityList.getKey(target);
            if (id != null) registry = id.toString();
        } catch (RuntimeException ignored) { }
        TelepathySnapshot out = new TelepathySnapshot(title, registry);
        out.add("General", "Entity type: " + TelepathySnapshot.readableIdentifier(registry));
        out.add("General", "Kind: " + TelepathySnapshot.readableClassName(target.getClass().getName()));
        try {
            ResourceLocation id = net.minecraft.entity.EntityList.getKey(target);
            if (id != null) out.add("General", "Origin mod: " + TelepathySnapshot.readableModName(id.getResourceDomain()));
        } catch (RuntimeException ignored) { }
        try {
            out.add("General", String.format(Locale.ROOT, "Position: %.2f, %.2f, %.2f", target.posX, target.posY, target.posZ));
            out.add("General", String.format(Locale.ROOT, "Hitbox: %.2f wide x %.2f high", target.width, target.height));
        } catch (RuntimeException ignored) { out.add("General", "Position and hitbox: unavailable"); }
        if (target instanceof EntityLivingBase) {
            try {
                EntityLivingBase living = (EntityLivingBase) target;
                out.add("Physical", String.format(Locale.ROOT, "Health: %.1f / %.1f", living.getHealth(), living.getMaxHealth()));
            } catch (RuntimeException ignored) { out.add("Physical", "Health: unavailable"); }
        }
        out.add("Advanced Data", "Some optional fields were unavailable; safe entity details are shown.");
        return out;
    }

    private static TelepathySnapshot detailedEntitySnapshot(Entity target, boolean privatePlayerInfo) {
        ResourceLocation id = net.minecraft.entity.EntityList.getKey(target);
        TelepathySnapshot out = new TelepathySnapshot(target.getDisplayName().getUnformattedText(), id == null ? "Unknown registry ID" : id.toString());
        out.add("General", "Entity type: " + (id == null ? "Unknown" : TelepathySnapshot.readableIdentifier(id.toString())));
        out.add("General", "Origin mod: " + (id == null ? "Unknown" : TelepathySnapshot.readableModName(id.getResourceDomain())));
        out.add("General", "Kind: " + TelepathySnapshot.readableClassName(target.getClass().getName()));
        out.add("General", "Custom name: " + (target.hasCustomName() ? target.getCustomNameTag() : "none"));
        out.add("Advanced Data", "Runtime age: " + target.ticksExisted + " ticks; dead: " + target.isDead);
        out.add("General", "Dimension: " + target.world.provider.getDimension());
        out.add("General", String.format(Locale.ROOT, "Position: %.2f, %.2f, %.2f", target.posX, target.posY, target.posZ));
        out.add("General", String.format(Locale.ROOT, "Hitbox: %.2f wide × %.2f high", target.width, target.height));
        out.add("General", String.format(Locale.ROOT, "Velocity: %.3f, %.3f, %.3f", target.motionX, target.motionY, target.motionZ));
        out.add("General", "Airborne: " + target.isAirBorne + "; burning: " + target.isBurning()
                + "; swimming: " + target.isInWater() + "; sneaking: " + target.isSneaking());
        safeEntityDetail(out, "Behavior", "Riding and passengers", () -> {
            Entity riding = target.getRidingEntity();
            out.add("Behavior", "Riding: " + (riding == null ? "nothing" : riding.getDisplayName().getUnformattedText()));
            int passengerIndex = 0;
            for (Entity passenger : target.getPassengers()) {
                if (passengerIndex++ >= 16) break;
                out.add("Behavior", "Passenger: " + passenger.getDisplayName().getUnformattedText());
            }
        });
        if (target instanceof EntityPlayer && !privatePlayerInfo) {
            out.add("Privacy", "Detailed player information is private. The player can enable /racialconsent telepathy on.");
            return out;
        }
        if (target instanceof EntityLivingBase) safeEntityDetail(out, "Physical", "Living entity details", () -> appendLiving((EntityLivingBase) target, out));
        if (target instanceof EntityItem) {
            safeEntityDetail(out, "Equipment", "Dropped item", () -> out.add("Equipment", "Dropped item: " + describeStack(((EntityItem) target).getItem())));
        }
        if (target instanceof EntityAgeable) {
            safeEntityDetail(out, "Behavior", "Age", () -> {
                int age = ((EntityAgeable) target).getGrowingAge();
                out.add("Behavior", age < 0 ? "Age: juvenile (" + age + " ticks to adulthood)" : "Age: adult");
            });
        }
        if (target instanceof net.minecraft.entity.passive.EntityCow) {
            safeEntityDetail(out, "Loot", "Cow loot", () -> {
                net.minecraft.entity.passive.EntityCow cow = (net.minecraft.entity.passive.EntityCow) target;
                out.add("Loot", "Loot table: minecraft:entities/cow");
                out.add("Loot", "Possible drops: 1-3 beef (cooked if burning) and 0-2 leather; Looting can increase amounts.");
                out.add("Loot", "Experience: 1-3 points on a valid player kill.");
                out.add("Behavior", cow.isChild() ? "Milk: juvenile cows cannot be milked yet." : "Milk: adult cows can be milked with an empty bucket.");
            });
        }
        if (target instanceof EntityAnimal) safeEntityDetail(out, "Behavior", "Breeding state", () -> out.add("Behavior", "Breeding ready: " + ((EntityAnimal) target).isInLove()));
        if (target instanceof EntityTameable) {
            safeEntityDetail(out, "Behavior", "Taming state", () -> {
                EntityTameable tameable = (EntityTameable) target;
                out.add("Behavior", "Tamed: " + tameable.isTamed());
                if (tameable.isTamed() && tameable.getOwner() != null) out.add("Behavior", "Owner: " + tameable.getOwner().getName());
            });
        }
        if (target instanceof EntityLiving) {
            safeEntityDetail(out, "Behavior", "Attack target", () -> {
                EntityLivingBase attack = ((EntityLiving) target).getAttackTarget();
                out.add("Behavior", "Current attack target: " + (attack == null ? "none" : attack.getDisplayName().getUnformattedText()));
            });
        }
        if (target instanceof EntityLivingBase) {
            safeEntityDetail(out, "Behavior", "Revenge target", () -> {
                EntityLivingBase revenge = ((EntityLivingBase) target).getRevengeTarget();
                out.add("Behavior", "Revenge target: " + (revenge == null ? "none" : revenge.getDisplayName().getUnformattedText()));
            });
        }
        try { appendCapabilities(target, out); }
        catch (RuntimeException ignored) { out.add("Capabilities", "An entity capability provider did not allow safe inspection."); }
        for (EntityInfoProvider provider : ENTITY_PROVIDERS) {
            try { provider.append(target, out); } catch (RuntimeException ignored) { out.add("Capabilities", "An optional information provider failed safely."); }
        }
        return out;
    }

    private interface EntityDetail { void append(); }

    private static void safeEntityDetail(TelepathySnapshot out, String section, String label, EntityDetail detail) {
        try { detail.append(); }
        catch (RuntimeException error) {
            LOGGER.warn("Telepathy could not read {} from {}; retaining the rest of the snapshot", label,
                    error.getClass().getName(), error);
            out.add(section, label + ": unavailable from this entity type");
        }
    }

    private static String operationName(int operation) {
        switch (operation) {
            case 0: return "additive";
            case 1: return "multiplies base value";
            case 2: return "multiplies final value";
            default: return "custom operation";
        }
    }

    private static String readableMaterial(net.minecraft.block.material.Material material) {
        if (material == null) return "Unknown material";
        if (material.isLiquid()) return "Liquid material";
        if (material.isSolid()) return material.getCanBurn() ? "Flammable solid" : "Solid material";
        if (material.isReplaceable()) return material.getCanBurn() ? "Flammable, replaceable material" : "Replaceable material";
        return material.getCanBurn() ? "Flammable material" : "Non-solid material";
    }

    private static void appendLiving(EntityLivingBase living, TelepathySnapshot out) {
        safeEntityDetail(out, "Physical", "Vitals", () -> {
            out.add("Physical", String.format(Locale.ROOT, "Health: %.1f / %.1f; absorption: %.1f", living.getHealth(), living.getMaxHealth(), living.getAbsorptionAmount()));
            out.add("Physical", String.format(Locale.ROOT, "Armor: %.1f; movement: %.3f", living.getTotalArmorValue(), living.getAIMoveSpeed()));
            IAttributeInstance attack = living.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
            if (attack != null) out.add("Physical", String.format(Locale.ROOT, "Attack damage: %.2f", attack.getAttributeValue()));
            out.add("Physical", "Air supply: " + living.getAir() + " ticks; on ground: " + living.onGround);
        });
        safeEntityDetail(out, "Attributes", "Registered attributes", () -> {
            Collection<IAttributeInstance> attributes = living.getAttributeMap().getAllAttributes();
            for (IAttributeInstance attribute : attributes) {
                out.add("Attributes", String.format(Locale.ROOT, "%s: base %.2f, current %.2f",
                        TelepathySnapshot.readableAttributeName(attribute.getAttribute().getName()), attribute.getBaseValue(), attribute.getAttributeValue()));
                for (AttributeModifier modifier : attribute.getModifiers()) {
                    out.add("Attributes", String.format(Locale.ROOT, "Modifier: %s (%+.2f, %s)",
                            TelepathySnapshot.readableIdentifier(modifier.getName()), modifier.getAmount(), operationName(modifier.getOperation())));
                }
            }
        });
        safeEntityDetail(out, "Effects", "Active effects", () -> {
            for (PotionEffect effect : living.getActivePotionEffects()) {
                ResourceLocation effectId = effect.getPotion().getRegistryName();
                String effectName = net.minecraft.util.text.translation.I18n.translateToLocal(effect.getEffectName());
                if (effectName == null || effectName.isEmpty() || effectName.equals(effect.getEffectName()))
                    effectName = effectId == null ? TelepathySnapshot.readableIdentifier(effect.getEffectName()) : TelepathySnapshot.readableIdentifier(effectId.toString());
                out.add("Effects", effectName + " level "
                        + (effect.getAmplifier() + 1) + ", " + String.format(Locale.ROOT, "%.1f seconds", effect.getDuration() / 20.0D));
            }
        });
        safeEntityDetail(out, "Equipment", "Equipment", () -> {
            int slot = 0;
            for (ItemStack stack : living.getEquipmentAndArmor()) {
                if (stack != null && !stack.isEmpty()) {
                    out.add("Equipment", "Slot " + slot + ": " + describeStack(stack));
                    appendItemAttributes(stack, out);
                }
                slot++;
            }
        });
        if (living instanceof EntityPlayer) safeEntityDetail(out, "Player", "Player and magical details", () -> appendPlayer((EntityPlayer) living, out));
    }

    private static void appendPlayer(EntityPlayer player, TelepathySnapshot out) {
        out.add("Player", "Race: " + Race.get(player));
        out.add("Player", "Active transformations: beast form=" + RacialData.getFlag(player, "BeastForm")
                + ", vampire state=" + RacialData.getFlag(player, "VampireState")
                + ", wings extended=" + RacialData.getFlag(player, "WingsExtended"));
        out.add("Player", "XP level: " + player.experienceLevel + "; total XP: " + player.experienceTotal);
        out.add("Player", "Food: " + player.getFoodStats().getFoodLevel() + "/20; saturation: "
                + String.format(Locale.ROOT, "%.1f", player.getFoodStats().getSaturationLevel()));
        out.add("Player", "Game mode: " + (player.capabilities.isCreativeMode ? "creative" : "survival/adventure"));
        out.add("Magic", String.format(Locale.ROOT, "Magical Strain: %.2f / %.2f", MagicalLoad.getStrain(player), MagicalLoad.maxStrain()));
        out.add("Magic", String.format(Locale.ROOT, "Magical exertion multiplier: %.2f; strain immune: %s",
                MagicalLoad.getExertionMultiplier(player), MagicalLoad.hasPlayerStrainImmunity(player)));
        boolean secondVoiceGranted = astramusfate.wizardry_tales.data.ChantingPermissions.hasSecondVoiceGrant(player);
        out.add("Magic", "Second Voice: " + (!Tales.chanting.enableSecondVoice ? "disabled by server"
                : secondVoiceGranted ? "granted" : "not granted"));
        out.add("Magic", "Infinite mana: " + (player.capabilities.isCreativeMode
                || !Tales.mp.manaPool || Tales.mp.chant_multiplier <= 0.0D
                || Tales.chanting.enableSecondVoice && Tales.chanting.secondVoiceInfiniteMana
                && secondVoiceGranted));
        out.add("Magic", "Magical suppression active: " + (player.isPotionActive(astramusfate.wizardry_tales.registry.TalesEffects.silence)
                || astramusfate.wizardry_tales.suppression.AntiMagicFieldRegistry.blocksChanting(player.world, player.getPosition())));
        ISoul soul = Mana.getSoul(player);
        if (soul != null) out.add("Magic", String.format(Locale.ROOT, "Mana: %.1f / %.1f", soul.getMP(), soul.getMaxMP()));
        out.add("Magic", "Skill investment: " + ChantSkillTree.getBranchSpent(player, ChantSkillTree.Branch.WAND)
                + " Wand points, " + ChantSkillTree.getBranchSpent(player, ChantSkillTree.Branch.CHANTING) + " Chanting points.");
        for (ChantSkillTree.Branch branch : ChantSkillTree.Branch.values()) {
            for (ChantSkillTree.Node node : ChantSkillTree.getNodes(branch)) {
                int rank = ChantSkillTree.getRank(player, node.id);
                if (rank > 0) out.add("Magic", node.name + ": rank " + rank + "/" + node.maxRanks);
            }
        }
        int permittedPowers = 0;
        for (astramusfate.wizardry_tales.chanting.ChantingCodex.Feature feature
                : astramusfate.wizardry_tales.chanting.ChantingCodex.getFeatures(astramusfate.wizardry_tales.chanting.ChantingCodex.Category.POWERS)) {
            if (feature.match == astramusfate.wizardry_tales.chanting.ChantingCodex.Match.POWER
                    && astramusfate.wizardry_tales.chanting.ChantingCodex.canUseFeature(player, feature)) {
                permittedPowers++;
            }
        }
        out.add("Magic", "Currently permitted Chanting powers: " + permittedPowers);
        int telekinesisTicks = astramusfate.wizardry_tales.chanting.telekinesis.TelekinesisManager.getRemainingTicks(player);
        if (telekinesisTicks > 0) out.add("Magic", String.format(Locale.ROOT, "Active telekinesis: %.1f seconds remain", telekinesisTicks / 20.0D));
        int shields = 0;
        for (Entity entity : player.world.loadedEntityList) if (entity instanceof EntityChantShieldVisual
                && ((EntityChantShieldVisual) entity).getCaster() == player) shields++;
        out.add("Magic", "Active sustained Chanting fields: " + shields);
        appendInventory(player.inventory, out, "Inventory");
        IInventory ender = player.getInventoryEnderChest();
        if (ender == null) out.add("Inventory", "Ender chest: unavailable");
        else appendInventory(ender, out, "Ender chest");
    }

    private static void appendInventory(IInventory inventory, TelepathySnapshot out, String section) {
        int shown = 0;
        for (int i = 0; i < inventory.getSizeInventory() && shown < 80; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack != null && !stack.isEmpty()) {
                appendItemAttributes(stack, out);
                shown++;
            }
        }
        out.addInventory(section, inventory);
        out.add(section, "Occupied slots: " + countNonEmpty(inventory) + "/" + inventory.getSizeInventory());
    }

    private static int countNonEmpty(IInventory inventory) {
        int count = 0;
        for (int i = 0; i < inventory.getSizeInventory(); i++) if (!inventory.getStackInSlot(i).isEmpty()) count++;
        return count;
    }

    private static String describeStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "empty";
        ResourceLocation id = stack.getItem().getRegistryName();
        String modLabel = id == null || "minecraft".equals(id.getResourceDomain()) ? "" : " (" + TelepathySnapshot.readableModName(id.getResourceDomain()) + ")";
        return stack.getDisplayName() + modLabel + " x " + stack.getCount()
                + (stack.isItemStackDamageable() ? ", durability " + (stack.getMaxDamage() - stack.getItemDamage()) + "/" + stack.getMaxDamage() : "")
                + (stack.isItemEnchanted() ? ", " + stack.getEnchantmentTagList().tagCount() + " enchantments" : "");
    }

    private static void appendItemAttributes(ItemStack stack, TelepathySnapshot out) {
        int shown = 0;
        for (net.minecraft.inventory.EntityEquipmentSlot slot : net.minecraft.inventory.EntityEquipmentSlot.values()) {
            com.google.common.collect.Multimap<String, AttributeModifier> modifiers = stack.getAttributeModifiers(slot);
            for (Map.Entry<String, AttributeModifier> entry : modifiers.entries()) {
                if (shown++ >= 16) return;
                AttributeModifier modifier = entry.getValue();
                out.add("Equipment", stack.getDisplayName() + " attribute " + TelepathySnapshot.readableAttributeName(entry.getKey()) + " (" + TelepathySnapshot.readableIdentifier(slot.getName()) + "): "
                        + String.format(Locale.ROOT, "%+.2f, operation %d", modifier.getAmount(), modifier.getOperation()));
            }
        }
        Map<net.minecraft.enchantment.Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(stack);
        shown = 0;
        for (Map.Entry<net.minecraft.enchantment.Enchantment, Integer> entry : enchantments.entrySet()) {
            if (shown++ >= 16) break;
            out.add("Equipment", stack.getDisplayName() + " enchantment: " + entry.getKey().getTranslatedName(entry.getValue()));
        }
    }

    private static TelepathySnapshot blockSnapshot(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        ResourceLocation id = block.getRegistryName();
        TelepathySnapshot out = new TelepathySnapshot(state.getBlock().getLocalizedName(), id == null ? "Unknown registry ID" : id.toString());
        out.add("General", "Block type: " + (id == null ? block.getLocalizedName() : TelepathySnapshot.readableIdentifier(id.toString())));
        out.add("General", "Origin mod: " + (id == null ? "Unknown" : TelepathySnapshot.readableModName(id.getResourceDomain())));
        out.add("General", "Position: " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + "; dimension " + world.provider.getDimension());
        out.add("General", "Material: " + readableMaterial(state.getMaterial()) + "; metadata: " + block.getMetaFromState(state));
        out.add("General", String.format(Locale.ROOT, "Hardness: %.2f; explosion resistance: %.2f", block.getBlockHardness(state, world, pos), block.getExplosionResistance(null)));
        out.add("General", "Light: " + state.getLightValue(world, pos) + " emitted, " + state.getLightOpacity(world, pos) + " opacity");
        out.add("General", "Solid: " + state.isFullBlock() + "; replaceable: " + block.isReplaceable(world, pos) + "; TileEntity: " + (world.getTileEntity(pos) != null));
        out.add("General", "Receiving redstone power: " + world.isBlockPowered(pos) + "; redstone output: "
                + block.getWeakPower(state, world, pos, EnumFacing.UP));
        String harvestTool = block.getHarvestTool(state);
        out.add("General", "Required tool: " + (harvestTool == null ? "none specified" : harvestTool)
                + "; harvest level: " + block.getHarvestLevel(state));
        astramusfate.wizardry_tales.data.FrostCoatingData.Record frost =
                astramusfate.wizardry_tales.chanting.FrostCoatingManager.getActive(world, pos);
        if (frost == null) {
            out.add("Magic", "Frost Coating: inactive");
        } else {
            double reduction = astramusfate.wizardry_tales.chanting.FrostCoatingManager.hardnessReduction(frost.potency);
            double originalHardness = block.getBlockHardness(state, world, pos);
            double effectiveHardness = originalHardness < 0.0D ? originalHardness
                    : originalHardness * (1.0D - reduction);
            long remainingTicks = Math.max(0L, frost.expiresAt - world.getTotalWorldTime());
            out.add("Magic", String.format(Locale.ROOT,
                    "Frost Coating: active; potency %.1f; %.1f seconds remain",
                    frost.potency, remainingTicks / 20.0D));
            out.add("Magic", String.format(Locale.ROOT,
                    "Hardness: %.2f original, %.2f effective (%.0f%% reduction)",
                    originalHardness, effectiveHardness, reduction * 100.0D));
        }
        net.minecraft.util.math.AxisAlignedBB collision = block.getCollisionBoundingBox(state, world, pos);
        out.add("General", "Collision box: " + (collision == null ? "none" : String.format(Locale.ROOT,
                "%.2f,%.2f,%.2f to %.2f,%.2f,%.2f", collision.minX - pos.getX(), collision.minY - pos.getY(),
                collision.minZ - pos.getZ(), collision.maxX - pos.getX(), collision.maxY - pos.getY(), collision.maxZ - pos.getZ())));
        out.add("General", "Flammability: " + block.getFlammability(world, pos, EnumFacing.UP)
                + "; fire spread: " + block.getFireSpreadSpeed(world, pos, EnumFacing.UP));
        out.add("State", "Block state properties:");
        for (net.minecraft.block.properties.IProperty<?> property : state.getPropertyKeys()) {
            out.add("State", property.getName() + " = " + state.getValue(property));
        }
        if (block instanceof BlockCrops) {
            BlockCrops crop = (BlockCrops) block;
            out.add("Block data", "Crop growth: " + state.getValue(BlockCrops.AGE) + "/7");
        }
        if (block instanceof BlockFarmland) out.add("Block data", "Farmland moisture: " + state.getValue(BlockFarmland.MOISTURE));
        if (block instanceof BlockRedstoneWire) out.add("Block data", "Redstone level: " + state.getValue(BlockRedstoneWire.POWER));
        TileEntity tile = world.getTileEntity(pos);
        if (tile != null) {
            try { appendTile(tile, out); }
            catch (RuntimeException ignored) { out.add("Capabilities", "This block's capability provider did not allow safe inspection."); }
        }
        try {
            ExplosionRepairData history = ExplosionRepairData.get(world);
            out.add("Magic", "Magical fortification active: " + history.isFortified(pos, world.getTotalWorldTime()));
            net.minecraft.nbt.NBTTagCompound record = history.getSnapshotAt(pos);
            if (record == null) out.add("History", "No Restore history was recorded for this block.");
            else out.add("History", "Recorded state exists; cause " + record.getString("Cause") + ", tick " + record.getLong("Time"));
            out.add("Magic", "Chanting suppressed at block: "
                    + astramusfate.wizardry_tales.suppression.AntiMagicFieldRegistry.blocksChanting(world, pos));
            int nearbyConstructs = 0;
            for (Entity entity : world.loadedEntityList) {
                if (entity.getDistanceSq(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 16.0D) continue;
                String name = entity.getClass().getSimpleName().toLowerCase(Locale.ROOT);
                if (name.contains("sigil") || name.contains("array")) nearbyConstructs++;
            }
            out.add("Magic", "Nearby magical arrays/sigils: " + nearbyConstructs);
        } catch (RuntimeException ignored) { out.add("History", "Restore history is unavailable."); }
        for (BlockInfoProvider provider : BLOCK_PROVIDERS) {
            try { provider.append(world, pos, state, out); } catch (RuntimeException ignored) { out.add("Capabilities", "An optional information provider failed safely."); }
        }
        return out;
    }

    private static void appendTile(TileEntity tile, TelepathySnapshot out) {
        out.add("Capabilities", "Block entity: " + TelepathySnapshot.readableClassName(tile.getClass().getName()));
        out.add("Advanced Data", "Block entity type: " + TelepathySnapshot.readableClassName(tile.getClass().getName()));
        if (tile instanceof TileEntityMobSpawner) {
            TileEntityMobSpawner spawner = (TileEntityMobSpawner) tile;
            net.minecraft.nbt.NBTTagCompound spawnerData = spawner.writeToNBT(new net.minecraft.nbt.NBTTagCompound());
            net.minecraft.nbt.NBTTagCompound spawnData = spawnerData.getCompoundTag("SpawnData");
            out.add("Block data", "Spawner entity: " + (spawnData.hasKey("id")
                    ? TelepathySnapshot.readableIdentifier(spawnData.getString("id")) : "unavailable"));
            out.add("Block data", "Spawner delay: " + (spawnerData.hasKey("Delay") ? spawnerData.getShort("Delay") : -1) + " ticks");
        }
        if (tile instanceof IInventory) appendInventory((IInventory) tile, out, "Inventory");
        if (tile.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null)) {
            IItemHandler items = tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
            if (items != null) {
                int occupied = 0;
                for (int i = 0; i < items.getSlots() && i < 80; i++) {
                    ItemStack stack = items.getStackInSlot(i);
                    if (!stack.isEmpty()) { occupied++; out.add("Inventory", "Slot " + i + ": " + describeStack(stack)); }
                }
                out.add("Inventory", "Item-handler capacity: " + items.getSlots() + " slots; " + occupied + " nonempty slots shown.");
            }
        }
        if (tile.hasCapability(CapabilityEnergy.ENERGY, null)) {
            IEnergyStorage energy = tile.getCapability(CapabilityEnergy.ENERGY, null);
            if (energy != null) out.add("Capabilities", "Energy: " + energy.getEnergyStored() + "/" + energy.getMaxEnergyStored() + " FE; receive=" + energy.canReceive() + "; extract=" + energy.canExtract());
        }
        if (tile.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null)) {
            IFluidHandler fluid = tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null);
            if (fluid != null) {
                IFluidTankProperties[] tanks = fluid.getTankProperties();
                for (int i = 0; i < tanks.length && i < 32; i++) {
                    FluidStack contents = tanks[i].getContents();
                    out.add("Capabilities", "Fluid tank " + i + ": " + (contents == null ? "empty" : contents.getLocalizedName() + " " + contents.amount + " mB")
                            + "; capacity " + tanks[i].getCapacity() + " mB");
                }
            }
        }
    }

    private static void appendCapabilities(Entity entity, TelepathySnapshot out) {
        if (entity.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null)) {
            IItemHandler items = entity.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
            if (items != null) {
                out.add("Capabilities", "Item capability: " + items.getSlots() + " slots");
                for (int i = 0; i < items.getSlots() && i < 80; i++) {
                    ItemStack stack = items.getStackInSlot(i);
                    if (!stack.isEmpty()) out.add("Inventory", "Capability slot " + i + ": " + describeStack(stack));
                }
            }
        }
        if (entity.hasCapability(CapabilityEnergy.ENERGY, null)) {
            IEnergyStorage energy = entity.getCapability(CapabilityEnergy.ENERGY, null);
            if (energy != null) out.add("Capabilities", "Energy: " + energy.getEnergyStored() + "/" + energy.getMaxEnergyStored() + " FE");
        }
        if (entity.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null)) {
            IFluidHandler fluid = entity.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null);
            if (fluid != null) {
                IFluidTankProperties[] tanks = fluid.getTankProperties();
                for (int i = 0; i < tanks.length && i < 32; i++) {
                    FluidStack contents = tanks[i].getContents();
                    out.add("Capabilities", "Fluid tank " + i + ": " + (contents == null ? "empty" : contents.getLocalizedName() + " " + contents.amount + " mB")
                            + "; capacity " + tanks[i].getCapacity() + " mB");
                }
            }
        }
    }

    private static void scanEffect(EntityPlayerMP player, Vec3d position) {
        for (int i = 0; i < 10; i++) {
            double angle = Math.PI * 2.0D * i / 10.0D;
            double x = position.x + Math.cos(angle) * 0.45D;
            double z = position.z + Math.sin(angle) * 0.45D;
            if (player.world instanceof net.minecraft.world.WorldServer) {
                ((net.minecraft.world.WorldServer) player.world).spawnParticle(net.minecraft.util.EnumParticleTypes.SPELL_MOB,
                        true, x, position.y, z, 0, 1.0D, 0.64D, 0.0D, 1.0D);
            }
        }
    }
}
