package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.SpellRay;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.UUID;

/**
 * SpiritBond - Links player health with ally
 */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public class SpiritBond extends SpellRay {
    private static final String PARTNER = "WizardryTalesSpiritBondPartner";
    private static final String EXPIRES_AT = "WizardryTalesSpiritBondExpiresAt";
    private static final DamageSource SHARED_DAMAGE = new DamageSource("wizardry_tales.spirit_bond");
    private static final ThreadLocal<Boolean> SHARING_HEAL = new ThreadLocal<>();

    public SpiritBond() {
        super(WizardryTales.MODID, "spirit_bond", SpellActions.POINT, false);
        this.addProperties(EFFECT_DURATION);
        this.soundValues(0.8f, 1.2f, 0.2f);
    }

    @Override
    protected boolean onEntityHit(World world, Entity target, Vec3d hit, EntityLivingBase caster, Vec3d origin, int ticksInUse, SpellModifiers modifiers) {
        if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
            return false;
        }

        return SpellErrorHandler.safeExecute("SpiritBond", () -> {
            if (!(target instanceof EntityLivingBase) || target == caster) {
                return false;
            }

            EntityLivingBase ally = (EntityLivingBase) target;
            if (!SpellErrorHandler.validateTarget(ally, this)) {
                return false;
            }

            int duration = (int) (SpellErrorHandler.safeGetSpellProperty(this, EFFECT_DURATION, 600.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f));

            duration = Math.max(200, Math.min(duration, 2400));

            if (!world.isRemote) {
                try {
                    caster.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, duration, 0));
                    ally.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, duration, 0));
                    link(caster, ally, world.getTotalWorldTime() + duration);

                    ally.addPotionEffect(new PotionEffect(MobEffects.GLOWING, duration, 0));

                    world.playSound(null, ally.posX, ally.posY, ally.posZ,
                            SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.PLAYERS, 0.7F, 1.0F);

                } catch (Exception e) {
                    WizardryTales.log.error("Error applying SpiritBond effects: " + e.getMessage(), e);
                    return false;
                }
            }

            if (world.isRemote) {
                try {
                    for (int i = 0; i < 20; i++) {
                        double progress = i / 20.0;
                        double x = caster.posX + (ally.posX - caster.posX) * progress;
                        double y = caster.posY + 1 + (ally.posY + 1 - caster.posY - 1) * progress;
                        double z = caster.posZ + (ally.posZ - caster.posZ) * progress;

                        ParticleBuilder.create(ParticleBuilder.Type.SPARKLE)
                                .pos(x, y, z)
                                .clr(0.2f, 1.0f, 0.4f)
                                .time(20)
                                .spawn(world);
                    }
                } catch (Exception e) {
                    WizardryTales.log.error("Error spawning SpiritBond particles: " + e.getMessage(), e);
                }
            }

            return true;
        });
    }

    private static void link(EntityLivingBase first, EntityLivingBase second, long expiresAt) {
        first.getEntityData().setUniqueId(PARTNER, second.getUniqueID());
        first.getEntityData().setLong(EXPIRES_AT, expiresAt);
        second.getEntityData().setUniqueId(PARTNER, first.getUniqueID());
        second.getEntityData().setLong(EXPIRES_AT, expiresAt);
    }

    /** Shares half of incoming damage with the linked creature in either direction. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void shareDamage(LivingHurtEvent event) {
        EntityLivingBase victim = event.getEntityLiving();
        if (victim.world.isRemote || event.isCanceled() || event.getAmount() <= 0.0F
                || SHARED_DAMAGE.damageType.equals(event.getSource().damageType)) return;

        EntityLivingBase partner = getPartner(victim);
        if (partner == null || partner.isDead) return;

        float shared = event.getAmount() * 0.5F;
        event.setAmount(event.getAmount() - shared);
        partner.attackEntityFrom(SHARED_DAMAGE, shared);
    }

    /** A linked creature receives half of its partner's healing, capped by normal max health. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void shareHealing(LivingHealEvent event) {
        if (event.getEntityLiving().world.isRemote || event.getAmount() <= 0.0F
                || Boolean.TRUE.equals(SHARING_HEAL.get())) return;

        EntityLivingBase partner = getPartner(event.getEntityLiving());
        if (partner == null || partner.isDead) return;

        SHARING_HEAL.set(Boolean.TRUE);
        try {
            partner.heal(event.getAmount() * 0.5F);
        } finally {
            SHARING_HEAL.remove();
        }
    }

    private static EntityLivingBase getPartner(EntityLivingBase entity) {
        if (entity == null || entity.isDead || entity.world.isRemote) return null;
        NBTTagCompound data = entity.getEntityData();
        long now = entity.world.getTotalWorldTime();
        if (data.getLong(EXPIRES_AT) <= now || !data.hasUniqueId(PARTNER)) {
            if (data.getLong(EXPIRES_AT) <= now) {
                data.removeTag(PARTNER);
                data.removeTag(EXPIRES_AT);
            }
            return null;
        }

        UUID partnerId = data.getUniqueId(PARTNER);
        for (Entity candidate : entity.world.loadedEntityList) {
            if (!(candidate instanceof EntityLivingBase) || !partnerId.equals(candidate.getUniqueID())) continue;
            EntityLivingBase partner = (EntityLivingBase) candidate;
            NBTTagCompound partnerData = partner.getEntityData();
            if (partner == entity || partner.isDead || partnerData.getLong(EXPIRES_AT) <= now
                    || !partnerData.hasUniqueId(PARTNER)
                    || !entity.getUniqueID().equals(partnerData.getUniqueId(PARTNER))) return null;
            return partner;
        }
        return null;
    }

    @Override
    protected boolean onBlockHit(World world, BlockPos pos, EnumFacing side, Vec3d hit, EntityLivingBase caster, Vec3d origin, int ticksInUse, SpellModifiers modifiers) {
        return false;
    }

    @Override
    protected boolean onMiss(World world, EntityLivingBase caster, Vec3d origin, Vec3d direction, int ticksInUse, SpellModifiers modifiers) {
        return false;
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
