package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.entity.construct.EntityChantShieldVisual;
import astramusfate.wizardry_tales.renderers.RenderChantShieldVisual;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

/** Draws reflect after the protected entity's model so the mesh never clips behind it. */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID, value = Side.CLIENT)
public final class ChantReflectRenderer {

    private ChantReflectRenderer() {}

    @SubscribeEvent
    public static void onLivingRenderPost(RenderLivingEvent.Post<?> event) {
        if (event.getEntity() instanceof EntityPlayer) return;
        renderFor(event.getEntity(), event.getX(), event.getY(), event.getZ(),
                event.getPartialRenderTick());
    }

    @SubscribeEvent
    public static void onPlayerRenderPost(RenderPlayerEvent.Post event) {
        renderFor(event.getEntityPlayer(), event.getX(), event.getY(), event.getZ(),
                event.getPartialRenderTick());
    }

    private static void renderFor(EntityLivingBase owner, double x, double y, double z,
                                  float partialTicks) {
        AxisAlignedBB searchArea = owner.getEntityBoundingBox().grow(4.0D);
        for (EntityChantShieldVisual visual : owner.world.getEntitiesWithinAABB(
                EntityChantShieldVisual.class, searchArea)) {
            if (!visual.isDead && visual.isReflectVisual() && visual.getShieldOwner() == owner) {
                RenderChantShieldVisual.renderReflectOverlay(visual, x, y, z, partialTicks);
            }
        }
    }
}
