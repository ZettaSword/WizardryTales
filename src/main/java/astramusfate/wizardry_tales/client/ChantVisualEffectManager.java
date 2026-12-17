package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.packets.PacketChantVisual;
import astramusfate.wizardry_tales.api.Wizard;
import astramusfate.wizardry_tales.api.wizardry.ArcaneColor;
import electroblob.wizardry.constants.Element;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Client cache of short-lived, server-authored Chanting visuals. */
public final class ChantVisualEffectManager {
    private static final List<Effect> EFFECTS = new ArrayList<>();
    /** Persistent block flames must not be evicted with the bounded transient-effect cache. */
    private static final Map<BlockPos, Effect> IGNITE_BLOCKS = new LinkedHashMap<>();
    private static int lastDimension = Integer.MIN_VALUE;

    private ChantVisualEffectManager() { }

    public static synchronized void receive(PacketChantVisual packet) {
        Minecraft mc = Minecraft.getMinecraft();
        World world = mc.world;
        if (world == null || world.provider.getDimension() != packet.getDimension()) return;

        // Apply's historical surround is Electroblob's original BUFF particle, not a
        // persistent overlay and not the replacement geometry used by other powers.
        if (packet.getVisualId().startsWith("apply_buff_")) {
            if (!Tales.effects.enabled || packet.isRemoved() || packet.isBlockTarget()) return;
            Entity target = world.getEntityByID(packet.getEntityId());
            if (target instanceof EntityLivingBase && !target.isDead && !target.isInvisible()) {
                Element element = parseElement(packet.getVisualId());
                Wizard.castBuff(world, target, ArcaneColor.byElement(element));
                Wizard.castParticles(world, element, target.getPositionVector());
            }
            return;
        }
        if (!Tales.chanting.chantVisualsEnabled) return;
        boolean blockFlame = packet.isBlockTarget()
                && ("ignite".equals(packet.getVisualId()) || "ignite_fade".equals(packet.getVisualId()));
        if (blockFlame) {
            BlockPos pos = new BlockPos(packet.getX(), packet.getY(), packet.getZ());
            Effect current = IGNITE_BLOCKS.get(pos);
            if (packet.isRemoved()) {
                if (current != null && current.id.equals(packet.getVisualId())) IGNITE_BLOCKS.remove(pos);
                return;
            }
            long now = world.getTotalWorldTime();
            if (current != null && current.id.equals(packet.getVisualId())) {
                current.end = now + packet.getDurationTicks();
                current.potency = packet.getPotency();
                return;
            }
            IGNITE_BLOCKS.put(pos, new Effect(packet, now));
            return;
        }
        if (packet.isRemoved()) {
            for (Iterator<Effect> iterator = EFFECTS.iterator(); iterator.hasNext();) {
                Effect effect = iterator.next();
                if (effect.dimension == packet.getDimension() && effect.entityId == packet.getEntityId()
                        && effect.id.equals(packet.getVisualId())
                        && (packet.getEntityId() >= 0 || (effect.blockTarget == packet.isBlockTarget()
                        && effect.position.equals(new BlockPos(packet.getX(), packet.getY(), packet.getZ()))))) {
                    iterator.remove();
                }
            }
            return;
        }
        long now = world.getTotalWorldTime();
        for (Effect effect : EFFECTS) {
            if (effect.dimension == packet.getDimension() && effect.entityId == packet.getEntityId()
                    && effect.id.equals(packet.getVisualId())
                    && (effect.entityId >= 0 || effect.position.equals(new BlockPos(packet.getX(), packet.getY(), packet.getZ())))) {
                effect.end = now + packet.getDurationTicks();
                effect.potency = packet.getPotency();
                return;
            }
        }
        int maximum = Math.max(16, Math.min(1024, Tales.chanting.chantVisualMaximumActive));
        while (EFFECTS.size() >= maximum) EFFECTS.remove(0);
        EFFECTS.add(new Effect(packet, now));
    }

