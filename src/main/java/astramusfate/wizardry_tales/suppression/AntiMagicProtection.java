package astramusfate.wizardry_tales.suppression;

import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.items.ItemSilentstoneArmor;
import astramusfate.wizardry_tales.registry.TalesItems;
import baubles.api.BaublesApi;
import electroblob.wizardry.util.MagicDamage;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.PotionEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Random;
import java.util.List;

/** Finite, player-accessible protection against hostile Chanting and magic damage. */
@Mod.EventBusSubscriber
public final class AntiMagicProtection {
    private static final Random RANDOM = new Random();

    private AntiMagicProtection() { }

    public static boolean blocksCasterChant(EntityLivingBase caster) {
        return Tales.chanting.antiChantingEnabled && Tales.chanting.silencePendantBlocksCasting
                && hasPendant(caster);
    }

    /** Returns true when protection consumes an incoming hostile Chant. */
    public static boolean blocksIncomingChant(EntityLivingBase target, List<String> words) {
        if (!(target instanceof EntityPlayer)) return false;
        EntityPlayer player = (EntityPlayer) target;
        ItemStack active = player.isHandActive() ? player.getActiveItemStack() : ItemStack.EMPTY;
        if (!active.isEmpty() && active.getItem() == TalesItems.nullification_shield) {
            int power = chantPower(words);
            int durabilityCost = Math.max(1, Tales.chanting.nullificationShieldDurabilityCost) * power;
            active.damageItem(durabilityCost, player);
            if (player.world != null && !player.world.isRemote) {
                player.world.playSound(null, player.getPosition(), SoundEvents.ITEM_SHIELD_BLOCK,
                        SoundCategory.PLAYERS, 0.8F, 0.85F + RANDOM.nextFloat() * 0.25F);
                player.sendStatusMessage(new net.minecraft.util.text.TextComponentString(
                        "The Nullification Shield absorbs the chant."), true);
            }
            return true;
        }

        int armorPieces = countArmorPieces(player);
        double armorChance = Math.min(0.75D,
                Math.max(0.0D, Tales.chanting.silentstoneArmorEffectResistancePerPiece) * armorPieces);
        if (armorChance > 0.0D && RANDOM.nextDouble() < armorChance) return true;

        if (hasPendant(player) && RANDOM.nextDouble()
                < Math.max(0.0D, Math.min(1.0D, Tales.chanting.silencePendantEffectResistance))) return true;
        return false;
    }

    private static int chantPower(List<String> words) {
        if (words == null) return 1;
        for (int i = 0; i + 1 < words.size(); i++) {
            if (!"power".equalsIgnoreCase(words.get(i))) continue;
            try { return Math.max(1, Math.min(10, Integer.parseInt(words.get(i + 1)))); }
            catch (NumberFormatException ignored) { return 1; }
        }
        return 1;
    }

    public static int countArmorPieces(EntityPlayer player) {
        int count = 0;
        for (ItemStack stack : player.inventory.armorInventory) {
            if (!stack.isEmpty() && stack.getItem() instanceof ItemSilentstoneArmor) count++;
        }
        return count;
    }

    public static boolean hasPendant(EntityLivingBase entity) {
        return entity instanceof EntityPlayerMP
                && BaublesApi.isBaubleEquipped((EntityPlayerMP) entity, TalesItems.silence_pendant) >= 0;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void reduceMagicDamage(LivingHurtEvent event) {
        if (!Tales.chanting.antiChantingEnabled || !(event.getEntityLiving() instanceof EntityPlayer)) return;
        boolean magical = event.getSource().isMagicDamage();
        if (!magical) {
            String damageType = event.getSource().getDamageType();
            for (MagicDamage.DamageType type : MagicDamage.DamageType.values()) {
                if (type.name().equals(damageType)) { magical = true; break; }
            }
        }
        if (!magical) return;
        int pieces = countArmorPieces((EntityPlayer) event.getEntityLiving());
        double reduction = Math.min(0.8D,
                Math.max(0.0D, Tales.chanting.silentstoneArmorDamageReductionPerPiece) * pieces);
        if (reduction > 0.0D) event.setAmount((float) (event.getAmount() * (1.0D - reduction)));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void resistHarmfulPotions(PotionEvent.PotionApplicableEvent event) {
        if (!Tales.chanting.antiChantingEnabled || event.getPotionEffect() == null
                || !event.getPotionEffect().getPotion().isBadEffect()) return;
        EntityLivingBase entity = event.getEntityLiving();
        if (!(entity instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) entity;
        int pieces = countArmorPieces(player);
        double chance = Math.min(0.75D,
                Math.max(0.0D, Tales.chanting.silentstoneArmorEffectResistancePerPiece) * pieces);
        if (hasPendant(player)) chance = 1.0D - (1.0D - chance)
                * (1.0D - Math.max(0.0D, Math.min(1.0D, Tales.chanting.silencePendantEffectResistance)));
        if (chance > 0.0D && RANDOM.nextDouble() < chance) event.setResult(Event.Result.DENY);
    }
}
