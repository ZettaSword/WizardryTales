package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.chanting.ChantSkillTree;
import electroblob.wizardry.event.SpellCastEvent;
import electroblob.wizardry.registry.WizardryItems;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraft.entity.player.EntityPlayerMP;

/** Applies Wand Casting specialization to normal wand casts on the server and client. */
public final class ChantSkillTreeEvents {
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void modifyWandCast(SpellCastEvent.Pre event) {
        if (event.getSource() != SpellCastEvent.Source.WAND || !(event.getCaster() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getCaster();
        SpellModifiers modifiers = event.getModifiers();
        modifiers.set(SpellModifiers.COST,
                modifiers.get(SpellModifiers.COST) * ChantSkillTree.getWandManaMultiplier(player), false);
        modifiers.set(SpellModifiers.CHARGEUP,
                modifiers.get(SpellModifiers.CHARGEUP) * ChantSkillTree.getWandSpeedMultiplier(player), false);
        modifiers.set(SpellModifiers.POTENCY,
                modifiers.get(SpellModifiers.POTENCY) * ChantSkillTree.getWandPotencyMultiplier(player), false);
        modifiers.set(WizardryItems.cooldown_upgrade,
                modifiers.get(WizardryItems.cooldown_upgrade) * ChantSkillTree.getWandCooldownMultiplier(player), false);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void recordSuccessfulWandCast(SpellCastEvent.Post event) {
        if (event.getSource() != SpellCastEvent.Source.WAND
                || !(event.getCaster() instanceof EntityPlayerMP)
                || event.getSpell() == null || ((EntityPlayer) event.getCaster()).isCreative()) return;
        double mana = Math.max(0.0D, event.getSpell().getCost()
                * event.getModifiers().get(SpellModifiers.COST));
        if (!Double.isFinite(mana) || mana <= 0.0D) return;
        int complexity = Math.max(0, Math.min(4, (int) Math.floor(Math.log(mana + 1.0D) / Math.log(3.0D))));
        String spellId = event.getSpell().getRegistryName() == null
                ? event.getSpell().getClass().getName() : event.getSpell().getRegistryName().toString();
        ChantSkillTree.recordMagicalAction((EntityPlayerMP) event.getCaster(), mana, 0.0D,
                complexity, false, "wand:" + spellId);
    }
}
