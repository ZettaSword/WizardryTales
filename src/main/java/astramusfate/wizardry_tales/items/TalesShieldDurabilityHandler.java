package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.WizardryTales;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Makes Tales shields wear on light hits, which vanilla intentionally ignores. */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public final class TalesShieldDurabilityHandler {
    private TalesShieldDurabilityHandler() { }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void wearOnLightBlockedHit(LivingAttackEvent event) {
        if (event.isCanceled() || !(event.getEntityLiving() instanceof EntityPlayer)) return;

        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        DamageSource source = event.getSource();
        float damage = event.getAmount();
        if (player.world.isRemote || player.getHealth() <= 0.0F
                || player.isEntityInvulnerable(source)
                || (source.isFireDamage() && player.isPotionActive(MobEffects.FIRE_RESISTANCE))
                || source.isUnblockable() || damage <= 0.0F || damage >= 3.0F
                || !player.isActiveItemStackBlocking()) return;

        ItemStack active = player.getActiveItemStack();
        if (active.isEmpty() || !(active.getItem() instanceof ItemChanterShield)
                && !(active.getItem() instanceof ItemNullificationShield)) return;

        Vec3d damageLocation = source.getDamageLocation();
        if (damageLocation == null) return;

        // Match vanilla's shield-facing check: the damage source must be in front.
        Vec3d sourceToPlayer = damageLocation.subtractReverse(player.getPositionVector()).normalize();
        Vec3d horizontalSource = new Vec3d(sourceToPlayer.x, 0.0D, sourceToPlayer.z);
        if (horizontalSource.dotProduct(player.getLook(1.0F)) >= 0.0D) return;

        // Vanilla only damages shields for hits of 3 damage or more. Larger hits
        // continue through its normal path, so a single hit is never charged twice.
        active.damageItem(1, (EntityLivingBase) player);
    }
}
