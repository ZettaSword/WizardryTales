package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.WizardryTales;
import net.minecraft.util.math.ChunkPos;
import net.minecraftforge.common.ForgeChunkManager;

import java.util.ArrayList;

/** Best-effort cleanup for portal tickets whose world may already be unloading. */
public final class PortalTicketCleanup {
    private PortalTicketCleanup() { }

    public static void release(ForgeChunkManager.Ticket ticket, String purpose) {
        if (ticket == null) return;
        try {
            ForgeChunkManager.releaseTicket(ticket);
            return;
        } catch (RuntimeException initialFailure) {
            // Forge 1.12 removes a world's forced-chunk map before async chunk IO
            // callbacks finish. unforceChunk removes the chunk from the ticket
            // before consulting that map, so retrying release then safely drops
            // the ticket from Forge's ticket registry.
            for (ChunkPos chunk : new ArrayList<>(ticket.getChunkList())) {
                try {
                    ForgeChunkManager.unforceChunk(ticket, chunk);
                } catch (RuntimeException cleanupFailure) {
                    initialFailure.addSuppressed(cleanupFailure);
                }
            }
            try {
                ForgeChunkManager.releaseTicket(ticket);
            } catch (RuntimeException retryFailure) {
                initialFailure.addSuppressed(retryFailure);
                WizardryTales.log.warn("Portal ticket cleanup encountered an unloaded Forge world while "
                        + purpose + ". The portal will continue without that chunk ticket.", initialFailure);
            }
        }
    }
}
