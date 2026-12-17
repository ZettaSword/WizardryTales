package astramusfate.wizardry_tales.chanting;

/** Reproducible, dependency-free checks for the strain arithmetic used by MagicalLoad. */
public final class MagicLoadMathSelfTest {
    private MagicLoadMathSelfTest() {}

    public static void main(String[] args) {
        int wandTreeCost = branchDefaultCost(ChantSkillTree.Branch.WAND);
        int chantTreeCost = branchDefaultCost(ChantSkillTree.Branch.CHANTING);
        equal(30.0D, wandTreeCost, "complete Wand Casting tree cost");
        equal(30.0D, chantTreeCost, "complete Chanting tree cost");
        int pointPool = ChantSkillTree.getPointPool();
        check(pointPool >= wandTreeCost && pointPool < wandTreeCost + chantTreeCost,
                "default shared pool completes one tree but not both");

        equal(4.0D, MagicLoadMath.strainCost(1.0D, 0.5D, 2, 2.0D),
                "strain scales with workload and spell magnitude");
        equal(4.7D, MagicLoadMath.finalChantStrain(0.0D, 0.5D, 0.2D, 1.0D, 4.7D),
                "minimum strain is applied after racial and specialization reductions");
        equal(0.000001D, MagicLoadMath.finalChantStrain(0.0D, 0.0D, 0.0D, 1.0D, 0.0D),
                "a zero override cannot round a successful Chant to zero strain");
        equal(23.5D, MagicLoadMath.finalChantStrain(0.0D, 0.0D, 0.0D, 5.0D, 4.7D),
                "exertion increases even minimum-cost Chants");

        double exertion = 1.0D;
        exertion = MagicLoadMath.nextExertionMultiplier(exertion, 0.5D, 1.0D, 0.25D,
                3.0D, 0.15D, 5.0D, 0.05D, 5.0D);
        equal(1.25D, exertion, "sub-second Chant exertion increase");
        exertion = MagicLoadMath.nextExertionMultiplier(exertion, 2.0D, 1.0D, 0.25D,
                3.0D, 0.15D, 5.0D, 0.05D, 5.0D);
        equal(1.40D, exertion, "one-to-three second increase is shared across powers");
        exertion = MagicLoadMath.nextExertionMultiplier(exertion, 4.0D, 1.0D, 0.25D,
                3.0D, 0.15D, 5.0D, 0.05D, 5.0D);
        equal(1.45D, exertion, "three-to-five second exertion increase");
        exertion = MagicLoadMath.nextExertionMultiplier(exertion, 6.0D, 1.0D, 0.25D,
                3.0D, 0.15D, 5.0D, 0.05D, 5.0D);
        equal(1.45D, exertion, "casts after five seconds do not increase exertion");
        double decayed = MagicLoadMath.decayExertionMultiplier(5.0D, 0.25D);
        equal(4.75D, decayed, "exertion decays gradually");
        for (int i = 0; i < 20; i++) decayed = MagicLoadMath.decayExertionMultiplier(decayed, 0.25D);
        equal(1.0D, decayed, "exertion decay cannot fall below neutral");
        check(!MagicLoadMath.recoveryDelayElapsed(14999L, 0L, 15000L),
                "strain recovery waits for the configured delay");
        check(MagicLoadMath.recoveryDelayElapsed(15000L, 0L, 15000L),
                "strain recovery starts after the configured delay");
        equal(0.0D, MagicLoadMath.passiveStrainRecovery(0.5D, 1.0D, 14999L, 0L,
                15000L, false, 2.0D, false), "no strain recovery before the delay");
        equal(0.0D, MagicLoadMath.passiveStrainRecovery(0.5D, 1.0D, 30000L, 0L,
                15000L, false, 2.0D, true), "sustained Chanting prevents passive recovery");
        equal(0.5D, MagicLoadMath.passiveStrainRecovery(0.5D, 1.0D, 15000L, 0L,
                15000L, false, 2.0D, false), "passive recovery begins after the delay");
        equal(1.0D, MagicLoadMath.passiveStrainRecovery(0.5D, 1.0D, 15000L, 0L,
                15000L, true, 2.0D, false), "resting improves recovery after the delay");

        double spamStrain = 0.0D;
        double spamExertion = 1.0D;
        long spamTimeMillis = 0L;
        long lastSpamCastMillis = 0L;
        int successfulWeakCasts = 0;
        while (successfulWeakCasts < 200 && spamStrain < 100.0D) {
            double recovery = MagicLoadMath.passiveStrainRecovery(0.5D, 0.25D,
                    spamTimeMillis, lastSpamCastMillis, 15000L, false, 2.0D, false);
            equal(0.0D, recovery, "continuous casts keep the recovery delay active");
            spamStrain = MagicLoadMath.recoverStrain(spamStrain, recovery);
            if (successfulWeakCasts > 0) {
                // Alternating powers shares this one player exertion value; no per-power reset exists.
                String power = successfulWeakCasts % 2 == 0 ? "attack" : "apply";
                check(!power.isEmpty(), "alternating power name is available");
                spamExertion = MagicLoadMath.nextExertionMultiplier(spamExertion, 0.25D,
                        1.0D, 0.25D, 3.0D, 0.15D, 5.0D, 0.05D, 5.0D);
            }
            double cost = MagicLoadMath.finalChantStrain(0.0D, 1.0D, 1.0D,
                    spamExertion, 4.7D);
            if (!MagicLoadMath.fitsStrain(spamStrain, cost, 100.0D)) break;
            spamStrain = MagicLoadMath.nextStrain(spamStrain, cost, 100.0D);
            successfulWeakCasts++;
            lastSpamCastMillis = spamTimeMillis;
            spamTimeMillis += 250L;
        }
        check(successfulWeakCasts < 200, "200 rapid weak casts cannot avoid exhaustion");
        check(spamStrain > 0.0D, "every successful weak Chant adds strain");
        equal(10.0D, successfulWeakCasts, "ten rapid weak Chants use the default tolerance");
        check(spamStrain >= 99.8D, "ten rapid casts leave the strain bar effectively full");
        double nextSpamExertion = MagicLoadMath.nextExertionMultiplier(spamExertion, 0.25D,
                1.0D, 0.25D, 3.0D, 0.15D, 5.0D, 0.05D, 5.0D);
        double nextSpamCost = MagicLoadMath.finalChantStrain(0.0D, 1.0D, 1.0D,
                nextSpamExertion, 4.7D);
        check(!MagicLoadMath.fitsStrain(spamStrain, nextSpamCost, 100.0D),
                "exhaustion rejects a whole cast instead of partially weakening it");

        double cappedExertion = 1.0D;
        for (int i = 0; i < 32; i++) {
            cappedExertion = MagicLoadMath.nextExertionMultiplier(cappedExertion, 0.25D,
                    1.0D, 0.25D, 3.0D, 0.15D, 5.0D, 0.05D, 5.0D);
        }
        equal(5.0D, cappedExertion, "repeated rapid casting still respects the exertion cap");

        double fractional = 0.0D;
        for (int i = 0; i < 100; i++) {
            fractional = MagicLoadMath.nextStrain(fractional, 0.001D, 100.0D);
        }
        equal(0.1D, fractional, "small fractional strain accumulates without integer rounding");

        double strain = 0.0D;
        strain = MagicLoadMath.nextStrain(strain, 15.0D, 100.0D);
        strain = MagicLoadMath.nextStrain(strain, 15.0D, 100.0D);
        equal(30.0D, strain, "repeated successful casts keep accumulated strain");
        check(MagicLoadMath.fitsStrain(strain, 15.0D, 100.0D), "strain below exhaustion limit permits cast");
        check(!MagicLoadMath.fitsStrain(95.0D, 10.0D, 100.0D), "projected strain above limit rejects cast");
        equal(30.0D, MagicLoadMath.nextStrain(strain, -0.5D, 100.0D),
                "negative additions do not erase strain");

        double[] expectedReductions = {0.15D, 0.30D, 0.45D, 0.60D, 0.75D, 0.90D};
        for (int potency = 1; potency <= expectedReductions.length; potency++) {
            double reduction = FrostCoatingManager.hardnessReduction(potency);
            equal(expectedReductions[potency - 1], reduction, "frost hardness reduction at potency " + potency);
            equal(1.0D / (1.0D - reduction), FrostCoatingManager.miningSpeedMultiplier(potency),
                    "frost mining-speed multiplier at potency " + potency);
        }
        double oldPerLevel = astramusfate.wizardry_tales.data.Tales.chanting.frostHardnessReductionPerPotency;
        double oldMaximum = astramusfate.wizardry_tales.data.Tales.chanting.frostMaximumHardnessReduction;
        astramusfate.wizardry_tales.data.Tales.chanting.frostHardnessReductionPerPotency = 0.2D;
        astramusfate.wizardry_tales.data.Tales.chanting.frostMaximumHardnessReduction = 0.7D;
        equal(0.7D, FrostCoatingManager.hardnessReduction(6), "configured frost hardness cap");
        astramusfate.wizardry_tales.data.Tales.chanting.frostHardnessReductionPerPotency = oldPerLevel;
        astramusfate.wizardry_tales.data.Tales.chanting.frostMaximumHardnessReduction = oldMaximum;
        System.out.println("Magic load and frost coating math: all checks passed.");
    }

    private static int branchDefaultCost(ChantSkillTree.Branch branch) {
        int total = 0;
        for (ChantSkillTree.Node node : ChantSkillTree.getNodes(branch)) {
            total += node.maxRanks * node.costPerRank;
        }
        return total;
    }

    private static void equal(double expected, double actual, String label) {
        if (Math.abs(expected - actual) > 0.000001D) {
            throw new AssertionError(label + ": expected " + expected + ", got " + actual);
        }
    }

    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError(label);
    }
}
