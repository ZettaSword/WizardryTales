package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.entity.construct.EntityChantPortal;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeChunkManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

/** Server thread only. Keep the two endpoint entities alive independently of viewers. */
public final class PortalEndpointTickets {
    private static final Map<WorldServer, Map<ChunkPos, Lease>> WORLDS = new IdentityHashMap<>();
    private static final Map<EntityChantPortal, Lease> OWNERS = new IdentityHashMap<>();
    private static int chunks;

    private PortalEndpointTickets() { }

    public static void attach(EntityChantPortal portal) {
        if (!(portal.world instanceof WorldServer) || portal.isDead || portal.isClosing()
                || portal.getLinkId().isEmpty() || OWNERS.containsKey(portal)) return;
        WorldServer world = (WorldServer) portal.world;
        MinecraftServer server = world.getMinecraftServer();
        // ChunkIO can finish loading a saved portal after Forge has started
        // unloading its dimension. Do not request a ticket for that stale world.
        if (server == null || server.getWorld(world.provider.getDimension()) != world) return;
        if (world.provider.getDimension() == portal.getDestinationDimension()) return;
        ChunkPos pos = new ChunkPos(portal.getPosition());
        Map<ChunkPos, Lease> leases = WORLDS.get(world);
        Lease lease = leases == null ? null : leases.get(pos);
        if (lease == null) {
            if (chunks >= Math.min(128, Tales.chanting.portalEndpointChunkLimit)) return;
            ForgeChunkManager.Ticket ticket = ForgeChunkManager.requestTicket(
                    WizardryTales.instance, world, ForgeChunkManager.Type.NORMAL);
            if (ticket == null) return;
            ticket.getModData().setBoolean("wizardry_tales_portal_view", true);
            try {
                // Both ends have already been placed. Never generate an extra ring here.
                ForgeChunkManager.forceChunk(ticket, pos);
            } catch (RuntimeException failure) {
                PortalTicketCleanup.release(ticket, "discarding a failed endpoint ticket");
                WizardryTales.log.warn("Could not retain a portal endpoint. Using ordinary chunk tracking.", failure);
                return;
            }
            lease = new Lease(world, pos, ticket);
            WORLDS.computeIfAbsent(world, ignored -> new HashMap<>()).put(pos, lease);
            chunks++;
        }
        lease.references++;
        OWNERS.put(portal, lease);
    }

    public static void detach(EntityChantPortal portal) {
        Lease lease = OWNERS.remove(portal);
        if (lease == null || --lease.references != 0) return;
        Map<ChunkPos, Lease> leases = WORLDS.get(lease.world);
        if (leases != null) {
            leases.remove(lease.pos);
            if (leases.isEmpty()) WORLDS.remove(lease.world);
        }
        chunks--;
        PortalTicketCleanup.release(lease.ticket, "releasing a portal endpoint");
    }

    public static void clear() {
        for (EntityChantPortal portal : new ArrayList<>(OWNERS.keySet())) detach(portal);
    }

    private static final class Lease {
        final WorldServer world;
        final ChunkPos pos;
        final ForgeChunkManager.Ticket ticket;
        int references;

        Lease(WorldServer world, ChunkPos pos, ForgeChunkManager.Ticket ticket) {
            this.world = world;
            this.pos = pos;
            this.ticket = ticket;
        }
    }
}
