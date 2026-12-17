package astramusfate.wizardry_tales.renderers.layers;

import astramusfate.wizardry_tales.api.wizardry.Race;
import astramusfate.wizardry_tales.api.wizardry.RacialData;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import org.lwjgl.opengl.GL11;

/** Small geometry additions for supernatural player races, rendered without replacing player skins. */
public final class LayerRacialFeatures implements LayerRenderer<EntityLivingBase> {
    private final RenderLivingBase<?> renderer;

    public LayerRacialFeatures(RenderLivingBase<?> renderer) { this.renderer = renderer; }

    @Override
    public void doRenderLayer(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks,
                              float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        if (!(entity instanceof EntityPlayer) || entity.isInvisible() || !(renderer.getMainModel() instanceof ModelBiped)) return;
        EntityPlayer player = (EntityPlayer) entity;
        String race = Race.get(player);
        if (Race.human.equals(race) || Race.elf.equals(race) || Race.dwarf.equals(race) || Race.dryad.equals(race)) return;
        ModelBiped model = (ModelBiped) renderer.getMainModel();

        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.depthMask(false);
        // These models are deliberately thin, hand-built surfaces. Render both sides so
        // wings, fins and the back of the added shapes remain visible from every angle.
        GlStateManager.disableCull();

        if (RacialData.getInt(player, "PhaseTicks") > 0) {
            tintedModel(entity, model, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale,
                    0.25F, 0.12F, 0.42F, 0.34F);
        } else if (Race.slime.equals(race)) {
            tintedModel(entity, model, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale,
                    0.25F, 0.88F, 0.17F, 0.27F);
        } else if (Race.shadow.equals(race)) {
            tintedModel(entity, model, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale,
                    0.12F, 0.07F, 0.22F, 0.22F);
        } else if (Race.infernal.equals(race) && RacialData.getFlag(player, "LivingFlame")) {
            float pulse = 0.18F + (float) Math.sin(ageInTicks * 0.3F) * 0.04F;
            tintedModel(entity, model, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale,
                    1.0F, 0.22F, 0.015F, pulse);
        } else if (Race.changeling.equals(race)
                && (!RacialData.getString(player, "ChangelingAppearance").isEmpty()
                || RacialData.getFlag(player, "ChangelingPlayerForm"))) {
            float hue = (float) ((Math.sin(ageInTicks * 0.08F) + 1.0F) * 0.5F);
            tintedModel(entity, model, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale,
                    0.55F + hue * 0.35F, 0.22F, 0.85F - hue * 0.35F, 0.16F);
        }

        if (Race.dragonborn.equals(race)) {
            if (RacialData.getFlag(player, "WingsExtended")) {
                dragonWings(model, scale, ageInTicks, limbSwing, limbSwingAmount);
            }
            else dragonWingsFolded(model, scale, ageInTicks);
            dragonHorns(model, scale);
            dragonTail(model, scale, ageInTicks, limbSwing, limbSwingAmount);
            dragonScales(model, scale);
            if (RacialData.getFlag(player, "DragonBreath")) eyes(model, scale, 1.0F, 0.30F, 0.04F, 1.0F);
        } else if (Race.forest_fairy.equals(race)) {
            wings(model, scale, ageInTicks, 0.42F, 0.85F, 0.48F, 0.82F);
            tail(model, scale, 0.25F, 0.75F, 0.36F, ageInTicks);
            antennae(model, scale, 0.45F, 0.83F, 0.38F);
            leaves(model, scale, 0.35F, 0.90F, 0.47F);
        } else if (Race.angel.equals(race)) {
            wings(model, scale, ageInTicks, 0.94F, 0.84F, 0.55F, 0.96F);
            featherRows(model, scale, ageInTicks, 1.0F, 0.93F, 0.73F);
            halo(model, scale, 1.0F, 0.78F, 0.30F);
        } else if (Race.werewolf.equals(race) && RacialData.getFlag(player, "BeastForm")) {
            wolfEars(model, scale);
            tail(model, scale, 0.27F, 0.22F, 0.16F, ageInTicks);
            wolfMuzzle(model, scale);
            wolfEyes(model, scale);
            wolfFangs(model, scale);
            claws(model, scale, 0.20F, 0.15F, 0.12F);
            wolfRuff(model, scale);
            markings(model, scale, 0.20F, 0.18F, 0.12F);
        } else if (Race.vampire.equals(race)) {
            if (RacialData.getFlag(player, "VampireState")) cape(model, scale, 0.16F, 0.025F, 0.055F, 0.82F);
        } else if (Race.lich.equals(race)) {
            eyes(model, scale, 0.30F, 0.92F, 0.28F, 0.95F);
            horns(model, scale, 0.45F, 0.80F, 0.55F);
            ribCage(model, scale, 0.36F, 0.70F, 0.30F);
            cape(model, scale, 0.12F, 0.18F, 0.13F, 0.72F);
        } else if (Race.infernal.equals(race)) {
            horns(model, scale, 0.95F, 0.30F, 0.07F);
            animatedCracks(model, scale, ageInTicks, 1.0F, 0.24F, 0.015F);
            backSpines(model, scale, ageInTicks, 0.85F, 0.13F, 0.025F);
            if (RacialData.getFlag(player, "LivingFlame")) orbit(model, scale, ageInTicks, 0.95F, 0.25F, 0.02F, 2.9F, 0.65F);
        } else if (Race.tideborn.equals(race)) {
            fins(model, scale, 0.20F, 0.65F, 0.90F);
            gills(model, scale, 0.35F, 0.82F, 1.0F);
            markings(model, scale, 0.18F, 0.58F, 0.90F);
            tail(model, scale, 0.10F, 0.44F, 0.70F, ageInTicks);
        } else if (Race.stoneborn.equals(race)) {
            shoulderPlates(model, scale, 0.44F, 0.43F, 0.41F, 1.0F);
            stonePlates(model, scale, 0.46F, 0.45F, 0.42F);
            animatedCracks(model, scale, ageInTicks, 0.90F, 0.46F, 0.16F);
        } else if (Race.aetherborn.equals(race)) {
            markings(model, scale, 0.38F, 0.84F, 1.0F);
            halo(model, scale, 0.32F, 0.80F, 1.0F);
            orbit(model, scale, ageInTicks, 0.26F, 0.80F, 1.0F, 4.2F, 1.1F);
        } else if (Race.sylvan.equals(race)) {
            tail(model, scale, 0.20F, 0.55F, 0.20F, ageInTicks);
            antennae(model, scale, 0.30F, 0.55F, 0.20F);
            leaves(model, scale, 0.25F, 0.70F, 0.22F);
            vines(model, scale, 0.24F, 0.58F, 0.20F);
        } else if (Race.voidborn.equals(race)) {
            eyes(model, scale, 0.62F, 0.22F, 0.95F, 0.95F);
            halo(model, scale, 0.42F, 0.18F, 0.75F);
            cape(model, scale, 0.08F, 0.045F, 0.14F, 0.86F);
            orbit(model, scale, ageInTicks, 0.55F, 0.20F, 0.95F, 3.3F, 0.9F);
        } else if (Race.crystallian.equals(race)) {
            crystals(model, scale, 0.32F, 0.88F, 0.95F, ageInTicks);
            crystalCrown(model, scale, 0.40F, 0.92F, 1.0F, ageInTicks);
        } else if (Race.zephyr.equals(race)) {
            wings(model, scale, ageInTicks, 0.75F, 0.90F, 1.0F, 0.45F);
            orbit(model, scale, ageInTicks, 0.62F, 0.89F, 1.0F, 4.8F, 1.35F);
        } else if (Race.changeling.equals(race)) {
            markings(model, scale, 0.72F, 0.48F, 0.96F);
            faceMask(model, scale, ageInTicks, 0.68F, 0.42F, 0.92F);
        } else if (Race.frostborn.equals(race)) {
            horns(model, scale, 0.62F, 0.90F, 1.0F);
            crystals(model, scale, 0.57F, 0.88F, 1.0F, ageInTicks);
            animatedCracks(model, scale, ageInTicks, 0.44F, 0.84F, 1.0F);
        } else if (Race.shadow.equals(race)) {
            shadowEyes(model, scale);
            cape(model, scale, 0.08F, 0.045F, 0.13F, 0.70F);
            orbit(model, scale, ageInTicks, 0.30F, 0.12F, 0.52F, 3.6F, 0.7F);
        } else if (Race.slime.equals(race)) {
            slimeFace(model, scale, 0.10F, 0.28F, 0.04F);
            orbit(model, scale, ageInTicks, 0.45F, 0.96F, 0.20F, 3.0F, 0.55F);
        }

        if (RacialData.getFlag(player, "Rooted")) {
            roots(model, scale, 0.32F, 0.22F, 0.12F);
        }
        if (RacialData.getFlag(player, "FrostAura")) {
            orbit(model, scale, ageInTicks, 0.50F, 0.84F, 1.0F, 3.8F, 1.0F);
        }

        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.popMatrix();
    }

