package astramusfate.wizardry_tales.chanting;

import net.minecraft.util.math.Vec3d;

/** Java 8 steering checks independent of a running Minecraft world. */
public final class MagicalFlightMotionSelfTest {
    private static void near(double actual, double expected) {
        if (Math.abs(actual - expected) > 1.0E-6D) throw new AssertionError(actual + " != " + expected);
    }

    public static void main(String[] args) {
        near(MagicalFlightMotion.maximumSpeedForPower(4.0D, 0.65D, 0.15D, 1.5D), 1.10D);
        near(MagicalFlightMotion.maximumSpeedForPower(20.0D, 0.65D, 0.15D, 1.5D), 1.5D);

        Vec3d accelerated = MagicalFlightMotion.step(Vec3d.ZERO, 0.0F, 0.0F,
                1.0F, 0.0F, 0.0F, 0.5D, 0.05D, 0.12D);
        near(accelerated.x, 0.0D);
        if (!(accelerated.y < 0.0D)) throw new AssertionError("level glide should descend gently");

        Vec3d risingLook = MagicalFlightMotion.step(Vec3d.ZERO, 0.0F, -30.0F,
                1.0F, 0.0F, 0.0F, 0.5D, 0.05D, 0.12D);
        if (!(risingLook.y > accelerated.y)) throw new AssertionError("upward glide pitch should create lift");

        Vec3d divingLook = MagicalFlightMotion.step(Vec3d.ZERO, 0.0F, 30.0F,
                1.0F, 0.0F, 0.0F, 0.5D, 0.05D, 0.12D);
        if (!(divingLook.y < accelerated.y)) throw new AssertionError("downward glide pitch should dive");

        Vec3d takeoff = MagicalFlightMotion.step(Vec3d.ZERO, 0.0F, -30.0F,
                0.0F, 0.0F, 1.0F, 0.5D, 0.05D, 0.12D);
        if (!(takeoff.y > 0.0D)) throw new AssertionError("Space ascent missing");

        Vec3d strafe = MagicalFlightMotion.step(Vec3d.ZERO, 0.0F, 0.0F,
                0.0F, 1.0F, 0.0F, 0.5D, 0.05D, 0.12D);
        if (!(strafe.x > 0.0D)) throw new AssertionError("right strafe missing");

        Vec3d descend = MagicalFlightMotion.step(Vec3d.ZERO, 0.0F, 0.0F,
                0.0F, 0.0F, -1.0F, 0.5D, 0.05D, 0.12D);
        if (!(descend.y < 0.0D)) throw new AssertionError("controlled descent missing");

        Vec3d braking = MagicalFlightMotion.step(new Vec3d(0.0D, 0.0D, 0.364D), 0.0F, 0.0F,
                -1.0F, 0.0F, 0.0F, 0.5D, 0.05D, 0.1D);
        near(braking.z, 0.3D);

        Vec3d hovering = MagicalFlightMotion.step(new Vec3d(0.0D, 0.0D, 0.0455D), 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F, 0.5D, 0.05D, 0.1D);
        near(hovering.z, 0.0D);
        near(MagicalFlightMotion.speedRatio(new Vec3d(0.0D, 0.0D, 0.455D), 0.5D), 1.0D);

        Vec3d dampedVelocity = Vec3d.ZERO;
        for (int tick = 0; tick < 40; tick++) {
            Vec3d movement = MagicalFlightMotion.step(dampedVelocity, 0.0F, 0.0F,
                    1.0F, 0.0F, 0.0F, 0.5D, 0.05D, 0.1D);
            if (movement.lengthVector() > 0.500001D) throw new AssertionError("speed cap exceeded");
            dampedVelocity = new Vec3d(movement.x * 0.91D, movement.y * 0.98D, movement.z * 0.91D);
        }
        near(MagicalFlightMotion.speedRatio(dampedVelocity, 0.5D), 1.0D);
        near(MagicalFlightMotion.horizontalDrag(true, 0.6D), 0.546D);

        System.out.println("Passed magical flight acceleration, glide lift and dive, strafe, Space/Shift altitude, braking and hover checks.");
    }
}
