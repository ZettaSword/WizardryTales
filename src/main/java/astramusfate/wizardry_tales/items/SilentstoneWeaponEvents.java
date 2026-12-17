package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.registry.TalesEffects;
import astramusfate.wizardry_tales.registry.TalesItems;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Server-side Silence application for Silentstone melee tools and arrows. */
@Mod.EventBusSubscriber
public final class SilentstoneWeaponEvents {
    private static final String SILENTSTONE_ARROW = "wizardry_tales_silentstone_arrow";
    private static final ThreadLocal<EntityPlayer> ACTIVE_BOW_SHOT = new ThreadLocal<>();

    private SilentstoneWeaponEvents() { }

    public static void beginBowShot(EntityPlayer player) {
        ACTIVE_BOW_SHOT.set(player);
    }

    public static void endBowShot() {
        ACTIVE_BOW_SHOT.remove();
    }

    @SubscribeEvent
    public static void tagSilentstoneArrows(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityArrow)) return;
        EntityPlayer player = ACTIVE_BOW_SHOT.get();
        EntityArrow arrow = (EntityArrow) event.getEntity();
        if (player != null && arrow.shootingEntity == player) {
            arrow.getEntityData().setBoolean(SILENTSTONE_ARROW, true);
        }
    }

    @SubscribeEvent
    public static void silenceOnHit(LivingHurtEvent event) {
        EntityLivingBase target = event.getEntityLiving();
        if (target.world.isRemote || event.isCanceled() || event.getAmount() <= 0.0F) return;

        Entity immediate = event.getSource().getImmediateSource();
        if (immediate instanceof EntityArrow) {
            if (((EntityArrow) immediate).getEntityData().getBoolean(SILENTSTONE_ARROW)) applySilence(target);
            return;
        }

        Entity trueSource = event.getSource().getTrueSource();
        if (!(trueSource instanceof EntityPlayer)) return;
        EntityPlayer attacker = (EntityPlayer) trueSource;
        if (isSilentstoneMelee(attacker.getHeldItemMainhand())
                || isSilentstoneMelee(attacker.getHeldItemOffhand())) {
            applySilence(target);
        }
    }

    private static boolean isSilentstoneMelee(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.getItem() == TalesItems.silentstone_pickaxe
                || stack.getItem() == TalesItems.silentstone_shovel
                || stack.getItem() == TalesItems.silentstone_axe
                || stack.getItem() == TalesItems.silentstone_hoe
                || stack.getItem() == TalesItems.silentstone_sword;
    }

    private static void applySilence(EntityLivingBase target) {
        if (TalesEffects.silence == null) return;
        int duration = Math.max(20, Tales.chanting.silentstoneWeaponSilenceDuration);
        target.addPotionEffect(new PotionEffect(TalesEffects.silence, duration));
    }
}
