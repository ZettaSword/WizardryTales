package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.api.*;
import astramusfate.wizardry_tales.api.wizardry.ArcaneColor;
import astramusfate.wizardry_tales.api.wizardry.Race;
import astramusfate.wizardry_tales.data.EventsBase;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.cap.ISoul;
import astramusfate.wizardry_tales.data.cap.Mana;
import astramusfate.wizardry_tales.data.cap.StatIds;
import astramusfate.wizardry_tales.data.packets.PacketChangeBlockBiome;
import astramusfate.wizardry_tales.data.packets.PacketSoulMana;
import astramusfate.wizardry_tales.registry.TalesEffects;
import astramusfate.wizardry_tales.spells.list.Charm;
import com.google.common.collect.Lists;
import electroblob.wizardry.Wizardry;
import electroblob.wizardry.block.BlockCrystalOre;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.data.IVariable;
import electroblob.wizardry.data.Persistence;
import electroblob.wizardry.data.WizardData;
import electroblob.wizardry.event.SpellCastEvent;
import electroblob.wizardry.item.ItemWizardArmour;
import electroblob.wizardry.registry.Spells;
import electroblob.wizardry.registry.WizardryItems;
import electroblob.wizardry.registry.WizardryPotions;
import electroblob.wizardry.registry.WizardrySounds;
import electroblob.wizardry.spell.Possession;
import electroblob.wizardry.util.*;
import net.minecraft.block.BlockOre;
import net.minecraft.block.BlockStone;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeForest;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.ISpecialArmor;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.PotionEvent;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public class RacesAbilitiesEvents extends EventsBase {

    public static final IVariable<Integer> ABILITY_COOLDOWN = new IVariable.Variable<Integer>(Persistence.DIMENSION_CHANGE).withTicker(RacesAbilitiesEvents::cooldownUpdate);
    private static final String WAIT_COOLDOWN = "wizardry_tales:ability.cooldown";

    public static int cooldownUpdate(EntityPlayer player, Integer cooldown) {
        if (cooldown == null) cooldown = 0;

        if (cooldown > 0) {
            cooldown--;
        }

        return cooldown;
    }

    public static void setAbilityCooldown(EntityPlayer player, int ticks) {
        WizardData data = WizardData.get(player);
        if (data != null) {
            data.setVariable(ABILITY_COOLDOWN, ticks);
            data.sync();
        }
    }

    public static int getAbilityCooldown(EntityPlayer player) {
        WizardData data = WizardData.get(player);
        if (data != null) {
            return data.getVariable(ABILITY_COOLDOWN) == null ? 0 : Objects.requireNonNull(data.getVariable(ABILITY_COOLDOWN));
        } else return 0;
    }

    @SubscribeEvent
    public static void onRaceBlockClick(PlayerInteractEvent.RightClickBlock event) {
        EntityPlayer player = event.getEntityPlayer();
        World world = player.world;
        BlockPos pos = player.getPosition();
        Vec3d vec = event.getHitVec() == null ? new Vec3d(pos) : event.getHitVec();
        BlockPos eventPos = new BlockPos(vec);
        IBlockState state = world.getBlockState(eventPos);
        String race = Race.get(player);

        rightClick(world, player, event.getItemStack(), eventPos, pos, state, race);
    }

    @SubscribeEvent
    public static void onRaceItemClick(PlayerInteractEvent.RightClickItem event) {
        EntityPlayer player = event.getEntityPlayer();
        World world = player.world;
        BlockPos pos = player.getPosition();
        IBlockState state = world.getBlockState(pos);
        String race = Race.get(player);

        rightClick(world, player, event.getItemStack(), null, pos, state, race);
    }

    //This is only client side
    @SubscribeEvent
    public static void onRaceEmptyClick(PlayerInteractEvent.RightClickEmpty event) {
        EntityPlayer player = event.getEntityPlayer();
        World world = player.world;
        BlockPos pos = player.getPosition();
        IBlockState state = world.getBlockState(pos);
        String race = Race.get(player);

        rightClick(world, player, event.getItemStack(), pos, pos, state, race);
    }

    public static void rightClick(World world, EntityPlayer player, ItemStack stack, @Nullable BlockPos eventPos, BlockPos pos, IBlockState state, String race) {
        if (!stack.isEmpty()) {  // * If stack IS NOT Empty
            if (race.equals("dwarf")) {
                if (stack.getItem() instanceof ItemPickaxe && !player.getCooldownTracker().hasCooldown(stack.getItem())) {
                    float f = player.getBrightness();

                    if (f <= 0.5F && !world.canSeeSky(new BlockPos(pos.getX(),
                            pos.getY() + (double) player.getEyeHeight(), pos.getZ()))) {
                        Alchemy.applyPotion(player, Solver.asTicks(15), 0, MobEffects.HASTE);
                    }

                    List<BlockPos> blocks = Grim.findBlocks(pos, 6,
                            b -> world.getBlockState(b).getBlock() instanceof BlockOre
                                    || world.getBlockState(b).getBlock() instanceof BlockCrystalOre);

                    List<BlockPos> path = Grim.findBlocks(pos, 6, b -> world.getBlockState(b).getBlock() instanceof BlockStone);

                    if (!blocks.isEmpty()) {
                        if (!player.capabilities.isCreativeMode)
                            stack.damageItem(1, player);
                        player.getCooldownTracker().setCooldown(stack.getItem(), Solver.asTicks(3.0));
                    }

                    if (world.isRemote) {
                        Vec3d vec = player.getPositionVector().addVector(0, player.getEyeHeight() - 0.3, 0);

                        if (blocks.size() >= 5) {
                            blocks.sort(Comparator.comparingDouble(c -> c.getDistance(pos.getX(), pos.getY(), pos.getZ())));
                            final int[] remove = {0};
                            blocks.removeIf(e -> {
                                remove[0]++;
                                return remove[0] > 5;
                            });
                        }

                        int color = ArcaneColor.byElement(Element.EARTH);

                        // ? Highlighting ore
                        for (BlockPos ore : blocks) {
                            Grim.highlightBlock(world, ore, color);

                            Vec3d target = new Vec3d(ore.getX() + 0.5, ore.getY() + 0.5, ore.getZ() + 0.5);

                            ParticleBuilder.create(ParticleBuilder.Type.BEAM).clr(color)
                                    .pos(vec).scale(2f).time(120).target(target).spawn(world);
                        }

                        color = ArcaneColor.byElement(Element.FIRE);

                        // ? Highlighting stone
                        for (BlockPos pathBlock : path) {
                            Grim.highlightBlock(world, pathBlock, color);
                        }
                    }
                }
            }
        } else { // * If stack IS Empty
            if (race.equals(Race.succubus) && !RacialMechanics.isRacialMagicSuppressed(player)
                    && player.getHeldItemMainhand().isEmpty() && player.getHeldItemOffhand().isEmpty()) {
                int cooldown = getAbilityCooldown(player);
                if (cooldown == 0) {
                    Vec3d origin = player.getPositionVector();
                    Vec3d vec = player.getPositionVector().addVector(0, player.getEyeHeight() - 0.3, 0);
                    Vec3d endpoint = player.getPositionVector().addVector(0, player.getEyeHeight(), 0).add(player.getLookVec().scale(16));
                    AxisAlignedBB box = new AxisAlignedBB(origin.x, origin.y, origin.z, endpoint.x, endpoint.y, endpoint.z).expand(1, 1, 1);
                    List<Entity> list = world.getEntitiesInAABBexcluding(player, box, e -> e instanceof EntityLivingBase);
                    if (!list.isEmpty()) {
                        list.removeIf(e -> e == player || !(e instanceof EntityLivingBase)
                                || !e.isNonBoss() || ((EntityLivingBase) e).isEntityUndead()
                                || e instanceof EntityPlayer && (!Tales.races.succubusCanCharmPlayers
                                || !player.canAttackPlayer((EntityPlayer) e)));
                        if (list.isEmpty()) return;
                        Entity target = null;
                        float dist = 17F;
                        for (Entity closer : list) {
                            if (closer.getDistance(player) < dist) {
                                dist = closer.getDistance(player);
                                target = closer;
                            }
                        }

                        assert target instanceof EntityLivingBase;
                        EntityLivingBase living = (EntityLivingBase) target;
                        if (!world.isRemote) Charm.startControlling(living, player, Solver.duration(60));
                        if (target instanceof EntityPlayer) {
                            ((EntityPlayer) target).getFoodStats().addExhaustion(5);
                        }
                        Alchemy.applyPotion(living, Solver.duration(30), 0, MobEffects.HUNGER, MobEffects.WEAKNESS);
                        Alchemy.applyPotion(living, Solver.duration(30), 0, TalesEffects.soul_drain);
                        // Succubus:
                        if (player.getFoodStats().needFood())
                            player.getFoodStats().addStats(1, 0);

                        Alchemy.applyPotion(player, Solver.duration(60), 0, MobEffects.REGENERATION, MobEffects.STRENGTH);
                        if (world.isRemote) {
                            ParticleBuilder.create(ParticleBuilder.Type.BEAM).clr(ArcaneColor.DARKNESS.getRGB())
                                    .pos(vec).scale(2f).time(20).target(target).spawn(world);
                        }
                    }
                    setAbilityCooldown(player, Solver.duration(5));
                } else {
                    if (cooldown <= Solver.duration(4.5) && !world.isRemote)
                        Aterna.translate(player, true, WAIT_COOLDOWN, cooldown / 20);
                }
            }

            if (race.equals("dryad") && player.getHeldItemMainhand().isEmpty() && player.getHeldItemOffhand().isEmpty()) {
                int cooldown = getAbilityCooldown(player);
                if (cooldown == 0) {
                    if (!world.isRemote && EntityUtils.canDamageBlocks(player, world)) {
                        double radius = 10;

                        for (int i = -(int) radius; i <= (int) radius; i++) {
                            for (int j = -(int) radius; j <= (int) radius; j++) {

                                BlockPos pos2 = new BlockPos(player.getPositionVector()).add(i, 0, j);

                                Integer y = BlockUtils.getNearestSurface(world, new BlockPos(pos2), EnumFacing.UP, (int) radius, true, BlockUtils.SurfaceCriteria.SOLID_LIQUID_TO_AIR);

                                if (y != null) {

                                    pos2 = new BlockPos(pos2.getX(), y, pos2.getZ());

                                    double dist = player.getPositionVector().distanceTo(new Vec3d(player.getPositionVector().x + i,
                                            y, player.getPositionVector().z + j));

                                    // Making it be FOREST!
                                    if (y != -1 && dist < radius) {
                                        setBiomeToForest(world, pos2, player.getPositionVector()
                                                .addVector(0, player.getEyeHeight(), 0));
                                    }
                                }
                            }
                        }
                    }
                    setAbilityCooldown(player, Solver.duration(5));
                } else {
                    if (!world.isRemote && cooldown <= Solver.duration(4.5))
                        Aterna.translate(player, true, WAIT_COOLDOWN, cooldown / 20);
                }
            }
        }
    }

    public static void setBiomeToForest(World world, BlockPos pos, @Nullable Vec3d origin) {
        if (!world.isRemote) { // Ensure this runs on the server side
            Chunk chunk = world.getChunkFromBlockCoords(pos);
            // Get the biome array from the chunk
            byte[] biomes = chunk.getBiomeArray();
            // Get the biome ID for forest (ID 4)
            Biome biome = Biome.getBiome(4);
            if (biome != null) {
                int biomeId = Biome.getIdForBiome(biome); // Forest biome ID is 4
                // Set the biome at the specified position in the biome array
                if (biomes[(pos.getZ() & 15) << 4 | (pos.getX() & 15)] != (byte) (biomeId & 255)) {
                    biomes[(pos.getZ() & 15) << 4 | (pos.getX() & 15)] = (byte) (biomeId & 255);

                    // Mark the chunk for update
                    chunk.setBiomeArray(biomes);
                    PacketMagic.net.sendToAll(new PacketChangeBlockBiome(pos, biomeId, origin));
                }
            }
        }
    }

    @SubscribeEvent
    public static void racesTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            EntityPlayer player = event.player;
            World world = player.world;
            BlockPos pos = player.getPosition();
            String race = Race.get(player);

            if (player instanceof EntityPlayerMP && Solver.doEvery(event.player.ticksExisted, 5)) {
                if (race.equals(Race.elf)) {
                    //Alchemy.applyPotion(player, Solver.asTicks(10), 1, TalesEffects.elf);// We need to change player size
                    Biome biome = world.getBiome(pos);
                    float temperature = biome.getTemperature(pos);
                    if (!(biome instanceof BiomeForest) && temperature >= 2.0 && !world.isRemote) {
                        Alchemy.applyPotionHide(player, Solver.asTicks(20), 1, MobEffects.WEAKNESS);
                    }
                    if (biome instanceof BiomeForest && !world.isRemote) {
                        Alchemy.applyPotionHide(player, Solver.asTicks(20), 0, MobEffects.SPEED);
                    }
                }

                if (race.equals(Race.dwarf)) {
                    if (!world.isRemote) {

                        float f = player.getBrightness();

                        if (f <= 0.5F && !world.canSeeSky(new BlockPos(player.posX,
                                player.posY + (double) player.getEyeHeight(), player.posZ))) {
                            Alchemy.applyPotionHide(player, Solver.asTicks(20), 0, MobEffects.NIGHT_VISION);
                        }
                    }
                }

                if (race.equals(Race.dryad)) {
                    //Alchemy.applyPotion(player, Solver.asTicks(10), 1, TalesEffects.elf);// We need to change player size
                    Biome biome = world.getBiome(pos);
                    if (!world.isRemote) {
                        if (!(biome instanceof BiomeForest)) {
                            Alchemy.applyPotionHide(player, Solver.asTicks(30), 0, MobEffects.BLINDNESS);
                        } else {
                            Alchemy.removePotion(player, MobEffects.BLINDNESS);
                        }
                    }
                }
            }

            if ((race.equals(Race.elf) || race.equals(Race.dryad)) && world.getBiome(pos) instanceof BiomeForest) {
                if (player.getFoodStats().needFood())
                    player.getFoodStats().addStats(5, 0);
            }

            if (race.equals(Race.undead)) {
                if (player.getAir() < 300)
                    player.setAir(300);

                if (player.getFoodStats().needFood())
                    player.getFoodStats().addStats(5, 0);

                // Adapted from EntityZombie
                if (world.isDaytime() && !world.isRemote) {

                    float f = player.getBrightness();

                    if (f > 0.5F && world.rand.nextFloat() * 30.0F < (f - 0.4F) * 2.0F
                            && world.canSeeSky(new BlockPos(player.posX,
                            player.posY + (double) player.getEyeHeight(), player.posZ))) {

                        boolean flag = true;
                        ItemStack itemstack = player.getItemStackFromSlot(EntityEquipmentSlot.HEAD);

                        if (!itemstack.isEmpty()) {
                            if (itemstack.isItemStackDamageable()) {

                                if (itemstack.getItem() instanceof ISpecialArmor) {
                                    ((ISpecialArmor) itemstack.getItem()).damageArmor(player, itemstack, DamageSource.ON_FIRE, player.world.rand.nextInt(2), EntityEquipmentSlot.HEAD.getSlotIndex());
                                } else {
                                    itemstack.setItemDamage(itemstack.getItemDamage() + world.rand.nextInt(2));
                                    if (itemstack.getItemDamage() >= itemstack.getMaxDamage()) {
                                        if (itemstack.getItem() instanceof ItemWizardArmour) {
                                            player.setFire(8);
                                        } else {
                                            player.renderBrokenItemStack(itemstack);
                                            player.setItemStackToSlot(EntityEquipmentSlot.HEAD, ItemStack.EMPTY);
                                        }
                                    }
                                }
                            }

                            flag = false;
                        }

                        if (flag) {
                            player.setFire(8);
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRaceJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) event.getEntityLiving();
            String race = Race.get(player);
            if (race.equals(Race.elf) && player.isSneaking()) {
                player.motionY += 3 * 0.1F;
            }
        }
    }

    @SubscribeEvent
    public static void onRaceBowLoose(ArrowLooseEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        String race = Race.get(player);

        if (race.equals(Race.elf) && event.getCharge() >= 45) {
            event.setCharge(100);
        }
    }

    /**
     * I made it so, that it will modify the speed gained overall
     **/
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRaceBlockBreakSpeed(PlayerEvent.BreakSpeed event) {
        EntityPlayer player = event.getEntityPlayer();
        String race = Race.get(player);

        if (race.equals(Race.dwarf)) event.setNewSpeed(event.getOriginalSpeed() * 1.25f);
    }

    @SubscribeEvent
    public static void onRaceAnvil(AnvilRepairEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        String race = Race.get(player);

        // Dwarfs don't break anvils when do stuff.
        if (race.equals(Race.dwarf)) {
            event.setBreakChance(0.0f);
        }
    }

    @SubscribeEvent
    public static void onRaceHurtEvent(LivingHurtEvent event) {
        List<MagicDamage.DamageType> list = Lists.newArrayList(MagicDamage.DamageType.values());
        list.removeIf(e -> e.name().equals(event.getSource().damageType));
        MagicDamage.DamageType damageType = list.isEmpty() ? null : list.get(0);
        boolean isMagic = (event.getSource() instanceof IElementalDamage || event.getSource() == DamageSource.MAGIC || damageType != null);

        // Elves do 40% more damage with Magic.
        if (event.getSource().getTrueSource() instanceof EntityPlayer &&
                Objects.equals(Race.get(((EntityPlayer) event.getSource().getTrueSource())), Race.elf)
                && isMagic) {
            event.setAmount(event.getAmount() * 1.4f);
        }

        // Dwarf's take less damage from any source, beside magical.
        if (event.getEntityLiving() instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) event.getEntityLiving();
            String race = Race.get(player);
            if (race.equals(Race.dwarf) && !isMagic) {
                event.setAmount(event.getAmount() * 0.8f);
            }
        }

    }


    @SubscribeEvent
    public static void onSpellcastRace(SpellCastEvent.Pre event) {
        if (event.getCaster() == null) return;

        if (event.getCaster() instanceof EntityPlayer) {
            String race = Race.get((EntityPlayer) event.getCaster());
            SpellModifiers mods = event.getModifiers();
            if (race.equals(Race.elf)) {
                mods.set(WizardryItems.blast_upgrade, mods.get(WizardryItems.blast_upgrade) * 1.25f, false);
                mods.set(WizardryItems.range_upgrade, mods.get(WizardryItems.range_upgrade) * 1.25f, false);
                if ((event.getSpell().getElement() == Element.LIGHTNING || event.getSpell().getElement() == Element.EARTH)) {
                    mods.set(SpellModifiers.POTENCY, mods.get(SpellModifiers.POTENCY) * 1.1f, false);
                    mods.set(WizardryItems.cooldown_upgrade, mods.get(WizardryItems.cooldown_upgrade) * 0.5f, false);
                    mods.set(SpellModifiers.COST, mods.get(SpellModifiers.COST) * 0.5f, false);

                    if (event.getCaster().world.isRemote) {
                        EntityPlayer player = (EntityPlayer) event.getCaster();
                        double radius = 1;
                        for (double t = 0; t <= 2 * Math.PI * radius; t += 0.05) {
                            BlockPos location = player.getPosition();
                            double x = (radius * Math.cos(t)) + location.getX();
                            double z = (location.getZ() + radius * Math.sin(t));
                            Vec3d particle = new Vec3d(x + 0.5F, location.getY() + 1, z + 0.5F);
                            ParticleBuilder.create(ParticleBuilder.Type.SPARKLE).pos(particle).time(12)
                                    .clr(ArcaneColor.byElement(event.getSpell().getElement())).spawn(player.world);
                        }
                    }
                } else {
                    mods.set(SpellModifiers.COST, mods.get(SpellModifiers.COST) * 3f, false);
                }
            }

            if (race.equals(Race.dwarf)) {
                if ((event.getSpell().getElement() == Element.FIRE || event.getSpell().getElement() == Element.EARTH)) {
                    mods.set(SpellModifiers.POTENCY, mods.get(SpellModifiers.POTENCY) * 2f, false);
                } else {
                    mods.set(SpellModifiers.COST, mods.get(SpellModifiers.COST) * 3f, false);
                    mods.set(WizardryItems.cooldown_upgrade, mods.get(WizardryItems.cooldown_upgrade) * 1.5f, false);
                }
            }

            if (race.equals(Race.dryad)) {
                if ((event.getSpell().getElement() == Element.EARTH)) {
                    mods.set(SpellModifiers.POTENCY, mods.get(SpellModifiers.POTENCY) * 5f, false);
                } else {
                    mods.set(SpellModifiers.COST, mods.get(SpellModifiers.COST) * 10f, false);
                    mods.set(WizardryItems.cooldown_upgrade, mods.get(WizardryItems.cooldown_upgrade) * 1.5f, false);
                }
            }
        }

        if (event.getCaster().isPotionActive(TalesEffects.magic_exhaust)) {
            event.setCanceled(true);

            if (event.getSource() == SpellCastEvent.Source.WAND || event.getSource() == SpellCastEvent.Source.SCROLL) {
                event.getCaster().setActiveHand(EnumHand.MAIN_HAND);
            }

            // Because we're using a seed that should be consistent, we can do client-side stuff!
            event.getWorld().playSound(event.getCaster().posX, event.getCaster().posY, event.getCaster().posZ,
                    WizardrySounds.MISC_SPELL_FAIL, WizardrySounds.SPELLS, 1, 1, false);

            if (event.getWorld().isRemote) {

                Vec3d centre = event.getCaster().getPositionEyes(1).add(event.getCaster().getLookVec());

                for (int i = 0; i < 5; i++) {
                    double x = centre.x + 0.5f * (event.getWorld().rand.nextFloat() - 0.5f);
                    double y = centre.y + 0.5f * (event.getWorld().rand.nextFloat() - 0.5f);
                    double z = centre.z + 0.5f * (event.getWorld().rand.nextFloat() - 0.5f);
                    event.getWorld().spawnParticle(EnumParticleTypes.SMOKE_LARGE, x, y, z, 0, 0, 0);
                }
            }

        }
    }

    @SubscribeEvent
    public static void onPotionApplyOnUndead(PotionEvent.PotionApplicableEvent event) {
        PotionEffect potion = event.getPotionEffect();
        if (event.getEntity() instanceof EntityLivingBase) {
            EntityLivingBase living = event.getEntityLiving();
            if (Race.is(living, Race.undead)) {
                if (TalesEffects.is(potion, MobEffects.REGENERATION, MobEffects.INSTANT_HEALTH)) {
                    event.setResult(Event.Result.DENY);
                    living.attackEntityFrom(DamageSource.MAGIC, 2 * (potion.getAmplifier() + 1));
                } else if (TalesEffects.is(potion, MobEffects.POISON, WizardryPotions.decay, MobEffects.WITHER)) {
                    event.setResult(Event.Result.DENY);
                } else if (TalesEffects.is(potion, WizardryPotions.curse_of_undeath)) {
                    event.setResult(Event.Result.DENY);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onSleepTry(PlayerSleepInBedEvent event) {
        if (event.getEntity() instanceof EntityLivingBase) {
            EntityLivingBase living = event.getEntityLiving();
            if (Race.is(living, Race.undead)) {
                event.setResult(EntityPlayer.SleepResult.OTHER_PROBLEM);
            }
        }
    }

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public static void onHungerBarRender(RenderGameOverlayEvent.Pre event) {
        if (Race.is(Minecraft.getMinecraft().player, Race.undead) &&
                event.getType().equals(RenderGameOverlayEvent.ElementType.FOOD)) {
            event.setCanceled(true);
        }
    }
}
