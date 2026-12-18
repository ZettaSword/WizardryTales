package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.chanting.ChantVisualDefinition;
import astramusfate.wizardry_tales.data.Tales;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.event.RenderItemInFrameEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.BufferUtils;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

/** Procedural low-overhead geometry for Chanting casts and active Apply effects. */
public final class ChantTransientEffectRenderer {
    private static final List<FrameMark> INSCRIBED_FRAMES = new ArrayList<>();

    /** Clear only the client render flag while our custom flame is active; server fire state is untouched. */
    @SubscribeEvent
    public void suppressChantingFireOverlay(RenderLivingEvent.Post<?> event) {
        Entity entity = event.getEntity();
        if (entity != null && entity.world != null && entity.world.isRemote
                && Tales.chanting.igniteFlameVisualsEnabled
                && ChantVisualEffectManager.hasIgniteVisual(entity)) {
            entity.extinguish();
        }
    }

    @SubscribeEvent
    public void captureInscribedFrame(RenderItemInFrameEvent event) {
        if (!Tales.chanting.chantVisualsEnabled || !Tales.chanting.chantVisualItemOverlays
                || !isInscribed(event.getItem())) return;
        EntityItemFrame frame = event.getEntityItemFrame();
        if (frame == null || frame.isDead) return;
        INSCRIBED_FRAMES.add(new FrameMark(frame));
        while (INSCRIBED_FRAMES.size() > 64) INSCRIBED_FRAMES.remove(0);
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld().isRemote) {
            ChantVisualEffectManager.clear();
            INSCRIBED_FRAMES.clear();
        }
    }

    @SubscribeEvent
    public void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getWorld().isRemote && event.getChunk() != null) {
            ChantVisualEffectManager.clearChunk(event.getWorld().provider.getDimension(),
                    event.getChunk().x, event.getChunk().z);
        }
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        World world = mc.world;
        if (world == null || mc.getRenderViewEntity() == null || !Tales.chanting.chantVisualsEnabled) return;
        int quality = Math.max(0, Math.min(4, Tales.chanting.chantVisualQuality));
        double maxDistance = Math.max(8, Tales.chanting.chantVisualRenderDistance);
        double maxSq = maxDistance * maxDistance;
        double partial = event.getPartialTicks();
        double time = world.getTotalWorldTime() + partial;
        double viewX = mc.getRenderManager().viewerPosX;
        double viewY = mc.getRenderManager().viewerPosY;
        double viewZ = mc.getRenderManager().viewerPosZ;
        Frustum frustum = new Frustum();
        frustum.setPosition(viewX, viewY, viewZ);

        GLState state;
        try {
            state = new GLState();
        } catch (RuntimeException ignored) {
            return;
        }
        GlStateManager.pushMatrix();
        try {
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                    GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.enableDepth();
            GlStateManager.depthMask(false);
            for (ChantVisualEffectManager.Effect effect : ChantVisualEffectManager.snapshot(world)) {
                try {
                // Even cached visuals from older versions are suppressed: PotionEffect
                // already provides the vanilla potion-colored swirls for Apply.
                if (effect.id.startsWith("apply_")) continue;
                // Explode uses Minecraft's actual explosion packet and sound, not a second ring overlay.
                if ("explode".equals(effect.id)) continue;
                // Grow already emits Minecraft's bonemeal growth burst. Do not layer
                // our generated rings, spirals, block outlines, or botanical texture over it.
                if ("grow".equals(effect.id)) continue;
                // These powers use their gameplay and potion feedback only. Their generic
                // body cages/rings looked like the removed geometric overlays.
                if ("mute".equals(effect.id) || "shrink".equals(effect.id)
                        || "growth".equals(effect.id)) continue;
                Vec3d center = effect.center(world, (float) partial);
                if (center == null || center.squareDistanceTo(mc.getRenderViewEntity().getPositionVector()) > maxSq) continue;
                Entity entity = effect.entity(world);
                double height = entity == null ? 1.0D : Math.max(0.35D, Math.min(6.0D, entity.height));
                double width = entity == null ? 0.72D : Math.max(0.3D, Math.min(3.0D, entity.width));
                double boundsRadius = Math.max(0.6D, width * 1.6D);
                AxisAlignedBB viewBounds = new AxisAlignedBB(center.x - boundsRadius, center.y - 0.3D,
                        center.z - boundsRadius, center.x + boundsRadius, center.y + height + 0.4D,
                        center.z + boundsRadius);
                if (!frustum.isBoundingBoxInFrustum(viewBounds)) continue;
                double elapsed = Math.max(0.0D, time - effect.start);
                double life = Math.max(1.0D, effect.end - effect.start);
                double fadeIn = Math.min(1.0D, elapsed / 4.0D);
                double fadeOut = Tales.chanting.chantVisualExpirations
                        ? Math.min(1.0D, (life - elapsed) / 5.0D) : 1.0D;
                double fade = fadeIn * fadeOut;
                if (Tales.chanting.chantVisualReducedFlashing) fade *= 0.62D;
                if (!Tales.chanting.chantVisualEmissive) fade *= 0.72D;
                float alpha = (float) Math.max(0.08D, Math.min(0.78D, fade * (0.50D + effect.potency * 0.045D)));
                boolean customFlame = Tales.chanting.igniteFlameVisualsEnabled
                        && ("ignite".equals(effect.id) || "ignite_fade".equals(effect.id));
                ChantVisualDefinition definition = ChantVisualDefinition.forPower(effect.id);
                if (definition == null) continue;
                // Ignite is a persistent gameplay visual for an invisible
                // light-emitting fire block. Keep it visible even when the
                // optional generic block/entity overlay categories are off.
                if (effect.blockTarget && !Tales.chanting.chantVisualBlockOverlays && !customFlame) continue;
                if (!effect.blockTarget && !effect.id.startsWith("apply_")
                        && !"restore_wave".equals(effect.id) && !Tales.chanting.chantVisualEntityOverlays
                        && !customFlame) continue;
                if (isConstruct(effect.id) && !Tales.chanting.chantVisualConstructs) continue;
                if (entity == mc.player && mc.gameSettings.thirdPersonView == 0
                        && !Tales.chanting.chantVisualFirstPerson) continue;
                float[] color = "stasis".equals(effect.id)
                        ? ChantClientColor.components()
                        : color(definition.getStyle());
                int segments = quality <= 1 ? 12 : quality == 2 ? 18 : quality == 3 ? 28 : 36;
                if (Tales.chanting.chantVisualReducedFlashing) segments = Math.min(18, segments);
                double x = center.x - viewX;
                double y = center.y - viewY;
                double z = center.z - viewZ;
                GlStateManager.pushMatrix();
                try {
                    GlStateManager.translate(x, y, z);
                    GL11.glLineWidth(quality >= 3 ? 2.0F : 1.35F);
                    if (customFlame) {
                        if (effect.blockTarget) GlStateManager.translate(0.5D, 0.0D, 0.5D);
                        ChantIgniteFlameRenderer.render(effect.blockTarget, width, height, effect.potency,
                                elapsed, life, quality, alpha, "ignite_fade".equals(effect.id));
                    } else if (effect.blockTarget && effect.position != null && world.isBlockLoaded(effect.position)) {
                        IBlockState blockState = world.getBlockState(effect.position);
                        if (blockState.getMaterial().isReplaceable() && isRemovalOrImpact(effect.id)) {
                            GlStateManager.translate(0.5D, 0.5D, 0.5D);
                            renderEntity(effect.id, definition.getSeed(), 0.72D, 1.0D, time, quality, color, alpha);
                        } else {
                            renderBlock(world, effect.position, effect.id, time, quality, color, alpha);
                        }
                    } else if ("restore_wave".equals(effect.id)) {
                        renderRestoreWave(effect.potency, elapsed / life, time, segments);
                    } else {
                        renderEntity(effect.id, definition.getSeed(), width, height, time, quality, color, alpha);
                        drawEntityGlyph(effect.id, definition.getStyle(), height, alpha, mc);
                    }
                } finally {
                    GlStateManager.popMatrix();
                }
                } catch (RuntimeException ignored) {
                    // A malformed or unavailable cosmetic effect must not
                    // prevent other nearby fire visuals from being rendered.
                }
            }
            if (Tales.chanting.chantVisualItemOverlays) {
                for (FrameMark mark : INSCRIBED_FRAMES) renderInscribedFrame(mark, world, viewX, viewY, viewZ, time, mc);
            }
            INSCRIBED_FRAMES.clear();
        } catch (RuntimeException ignored) {
            // Cosmetic rendering must never interrupt the world's render pass.
        } finally {
            GlStateManager.popMatrix();
            try { state.restore(); } catch (RuntimeException ignored) { }
        }
    }

    private static boolean isInscribed(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTagCompound()) return false;
        net.minecraft.nbt.NBTTagCompound tag = stack.getTagCompound();
        if (tag.getBoolean("hidden")) return false;
        if (tag.hasKey("spell", 8)) return true;
        for (String key : tag.getKeySet()) {
            if (key.matches("spell[0-9]+") && tag.hasKey(key, 8)) return true;
        }
        return false;
    }

    private static void renderInscribedFrame(FrameMark mark, World world, double viewX, double viewY,
                                              double viewZ, double time, Minecraft mc) {
        EntityItemFrame frame = mark.frame;
        if (frame == null || frame.isDead || frame.world != world || frame.isInvisible()) return;
        double x = frame.posX - viewX;
        double y = frame.posY - viewY;
        double z = frame.posZ - viewZ;
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x, y, z);
            GlStateManager.rotate(-frame.rotationYaw, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.translate(0.0D, 0.0D, -0.035D);
            GlStateManager.color(1.0F, 0.74F, 0.12F, 0.72F);
            double pulse = Tales.chanting.chantVisualReducedFlashing ? 1.0D : 0.92D + 0.08D * Math.sin(time * 0.12D);
            ring(0.19D * pulse, 0.0D, 16, time * 0.025D);
            star(0.105D, 0.002D, -time * 0.018D, 4);
            line(-0.15D, 0.0D, 0.0D, 0.15D, 0.0D, 0.0D);
            line(0.0D, 0.0D, -0.15D, 0.0D, 0.0D, 0.15D);
        } finally {
            GlStateManager.popMatrix();
        }
    }

    private static final class FrameMark {
        final EntityItemFrame frame;
        FrameMark(EntityItemFrame frame) { this.frame = frame; }
    }

    private static void renderBlock(World world, BlockPos pos, String id, double time, int quality,
                                    float[] color, float alpha) {
        IBlockState state = world.getBlockState(pos);
        AxisAlignedBB box = state.getBoundingBox(world, pos);
        if (box == null || box == net.minecraft.block.Block.NULL_AABB) return;
        double minX = box.minX - 0.006D, maxX = box.maxX + 0.006D;
        double minY = box.minY - 0.006D, maxY = box.maxY + 0.006D;
        double minZ = box.minZ - 0.006D, maxZ = box.maxZ + 0.006D;
        GlStateManager.color(color[0], color[1], color[2], alpha);
        GL11.glBegin(GL11.GL_LINES);
        edge(minX,minY,minZ,maxX,minY,minZ); edge(maxX,minY,minZ,maxX,minY,maxZ);
        edge(maxX,minY,maxZ,minX,minY,maxZ); edge(minX,minY,maxZ,minX,minY,minZ);
        edge(minX,maxY,minZ,maxX,maxY,minZ); edge(maxX,maxY,minZ,maxX,maxY,maxZ);
        edge(maxX,maxY,maxZ,minX,maxY,maxZ); edge(minX,maxY,maxZ,minX,maxY,minZ);
        edge(minX,minY,minZ,minX,maxY,minZ); edge(maxX,minY,minZ,maxX,maxY,minZ);
        edge(maxX,minY,maxZ,maxX,maxY,maxZ); edge(minX,minY,maxZ,minX,maxY,maxZ);
        if ("fortify".equals(id) || "restore".equals(id) || "repair".equals(id)) {
            int lines = quality < 2 ? 2 : 4;
            for (int i = 1; i < lines; i++) {
                double t = (double) i / lines;
                edge(minX + (maxX-minX)*t, maxY, minZ, minX + (maxX-minX)*t, maxY, maxZ);
                edge(minX, maxY, minZ + (maxZ-minZ)*t, maxX, maxY, minZ + (maxZ-minZ)*t);
            }
            double pulse = 0.08D * Math.sin(time * 0.16D);
            edge(minX, minY, minZ, (minX+maxX)*0.5D, maxY + pulse, (minZ+maxZ)*0.5D);
            edge(maxX, minY, minZ, (minX+maxX)*0.5D, maxY + pulse, (minZ+maxZ)*0.5D);
            edge(maxX, minY, maxZ, (minX+maxX)*0.5D, maxY + pulse, (minZ+maxZ)*0.5D);
            edge(minX, minY, maxZ, (minX+maxX)*0.5D, maxY + pulse, (minZ+maxZ)*0.5D);
        } else {
            edge(minX, maxY, minZ, maxX, minY, maxZ);
            edge(maxX, maxY, minZ, minX, minY, maxZ);
        }
        GL11.glEnd();
        String texture = blockTextureFor(id);
        if (texture != null && state.isFullBlock()) {
            drawBlockTexture(world, pos, state, box, texture, color, alpha * 0.52F);
        }
    }

    private static String blockTextureFor(String id) {
        if ("fortify".equals(id)) return "overlays/blocks/fortify";
        if ("restore".equals(id) || "repair".equals(id)) return "overlays/blocks/restoration";
        if ("ignite".equals(id)) return "overlays/blocks/scorch";
        if ("illuminate".equals(id) || "toggle".equals(id)) return "overlays/blocks/luminous";
        if ("spill".equals(id)) return "overlays/blocks/saturated";
        if ("rust".equals(id)) return "overlays/blocks/corrosion";
        if ("create".equals(id) || "place".equals(id)) return "animations/materialization";
        if ("remove".equals(id) || "vaporize".equals(id)) return "animations/dematerialization";
        if ("break".equals(id)) return "animations/impact";
        if ("grow".equals(id) || "harvest".equals(id)) return "overlays/blocks/botanical";
        if ("color".equals(id)) return "overlays/blocks/pigment";
        if ("barricade".equals(id)) return "constructs/barricade";
        if ("array".equals(id)) return "constructs/array";
        if ("sigil".equals(id)) return "constructs/sigil";
        if ("summon".equals(id) || "resurrect".equals(id)) return "constructs/summoning_circle";
        return null;
    }

    /** Textured additive-looking surface pass, independent from the block model renderer. */
    private static void drawBlockTexture(World world, BlockPos pos, IBlockState state, AxisAlignedBB box, String texture,
                                         float[] color, float alpha) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(new net.minecraft.util.ResourceLocation(
                "wizardry_tales", "textures/chanting/" + texture + ".png"));
        GlStateManager.enableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.color(color[0], color[1], color[2], Math.max(0.08F, Math.min(0.46F, alpha)));
        double x0=box.minX-0.008D, x1=box.maxX+0.008D, y0=box.minY-0.008D, y1=box.maxY+0.008D,
                z0=box.minZ-0.008D, z1=box.maxZ+0.008D;
        GL11.glBegin(GL11.GL_QUADS);
        if (state.shouldSideBeRendered(world, pos, net.minecraft.util.EnumFacing.UP))
            quad(x0,y1,z0, x0,y1,z1, x1,y1,z1, x1,y1,z0);
        if (state.shouldSideBeRendered(world, pos, net.minecraft.util.EnumFacing.DOWN))
            quad(x0,y0,z1, x0,y0,z0, x1,y0,z0, x1,y0,z1);
        if (state.shouldSideBeRendered(world, pos, net.minecraft.util.EnumFacing.NORTH))
            quad(x1,y0,z0, x1,y1,z0, x0,y1,z0, x0,y0,z0);
        if (state.shouldSideBeRendered(world, pos, net.minecraft.util.EnumFacing.SOUTH))
            quad(x0,y0,z1, x0,y1,z1, x1,y1,z1, x1,y0,z1);
        if (state.shouldSideBeRendered(world, pos, net.minecraft.util.EnumFacing.WEST))
            quad(x0,y0,z0, x0,y1,z0, x0,y1,z1, x0,y0,z1);
        if (state.shouldSideBeRendered(world, pos, net.minecraft.util.EnumFacing.EAST))
            quad(x1,y0,z1, x1,y1,z1, x1,y1,z0, x1,y0,z0);
        GL11.glEnd();
        GlStateManager.enableCull();
        GlStateManager.disableTexture2D();
    }

    private static void drawEntityGlyph(String id, ChantVisualDefinition.Style style, double height, float alpha, Minecraft mc) {
        String path;
        if ("teleport".equals(id) || "focus_tp".equals(id) || "change_dimension".equals(id)) path = "textures/chanting/constructs/teleport_circle.png";
        else if ("array".equals(id)) path = "textures/chanting/constructs/array.png";
        else if ("sigil".equals(id)) path = "textures/chanting/constructs/sigil.png";
        else if ("barricade".equals(id)) path = "textures/chanting/constructs/barricade.png";
        else if ("summon".equals(id) || "resurrect".equals(id)) path = "textures/chanting/constructs/summoning_circle.png";
        else if ("mute".equals(id) || "undo_magic".equals(id)) path = "textures/chanting/constructs/suppression.png";
        else if (id.contains("wither")) path = "textures/chanting/overlays/entities/wither.png";
        else if (id.contains("poison")) path = "textures/chanting/overlays/entities/poison.png";
        else if (id.contains("regeneration")) path = "textures/chanting/overlays/entities/regeneration.png";
        else if (id.contains("resistance")) path = "textures/chanting/overlays/entities/resistance.png";
        else switch (style) {
                case ICE: path = "textures/chanting/overlays/entities/frozen.png"; break;
                case SHIELD: path = "textures/chanting/overlays/entities/shield.png"; break;
                case REFLECT: path = "textures/chanting/overlays/entities/reflect.png"; break;
                case HEAL: path = "textures/chanting/overlays/entities/healing.png"; break;
                case CORROSION: path = "textures/chanting/overlays/entities/poison.png"; break;
                case NATURE: path = "textures/chanting/overlays/entities/regeneration.png"; break;
                case SPATIAL: path = "textures/chanting/overlays/entities/telekinesis.png"; break;
                case TEMPORAL: path = "textures/chanting/animations/temporal_clock.png"; break;
                case VIOLET: path = "textures/chanting/constructs/suppression.png"; break;
                case FIRE: case LIGHTNING: path = "textures/chanting/animations/impact.png"; break;
                case RESTORE: path = "textures/chanting/overlays/blocks/restoration.png"; break;
                case WATER: path = "textures/chanting/overlays/blocks/saturated.png"; break;
                case DISSOLVE: path = "textures/chanting/animations/dematerialization.png"; break;
                case MATERIALIZE: path = "textures/chanting/animations/materialization.png"; break;
                default: path = "textures/chanting/constructs/sigil.png"; break;
        }
        mc.getTextureManager().bindTexture(new net.minecraft.util.ResourceLocation("wizardry_tales", path));
        GlStateManager.enableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.color(1.0F, 1.0F, 1.0F, Math.min(0.55F, alpha * 0.72F));
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(0.0D, Math.max(0.35D, height * 0.58D), 0.0D);
            GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(mc.getRenderManager().playerViewX, 1.0F, 0.0F, 0.0F);
            double radius = Math.max(0.22D, Math.min(0.48D, 0.26D + height * 0.025D));
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glTexCoord2d(0, 0); GL11.glVertex3d(-radius, -radius, 0);
            GL11.glTexCoord2d(1, 0); GL11.glVertex3d(radius, -radius, 0);
            GL11.glTexCoord2d(1, 1); GL11.glVertex3d(radius, radius, 0);
            GL11.glTexCoord2d(0, 1); GL11.glVertex3d(-radius, radius, 0);
            GL11.glEnd();
        } finally {
            GlStateManager.popMatrix();
            GlStateManager.enableCull();
            GlStateManager.disableTexture2D();
        }
    }

    private static void quad(double x0,double y0,double z0,double x1,double y1,double z1,
                             double x2,double y2,double z2,double x3,double y3,double z3) {
        GL11.glTexCoord2d(0,0); GL11.glVertex3d(x0,y0,z0);
        GL11.glTexCoord2d(1,0); GL11.glVertex3d(x1,y1,z1);
        GL11.glTexCoord2d(1,1); GL11.glVertex3d(x2,y2,z2);
        GL11.glTexCoord2d(0,1); GL11.glVertex3d(x3,y3,z3);
    }

    private static boolean isConstruct(String id) {
        return "array".equals(id) || "sigil".equals(id) || "barricade".equals(id)
                || "summon".equals(id) || "shield".equals(id) || "restore_wave".equals(id);
    }

    private static boolean isRemovalOrImpact(String id) {
        return "remove".equals(id) || "break".equals(id) || "vaporize".equals(id)
                || "undo_magic".equals(id) || "restore".equals(id);
    }

    private static void renderEntity(String id, int seed, double width, double height, double time,
                                     int quality, float[] c, float alpha) {
        double radius = Math.max(0.24D, width * 0.54D) + 0.035D;
        int segments = quality <= 1 ? 12 : quality == 2 ? 18 : quality == 3 ? 28 : 36;
        if (Tales.chanting.chantVisualReducedFlashing) segments = Math.min(18, segments);
        double phase = time * (Tales.chanting.chantVisualReducedFlashing ? 0.025D : 0.055D) + (seed & 255) * 0.01D;
        GlStateManager.color(c[0], c[1], c[2], alpha);
        // Stasis uses real interlinked 3D chain meshes. Do not draw the generic
        // ground/torso rings for it: those read as the geometric cage the chain
        // restraint is meant to replace.
        if (!"stasis".equals(id)) {
            ring(radius, -0.02D, segments, phase);
            ring(radius * 0.82D, Math.min(height, 1.8D) * 0.72D, segments, -phase * 0.7D);
        }
        if (id.startsWith("apply_")) {
            renderPotionPattern(id, radius, height, phase, segments, quality);
        } else if ("apply_speed".equals(id) || "accelerate".equals(id) || "knockback".equals(id)) {
            for (int i = 0; i < 4; i++) {
                double a = phase + i * Math.PI / 2.0D;
                line(Math.cos(a) * radius, height * 0.25D, Math.sin(a) * radius,
                        Math.cos(a) * radius * 1.7D, height * 0.25D + 0.1D, Math.sin(a) * radius * 1.7D);
            }
        } else if ("telekinesis".equals(id)) {
            verticalDiamond(radius * 1.45D, height * 0.52D, phase);
            orbitingFragments(radius * 1.15D, height * 0.52D, phase, quality);
        } else if ("telepathy".equals(id) || "sense".equals(id) || "show_potions".equals(id)) {
            scanWave(radius, height * 0.5D, phase, id);
            if ("telepathy".equals(id)) verticalDiamond(radius * 1.2D, height * 0.55D, phase);
        } else if ("freeze".equals(id)) {
            crystal(radius * 1.35D, height * 0.53D, phase);
        } else if ("stasis".equals(id)) {
            renderStasisChains(width, height, phase, time, quality, c, alpha);
        } else if ("shield".equals(id) || "reflect".equals(id) || "fortify".equals(id)) {
            cage(radius * 1.3D, height, phase, segments);
            runeSeal(radius * 0.92D, height * 0.5D, -phase, 6);
        } else if ("ignite".equals(id)) {
            flameLicks(radius, height, phase, quality);
        } else if ("knockback".equals(id)) {
            if (Tales.chanting.chantVisualImpacts) {
                shockwave(radius * (1.0D + (0.25D * Math.sin(phase))), height * 0.5D, phase, segments);
            } else ring(radius, height * 0.5D, segments, phase);
        } else if ("thunder".equals(id)) {
            if (Tales.chanting.chantVisualImpacts) lightningArcs(radius, height, phase, quality);
            else star(radius, height * 0.5D, phase, 4);
        } else if ("heal".equals(id) || id.startsWith("apply_regeneration") || id.startsWith("apply_instant_health")) {
            for (int i=0;i<3;i++) spiral(radius*(0.42D+i*0.18D), height, phase+i*2.1D, segments);
        } else if ("rust".equals(id) || id.startsWith("apply_poison") || id.startsWith("apply_wither")) {
            fractureLines(radius, height, phase, quality);
        } else if ("grow".equals(id) || "harvest".equals(id)) {
            spiral(radius * 0.95D, height, phase, segments);
            for (int i=0;i<3;i++) leaf(radius, height, phase+i*2.1D);
        } else if ("teleport".equals(id) || "focus_tp".equals(id) || "change_dimension".equals(id)) {
            ring(radius * 1.35D, height * 0.45D, segments, phase);
            ring(radius * 0.7D, height * 0.45D, segments, -phase*1.7D);
            if (Tales.chanting.chantVisualSpatialDistortion) verticalDiamond(radius, height * 0.55D, phase);
        } else if ("accelerate".equals(id) || "set_time".equals(id)) {
            clockwork(radius, height * 0.5D, phase, segments);
        } else if ("make_weather".equals(id)) {
            cloudBands(radius, height * 0.56D, phase, segments);
        } else if ("disarm".equals(id) || "mute".equals(id)) {
            ring(radius * 1.15D, height * 0.86D, segments, phase);
            runeSeal(radius * 0.75D, height * 0.82D, phase, 4);
        } else if ("shrink".equals(id)) {
            ring(radius * (0.9D + 0.12D * Math.sin(phase)), height * 0.52D, segments, phase);
            contractionWave(radius, height * 0.52D, phase, true);
        } else if ("growth".equals(id)) {
            ring(radius * (1.0D + 0.18D * Math.sin(phase)), height * 0.52D, segments, phase);
            contractionWave(radius, height * 0.52D, phase, false);
        } else if ("restore".equals(id) || "repair".equals(id)) {
            repairFractures(radius, height, phase, quality);
        } else if ("fortify".equals(id) || "shield".equals(id)) {
            cage(radius * 1.3D, height, phase, segments);
            runeSeal(radius * 0.92D, height * 0.5D, -phase, 6);
        } else if ("reflect".equals(id)) {
            mirrorArcs(radius * 1.15D, height, phase, segments);
        } else if ("barricade".equals(id)) {
            barrierPanels(radius, height, phase);
        } else if ("array".equals(id) || "sigil".equals(id)) {
            runeSeal(radius * 1.3D, 0.05D, phase, "array".equals(id) ? 8 : 5);
            if ("array".equals(id)) ring(radius * 0.72D, 0.08D, segments, -phase * 0.55D);
        } else if ("summon".equals(id) || "resurrect".equals(id)) {
            runeSeal(radius * 1.25D, 0.04D, phase, 7);
            spiral(radius * 0.42D, height * 0.8D, phase, segments);
        } else if ("place".equals(id) || "create".equals(id) || "enchant".equals(id) || "inscribe".equals(id)) {
            materializeFrame(radius, height, phase);
        } else if ("remove".equals(id) || "vaporize".equals(id) || "undo_magic".equals(id)) {
            dissolveFragments(radius, height, phase, quality);
        } else if ("break".equals(id) || "attack".equals(id) || "rust".equals(id)) {
            fractureLines(radius, height, phase, quality);
        } else if ("pull".equals(id) || "move".equals(id)) {
            directionalTethers(radius, height, phase);
        } else if ("undo_gravity".equals(id) || "levitation".equals(id)) {
            risingWisps(radius, height, phase, segments);
        } else if ("color".equals(id)) {
            colorWave(radius, height, phase, segments);
        } else if ("spill".equals(id) || "saturate".equals(id) || "saturation".equals(id)) {
            flowingWater(radius, height, phase, segments);
        } else if ("disguise".equals(id) || "transform".equals(id)) {
            morphingVeil(radius, height, phase, segments);
        } else if ("locate".equals(id) || "open_stash".equals(id) || "stash".equals(id)) {
            spatialBrackets(radius, height, phase);
        } else if ("illuminate".equals(id) || "toggle".equals(id) || "extinguish".equals(id)) {
            star(radius * 1.2D, height * 0.5D, phase, "illuminate".equals(id) ? 8 : 4);
            radialTicks(radius * 0.78D, height * 0.5D, segments);
        } else if ("replica".equals(id)) {
            runeSeal(radius, height * 0.52D, phase, 3);
            star(radius * 0.8D, height * 0.52D, -phase, 6);
        } else {
            star(radius, height * 0.48D, phase, 6);
            crosshatch(radius * 0.7D, height * 0.5D, phase, 3);
        }
    }

    /** Renders linked amber restraints that sit just outside the entity's body. */
    private static void renderStasisChains(double width, double height, double phase, double time,
                                           int quality, float[] gold, float alpha) {
        double bodyRadius = Math.max(0.20D, Math.min(1.55D, width * 0.54D + 0.035D));
        double qualitySpacing = quality <= 1 ? 0.19D : quality == 2 ? 0.155D : 0.13D;
        double linkSpacing = qualitySpacing * Math.max(0.7D, Math.min(1.8D, width));
        int ovalSegments = quality <= 1 ? 8 : quality == 2 ? 10 : 12;
        int tubeSegments = quality <= 1 ? 4 : quality == 2 ? 5 : 6;
        double linkMajor = linkSpacing * 0.64D;
        double linkMinor = Math.max(0.038D, Math.min(0.065D, width * 0.11D + 0.018D));
        double tubeRadius = Math.max(0.014D, Math.min(0.024D, width * 0.035D));
        boolean cullingWasEnabled = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        GlStateManager.disableCull();
        GL11.glBegin(GL11.GL_QUADS);
        try {
            // A linked belt around the lower body, another over the chest, and
            // a diagonal wrap visibly cinch the target without rune geometry.
            renderChainWrap(bodyRadius, height * 0.30D, height * 0.30D, 1.0D,
                    phase, time, linkSpacing, linkMajor, linkMinor, tubeRadius,
                    ovalSegments, tubeSegments, gold, alpha);
            renderChainWrap(bodyRadius * 1.015D, height * 0.69D, height * 0.69D, 1.0D,
                    phase + 0.19D, time, linkSpacing, linkMajor, linkMinor, tubeRadius,
                    ovalSegments, tubeSegments, gold, alpha);
            renderChainWrap(bodyRadius * 1.035D, height * 0.27D, height * 0.73D, 0.72D,
                    phase + 0.43D, time, linkSpacing, linkMajor, linkMinor, tubeRadius,
                    ovalSegments, tubeSegments, gold, alpha);
        } finally {
            GL11.glEnd();
            if (cullingWasEnabled) GlStateManager.enableCull();
            else GlStateManager.disableCull();
            GlStateManager.color(gold[0], gold[1], gold[2], alpha);
        }
    }

    /** Emits one interlocking chain run along a helical path around the target. */
    private static void renderChainWrap(double radius, double yStart, double yEnd, double turns,
                                        double phase, double time, double spacing, double linkMajor,
                                        double linkMinor, double tubeRadius, int ovalSegments,
                                        int tubeSegments, float[] gold, float alpha) {
        double circumference = Math.PI * 2.0D * radius * turns;
        double vertical = yEnd - yStart;
        double pathLength = Math.sqrt(circumference * circumference + vertical * vertical);
        int links = Math.max(8, Math.min(64, (int) Math.ceil(pathLength / spacing)));
        double angularRate = Math.PI * 2.0D * turns;

        for (int i = 0; i < links; i++) {
            double t = (i + 0.5D) / links;
            double angle = phase + angularRate * t;
            double centerX = radius * Math.cos(angle);
            double centerY = yStart + vertical * t;
            double centerZ = radius * Math.sin(angle);

            double tangentX = -radius * Math.sin(angle) * angularRate;
            double tangentY = vertical;
            double tangentZ = radius * Math.cos(angle) * angularRate;
            double tangentLength = Math.sqrt(tangentX * tangentX + tangentY * tangentY + tangentZ * tangentZ);
            if (tangentLength < 1.0E-6D) continue;
            tangentX /= tangentLength;
            tangentY /= tangentLength;
            tangentZ /= tangentLength;

            // Project world-up onto the plane perpendicular to the chain's path.
            double minorX = -tangentX * tangentY;
            double minorY = 1.0D - tangentY * tangentY;
            double minorZ = -tangentZ * tangentY;
            double minorLength = Math.sqrt(minorX * minorX + minorY * minorY + minorZ * minorZ);
            if (minorLength < 1.0E-6D) {
                minorX = Math.cos(angle);
                minorY = 0.0D;
                minorZ = Math.sin(angle);
                minorLength = Math.sqrt(minorX * minorX + minorZ * minorZ);
            }
            minorX /= minorLength;
            minorY /= minorLength;
            minorZ /= minorLength;

            double normalX = tangentY * minorZ - tangentZ * minorY;
            double normalY = tangentZ * minorX - tangentX * minorZ;
            double normalZ = tangentX * minorY - tangentY * minorX;
            double tilt = (i & 1) == 0 ? 0.48D : -0.48D;
            double cosTilt = Math.cos(tilt), sinTilt = Math.sin(tilt);
            double tiltedX = minorX * cosTilt + normalX * sinTilt;
            double tiltedY = minorY * cosTilt + normalY * sinTilt;
            double tiltedZ = minorZ * cosTilt + normalZ * sinTilt;
            minorX = tiltedX; minorY = tiltedY; minorZ = tiltedZ;
            normalX = tangentY * minorZ - tangentZ * minorY;
            normalY = tangentZ * minorX - tangentX * minorZ;
            normalZ = tangentX * minorY - tangentY * minorX;

            renderChainLink(centerX, centerY, centerZ,
                    tangentX, tangentY, tangentZ, minorX, minorY, minorZ,
                    normalX, normalY, normalZ, linkMajor, linkMinor, tubeRadius,
                    ovalSegments, tubeSegments, gold, alpha, time, i);
        }
    }

    /** Builds a small beveled oval ring from translucent, shaded 3D quads. */
    private static void renderChainLink(double cx, double cy, double cz,
                                        double tx, double ty, double tz,
                                        double mx, double my, double mz,
                                        double nx, double ny, double nz,
                                        double major, double minor, double tube,
                                        int ovalSegments, int tubeSegments, float[] gold,
                                        float alpha, double time, int linkIndex) {
        double sheen = time * 0.045D + linkIndex * 0.37D;
        for (int u = 0; u < ovalSegments; u++) {
            double u0 = Math.PI * 2.0D * u / ovalSegments;
            double u1 = Math.PI * 2.0D * (u + 1) / ovalSegments;
            for (int v = 0; v < tubeSegments; v++) {
                double v0 = Math.PI * 2.0D * v / tubeSegments;
                double v1 = Math.PI * 2.0D * (v + 1) / tubeSegments;
                double midV = (v0 + v1) * 0.5D;
                double highlight = Math.pow(Math.max(0.0D, Math.cos(midV - sheen)), 10.0D);
                double shade = Math.min(1.16D, 0.56D + 0.26D * (0.5D + 0.5D * Math.cos(midV))
                        + 0.30D * highlight);
                float red = clampColor((float) (gold[0] * shade + highlight * 0.08D));
                float green = clampColor((float) (gold[1] * shade + highlight * 0.055D));
                float blue = clampColor((float) (gold[2] * shade + highlight * 0.025D));
                GL11.glColor4f(red, green, blue, alpha);
                emitChainVertex(cx, cy, cz, tx, ty, tz, mx, my, mz, nx, ny, nz,
                        major, minor, tube, u0, v0);
                emitChainVertex(cx, cy, cz, tx, ty, tz, mx, my, mz, nx, ny, nz,
                        major, minor, tube, u1, v0);
                emitChainVertex(cx, cy, cz, tx, ty, tz, mx, my, mz, nx, ny, nz,
                        major, minor, tube, u1, v1);
                emitChainVertex(cx, cy, cz, tx, ty, tz, mx, my, mz, nx, ny, nz,
                        major, minor, tube, u0, v1);
            }
        }
    }

    private static void emitChainVertex(double cx, double cy, double cz,
                                        double tx, double ty, double tz,
                                        double mx, double my, double mz,
                                        double nx, double ny, double nz,
                                        double major, double minor, double tube,
                                        double u, double v) {
        double cosU = Math.cos(u), sinU = Math.sin(u);
        double cosV = Math.cos(v), sinV = Math.sin(v);
        double centerX = cx + tx * major * cosU + mx * minor * sinU;
        double centerY = cy + ty * major * cosU + my * minor * sinU;
        double centerZ = cz + tz * major * cosU + mz * minor * sinU;
        double outX = tx * (cosU / major) + mx * (sinU / minor);
        double outY = ty * (cosU / major) + my * (sinU / minor);
        double outZ = tz * (cosU / major) + mz * (sinU / minor);
        double outLength = Math.sqrt(outX * outX + outY * outY + outZ * outZ);
        if (outLength > 1.0E-8D) { outX /= outLength; outY /= outLength; outZ /= outLength; }
        GL11.glVertex3d(centerX + tube * (outX * cosV + nx * sinV),
                centerY + tube * (outY * cosV + ny * sinV),
                centerZ + tube * (outZ * cosV + nz * sinV));
    }

    private static float clampColor(float color) {
        return Math.max(0.0F, Math.min(1.0F, color));
    }

    private static void renderPotionPattern(String id, double r, double h, double phase, int segments, int quality) {
        if (id.contains("speed") || id.contains("haste")) {
            directionalTethers(r, h, phase);
        } else if (id.contains("poison") || id.contains("wither")) {
            spiral(r * 0.82D, h * 0.9D, phase, segments);
            crosshatch(r * 0.66D, h * 0.5D, phase, 5);
        } else if (id.contains("regeneration") || id.contains("instant_health") || id.contains("saturation")) {
            spiral(r * 0.6D, h, phase, segments);
            ring(r, h * 0.5D, segments, -phase);
        } else if (id.contains("strength") || id.contains("instant_damage")) {
            fractureLines(r, h, phase, quality);
        } else if (id.contains("slowness") || id.contains("mining_fatigue") || id.contains("weakness")) {
            runeSeal(r * 0.72D, 0.03D, phase, 5);
        } else if (id.contains("levitation") || id.contains("jump_boost")) {
            risingWisps(r, h, phase, segments);
        } else if (id.contains("resistance") || id.contains("absorption") || id.contains("health_boost")) {
            cage(r, h, phase, segments);
        } else if (id.contains("fire_resistance")) {
            cage(r * 1.08D, h, phase, segments);
            ring(r * 0.83D, h * 0.35D, segments, phase);
        } else if (id.contains("water_breathing")) {
            flowingWater(r, h, phase, segments);
        } else if (id.contains("blindness") || id.contains("bad_luck") || id.contains("unluck")) {
            crosshatch(r, h * 0.55D, phase, 6);
        } else if (id.contains("night_vision") || id.contains("luck")) {
            star(r, h * 0.55D, phase, 8);
        } else {
            ring(r, h * 0.48D, segments, phase);
            radialTicks(r * 0.78D, h * 0.48D, segments);
        }
    }

    private static void renderRestoreWave(int potency, double progress, double time, int segments) {
        double radius = Math.max(0.35D, Math.min(24.0D, (potency / 10.0D) * 24.0D * progress));
        ring(radius, 0.015D, segments, time * 0.012D);
        ring(radius * 0.86D, 0.025D, segments, -time * 0.009D);
        radialTicks(radius, 0.02D, segments);
    }

    private static float[] color(ChantVisualDefinition.Style style) {
        switch (style) {
            case FIRE: return new float[]{1.0F, 0.32F, 0.055F};
            case ICE: return new float[]{0.58F, 0.88F, 1.0F};
            case LIGHTNING: return new float[]{0.72F, 0.82F, 1.0F};
            case RESTORE: return new float[]{1.0F, 0.82F, 0.23F};
            case HEAL: return new float[]{0.35F, 1.0F, 0.46F};
            case CORROSION: return new float[]{0.75F, 0.37F, 0.11F};
            case NATURE: return new float[]{0.30F, 0.92F, 0.28F};
            case WATER: return new float[]{0.20F, 0.78F, 1.0F};
            case SPATIAL: return new float[]{0.84F, 0.54F, 1.0F};
            case TEMPORAL: return new float[]{0.83F, 0.90F, 1.0F};
            case SHIELD: return new float[]{1.0F, 0.77F, 0.24F};
            case REFLECT: return new float[]{0.72F, 0.94F, 1.0F};
            case VIOLET: return new float[]{0.69F, 0.43F, 0.94F};
            case EARTH: return new float[]{0.90F, 0.62F, 0.28F};
            case MATERIALIZE: return new float[]{1.0F, 0.86F, 0.36F};
            case DISSOLVE: return new float[]{0.82F, 0.88F, 1.0F};
            default: return ChantClientColor.components();
        }
    }

    private static void ring(double r, double y, int n, double phase) {
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i=0;i<n;i++) { double a=phase+Math.PI*2*i/n; GL11.glVertex3d(Math.cos(a)*r,y,Math.sin(a)*r); }
        GL11.glEnd();
    }
    private static void star(double r,double y,double phase,int points) {
        GL11.glBegin(GL11.GL_LINES);
        for(int i=0;i<points;i++) { double a=phase+Math.PI*2*i/points; GL11.glVertex3d(Math.cos(a)*r,y,Math.sin(a)*r); double b=phase+Math.PI*2*(i+points/2)/points; GL11.glVertex3d(Math.cos(b)*r,y,Math.sin(b)*r); }
        GL11.glEnd();
    }
    private static void verticalDiamond(double r,double h,double phase) {
        GL11.glBegin(GL11.GL_LINE_LOOP);
        GL11.glVertex3d(0,h,0); GL11.glVertex3d(Math.cos(phase)*r,h*0.52D,Math.sin(phase)*r);
        GL11.glVertex3d(0,0,0); GL11.glVertex3d(-Math.cos(phase)*r,h*0.52D,-Math.sin(phase)*r); GL11.glEnd();
    }
    private static void crystal(double r,double h,double phase) {
        for(int i=0;i<4;i++) verticalDiamond(r*(0.5D+i*0.16D),h,phase+i*Math.PI/4);
        ring(r*0.8D, h*0.25D, 12, phase);
    }
    private static void cage(double r,double h,double phase,int n) {
        ring(r,0.04D,n,phase); ring(r,h*0.5D,n,-phase); ring(r,h-0.04D,n,phase);
        for(int i=0;i<6;i++) { double a=phase+Math.PI*2*i/6; line(Math.cos(a)*r,0,Math.sin(a)*r,Math.cos(a+0.35D)*r,h,Math.sin(a+0.35D)*r); }
    }
    private static void jaggedRing(double r,double h,double phase,float[] c,float alpha) {
        GL11.glBegin(GL11.GL_LINE_STRIP);
        for(int i=0;i<=24;i++) { double a=phase+Math.PI*2*i/24; double k=(i%2==0?1.0D:0.68D); GL11.glVertex3d(Math.cos(a)*r*k,h*0.5D+Math.sin(i*1.7D)*0.08D,Math.sin(a)*r*k); }
        GL11.glEnd();
    }
    private static void spiral(double r,double h,double phase,int segments) {
        GL11.glBegin(GL11.GL_LINE_STRIP);
        for(int i=0;i<=segments*2;i++) { double t=(double)i/(segments*2), a=phase+t*Math.PI*4; GL11.glVertex3d(Math.cos(a)*r,0.03D+t*h,Math.sin(a)*r); }
        GL11.glEnd();
    }
    private static void leaf(double r,double h,double phase) {
        double a=phase; double y=h*(0.35D+(Math.sin(phase)+1)*0.2D); double x=Math.cos(a)*r, z=Math.sin(a)*r;
        line(x,y,z,Math.cos(a+0.35D)*r*1.25D,y+0.12D,Math.sin(a+0.35D)*r*1.25D);
        line(x,y,z,Math.cos(a-0.35D)*r*1.25D,y-0.04D,Math.sin(a-0.35D)*r*1.25D);
    }
    private static void crosshatch(double r,double y,double phase,int n) {
        GL11.glBegin(GL11.GL_LINES);
        for(int i=0;i<n;i++) { double a=phase+Math.PI*i/n; GL11.glVertex3d(Math.cos(a)*r,y-0.14D,Math.sin(a)*r); GL11.glVertex3d(-Math.cos(a)*r,y+0.14D,-Math.sin(a)*r); }
        GL11.glEnd();
    }
    private static void radialTicks(double r,double y,int n) {
        GL11.glBegin(GL11.GL_LINES);
        for(int i=0;i<n;i+=Math.max(1,n/12)) { double a=Math.PI*2*i/n; GL11.glVertex3d(Math.cos(a)*r,y,Math.sin(a)*r); GL11.glVertex3d(Math.cos(a)*r*1.12D,y,Math.sin(a)*r*1.12D); }
        GL11.glEnd();
    }
    private static void orbitingFragments(double r, double y, double phase, int quality) {
        int count = quality <= 1 ? 3 : 5;
        for (int i = 0; i < count; i++) {
            double a = phase + Math.PI * 2.0D * i / count;
            double x = Math.cos(a) * r, z = Math.sin(a) * r;
            GL11.glBegin(GL11.GL_LINE_LOOP);
            GL11.glVertex3d(x, y, z);
            GL11.glVertex3d(x * 0.88D, y + 0.11D, z * 0.88D);
            GL11.glVertex3d(x, y + 0.22D, z);
            GL11.glVertex3d(x * 1.12D, y + 0.11D, z * 1.12D);
            GL11.glEnd();
        }
    }
    private static void scanWave(double r, double y, double phase, String id) {
        double pulse = 0.72D + 0.28D * (0.5D + 0.5D * Math.sin(phase * 2.0D));
        ring(r * pulse, y, 24, phase);
        ring(r * pulse * 0.68D, y + 0.16D, 20, -phase);
        if ("telepathy".equals(id)) radialTicks(r * pulse, y, 24);
        else if ("sense".equals(id)) {
            for (int i = 0; i < 4; i++) {
                double a = phase * 0.35D + Math.PI * i / 2.0D;
                line(Math.cos(a) * r * 0.3D, y, Math.sin(a) * r * 0.3D,
                        Math.cos(a) * r * pulse, y + 0.28D, Math.sin(a) * r * pulse);
            }
        } else star(r * 0.32D, y + 0.22D, phase, 4);
    }
    private static void flameLicks(double r, double h, double phase, int quality) {
        int count = quality < 2 ? 4 : 7;
        for (int i = 0; i < count; i++) {
            double a = phase + Math.PI * 2.0D * i / count;
            double x = Math.cos(a), z = Math.sin(a);
            GL11.glBegin(GL11.GL_LINE_STRIP);
            GL11.glVertex3d(x * r * 0.55D, 0.04D, z * r * 0.55D);
            GL11.glVertex3d(x * r * 0.92D, h * 0.28D, z * r * 0.92D);
            GL11.glVertex3d(x * r * 0.72D, h * 0.5D, z * r * 0.72D);
            GL11.glVertex3d(x * r * (0.9D + 0.08D * Math.sin(phase + i)), h * 0.72D, z * r * 0.9D);
            GL11.glVertex3d(x * r * 0.6D, h * (0.82D + 0.08D * Math.sin(phase + i)), z * r * 0.6D);
            GL11.glEnd();
        }
    }
    private static void shockwave(double r, double y, double phase, int segments) {
        ring(r, y, segments, phase);
        ring(r * 0.76D, y + 0.08D, segments, phase + 0.4D);
        GL11.glBegin(GL11.GL_LINES);
        for (int i = 0; i < 8; i++) {
            double a = phase + Math.PI * 2.0D * i / 8.0D;
            GL11.glVertex3d(Math.cos(a) * r * 0.82D, y, Math.sin(a) * r * 0.82D);
            GL11.glVertex3d(Math.cos(a) * r * 1.45D, y + 0.06D, Math.sin(a) * r * 1.45D);
        }
        GL11.glEnd();
    }
    private static void lightningArcs(double r, double h, double phase, int quality) {
        int count = quality < 2 ? 3 : 5;
        for (int i = 0; i < count; i++) {
            double a = phase + Math.PI * 2.0D * i / count;
            double dx = Math.cos(a), dz = Math.sin(a);
            GL11.glBegin(GL11.GL_LINE_STRIP);
            GL11.glVertex3d(dx * r * 0.75D, h * 0.92D, dz * r * 0.75D);
            for (int j = 1; j < 6; j++) {
                double f = j / 6.0D;
                double side = (j % 2 == 0 ? 1.0D : -1.0D) * r * 0.11D;
                GL11.glVertex3d(dx * r * (0.75D - f * 0.45D) - dz * side,
                        h * (0.92D - f * 0.82D), dz * r * (0.75D - f * 0.45D) + dx * side);
            }
            GL11.glVertex3d(dx * r * 0.3D, h * 0.08D, dz * r * 0.3D);
            GL11.glEnd();
        }
    }
    private static void clockwork(double r, double y, double phase, int segments) {
        ring(r, y, segments, phase * 0.22D);
        ring(r * 0.75D, y + 0.015D, segments, -phase * 0.3D);
        radialTicks(r * 0.88D, y, segments);
        line(0, y, 0, Math.cos(phase) * r * 0.48D, y, Math.sin(phase) * r * 0.48D);
        line(0, y, 0, Math.cos(phase * 0.23D + 1.2D) * r * 0.28D, y + 0.03D,
                Math.sin(phase * 0.23D + 1.2D) * r * 0.28D);
    }
    private static void cloudBands(double r, double y, double phase, int segments) {
        ring(r, y + 0.13D, segments, phase * 0.35D);
        ring(r * 0.82D, y + 0.22D, segments, -phase * 0.22D);
        for (int i = 0; i < 5; i++) {
            double a = phase * 0.1D + Math.PI * 2.0D * i / 5.0D;
            double cx = Math.cos(a) * r * 0.62D, cz = Math.sin(a) * r * 0.62D;
            ring(r * 0.24D, y + 0.18D, 8, phase + i);
            line(cx - r * 0.13D, y + 0.18D, cz, cx + r * 0.13D, y + 0.18D, cz);
        }
    }
    private static void runeSeal(double r, double y, double phase, int points) {
        ring(r, y, Math.max(12, points * 4), phase);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < points; i++) {
            double a = phase + Math.PI * 2.0D * i / points;
            GL11.glVertex3d(Math.cos(a) * r, y + 0.01D, Math.sin(a) * r);
        }
        GL11.glEnd();
        star(r * 0.56D, y + 0.02D, -phase * 0.7D, Math.max(3, points / 2));
    }
    private static void contractionWave(double r, double y, double phase, boolean inward) {
        for (int i = 0; i < 4; i++) {
            double a = phase + Math.PI * i / 2.0D;
            double direction = inward ? -1.0D : 1.0D;
            double x = Math.cos(a), z = Math.sin(a);
            double outer = r * 1.2D, inner = r * 0.58D;
            double from = inward ? outer : inner, to = inward ? inner : outer;
            line(x * from, y, z * from, x * to, y + 0.04D * direction, z * to);
        }
    }
    private static void mirrorArcs(double r, double h, double phase, int segments) {
        cage(r, h, phase, segments);
        for (int i = 0; i < 3; i++) {
            double a = phase + Math.PI * i / 3.0D;
            line(Math.cos(a) * r, h * 0.15D, Math.sin(a) * r,
                    -Math.cos(a) * r, h * 0.85D, -Math.sin(a) * r);
        }
    }
    private static void barrierPanels(double r, double h, double phase) {
        for (int i = 0; i < 4; i++) {
            double a = phase + Math.PI * i / 2.0D;
            double x = Math.cos(a) * r, z = Math.sin(a) * r;
            GL11.glBegin(GL11.GL_LINE_LOOP);
            GL11.glVertex3d(x, 0.08D, z);
            GL11.glVertex3d(x * 0.72D, h * 0.5D, z * 0.72D);
            GL11.glVertex3d(x, h - 0.08D, z);
            GL11.glVertex3d(x * 1.28D, h * 0.5D, z * 1.28D);
            GL11.glEnd();
        }
        ring(r * 1.15D, 0.05D, 12, phase);
        ring(r * 1.15D, h - 0.05D, 12, phase);
    }
    private static void repairFractures(double r, double h, double phase, int quality) {
        int branches = quality < 2 ? 3 : 6;
        for (int i = 0; i < branches; i++) {
            double a = phase * 0.15D + Math.PI * 2.0D * i / branches;
            double dx = Math.cos(a), dz = Math.sin(a);
            GL11.glBegin(GL11.GL_LINE_STRIP);
            GL11.glVertex3d(dx * r * 1.2D, h * 0.18D, dz * r * 1.2D);
            GL11.glVertex3d(dx * r * 0.45D - dz * r * 0.16D, h * 0.37D, dz * r * 0.45D + dx * r * 0.16D);
            GL11.glVertex3d(dx * r * 0.2D, h * 0.55D, dz * r * 0.2D);
            GL11.glVertex3d(-dx * r * 0.42D - dz * r * 0.12D, h * 0.72D, -dz * r * 0.42D + dx * r * 0.12D);
            GL11.glVertex3d(-dx * r * 0.92D, h * 0.88D, -dz * r * 0.92D);
            GL11.glEnd();
        }
        ring(r * (0.6D + 0.12D * Math.sin(phase)), h * 0.5D, 16, -phase);
    }
    private static void materializeFrame(double r, double h, double phase) {
        for (int i = 0; i < 4; i++) {
            double a = phase + Math.PI * i / 2.0D;
            double x = Math.cos(a), z = Math.sin(a);
            line(x * r * 1.4D, h * 0.5D, z * r * 1.4D, x * r * 0.55D, h * 0.5D, z * r * 0.55D);
            line(x * r * 0.55D, h * 0.5D, z * r * 0.55D, x * r * 0.55D, h * 0.5D + 0.32D, z * r * 0.55D);
        }
        cage(r * 0.58D, h * 0.65D, -phase, 8);
    }
    private static void dissolveFragments(double r, double h, double phase, int quality) {
        int count = quality < 2 ? 4 : 7;
        for (int i = 0; i < count; i++) {
            double a = phase + Math.PI * 2.0D * i / count;
            double x = Math.cos(a), z = Math.sin(a);
            line(x * r * 0.2D, h * 0.45D, z * r * 0.2D, x * r * 1.25D, h * (0.25D + 0.1D * Math.sin(phase + i)), z * r * 1.25D);
            line(x * r * 0.2D, h * 0.55D, z * r * 0.2D, x * r * 0.86D, h * 0.92D, z * r * 0.86D);
        }
    }
    private static void fractureLines(double r, double h, double phase, int quality) {
        int count = quality < 2 ? 3 : 6;
        for (int i = 0; i < count; i++) {
            double a = phase * 0.2D + Math.PI * 2.0D * i / count;
            double x = Math.cos(a), z = Math.sin(a);
            GL11.glBegin(GL11.GL_LINE_STRIP);
            GL11.glVertex3d(-x * r, h * 0.75D, -z * r);
            GL11.glVertex3d(-x * r * 0.36D, h * 0.57D, -z * r * 0.36D);
            GL11.glVertex3d(x * r * 0.16D, h * 0.62D, z * r * 0.16D);
            GL11.glVertex3d(x * r * 0.34D, h * 0.4D, z * r * 0.34D);
            GL11.glVertex3d(x * r, h * 0.25D, z * r);
            GL11.glEnd();
        }
    }
    private static void directionalTethers(double r, double h, double phase) {
        for (int i = 0; i < 4; i++) {
            double a = phase + Math.PI * i / 2.0D;
            double x = Math.cos(a), z = Math.sin(a), y = h * (0.25D + i * 0.14D);
            line(x * r * 0.45D, y, z * r * 0.45D, x * r * 1.45D, y + 0.08D, z * r * 1.45D);
            line(x * r * 1.45D, y + 0.08D, z * r * 1.45D,
                    x * r * 1.19D - z * r * 0.1D, y + 0.08D, z * r * 1.19D + x * r * 0.1D);
        }
    }
    private static void risingWisps(double r, double h, double phase, int segments) {
        for (int i = 0; i < 3; i++) spiral(r * (0.48D + i * 0.2D), h, phase + i * 2.1D, segments);
    }
    private static void colorWave(double r, double h, double phase, int segments) {
        ring(r * (0.68D + 0.32D * (0.5D + 0.5D * Math.sin(phase * 1.5D))), h * 0.52D, segments, phase);
        ring(r * 0.84D, h * 0.38D, segments, -phase * 0.65D);
    }
    private static void flowingWater(double r, double h, double phase, int segments) {
        for (int band = 0; band < 3; band++) {
            GL11.glBegin(GL11.GL_LINE_STRIP);
            for (int i = 0; i <= segments; i++) {
                double a = Math.PI * 2.0D * i / segments + phase * (band % 2 == 0 ? 0.3D : -0.3D);
                double y = h * (0.25D + band * 0.2D) + 0.08D * Math.sin(a * 3.0D + phase);
                GL11.glVertex3d(Math.cos(a) * r * (0.8D + band * 0.08D), y, Math.sin(a) * r * (0.8D + band * 0.08D));
            }
            GL11.glEnd();
        }
    }
    private static void morphingVeil(double r, double h, double phase, int segments) {
        ring(r * (1.0D + 0.08D * Math.sin(phase)), h * 0.22D, segments, phase);
        ring(r * (1.0D - 0.08D * Math.sin(phase)), h * 0.78D, segments, -phase);
        verticalDiamond(r * (1.0D + 0.12D * Math.sin(phase)), h, phase);
    }
    private static void spatialBrackets(double r, double h, double phase) {
        for (int i = 0; i < 4; i++) {
            double a = phase * 0.15D + Math.PI * i / 2.0D;
            double x = Math.cos(a), z = Math.sin(a);
            line(x * r * 0.8D, h * 0.25D, z * r * 0.8D, x * r * 1.2D, h * 0.25D, z * r * 1.2D);
            line(x * r * 0.8D, h * 0.75D, z * r * 0.8D, x * r * 1.2D, h * 0.75D, z * r * 1.2D);
            line(x * r * 1.2D, h * 0.25D, z * r * 1.2D, x * r * 1.2D, h * 0.38D, z * r * 1.2D);
            line(x * r * 1.2D, h * 0.62D, z * r * 1.2D, x * r * 1.2D, h * 0.75D, z * r * 1.2D);
        }
    }
    private static void line(double x1,double y1,double z1,double x2,double y2,double z2) {
        GL11.glBegin(GL11.GL_LINES); GL11.glVertex3d(x1,y1,z1); GL11.glVertex3d(x2,y2,z2); GL11.glEnd();
    }
    private static void edge(double x1,double y1,double z1,double x2,double y2,double z2) {
        GL11.glVertex3d(x1,y1,z1); GL11.glVertex3d(x2,y2,z2);
    }

    private static final class GLState {
        final boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        final boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        final boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        final boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final boolean alpha = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        final boolean texture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        final boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        final int depthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
        final int alphaFunc = GL11.glGetInteger(GL11.GL_ALPHA_TEST_FUNC);
        final float alphaRef = GL11.glGetFloat(GL11.GL_ALPHA_TEST_REF);
        final FloatBuffer currentColor = BufferUtils.createFloatBuffer(16);
        final int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        final int dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        final int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        final int dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        final int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        final float lineWidth = GL11.glGetFloat(GL11.GL_LINE_WIDTH);
        final int textureBinding;

        GLState() {
            GL11.glGetFloat(GL11.GL_CURRENT_COLOR, currentColor);
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
            int binding;
            try { binding = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D); }
            finally { GlStateManager.setActiveTexture(activeTexture); }
            textureBinding = binding;
        }

        void restore() {
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GlStateManager.bindTexture(textureBinding);
            GlStateManager.setActiveTexture(activeTexture);
            GlStateManager.depthFunc(depthFunc);
            GlStateManager.depthMask(depthMask);
            GlStateManager.alphaFunc(alphaFunc, alphaRef);
            GlStateManager.tryBlendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            GlStateManager.glLineWidth(lineWidth);
            if (blend) GlStateManager.enableBlend(); else GlStateManager.disableBlend();
            if (depth) GlStateManager.enableDepth(); else GlStateManager.disableDepth();
            if (lighting) GlStateManager.enableLighting(); else GlStateManager.disableLighting();
            if (cull) GlStateManager.enableCull(); else GlStateManager.disableCull();
            if (alpha) GlStateManager.enableAlpha(); else GlStateManager.disableAlpha();
            if (texture) GlStateManager.enableTexture2D(); else GlStateManager.disableTexture2D();
            GlStateManager.color(currentColor.get(0), currentColor.get(1), currentColor.get(2), currentColor.get(3));
        }
    }
}
