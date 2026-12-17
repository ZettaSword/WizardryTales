package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.api.Aterna;
import astramusfate.wizardry_tales.api.Solver;
import astramusfate.wizardry_tales.api.Thief;
import astramusfate.wizardry_tales.api.classes.IInscribed;
import astramusfate.wizardry_tales.client.MagicLoadHud;
import astramusfate.wizardry_tales.chanting.ChantingCodex;
import astramusfate.wizardry_tales.data.EventsBase;
import astramusfate.wizardry_tales.data.Lexicon;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.cap.ISoul;
import astramusfate.wizardry_tales.data.cap.Mana;
import astramusfate.wizardry_tales.items.TalesBauble;
import baubles.api.BaubleType;
import baubles.api.BaublesApi;
import com.google.common.collect.Lists;
import electroblob.wizardry.client.DrawingUtils;
import electroblob.wizardry.data.WizardData;
import electroblob.wizardry.event.SpellCastEvent;
import electroblob.wizardry.item.ISpellCastingItem;
import electroblob.wizardry.item.ItemArtefact;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.registry.Spells;
import electroblob.wizardry.util.EntityUtils;
import electroblob.wizardry.util.InventoryUtils;
import electroblob.wizardry.util.WandHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static astramusfate.wizardry_tales.events.EventsHandler.getCost;
import static astramusfate.wizardry_tales.events.EventsHandler.isValid;
import static astramusfate.wizardry_tales.events.SpellCreationHelper.getChosenSpellIndex;

