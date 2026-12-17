package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.entity.EntityVoidbolt;
import astramusfate.wizardry_tales.registry.TalesItems;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.constants.SpellType;
import electroblob.wizardry.constants.Tier;
import electroblob.wizardry.registry.WizardrySounds;
import electroblob.wizardry.spell.SpellProjectile;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

public class Voidbolt extends SpellProjectile<EntityVoidbolt> {

    public Voidbolt() {
        super(WizardryTales.MODID, "voidbolt", EntityVoidbolt::new);
        this.soundValues(1.0f, 0.8f, 0.1f);
        this.addProperties(DAMAGE);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("Voidbolt", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (!SpellErrorHandler.validatePlayer(caster, this)) {
                return false;
            }

            try {
                EntityVoidbolt voidbolt = new EntityVoidbolt(world);
                if (voidbolt == null) {
                    SpellErrorHandler.logError("cast", "Failed to create voidbolt entity", this);
                    return false;
                }

                voidbolt.setCaster(caster);

                float damage = SpellErrorHandler.safeGetSpellProperty(this, DAMAGE, 6.0f) *
                        SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
                damage = Math.max(1.0f, Math.min(damage, 50.0f));
                voidbolt.setDamageMultiplier(damage / 6.0f);

                voidbolt.setPosition(caster.posX, caster.posY + caster.getEyeHeight() - 0.1, caster.posZ);
                voidbolt.shoot(caster, caster.rotationPitch, caster.rotationYaw, 0.0F, 2.0F, 0.0F);

                if (!world.isRemote) {
                    boolean spawned = world.spawnEntity(voidbolt);
                    if (!spawned) {
                        SpellErrorHandler.logWarning("cast", "Failed to spawn voidbolt entity", this);
                        return false;
                    }
                }

                try {
                    this.playSound(world, caster, ticksInUse, -1, modifiers);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play spell sound: " + e.getMessage(), this);
                }

                return true;

            } catch (Exception e) {
                SpellErrorHandler.logError("cast", "Error creating voidbolt projectile: " + e.getMessage(), this, e);
                return false;
            }
        });
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
