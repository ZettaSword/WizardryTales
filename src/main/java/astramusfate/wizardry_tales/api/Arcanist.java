package astramusfate.wizardry_tales.api;

import astramusfate.wizardry_tales.WizardryTales;
import electroblob.wizardry.util.RayTracer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.util.function.Predicate;

/**
 * Arcanist - Class to help with different rendering, such as shapes render, circles render, and etc.
 * <br><br/> scale() - multiplies current scale on given scale; So if: scale(0.5); scale(1.5); Then it will will scale [0.5*1.5];
 * <br><br/> GlStateManager.translate(given) - pluses to current xyz given xyz; [x+given.x, y+given.y, z+given.z];
 *
 **/
public class Arcanist {

    /**
     * Helper method which performs a ray trace for blocks and entities from an entity's eye position in the direction
     * they are looking, over a specified range, using {@link RayTracer#rayTrace(World, Vec3d, Vec3d, float, boolean, boolean, boolean, Class, Predicate)}. Aim assist is zero, the entity type is simply {@code Entity} (all entities), and the
     * filter removes the given entity and any dying entities and allows all others.
     *
     * @param world      The world in which to perform the ray trace.
     * @param entity     The entity from which to perform the ray trace. The ray trace will start from this entity's eye
     *                   position and proceed in the direction the entity is looking. This entity will be ignored when ray tracing.
     * @param range      The distance over which the ray trace will be performed.
     * @param hitLiquids True to return hits on the surfaces of liquids, false to ignore liquid blocks as if they were
     *                   not there. {@code ignoreUncollidables} must be set to false for this setting to have an effect.
     * @return A {@link RayTraceResult} representing the object that was hit, which may be an entity, a block or
     * nothing. Returns {@code null} only if the origin and endpoint are within the same block and no entity was hit.
     */
    @Nullable
    public static RayTraceResult rayTraceEntity(World world, Entity entity, double range, boolean hitLiquids, Predicate<Entity> removeIf) {
        // This method does not apply an offset like ray spells do, since it is not desirable in most other use cases.
        Vec3d origin = entity.getPositionEyes(1);
        Vec3d endpoint = origin.add(entity.getLookVec().scale(range));
        return RayTracer.rayTrace(world, origin, endpoint, 0, hitLiquids, false, false, Entity.class, e -> e == entity || (e instanceof EntityLivingBase && ((EntityLivingBase) e).deathTime > 0) || removeIf.test(e));
    }

    public static void startCircleSettings() {
        GlStateManager.enableBlend();
        GlStateManager.disableLighting();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        //GlStateManager.depthMask(false);
        GlStateManager.disableCull();
    }

    public static void endCircleSettings() {
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        // GlStateManager.depthMask(true);
        GlStateManager.enableCull();
    }

    public static void alpha(float alpha) {
        GlStateManager.color(1f, 1, 1f, alpha);
    }

    public static void drawCircle(Tessellator tessellator, BufferBuilder buffer) {
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);

        buffer.pos(-0.5, 0.5, 0.01).tex(0, 0).endVertex();
        buffer.pos(0.5, 0.5, 0.01).tex(1, 0).endVertex();
        buffer.pos(0.5, -0.5, 0.01).tex(1, 1).endVertex();
        buffer.pos(-0.5, -0.5, 0.01).tex(0, 1).endVertex();