    public static synchronized List<Effect> snapshot(World world) {
        if (world == null) return new ArrayList<>();
        int dimension = world.provider.getDimension();
        if (lastDimension != dimension) {
            if (lastDimension != Integer.MIN_VALUE) {
                EFFECTS.clear();
                IGNITE_BLOCKS.clear();
            }
            lastDimension = dimension;
        }
        long now = world.getTotalWorldTime();
        Iterator<Effect> iterator = EFFECTS.iterator();
        List<Effect> visible = new ArrayList<>();
        while (iterator.hasNext()) {
            Effect effect = iterator.next();
            if (effect.dimension != dimension || now >= effect.end) {
                iterator.remove();
                continue;
            }
            visible.add(effect);
        }
        Iterator<Map.Entry<BlockPos, Effect>> flames = IGNITE_BLOCKS.entrySet().iterator();
        while (flames.hasNext()) {
            Effect effect = flames.next().getValue();
            if (effect.dimension != dimension || now >= effect.end) {
                flames.remove();
                continue;
            }
            visible.add(effect);
        }
        return visible;
    }

    public static synchronized void clear() { EFFECTS.clear(); IGNITE_BLOCKS.clear(); }

    public static synchronized boolean hasIgniteVisual(Entity entity) {
        if (entity == null || entity.world == null) return false;
        long now = entity.world.getTotalWorldTime();
        for (Effect effect : EFFECTS) {
            if (effect.dimension == entity.world.provider.getDimension() && effect.entityId == entity.getEntityId()
                    && "ignite".equals(effect.id) && now < effect.end) return true;
        }
        return false;
    }

    private static Element parseElement(String visualId) {
        String name = visualId.substring("apply_buff_".length()).toUpperCase(java.util.Locale.ROOT);
        try {
            return Element.valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return Element.MAGIC;
        }
    }

    public static synchronized void clearChunk(int dimension, int chunkX, int chunkZ) {
        for (Iterator<Effect> iterator = EFFECTS.iterator(); iterator.hasNext();) {
            Effect effect = iterator.next();
            if (effect.dimension == dimension && effect.blockTarget && effect.position != null
                    && (effect.position.getX() >> 4) == chunkX && (effect.position.getZ() >> 4) == chunkZ) {
                iterator.remove();
            }
        }
        for (Iterator<Map.Entry<BlockPos, Effect>> iterator = IGNITE_BLOCKS.entrySet().iterator(); iterator.hasNext();) {
            Map.Entry<BlockPos, Effect> entry = iterator.next();
            BlockPos pos = entry.getKey();
            if (entry.getValue().dimension == dimension && (pos.getX() >> 4) == chunkX
                    && (pos.getZ() >> 4) == chunkZ) iterator.remove();
        }
    }

    public static final class Effect {
        public final int dimension;
        public final int entityId;
        public final boolean blockTarget;
        public final String id;
        public final BlockPos position;
        public final double x;
        public final double y;
        public final double z;
        public final long start;
        public long end;
        public int potency;

        private Effect(PacketChantVisual packet, long start) {
            dimension = packet.getDimension(); entityId = packet.getEntityId(); blockTarget = packet.isBlockTarget();
            id = packet.getVisualId();
            x = packet.getX(); y = packet.getY(); z = packet.getZ();
            position = new BlockPos(x, y, z);
            this.start = start; end = start + packet.getDurationTicks(); potency = packet.getPotency();
        }

        public Vec3d center(World world, float partialTicks) {
            if (entityId >= 0) {
                Entity entity = world.getEntityByID(entityId);
                if (entity == null || entity.isDead || entity.isInvisible()) return null;
                double x = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTicks;
                double y = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTicks;
                double z = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTicks;
                return new Vec3d(x, y, z);
            }
            return new Vec3d(x, y, z);
        }

        public Entity entity(World world) { return entityId < 0 ? null : world.getEntityByID(entityId); }
    }
}
