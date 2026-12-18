package astramusfate.wizardry_tales.data.cap;

/** Dependency-free checks for the configured level and effect math used by player stats. */
public final class StatProgressionSelfTest {
    private StatProgressionSelfTest() { }

    public static void main(String[] args) {
        equal(0.0D, StatProgression.level(-10, 500, 100), "negative experience remains level zero");
        equal(1.0D, StatProgression.level(2000, 2000, 20), "Constitution cost advances one configured level");
        equal(20.0D, StatProgression.level(80000, 2000, 20), "Constitution respects its configured maximum");
        equal(100.0D, StatProgression.level(100000, 500, 100), "Agility respects its configured maximum");
        equal(40000.0D, StatProgression.capExperience(StatIds.con_id, 80000L),
                "Constitution experience cannot exceed cost times maximum");
        equal(2.0D, StatProgression.constitutionHealthBonus(1.0D), "one Constitution level adds two health");
        equal(1.0D, StatProgression.agilitySpeedBonus(100.0D), "one hundred Agility levels double base speed");
        equal(0.8D, StatProgression.intelligenceCooldownMultiplier(20.0D),
                "twenty Intelligence levels reduce wand cooldown by twenty percent");
        equal(1.1D, StatProgression.intelligenceDamageMultiplier(20.0D),
                "twenty Intelligence levels increase wand damage potency by ten percent");
    }

    private static void equal(double expected, double actual, String message) {
        if (Math.abs(expected - actual) > 0.000001D) {
            throw new AssertionError(message + ": expected " + expected + ", got " + actual);
        }
    }
}
