package astramusfate.wizardry_tales.chanting;

/** Shared rigid transform for portal rendering, camera mapping and entity traversal. */
public final class PortalTransform {
    public static final double OPENING_RADIUS = 0.47D * 0.87D;

    public final double x, y, z, exitX, exitY, exitZ;
    /** Compatibility yaw delta for older callers. Arbitrarily oriented callers should map yaw/pitch. */
    public final float turn;
    public final Vector right, up, normal, exitRight, exitUp, exitNormal;

    public PortalTransform(double x, double y, double z,
                           Vector normal, Vector up,
                           double exitX, double exitY, double exitZ,
                           Vector exitNormal, Vector exitUp) {
        this.x = x; this.y = y; this.z = z;
        this.exitX = exitX; this.exitY = exitY; this.exitZ = exitZ;
        this.normal = unit(normal, new Vector(0.0D, 0.0D, 1.0D));
        this.up = projectUp(up, this.normal);
        this.right = this.up.cross(this.normal).normalize();
        this.exitNormal = unit(exitNormal, new Vector(0.0D, 0.0D, -1.0D));
        this.exitUp = projectUp(exitUp, this.exitNormal);
        this.exitRight = this.exitUp.cross(this.exitNormal).normalize();
        Vector mappedForward = mapVector(direction(0.0F, 0.0F));
        this.turn = (float) Math.toDegrees(Math.atan2(-mappedForward.x, mappedForward.z));
    }

    /** Legacy upright constructor retained for source and save compatibility. */
    public PortalTransform(double x, double y, double z, float yaw,
                           double exitX, double exitY, double exitZ, float exitYaw) {
        this(x, y + 1.6D, z, normalForYaw(yaw), new Vector(0.0D, 1.0D, 0.0D),
                exitX, exitY + 1.6D, exitZ, normalForYaw(exitYaw), new Vector(0.0D, 1.0D, 0.0D));
    }

    public Vector mapPoint(double px, double py, double pz) {
        Vector local = new Vector(px - x, py - y, pz - z);
        // The portals face away from each other: reverse local right and normal,
        // while preserving local up. The result remains a proper rotation.
        return new Vector(exitX, exitY, exitZ)
                .add(exitRight.scale(-local.dot(right)))
                .add(exitUp.scale(local.dot(up)))
                .add(exitNormal.scale(-local.dot(normal)));
    }

    public Vector mapVector(double vx, double vy, double vz) {
        return mapVector(new Vector(vx, vy, vz));
    }

    public Vector mapVector(Vector value) {
        return exitRight.scale(-value.dot(right))
                .add(exitUp.scale(value.dot(up)))
                .add(exitNormal.scale(-value.dot(normal)));
    }

    /** Compatibility helpers for older horizontal-only integrations. */
    public double rotateX(double vx, double vz) { return mapVector(vx, 0.0D, vz).x; }
    public double rotateZ(double vx, double vz) { return mapVector(vx, 0.0D, vz).z; }
    public double mapX(double px, double pz) { return mapPoint(px, y, pz).x; }
    public double mapY(double py) { return mapPoint(x, py, z).y; }
    public double mapZ(double px, double pz) { return mapPoint(px, y, pz).z; }

    public Vector mapEntityCenter(double px, double feetY, double pz, double height, int entrySide) {
        Vector mapped = mapPoint(px, feetY + height * 0.5D, pz);
        return mapped.add(exitNormal.scale(entrySide * 0.15D));
    }

    public float[] mapLook(float yaw, float pitch) {
        Vector mapped = mapVector(direction(yaw, pitch)).normalize();
        float resultYaw = (float) Math.toDegrees(Math.atan2(-mapped.x, mapped.z));
        float resultPitch = (float) Math.toDegrees(-Math.asin(clamp(mapped.y, -1.0D, 1.0D)));
        return new float[]{wrapDegrees(resultYaw), clamp(resultPitch, -90.0F, 90.0F)};
    }

    public double side(double px, double py, double pz) {
        return new Vector(px - x, py - y, pz - z).dot(normal);
    }

    /** Compatibility overload for upright callers where only the horizontal plane matters. */
    public double side(double px, double pz) { return side(px, y, pz); }

