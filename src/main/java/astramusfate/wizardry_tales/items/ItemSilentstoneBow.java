package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.registry.TalesTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Bow whose arrows briefly suppress Chanting when they hit a creature. */
public final class ItemSilentstoneBow extends ItemBow {
    public ItemSilentstoneBow() {
        setRegistryName(WizardryTales.MODID, "silentstone_bow");
        setUnlocalizedName(WizardryTales.MODID + ":silentstone_bow");
        setCreativeTab(TalesTabs.Items);
        setMaxDamage(768);
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityLivingBase entity, int timeLeft) {
        boolean markProjectiles = !world.isRemote && entity instanceof EntityPlayer;
        if (markProjectiles) SilentstoneWeaponEvents.beginBowShot((EntityPlayer) entity);
        try {
            super.onPlayerStoppedUsing(stack, world, entity, timeLeft);
        } finally {
            if (markProjectiles) SilentstoneWeaponEvents.endBowShot();
        }
    }
}
