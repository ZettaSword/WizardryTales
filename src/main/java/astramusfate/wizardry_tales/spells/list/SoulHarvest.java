package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.cap.ISoul;
import astramusfate.wizardry_tales.data.cap.Mana;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.monster.IMob;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumHand;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public class SoulHarvest extends Spell {
    private static final String ACTIVE_UNTIL = "WizardryTalesSoulHarvestUntil";
    public SoulHarvest() {
        super(WizardryTales.MODID, "soul_harvest", SpellActions.IMBUE, false);
        this.addProperties(EFFECT_DURATION);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
            return false;
        }

        if (!SpellErrorHandler.validatePlayer(caster, this)) {
            return false;
        }

        return SpellErrorHandler.safeExecute("SoulHarvest", () -> {
            int duration = (int) (SpellErrorHandler.safeGetSpellProperty(this, EFFECT_DURATION, 600.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f));

            duration = Math.max(100, Math.min(duration, 2400));

            if (!world.isRemote) {
                try {
                    caster.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, duration, 1));
                    // This timestamp distinguishes this spell from ordinary Strength effects.
                    caster.getEntityData().setLong(ACTIVE_UNTIL, world.getTotalWorldTime() + duration);

                    world.playSound(null, caster.posX, caster.posY, caster.posZ,
                            SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.PLAYERS, 0.5F, 1.5F);

                } catch (Exception e) {
                    WizardryTales.log.error("Error applying SoulHarvest effects: " + e.getMessage(), e);
                    return false;
                }
            }

            if (world.isRemote) {
                try {
                    for (int i = 0; i < 20; i++) {
                        double angle = (Math.PI * 2) * i / 20;
                        double x = caster.posX + Math.cos(angle) * 1.5;
                        double z = caster.posZ + Math.sin(angle) * 1.5;

                        ParticleBuilder.create(ParticleBuilder.Type.DARK_MAGIC)
                                .pos(x, caster.posY + 1, z)
                                .vel(0, 0.1, 0)
                                .clr(0.2f, 0.0f, 0.3f)
                                .time(40)
                                .spawn(world);
                    }
                } catch (Exception e) {
                    WizardryTales.log.error("Error spawning SoulHarvest particles: " + e.getMessage(), e);
                }
            }

            return true;
        });
    }

    @SubscribeEvent
    public static void restoreEssenceOnKill(LivingDeathEvent event) {
        if (event.getEntityLiving().world.isRemote
                || !(event.getSource().getTrueSource() instanceof EntityPlayer)
                || !(event.getEntityLiving() instanceof IMob)) return;

        EntityPlayer killer = (EntityPlayer) event.getSource().getTrueSource();
        if (killer.getEntityData().getLong(ACTIVE_UNTIL) <= killer.world.getTotalWorldTime()
                || !killer.isPotionActive(MobEffects.STRENGTH)) return;

        killer.heal(2.0F);
        ISoul soul = Mana.getSoul(killer);
        if (soul != null) soul.addMana(killer, 5.0D);
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
