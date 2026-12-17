package astramusfate.wizardry_tales.client;

import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.profiler.Profiler;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.chunk.Chunk;

/** A real WorldClient with the vanilla network handler and chunk provider.
 * WorldClient visits ten visible columns per tick for ambient sounds and
 * supplemental relighting. In newly active, skyless worlds those checks can
 * cascade across many sections. Spread the first sweep over gameplay ticks.
 * WorldClient revisits deferred columns automatically on the next sweep. */
final class PortalClientWorld extends WorldClient {
    private int warmup, visits;
    private long budgetEnd;

    PortalClientWorld(NetHandlerPlayClient connection, WorldSettings settings, int dimension,
                      EnumDifficulty difficulty, Profiler profiler) {
        super(connection, settings, dimension, difficulty, profiler);
    }

    void activate() {
        if (provider.shouldClientCheckLighting()) warmup = 80;
    }

    @Override protected void updateBlocks() {
        visits = 0;
        budgetEnd = System.nanoTime() + 1_500_000L;
        super.updateBlocks();
        if (warmup > 0) warmup--;
    }

    @Override protected void playMoodSoundAndCheckLight(int x, int z, Chunk chunk) {
        if (warmup > 0 && visits != 0 && (visits >= 1 + (80 - warmup) / 8
                || System.nanoTime() >= budgetEnd)) return;
        visits++;
        super.playMoodSoundAndCheckLight(x, z, chunk);
    }
}
