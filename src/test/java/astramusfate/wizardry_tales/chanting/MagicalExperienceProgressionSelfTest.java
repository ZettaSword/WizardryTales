package astramusfate.wizardry_tales.chanting;

/** Dependency-free checks for shared Magical Experience threshold accounting. */
public final class MagicalExperienceProgressionSelfTest {
    private MagicalExperienceProgressionSelfTest() {}

    public static void main(String[] args) {
        require(ChantSkillTree.costForPoint(0, 500, 0.08D) == 500L, "first threshold");
        require(ChantSkillTree.costForPoint(1, 500, 0.08D) == 584L, "second threshold");
        require(ChantSkillTree.costForPoint(2, 500, 0.08D) == 673L, "third threshold");
        require(ChantSkillTree.totalThresholdForPoints(3, 500, 0.08D) == 1757L,
                "cumulative threshold");
        require(ChantSkillTree.pointsFromMagicalExperience(499L, 30, 500, 0.08D) == 0,
                "partial first point");
        require(ChantSkillTree.pointsFromMagicalExperience(500L, 30, 500, 0.08D) == 1,
                "first point boundary");
        require(ChantSkillTree.pointsFromMagicalExperience(1083L, 30, 500, 0.08D) == 1,
                "partial second point");
        require(ChantSkillTree.pointsFromMagicalExperience(1084L, 30, 500, 0.08D) == 2,
                "second point boundary");
        require(ChantSkillTree.pointsFromMagicalExperience(Long.MAX_VALUE, 2, 500, 0.08D) == 2,
                "configured maximum");
        System.out.println("Passed Magical Experience threshold growth, boundaries and point cap.");
    }

    private static void require(boolean condition, String name) {
        if (!condition) throw new AssertionError("Magical Experience check failed: " + name);
    }
}
