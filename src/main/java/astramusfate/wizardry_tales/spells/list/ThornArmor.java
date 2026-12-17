package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.registry.WizardryItems;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.EntityUtils;
import electroblob.wizardry.util.MagicDamage;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Thorn Armor spell - creates a temporary thorns aura around the player.
 * Earth, Apprentice tier spell.
 */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public class ThornArmor extends Spell {

    private static final Map<UUID, ThornData> activeThorns = new HashMap<>();

    private static class ThornData {
        final float damage;
        final long expirationTime;

        ThornData(float damage, long expirationTime) {
            this.damage = damage;
            this.expirationTime = expirationTime;
        }

        boolean isExpired(long currentTime) {
            return currentTime > expirationTime;
        }
    }

    public ThornArmor() {
        super(WizardryTales.MODID, "thorn_armor", SpellActions.IMBUE, false);
        this.addProperties(DURATION, DAMAGE, EFFECT_STRENGTH);
        this.soundValues(1.0f, 0.9f, 0.3f);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("ThornArmor", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (!SpellErrorHandler.validatePlayer(caster, this)) {
                return false;
            }

            int duration = (int) (SpellErrorHandler.safeGetSpellProperty(this, Spell.DURATION, 400.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, "duration", 1.0f));
            float damage = SpellErrorHandler.safeGetSpellProperty(this, Spell.DAMAGE, 4.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
            float strength = SpellErrorHandler.safeGetSpellProperty(this, Spell.EFFECT_STRENGTH, 1.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);

            duration = Math.max(100, Math.min(duration, 2400));
            damage = Math.max(1.0f, Math.min(damage, 15.0f));
            strength = Math.max(0.5f, Math.min(strength, 3.0f));

            UUID casterId = caster.getUniqueID();
            if (casterId == null) {
                SpellErrorHandler.logError("cast", "Could not get caster UUID", this);
                return false;
            }

            try {
                cleanupExpiredEffects(world);

                float finalDamage = damage * strength;

                synchronized (activeThorns) {
                    long expirationTime = world.getTotalWorldTime() + duration;
                    activeThorns.put(casterId, new ThornData(finalDamage, expirationTime));
                }

                if (!world.isRemote) {
                    try {
                        world.playSound(null, caster.posX, caster.posY, caster.posZ,
                                SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, SoundCategory.PLAYERS, 1.0F, 0.8F);
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to play armor sound: " + e.getMessage(), this);
                    }
                }

                if (world.isRemote) {
                    try {
                        int particleCount = Math.min(30, (int) (strength * 15));
                        for (int i = 0; i < particleCount; i++) {
                            try {
                                double angle = (i * Math.PI * 2) / particleCount;
                                double radius = 1.5 + world.rand.nextDouble() * 0.5;

                                double x = caster.posX + Math.cos(angle) * radius;
                                double z = caster.posZ + Math.sin(angle) * radius;
                                double y = caster.posY + world.rand.nextDouble() * caster.height + 0.2;

                                if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                                    ParticleBuilder.create(Type.LEAF)
                                            .pos(x, y, z)
                                            .vel(0, 0.02, 0)
                                            .clr(0.2f, 0.6f, 0.2f)
                                            .time(60)
                                            .spawn(world);
                                }
                            } catch (Exception e) {
                                break;
                            }
                        }

                        for (int i = 0; i < 8; i++) {
                            try {
                                double angle = world.rand.nextDouble() * Math.PI * 2;
                                double radius = 0.8 + world.rand.nextDouble() * 0.4;

                                double x = caster.posX + Math.cos(angle) * radius;
                                double z = caster.posZ + Math.sin(angle) * radius;
                                double y = caster.posY + world.rand.nextDouble() * caster.height;

                                if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                                    ParticleBuilder.create(Type.SPARKLE)
                                            .pos(x, y, z)
                                            .vel(-Math.cos(angle) * 0.05, 0.03, -Math.sin(angle) * 0.05)
                                            .clr(0.4f, 0.8f, 0.3f)
                                            .time(80)
                                            .spawn(world);
                                }
                            } catch (Exception e) {
                                break;
                            }
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to spawn thorn armor particles: " + e.getMessage(), this);
                    }
                }

                try {
                    this.playSound(world, caster, ticksInUse, -1, modifiers);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play spell sound: " + e.getMessage(), this);
                }

                return true;

            } catch (Exception e) {
                SpellErrorHandler.logError("cast", "Error in thorn armor execution: " + e.getMessage(), this, e);
                return false;
            }
        });
    }

    private static void cleanupExpiredEffects(World world) {
        try {
            synchronized (activeThorns) {
                long currentTime = world.getTotalWorldTime();
                Iterator<Map.Entry<UUID, ThornData>> iterator = activeThorns.entrySet().iterator();

                while (iterator.hasNext()) {
                    try {
                        Map.Entry<UUID, ThornData> entry = iterator.next();
                        if (entry.getValue() != null && entry.getValue().isExpired(currentTime)) {
                            iterator.remove();
                        }
                    } catch (Exception e) {
                        WizardryTales.log.warn("[ThornArmor] Failed to cleanup individual effect: " + e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            WizardryTales.log.error("[ThornArmor] Error during effect cleanup: " + e.getMessage(), e);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        try {
            EntityLivingBase target = event.getEntityLiving();
            DamageSource damageSource = event.getSource();

            if (target == null || damageSource == null || event.isCanceled()) return;

            if (!(target instanceof EntityPlayer)) return;

            EntityPlayer player = (EntityPlayer) target;
            UUID playerId = player.getUniqueID();
            if (playerId == null) return;

            ThornData thornData;
            synchronized (activeThorns) {
                thornData = activeThorns.get(playerId);
            }

            if (thornData == null) return;

            if (thornData.isExpired(player.world.getTotalWorldTime())) {
                synchronized (activeThorns) {
                    activeThorns.remove(playerId);
                }
                return;
            }

            if (!damageSource.isProjectile() && !damageSource.isMagicDamage()
                    && damageSource.getTrueSource() instanceof EntityLivingBase) {
                EntityLivingBase attacker = (EntityLivingBase) damageSource.getTrueSource();

                try {
                    if (attacker != null && !attacker.isDead && attacker != player) {
                        float thornDamage = Math.max(1.0f, thornData.damage);

                        if (!player.world.isRemote) {
                            attacker.attackEntityFrom(MagicDamage.causeDirectMagicDamage(player, MagicDamage.DamageType.MAGIC), thornDamage);
                        }

                        if (player.world.isRemote) {
                            try {
                                for (int i = 0; i < 8; i++) {
                                    double offsetX = (player.world.rand.nextDouble() - 0.5) * 1.5;
                                    double offsetY = player.world.rand.nextDouble() * attacker.height;
                                    double offsetZ = (player.world.rand.nextDouble() - 0.5) * 1.5;

                                    double x = attacker.posX + offsetX;
                                    double y = attacker.posY + offsetY;
                                    double z = attacker.posZ + offsetZ;

                                    if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                                        ParticleBuilder.create(Type.SPARK)
                                                .pos(x, y, z)
                                                .vel(-offsetX * 0.1, 0.05, -offsetZ * 0.1)
                                                .clr(0.6f, 0.2f, 0.2f)
                                                .time(30)
                                                .spawn(player.world);
                                    }
                                }
                            } catch (Exception e) {
                            }
                        }

                        try {
                            player.world.playSound(null, attacker.posX, attacker.posY, attacker.posZ,
                                    SoundEvents.BLOCK_STONE_HIT, SoundCategory.PLAYERS, 0.8F, 1.2F);
                        } catch (Exception e) {
                        }
                    }
                } catch (Exception e) {
                    WizardryTales.log.warn("[ThornArmor] Failed to apply thorn damage: " + e.getMessage());
                }
            }

        } catch (Exception e) {
            WizardryTales.log.error("[ThornArmor] Error in hurt event handler: " + e.getMessage(), e);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || !player.world.isRemote || player.ticksExisted % 3 != 0) return;

        ThornData data;
        synchronized (activeThorns) {
            data = activeThorns.get(player.getUniqueID());
            if (data != null && data.isExpired(player.world.getTotalWorldTime())) {
                activeThorns.remove(player.getUniqueID());
                data = null;
            }
        }
        if (data == null) return;

        double orbit = player.world.getTotalWorldTime() * 0.13;
        for (int i = 0; i < 4; i++) {
            double angle = orbit + Math.PI * 0.5 * i;
            double radius = 0.55 + (i % 2) * 0.12;
            double x = player.posX + Math.cos(angle) * radius;
            double z = player.posZ + Math.sin(angle) * radius;
            double y = player.posY + 0.25 + (i % 2) * 0.65;
            ParticleBuilder.create(i % 2 == 0 ? Type.SPARKLE : Type.LEAF)
                    .pos(x, y, z)
                    .vel(-Math.sin(angle) * 0.025, 0.015, Math.cos(angle) * 0.025)
                    .clr(0.35f, 0.78f, 0.18f)
                    .time(12)
                    .spawn(player.world);
        }
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