    public int playerCrossing(double ax, double ay, double az, double bx, double by, double bz,
                              double eyeToBody, double width, double height, double open) {
        int side = crossing(ax, ay, az, bx, by, bz, width, height, open);
        return side != 0 ? side : crossing(ax, ay - eyeToBody, az, bx, by - eyeToBody, bz,
                width, height, open);
    }

    /** Return the side from which a segment entered the ellipse, or zero when it missed. */
    public int crossing(double ax, double ay, double az, double bx, double by, double bz,
                        double width, double height, double open) {
        double a = side(ax, ay, az), b = side(bx, by, bz);
        if (!(open > 0.0D && width > 0.0D && height > 0.0D)
                || !((a < 0.0D && b >= 0.0D) || (a > 0.0D && b <= 0.0D))) return 0;
        double fraction = a / (a - b);
        double hx = ax + (bx - ax) * fraction - x;
        double hy = ay + (by - ay) * fraction - y;
        double hz = az + (bz - az) * fraction - z;
        Vector hit = new Vector(hx, hy, hz);
        double u = hit.dot(right) / (width * OPENING_RADIUS * open);
        double v = hit.dot(up) / (height * OPENING_RADIUS * open);
        return u * u + v * v <= 1.0D ? (a < 0.0D ? -1 : 1) : 0;
    }

    public Vector mapPointForEntity(double px, double feetY, double pz, double height, int entrySide) {
        Vector center = mapEntityCenter(px, feetY, pz, height, entrySide);
        // Minecraft keeps entity collision boxes upright even when its view crosses a tilted portal.
        return new Vector(center.x, center.y - height * 0.5D, center.z);
    }

    public Vector exitPoint(int entrySide, double clearance) {
        return new Vector(exitX, exitY, exitZ).add(exitNormal.scale(entrySide * clearance));
    }

    public static Vector normalForYaw(float yaw) {
        double radians = Math.toRadians(yaw);
        return new Vector(-Math.sin(radians), 0.0D, Math.cos(radians));
    }

    public static Vector direction(float yaw, float pitch) {
        double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
        return new Vector(-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p));
    }

    public static Vector orientationUp(Vector normal, Vector preferredUp) {
        Vector n = unit(normal, new Vector(0.0D, 0.0D, 1.0D));
        Vector up = projectUp(preferredUp, n);
        return up;
    }

    public static Vector projectUp(Vector preferred, Vector normal) {
        Vector candidate = preferred == null ? new Vector(0.0D, 1.0D, 0.0D) : preferred;
        Vector projected = candidate.subtract(normal.scale(candidate.dot(normal)));
        if (projected.length() < 1.0E-6D) {
            candidate = Math.abs(normal.y) < 0.9D ? new Vector(0.0D, 1.0D, 0.0D)
                    : new Vector(0.0D, 0.0D, 1.0D);
            projected = candidate.subtract(normal.scale(candidate.dot(normal)));
        }
        return projected.normalize();
    }

    private static Vector unit(Vector value, Vector fallback) {
        return value == null || value.length() < 1.0E-8D ? fallback.normalize() : value.normalize();
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static float clamp(float value, float minimum, float maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static float wrapDegrees(float value) {
        value %= 360.0F;
        if (value >= 180.0F) value -= 360.0F;
        if (value < -180.0F) value += 360.0F;
        return value;
    }

    public static final class Vector {
        public final double x, y, z;
        public Vector(double x, double y, double z) { this.x = x; this.y = y; this.z = z; }
        public Vector add(Vector other) { return new Vector(x + other.x, y + other.y, z + other.z); }
        public Vector subtract(Vector other) { return new Vector(x - other.x, y - other.y, z - other.z); }
        public Vector scale(double value) { return new Vector(x * value, y * value, z * value); }
        public double dot(Vector other) { return x * other.x + y * other.y + z * other.z; }
        public Vector cross(Vector other) {
            return new Vector(y * other.z - z * other.y,
                    z * other.x - x * other.z, x * other.y - y * other.x);
        }
        public double length() { return Math.sqrt(dot(this)); }
        public Vector normalize() { double length = length(); return length < 1.0E-12D ? this : scale(1.0D / length); }
    }
}
