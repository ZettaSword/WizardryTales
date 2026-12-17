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
        System.out.println("Passed portal geometry, momentum and 360 round-trip transforms.");
    }
}
