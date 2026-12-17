package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.gui.StashGuiHandler;
import astramusfate.wizardry_tales.registry.TalesItems;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.registry.WizardryBlocks;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;

public class PortableArcane extends Spell {

    public PortableArcane() {
        super(WizardryTales.MODID, "portable_arcane", SpellActions.POINT, false);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {

        if (!world.isRemote) {
            caster.openGui(WizardryTales.instance, StashGuiHandler.PORTABLE_ARCANE_ID, world,
                    caster.getPosition().getX(), caster.getPosition().getY(), caster.getPosition().getZ());
            world.playSound(null, caster.posX, caster.posY, caster.posZ,
                    SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.PLAYERS,
                    1.0F, 1.2F);
        }

        if (world.isRemote) {
            for (int i = 0; i < 30; i++) {
                double angle = 2 * Math.PI * i / 30.0;
                double radius = 1.5;
                double x = caster.posX + Math.cos(angle) * radius;
                double z = caster.posZ + Math.sin(angle) * radius;
                double y = caster.posY + 1.0 + Math.sin(4 * angle) * 0.5;

                ParticleBuilder.create(Type.SPARKLE)
                        .pos(x, y, z)
                        .vel(0, 0.05, 0)
                        .clr(0.8f, 0.4f, 1.0f)
                        .fade(0.2f, 0.1f, 0.8f)
                        .time(40)
                        .spawn(world);
            }

            for (int i = 0; i < 15; i++) {
                double x = caster.posX + (world.rand.nextDouble() - 0.5) * 2;
                double y = caster.posY + caster.getEyeHeight() + (world.rand.nextDouble() - 0.5);
                double z = caster.posZ + (world.rand.nextDouble() - 0.5) * 2;

                ParticleBuilder.create(Type.DARK_MAGIC)
                        .pos(x, y, z)
                        .clr(0.9f, 0.5f, 1.0f)
                        .spawn(world);
            }
        }

        return true;
    }

    public boolean canBeCastByNPCs() {
        return false;
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }

}
