package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.chanting.ChantPortalManager;
import astramusfate.wizardry_tales.chanting.PortalTransform;
import astramusfate.wizardry_tales.entity.construct.EntityChantPortal;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.event.world.GetCollisionBoxesEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Iterator;
import java.util.List;

/** Lets entities pass through solid source blocks only inside an active portal aperture. */
public final class PortalCollisionHandler {
    private static final double PORTAL_DEPTH = 0.14D;
    private static final double APPROACH_DISTANCE = 1.25D;

    @SubscribeEvent
    public void allowPassageThroughLinkedPortals(GetCollisionBoxesEvent event) {
        Entity traveler = event.getEntity();
        if (traveler == null || traveler.isDead || traveler.world == null) return;
        List<AxisAlignedBB> collisions = event.getCollisionBoxesList();
        if (collisions.isEmpty()) return;

        AxisAlignedBB requested = event.getAabb();
        if (requested == null) return;
        World world = traveler.world;
        AxisAlignedBB search = requested.grow(1.0D, 1.0D, 1.0D);
        for (EntityChantPortal portal : world.getEntitiesWithinAABB(EntityChantPortal.class, search)) {
            if (portal.isDead || !portal.isLinked() || portal.isClosing()
                    || portal.getOpenProgress(1.0F) < 1.0F
                    || ChantPortalManager.isLinkClosed(portal.getLinkId())) continue;
            PortalTransform transform = portal.travelTransform();
            if (!travelerFitsAtAperture(portal, transform, traveler)) continue;

            Iterator<AxisAlignedBB> iterator = collisions.iterator();
            while (iterator.hasNext()) {
                AxisAlignedBB collision = iterator.next();
                if (collision != null && intersectsPortalAperture(portal, transform, collision)) {
                    iterator.remove();
                }
            }
        }
    }

    private static boolean travelerFitsAtAperture(EntityChantPortal portal, PortalTransform transform,
                                                   Entity traveler) {
        AxisAlignedBB box = traveler.getEntityBoundingBox();
        double halfX = (box.maxX - box.minX) * 0.5D;
        double halfY = (box.maxY - box.minY) * 0.5D;
        double halfZ = (box.maxZ - box.minZ) * 0.5D;
        double centerX = (box.minX + box.maxX) * 0.5D;
        double centerY = (box.minY + box.maxY) * 0.5D;
        double centerZ = (box.minZ + box.maxZ) * 0.5D;
        double normalSupport = projectionRadius(transform.normal, halfX, halfY, halfZ);
        double signedDistance = transform.side(centerX, centerY, centerZ);
        if (Math.abs(signedDistance) > normalSupport + APPROACH_DISTANCE) return false;

        PortalTransform.Vector relative = new PortalTransform.Vector(centerX - transform.x,
                centerY - transform.y, centerZ - transform.z);
        double right = relative.dot(transform.right);
        double up = relative.dot(transform.up);
        double rightLimit = Math.max(0.01D, (portal.width - traveler.width)
                * PortalTransform.OPENING_RADIUS * portal.getOpenProgress(1.0F));
        double upLimit = Math.max(0.01D, (portal.height - traveler.height)
                * PortalTransform.OPENING_RADIUS * portal.getOpenProgress(1.0F));
        double u = right / rightLimit;
        double v = up / upLimit;
        return u * u + v * v <= 1.0D;
    }

    private static boolean intersectsPortalAperture(EntityChantPortal portal, PortalTransform transform,
                                                    AxisAlignedBB box) {
        double halfX = (box.maxX - box.minX) * 0.5D;
        double halfY = (box.maxY - box.minY) * 0.5D;
        double halfZ = (box.maxZ - box.minZ) * 0.5D;
        double centerX = (box.minX + box.maxX) * 0.5D;
        double centerY = (box.minY + box.maxY) * 0.5D;
        double centerZ = (box.minZ + box.maxZ) * 0.5D;
        PortalTransform.Vector relative = new PortalTransform.Vector(centerX - transform.x,
                centerY - transform.y, centerZ - transform.z);
        double normalDistance = Math.abs(relative.dot(transform.normal));
        if (normalDistance > projectionRadius(transform.normal, halfX, halfY, halfZ) + PORTAL_DEPTH) return false;

        double right = Math.abs(relative.dot(transform.right));
        double up = Math.abs(relative.dot(transform.up));
        double rightSupport = projectionRadius(transform.right, halfX, halfY, halfZ);
        double upSupport = projectionRadius(transform.up, halfX, halfY, halfZ);
        double rightRadius = portal.width * PortalTransform.OPENING_RADIUS * portal.getOpenProgress(1.0F);
        double upRadius = portal.height * PortalTransform.OPENING_RADIUS * portal.getOpenProgress(1.0F);
        if (rightRadius <= 0.0D || upRadius <= 0.0D) return false;

        double nearestRight = Math.max(0.0D, right - rightSupport) / rightRadius;
        double nearestUp = Math.max(0.0D, up - upSupport) / upRadius;
        return nearestRight * nearestRight + nearestUp * nearestUp <= 1.0D;
    }

    private static double projectionRadius(PortalTransform.Vector axis,
                                          double halfX, double halfY, double halfZ) {
        return Math.abs(axis.x) * halfX + Math.abs(axis.y) * halfY + Math.abs(axis.z) * halfZ;
    }
}
