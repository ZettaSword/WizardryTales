package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.WizardryTales;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Keeps fall damage suppressed until a spell target lands.
 */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public final class UndoGravityEvents {
    public static final String PROTECT_FALL_KEY = "wizardry_tales_undo_gravity_fall_protection";

    private UndoGravityEvents() {
    }

    @SubscribeEvent
    public static void protectFall(LivingFallEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity.getEntityData().getBoolean(PROTECT_FALL_KEY)) {
            event.setCanceled(true);
            entity.fallDistance = 0.0F;
        }
    }

    @SubscribeEvent
    public static void clearAfterLanding(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity.world.isRemote || !entity.getEntityData().getBoolean(PROTECT_FALL_KEY)) return;
        entity.fallDistance = 0.0F;
        if (entity.onGround) entity.getEntityData().removeTag(PROTECT_FALL_KEY);
    }
}
