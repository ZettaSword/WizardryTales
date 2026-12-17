package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.spells.list.LavaLure;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Keeps waiting Lava Lure sigils visible while the client world is ticking.
 */
@SideOnly(Side.CLIENT)
public final class LavaLureVisualHandler {

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.world != null) {
            LavaLure.spawnClientRuneParticles(minecraft.world);
        }
    }
}
