package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.api.Arcanist;
import astramusfate.wizardry_tales.api.Aterna;
import astramusfate.wizardry_tales.api.Thief;
import astramusfate.wizardry_tales.data.EventsBase;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.cap.ISoul;
import astramusfate.wizardry_tales.data.cap.Mana;
import astramusfate.wizardry_tales.data.cap.StatIds;
import astramusfate.wizardry_tales.data.cap.StatProgression;
import astramusfate.wizardry_tales.registry.TalesItems;
import electroblob.wizardry.client.DrawingUtils;
import electroblob.wizardry.event.SpellCastEvent;
import electroblob.wizardry.registry.WizardryItems;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import vazkii.patchouli.common.item.ItemModBook;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Stat events are divided on two categories: Triggers - things that add/remove stats, and Actions - things that use stats values.
 **/
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public class StatEvents extends EventsBase {

    private static final ResourceLocation ui =
            new ResourceLocation(WizardryTales.MODID + ":textures/gui/status.png");
    private static final int MOVING_TICKS_PER_AGILITY_POINT = 5;
    private static final double MIN_HORIZONTAL_MOVEMENT_SQUARED = 0.0001D;
    private static final Map<UUID, MovementSample> MOVEMENT_SAMPLES = new HashMap<>();

    private static final class MovementSample {
        private final int dimension;
        private double x;
        private double z;
        private int movingTicks;

        private MovementSample(EntityPlayer player) {
            dimension = player.dimension;
            x = player.posX;
            z = player.posZ;
        }

        private void update(EntityPlayer player) {
            x = player.posX;
            z = player.posZ;
        }
    }

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public static void onStatusUI(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.HOTBAR) return;
        if (!Tales.stats.enabled || !Tales.stats.allow_status) return;

        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (player == null) return;
        ISoul soul = Mana.getSoul(player);
        ItemStack stack = player.getHeldItemMainhand();
        if (soul == null || stack.getItem() != TalesItems.status_page) return;

        //event.setCanceled(true);
        GlStateManager.enableBlend();
        Minecraft.getMinecraft().getTextureManager().bindTexture(ui);
        int left = event.getResolution().getScaledWidth() / 2 - 70;
        int y = event.getResolution().getScaledHeight() - 250;
        DrawingUtils.drawTexturedRect(left, y, 0, 0, 145, 180,
                145, 180);

        Arcanist.push();
        Minecraft.getMinecraft().fontRenderer.drawString(player.getDisplayNameString(), left + 45, y + 17, 0x0D1228);
        Minecraft.getMinecraft().fontRenderer.drawString("Race: " + Aterna.capitalize(soul.getRace()), left + 20, y + 25, 0x0D1228);
        Minecraft.getMinecraft().fontRenderer.drawString("Health Points: " + (int) (player.getHealth()) + "/" + (int) ((player.getMaxHealth())), left + 20, y + 50, 0x902C2E);
        Minecraft.getMinecraft().fontRenderer.drawString("Mana Points: " + (int) (Math.floor(soul.getMP())) + "/" + (int) (Math.floor(soul.getMaxMP())), left + 20, y + 70, 0x1D2A60);

        Minecraft.getMinecraft().fontRenderer.drawString("Strength: " + statDisplay(soul, StatIds.str_id), left + 20, y + 90, 0x975D31);
        Minecraft.getMinecraft().fontRenderer.drawString("Constitution: " + statDisplay(soul, StatIds.con_id), left + 20, y + 100, 0x902C2E);
        Minecraft.getMinecraft().fontRenderer.drawString("Agility: " + statDisplay(soul, StatIds.agi_id), left + 20, y + 110, 0x329050);
        Minecraft.getMinecraft().fontRenderer.drawString("Intelligence: " + statDisplay(soul, StatIds.int_id), left + 20, y + 120, 0x5C5690);
        Arcanist.pop();

        Minecraft.getMinecraft().getTextureManager().bindTexture(Gui.ICONS);
        GlStateManager.disableBlend();
    }

    // TRIGGERS

    private static String statDisplay(ISoul soul, int statId) {
        return StatProgression.displayedLevel(soul, statId) + "/" + StatProgression.maximumFor(statId);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTickTrigger(TickEvent.PlayerTickEvent event) {
        if (event.player == null) return;
        UUID playerId = event.player.getUniqueID();
        if (!Tales.stats.enabled) {
            MOVEMENT_SAMPLES.remove(playerId);
            return;
        }
        if (event.phase != TickEvent.Phase.END || event.player.world.isRemote
                || !(event.player instanceof EntityPlayerMP)) return;

        EntityPlayer player = event.player;
        ISoul soul = Mana.getSoul(player);
        if (soul == null) return;
        MovementSample sample = MOVEMENT_SAMPLES.get(playerId);
        if (sample == null || sample.dimension != player.dimension) {
            MOVEMENT_SAMPLES.put(playerId, new MovementSample(player));
            return;
        }

        double dx = player.posX - sample.x;
        double dz = player.posZ - sample.z;
        boolean movingOnFoot = player.onGround && player.getRidingEntity() == null
                && dx * dx + dz * dz >= MIN_HORIZONTAL_MOVEMENT_SQUARED;
        if (movingOnFoot) {
            if (++sample.movingTicks >= MOVING_TICKS_PER_AGILITY_POINT) {
                soul.addStat(player, StatIds.agi_id, 1);
                sample.movingTicks = 0;
            }
        } else {
            sample.movingTicks = 0;
        }
        sample.update(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void clearMovementOnLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player != null) MOVEMENT_SAMPLES.remove(event.player.getUniqueID());
    }

    @SubscribeEvent
    public static void clearMovementOnClone(net.minecraftforge.event.entity.player.PlayerEvent.Clone event) {
        if (event.getEntityPlayer() != null) MOVEMENT_SAMPLES.remove(event.getEntityPlayer().getUniqueID());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamageGetTrigger(LivingDamageEvent event) {
        if (!Tales.stats.enabled || event.getEntity().world.isRemote || event.getAmount() <= 0.0F) return;
        if (event.getEntity() instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) event.getEntity();
            ISoul soul = Mana.getSoul(player);
            if (soul != null) soul.addStat(player, StatIds.con_id, 1);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPhysicalDamageDealt(LivingDamageEvent event) {
        if (!Tales.stats.enabled || event.getEntity().world.isRemote || event.getAmount() <= 0.0F) return;
        DamageSource source = event.getSource();
        if (!"player".equals(source.getDamageType()) || !(source.getTrueSource() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) source.getTrueSource();
        ISoul soul = Mana.getSoul(player);
        if (soul != null) soul.addStat(player, StatIds.str_id, 1);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onWandSpellModifiers(SpellCastEvent.Pre event) {
        if (!Tales.stats.enabled || event.getSource() != SpellCastEvent.Source.WAND
                || !(event.getCaster() instanceof EntityPlayer)) return;
        ISoul soul = Mana.getSoul((EntityPlayer) event.getCaster());
        if (soul == null || event.getModifiers() == null) return;
        double level = StatProgression.level(soul, StatIds.int_id);
        if (level <= 0.0D) return;

        SpellModifiers modifiers = event.getModifiers();
        float cooldown = modifiers.get(WizardryItems.cooldown_upgrade);
        float cooldownScale = (float) StatProgression.intelligenceCooldownMultiplier(level);
        modifiers.set(WizardryItems.cooldown_upgrade, cooldown * cooldownScale, true);

        if (isDamageSpell(event.getSpell())) {
            float potency = modifiers.get(SpellModifiers.POTENCY);
            float damageScale = (float) StatProgression.intelligenceDamageMultiplier(level);
            modifiers.set(SpellModifiers.POTENCY, potency * damageScale, true);
        }
    }

    private static boolean isDamageSpell(Spell spell) {
        if (spell == null) return false;
        String[] properties = spell.getPropertyKeys();
        if (properties == null) return false;
        for (String property : properties) {
            if (Spell.DAMAGE.equals(property) || Spell.DIRECT_DAMAGE.equals(property)
                    || Spell.SPLASH_DAMAGE.equals(property) || Spell.BURN_DURATION.equals(property)) return true;
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSpellcastTrigger(SpellCastEvent.Post event) {
        if (!Tales.stats.enabled || event.getSource() != SpellCastEvent.Source.WAND
                || !(event.getCaster() instanceof EntityPlayer) || event.getCaster().world.isRemote) return;
        if (event.getCaster() instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) event.getCaster();
            ISoul soul = Mana.getSoul(player);
            if (soul != null) soul.addStat(player, StatIds.int_id, 1);
        }
    }

    @SubscribeEvent
    public static void onFirstEnter(PlayerEvent.PlayerLoggedInEvent event) {
        EntityPlayer player = event.player;
        if (!player.world.isRemote) {
            ISoul soul = Mana.getSoul(player);
            // First enter variable
            if (soul != null && soul.getStat(StatIds.first_enter) == 0) {
                if (Tales.addon.first_enter_dialogue) {
                    Aterna.dialogue(player, "???", "Oh, you're new here!~");
                    Aterna.dialogue(player, "???", "My name is Tenebria. Not sure if you understand this language");
                    Aterna.dialogue(player, "Tenebria", "You were reincarnated in this world after your death in previous one");
                    Aterna.dialogue(player, "Tenebria", "I hope you'll enjoy your time in this new world, bye~");
                }
                if (Tales.addon.first_enter_status) {
                    Aterna.dialogue(player, "Tenebria", "You'll need status card to see your stats");
                    Thief.addItem(player, new ItemStack(TalesItems.status_page, 1));
                }
                if (Tales.addon.first_enter_book || Tales.addon.first_enter_book_ebw) {
                    Aterna.dialogue(player, "Tenebria", "Oh, and also here's small gift from me! :)");
                    if (Tales.addon.first_enter_book) {
                        if (WizardryTales.canCompat("patchouli"))
                            Thief.addItem(player, ItemModBook.forBook("wizardry_tales:tales"));
                    }
                    if (Tales.addon.first_enter_book_ebw) {
                        Thief.addItem(player, new ItemStack(WizardryItems.wizard_handbook, 1));
                    }
                }

                soul.setStat(player, StatIds.first_enter, 1);
            }
        }
    }

    // ACTIONS
}
