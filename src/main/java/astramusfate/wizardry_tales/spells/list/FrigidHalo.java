package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.EntityUtils;
import electroblob.wizardry.util.MagicDamage;
import electroblob.wizardry.util.MagicDamage.DamageType;
import electroblob.wizardry.registry.WizardryPotions;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Frigid Halo spell - Creates a persistent halo of floating ice shards around the caster that damages and slows enemies entering melee range.
 * Ice, Apprentice tier spell.
 */
public class FrigidHalo extends Spell {

    private static final Map<UUID, HaloData> activeHalos = new ConcurrentHashMap<>();
    private static boolean eventHandlerRegistered = false;

    private static class HaloData {
        public final EntityPlayer caster;
        public final float damage;
        public final float radius;
        public int remainingTicks;
        public int clientRemainingTicks;
        public int particleTimer;

        public HaloData(EntityPlayer caster, float damage, float radius, int duration) {
            this.caster = caster;
            this.damage = damage;
            this.radius = radius;
            this.remainingTicks = duration;
            this.clientRemainingTicks = duration;
            this.particleTimer = 0;
        }
    }

    public FrigidHalo() {
        super(WizardryTales.MODID, "frigid_halo", SpellActions.POINT, false);
        this.addProperties(DAMAGE, EFFECT_RADIUS, EFFECT_DURATION);
        this.soundValues(1.0f, 1.1f, 0.2f);

        if (!eventHandlerRegistered) {
            MinecraftForge.EVENT_BUS.register(this);
            eventHandlerRegistered = true;
        }
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("FrigidHalo", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (!SpellErrorHandler.validatePlayer(caster, this)) {
                return false;
            }

            float damage = SpellErrorHandler.safeGetSpellProperty(this, Spell.DAMAGE, 3.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
            float radius = SpellErrorHandler.safeGetSpellProperty(this, Spell.EFFECT_RADIUS, 3.5f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, "range", 1.0f);
            int duration = (int) (SpellErrorHandler.safeGetSpellProperty(this, Spell.EFFECT_DURATION, 200.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, "duration", 1.0f));

            damage = Math.max(2.0f, Math.min(damage, 8.0f));
            radius = Math.max(2.5f, Math.min(radius, 5.0f));
            duration = Math.max(100, Math.min(duration, 600));

            try {
                activeHalos.remove(caster.getUniqueID());

                activeHalos.put(caster.getUniqueID(), new HaloData(caster, damage, radius, duration));

                if (world.isRemote) {
                    spawnHaloParticles(world, caster, radius, 60, true);
                }

                try {
                    world.playSound(null, caster.posX, caster.posY, caster.posZ,
                            SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 1.0F, 1.2F);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play activation sound: " + e.getMessage(), this);
                }

                try {
                    this.playSound(world, caster, ticksInUse, -1, modifiers);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play spell sound: " + e.getMessage(), this);
                }

                return true;

            } catch (Exception e) {
                SpellErrorHandler.logError("cast", "Error in frigid halo activation: " + e.getMessage(), this, e);
                return false;
            }
        });
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;

        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        UUID playerId = player.getUniqueID();

        if (!activeHalos.containsKey(playerId)) return;

        HaloData halo = activeHalos.get(playerId);
        World world = player.world;

        try {
            if (world.isRemote) {
                halo.clientRemainingTicks--;
                if (halo.clientRemainingTicks <= 0 || player.isDead) {
                    activeHalos.remove(playerId, halo);
                    return;
                }
                if (player.ticksExisted % 3 == 0) spawnHaloParticles(world, player, halo.radius, 8, false);
                return;
            }

            halo.remainingTicks--;
            if (halo.remainingTicks <= 0 || player.isDead) {
                activeHalos.remove(playerId);
                return;
            }

            halo.particleTimer++;

            if (halo.particleTimer % 10 == 0) {
                checkForEnemiesInRange(world, player, halo);
            }

        } catch (Exception e) {
            activeHalos.remove(playerId);
            SpellErrorHandler.logWarning("onLivingUpdate", "Error updating halo: " + e.getMessage(), this);
        }
    }

