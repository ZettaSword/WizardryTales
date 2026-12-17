package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.data.Tales;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Local, procedural 3D flame meshes. The base is fixed at y=0 while height grows above it. */
public final class ChantIgniteFlameRenderer {
    private static final ResourceLocation OUTER = texture("flame_outer");
    private static final ResourceLocation INNER = texture("flame_inner");
    private static final ResourceLocation CORE = texture("flame_core");
    private static final ResourceLocation EMBER = texture("ember");

    private static final float[][] SILHOUETTE = {
            {-1.00F, 0.00F}, {-0.89F, 0.12F}, {-0.72F, 0.19F}, {-0.83F, 0.35F},
            {-0.57F, 0.44F}, {-0.65F, 0.60F}, {-0.39F, 0.68F}, {-0.47F, 0.82F},
            {-0.18F, 0.88F}, {0.02F, 1.00F}, {0.20F, 0.87F}, {0.46F, 0.78F},
            {0.37F, 0.63F}, {0.72F, 0.52F}, {0.55F, 0.36F}, {0.89F, 0.25F},
            {0.73F, 0.13F}, {1.00F, 0.00F}
    };

    private ChantIgniteFlameRenderer() { }

    public static void render(boolean blockTarget, double entityWidth, double entityHeight, int potency,
                              double elapsedTicks, double lifetimeTicks, int quality, float alpha,
                              boolean expirationOnly) {
        int visualPotency = Math.max(1, Math.min(Tales.chanting.igniteFlameMaximumPotency, potency));
        double widthLimit = Math.max(0.25D, Math.min(2.0D, Tales.chanting.igniteFlameMaximumWidth));
        double heightLimit = Math.max(0.5D, Math.min(4.0D, Tales.chanting.igniteFlameMaximumHeight));
        double baseWidth = blockTarget ? 0.62D : Math.max(0.32D, Math.min(0.85D, entityWidth * 0.68D));
        double baseHeight = blockTarget ? 1.45D : Math.max(0.70D, Math.min(3.2D, entityHeight * 0.95D));
        double potencyScale = 1.0D + (visualPotency - 1) * 0.06D;
        double halfWidth = Math.min(widthLimit, baseWidth * potencyScale);
        double fullHeight = Math.min(heightLimit, baseHeight * (1.0D + (visualPotency - 1) * 0.04D));

        double phase = elapsedTicks * (Tales.chanting.chantVisualReducedFlashing ? 0.18D : 0.34D);
        double growth = expirationOnly ? 1.0D : growth(elapsedTicks);
        double fade = 1.0D;
        if (expirationOnly) {
            fade = smooth(1.0D - elapsedTicks / Math.max(1.0D, lifetimeTicks));
            growth = fade;
        } else {
            double remaining = lifetimeTicks - elapsedTicks;
            if (Tales.chanting.chantVisualExpirations && remaining < 5.0D) {
                double ending = smooth(Math.max(0.0D, remaining / 5.0D));
                growth *= ending;
                fade *= ending;
            }
        }
        if (growth <= 0.002D || alpha <= 0.0F) return;

        int planeCount = quality <= 0 ? 2 : visualPotency >= 8 && quality >= 3 ? 4 : 3;
        int emberCount = Tales.chanting.igniteFlameEmbers && quality >= 2
                ? Math.min(5, 1 + visualPotency / 2) : 0;
        float globalAlpha = (float) Math.max(0.0D, Math.min(0.9D, alpha * fade));
        double height = fullHeight * growth;

        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE,
                GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.disableCull();
        GlStateManager.depthMask(false);
        try {
            for (int plane = 0; plane < planeCount; plane++) {
                GlStateManager.pushMatrix();
                try {
                    GlStateManager.rotate(180.0F * plane / planeCount, 0.0F, 1.0F, 0.0F);
                    double wobble = Math.sin(phase + plane * 1.71D) * 0.055D;
                    drawLayer(OUTER, halfWidth, height, phase, wobble, 0.0D, globalAlpha * 0.86F,
                            1.0F, 0.20F, 0.055F);
                    drawLayer(OUTER, halfWidth * 0.78D, height * 0.91D, phase + 1.2D,
                            -wobble * 0.62D, 0.010D, globalAlpha * 0.75F, 1.0F, 0.34F, 0.08F);
                    drawLayer(INNER, halfWidth * 0.58D, height * 0.78D, phase + 2.4D,
                            wobble * 0.48D, 0.020D, globalAlpha * 0.83F, 1.0F, 0.72F, 0.13F);
                    drawLayer(CORE, halfWidth * 0.31D, height * 0.60D, phase + 3.1D,
                            -wobble * 0.25D, 0.030D, globalAlpha * 0.90F, 1.0F, 0.94F, 0.20F);
                } finally {
                    GlStateManager.popMatrix();
                }
            }
            for (int ember = 0; ember < emberCount; ember++) {
                double risePhase = positiveMod(elapsedTicks * (0.09D + ember * 0.013D) + ember * 0.37D, 1.0D);
                double ex = Math.sin(phase * 0.55D + ember * 2.31D) * halfWidth * 0.82D;
                double ez = Math.cos(phase * 0.47D + ember * 1.91D) * halfWidth * 0.82D;
                drawEmber(ex, height * (0.22D + risePhase * 0.70D), ez,
                        0.035D + visualPotency * 0.0025D, phase + ember, globalAlpha);
            }
        } finally {
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                    GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GlStateManager.enableCull();
            GlStateManager.disableTexture2D();
        }
    }

