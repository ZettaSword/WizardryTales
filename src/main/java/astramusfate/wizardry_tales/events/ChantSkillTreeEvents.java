package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.chanting.ChantSkillTree;
import electroblob.wizardry.event.SpellCastEvent;
import electroblob.wizardry.registry.WizardryItems;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Applies Wand Casting specialization to normal wand casts on the server and client. */
public final class ChantSkillTreeEvents {
    @SubscribeEvent
    public void updateExperiencePoints(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.world.isRemote) {
            ChantSkillTree.updateExperienceProgress(event.player);
        }
    }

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
}
