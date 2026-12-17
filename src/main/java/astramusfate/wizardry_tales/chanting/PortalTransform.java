package astramusfate.wizardry_tales.chanting;

/** Rigid horizontal portal transform shared by the preview, the server and the local eye sweep. */
public final class PortalTransform {
    public static final double OPENING_RADIUS = 0.47D * 0.87D;
    public final double x, y, z, exitX, exitY, exitZ;
    public final float turn;
    private final double nx, nz, cos, sin;

    public PortalTransform(double x, double y, double z, float yaw,
                           double exitX, double exitY, double exitZ, float exitYaw) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.exitX = exitX;
        this.exitY = exitY;
        this.exitZ = exitZ;
        double normal = Math.toRadians(yaw);
        nx = -Math.sin(normal);
        nz = Math.cos(normal);
        // The linked apertures face one another. Opposing normals imply no camera turn.
        float angle = (exitYaw - yaw - 180.0F) % 360.0F;
        turn = angle < -180.0F ? angle + 360.0F : angle >= 180.0F ? angle - 360.0F : angle;
        cos = Math.cos(Math.toRadians(turn));
        sin = Math.sin(Math.toRadians(turn));
    }

    public double rotateX(double vx, double vz) { return vx * cos - vz * sin; }
    public double rotateZ(double vx, double vz) { return vx * sin + vz * cos; }
    public double mapX(double px, double pz) { return exitX + rotateX(px - x, pz - z); }
    public double mapZ(double px, double pz) { return exitZ + rotateZ(px - x, pz - z); }
    public double mapY(double py) { return exitY + (py - y); }
    public double side(double px, double pz) { return (px - x) * nx + (pz - z) * nz; }

    /** Jumping travellers can have their eyes above the curved rim. The body
     * must still cross the same plane within the same opening, on both sides. */
    public int playerCrossing(double ax, double ay, double az, double bx, double by, double bz,
                              double eyeToBody, double width, double height, double open) {
        int side = crossing(ax, ay, az, bx, by, bz, width, height, open);
        return side != 0 ? side : crossing(ax, ay - eyeToBody, az, bx, by - eyeToBody, bz,
                width, height, open);
    }

    /** Return the side from which an eye segment entered the ellipse, or zero for no crossing. */
    public int crossing(double ax, double ay, double az, double bx, double by, double bz,
                        double width, double height, double open) {
        double a = side(ax, az);
        double b = side(bx, bz);
        if (!(open > 0 && width > 0 && height > 0)
                || !((a < 0 && b >= 0) || (a > 0 && b <= 0))) return 0;
        double fraction = a / (a - b);
        double dx = ax - x + (bx - ax) * fraction;
        double dy = ay - y + (by - ay) * fraction - height * 0.5D;
        double dz = az - z + (bz - az) * fraction;
        double u = (dx * nz - dz * nx) / (width * OPENING_RADIUS * open);
        double v = dy / (height * OPENING_RADIUS * open);
        return u * u + v * v <= 1.0D ? (a < 0 ? -1 : 1) : 0;
    }
}