    private static double growth(double elapsed) {
        if (elapsed < 3.0D) return 0.10D + 0.07D * Math.max(0.0D, elapsed);
        if (elapsed < 6.0D) return 0.31D + (elapsed - 3.0D) * 0.17D;
        if (elapsed < 10.0D) return 0.82D + (elapsed - 6.0D) * 0.045D;
        return 1.0D;
    }

    private static double smooth(double value) {
        double t = Math.max(0.0D, Math.min(1.0D, value));
        return t * t * (3.0D - 2.0D * t);
    }

    private static void drawLayer(ResourceLocation texture, double halfWidth, double height, double phase,
                                  double wobble, double depth, float alpha,
                                  float red, float green, float blue) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        GlStateManager.color(red, green, blue, alpha);
        double flow = positiveMod(phase * 0.012D, 0.20D);
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        tex(0.5D, 0.58D + flow);
        GL11.glVertex3d(wobble * 0.22D, height * 0.48D, depth);
        for (int i = 0; i <= SILHOUETTE.length; i++) {
            float[] point = SILHOUETTE[i % SILHOUETTE.length];
            double y = point[1];
            double distortion = (y <= 0.001D ? 0.0D
                    : Math.sin(phase + i * 0.83D) * 0.045D * y + wobble * y);
            double x = point[0] * halfWidth + distortion * halfWidth;
            double py = y * height;
            tex((point[0] + 1.0D) * 0.5D, 0.78D * (1.0D - y) + flow);
            GL11.glVertex3d(x, py, depth);
        }
        GL11.glEnd();
    }

    private static void drawEmber(double x, double y, double z, double size, double phase, float alpha) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(EMBER);
        GlStateManager.color(1.0F, 0.88F, 0.35F, alpha * 0.9F);
        for (int axis = 0; axis < 2; axis++) {
            GlStateManager.pushMatrix();
            try {
                GlStateManager.translate(x, y, z);
                GlStateManager.rotate((float) (phase * 28.0D + axis * 90.0D), 0.0F, 1.0F, 0.0F);
                GL11.glBegin(GL11.GL_QUADS);
                tex(0, 0); GL11.glVertex3d(-size, 0, 0);
                tex(1, 0); GL11.glVertex3d(size, 0, 0);
                tex(1, 1); GL11.glVertex3d(size * 0.55D, size * 2.0D, 0);
                tex(0, 1); GL11.glVertex3d(-size * 0.55D, size * 2.0D, 0);
                GL11.glEnd();
            } finally {
                GlStateManager.popMatrix();
            }
        }
    }

    private static void tex(double u, double v) { GL11.glTexCoord2d(u, v); }
    private static double positiveMod(double value, double divisor) {
        double result = value % divisor;
        return result < 0.0D ? result + divisor : result;
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("wizardry_tales", "textures/chanting/ignite/" + name + ".png");
    }
}
