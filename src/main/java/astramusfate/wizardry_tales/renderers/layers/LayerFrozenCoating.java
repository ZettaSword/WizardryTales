package astramusfate.wizardry_tales.renderers.layers;

import astramusfate.wizardry_tales.WizardryTales;
import electroblob.wizardry.registry.WizardryPotions;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Renders the frost coating on the mob's animated model instead of a box around its hitbox. */
public final class LayerFrozenCoating extends TalesLayerTiledOverlay<EntityLivingBase> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(WizardryTales.MODID,
            "textures/misc/frost_coating.png");
    private static final Map<World, Map<Integer, Animation>> ANIMATIONS = new WeakHashMap<>();

    public LayerFrozenCoating(RenderLivingBase<?> renderer) {
        super(renderer);
    }

    @Override
    public boolean shouldRender(EntityLivingBase entity, float partialTicks) {
        return entity != null && entity.isEntityAlive() && !entity.isInvisible()
                && entity.isPotionActive(WizardryPotions.frost);
    }

    @Override
    public ResourceLocation getTexture(EntityLivingBase entity, float partialTicks) {
        return TEXTURE;
    }

    @Override
    public void doRenderLayer(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks,
                              float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        if (!shouldRender(entity, partialTicks)) return;
        PotionEffect effect = entity.getActivePotionEffect(WizardryPotions.frost);
        if (effect == null || effect.getDuration() <= 0) return;

        double now = entity.world.getTotalWorldTime() + partialTicks;
        long observedEnd = entity.world.getTotalWorldTime() + effect.getDuration();
        Map<Integer, Animation> byEntity = ANIMATIONS.computeIfAbsent(entity.world,
                ignored -> new HashMap<Integer, Animation>());
        byEntity.values().removeIf(state -> state.expiresAt < entity.world.getTotalWorldTime());
        int id = entity.getEntityId();
        Animation animation = byEntity.get(id);
        if (animation == null || observedEnd > animation.expiresAt + 2L) {
            animation = new Animation(now, observedEnd);
            byEntity.put(id, animation);
        } else {
            animation.expiresAt = observedEnd;
        }

        double progress = smooth01(Math.max(0.0D, now - animation.startedAt) / 12.0D);
        if (progress <= 0.001D) return;
        double fade = effect.getDuration() <= 20 ? effect.getDuration() / 20.0D : 1.0D;
        float alpha = (float) Math.max(0.0D, Math.min(0.88D, 0.84D * progress * fade));
        if (alpha <= 0.001F) return;

        GlStateManager.pushMatrix();
        try {
            // Living models are centered at their own pivot. Shrinking around the
            // entity midpoint makes the frost reveal grow outward over the animated
            // silhouette instead of expanding as a rectangular hitbox.
            GlStateManager.translate(0.0D, -entity.height * 0.5D * (1.0D - progress), 0.0D);
            GlStateManager.scale(progress, progress, progress);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                    GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
            super.doRenderLayer(entity, limbSwing, limbSwingAmount, partialTicks,
                    ageInTicks, netHeadYaw, headPitch, scale);
        } finally {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.disableBlend();
            GlStateManager.popMatrix();
        }
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }

    public static void clearDimension(int dimension) {
        ANIMATIONS.keySet().removeIf(world -> world == null || world.provider.getDimension() == dimension);
    }

    private static double smooth01(double value) {
        double clamped = Math.max(0.0D, Math.min(1.0D, value));
        return clamped * clamped * (3.0D - 2.0D * clamped);
    }

    private static final class Animation {
        final double startedAt;
        long expiresAt;

        Animation(double startedAt, long expiresAt) {
            this.startedAt = startedAt;
            this.expiresAt = expiresAt;
        }
    }
}
