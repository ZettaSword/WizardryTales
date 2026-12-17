package astramusfate.wizardry_tales.potion;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.registry.TalesEffects;
import astramusfate.wizardry_tales.spells.TalesSpells;
import electroblob.wizardry.potion.PotionMagicEffect;
import electroblob.wizardry.util.MagicDamage;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.potion.PotionEffect;
import net.minecraft.network.play.server.SPacketEntityEffect;
import net.minecraft.network.play.server.SPacketRemoveEntityEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.entity.living.PotionEvent.PotionExpiryEvent;
import net.minecraftforge.event.entity.living.PotionEvent.PotionRemoveEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public class EntangledEffect extends PotionMagicEffect {
    public static final UUID id = UUID.fromString("da0bd8d3-7ecc-465b-b0a0-72981727a202");


    public EntangledEffect() {
        super(true,
                0x006400, new ResourceLocation(WizardryTales.MODID, "textures/potions/entangled.png"));
        this.setPotionName("potion." + WizardryTales.MODID + ":entangled");

        // vanilla attributes
        this.registerPotionAttributeModifier(SharedMonsterAttributes.ATTACK_SPEED, id.toString(), -0.2D, Constants.AttributeModifierOperation.MULTIPLY);
        this.registerPotionAttributeModifier(SharedMonsterAttributes.MOVEMENT_SPEED, id.toString(), -0.4D, Constants.AttributeModifierOperation.MULTIPLY);
    }

    /** Applies the same visual state for spells, chants, and area effects. */
    public static void apply(EntityLivingBase entity, int duration, int amplifier) {
        apply(entity, duration, amplifier, true);
    }

    /** Applies the shared effect, including the normal potion-particle visibility setting. */
    public static void apply(EntityLivingBase entity, int duration, int amplifier, boolean showParticles) {
        if (entity != null && TalesEffects.entangled != null && duration > 0) {
            entity.addPotionEffect(new PotionEffect(
                    TalesEffects.entangled, duration, amplifier, false, showParticles));
        }
    }

    /**
     * Applies Entangled and updates clients that already track the entity.
     * Vanilla's initial entity-tracking packet includes active effects, but a
     * newly applied effect on an already tracked mob is otherwise not reflected
     * in that client's potion map.
     */
    public static void applyAndSyncToTrackers(EntityLivingBase entity, int duration, int amplifier) {
        applyAndSyncToTrackers(entity, duration, amplifier, true);
    }

    public static void applyAndSyncToTrackers(EntityLivingBase entity, int duration, int amplifier,
                                               boolean showParticles) {
        apply(entity, duration, amplifier, showParticles);
        if (entity == null || entity.world.isRemote || !(entity.world instanceof WorldServer)
                || TalesEffects.entangled == null) return;

        PotionEffect active = entity.getActivePotionEffect(TalesEffects.entangled);
        if (active != null) {
            ((WorldServer) entity.world).getEntityTracker().sendToTracking(entity,
                    new SPacketEntityEffect(entity.getEntityId(), active));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void syncEntangledExpiration(PotionExpiryEvent event) {
        if (event.isCanceled() || event.getPotionEffect().getPotion() != TalesEffects.entangled) return;
        syncRemovalToTrackers(event.getEntityLiving());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void syncEntangledRemoval(PotionRemoveEvent event) {
        if (event.isCanceled() || event.getPotion() != TalesEffects.entangled) return;
        syncRemovalToTrackers(event.getEntityLiving());
    }

    private static void syncRemovalToTrackers(EntityLivingBase entity) {
        if (entity == null || entity.world.isRemote || !(entity.world instanceof WorldServer)
                || TalesEffects.entangled == null) return;
        ((WorldServer) entity.world).getEntityTracker().sendToTracking(entity,
                new SPacketRemoveEntityEffect(entity.getEntityId(), TalesEffects.entangled));
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (entity.world.isRemote) return;
        if (entity.isBurning()) {
            entity.removePotionEffect(this);
            if (!MagicDamage.isEntityImmune(MagicDamage.DamageType.FIRE, entity)) {
                entity.attackEntityFrom(MagicDamage.causeDirectMagicDamage(null, MagicDamage.DamageType.FIRE),
                        TalesSpells.entangle.getProperty("damage_if_burning").floatValue());
            }
            //entity.setFire(entity.setFire(););
        }
    }
}