    private static void tintedModel(EntityLivingBase entity, ModelBiped model, float limbSwing, float limbSwingAmount,
                                    float ageInTicks, float netHeadYaw, float headPitch, float scale,
                                    float r, float g, float b, float a) {
        GlStateManager.pushMatrix();
        GlStateManager.scale(1.018F, 1.018F, 1.018F);
        GlStateManager.color(r, g, b, a);
        model.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.popMatrix();
    }

    private static void wings(ModelBiped model, float scale, float age, float r, float g, float b, float a) {
        GlStateManager.pushMatrix();
        model.bipedBody.postRender(scale);
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.translate(0.0F, 0.0F, 2.0F);
        float flap = (float) Math.sin(age * 0.45F) * 3.0F;
        for (int side : new int[]{-1, 1}) {
            GlStateManager.pushMatrix();
            GlStateManager.rotate(side * flap, 0.0F, 0.0F, 1.0F);
            polygon(r, g, b, a, new float[][]{
                    {side * 2.5F, 1.0F, 0.0F}, {side * 10.5F, 7.0F, 1.0F},
                    {side * 13.0F, -3.0F, 1.0F}, {side * 8.0F, -8.0F, 0.5F},
                    {side * 3.0F, -5.0F, 0.0F}});
            polygon(r * 0.82F, g * 0.82F, b * 0.82F, a, new float[][]{
                    {side * 5.0F, -2.0F, -0.2F}, {side * 12.0F, -5.0F, -0.2F},
                    {side * 10.0F, -10.0F, 0.2F}, {side * 5.0F, -7.0F, 0.2F}});
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
    }

    /** Broad, webbed bat wings; the warm rib color ties them to the Dragonborn's outfit. */
    private static void dragonWings(ModelBiped model, float scale, float age,
                                    float limbSwing, float limbSwingAmount) {
        GlStateManager.pushMatrix();
        model.bipedBody.postRender(scale);
        GlStateManager.scale(scale, scale, scale);
        // Lower the wing roots toward the middle of the back instead of the neck.
        GlStateManager.translate(0.0F, 1.5F, 2.12F);
        float flap = (float) Math.sin(age * 0.42F) * 8.0F
                + (float) Math.sin(limbSwing * 0.6662F) * limbSwingAmount * 7.0F;
        for (int side : new int[]{-1, 1}) {
            GlStateManager.pushMatrix();
            GlStateManager.rotate(side * flap, 0.0F, 0.0F, 1.0F);
            float[][] root = {{side * 1.4F, 0.0F, 0.0F}};
            float[][] shoulder = {{side * 4.0F, -2.4F, 0.25F}};
            float[][] outer = {{side * 8.0F, -5.0F, 0.55F}};
            float[][] tip = {{side * 11.5F, -1.2F, 0.8F}};
            float[][] lower = {{side * 9.5F, 5.2F, 0.7F}};
            float[][] innerLower = {{side * 5.5F, 4.2F, 0.35F}};

            polygon(0.22F, 0.055F, 0.035F, 0.78F, new float[][]{
                    root[0], shoulder[0], outer[0], innerLower[0]});
            polygon(0.27F, 0.075F, 0.04F, 0.82F, new float[][]{
                    shoulder[0], tip[0], lower[0], innerLower[0], outer[0]});
            polygon(0.19F, 0.045F, 0.035F, 0.76F, new float[][]{
                    root[0], innerLower[0], lower[0], new float[]{side * 3.2F, 3.0F, 0.15F}});

            GlStateManager.color(0.88F, 0.35F, 0.12F, 0.98F);
            GL11.glLineWidth(2.2F);
            GL11.glBegin(GL11.GL_LINES);
            GL11.glVertex3f(root[0][0], root[0][1], root[0][2]);
            GL11.glVertex3f(shoulder[0][0], shoulder[0][1], shoulder[0][2]);
            GL11.glVertex3f(shoulder[0][0], shoulder[0][1], shoulder[0][2]);
            GL11.glVertex3f(outer[0][0], outer[0][1], outer[0][2]);
            GL11.glVertex3f(shoulder[0][0], shoulder[0][1], shoulder[0][2]);
            GL11.glVertex3f(tip[0][0], tip[0][1], tip[0][2]);
            GL11.glVertex3f(shoulder[0][0], shoulder[0][1], shoulder[0][2]);
            GL11.glVertex3f(lower[0][0], lower[0][1], lower[0][2]);
            GL11.glVertex3f(root[0][0], root[0][1], root[0][2]);
            GL11.glVertex3f(innerLower[0][0], innerLower[0][1], innerLower[0][2]);
            GL11.glEnd();
            GL11.glLineWidth(1.0F);
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
    }

    /** Compact folded membranes remain visible and follow the torso when crouching or moving. */
    private static void dragonWingsFolded(ModelBiped model, float scale, float age) {
        GlStateManager.pushMatrix();
        model.bipedBody.postRender(scale);
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.translate(0.0F, 0.8F + (float) Math.sin(age * 0.08F) * 0.08F, 2.16F);
        for (int side : new int[]{-1, 1}) {
            polygon(0.19F, 0.045F, 0.035F, 0.92F, new float[][]{
                    {side * 0.8F, -1.0F, 0.0F}, {side * 3.8F, -2.0F, 0.22F},
                    {side * 4.2F, 3.6F, 0.25F}, {side * 1.1F, 2.3F, 0.0F}});
            GlStateManager.color(0.72F, 0.25F, 0.08F, 0.95F);
            GL11.glBegin(GL11.GL_LINE_STRIP);
            GL11.glVertex3f(side * 0.8F, -1.0F, 0.04F);
            GL11.glVertex3f(side * 2.7F, 0.6F, 0.30F);
            GL11.glVertex3f(side * 3.8F, 3.0F, 0.28F);
            GL11.glEnd();
        }
        GlStateManager.popMatrix();
    }

    private static void dragonHorns(ModelBiped model, float scale) {
        GlStateManager.pushMatrix();
        model.bipedHead.postRender(scale);
        GlStateManager.scale(scale, scale, scale);
        dragonHorn(-1);
        dragonHorn(1);
        GlStateManager.popMatrix();
    }

    /** A swept, tapered four-sided horn, rather than the old floating cuboid spikes. */
    private static void dragonHorn(int side) {
        float[][] base = hornRing(side * 2.55F, -6.65F, 0.75F, 0.72F, 0.55F);
        float[][] middle = hornRing(side * 3.05F, -8.05F, 1.15F, 0.43F, 0.34F);
        float[] tip = {side * 3.35F, -9.75F, 1.75F};
        GlStateManager.color(0.20F, 0.055F, 0.025F, 1.0F);
        GL11.glBegin(GL11.GL_QUADS);
        for (int i = 0; i < 4; i++) {
            int next = (i + 1) & 3;
            GL11.glVertex3f(base[i][0], base[i][1], base[i][2]);
            GL11.glVertex3f(base[next][0], base[next][1], base[next][2]);
            GL11.glVertex3f(middle[next][0], middle[next][1], middle[next][2]);
            GL11.glVertex3f(middle[i][0], middle[i][1], middle[i][2]);
        }
        GL11.glEnd();
        GlStateManager.color(0.52F, 0.17F, 0.045F, 1.0F);
        GL11.glBegin(GL11.GL_TRIANGLES);
        for (int i = 0; i < 4; i++) {
            int next = (i + 1) & 3;
            GL11.glVertex3f(middle[i][0], middle[i][1], middle[i][2]);
            GL11.glVertex3f(middle[next][0], middle[next][1], middle[next][2]);
            GL11.glVertex3f(tip[0], tip[1], tip[2]);
        }
        GL11.glEnd();
    }

    private static float[][] hornRing(float x, float y, float z, float halfWidth, float halfDepth) {
        return new float[][]{
                {x - halfWidth, y, z - halfDepth}, {x, y, z - halfDepth},
                {x + halfWidth, y, z}, {x, y, z + halfDepth}
        };
    }

    /** A long, segmented tail that projects behind the body instead of clipping into the robe. */
    private static void dragonTail(ModelBiped model, float scale, float age, float limbSwing, float limbSwingAmount) {
        GlStateManager.pushMatrix();
        model.bipedBody.postRender(scale);
        GlStateManager.scale(scale, scale, scale);
        // Sweep the tail down and slightly to one side. A tail pointing straight
        // backward is almost invisible from the rear camera view.
        // ModelBiped's body pivot is above the pelvis; move down to the actual tailbase.
        GlStateManager.translate(0.0F, 9.0F, 1.95F);
        float walkingSway = (float) Math.sin(limbSwing * 0.6662F) * limbSwingAmount * 14.0F;
        GlStateManager.rotate((float) Math.sin(age * 0.10F) * 7.0F + walkingSway, 0.0F, 1.0F, 0.0F);
        GlStateManager.color(0.27F, 0.075F, 0.035F, 1.0F);
        box(-0.9F, -0.55F, 0.0F, 0.9F, 0.55F, 1.55F);
        GlStateManager.translate(0.28F, 0.65F, 1.4F);
        GlStateManager.rotate(8.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-8.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.color(0.43F, 0.13F, 0.045F, 1.0F);
        box(-0.65F, -0.45F, 0.0F, 0.65F, 0.45F, 1.45F);
        GlStateManager.translate(0.42F, 0.7F, 1.3F);
        GlStateManager.rotate(12.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-10.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.color(0.67F, 0.24F, 0.065F, 1.0F);
        box(-0.42F, -0.32F, 0.0F, 0.42F, 0.32F, 1.18F);
        GlStateManager.translate(0.38F, 0.55F, 1.05F);
        GlStateManager.color(0.90F, 0.43F, 0.10F, 1.0F);
        polygon(0.90F, 0.43F, 0.10F, 1.0F, new float[][]{
                {-0.9F, 0.0F, 0.0F}, {0.0F, -0.75F, 0.0F}, {0.9F, 0.0F, 0.0F},
                {0.0F, 0.75F, 0.0F}});
        GlStateManager.popMatrix();
    }

    /** Small overlapping scale marks across the torso, sleeves and legs. */
    private static void dragonScales(ModelBiped model, float scale) {
        float[] torsoX = {-2.7F, -1.35F, 0.0F, 1.35F, 2.7F};
        // The body pivot uses positive Y down the torso; negative coordinates
        // extended these rows above the neck and over the head.
        scaleField(model.bipedBody, scale, -2.16F, 1.5F, 7, 1.35F, torsoX);
        scaleField(model.bipedBody, scale, 2.16F, 1.5F, 7, 1.35F, torsoX);

        float[] rightArmX = {-2.0F, -0.4F};
        float[] leftArmX = {0.4F, 2.0F};
        scaleField(model.bipedRightArm, scale, -2.13F, -0.5F, 7, 1.45F, rightArmX);
        scaleField(model.bipedLeftArm, scale, -2.13F, -0.5F, 7, 1.45F, leftArmX);
        scaleField(model.bipedRightArm, scale, 2.13F, -0.5F, 7, 1.45F, rightArmX);
        scaleField(model.bipedLeftArm, scale, 2.13F, -0.5F, 7, 1.45F, leftArmX);

        float[] legX = {-1.0F, 1.0F};
        scaleField(model.bipedRightLeg, scale, -2.12F, 1.0F, 8, 1.35F, legX);
        scaleField(model.bipedLeftLeg, scale, -2.12F, 1.0F, 8, 1.35F, legX);
        scaleField(model.bipedRightLeg, scale, 2.12F, 1.0F, 8, 1.35F, legX);
        scaleField(model.bipedLeftLeg, scale, 2.12F, 1.0F, 8, 1.35F, legX);
    }

    private static void scaleField(ModelRenderer part, float scale, float z, float firstY,
                                  int rows, float rowStep, float[] columns) {
        GlStateManager.pushMatrix();
        part.postRender(scale);
        GlStateManager.scale(scale, scale, scale);
        for (int row = 0; row < rows; row++) {
            float y = firstY + row * rowStep;
            for (int column = 0; column < columns.length; column++) {
                float x = columns[column] + ((row & 1) == 0 ? 0.0F : 0.42F);
                float half = 0.48F;
                polygon(0.25F, 0.065F, 0.025F, 0.90F, new float[][]{
                        {x - half, y, z}, {x, y - 0.72F, z},
                        {x + half, y, z}, {x, y + 0.48F, z}});
                polygon(0.74F, 0.28F, 0.055F, 0.82F, new float[][]{
                        {x - 0.18F, y - 0.02F, z - 0.006F}, {x, y - 0.43F, z - 0.006F},
                        {x + 0.18F, y - 0.02F, z - 0.006F}});
            }
        }
        GlStateManager.popMatrix();
    }

    private static void dragonShoulderScales(ModelBiped model, float scale) {
        GlStateManager.pushMatrix();
        model.bipedBody.postRender(scale);
        GlStateManager.scale(scale, scale, scale);
        for (int side : new int[]{-1, 1}) {
            polygon(0.28F, 0.085F, 0.035F, 0.98F, new float[][]{
                    {side * 2.5F, -3.4F, -2.08F}, {side * 5.7F, -3.5F, -1.75F},
                    {side * 5.0F, -1.0F, -2.08F}, {side * 2.7F, -1.4F, -2.14F}});
            polygon(0.78F, 0.29F, 0.075F, 0.96F, new float[][]{
                    {side * 2.9F, -3.0F, -2.16F}, {side * 4.9F, -3.0F, -2.10F},
                    {side * 4.3F, -2.15F, -2.18F}});
        }
        GlStateManager.popMatrix();
    }

    private static void tail(ModelBiped model, float scale, float r, float g, float b, float age) {
        GlStateManager.pushMatrix();
        model.bipedBody.postRender(scale);
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.translate(0.0F, 4.0F, 2.0F);
        GlStateManager.rotate((float) Math.sin(age * 0.12F) * 8.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-26.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.color(r, g, b, 0.95F);
        box(-1.1F, 0.0F, 0.0F, 1.1F, 7.0F, 1.7F);
        GlStateManager.translate(0.0F, 6.0F, 0.0F);
        GlStateManager.scale(0.68F, 0.75F, 0.8F);
        box(-1.0F, 0.0F, 0.0F, 1.0F, 5.0F, 1.5F);
        GlStateManager.popMatrix();
    }

    private static void ears(ModelBiped model, float scale, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedHead.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.translate(0.0F, -3.0F, 0.0F);
        GlStateManager.color(r, g, b, 1.0F);
        box(-5.5F, -5.0F, -0.4F, -3.8F, 0.0F, 1.2F);
        box(3.8F, -5.0F, -0.4F, 5.5F, 0.0F, 1.2F);
        GlStateManager.popMatrix();
    }

    private static void wolfEars(ModelBiped model, float scale) {
        GlStateManager.pushMatrix();
        model.bipedHead.postRender(scale);
        GlStateManager.scale(scale, scale, scale);
        for (int side : new int[]{-1, 1}) {
            float[][] outer = {
                    {side * 2.4F, -5.8F, 0.1F}, {side * 5.0F, -6.8F, 0.55F},
                    {side * 4.1F, -11.2F, 0.8F}, {side * 2.7F, -7.2F, 0.85F}
            };
            polygon(0.30F, 0.22F, 0.16F, 1.0F, outer);
            polygon(0.66F, 0.36F, 0.28F, 0.98F, new float[][]{
                    {side * 2.8F, -6.8F, -0.02F}, {side * 4.45F, -7.35F, 0.25F},
                    {side * 3.9F, -10.0F, 0.55F}
            });
        }
        GlStateManager.popMatrix();
    }

    private static void wolfMuzzle(ModelBiped model, float scale) {
        GlStateManager.pushMatrix();
        model.bipedHead.postRender(scale);
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(0.34F, 0.28F, 0.24F, 1.0F);
        box(-2.15F, -2.0F, -5.05F, 2.15F, -0.35F, -3.88F);
        GlStateManager.color(0.47F, 0.39F, 0.33F, 1.0F);
        box(-1.65F, -1.7F, -5.75F, 1.65F, -0.62F, -5.0F);
        GlStateManager.color(0.10F, 0.08F, 0.07F, 1.0F);
        box(-0.72F, -1.25F, -5.92F, 0.72F, -0.64F, -5.72F);
        GlStateManager.popMatrix();
    }

    private static void wolfEyes(ModelBiped model, float scale) {
        GlStateManager.pushMatrix();
        model.bipedHead.postRender(scale);
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(0.98F, 0.68F, 0.12F, 1.0F);
        // Keep the eye marks at eye height; the generic eye helper sits at the
        // bottom edge of the head, where it reads as a horizontal mouth stripe.
        box(-3.35F, -4.5F, -4.18F, -1.25F, -3.45F, -3.98F);
        box(1.25F, -4.5F, -4.18F, 3.35F, -3.45F, -3.98F);
        GlStateManager.popMatrix();
    }

    private static void wolfFangs(ModelBiped model, float scale) {
        GlStateManager.pushMatrix();
        model.bipedHead.postRender(scale);
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(0.96F, 0.96F, 0.88F, 1.0F);
        polygon(0.96F, 0.96F, 0.88F, 1.0F, new float[][]{
                {-1.85F, -1.1F, -4.18F}, {-1.35F, -1.1F, -4.18F}, {-1.60F, -0.35F, -4.24F}
        });
        polygon(0.96F, 0.96F, 0.88F, 1.0F, new float[][]{
                {1.35F, -1.1F, -4.18F}, {1.85F, -1.1F, -4.18F}, {1.60F, -0.35F, -4.24F}
        });
        GlStateManager.popMatrix();
    }

    private static void wolfRuff(ModelBiped model, float scale) {
        GlStateManager.pushMatrix();
        model.bipedBody.postRender(scale);
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(0.25F, 0.20F, 0.17F, 0.96F);
        polygon(0.25F, 0.20F, 0.17F, 0.96F, new float[][]{
                {-4.0F, -3.2F, -2.12F}, {-2.6F, -1.0F, -2.18F}, {-1.0F, -2.7F, -2.2F},
                {0.0F, -0.8F, -2.2F}, {1.0F, -2.7F, -2.2F}, {2.6F, -1.0F, -2.18F},
                {4.0F, -3.2F, -2.12F}, {2.0F, 0.3F, -2.14F}, {0.0F, 1.0F, -2.15F},
                {-2.0F, 0.3F, -2.14F}
        });
        GlStateManager.color(0.42F, 0.32F, 0.25F, 0.98F);
        for (int side : new int[]{-1, 1}) {
            polygon(0.42F, 0.32F, 0.25F, 0.98F, new float[][]{
                    {side * 2.8F, -1.1F, -2.20F}, {side * 4.1F, -2.7F, -2.12F},
                    {side * 3.4F, 0.5F, -2.18F}
            });
        }
        GlStateManager.popMatrix();
    }

    private static void horns(ModelBiped model, float scale, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedHead.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(r, g, b, 1.0F);
        box(-5.0F, -9.0F, -0.5F, -3.4F, -4.0F, 1.2F);
        box(3.4F, -9.0F, -0.5F, 5.0F, -4.0F, 1.2F);
        GlStateManager.popMatrix();
    }

    private static void eyes(ModelBiped model, float scale, float r, float g, float b, float a) {
        GlStateManager.pushMatrix(); model.bipedHead.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(r, g, b, a);
        box(-3.5F, -1.2F, -4.15F, -1.0F, 0.0F, -3.85F);
        box(1.0F, -1.2F, -4.15F, 3.5F, 0.0F, -3.85F);
        GlStateManager.popMatrix();
    }

    private static void shadowEyes(ModelBiped model, float scale) {
        GlStateManager.pushMatrix(); model.bipedHead.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(0.56F, 0.28F, 0.86F, 0.95F);
        box(-3.4F, -4.8F, -4.16F, -1.0F, -3.7F, -3.88F);
        box(1.0F, -4.8F, -4.16F, 3.4F, -3.7F, -3.88F);
        GlStateManager.popMatrix();
    }

    private static void halo(ModelBiped model, float scale, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedHead.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.translate(0.0F, -9.5F, 0.0F);
        GlStateManager.color(r, g, b, 0.95F);
        GL11.glLineWidth(2.0F);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < 32; i++) {
            double angle = Math.PI * 2.0D * i / 32.0D;
            GL11.glVertex3d(Math.cos(angle) * 4.2D, 0.0D, Math.sin(angle) * 2.2D);
        }
        GL11.glEnd();
        GlStateManager.popMatrix();
    }

    private static void fins(ModelBiped model, float scale, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedHead.postRender(scale); GlStateManager.scale(scale, scale, scale);
        polygon(r, g, b, 0.8F, new float[][]{{-4, 0, 0}, {-7, -3, 1}, {-5, 3, 2}});
        polygon(r, g, b, 0.8F, new float[][]{{4, 0, 0}, {7, -3, 1}, {5, 3, 2}});
        GlStateManager.popMatrix();
    }

    private static void backSpines(ModelBiped model, float scale, float age, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedBody.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.translate(0.0F, 0.0F, 2.05F);
        GlStateManager.color(r, g, b, 0.95F);
        float sway = (float) Math.sin(age * 0.12F) * 0.25F;
        for (int i = 0; i < 4; i++) {
            float y = -3.0F + i * 2.5F;
            float height = 2.8F - i * 0.35F;
            polygon(r, g, b, 0.95F, new float[][]{
                    {-0.8F, y + 1.0F, 0.0F}, {0.8F, y + 1.0F, 0.0F}, {sway, y - height, 1.2F}});
        }
        GlStateManager.popMatrix();
    }

    private static void shoulderPlates(ModelBiped model, float scale, float r, float g, float b, float a) {
        GlStateManager.pushMatrix(); model.bipedBody.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(r, g, b, a);
        box(-6.2F, -3.8F, -1.6F, -3.2F, -1.2F, 2.1F);
        box(3.2F, -3.8F, -1.6F, 6.2F, -1.2F, 2.1F);
        GlStateManager.popMatrix();
    }

    private static void antennae(ModelBiped model, float scale, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedHead.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.translate(0.0F, -7.2F, 0.0F);
        GlStateManager.color(r, g, b, 1.0F);
        GL11.glLineWidth(2.0F);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex3f(-2.2F, 0.0F, 0.0F); GL11.glVertex3f(-3.8F, -4.2F, -0.2F);
        GL11.glVertex3f(2.2F, 0.0F, 0.0F); GL11.glVertex3f(3.8F, -4.2F, -0.2F);
        GL11.glEnd();
        polygon(r, g, b, 0.95F, new float[][]{{-4.5F, -4.4F, -0.2F}, {-3.1F, -4.0F, -0.2F}, {-3.8F, -5.2F, -0.2F}});
        polygon(r, g, b, 0.95F, new float[][]{{4.5F, -4.4F, -0.2F}, {3.1F, -4.0F, -0.2F}, {3.8F, -5.2F, -0.2F}});
        GL11.glLineWidth(1.0F);
        GlStateManager.popMatrix();
    }

    private static void featherRows(ModelBiped model, float scale, float age, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedBody.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.translate(0.0F, 0.0F, 2.02F);
        GlStateManager.color(r, g, b, 0.95F);
        for (int side : new int[]{-1, 1}) {
            for (int i = 0; i < 3; i++) {
                float x = side * (6.0F + i * 1.7F);
                float y = -1.0F - i * 2.1F;
                polygon(r, g, b, 0.92F, new float[][]{
                        {side * 2.5F, 1.2F, 0.2F}, {x, y + 2.0F, 0.55F},
                        {side * (8.0F + i * 1.3F), y - 2.4F, 0.3F}});
            }
        }
        GlStateManager.popMatrix();
    }

    private static void fangs(ModelBiped model, float scale, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedHead.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(r, g, b, 1.0F);
        polygon(r, g, b, 1.0F, new float[][]{{-2.0F, -0.8F, -4.13F}, {-1.25F, -0.8F, -4.13F}, {-1.63F, 0.35F, -4.22F}});
        polygon(r, g, b, 1.0F, new float[][]{{1.25F, -0.8F, -4.13F}, {2.0F, -0.8F, -4.13F}, {1.63F, 0.35F, -4.22F}});
        GlStateManager.popMatrix();
    }

    private static void claws(ModelBiped model, float scale, float r, float g, float b) {
        for (ModelRenderer arm : new ModelRenderer[]{model.bipedRightArm, model.bipedLeftArm}) {
            GlStateManager.pushMatrix(); arm.postRender(scale); GlStateManager.scale(scale, scale, scale);
            GlStateManager.translate(0.0F, 9.0F, -0.2F);
            GlStateManager.color(r, g, b, 1.0F);
            for (int i = -1; i <= 1; i++) {
                float x = i * 1.5F;
                polygon(r, g, b, 1.0F, new float[][]{{x - 0.45F, 0.0F, -0.4F},
                        {x + 0.45F, 0.0F, -0.4F}, {x, 2.4F, -0.7F}});
            }
            GlStateManager.popMatrix();
        }
    }

    private static void cape(ModelBiped model, float scale, float r, float g, float b, float a) {
        GlStateManager.pushMatrix(); model.bipedBody.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(r, g, b, a);
        polygon(r, g, b, a, new float[][]{{-4.0F, -3.5F, 2.15F}, {4.0F, -3.5F, 2.15F},
                {5.2F, 8.4F, 2.65F}, {0.0F, 10.0F, 2.8F}, {-5.2F, 8.4F, 2.65F}});
        polygon(r * 1.5F, g * 1.5F, b * 1.5F, a, new float[][]{{-3.4F, -2.8F, 2.1F},
                {0.0F, 5.0F, 2.75F}, {3.4F, -2.8F, 2.1F}});
        GlStateManager.popMatrix();
    }

    private static void ribCage(ModelBiped model, float scale, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedBody.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(r, g, b, 0.92F);
        GL11.glLineWidth(2.0F);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex3f(0.0F, -2.0F, -2.18F); GL11.glVertex3f(0.0F, 5.0F, -2.18F);
        for (int y = -1; y <= 4; y += 2) {
            GL11.glVertex3f(-3.0F, y, -2.18F); GL11.glVertex3f(-1.2F, y - 0.8F, -2.2F);
            GL11.glVertex3f(-1.2F, y - 0.8F, -2.2F); GL11.glVertex3f(0.0F, y - 1.0F, -2.2F);
            GL11.glVertex3f(0.0F, y - 1.0F, -2.2F); GL11.glVertex3f(1.2F, y - 0.8F, -2.2F);
            GL11.glVertex3f(1.2F, y - 0.8F, -2.2F); GL11.glVertex3f(3.0F, y, -2.18F);
        }
        GL11.glEnd(); GL11.glLineWidth(1.0F);
        GlStateManager.popMatrix();
    }

    private static void animatedCracks(ModelBiped model, float scale, float age, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedBody.postRender(scale); GlStateManager.scale(scale, scale, scale);
        float pulse = 0.72F + (float) Math.sin(age * 0.18F) * 0.22F;
        GlStateManager.color(r, g, b, pulse);
        GL11.glLineWidth(1.8F);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex3f(-2.0F, -1.0F, -2.17F); GL11.glVertex3f(-0.8F, 0.0F, -2.17F);
        GL11.glVertex3f(-0.8F, 0.0F, -2.17F); GL11.glVertex3f(-1.5F, 1.5F, -2.17F);
        GL11.glVertex3f(1.8F, -2.0F, -2.17F); GL11.glVertex3f(0.7F, -0.6F, -2.17F);
        GL11.glVertex3f(0.7F, -0.6F, -2.17F); GL11.glVertex3f(2.4F, 0.8F, -2.17F);
        GL11.glVertex3f(-2.8F, 3.0F, -2.17F); GL11.glVertex3f(-1.6F, 4.3F, -2.17F);
        GL11.glVertex3f(2.6F, 2.0F, -2.17F); GL11.glVertex3f(1.6F, 3.4F, -2.17F);
        GL11.glEnd(); GL11.glLineWidth(1.0F);
        GlStateManager.popMatrix();
    }

    private static void gills(ModelBiped model, float scale, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedHead.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(r, g, b, 0.95F);
        GL11.glLineWidth(1.6F);
        GL11.glBegin(GL11.GL_LINES);
        for (int i = 0; i < 3; i++) {
            float y = -1.0F + i * 1.4F;
            GL11.glVertex3f(-4.1F, y, -1.0F); GL11.glVertex3f(-5.0F, y + 0.8F, -1.3F);
            GL11.glVertex3f(4.1F, y, -1.0F); GL11.glVertex3f(5.0F, y + 0.8F, -1.3F);
        }
        GL11.glEnd(); GL11.glLineWidth(1.0F);
        GlStateManager.popMatrix();
    }

    private static void stonePlates(ModelBiped model, float scale, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedBody.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(r, g, b, 1.0F);
        box(-3.4F, -1.0F, -2.5F, -0.4F, 1.4F, -2.1F);
        box(0.4F, -1.0F, -2.5F, 3.4F, 1.4F, -2.1F);
        box(-2.0F, 4.2F, -2.3F, 2.0F, 6.2F, -1.9F);
        GlStateManager.popMatrix();
        GlStateManager.pushMatrix(); model.bipedHead.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(r * 1.08F, g * 1.08F, b * 1.08F, 1.0F);
        box(-4.5F, -8.4F, -1.4F, -1.2F, -7.4F, 1.4F);
        box(1.2F, -8.4F, -1.4F, 4.5F, -7.4F, 1.4F);
        GlStateManager.popMatrix();
    }

    private static void vines(ModelBiped model, float scale, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedBody.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(r, g, b, 0.95F); GL11.glLineWidth(2.0F);
        GL11.glBegin(GL11.GL_LINE_STRIP);
        GL11.glVertex3f(-3.0F, -3.0F, -2.18F); GL11.glVertex3f(-1.8F, -1.0F, -2.2F);
        GL11.glVertex3f(-2.2F, 1.0F, -2.2F); GL11.glVertex3f(0.0F, 3.5F, -2.2F);
        GL11.glVertex3f(1.3F, 5.2F, -2.15F);
        GL11.glEnd();
        GL11.glBegin(GL11.GL_LINE_STRIP);
        GL11.glVertex3f(3.0F, -2.5F, -2.18F); GL11.glVertex3f(2.0F, -0.5F, -2.2F);
        GL11.glVertex3f(2.6F, 1.5F, -2.2F); GL11.glVertex3f(0.8F, 3.0F, -2.2F);
        GL11.glEnd(); GL11.glLineWidth(1.0F);
        GlStateManager.popMatrix();
    }

    private static void leaves(ModelBiped model, float scale, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedBody.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.translate(0.0F, -2.8F, 0.0F);
        GlStateManager.color(r, g, b, 0.96F);
        for (int side : new int[]{-1, 1}) {
            polygon(r, g, b, 0.96F, new float[][]{{side * 2.5F, 0.0F, 0.0F},
                    {side * 6.8F, -1.2F, 0.6F}, {side * 4.0F, -3.3F, 0.0F}, {side * 2.0F, -1.8F, -0.3F}});
            polygon(r * 0.8F, g * 0.9F, b * 0.8F, 0.95F, new float[][]{{side * 2.1F, 1.0F, 0.1F},
                    {side * 5.4F, 2.0F, 0.4F}, {side * 3.0F, 3.3F, -0.2F}});
        }
        polygon(r, g, b, 0.92F, new float[][]{{0.0F, -3.0F, 0.0F}, {-1.6F, -5.5F, -0.2F},
                {0.0F, -4.8F, 0.2F}, {1.6F, -5.5F, -0.2F}});
        GlStateManager.popMatrix();
    }

    private static void orbit(ModelBiped model, float scale, float age, float r, float g, float b,
                              float radius, float verticalScale) {
        GlStateManager.pushMatrix(); model.bipedBody.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.translate(0.0F, 0.0F, 0.0F);
        GlStateManager.rotate(age * 2.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(28.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.color(r, g, b, 0.92F); GL11.glLineWidth(1.6F);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < 48; i++) {
            double angle = Math.PI * 2.0D * i / 48.0D;
            GL11.glVertex3d(Math.cos(angle) * radius, Math.sin(angle) * radius * verticalScale, 0.0D);
        }
        GL11.glEnd();
        GlStateManager.rotate(72.0F, 1.0F, 0.0F, 0.0F);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < 48; i++) {
            double angle = Math.PI * 2.0D * i / 48.0D;
            GL11.glVertex3d(Math.cos(angle) * radius, Math.sin(angle) * radius * verticalScale, 0.0D);
        }
        GL11.glEnd(); GL11.glLineWidth(1.0F);
        GlStateManager.popMatrix();
    }

    private static void crystalCrown(ModelBiped model, float scale, float r, float g, float b, float age) {
        GlStateManager.pushMatrix(); model.bipedHead.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.translate(0.0F, -7.2F, 0.0F);
        float lift = (float) Math.sin(age * 0.08F) * 0.25F;
        crystal(0.0F, -2.0F + lift, 0.0F, 1.5F, 3.8F, 1.2F, r, g, b, 0.98F);
        crystal(-3.4F, -1.1F, 0.0F, 1.0F, 2.4F, 1.0F, r * 0.8F, g, b, 0.9F);
        crystal(3.4F, -1.1F, 0.0F, 1.0F, 2.4F, 1.0F, r * 0.8F, g, b, 0.9F);
        GlStateManager.popMatrix();
    }

    private static void crystal(float x, float y, float z, float width, float height, float depth,
                                float r, float g, float b, float a) {
        GlStateManager.color(r, g, b, a);
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        GL11.glVertex3f(x, y - height, z);
        GL11.glVertex3f(x - width, y, z - depth); GL11.glVertex3f(x + width, y, z - depth);
        GL11.glVertex3f(x + width, y, z + depth); GL11.glVertex3f(x - width, y, z + depth);
        GL11.glVertex3f(x - width, y, z - depth);
        GL11.glEnd();
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        GL11.glVertex3f(x, y + height, z);
        GL11.glVertex3f(x - width, y, z - depth); GL11.glVertex3f(x - width, y, z + depth);
        GL11.glVertex3f(x + width, y, z + depth); GL11.glVertex3f(x + width, y, z - depth);
        GL11.glVertex3f(x - width, y, z - depth);
        GL11.glEnd();
    }

    private static void faceMask(ModelBiped model, float scale, float age, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedHead.postRender(scale); GlStateManager.scale(scale, scale, scale);
        float pulse = 0.42F + (float) Math.sin(age * 0.12F) * 0.08F;
        GlStateManager.color(r, g, b, pulse);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex3f(-3.5F, -6.0F, -4.04F); GL11.glVertex3f(3.5F, -6.0F, -4.04F);
        GL11.glVertex3f(3.5F, -0.2F, -4.04F); GL11.glVertex3f(-3.5F, -0.2F, -4.04F);
        GL11.glEnd();
        GlStateManager.color(0.95F, 0.86F, 1.0F, 0.95F);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        GL11.glVertex3f(-3.5F, -6.0F, -4.08F); GL11.glVertex3f(3.5F, -6.0F, -4.08F);
        GL11.glVertex3f(3.5F, -0.2F, -4.08F); GL11.glVertex3f(-3.5F, -0.2F, -4.08F);
        GL11.glEnd();
        GlStateManager.popMatrix();
    }

    private static void slimeFace(ModelBiped model, float scale, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedHead.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(r, g, b, 0.95F);
        box(-3.0F, -2.0F, -4.13F, -1.5F, -0.5F, -3.95F);
        box(1.5F, -2.0F, -4.13F, 3.0F, -0.5F, -3.95F);
        GlStateManager.color(0.06F, 0.16F, 0.03F, 1.0F);
        box(-2.3F, -1.8F, -4.20F, -1.8F, -0.7F, -4.12F);
        box(1.8F, -1.8F, -4.20F, 2.3F, -0.7F, -4.12F);
        GlStateManager.popMatrix();
    }

    private static void roots(ModelBiped model, float scale, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedBody.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(r, g, b, 0.95F);
        for (int side : new int[]{-1, 1}) {
            polygon(r, g, b, 0.95F, new float[][]{{side * 1.0F, 5.0F, 1.6F},
                    {side * 3.5F, 8.0F, 2.2F}, {side * 2.0F, 11.0F, 2.0F}});
            polygon(r * 0.78F, g * 0.78F, b * 0.78F, 0.9F, new float[][]{{side * 1.0F, 5.0F, 1.6F},
                    {side * 2.0F, 11.0F, 2.0F}, {side * 0.2F, 9.0F, 2.5F}});
        }
        GlStateManager.popMatrix();
    }

    private static void crystals(ModelBiped model, float scale, float r, float g, float b, float age) {
        GlStateManager.pushMatrix(); model.bipedBody.postRender(scale); GlStateManager.scale(scale, scale, scale);
        float pulse = 0.92F + (float) Math.sin(age * 0.15F) * 0.07F;
        crystal(-4.0F, -1.0F, 2.5F, 1.25F, 3.0F * pulse, 1.0F, r, g, b, 0.95F);
        crystal(4.0F, -1.0F, 2.5F, 1.25F, 3.0F * pulse, 1.0F, r, g, b, 0.95F);
        GlStateManager.popMatrix();
    }

    private static void markings(ModelBiped model, float scale, float r, float g, float b) {
        GlStateManager.pushMatrix(); model.bipedBody.postRender(scale); GlStateManager.scale(scale, scale, scale);
        GlStateManager.color(r, g, b, 0.8F);
        box(-2.0F, -1.0F, -2.15F, 2.0F, 0.0F, -2.0F);
        box(-3.0F, 2.0F, -2.15F, -2.0F, 4.0F, -2.0F);
        box(2.0F, 2.0F, -2.15F, 3.0F, 4.0F, -2.0F);
        GlStateManager.popMatrix();
    }

    private static void polygon(float r, float g, float b, float a, float[][] points) {
        GlStateManager.color(r, g, b, a);
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        for (float[] point : points) GL11.glVertex3f(point[0], point[1], point[2]);
        GL11.glEnd();
    }

    private static void box(float x1, float y1, float z1, float x2, float y2, float z2) {
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex3f(x1,y1,z1); GL11.glVertex3f(x2,y1,z1); GL11.glVertex3f(x2,y2,z1); GL11.glVertex3f(x1,y2,z1);
        GL11.glVertex3f(x2,y1,z2); GL11.glVertex3f(x1,y1,z2); GL11.glVertex3f(x1,y2,z2); GL11.glVertex3f(x2,y2,z2);
        GL11.glVertex3f(x1,y1,z2); GL11.glVertex3f(x1,y1,z1); GL11.glVertex3f(x1,y2,z1); GL11.glVertex3f(x1,y2,z2);
        GL11.glVertex3f(x2,y1,z1); GL11.glVertex3f(x2,y1,z2); GL11.glVertex3f(x2,y2,z2); GL11.glVertex3f(x2,y2,z1);
        GL11.glVertex3f(x1,y2,z1); GL11.glVertex3f(x2,y2,z1); GL11.glVertex3f(x2,y2,z2); GL11.glVertex3f(x1,y2,z2);
        GL11.glVertex3f(x1,y1,z2); GL11.glVertex3f(x2,y1,z2); GL11.glVertex3f(x2,y1,z1); GL11.glVertex3f(x1,y1,z1);
        GL11.glEnd();
    }

    @Override public boolean shouldCombineTextures() { return false; }
}
