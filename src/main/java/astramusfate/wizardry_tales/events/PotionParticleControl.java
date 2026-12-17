package astramusfate.wizardry_tales.events;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketChantVisual;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;

import java.util.ArrayList;
import java.util.List;

/**
 * Kept as a compatibility facade for older spell paths. Chanting now controls
 * only the particle flag on its own PotionEffect instances; it must not rewrite
 * unrelated vanilla or other-mod effects on the same entity.
 */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public final class PotionParticleControl {
    private static final String CHANT_EFFECTS_KEY = "wizardry_tales_chant_effect_visuals";
    private PotionParticleControl() {
    }

    @Deprecated
    public static void setParticlesHidden(EntityLivingBase entity, boolean hidden) {
        // Intentionally do not toggle every active effect. Apply Chant creates
        // its own particle-free PotionEffect and emits the dedicated visual.
    }

    public static void trackChantEffect(EntityLivingBase entity, ResourceLocation potionId,
                                        int durationTicks, int amplifier) {
        if (entity == null || entity.world.isRemote || potionId == null || durationTicks <= 0) return;
        NBTTagCompound root = entity.getEntityData();
        NBTTagCompound active = root.hasKey(CHANT_EFFECTS_KEY, 10)
                ? root.getCompoundTag(CHANT_EFFECTS_KEY) : new NBTTagCompound();
        NBTTagCompound state = new NBTTagCompound();
        state.setLong("expires", entity.world.getTotalWorldTime() + durationTicks);
        state.setInteger("amplifier", Math.max(0, amplifier));
        active.setTag(potionId.toString(), state);
        root.setTag(CHANT_EFFECTS_KEY, active);
    }

    @SubscribeEvent
    public static void pruneChantPotionVisuals(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity.world.isRemote || !entity.getEntityData().hasKey(CHANT_EFFECTS_KEY, 10)) return;
        NBTTagCompound active = entity.getEntityData().getCompoundTag(CHANT_EFFECTS_KEY);
        List<String> remove = new ArrayList<>();
        long now = entity.world.getTotalWorldTime();
        for (String id : active.getKeySet()) {
            Potion potion = Potion.getPotionFromResourceLocation(id);
            NBTTagCompound state = active.getCompoundTag(id);
            if (potion == null || now >= state.getLong("expires") || !entity.isPotionActive(potion)) {
                remove.add(id);
            } else {
                // One-time migration: older Apply casts stored particle-free effects
                // and tracked them here. Restore vanilla swirls for those still active.
                if (visualId(potion).startsWith("apply_")) {
                    net.minecraft.potion.PotionEffect current = entity.getActivePotionEffect(potion);
                    if (current != null && !current.doesShowParticles()) {
                        entity.addPotionEffect(new net.minecraft.potion.PotionEffect(potion,
                                current.getDuration(), current.getAmplifier(), current.getIsAmbient(), true));
                    }
                }
                if (now % 100L == 0L) {
                    sendActive(entity, potion, state.getInteger("amplifier"),
                            (int) Math.min(6000L, state.getLong("expires") - now), null);
                }
            }
        }
        for (String id : remove) {
            active.removeTag(id);
            sendRemoval(entity, id);
        }
        if (active.hasNoTags()) entity.getEntityData().removeTag(CHANT_EFFECTS_KEY);
    }

    @SubscribeEvent
    public static void syncChantPotionVisuals(PlayerEvent.StartTracking event) {
        if (!(event.getEntityPlayer() instanceof EntityPlayerMP) || !(event.getTarget() instanceof EntityLivingBase)) return;
        EntityPlayerMP viewer = (EntityPlayerMP) event.getEntityPlayer();
        EntityLivingBase target = (EntityLivingBase) event.getTarget();
        if (target.world.isRemote || !target.getEntityData().hasKey(CHANT_EFFECTS_KEY, 10)) return;
        NBTTagCompound active = target.getEntityData().getCompoundTag(CHANT_EFFECTS_KEY);
        long now = target.world.getTotalWorldTime();
        for (String id : active.getKeySet()) {
            Potion potion = Potion.getPotionFromResourceLocation(id);
            NBTTagCompound state = active.getCompoundTag(id);
            long remaining = state.getLong("expires") - now;
            if (potion == null || remaining <= 0 || !target.isPotionActive(potion)) continue;
            sendActive(target, potion, state.getInteger("amplifier"), (int) Math.min(6000, remaining), viewer);
        }
    }

    private static void sendActive(EntityLivingBase target, Potion potion, int amplifier,
                                   int remainingTicks, EntityPlayerMP viewer) {
        if (!(target.world instanceof WorldServer) || potion.getRegistryName() == null || remainingTicks <= 0) return;
        String visualId = visualId(potion);
        if (visualId.startsWith("apply_")) return;
        PacketChantVisual packet = new PacketChantVisual(target.world.provider.getDimension(), visualId,
                target.getEntityId(), false, target.posX, target.posY, target.posZ,
                Math.min(6000, remainingTicks), amplifier);
        if (viewer != null) {
            PacketMagic.net.sendTo(packet, viewer);
        } else {
            PacketMagic.net.sendToAllAround(packet, new NetworkRegistry.TargetPoint(
                    target.world.provider.getDimension(), target.posX, target.posY, target.posZ, 64.0D));
        }
    }

    private static void sendRemoval(EntityLivingBase entity, String potionId) {
        if (!(entity.world instanceof WorldServer)) return;
        Potion potion = Potion.getPotionFromResourceLocation(potionId);
        if (potion == null || potion.getRegistryName() == null) return;
        String visualId = visualId(potion);
        if (visualId.startsWith("apply_")) return;
        PacketChantVisual packet = new PacketChantVisual(entity.world.provider.getDimension(), visualId,
                entity.getEntityId(), false, entity.posX, entity.posY, entity.posZ, 1, 1, true);
        PacketMagic.net.sendToAllAround(packet, new NetworkRegistry.TargetPoint(entity.world.provider.getDimension(),
                entity.posX, entity.posY, entity.posZ, 64.0D));
    }

    private static String visualId(Potion potion) {
        ResourceLocation id = potion == null ? null : potion.getRegistryName();
        if (id == null) return "apply_unknown";
        if ("wizardry".equals(id.getResourceDomain()) && "frost".equals(id.getResourcePath())) return "freeze";
        String effectId = "minecraft".equals(id.getResourceDomain())
                ? id.getResourcePath() : id.getResourceDomain() + "_" + id.getResourcePath();
        return "apply_" + effectId;
    }
}