    private void checkForEnemiesInRange(World world, EntityPlayer caster, HaloData halo) {
        try {
            List<EntityLivingBase> entities = EntityUtils.getEntitiesWithinRadius(
                    halo.radius, caster.posX, caster.posY, caster.posZ, world, EntityLivingBase.class
            );

            if (entities != null) {
                int entitiesHit = 0;
                int maxHits = 5;

                for (EntityLivingBase entity : entities) {
                    if (entitiesHit >= maxHits) break;

                    try {
                        if (entity == null || entity.isDead || entity == caster) continue;

                        if (!EntityUtils.isLiving(entity)) continue;

                        if (entity.attackEntityFrom(MagicDamage.causeDirectMagicDamage(caster, DamageType.FROST), halo.damage)) {
                            if (!MagicDamage.isEntityImmune(DamageType.FROST, entity)) {
                                entity.addPotionEffect(new PotionEffect(WizardryPotions.frost, 60, 0, false, false));
                            }

                            entity.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1, false, false));

                            if (world.isRemote) {
                                spawnImpactParticles(world, entity);
                            }

                            world.playSound(null, entity.posX, entity.posY, entity.posZ,
                                    SoundEvents.BLOCK_GLASS_HIT, SoundCategory.PLAYERS, 0.6F, 1.5F);

                            entitiesHit++;
                        }

                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("checkForEnemiesInRange", "Failed to damage entity: " + e.getMessage(), this);
                    }
                }
            }
        } catch (Exception e) {
            SpellErrorHandler.logWarning("checkForEnemiesInRange", "Failed to check for enemies: " + e.getMessage(), this);
        }
    }

    private void spawnHaloParticles(World world, EntityPlayer caster, float radius, int count, boolean initial) {
        try {
            for (int i = 0; i < count; i++) {
                try {
                    double angle = (double) i / count * Math.PI * 2.0;
                    if (!initial) {
                        angle += world.getTotalWorldTime() * 0.05;
                    }

                    double height = initial ? (world.rand.nextDouble() * 2.0) :
                            (1.0 + Math.sin(world.getTotalWorldTime() * 0.02 + i) * 0.3);

                    double x = caster.posX + Math.cos(angle) * radius;
                    double y = caster.posY + height;
                    double z = caster.posZ + Math.sin(angle) * radius;

                    if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                        ParticleBuilder.create(Type.SPARKLE)
                                .pos(x, y, z)
                                .vel(0, 0.02, 0)
                                .clr(0.7f, 0.9f, 1.0f)
                                .time(initial ? 80 : 25)
                                .spawn(world);

                        if (world.rand.nextFloat() < 0.3f) {
                            ParticleBuilder.create(Type.SNOW)
                                    .pos(x + (world.rand.nextDouble() - 0.5) * 0.5,
                                            y + (world.rand.nextDouble() - 0.5) * 0.5,
                                            z + (world.rand.nextDouble() - 0.5) * 0.5)
                                    .vel(0, -0.01, 0)
                                    .time(30)
                                    .spawn(world);
                        }
                    }
                } catch (Exception e) {
                    break;
                }
            }
        } catch (Exception e) {
            SpellErrorHandler.logWarning("spawnHaloParticles", "Failed to spawn halo particles: " + e.getMessage(), this);
        }
    }

    private void spawnImpactParticles(World world, EntityLivingBase target) {
        try {
            for (int i = 0; i < 8; i++) {
                try {
                    double x = target.posX + (world.rand.nextDouble() - 0.5) * target.width;
                    double y = target.posY + world.rand.nextDouble() * target.height;
                    double z = target.posZ + (world.rand.nextDouble() - 0.5) * target.width;

                    ParticleBuilder.create(Type.SPARK)
                            .pos(x, y, z)
                            .vel((world.rand.nextDouble() - 0.5) * 0.2,
                                    world.rand.nextDouble() * 0.1,
                                    (world.rand.nextDouble() - 0.5) * 0.2)
                            .clr(0.8f, 0.9f, 1.0f)
                            .time(20)
                            .spawn(world);
                } catch (Exception e) {
                    break;
                }
            }
        } catch (Exception e) {
            SpellErrorHandler.logWarning("spawnImpactParticles", "Failed to spawn impact particles: " + e.getMessage(), this);
        }
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }

    public static void clearAllHalos() {
        activeHalos.clear();
    }
}
