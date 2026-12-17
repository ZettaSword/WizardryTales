package astramusfate.wizardry_tales.renderers;

import astramusfate.wizardry_tales.WizardryTales;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.opengl.GL11;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Renders short-lived outlines around blocks found by the sense chant. */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID, value = Side.CLIENT)
public final class SenseMarkerRenderer {
    private static final Map<BlockPos, Marker> MARKERS = new HashMap<>();
    private static int dimension;

    private SenseMarkerRenderer() {
    }

    public static void addMarkers(List<BlockPos> positions, Set<BlockPos> redPositions,
                                  int markerDimension, int durationTicks) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.world;
        if (world == null || world.provider.getDimension() != markerDimension) return;

        dimension = markerDimension;
        MARKERS.clear();
        long until = world.getTotalWorldTime() + Math.max(1, durationTicks);
        for (BlockPos pos : positions) {
            BlockPos key = pos.toImmutable();
            MARKERS.put(key, new Marker(until, redPositions != null && redPositions.contains(key)));
        }
    }

    @SubscribeEvent
    public static void renderMarkers(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.world;
        Entity view = minecraft.getRenderViewEntity();
        if (world == null || view == null || MARKERS.isEmpty()
                || world.provider.getDimension() != dimension) return;

        long now = world.getTotalWorldTime();
        for (Iterator<Map.Entry<BlockPos, Marker>> iterator = MARKERS.entrySet().iterator(); iterator.hasNext();) {
            if (iterator.next().getValue().expiresAt <= now) iterator.remove();
        }
        if (MARKERS.isEmpty()) return;

        double viewerX = view.lastTickPosX + (view.posX - view.lastTickPosX) * event.getPartialTicks();
        double viewerY = view.lastTickPosY + (view.posY - view.lastTickPosY) * event.getPartialTicks();
        double viewerZ = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * event.getPartialTicks();

        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.glLineWidth(2.0F);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        for (Map.Entry<BlockPos, Marker> entry : MARKERS.entrySet()) {
            BlockPos pos = entry.getKey();
            double x1 = pos.getX() - viewerX;
            double y1 = pos.getY() - viewerY;
            double z1 = pos.getZ() - viewerZ;
            drawBox(buffer, x1, y1, z1, x1 + 1.0D, y1 + 1.0D, z1 + 1.0D,
                    entry.getValue().red);
        }
        tessellator.draw();

        GlStateManager.glLineWidth(1.0F);
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    private static void drawBox(BufferBuilder buffer, double x1, double y1, double z1,
                                double x2, double y2, double z2, boolean red) {
        line(buffer, x1, y1, z1, x2, y1, z1, red);
        line(buffer, x2, y1, z1, x2, y1, z2, red);
        line(buffer, x2, y1, z2, x1, y1, z2, red);
        line(buffer, x1, y1, z2, x1, y1, z1, red);
        line(buffer, x1, y2, z1, x2, y2, z1, red);
        line(buffer, x2, y2, z1, x2, y2, z2, red);
        line(buffer, x2, y2, z2, x1, y2, z2, red);
        line(buffer, x1, y2, z2, x1, y2, z1, red);
        line(buffer, x1, y1, z1, x1, y2, z1, red);
        line(buffer, x2, y1, z1, x2, y2, z1, red);
        line(buffer, x2, y1, z2, x2, y2, z2, red);
        line(buffer, x1, y1, z2, x1, y2, z2, red);
    }

    private static void line(BufferBuilder buffer, double x1, double y1, double z1,
                             double x2, double y2, double z2, boolean red) {
        float r = red ? 1.0F : 0.12F;
        float g = red ? 0.12F : 0.45F;
        float b = red ? 0.12F : 1.0F;
        buffer.pos(x1, y1, z1).color(r, g, b, 0.9F).endVertex();
        buffer.pos(x2, y2, z2).color(r, g, b, 0.9F).endVertex();
    }

    private static final class Marker {
        private final long expiresAt;
        private final boolean red;

        private Marker(long expiresAt, boolean red) {
            this.expiresAt = expiresAt;
            this.red = red;
        }
    }
}
