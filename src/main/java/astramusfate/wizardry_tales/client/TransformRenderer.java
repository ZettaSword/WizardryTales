package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.chanting.ChantPower;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;

import java.util.HashMap;
import java.util.Map;
import java.lang.reflect.Method;

/** Client-only temporary mob appearance for the transform chant. */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID, value = Side.CLIENT)
public final class TransformRenderer {
    private static final Map<Integer, Appearance> ACTIVE = new HashMap<>();
    private static final Map<Integer, EntityLivingBase> MODELS = new HashMap<>();
    private static boolean emittingFormFootstep;

    private TransformRenderer() {}

    public static void setTransform(int entityId, String mobId, int duration,
                                    float originalWidth, float originalHeight) {
        setTransform(entityId, mobId, duration, originalWidth, originalHeight, -1.0F);
    }

    public static void setTransform(int entityId, String mobId, int duration,
                                    float originalWidth, float originalHeight, float synchronizedEyeHeight) {
        Minecraft minecraft = Minecraft.getMinecraft();
        Entity entity = minecraft.world == null ? null : minecraft.world.getEntityByID(entityId);
        if (duration <= 0) {
            Appearance previous = ACTIVE.remove(entityId);
            MODELS.remove(entityId);
            if (entity instanceof EntityLivingBase && previous != null) {
                ChantPower.setEntityDimensions((EntityLivingBase) entity,
                        originalWidth > 0 ? originalWidth : previous.originalWidth,
                        originalHeight > 0 ? originalHeight : previous.originalHeight);
                if (entity instanceof EntityPlayer) {
                    ((EntityPlayer) entity).eyeHeight = synchronizedEyeHeight > 0
                            ? synchronizedEyeHeight : previous.originalEyeHeight;
                }
            } else if (entity instanceof EntityLivingBase && originalWidth > 0 && originalHeight > 0) {
                ChantPower.setEntityDimensions((EntityLivingBase) entity, originalWidth, originalHeight);
                if (entity instanceof EntityPlayer && synchronizedEyeHeight > 0) {
                    ((EntityPlayer) entity).eyeHeight = synchronizedEyeHeight;
                }
            }
            return;
        }
        long now = minecraft.world == null ? 0 : minecraft.world.getTotalWorldTime();
        Appearance old = ACTIVE.get(entityId);
        float baseWidth = old != null ? old.originalWidth
                : originalWidth > 0 ? originalWidth : entity == null ? 0.6F : entity.width;
        float baseHeight = old != null ? old.originalHeight
                : originalHeight > 0 ? originalHeight : entity == null ? 1.8F : entity.height;
        float originalEyeHeight = synchronizedEyeHeight > 0 ? synchronizedEyeHeight
                : old != null ? old.originalEyeHeight
                : entity instanceof EntityPlayer ? ((EntityPlayer) entity).eyeHeight : 1.62F;
        Appearance appearance = new Appearance(mobId, now + duration, now + 100L,
                baseWidth, baseHeight, originalEyeHeight);
        if (old != null) appearance.activeFootstep = old.activeFootstep;
        appearance.lastX = entity == null ? 0.0D : entity.posX;
        appearance.lastZ = entity == null ? 0.0D : entity.posZ;
        appearance.hasPosition = entity != null;
        ACTIVE.put(entityId, appearance);
        MODELS.remove(entityId);
        if (entity instanceof EntityLivingBase) {
            try {
                EntityLivingBase model = getOrCreateModel(entityId, appearance);
                if (model != null) {
                    if (entity instanceof EntityPlayer) ((EntityPlayer) entity).eyeHeight = model.getEyeHeight();
                    if (entity instanceof EntityPlayer && !MuteVisualHandler.isMuted(entity)) {
                        SoundEvent formSound = invokeAmbientSound(model);
                        if (formSound != null) {
                            minecraft.getSoundHandler().playSound(new PositionedSoundRecord(formSound,
                                    SoundCategory.NEUTRAL, 1.0F, 1.0F, (float) entity.posX,
                                    (float) entity.posY, (float) entity.posZ));
                        }
                    }
                }
            } catch (RuntimeException exception) {
                WizardryTales.log.debug("Could not create the transformed client model", exception);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void syncTransformedEntityDimensions(LivingEvent.LivingUpdateEvent event) {
        applyClientDimensions(event.getEntityLiving());
    }

    private static void applyClientDimensions(EntityLivingBase entity) {
        Appearance appearance = ACTIVE.get(entity.getEntityId());
        if (appearance == null) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.world == null || minecraft.world.getTotalWorldTime() >= appearance.expires) {
            clearTransform(entity.getEntityId(), entity);
            return;
        }
        // Collision size stays player-sized while the rendered appearance changes.
        EntityLivingBase model = getOrCreateModel(entity.getEntityId(), appearance);
        if (model == null) return;
        model.setPositionAndRotation(entity.posX, entity.posY, entity.posZ,
                entity.rotationYaw, entity.rotationPitch);
        model.onGround = entity.onGround;
        model.ticksExisted = entity.ticksExisted;
        if (entity instanceof EntityPlayer) {
            ((EntityPlayer) entity).eyeHeight = model.getEyeHeight();
            playTransformedAmbient((EntityPlayer) entity, appearance, minecraft);
        }
        playTransformedFootsteps(entity, model, appearance, minecraft);
    }

    private static SoundEvent invokeAmbientSound(EntityLivingBase model) {
        for (Class<?> type = model.getClass(); type != null; type = type.getSuperclass()) {
            for (String name : new String[]{"getAmbientSound", "func_184639_G"}) {
                try {
                    Method method = type.getDeclaredMethod(name);
                    method.setAccessible(true);
                    Object result = method.invoke(model);
                    if (result instanceof SoundEvent) return (SoundEvent) result;
                } catch (NoSuchMethodException ignored) {
                    // Search mapped and SRG names up the entity class hierarchy.
                } catch (Exception exception) {
                    return null;
                }
            }
        }
        return null;
    }

    private static void playTransformedAmbient(EntityPlayer player, Appearance appearance, Minecraft minecraft) {
        long now = minecraft.world.getTotalWorldTime();
        if (now < appearance.nextAmbientSound || MuteVisualHandler.isMuted(player)) return;
        appearance.nextAmbientSound = now + 80L + minecraft.world.rand.nextInt(81);
        try {
            EntityLivingBase model = getOrCreateModel(player.getEntityId(), appearance);
            SoundEvent sound = model == null ? null : invokeAmbientSound(model);
            if (sound != null) {
                minecraft.getSoundHandler().playSound(new PositionedSoundRecord(sound,
                        SoundCategory.NEUTRAL, 1.0F, 1.0F, (float) player.posX,
                        (float) player.posY, (float) player.posZ));
            }
        } catch (RuntimeException exception) {
            WizardryTales.log.debug("Could not play transformed form ambience", exception);
        }
    }

    private static void playTransformedFootsteps(EntityLivingBase entity, EntityLivingBase model,
                                                 Appearance appearance, Minecraft minecraft) {
        if (!appearance.hasPosition) {
            appearance.lastX = entity.posX;
            appearance.lastZ = entity.posZ;
            appearance.hasPosition = true;
            return;
        }
        double dx = entity.posX - appearance.lastX;
        double dz = entity.posZ - appearance.lastZ;
        appearance.lastX = entity.posX;
        appearance.lastZ = entity.posZ;
        if (!entity.onGround || entity.isRiding()
                || entity.isInsideOfMaterial(net.minecraft.block.material.Material.WATER)
                || entity.isInsideOfMaterial(net.minecraft.block.material.Material.LAVA)) {
            appearance.distanceSinceStep = 0.0D;
            return;
        }
        appearance.distanceSinceStep += Math.sqrt(dx * dx + dz * dz);
        // Vanilla advances an entity's step threshold in roughly one-and-two-thirds
        // blocks of horizontal travel. The old form-width-based threshold was much
        // shorter and made transformed footsteps sound like a rapid loop.
        double stepLength = 1.67D;
        if (appearance.distanceSinceStep < stepLength || MuteVisualHandler.isMuted(entity)) return;
        appearance.distanceSinceStep -= stepLength;
        if (appearance.distanceSinceStep > stepLength * 2.0D) appearance.distanceSinceStep = stepLength;

        BlockPos stepPos = new BlockPos(entity.posX, entity.posY - 0.2D, entity.posZ);
        IBlockState state = entity.world.getBlockState(stepPos);
        if (state.getMaterial().isLiquid() || state.getBlock().isAir(state, entity.world, stepPos)) {
            stepPos = stepPos.down();
            state = entity.world.getBlockState(stepPos);
        }
        if (state.getMaterial().isLiquid() || state.getBlock().isAir(state, entity.world, stepPos)) return;

        SoundEvent stepSound = formSound(model, appearance, "step");
        // Most vanilla forms inherit block footsteps. Let those original sounds play;
        // only add a form-specific step when that sound is registered.
        if (stepSound == null) return;
        if (appearance.activeFootstep != null
                && minecraft.getSoundHandler().isSoundPlaying(appearance.activeFootstep)) return;
        boolean previous = emittingFormFootstep;
        emittingFormFootstep = true;
        try {
            ISound footstep = new PositionedSoundRecord(stepSound, model.getSoundCategory(),
                    0.15F, 1.0F, (float) entity.posX, (float) entity.posY, (float) entity.posZ);
            appearance.activeFootstep = footstep;
            minecraft.getSoundHandler().playSound(footstep);
        } finally {
            emittingFormFootstep = previous;
        }
    }

    private static Method findStepSoundMethod(Class<?> entityClass) {
        for (Class<?> type = entityClass; type != null; type = type.getSuperclass()) {
            for (String name : new String[]{"playStepSound", "func_180429_a"}) {
                try {
                    Method method = type.getDeclaredMethod(name, BlockPos.class, Block.class);
                    method.setAccessible(true);
                    return method;
                } catch (NoSuchMethodException ignored) {
                    // Search mapped and SRG names up the entity class hierarchy.
                }
            }
        }
        return null;
    }

    /** Routes positional player sounds through the transformed form's own sound methods. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void replaceTransformedSounds(PlaySoundEvent event) {
        if (emittingFormFootstep) return;
        net.minecraft.client.audio.ISound sound = event.getResultSound();
        Minecraft minecraft = Minecraft.getMinecraft();
        if (sound == null || minecraft.world == null || sound.getSoundLocation() == null) return;
        String path = sound.getSoundLocation().getResourcePath();
        boolean step = sound.getCategory() == SoundCategory.BLOCKS
                && path.startsWith("block.") && path.endsWith(".step");
        String kind = path.startsWith("entity.player.attack.") ? "attack"
                : "entity.player.hurt".equals(path) ? "hurt"
                : "entity.player.death".equals(path) ? "death" : null;
        if (!step && kind == null) return;
        double x = sound.getXPosF(), y = sound.getYPosF(), z = sound.getZPosF();
        long now = minecraft.world.getTotalWorldTime();
        EntityLivingBase subject = null;
        Appearance appearance = null;
        EntityPlayer localPlayer = minecraft.player;
        if (localPlayer != null) {
            Appearance localAppearance = ACTIVE.get(localPlayer.getEntityId());
            if (localAppearance != null && localAppearance.expires > now) {
                subject = localPlayer;
                appearance = localAppearance;
            }
        }
        if (subject == null) {
            double nearest = 64.0D;
            for (Map.Entry<Integer, Appearance> entry : ACTIVE.entrySet()) {
                if (entry.getValue().expires <= now) continue;
                Entity candidate = minecraft.world.getEntityByID(entry.getKey());
                if (!(candidate instanceof EntityLivingBase)) continue;
                double dx = candidate.posX - x, dy = candidate.posY - y, dz = candidate.posZ - z;
                double distance = dx * dx + dy * dy + dz * dz;
                if (distance < nearest) {
                    nearest = distance;
                    subject = (EntityLivingBase) candidate;
                    appearance = entry.getValue();
                }
            }
        }
        if (subject == null || appearance == null) return;
        if (step) {
            EntityLivingBase model = getOrCreateModel(subject.getEntityId(), appearance);
            // Cancel vanilla player footfalls only when a distinct form sound replaces them.
            if (model != null && formSound(model, appearance, "step") != null) {
                event.setResultSound(null);
            }
            return;
        }
        EntityLivingBase model = getOrCreateModel(subject.getEntityId(), appearance);
        if (model == null) return;
        model.setPositionAndRotation(subject.posX, subject.posY, subject.posZ,
                subject.rotationYaw, subject.rotationPitch);
        SoundEvent formSound = formSound(model, appearance, kind);
        if (formSound != null) event.setResultSound(formRecord(formSound, model, sound));
    }

    private static SoundEvent formSound(EntityLivingBase model, Appearance appearance, String kind) {
        String[] names;
        if ("hurt".equals(kind)) names = new String[]{"getHurtSound", "func_184601_bQ"};
        else if ("death".equals(kind)) names = new String[]{"getDeathSound", "func_184615_bR"};
        else if ("step".equals(kind)) names = new String[]{"getStepSound"};
        else names = new String[]{"getAttackSound", "getAttackingSound"};
        for (Class<?> type = model.getClass(); type != null; type = type.getSuperclass()) {
            for (String name : names) {
                try {
                    Method method = "hurt".equals(kind)
                            ? type.getDeclaredMethod(name, net.minecraft.util.DamageSource.class)
                            : type.getDeclaredMethod(name);
                    method.setAccessible(true);
                    Object value = "hurt".equals(kind)
                            ? method.invoke(model, net.minecraft.util.DamageSource.GENERIC) : method.invoke(model);
                    if (value instanceof SoundEvent) return (SoundEvent) value;
                } catch (NoSuchMethodException ignored) {
                    // Search mapped and SRG names up the entity hierarchy.
                } catch (Exception exception) {
                    return null;
                }
            }
        }
        if (!"attack".equals(kind) && !"step".equals(kind)) return null;

        ResourceLocation id = new ResourceLocation(appearance.mobId);
        String path = id.getResourcePath();
        String simpleName = model.getClass().getSimpleName();
        if (simpleName.startsWith("Entity")) simpleName = simpleName.substring("Entity".length());
        String[] candidates = {
                "entity." + path + "." + kind,
                "entity." + path.replace("_", "") + "." + kind,
                "entity." + simpleName.toLowerCase(java.util.Locale.ROOT) + "." + kind
        };
        for (String candidate : candidates) {
            ResourceLocation soundId = new ResourceLocation(id.getResourceDomain(), candidate);
            SoundEvent registered = SoundEvent.REGISTRY.getObject(soundId);
            if (registered != null && soundId.equals(SoundEvent.REGISTRY.getNameForObject(registered))) {
                return registered;
            }
        }
        return null;
    }

    private static net.minecraft.client.audio.ISound formRecord(SoundEvent sound, EntityLivingBase model,
                                                                 net.minecraft.client.audio.ISound original) {
        return new PositionedSoundRecord(sound, model.getSoundCategory(), original.getVolume(), original.getPitch(),
                original.getXPosF(), original.getYPosF(), original.getZPosF());
    }

    private static void clearTransform(int entityId, EntityLivingBase entity) {
        Appearance previous = ACTIVE.remove(entityId);
        MODELS.remove(entityId);
        if (previous != null) {
            ChantPower.setEntityDimensions(entity, previous.originalWidth, previous.originalHeight);
            if (entity instanceof EntityPlayer) {
                ((EntityPlayer) entity).eyeHeight = previous.originalEyeHeight;
            }
        }
    }

    @SubscribeEvent
    public static void render(RenderLivingEvent.Pre<?> event) {
        EntityLivingBase original = event.getEntity();
        Appearance appearance = ACTIVE.get(original.getEntityId());
        if (appearance == null) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.world == null || minecraft.world.getTotalWorldTime() >= appearance.expires) {
            clearTransform(original.getEntityId(), original);
            return;
        }
        try {
            EntityLivingBase model = getOrCreateModel(original.getEntityId(), appearance);
            if (model == null) return;
            model.setPositionAndRotation(original.posX, original.posY, original.posZ,
                    original.rotationYaw, original.rotationPitch);
            model.prevPosX = original.prevPosX;
            model.prevPosY = original.prevPosY;
            model.prevPosZ = original.prevPosZ;
            model.lastTickPosX = original.lastTickPosX;
            model.lastTickPosY = original.lastTickPosY;
            model.lastTickPosZ = original.lastTickPosZ;
            model.rotationYaw = original.rotationYaw;
            model.prevRotationYaw = original.prevRotationYaw;
            model.rotationPitch = original.rotationPitch;
            model.prevRotationPitch = original.prevRotationPitch;
            model.rotationYawHead = original.rotationYawHead;
            model.prevRotationYawHead = original.prevRotationYawHead;
            model.renderYawOffset = original.renderYawOffset;
            model.prevRenderYawOffset = original.prevRenderYawOffset;
            model.motionX = original.motionX;
            model.motionY = original.motionY;
            model.motionZ = original.motionZ;
            model.onGround = original.onGround;
            model.ticksExisted = original.ticksExisted;
            model.limbSwing = original.limbSwing;
            model.limbSwingAmount = original.limbSwingAmount;
            model.prevLimbSwingAmount = original.prevLimbSwingAmount;
            if (model instanceof EntityBat) ((EntityBat) model).setIsBatHanging(false);
            if (model instanceof EntityChicken) {
                EntityChicken chicken = (EntityChicken) model;
                chicken.wingRotation = original.ticksExisted * 0.8F;
                chicken.wingRotDelta = original.onGround ? 0.1F : 0.45F;
            }
            event.setCanceled(true);
            minecraft.getRenderManager().renderEntity(model, event.getX(), event.getY(), event.getZ(),
                    original.rotationYaw, event.getPartialRenderTick(), false);
        } catch (RuntimeException exception) {
            clearTransform(original.getEntityId(), original);
            WizardryTales.log.warn("Could not render transformed entity", exception);
        }
    }

    private static EntityLivingBase getOrCreateModel(int entityId, Appearance appearance) {
        EntityLivingBase model = MODELS.get(entityId);
        if (model != null) return model;
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.world == null) return null;
        EntityEntry entry = ForgeRegistries.ENTITIES.getValue(new ResourceLocation(appearance.mobId));
        if (entry == null) return null;
        Entity entity = entry.newInstance(minecraft.world);
        if (!(entity instanceof EntityLivingBase)) return null;
        model = (EntityLivingBase) entity;
        MODELS.put(entityId, model);
        return model;
    }

    private static final class Appearance {
        final String mobId;
        final long expires;
        long nextAmbientSound;
        final float originalWidth;
        final float originalHeight;
        final float originalEyeHeight;
        double lastX;
        double lastZ;
        double distanceSinceStep;
        ISound activeFootstep;
        boolean hasPosition = true;
        Appearance(String mobId, long expires, long nextAmbientSound, float originalWidth, float originalHeight,
                   float originalEyeHeight) {
            this.mobId = mobId;
            this.expires = expires;
            this.nextAmbientSound = nextAmbientSound;
            this.originalWidth = originalWidth;
            this.originalHeight = originalHeight;
            this.originalEyeHeight = originalEyeHeight;
        }
    }
}
