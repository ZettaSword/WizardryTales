package astramusfate.wizardry_tales.chanting;

import net.minecraft.util.math.Vec3d;

/** Shared Elytra-style magical flight physics used by client prediction and server authority. */
public final class MagicalFlightMotion {
    public static final int MODE_GROUNDED = 0;
    public static final int MODE_POWERED = 1;
    public static final int MODE_GLIDING = 2;
    public static final int MODE_BRAKING = 3;
    public static final int MODE_HOVERING = 4;
    private static final double HOVER_SPEED = 0.025D;

    private MagicalFlightMotion() { }

    /** Ground takeoff is deliberate: jump, or hold W while aiming clearly upward. */
    public static boolean isTakeoffInput(float forwardInput, float verticalInput, float pitch) {
        return finite(verticalInput) > 0.05D
                || finite(forwardInput) > 0.05D && finite(pitch) < -12.0D;
    }

    public static double maximumSpeedForPower(double power, double baseSpeed,
                                              double speedPerPower, double speedCap) {
        double levels = Math.max(1.0D, Math.min(20.0D, finite(power)));
        // Keep the default glide in the same useful speed range as Elytra flight.
        // Older configs used a much lower base, which made a powered cast feel inert.
        double base = Math.max(0.9D, Math.min(1.0D, finite(baseSpeed)));
        double perPower = Math.max(0.0D, Math.min(0.5D, finite(speedPerPower)));
        double cap = Math.max(0.9D, Math.min(1.5D, finite(speedCap)));
        return Math.min(cap, base + perPower * (levels - 1.0D));
    }

    /**
     * Steps one airborne tick using the 1.12.2 Elytra pitch, dive, lift and turn rules.
     * The entity's normal travel method applies drag after this method returns, so current
     * post-drag velocity is first converted back to the velocity used by Elytra physics.
     */
    public static StepResult stepFlight(Vec3d current, float yaw, float pitch,
                                        float forwardInput, float strafeInput, float verticalInput,
                                        double maximumSpeed, double acceleration, double braking,
                                        double horizontalDrag, double verticalDrag,
                                        boolean onGround, boolean hoverLocked) {
        Vec3d velocity = current == null ? Vec3d.ZERO : current;
        double xzDrag = clamp(finite(horizontalDrag), 0.05D, 1.0D);
        double yDrag = clamp(finite(verticalDrag), 0.05D, 1.0D);
        Vec3d movementVelocity = new Vec3d(velocity.x / xzDrag, velocity.y / yDrag,
                velocity.z / xzDrag);

        double forward = clamp(finite(forwardInput), -1.0D, 1.0D);
        double strafe = clamp(finite(strafeInput), -1.0D, 1.0D);
        double vertical = clamp(finite(verticalInput), -1.0D, 1.0D);
        double speedCap = clamp(finite(maximumSpeed), 0.05D, 1.5D);
        double accelerate = clamp(finite(acceleration), 0.001D, 0.5D);
        double brake = clamp(finite(braking), 0.001D, 0.5D);

        if (onGround && forward <= 0.05D && Math.abs(strafe) <= 0.05D && vertical <= 0.05D) {
            return new StepResult(movementVelocity, MODE_GROUNDED);
        }

        // Backwards input is an air brake. It opposes the full velocity vector and never
        // accelerates in the opposite direction, regardless of the player's camera angle.
        if (!onGround && forward < -0.05D) {
            double currentSpeed = movementVelocity.lengthVector();
            double reducedSpeed = Math.max(0.0D, currentSpeed - brake);
            if (reducedSpeed <= HOVER_SPEED || currentSpeed <= brake + HOVER_SPEED) {
                return new StepResult(Vec3d.ZERO, MODE_HOVERING);
            }
            return new StepResult(limit(movementVelocity.scale(reducedSpeed / currentSpeed), speedCap),
                    MODE_BRAKING);
        }

        boolean hasPropulsion = forward > 0.05D || Math.abs(strafe) > 0.05D || Math.abs(vertical) > 0.05D;
        if (!onGround && hoverLocked && !hasPropulsion) {
            return new StepResult(Vec3d.ZERO, MODE_HOVERING);
        }

        Vec3d next = movementVelocity;
        double yawRadians = Math.toRadians(finite(yaw));
        double pitchDegrees = clamp(finite(pitch), -90.0D, 90.0D);
        double pitchRadians = Math.toRadians(pitchDegrees);
        double lookX = -Math.sin(yawRadians) * Math.cos(pitchRadians);
        double lookY = -Math.sin(pitchRadians);
        double lookZ = Math.cos(yawRadians) * Math.cos(pitchRadians);
        double lookHorizontal = Math.sqrt(lookX * lookX + lookZ * lookZ);

        if (!onGround) {
            // Equivalent to EntityLivingBase#travel's 1.12.2 Elytra branch. It preserves
            // forward momentum, increases speed in a dive and converts pitch/momentum into lift.
            double horizontalSpeed = Math.sqrt(next.x * next.x + next.z * next.z);
            double cosine = Math.cos(pitchRadians);
            double liftFactor = cosine * cosine;
            double motionY = next.y - 0.08D + liftFactor * 0.06D;
            double motionX = next.x;
            double motionZ = next.z;

            if (motionY < 0.0D && lookHorizontal > 0.0D) {
                double diveLift = motionY * -0.1D * liftFactor;
                motionY += diveLift;
                motionX += lookX * diveLift / lookHorizontal;
                motionZ += lookZ * diveLift / lookHorizontal;
            }

            if (pitchRadians < 0.0D && lookHorizontal > 0.0D) {
                double climb = horizontalSpeed * -Math.sin(pitchRadians) * 0.04D;
                motionY += climb * 3.2D;
                motionX -= lookX * climb / lookHorizontal;
                motionZ -= lookZ * climb / lookHorizontal;
            }

            if (lookHorizontal > 0.0D) {
                motionX += (lookX / lookHorizontal * horizontalSpeed - motionX) * 0.1D;
                motionZ += (lookZ / lookHorizontal * horizontalSpeed - motionZ) * 0.1D;
            }
            next = new Vec3d(motionX, motionY, motionZ);
        }

        if (hasPropulsion) {
            double rightX = Math.cos(yawRadians);
            double rightZ = Math.sin(yawRadians);
            Vec3d thrust = new Vec3d(lookX * Math.max(0.0D, forward) + rightX * strafe,
                    lookY * Math.max(0.0D, forward) + vertical,
                    lookZ * Math.max(0.0D, forward) + rightZ * strafe);
            double thrustLength = thrust.lengthVector();
            if (thrustLength > 1.0D) thrust = thrust.scale(1.0D / thrustLength);
            // W is sustained firework-style propulsion. A useful minimum preserves the
            // boost with older low-acceleration configs; it still ramps through velocity
            // and is bounded by the power-derived speed cap above.
            double thrustStrength = forward > 0.05D || vertical > 0.05D
                    ? Math.max(0.12D, accelerate * 2.5D) : accelerate;
            next = next.add(thrust.scale(thrustStrength));
        }

        next = limit(next, speedCap);
        int mode = hasPropulsion ? MODE_POWERED : MODE_GLIDING;
        return new StepResult(next, mode);
    }

