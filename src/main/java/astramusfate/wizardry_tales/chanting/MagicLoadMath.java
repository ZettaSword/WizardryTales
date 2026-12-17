package astramusfate.wizardry_tales.chanting;

/** Pure strain and exertion arithmetic shared by server rules and rule checks. */
public final class MagicLoadMath {
    private static final double MIN_POSITIVE_STRAIN = 0.000001D;

    private MagicLoadMath() {}

    public static double strainCost(double perAction, double perUnit, double units, double magnitude) {
        double count = Math.max(0.0D, units);
        if (count == 0.0D) return 0.0D;
        return (Math.max(0.0D, perAction) + Math.max(0.0D, perUnit) * count)
                * Math.max(1.0D, magnitude);
    }

    /** Applies mastery, racial and specialization before the floor, then applies accumulated exertion. */
    public static double finalChantStrain(double baseCost, double racialMultiplier,
                                          double specializationMultiplier, double exertionMultiplier,
                                          double minimumCost) {
        double modified = Math.max(0.0D, baseCost)
                * Math.max(0.0D, racialMultiplier)
                * Math.max(0.0D, specializationMultiplier);
        double floor = Math.max(MIN_POSITIVE_STRAIN, Math.max(0.0D, minimumCost));
        return Math.max(modified, floor) * Math.max(1.0D, exertionMultiplier);
    }

    /** Adds exertion according to the interval since the last successful Chant. */
    public static double nextExertionMultiplier(double current, double secondsSinceLastCast,
                                                 double rapidWindow, double rapidIncrease,
                                                 double fastWindow, double fastIncrease,
                                                 double moderateWindow, double moderateIncrease,
                                                 double maximum) {
        double value = Math.max(1.0D, current);
        double increase = 0.0D;
        if (secondsSinceLastCast >= 0.0D && secondsSinceLastCast < Math.max(0.0D, rapidWindow)) {
            increase = Math.max(0.0D, rapidIncrease);
        } else if (secondsSinceLastCast >= Math.max(0.0D, rapidWindow)
                && secondsSinceLastCast <= Math.max(rapidWindow, fastWindow)) {
            increase = Math.max(0.0D, fastIncrease);
        } else if (secondsSinceLastCast > Math.max(rapidWindow, fastWindow)
                && secondsSinceLastCast <= Math.max(fastWindow, moderateWindow)) {
            increase = Math.max(0.0D, moderateIncrease);
        }
        return Math.min(Math.max(1.0D, maximum), value + increase);
    }

    /** Gradually returns exertion to its neutral multiplier. */
    public static double decayExertionMultiplier(double current, double decayPerSecond) {
        return Math.max(1.0D, Math.max(1.0D, current) - Math.max(0.0D, decayPerSecond));
    }

    public static boolean recoveryDelayElapsed(long now, long lastChant, long delayTicks) {
        return now >= lastChant && now - lastChant >= Math.max(0L, delayTicks);
    }

    /** Returns passive Chant strain recovery, or zero during the recovery delay or sustained control. */
    public static double passiveStrainRecovery(double recoveryPerSecond, double elapsedSeconds,
                                               long now, long lastActivity, long recoveryDelayMillis,
                                               boolean resting, double restingMultiplier,
                                               boolean sustaining) {
        if (sustaining || !recoveryDelayElapsed(now, lastActivity, recoveryDelayMillis)) return 0.0D;
        double rest = resting ? Math.max(1.0D, restingMultiplier) : 1.0D;
        return Math.max(0.0D, recoveryPerSecond) * Math.max(0.0D, elapsedSeconds) * rest;
    }

    public static double recoverStrain(double current, double recovery) {
        return Math.max(0.0D, Math.max(0.0D, current) - Math.max(0.0D, recovery));
    }

    public static double nextStrain(double current, double added, double maximum) {
        return Math.max(0.0D, Math.min(Math.max(0.0D, maximum), Math.max(0.0D, current) + Math.max(0.0D, added)));
    }

    public static boolean fitsStrain(double current, double added, double maximum) {
        return Math.max(0.0D, current) < Math.max(0.0D, maximum)
                && Math.max(0.0D, current) + Math.max(0.0D, added) <= Math.max(0.0D, maximum);
    }
}