        tessellator.draw();

        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);

        buffer.pos(-0.5, 0.5, 0.01).tex(0, 0).endVertex();
        buffer.pos(-0.5, -0.5, 0.01).tex(0, 1).endVertex();
        buffer.pos(0.5, -0.5, 0.01).tex(1, 1).endVertex();
        buffer.pos(0.5, 0.5, 0.01).tex(1, 0).endVertex();

        tessellator.draw();
    }

    public static void drawCircleCurved(Tessellator tessellator, BufferBuilder buffer) {
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);

        buffer.pos(-0.5, 0.5, 0.01).tex(0, 0).endVertex();
        buffer.pos(0.5, 0.5, 0.01).tex(1, 0).endVertex();
        buffer.pos(0.5, -0.5, 0.01).tex(1, 1).endVertex();
        buffer.pos(-0.5, -0.5, 0.01).tex(0, 1).endVertex();

        tessellator.draw();

        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);

        buffer.pos(-0.5, 0.5, 0.01).tex(0, 0).endVertex();
        buffer.pos(-0.5, -0.5, 0.01).tex(0, 1).endVertex();
        buffer.pos(0.5, -0.5, 0.01).tex(1, 1).endVertex();
        buffer.pos(0.5, 0.5, 0.01).tex(1, 0).endVertex();

        tessellator.draw();
    }

    public static void drawCircleOnlyCeil(Tessellator tessellator, BufferBuilder buffer) {
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);

        buffer.pos(-0.5, 0.5, 0.01).tex(0, 0).endVertex();
        buffer.pos(0.5, 0.5, 0.01).tex(1, 0).endVertex();
        buffer.pos(0.5, -0.5, 0.01).tex(1, 1).endVertex();
        buffer.pos(-0.5, -0.5, 0.01).tex(0, 1).endVertex();

        tessellator.draw();
    }

    public static void move(double x, double y, double z) {
        GlStateManager.translate(x, y, z);
    }

    public static void move(float x, float y, float z) {
        GlStateManager.translate(x, y, z);
    }

    /**
     * Allows to make object go up & down, or so on
     **/
    public static double makeCurve(int ticks, float amplitude, float frequency) {
        frequency /= 100f;
        return Math.sin(ticks * Math.PI * frequency) * amplitude;
    }

    /**
     * Pushes Matrix
     **/
    public static void push() {
        GlStateManager.pushMatrix();
    }

    /**
     * Pops Matrix
     **/
    public static void pop() {
        GlStateManager.popMatrix();
    }

    /**
     * Scales whole [xyz] of object
     **/
    public static void scale(double scale) {
        GlStateManager.scale(scale, scale, scale);
    }

    /**
     * Rotates object by [xyz] axis
     **/
    public static void rotate(float angle, float x, float y, float z) {
        GlStateManager.rotate(angle, x, y, z);
    }

    /**
     * Returns Resource Location of [Circle]
     **/
    public static ResourceLocation getCircle(String name) {
        return new ResourceLocation(WizardryTales.MODID, "textures/entity/sigils/circle_" + name + ".png");
    }

    /**
     * Returns Resource Location of [Circle] for modded
     **/
    public static ResourceLocation getCircle(String modid, String name) {
        return new ResourceLocation(modid, "textures/entity/sigils/circle_" + name + ".png");
    }

    /**
     * Creates a shade, so entity/layer will render like obvious, without Glowing!
     **/
    public static void shade(Entity entity) {
        int j = entity.getBrightnessForRender();
        int k = j % 65536;
        int l = j / 65536;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, (float) k, (float) l);
    }

    /**
     * Fills AABB with using default minecraft particles
     **/
    public static void fillBoxWithParticles(World world, AxisAlignedBB box) {
        fillBoxWithParticles(world, box, 0.5);
    }

    /**
     * Fills AABB with using default minecraft particles with said step.
     **/
    public static void fillBoxWithParticles(World world, AxisAlignedBB box, double step) {
        for (double x = box.minX; x <= box.maxX; x += step) {
            for (double y = box.minY; y <= box.maxY; y += step) {
                for (double z = box.minZ; z <= box.maxZ; z += step) {
                    world.spawnParticle(EnumParticleTypes.REDSTONE, x, y, z, 1.0f, 0f, 0f);
                }
            }
        }
    }

    /**
     * Outlines AABB with particles
     **/
    public static void outlineAABB(World world, AxisAlignedBB box) {
        outlineAABB(world, box, 10);
    }

    /**
     * Outlines AABB with said number of particles for each line
     **/
    public static void outlineAABB(World world, AxisAlignedBB box, int particleCount) {
        double minX = box.minX;
        double minY = box.minY;
        double minZ = box.minZ;
        double maxX = box.maxX;
        double maxY = box.maxY;
        double maxZ = box.maxZ;

        // Define particle color (red in this case)
        float r = 1.0f; // Red
        float g = 0.0f; // Green
        float b = 0.0f; // Blue

        // Outline edges with particles
        spawnEdgeParticles(world, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, particleCount);
    }

    private static void spawnEdgeParticles(World world, double minX, double minY, double minZ,
                                           double maxX, double maxY, double maxZ,
                                           float r, float g, float b, int particleCount) {
        // Bottom edges
        spawnParticleLine(world, minX, minY, minZ, maxX, minY, minZ, r, g, b, particleCount); // Front bottom edge
        spawnParticleLine(world, minX, minY, maxZ, maxX, minY, maxZ, r, g, b, particleCount); // Back bottom edge
        spawnParticleLine(world, minX, minY, minZ, minX, minY, maxZ, r, g, b, particleCount); // Left bottom edge
        spawnParticleLine(world, maxX, minY, minZ, maxX, minY, maxZ, r, g, b, particleCount); // Right bottom edge

        // Top edges
        spawnParticleLine(world, minX, maxY, minZ, maxX, maxY, minZ, r, g, b, particleCount); // Front top edge
        spawnParticleLine(world, minX, maxY, maxZ, maxX, maxY, maxZ, r, g, b, particleCount); // Back top edge
        spawnParticleLine(world, minX, maxY, minZ, minX, maxY, maxZ, r, g, b, particleCount); // Left top edge
        spawnParticleLine(world, maxX, maxY, minZ, maxX, maxY, maxZ, r, g, b, particleCount); // Right top edge

        // Vertical edges
        spawnParticleLine(world, minX, minY, minZ, minX, maxY, minZ, r, g, b, particleCount); // Front left vertical edge
        spawnParticleLine(world, maxX, minY, minZ, maxX, maxY, minZ, r, g, b, particleCount); // Front right vertical edge
        spawnParticleLine(world, minX, minY, maxZ, minX, maxY, maxZ, r, g, b, particleCount); // Back left vertical edge
        spawnParticleLine(world, maxX, minY, maxZ, maxX, maxY, maxZ, r, g, b, particleCount); // Back right vertical edge
    }

    private static void spawnParticleLine(World world,
                                          double x1,
                                          double y1,
                                          double z1,
                                          double x2,
                                          double y2,
                                          double z2,
                                          float r,
                                          float g,
                                          float b, int particleCount) {

        for (int i = 0; i <= particleCount; i++) {
            double t = (double) i / particleCount;
            double x = x1 + (x2 - x1) * t;
            double y = y1 + (y2 - y1) * t;
            double z = z1 + (z2 - z1) * t;

            world.spawnParticle(EnumParticleTypes.REDSTONE,
                    x,
                    y,
                    z,
                    r,
                    g,
                    b);
        }
    }

    public static void spawnPixelArtTree(World world, BlockPos location, int offsetX, int offsetY, int offsetZ) {
        // 1 - filled. 0 - empty.
        int[][] saplingShape = {
                {0, 1, 1, 1, 0},
                {0, 1, 1, 1, 0},
                {0, 0, 1, 0, 0},
                {0, 0, 1, 0, 0},
                {0, 0, 1, 0, 0}
        };

        // Iterate through the array and spawn particles
        for (int y = 0; y < saplingShape.length; y++) {
            for (int x = 0; x < saplingShape[y].length; x++) {
                if (saplingShape[y][x] == 1) {
                    // Calculate the location for each particle
                    double particleX = location.getX() + x + offsetX;
                    double particleY = location.getY() + y + offsetY;
                    double particleZ = location.getZ() + offsetZ;

                    // Spawn the particle
                    world.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, particleX, particleY, particleZ, 1, 0, 0, 0, 0);
                }
            }
        }
    }

    public static void spawnLikeStar(World world, double x, double y, double z) {
        for (int i = 0; i < 100; i++) { // Number of particles
            double angle = Math.toRadians(i * 36); // Spread them out in a circle
            double xOffset = Math.cos(angle) * 2; // Radius of the star
            double zOffset = Math.sin(angle) * 2;

            world.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, x + xOffset, y, z + zOffset, 1, 0, 0, 0, 0);
        }
    }
}
