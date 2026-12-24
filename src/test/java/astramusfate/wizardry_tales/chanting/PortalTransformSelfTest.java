package astramusfate.wizardry_tales.chanting;

/** Standalone Java 8 test. No Minecraft bootstrap or graphics context is required. */
public final class PortalTransformSelfTest {
    private static void equal(double actual, double expected) {
        if (!(Math.abs(actual - expected) < 1e-7)) throw new AssertionError(actual + " != " + expected);
    }
    public static void main(String[] args) {
        PortalTransform doorway = new PortalTransform(0, 0, 0, 0, 1000.5, 65, -2000.5, 180);
        equal(doorway.crossing(.1, 1.62, -.01, .1, 1.62, -.002, 2.4, 3.2, 1), 0);
        equal(doorway.crossing(0, 1.62, 0, 0, 1.62, 0, 2.4, 3.2, 1), 0);
        equal(doorway.crossing(.15, 1.62, -.01, .15, 1.62, .002, 2.4, 3.2, 1), -1);
        equal(doorway.crossing(.18, 1.62, .1, .18, 1.62, 0, 2.4, 3.2, 1), 1);
        equal(doorway.crossing(0, 1.62, 0, 0, 1.62, .01, 2.4, 3.2, 1), 0);
        equal(doorway.crossing(.8, 2.7, -.1, .8, 2.7, .1, 2.4, 3.2, 1), 0);
        equal(doorway.crossing(0, 2.86, -.9, 0, 2.86, .4, 2.4, 3.2, 1), -1);
        equal(doorway.crossing(-2, 1.6, -1, 2, 1.6, 1, 2.4, 3.2, 1), -1);
        equal(doorway.playerCrossing(.36, 2.87, -.1, .36, 2.87, .1, .72, 2.4, 3.2, 1), -1);
        equal(doorway.playerCrossing(.36, 2.87, -.1, .36, 2.87, .1, .72, 2.4, 3.2, 0), 0);
        equal(doorway.playerCrossing(1.1, 1.62, -.1, 1.1, 1.62, .1, .72, 2.4, 3.2, 1), 0);
        equal(doorway.mapX(.2,.3), 1000.7);
        equal(doorway.mapY(1.25), 66.25);
        equal(doorway.mapZ(.2,.3), -2000.2);
        equal(doorway.turn, 0);
        for (int i = 0; i < 360; i++) {
            PortalTransform a = new PortalTransform(12.37, 58, 21.76, i, 10000.5, 140, -25000.5, 270);
            PortalTransform b = new PortalTransform(10000.5, 140, -25000.5, 270, 12.37, 58, 21.76, i);
            double x = a.mapX(12.85, 22.20), z = a.mapZ(12.85, 22.20);
            equal(b.mapX(x, z), 12.85);
            equal(b.mapY(a.mapY(58.138)), 58.138);
            equal(b.mapZ(x, z), 22.20);
            equal(Math.hypot(a.rotateX(.4, .3), a.rotateZ(.4, .3)), .5);
        }
        PortalTransform.Vector floorNormal = new PortalTransform.Vector(0, 1, 0);
        PortalTransform.Vector floorUp = new PortalTransform.Vector(1, 0, 0);
        PortalTransform.Vector wallNormal = new PortalTransform.Vector(0, 0, -1);
        PortalTransform.Vector wallUp = new PortalTransform.Vector(0, 1, 0);
        PortalTransform floorToWall = new PortalTransform(0, 64, 0, floorNormal, floorUp,
                40, 90, -20, wallNormal, wallUp);
        PortalTransform wallToFloor = new PortalTransform(40, 90, -20, wallNormal, wallUp,
                0, 64, 0, floorNormal, floorUp);
        PortalTransform.Vector sourcePoint = new PortalTransform.Vector(0, 64, 0)
                .add(floorToWall.right.scale(0.35)).add(floorToWall.up.scale(0.6))
                .add(floorToWall.normal.scale(1.2));
        PortalTransform.Vector mappedPoint = floorToWall.mapPoint(sourcePoint.x, sourcePoint.y, sourcePoint.z);
        PortalTransform.Vector expectedPoint = new PortalTransform.Vector(40, 90, -20)
                .add(floorToWall.exitRight.scale(-0.35)).add(floorToWall.exitUp.scale(0.6))
                .add(floorToWall.exitNormal.scale(-1.2));
        equal(mappedPoint.x, expectedPoint.x); equal(mappedPoint.y, expectedPoint.y); equal(mappedPoint.z, expectedPoint.z);
        PortalTransform.Vector roundTrip = wallToFloor.mapPoint(mappedPoint.x, mappedPoint.y, mappedPoint.z);
        equal(roundTrip.x, sourcePoint.x); equal(roundTrip.y, sourcePoint.y); equal(roundTrip.z, sourcePoint.z);
        equal(floorToWall.crossing(0, 64.1, 0, 0, 63.9, 0, 2.4, 3.2, 1), 1);
        PortalTransform diagonal = new PortalTransform(3, 5, 7,
                new PortalTransform.Vector(1, 1, 1), new PortalTransform.Vector(0, 1, 0),
                -2, 8, 11, new PortalTransform.Vector(-1, 2, 0.5),
                new PortalTransform.Vector(0, 1, 0));
        PortalTransform.Vector motion = diagonal.mapVector(0.4, -0.8, 1.1);
        equal(motion.length(), Math.sqrt(0.4 * 0.4 + 0.8 * 0.8 + 1.1 * 1.1));
        float[] mappedLook = floorToWall.mapLook(0.0F, 0.0F);
        if (!Float.isFinite(mappedLook[0]) || !Float.isFinite(mappedLook[1])) throw new AssertionError("Non-finite mapped look");
        System.out.println("Passed portal geometry, momentum, floor-to-wall, diagonal and round-trip transforms.");
    }
}
