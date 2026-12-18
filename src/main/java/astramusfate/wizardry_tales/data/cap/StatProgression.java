package astramusfate.wizardry_tales.data.cap;

import astramusfate.wizardry_tales.data.Tales;

/** Shared stat caps, configured levels, and the per-level effects used by the status system. */
public final class StatProgression {
    private StatProgression() { }

    public static double level(long experience, int cost, int maximum) {
        if (experience <= 0L || cost <= 0 || maximum <= 0) return 0.0D;
        return Math.min((double) experience / cost, maximum);
    }

    public static int capExperience(int statId, long experience) {
        int cost = costFor(statId);
        int maximum = maximumFor(statId);
        if (cost <= 0 || maximum <= 0) return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, experience));
        long limit = Math.min((long) Integer.MAX_VALUE, (long) cost * maximum);
        return (int) Math.max(0L, Math.min(limit, experience));
    }

    public static double level(ISoul soul, int statId) {
        return soul == null ? 0.0D : level(soul.getStat(statId), costFor(statId), maximumFor(statId));
    }

    public static int displayedLevel(ISoul soul, int statId) {
        return (int) Math.floor(level(soul, statId));
    }

    public static int costFor(int statId) {
        if (Tales.stats == null) return 1;
        switch (statId) {
            case StatIds.str_id: return Math.max(1, Tales.stats.str_cost);
            case StatIds.con_id: return Math.max(1, Tales.stats.con_cost);
            case StatIds.agi_id: return Math.max(1, Tales.stats.agi_cost);
            case StatIds.int_id: return Math.max(1, Tales.stats.int_cost);
            default: return 1;
        }
    }

    public static int maximumFor(int statId) {
        if (Tales.stats == null) return 1;
        switch (statId) {
            case StatIds.str_id: return Math.max(1, Tales.stats.str_max);
            case StatIds.con_id: return Math.max(1, Tales.stats.con_max);
            case StatIds.agi_id: return Math.max(1, Tales.stats.agi_max);
            case StatIds.int_id: return Math.max(1, Tales.stats.int_max);
            default: return 1;
        }
    }

    public static double strengthDamageBonus(double level) {
        return Math.max(0.0D, level);
    }

    public static double constitutionHealthBonus(double level) {
        return Math.max(0.0D, level) * 2.0D;
    }

    public static double agilitySpeedBonus(double level) {
        return Math.max(0.0D, level) / 100.0D;
    }

    public static double intelligenceCooldownMultiplier(double level) {
        return 1.0D - Math.min(0.50D, Math.max(0.0D, level) * 0.01D);
    }

    public static double intelligenceDamageMultiplier(double level) {
        return 1.0D + Math.min(0.10D, Math.max(0.0D, level) * 0.005D);
    }
}
