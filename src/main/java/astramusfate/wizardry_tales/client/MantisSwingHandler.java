package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.registry.TalesEffects;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

/** Makes Mantis Agility's faster attacks visible in the vanilla arm-swing animation. */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID, value = Side.CLIENT)
public final class MantisSwingHandler {
    private MantisSwingHandler() {}

    @SubscribeEvent
    public static void accelerateSwing(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity == null || !entity.world.isRemote || !entity.isSwingInProgress
                || !entity.isPotionActive(TalesEffects.mantis_agility)) return;

        PotionEffect effect = entity.getActivePotionEffect(TalesEffects.mantis_agility);
        if (effect == null) return;

        int extraTicks = Math.max(1, effect.getAmplifier() + 1);
        // Vanilla's player and mob swing animation lasts six ticks. The
        // accessor for that value is private in 1.12.2.
        int animationLength = 6;
        entity.swingProgressInt = Math.min(animationLength - 1, entity.swingProgressInt + extraTicks);
        entity.swingProgress = Math.min(1.0F, entity.swingProgressInt / (float) animationLength);
    }
}
