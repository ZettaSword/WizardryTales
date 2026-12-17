package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import electroblob.wizardry.item.ItemWand;
import electroblob.wizardry.util.WandHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Emits the fireball fan over a few ticks so the projectiles cannot collide at their spawn point. */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public final class WildfireSurgeBurstManager {
    private static final int TICKS_BETWEEN_SHOTS = 3;
    private static final Map<UUID, Burst> BURSTS = new HashMap<>();

    private WildfireSurgeBurstManager() {}

    public static boolean schedule(EntityPlayer caster, List<Vec3d> directions,
                                   EnumHand hand, int cooldown, Item castingItem) {
        if (caster == null || caster.world.isRemote || directions == null || directions.isEmpty()) return false;
        BURSTS.put(caster.getUniqueID(), new Burst(caster.world.provider.getDimension(),
                caster.world.getTotalWorldTime(), new ArrayList<>(directions), hand, cooldown, castingItem));
        return true;
    }

    @SubscribeEvent
    public static void onPlayerTick(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer caster = (EntityPlayer) event.getEntityLiving();
        World world = caster.world;
        if (world.isRemote) return;

        Burst burst = BURSTS.get(caster.getUniqueID());
        if (burst == null) return;
        if (caster.isDead || burst.dimension != world.provider.getDimension()
                || world.getTotalWorldTime() - burst.startTick > 40L) {
            BURSTS.remove(caster.getUniqueID());
            return;
        }
        if (!burst.cooldownVerified && world.getTotalWorldTime() > burst.startTick) {
            burst.cooldownVerified = true;
            ItemStack held = caster.getHeldItem(burst.hand);
            if (burst.cooldown > 0 && held.getItem() == burst.castingItem
                    && held.getItem() instanceof ItemWand
                    && WandHelper.getCurrentCooldown(held) <= 0) {
                WandHelper.setCurrentCooldown(held, burst.cooldown);
            }
        }
        if (world.getTotalWorldTime() < burst.nextShotTick) return;

        int shot = burst.nextShot++;
        Vec3d direction = burst.directions.get(shot);
        try {
            EntitySmallFireball fireball = new EntitySmallFireball(world, caster,
                    direction.x, direction.y, direction.z);
            // Staggering makes it safe to launch from a common hand origin;
            // don't put outer shots inside nearby walls just to separate them.
            Vec3d start = caster.getPositionEyes(1.0F).add(direction.scale(0.55D));
            fireball.setPosition(start.x, start.y, start.z);
            fireball.motionX = direction.x * 0.35D;
            fireball.motionY = direction.y * 0.35D;
            fireball.motionZ = direction.z * 0.35D;
            world.spawnEntity(fireball);
        } catch (RuntimeException exception) {
            WizardryTales.log.warn("Failed to spawn Wildfire Surge projectile {}/{}",
                    shot + 1, burst.directions.size(), exception);
        }

        burst.nextShotTick = world.getTotalWorldTime() + TICKS_BETWEEN_SHOTS;
        if (burst.nextShot >= burst.directions.size()) BURSTS.remove(caster.getUniqueID());
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayer) {
            BURSTS.remove(event.getEntityLiving().getUniqueID());
        }
    }

    private static final class Burst {
        private final int dimension;
        private final long startTick;
        private final List<Vec3d> directions;
        private final EnumHand hand;
        private final int cooldown;
        private final Item castingItem;
        private long nextShotTick;
        private int nextShot;
        private boolean cooldownVerified;

        private Burst(int dimension, long startTick, List<Vec3d> directions,
                      EnumHand hand, int cooldown, Item castingItem) {
            this.dimension = dimension;
            this.startTick = startTick;
            this.directions = directions;
            this.hand = hand;
            this.cooldown = cooldown;
            this.castingItem = castingItem;
            this.nextShotTick = startTick;
        }
    }
}