    /** Compatibility helper retained for existing call sites and offline steering probes. */
    public static Vec3d step(Vec3d current, float yaw, float pitch,
                             float forwardInput, float strafeInput, float verticalInput,
                             double maximumSpeed, double acceleration, double braking) {
        return stepFlight(current, yaw, pitch, forwardInput, strafeInput, verticalInput,
                maximumSpeed, acceleration, braking, 0.91D, 0.98D, false,
                Math.abs(forwardInput) <= 0.05F && Math.abs(strafeInput) <= 0.05F
                        && Math.abs(verticalInput) <= 0.05F).velocity;
    }

    /** Compatibility helper retained for existing call sites and offline steering probes. */
    public static Vec3d step(Vec3d current, float yaw, float pitch,
                             float forwardInput, float strafeInput, float verticalInput,
                             double maximumSpeed, double acceleration, double braking,
                             double horizontalDrag, double verticalDrag) {
        return stepFlight(current, yaw, pitch, forwardInput, strafeInput, verticalInput,
                maximumSpeed, acceleration, braking, horizontalDrag, verticalDrag, false,
                Math.abs(forwardInput) <= 0.05F && Math.abs(strafeInput) <= 0.05F
                        && Math.abs(verticalInput) <= 0.05F).velocity;
    }

    public static double speedRatio(Vec3d velocity, double maximumSpeed) {
        return speedRatio(velocity, maximumSpeed, 0.91D, 0.98D);
    }

    public static double speedRatio(Vec3d velocity, double maximumSpeed,
                                    double horizontalDrag, double verticalDrag) {
        double max = Math.max(0.001D, finite(maximumSpeed));
        double xzDrag = clamp(finite(horizontalDrag), 0.05D, 1.0D);
        double yDrag = clamp(finite(verticalDrag), 0.05D, 1.0D);
        Vec3d movementVelocity = velocity == null ? Vec3d.ZERO
                : new Vec3d(velocity.x / xzDrag, velocity.y / yDrag, velocity.z / xzDrag);
        return clamp(movementVelocity.lengthVector() / max, 0.0D, 1.0D);
    }

    public static double horizontalDrag(boolean onGround, double blockSlipperiness) {
        if (!onGround) return 0.91D;
        double slipperiness = Double.isNaN(blockSlipperiness) || Double.isInfinite(blockSlipperiness)
                ? 0.6D : blockSlipperiness;
        return clamp(slipperiness * 0.91D, 0.05D, 1.0D);
    }

    private static Vec3d limit(Vec3d vector, double maximumSpeed) {
        double length = vector.lengthVector();
        return length > maximumSpeed && length > 0.0D ? vector.scale(maximumSpeed / length) : vector;
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static double finite(double value) {
        return Double.isNaN(value) || Double.isInfinite(value) ? 0.0D : value;
    }

    public static final class StepResult {
        public final Vec3d velocity;
        public final int mode;

        private StepResult(Vec3d velocity, int mode) {
            this.velocity = velocity;
            this.mode = mode;
        }
    }
}