@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public class SpellcastingHandler extends EventsBase implements Lexicon {
    private static final String ARROW_CHANT_TAG = "wizardry_tales_inscribed_chant";
    private static final String ARROW_CASTER_TAG = "wizardry_tales_inscribed_caster";
    private static final String ARROW_CHANT_FIRED_TAG = "wizardry_tales_inscribed_chant_fired";
    private static final Map<UUID, PendingArrowChant> PENDING_ARROW_CHANTS = new HashMap<>();

    private static final class PendingArrowChant {
        private final int dimension;
        private final long createdAt;
        private final String chant;

        private PendingArrowChant(int dimension, long createdAt, String chant) {
            this.dimension = dimension;
            this.createdAt = createdAt;
            this.chant = chant;
        }
    }

    @SubscribeEvent
    public static void rememberInscribedBowArrow(ArrowLooseEvent event) {
        if (event.getWorld().isRemote) return;
        String chant = getInscribedArrowChant(event.getBow(), event.getEntityPlayer());
        if (chant == null) return;
        PENDING_ARROW_CHANTS.put(event.getEntityPlayer().getUniqueID(),
                new PendingArrowChant(event.getWorld().provider.getDimension(),
                        event.getWorld().getTotalWorldTime(), chant));
    }

    @SubscribeEvent
    public static void attachInscriptionToArrow(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityArrow)
                || event.getWorld().getMinecraftServer() == null) return;

        EntityArrow arrow = (EntityArrow) event.getEntity();
        long now = event.getWorld().getTotalWorldTime();
        List<UUID> expired = new ArrayList<>();
        for (Map.Entry<UUID, PendingArrowChant> entry : PENDING_ARROW_CHANTS.entrySet()) {
            PendingArrowChant pending = entry.getValue();
            if (pending.dimension != event.getWorld().provider.getDimension()
                    || now - pending.createdAt > 10L) {
                expired.add(entry.getKey());
            }
        }
        for (UUID uuid : expired) PENDING_ARROW_CHANTS.remove(uuid);

        // Associate the inscription with this arrow's actual shooter. Matching
        // the nearest pending player can let an unrelated arrow consume a
        // shooter's pending chant, leaving their real arrow to use the fallback
        // player-cast path (which loses the arrow impact position).
        if (!(arrow.shootingEntity instanceof EntityPlayerMP)) return;
        EntityPlayerMP shooter = (EntityPlayerMP) arrow.shootingEntity;
        UUID shooterId = shooter.getUniqueID();
        NBTTagCompound data = arrow.getEntityData();
        if (data.hasKey(ARROW_CHANT_TAG)) {
            PENDING_ARROW_CHANTS.remove(shooterId);
            return;
        }

        String chant = getInscribedArrowChant(shooter.getHeldItemMainhand(), shooter);
        if (chant == null) chant = getInscribedArrowChant(shooter.getHeldItemOffhand(), shooter);

        PendingArrowChant pending = PENDING_ARROW_CHANTS.remove(shooterId);
        if (chant == null && pending != null
                && pending.dimension == event.getWorld().provider.getDimension()
                && now - pending.createdAt <= 10L) {
            chant = pending.chant;
        }
        if (chant == null) return;

        data.setString(ARROW_CHANT_TAG, chant);
        data.setUniqueId(ARROW_CASTER_TAG, shooterId);
    }

    @Nullable
    private static String getInscribedArrowChant(ItemStack weapon, EntityPlayer player) {
        if (weapon.isEmpty() || !checkCondition(weapon, Lexicon.condition_hit, player) || !weapon.hasTagCompound()) return null;
        NBTTagCompound tag = weapon.getTagCompound();
        if (!tag.hasKey("spell") || !tag.hasKey("condition")) return null;
        String condition = tag.getString("condition");
        if (!SpellCreation.findIn(condition, Lexicon.condition_hit)) return null;
        return tag.getString("spell");
    }

    @SubscribeEvent
    public static void castInscribedArrowChant(ProjectileImpactEvent.Arrow event) {
        EntityArrow arrow = event.getArrow();
        if (arrow.world.isRemote || arrow.world.getMinecraftServer() == null) return;
        NBTTagCompound data = arrow.getEntityData();
        if (!data.hasKey(ARROW_CHANT_TAG) || data.getBoolean(ARROW_CHANT_FIRED_TAG)
                || !data.hasUniqueId(ARROW_CASTER_TAG)) return;

        data.setBoolean(ARROW_CHANT_FIRED_TAG, true);
        EntityPlayerMP caster = arrow.world.getMinecraftServer().getPlayerList()
                .getPlayerByUUID(data.getUniqueId(ARROW_CASTER_TAG));
        if (caster == null) return;

        RayTraceResult hit = event.getRayTraceResult();
        Entity target = hit.typeOfHit == RayTraceResult.Type.ENTITY ? hit.entityHit : null;
        List<String> words = SpellCreation.getSpell(SpellCreation.getMsg(data.getString(ARROW_CHANT_TAG)));
        SpellCreation.createConditionProjectileImpact(words, caster, target, hit);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void enforceCastingArmourRequirement(SpellCastEvent.Pre event) {
        if (!Tales.addon.cast_worn_req || event.getSpell() == Spells.none
                || !(event.getCaster() instanceof EntityPlayer)
                || event.getSpell().getTier().ordinal() < Tales.addon.cast_worn_req_tier) return;

        EntityPlayer player = (EntityPlayer) event.getCaster();
        if (!Thief.isWearingAnyFullWizardryArmourSet(player)) {
            event.setCanceled(true);
            if (!player.world.isRemote) Aterna.translate(player, true, "spellcasting.wearing_required");
        }
    }

    @SubscribeEvent
    public static void onInscribedItemHit(LivingHurtEvent event) {
        if (event.getSource().getTrueSource() instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) event.getSource().getTrueSource();
            Entity immediateSource = event.getSource().getImmediateSource();
            boolean arrowHit = immediateSource instanceof EntityArrow;
            if (arrowHit && ((EntityArrow) immediateSource).getEntityData().hasKey(ARROW_CHANT_TAG)) return;

            ItemStack stack = player.getHeldItemMainhand();
            if (stack.isEmpty() || !checkCondition(stack, Lexicon.condition_hit, player)
                    || (!arrowHit && player.getCooldownTracker().hasCooldown(stack.getItem()))) return;

            NBTTagCompound tag = stack.getTagCompound();
            if (tag != null && tag.hasKey("spell") && tag.hasKey("condition")
                    && SpellCreation.findIn(tag.getString("condition"), Lexicon.condition_hit)) {
                if (!arrowHit) player.getCooldownTracker().setCooldown(stack.getItem(), 20);
                String msg = SpellCreation.getMsg(tag.getString("spell"));
                List<String> words = getInscribedChantWords(msg);
                if (arrowHit) {
                    EntityLivingBase hitEntity = event.getEntityLiving();
                    RayTraceResult hit = new RayTraceResult(hitEntity, hitEntity.getPositionVector());
                    SpellCreation.createConditionProjectileImpact(words, player, hitEntity, hit);
                } else {
                    SpellCreation.createConditionSpell(words, player, event.getEntityLiving(), !player.world.isRemote);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onInscribedItemDamage(LivingDamageEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) event.getEntityLiving();
            List<ItemStack> stacks = getChantedItems(player);
            for (ItemStack stack : stacks) {
                if (stack != null && checkCondition(stack, Lexicon.condition_damage, player)
                        && !player.getCooldownTracker().hasCooldown(stack.getItem())) {
                    NBTTagCompound tag = stack.getTagCompound();
                    if (tag != null) {
                        if (tag.hasKey("spell") && tag.hasKey("condition")
                                && SpellCreation.findIn(tag.getString("condition"), Lexicon.condition_damage)) {
                            if (stopUsageIf(tag, e -> (player.getHealth() / player.getMaxHealth()) > e)) return;
                            player.getCooldownTracker().setCooldown(stack.getItem(), 20);

                            String msg = SpellCreation.getMsg(tag.getString("spell"));
                            List<String> words = SpellCreation.getSpell(msg);
                            String[] spell = words.toArray(new String[0]);
                            List<String> set = Lists.newArrayList();
                            try {
                                set.addAll(Arrays.asList(spell));
                                set.remove(Lexicon.par_shape);
                                set.remove(Lexicon.shape_inscribe);
                            } catch (Exception e) {
                                Aterna.messageBar(player, "Problem when casting!");
                            }

                            SpellCreation.createConditionSpell(set, player, player, !player.world.isRemote);
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onInscribedItemTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        EntityPlayer player = event.player;
        boolean halfSecond = Solver.doEvery(player, 0.5D);
        boolean fullSecond = Solver.doEvery(player, 1.0D);
        if (!halfSecond && !fullSecond) return;

        // Inventory, Baubles and armour are only needed when a condition is checked.
        // Avoid walking all of those slots on the other 19 ticks each second.
        List<ItemStack> stacks = getChantedItems(player);
        if (fullSecond) {
            onTick(player, stacks);
            onLightLevel(player, stacks);
        }
        if (halfSecond) onSneak(player, stacks);
    }

    @SubscribeEvent
    public static void onInscribedItemUse(PlayerInteractEvent.RightClickItem event) {
        onItemUse(event);
        onSpell(event);
    }


    public static void onItemUse(PlayerInteractEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        ItemStack stack = player.getHeldItem(event.getHand());
        if (stack.isEmpty() || !checkCondition(stack, Lexicon.condition_use, player)
                || player.getCooldownTracker().hasCooldown(stack.getItem())) return;

        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey("spell") || !tag.hasKey("condition")
                || !SpellCreation.findIn(tag.getString("condition"), Lexicon.condition_use)) return;

        player.getCooldownTracker().setCooldown(stack.getItem(), 20);
        String msg = SpellCreation.getMsg(tag.getString("spell"));
        List<String> words = getInscribedChantWords(msg);
        SpellCreation.createConditionSpell(words, player, player, !player.world.isRemote);
    }

    private static List<String> getInscribedChantWords(String message) {
        List<String> words = new ArrayList<>(SpellCreation.getSpell(message));
        for (int i = 0; i + 1 < words.size(); i++) {
            if ("shape".equalsIgnoreCase(words.get(i))
                    && ("inscribe".equalsIgnoreCase(words.get(i + 1))
                    || "scribe".equalsIgnoreCase(words.get(i + 1)))) {
                words.remove(i + 1);
                words.remove(i);
                break;
            }
        }
        return words;
    }

    private static void onSpell(PlayerInteractEvent event) {
        if (event.getItemStack().getItem() instanceof ISpellCastingItem) {
            EntityPlayer player = event.getEntityPlayer();
            ISoul soul = Mana.getSoul(player);
            Spell spell = WandHelper.getCurrentSpell(event.getItemStack());
            if (soul == null) return;
        }
    }

    public static void onSpellcast(EntityPlayer player, ItemStack stack) {
        if (stack != null && checkCondition(stack, Lexicon.condition_spellcast, player)
                && !player.getCooldownTracker().hasCooldown(stack.getItem())) {
            NBTTagCompound tag = stack.getTagCompound();
            if (tag != null) {
                if (tag.hasKey("spell") && tag.hasKey("condition")
                        && SpellCreation.findIn(tag.getString("condition"), Lexicon.condition_spellcast)) {
                    player.getCooldownTracker().setCooldown(stack.getItem(), 20);
                    int id = getChosenSpellIndex(stack);
                    String msg;
                    if (tag.hasKey("spell" + id)) {
                        msg = SpellCreation.getMsg(tag.getString("spell" + id));
                    } else {
                        msg = SpellCreation.getMsg(tag.getString("spell"));
                    }
                    List<String> words = SpellCreation.getSpell(msg);
                    String[] spell = words.toArray(new String[0]);
                    List<String> set = Lists.newArrayList();
                    try {
                        set.addAll(Arrays.asList(spell));
                        set.remove(Lexicon.par_shape);
                        set.remove(Lexicon.shape_inscribe);
                    } catch (Exception e) {
                        Aterna.messageBar(player, "Problem when casting!");
                    }

                    SpellCreation.createConditionSpell(set, player, player, !player.world.isRemote);
                }
            }
        }
    }

    private static void onSneak(EntityPlayer player, List<ItemStack> stacks) {
        if (!player.isSneaking()) return;
        for (ItemStack stack : stacks) {
            if (stack != null && checkCondition(stack, Lexicon.condition_sneak, player)
                    && !player.getCooldownTracker().hasCooldown(stack.getItem())) {
                NBTTagCompound tag = stack.getTagCompound();
                if (tag != null) {
                    if (tag.hasKey("spell") && tag.hasKey("condition")
                            && SpellCreation.findIn(tag.getString("condition"), Lexicon.condition_sneak)) {
                        player.getCooldownTracker().setCooldown(stack.getItem(), 20);

                        String msg = SpellCreation.getMsg(tag.getString("spell"));
                        List<String> words = SpellCreation.getSpell(msg);
                        String[] spell = words.toArray(new String[0]);
                        List<String> set = Lists.newArrayList();
                        try {
                            set.addAll(Arrays.asList(spell));
                            set.remove(Lexicon.par_shape);
                            set.remove(Lexicon.shape_inscribe);
                        } catch (Exception e) {
                            Aterna.messageBar(player, "Problem when casting!");
                        }

                        SpellCreation.createConditionSpell(set, player, player, !player.world.isRemote);
                    }
                }
            }
        }
    }

    private static void onTick(EntityPlayer player, List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            if (stack != null && checkCondition(stack, Lexicon.condition_tick, player)
                    && !player.getCooldownTracker().hasCooldown(stack.getItem())) {
                NBTTagCompound tag = stack.getTagCompound();
                if (tag != null) {
                    if (tag.hasKey("spell") && tag.hasKey("condition")
                            && SpellCreation.findIn(tag.getString("condition"), Lexicon.condition_tick)) {
                        player.getCooldownTracker().setCooldown(stack.getItem(), 20);

                        String msg = SpellCreation.getMsg(tag.getString("spell"));
                        List<String> words = SpellCreation.getSpell(msg);
                        String[] spell = words.toArray(new String[0]);
                        List<String> set = Lists.newArrayList();
                        try {
                            set.addAll(Arrays.asList(spell));
                            set.remove(Lexicon.par_shape);
                            set.remove(Lexicon.shape_inscribe);
                        } catch (Exception e) {
                            Aterna.messageBar(player, "Problem when casting!");
                        }

                        SpellCreation.createConditionSpell(set, player, player, !player.world.isRemote);
                    }
                }
            }
        }
    }

    private static void onLightLevel(EntityPlayer player, List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            if (stack != null && checkCondition(stack, Lexicon.condition_light_level, player)
                    && !player.getCooldownTracker().hasCooldown(stack.getItem())) {

                float f = player.getBrightness();
                NBTTagCompound tag = stack.getTagCompound();

                if (tag != null) {
                    int value = Math.min(getParameter(tag), 100);
                    if (f <= Math.max(value, 0.0F) / 100F && tag.hasKey("spell") && tag.hasKey("condition")
                            && SpellCreation.findIn(tag.getString("condition"), Lexicon.condition_light_level)) {
                        player.getCooldownTracker().setCooldown(stack.getItem(), 20);

                        String msg = SpellCreation.getMsg(tag.getString("spell"));
                        List<String> words = SpellCreation.getSpell(msg);
                        String[] spell = words.toArray(new String[0]);
                        List<String> set = Lists.newArrayList();
                        try {
                            set.addAll(Arrays.asList(spell));
                            set.remove(Lexicon.par_shape);
                            set.remove(Lexicon.shape_inscribe);
                        } catch (Exception e) {
                            Aterna.messageBar(player, "Problem when casting!");
                        }

                        SpellCreation.createConditionSpell(set, player, player, !player.world.isRemote);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onInscribedItemDayNight(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.START && Solver.doEvery(event.player, 5.0D)) {
            EntityPlayer player = event.player;
            List<ItemStack> stacks = getChantedItems(player);
            for (ItemStack stack : stacks) {
                if (stack != null && (checkCondition(stack, Lexicon.condition_night, player) || checkCondition(stack, Lexicon.condition_day, player))
                        && !player.getCooldownTracker().hasCooldown(stack.getItem())) {
                    NBTTagCompound tag = stack.getTagCompound();
                    if (tag != null) {
                        if (tag.hasKey("spell") && tag.hasKey("condition")) {
                            if ((player.world.provider.isDaytime() && SpellCreation.findIn(tag.getString("condition"), Lexicon.condition_day))
                                    || (!player.world.provider.isDaytime() && SpellCreation.findIn(tag.getString("condition"), Lexicon.condition_night))) {
                                player.getCooldownTracker().setCooldown(stack.getItem(), 20);

                                String msg = SpellCreation.getMsg(tag.getString("spell"));
                                List<String> words = SpellCreation.getSpell(msg);
                                String[] spell = words.toArray(new String[0]);
                                List<String> set = Lists.newArrayList();
                                try {
                                    set.addAll(Arrays.asList(spell));
                                    set.remove(Lexicon.par_shape);
                                    set.remove(Lexicon.shape_inscribe);
                                } catch (Exception e) {
                                    Aterna.messageBar(player, "Problem when casting!");
                                }

                                SpellCreation.createConditionSpell(set, player, player, !player.world.isRemote);
                            }
                        }
                    }
                }
            }
        }
    }

    //TODO: Add more conditions to work! ADD CAPE and etc.

    public static boolean checkCondition(ItemStack stack, String condition) {
        if (ChantingCodex.isConditionDisabled(condition)) return false;
        return !(stack.getItem() instanceof IInscribed) ||
                (((IInscribed) stack.getItem()).canApplyCondition(condition));
    }

    public static boolean checkCondition(ItemStack stack, String condition, EntityPlayer player) {
        if (stack == null || stack.isEmpty()) return false;
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && tag.hasUniqueId("wizardry_tales_seal_owner")
                && (player == null || !tag.getUniqueId("wizardry_tales_seal_owner").equals(player.getUniqueID()))) {
            return false;
        }
        return checkCondition(stack, condition);
    }

    public static boolean stopUsageIf(NBTTagCompound tag, Predicate<Integer> condition_to_meet) {
        int parameter = getParameter(tag);
        if (parameter != Integer.MAX_VALUE) {
            return condition_to_meet.test(parameter);
        }
        return false;
    }

    public static int getParameter(NBTTagCompound tag) {
        if (tag != null && tag.hasKey("parameter")) {
            return tag.getInteger("parameter");
        }
        return Integer.MAX_VALUE;
    }

    public static int getParameter(NBTTagCompound tag, String text) {
        if (tag != null && tag.hasKey(text)) {
            return tag.getInteger(text);
        }
        return Integer.MAX_VALUE;
    }

    public static List<ItemStack> getChantedItems(EntityPlayer player) {
        List<ItemStack> stacks = Lists.newArrayList();
        List<ItemStack> list = InventoryUtils.getPrioritisedHotbarAndOffhand(player);
        list = list.stream().filter(s -> !(s.getItem() instanceof IInscribed) || (s.getItem() instanceof IInscribed && ((IInscribed) s.getItem()).applyConditions())).collect(Collectors.toList());
        if (!list.isEmpty()) stacks.addAll(list);

        List<ItemStack> artefacts = getEquippedArtefacts(player, BaubleType.RING, BaubleType.AMULET,
                BaubleType.CHARM, BaubleType.BELT, BaubleType.BODY, BaubleType.HEAD, BaubleType.TRINKET);
        for (ItemStack artefact : artefacts) {
            if (artefact.getItem() instanceof IInscribed && ((IInscribed) artefact.getItem()).applyConditions()) {
                stacks.add(artefact);
            }
        }


        List<ItemStack> armour = Thief.getItemsFromArmour(player,
                s -> !(s.getItem() instanceof IInscribed) ||
                        (s.getItem() instanceof IInscribed && ((IInscribed) s.getItem()).applyConditions()));
        if (!armour.isEmpty()) stacks.addAll(armour);
        return stacks;
    }

    public static List<ItemStack> getEquippedArtefacts(EntityPlayer player, BaubleType... types) {

        List<ItemStack> artefacts = new ArrayList<>();

        for (BaubleType type : types) {
            for (int slot : type.getValidSlots()) {
                ItemStack stack = BaublesApi.getBaublesHandler(player).getStackInSlot(slot);
                NBTTagCompound tag = stack.getTagCompound();
                if (tag != null && (tag.hasKey("spell")
                        || stack.getItem() instanceof TalesBauble ||
                        stack.getItem() instanceof ItemArtefact)) artefacts.add(stack);
            }
        }

        return artefacts;
    }

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public static void onCustomSpellRender(ItemTooltipEvent event) {
        if (event.getEntityPlayer() != null && event.getEntityPlayer().world != null) {
            ItemStack stack = event.getItemStack();

            if (stack.getTagCompound() == null) return;
            NBTTagCompound tag = stack.getTagCompound();
            if (!tag.hasKey("hidden") || !tag.getBoolean("hidden")) {
                if (stack.getItem() instanceof ISpellCastingItem) {
                    int slot = 0;
                    for (Spell ignored : WandHelper.getSpells(stack)) {
                        if (tag.hasKey("spell" + slot)) {
                            event.getToolTip().add("Spell " + (slot + 1) + ": " + TextFormatting.DARK_GRAY + TextFormatting.ITALIC +
                                    tag.getString("spell" + slot));
                        }
                        slot++;
                    }
                } else {
                    if (tag.hasKey("spell")) {
                        event.getToolTip().add("Spell: " + TextFormatting.DARK_GRAY + TextFormatting.ITALIC +
                                tag.getString("spell"));
                    }
                }
            }

            if (tag.hasKey("condition")) {
                event.getToolTip().add("Condition: " + TextFormatting.DARK_GRAY + TextFormatting.ITALIC + Aterna.capitalize(tag.getString("condition")));
            }

            if (tag.hasKey("parameter")) {
                event.getToolTip().add("Parameter: " + TextFormatting.DARK_GRAY + TextFormatting.ITALIC + ((int) tag.getFloat("parameter")));
            }
        }
    }


    private static final ResourceLocation bar_mana =
            new ResourceLocation(WizardryTales.MODID + ":textures/gui/bar_mana.png");
    private static final ResourceLocation bar_strain =
            new ResourceLocation(WizardryTales.MODID + ":textures/gui/bar_strain.png");

    @SideOnly(Side.CLIENT)
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onEntityShowcase(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.HOTBAR) return;
        if (!Tales.mp.manaPool) return;
        if (WizardryTales.hasPlayerMana) return;

        EntityPlayerSP player = Minecraft.getMinecraft().player;

        if (Minecraft.getMinecraft().playerController.shouldDrawHUD() && player != null) {
            //event.setCanceled(true);
            ISoul soul = Mana.getSoul(player);
            if (soul == null) return;
            GlStateManager.enableBlend();
            Minecraft.getMinecraft().getTextureManager().bindTexture(bar_mana);
            int left = (event.getResolution().getScaledWidth() / 2 + 91) + Tales.mp.manaPool_x;
            int height = GuiIngameForge.right_height + 10;
            int y = (event.getResolution().getScaledHeight() - height) - Tales.mp.manaPool_y;
            if (Tales.mp.manaPoolBar && Tales.chanting.strainHudEnabled) {
                // Reserve room for the mana and strain bars above the vanilla hotbar.
                int lowestManaY = event.getResolution().getScaledHeight() - 22 - 19;
                y = Math.min(y, Math.max(0, lowestManaY));
            }
            double mana = soul.getMP();
            double maxMana = soul.getMaxMP();
            double manaValue = Math.floor(mana / maxMana * 20.0D);

            if (Tales.mp.manaPoolBar) {
                for (int i = 0; i < 10; ++i) {
                    int idx = i * 2 + 1;
                    int x = left - i * 8 - 9;

                    // Draw Background
                    DrawingUtils.drawTexturedRect(x, y, 0, 0, 9, 9,
                            27, 9);

                    if (idx < manaValue) // 9 - full, 18 - half-full, 0 - zero
                        DrawingUtils.drawTexturedRect(x, y, 9, 0,
                                9, 9, 27, 9);
                    else if (idx == manaValue) {
                        DrawingUtils.drawTexturedRect(x, y, 18, 0,
                                9, 9, 27, 9);
                    }
                }
            }

            int x = left - 8 - 9;
            if (Tales.mp.manaPoolNumber)
                Minecraft.getMinecraft().fontRenderer.drawStringWithShadow(((int) Math.floor(mana)) + "",
                        x + 20, y, 0x907FB8);

            if (Tales.mp.manaPoolBar && Minecraft.getMinecraft().playerController.shouldDrawHUD()) {
                if (Tales.chanting.strainHudEnabled) {
                    drawResourceBar(bar_strain, left, y + 10,
                            MagicLoadHud.getClientStrain(), MagicLoadHud.getClientMaximumStrain());
                    Minecraft.getMinecraft().fontRenderer.drawStringWithShadow(
                            formatResourceAmount(MagicLoadHud.getClientStrain()) + "/"
                                    + formatResourceAmount(MagicLoadHud.getClientMaximumStrain()),
                            left + 3, y + 10, 0xFFF1A400);
                }
            }

            Minecraft.getMinecraft().getTextureManager().bindTexture(Gui.ICONS);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.disableBlend();
        }
    }

    @SideOnly(Side.CLIENT)
    private static void drawResourceBar(ResourceLocation texture, int left, int y,
                                        float amount, float maximum) {
        double ratio = maximum <= 0.0F ? 0.0D : Math.max(0.0D, Math.min(1.0D, amount / maximum));
        int fillSteps = (int) Math.floor(ratio * 20.0D);
        Minecraft mc = Minecraft.getMinecraft();
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(texture);
        for (int i = 0; i < 10; i++) {
            int source = i * 2 + 1;
            int x = left - i * 8 - 9;
            DrawingUtils.drawTexturedRect(x, y, 0, 0, 9, 9, 27, 9);
            if (source < fillSteps) {
                DrawingUtils.drawTexturedRect(x, y, 9, 0, 9, 9, 27, 9);
            } else if (source == fillSteps) {
                DrawingUtils.drawTexturedRect(x, y, 18, 0, 9, 9, 27, 9);
            }
        }
    }

    @SideOnly(Side.CLIENT)
    private static String formatResourceAmount(float amount) {
        return Integer.toString(Math.max(0, Math.round(amount)));
    }
}
