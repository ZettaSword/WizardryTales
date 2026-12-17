package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.chanting.ChantingCodex;
import astramusfate.wizardry_tales.chanting.ChantKeyword;
import astramusfate.wizardry_tales.chanting.ChantSkillTree;
import astramusfate.wizardry_tales.chanting.MagicalLoad;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Keeps persistent magic data synchronized without tracking Codex challenges. */
public final class ChantingCodexEvents {
    @SubscribeEvent
    public void onLogin(PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) event.player;
            ChantSkillTree.getEarned(player); // Migrates the old affinity value before retired Codex NBT is discarded.
            ChantingCodex.discardLegacyChallengeData(player);
            ChantSkillTree.updateExperienceProgress(player);
            ChantingCodex.sync(player);
            ChantKeyword.sync(player);
            MagicalLoad.sync(player);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.world.isRemote || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        if (player.ticksExisted % 20 != 0) return;
        MagicalLoad.tick(player);
        ChantSkillTree.updateExperienceProgress(player);
        ChantingCodex.syncIfBypassChanged(player);
    }

    @SubscribeEvent
    public void onDimensionChange(PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) event.player;
            ChantingCodex.syncIfBypassChanged(player);
        }
    }

    @SubscribeEvent
    public void onClone(PlayerEvent.Clone event) {
        ChantingCodex.copyOnDeath(event.getOriginal(), event.getEntityPlayer());
        astramusfate.wizardry_tales.chanting.ChantKeyword.copyOnDeath(event.getOriginal(), event.getEntityPlayer());
        MagicalLoad.copyOnDeath(event.getOriginal(), event.getEntityPlayer());
    }

}
