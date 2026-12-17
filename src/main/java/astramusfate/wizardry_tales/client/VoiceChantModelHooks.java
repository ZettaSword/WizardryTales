package astramusfate.wizardry_tales.client;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.math.MathHelper;

/** Invoked at the end of ModelBiped rotation setup by a narrowly-scoped client coremod hook. */
public final class VoiceChantModelHooks {
    private VoiceChantModelHooks() { }

    public static void applyPose(Object rawModel, Object rawEntity) {
        if (!(rawModel instanceof ModelBiped) || !(rawEntity instanceof Entity)) return;
        ModelBiped model = (ModelBiped) rawModel;
        Entity entity = (Entity) rawEntity;
        if (!(model instanceof ModelPlayer) || !(entity instanceof EntityPlayer)
                || entity.isInvisible()) return;
        VoiceChantSettings.load();
        EntityPlayer player = (EntityPlayer) entity;
        Minecraft mc = Minecraft.getMinecraft();
        boolean firstPersonLocal = player == mc.player && mc.gameSettings.thirdPersonView == 0;
        if (firstPersonLocal ? !VoiceChantSettings.handAnimation : !VoiceChantSettings.thirdPersonAnimation) return;
        float progress = VoiceChantVisualManager.armProgress(player, Minecraft.getMinecraft().getRenderPartialTicks());
        if (progress <= 0.0F) return;

        boolean right = player.getPrimaryHand() == EnumHandSide.RIGHT;
        ModelRenderer arm = right ? model.bipedRightArm : model.bipedLeftArm;
        ModelRenderer sleeve = right ? ((ModelPlayer) model).bipedRightArmwear
                : ((ModelPlayer) model).bipedLeftArmwear;
        float side = right ? 1.0F : -1.0F;
        float breath = MathHelper.sin(player.ticksExisted * 0.13F) * 0.018F;
        VoiceChantVisualManager.VisualState visual = VoiceChantVisualManager.stateFor(player);
        float release = visual != null && visual.getPulseTicks() > 0 ? 1.0F : 0.0F;
        float yawDelta = MathHelper.wrapDegrees(player.rotationYawHead - player.renderYawOffset);
        float targetX;
        float targetY;
        float targetZ;
        if (firstPersonLocal) {
            // Let ItemRenderer keep its vanilla arm proportions and placement. A small
            // joint rotation adds a forward casting gesture without replacing the model.
            targetX = -0.58F + player.rotationPitch * (float) Math.PI / 180.0F * 0.24F
                    + breath * 0.25F - release * 0.035F;
            targetY = 0.0F;
            targetZ = side * 0.04F;
        } else {
            targetX = -1.20F + player.rotationPitch * (float) Math.PI / 180.0F * 0.72F
                    + breath - release * 0.08F;
            targetY = MathHelper.clamp(yawDelta * (float) Math.PI / 180.0F * 0.55F, -0.75F, 0.75F);
            targetZ = -side * 0.10F;
        }
        arm.rotateAngleX = lerp(arm.rotateAngleX, targetX, progress);
        arm.rotateAngleY = lerp(arm.rotateAngleY, targetY, progress);
        arm.rotateAngleZ = lerp(arm.rotateAngleZ, targetZ, progress);
        sleeve.rotateAngleX = arm.rotateAngleX;
        sleeve.rotateAngleY = arm.rotateAngleY;
        sleeve.rotateAngleZ = arm.rotateAngleZ;
    }

    private static float lerp(float from, float to, float amount) {
        return from + (to - from) * Math.max(0.0F, Math.min(1.0F, amount));
    }
}
