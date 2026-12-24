package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.ChantingPermissions;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.common.util.Constants;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Shared, persistent skill-point trees for Wand Casting and Chanting. */
public final class ChantSkillTree {
    public enum Branch { WAND, CHANTING }

    public static final class Node {
        public final String id;
        public final String name;
        public final String description;
        public final Branch branch;
        public final int maxRanks;
        public final int costPerRank;
        public final String[] prerequisites;

        private Node(String id, String name, String description, Branch branch,
                     int maxRanks, int costPerRank, String... prerequisites) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.branch = branch;
            this.maxRanks = maxRanks;
            this.costPerRank = costPerRank;
            this.prerequisites = prerequisites;
        }
    }

    private static final String DATA_KEY = "wizardry_tales_skill_tree";
    private static final String RANKS_KEY = "NodeRanks";
    private static final String EARNED_KEY = "SkillPointsEarned";
    private static final String HIGHEST_XP_LEVEL_KEY = "HighestExperienceLevel";
    private static final String XP_POINTS_KEY = "CurrentLevelSkillPoints";
    private static final String BONUS_POINTS_KEY = "NonExperienceSkillPoints";
    private static final String XP_PROGRESS_INITIALIZED_KEY = "CurrentLevelProgressInitialized";
    private static final String MAGICAL_XP_KEY = "MagicalExperience";
    private static final String MAGICAL_XP_FRACTION_KEY = "MagicalExperienceFraction";
    private static final String MAGICAL_XP_MIGRATED_KEY = "MagicalExperienceMigrated";
    private static final String XP_LAST_ACTION_KEY = "MagicalExperienceLastAction";
    private static final String XP_LAST_ACTION_TICK_KEY = "MagicalExperienceLastActionTick";
    private static final String XP_ACTION_STREAK_KEY = "MagicalExperienceActionStreak";
    private static final String XP_AUTO_WINDOW_KEY = "AutomatedExperienceWindowMillis";
    private static final String XP_AUTO_WINDOW_TOTAL_KEY = "AutomatedExperienceWindowTotal";
    private static final String MAGICAL_XP_LAST_SYNC_KEY = "MagicalExperienceLastSyncTick";
    private static final String MIGRATED_KEY = "LegacyAffinityMigrated";
    private static final int LEGACY_XP_LEVELS_PER_POINT_DEFAULT = 5;
    private static final Map<String, Node> NODES = new LinkedHashMap<>();
    private static int clientEarned;
    private static int clientSpent;
    private static int clientPointPool = 30;
    private static boolean clientTreeEnabled = true;
    private static boolean clientResetEnabled = true;
    private static long clientMagicalExperience;
    private static long clientMagicalExperienceProgress;
    private static long clientMagicalExperienceRequired;
    private static String[] clientNodeCostOverrides = new String[0];
    private static String[] clientNodePrerequisiteOverrides = new String[0];
    private static String[] clientFeatureNodeOverrides = new String[0];
    private static double clientWandManaReductionPerRank = 0.04D;
    private static double clientWandCastSpeedPerRank = 0.06D;
    private static double clientWandPotencyPerRank = 0.04D;
    private static double clientWandMasteryPotencyPerRank = 0.02D;
    private static double clientWandCooldownReductionPerRank = 0.05D;
    private static double clientChantManaReductionPerRank = 0.04D;
    private static double clientChantPotencyPerRank = 0.04D;
    private static double clientStrainReductionPerSkillRank = 0.08D;
    private static Map<String, Integer> clientRanks = new LinkedHashMap<>();
    private static boolean clientBypass;

    static {
        // Each complete branch costs 30 points. The default shared pool is 30,
        // so a player can fully specialize in one discipline, but cannot fully
        // complete both trees without a server administrator changing settings.
        node("wand_efficiency", "Efficient Casting", "Reduces mana spent by wand spells.", Branch.WAND, 5, 1);
        node("wand_speed", "Quick Casting", "Reduces wand spell charge-up time.", Branch.WAND, 5, 1, "wand_efficiency:5");
        node("wand_potency", "Focused Power", "Increases the potency of wand spells.", Branch.WAND, 5, 1, "wand_speed:5");
        node("wand_cooldown", "Swift Recovery", "Reduces wand spell cooldowns.", Branch.WAND, 5, 1, "wand_potency:5");
        node("wand_focus", "Wand Control", "Improves the potency of wand spells.", Branch.WAND, 5, 1, "wand_cooldown:5");
        // Keep the legacy node id so existing allocations remain invested; the node now grants a wand-only potency bonus.
        node("wand_resilience", "Wand Mastery", "Increases wand spell potency. Magical Strain applies only to Chanting.", Branch.WAND, 5, 1, "wand_focus:5");

        node("chanting_apprentice", "Chanting Foundation", "Unlocks basic Chanting techniques.", Branch.CHANTING, 1, 1);
        node("chanting_practitioner", "Chanting Practice", "Unlocks more involved powers and shapes.", Branch.CHANTING, 1, 2, "chanting_apprentice:1");
        node("chanting_expert", "Chanting Expertise", "Unlocks advanced magic, including Restore.", Branch.CHANTING, 1, 3, "chanting_practitioner:1");
        node("chanting_master", "Chanting Mastery", "Unlocks the highest capability tier.", Branch.CHANTING, 1, 4, "chanting_expert:1");
        node("chanting_efficiency", "Economical Voice", "Reduces mana spent by chants.", Branch.CHANTING, 5, 1, "chanting_apprentice:1");
        node("chanting_potency", "Forceful Voice", "Increases chant power and potency.", Branch.CHANTING, 5, 1, "chanting_practitioner:1");
        node("chanting_focus", "Resonant Voice", "Improves the potency of Chanting spells.", Branch.CHANTING, 5, 1, "chanting_expert:1");
        node("chanting_resilience", "Voice of Endurance", "Reduces magical strain from chants.", Branch.CHANTING, 5, 1, "chanting_master:1");
    }

    private ChantSkillTree() {}

    private static void node(String id, String name, String description, Branch branch,
                             int maxRanks, int costPerRank, String... prerequisites) {
        NODES.put(id, new Node(id, name, description, branch, maxRanks, costPerRank, prerequisites));
    }

    public static List<Node> getNodes(Branch branch) {
        List<Node> result = new ArrayList<>();
        for (Node node : NODES.values()) if (node.branch == branch) result.add(node);
        return Collections.unmodifiableList(result);
    }

    public static Node getNode(String id) { return id == null ? null : NODES.get(id.toLowerCase(java.util.Locale.ROOT)); }

    public static int getCostPerRank(Node node) {
        if (node == null) return 1;
        String[] overrides = Tales.chanting.skillNodeCostOverrides;
        if (overrides != null) {
            for (String entry : overrides) {
                if (entry == null) continue;
                String[] pair = entry.split("=", 2);
                if (pair.length == 2 && pair[0].trim().equalsIgnoreCase(node.id)) {
                    return Math.max(1, Math.min(20, parseInt(pair[1].trim(), node.costPerRank)));
                }
            }
        }
        return node.costPerRank;
    }

    public static int getClientCostPerRank(Node node) {
        if (node == null) return 1;
        for (String entry : clientNodeCostOverrides) {
            if (entry == null) continue;
            String[] pair = entry.split("=", 2);
            if (pair.length == 2 && pair[0].trim().equalsIgnoreCase(node.id)) {
                return Math.max(1, Math.min(20, parseInt(pair[1].trim(), node.costPerRank)));
            }
        }
        return node.costPerRank;
    }

    public static String[] getPrerequisites(Node node) {
        if (node == null) return new String[0];
        String[] overrides = Tales.chanting.skillNodePrerequisiteOverrides;
        if (overrides != null) {
            for (String entry : overrides) {
                if (entry == null) continue;
                String[] pair = entry.split("=", 2);
                if (pair.length != 2 || !pair[0].trim().equalsIgnoreCase(node.id)) continue;
                String value = pair[1].trim();
                if (value.isEmpty() || "none".equalsIgnoreCase(value)) return new String[0];
                List<String> valid = new ArrayList<>();
                boolean invalid = false;
                for (String requirement : value.split("\\|")) {
                    String[] parts = requirement.trim().split(":", 2);
                    if (parts.length == 0) continue;
                    String requiredId = parts[0].trim().toLowerCase(java.util.Locale.ROOT);
                    Node required = NODES.get(requiredId);
                    if (required == null) { invalid = true; break; }
                    int rank = parts.length == 2 ? parseInt(parts[1].trim(), 1) : 1;
                    valid.add(requiredId + ":" + Math.max(1, Math.min(required.maxRanks, rank)));
                }
                if (invalid) return node.prerequisites;
                return valid.toArray(new String[0]);
            }
        }
        return node.prerequisites;
    }

    public static String[] getClientPrerequisites(Node node) {
        if (node == null) return new String[0];
        for (String entry : clientNodePrerequisiteOverrides) {
            if (entry == null) continue;
            String[] pair = entry.split("=", 2);
            if (pair.length != 2 || !pair[0].trim().equalsIgnoreCase(node.id)) continue;
            String value = pair[1].trim();
            if (value.isEmpty() || "none".equalsIgnoreCase(value)) return new String[0];
            List<String> valid = new ArrayList<>();
            boolean invalid = false;
            for (String requirement : value.split("\\|")) {
                String[] parts = requirement.trim().split(":", 2);
                if (parts.length == 0) continue;
                String requiredId = parts[0].trim().toLowerCase(java.util.Locale.ROOT);
                Node required = NODES.get(requiredId);
                if (required == null) { invalid = true; break; }
                int rank = parts.length == 2 ? parseInt(parts[1].trim(), 1) : 1;
                valid.add(requiredId + ":" + Math.max(1, Math.min(required.maxRanks, rank)));
            }
            if (invalid) return node.prerequisites;
            return valid.toArray(new String[0]);
        }
        return node.prerequisites;
    }

    /** Server configuration snapshot sent with the player's Codex state. */
    public static String getConfigSnapshot() {
        Tales.Chanting config = Tales.chanting;
        return "6\n" + getPointPool() + "\n" + bool(config.skillTreeEnabled) + "\n"
                + bool(config.skillTreeResetEnabled) + "\n"
                + joinConfig(config.skillNodeCostOverrides) + "\n"
                + joinConfig(config.skillNodePrerequisiteOverrides) + "\n"
                + joinConfig(config.chantingFeatureNodeRequirements) + "\n"
                + config.wandManaReductionPerRank + "\n" + config.wandCastSpeedPerRank + "\n"
                + config.wandPotencyPerRank + "\n" + config.wandMasteryPotencyPerRank + "\n"
                + config.wandCooldownReductionPerRank + "\n"
                + config.chantManaReductionPerRank + "\n" + config.chantPotencyPerRank + "\n"
                + config.strainReductionPerSkillRank;
    }

    public static void applyClientConfigSnapshot(String snapshot) {
        if (snapshot == null || snapshot.isEmpty()) return;
        String[] values = snapshot.split("\\n", -1);
        if (values.length < 15 || !"6".equals(values[0])) return;
        clientPointPool = Math.max(20, Math.min(200, parseInt(values[1], clientPointPool)));
        clientTreeEnabled = parseBoolean(values[2], clientTreeEnabled);
        clientResetEnabled = parseBoolean(values[3], clientResetEnabled);
        clientNodeCostOverrides = splitConfig(values[4]);
        clientNodePrerequisiteOverrides = splitConfig(values[5]);
        clientFeatureNodeOverrides = splitConfig(values[6]);
        clientWandManaReductionPerRank = parseDouble(values[7], clientWandManaReductionPerRank);
        clientWandCastSpeedPerRank = parseDouble(values[8], clientWandCastSpeedPerRank);
        clientWandPotencyPerRank = parseDouble(values[9], clientWandPotencyPerRank);
        clientWandMasteryPotencyPerRank = parseDouble(values[10], clientWandMasteryPotencyPerRank);
        clientWandCooldownReductionPerRank = parseDouble(values[11], clientWandCooldownReductionPerRank);
        clientChantManaReductionPerRank = parseDouble(values[12], clientChantManaReductionPerRank);
        clientChantPotencyPerRank = parseDouble(values[13], clientChantPotencyPerRank);
        clientStrainReductionPerSkillRank = parseDouble(values[14], clientStrainReductionPerSkillRank);
    }

    private static String joinConfig(String[] values) {
        if (values == null || values.length == 0) return "";
        StringBuilder result = new StringBuilder();
        for (String value : values) {
            if (value == null || value.trim().isEmpty()) continue;
            if (result.length() > 0) result.append(';');
            result.append(value.trim());
        }
        return result.toString();
    }

    private static String[] splitConfig(String value) {
        if (value == null || value.trim().isEmpty()) return new String[0];
        return value.split(";", -1);
    }

    private static String bool(boolean value) { return value ? "1" : "0"; }

    private static boolean parseBoolean(String value, boolean fallback) {
        if ("1".equals(value) || "true".equalsIgnoreCase(value)) return true;
        if ("0".equals(value) || "false".equalsIgnoreCase(value)) return false;
        return fallback;
    }

    private static double parseDouble(String value, double fallback) {
        try { return Math.max(0.0D, Double.parseDouble(value)); }
        catch (NumberFormatException ignored) { return fallback; }
    }

    private static NBTTagCompound getTreeData(EntityPlayer player, boolean create) {
        if (player == null || player.world.isRemote) return new NBTTagCompound();
        NBTTagCompound entityData = player.getEntityData();
        if (!entityData.hasKey(EntityPlayer.PERSISTED_NBT_TAG, Constants.NBT.TAG_COMPOUND)) {
            if (!create) return new NBTTagCompound();
            entityData.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        NBTTagCompound persisted = entityData.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if (!persisted.hasKey(DATA_KEY, Constants.NBT.TAG_COMPOUND)) {
            if (!create) return new NBTTagCompound();
            persisted.setTag(DATA_KEY, new NBTTagCompound());
        }
        return persisted.getCompoundTag(DATA_KEY);
    }

    private static NBTTagCompound getRanks(EntityPlayer player, boolean create) {
        NBTTagCompound data = getTreeData(player, create);
        if (!data.hasKey(RANKS_KEY, Constants.NBT.TAG_COMPOUND)) {
            if (!create) return new NBTTagCompound();
            data.setTag(RANKS_KEY, new NBTTagCompound());
        }
        return data.getCompoundTag(RANKS_KEY);
    }

    private static void migrateLegacyAffinity(EntityPlayer player) {
        if (player == null || player.world.isRemote) return;
        NBTTagCompound tree = getTreeData(player, true);
        if (tree.getBoolean(MIGRATED_KEY)) return;

        NBTTagCompound persisted = player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        NBTTagCompound codex = persisted.getCompoundTag(ChantingCodex.DATA_KEY);
        boolean hasLegacyCodexProgress = codex.hasKey("Affinity") || codex.hasKey("Challenges")
                || codex.hasKey("Unlocks");
        boolean hasSavedSkillProgress = tree.hasKey(EARNED_KEY) || tree.hasKey(XP_POINTS_KEY)
                || tree.hasKey(BONUS_POINTS_KEY) || tree.hasKey(HIGHEST_XP_LEVEL_KEY)
                || !getRanks(player, false).hasNoTags();
        if (!hasLegacyCodexProgress && !hasSavedSkillProgress) {
            tree.setBoolean(MIGRATED_KEY, true);
            return;
        }
        float oldAffinity;
        if (codex.hasKey("Affinity")) {
            oldAffinity = codex.getFloat("Affinity");
        } else {
            // Some saves had Codex discoveries before the percentage was first
            // calculated. Recreate the old default estimate from that saved
            // progress so migration does not erase their earned progression.
            NBTTagList challenges = codex.getTagList("Challenges", Constants.NBT.TAG_STRING);
            NBTTagList unlocked = codex.getTagList("Unlocks", Constants.NBT.TAG_STRING);
            float challengeProgress = Math.min(60.0F, challenges.tagCount() * 2.0F);
            float unlockProgress = ChantingCodex.featureCount() == 0 ? 0.0F
                    : 40.0F * unlocked.tagCount() / ChantingCodex.featureCount();
            oldAffinity = Math.max(challengeProgress, unlockProgress);
        }
        oldAffinity = Math.max(0.0F, Math.min(100.0F, oldAffinity));
        if (!tree.hasKey(EARNED_KEY)) {
            tree.setInteger(EARNED_KEY, Math.round(getPointPool() * oldAffinity / 100.0F));
        }
        // Convert the legacy percentage once, then retire only old affinity state.
        codex.removeTag("Affinity");
        codex.removeTag("AttunedPowers");
        codex.removeTag("AttunementChangedAt");
        codex.removeTag("AffinityUsedFeatures");
        codex.removeTag("AffinityAwards");
        tree.setBoolean(MIGRATED_KEY, true);
    }

    private static void migrateMagicalExperience(EntityPlayer player) {
        if (player == null || player.world.isRemote) return;
        NBTTagCompound tree = getTreeData(player, true);
        if (tree.getBoolean(MAGICAL_XP_MIGRATED_KEY)) return;

        boolean hadSavedSkillProgress = tree.hasKey(EARNED_KEY) || tree.hasKey(XP_POINTS_KEY)
                || tree.hasKey(BONUS_POINTS_KEY) || tree.hasKey(HIGHEST_XP_LEVEL_KEY)
                || !getRanks(player, false).hasNoTags();
        if (!hadSavedSkillProgress) {
            tree.setLong(MAGICAL_XP_KEY, 0L);
            tree.setDouble(MAGICAL_XP_FRACTION_KEY, 0.0D);
            tree.setInteger(EARNED_KEY, 0);
            tree.setInteger(XP_POINTS_KEY, 0);
            tree.setInteger(BONUS_POINTS_KEY, 0);
            tree.setBoolean(MAGICAL_XP_MIGRATED_KEY, true);
            tree.setBoolean(XP_PROGRESS_INITIALIZED_KEY, true);
            return;
        }

        int pool = getPointPool();
        int oldInterval = Math.max(1, Math.min(100,
                Tales.chanting.legacySkillPointExperienceLevelsPerPoint));
        int savedEarned = Math.max(0, tree.getInteger(EARNED_KEY));
        int savedSpent = getStoredSpentForMigration(player);
        boolean hadXpSnapshot = tree.hasKey(XP_POINTS_KEY);
        int oldXpPoints = hadXpSnapshot
                ? Math.max(0, Math.min(pool, tree.getInteger(XP_POINTS_KEY)))
                : Math.max(0, Math.min(pool, Math.max(0, player.experienceLevel) / oldInterval));
        // The last saved XP snapshot can lag behind vanilla XP if a player earned
        // levels immediately before saving. Keep the larger defensible value.
        oldXpPoints = Math.max(oldXpPoints,
                Math.max(0, Math.min(pool, Math.max(0, player.experienceLevel) / oldInterval)));
        int preserved = Math.max(Math.max(savedEarned, savedSpent), oldXpPoints);

        int oldBonus = Math.max(0, tree.getInteger(BONUS_POINTS_KEY));
        int bonusPoints = Math.max(oldBonus, Math.max(0, preserved - oldXpPoints));
        if (oldXpPoints + bonusPoints > Math.max(pool, preserved)) {
            bonusPoints = Math.max(0, Math.max(pool, preserved) - oldXpPoints);
        }

        int levelRemainder = Math.max(0, player.experienceLevel) % oldInterval;
        double fractionalLevelProgress = levelRemainder / (double) oldInterval;
        double initialXp = totalThresholdForPoints(oldXpPoints)
                + fractionalLevelProgress * costForPoint(oldXpPoints);
        long storedXp = Math.max(0L, (long) Math.floor(initialXp));
        double fraction = Math.max(0.0D, initialXp - storedXp);

        tree.setLong(MAGICAL_XP_KEY, storedXp);
        tree.setDouble(MAGICAL_XP_FRACTION_KEY, fraction);
        tree.setInteger(EARNED_KEY, preserved);
        tree.setInteger(XP_POINTS_KEY, oldXpPoints);
        tree.setInteger(BONUS_POINTS_KEY, bonusPoints);
        tree.setInteger(HIGHEST_XP_LEVEL_KEY, Math.max(0, player.experienceLevel));
        tree.setBoolean(XP_PROGRESS_INITIALIZED_KEY, true);
        tree.setBoolean(MAGICAL_XP_MIGRATED_KEY, true);
    }

    private static int getStoredSpentForMigration(EntityPlayer player) {
        NBTTagCompound ranks = getRanks(player, false);
        int spent = 0;
        for (Node node : NODES.values()) {
            int rank = Math.max(0, Math.min(node.maxRanks, ranks.getInteger(node.id)));
            spent += rank * getCostPerRank(node);
        }
        return spent;
    }

    public static int getPointPool() { return Math.max(20, Math.min(200, Tales.chanting.skillPointPool)); }

    public static int getClientPointPool() { return clientPointPool; }

    private static long costForPoint(int pointsAlreadyEarned) {
        return costForPoint(pointsAlreadyEarned, Tales.chanting.magicalExperienceBaseThreshold,
                Tales.chanting.magicalExperienceGrowthPerPoint);
    }

    static long costForPoint(int pointsAlreadyEarned, int configuredBase, double configuredGrowth) {
        double base = Math.max(100.0D, Math.min(10000.0D, configuredBase));
        double growth = Math.max(0.0D, Math.min(0.5D, configuredGrowth));
        double cost = base * Math.pow(1.0D + growth * Math.max(0, pointsAlreadyEarned), 2.0D);
        return Math.max(1L, Math.min(Long.MAX_VALUE / 4L, (long) Math.ceil(cost)));
    }

    private static long totalThresholdForPoints(int points) {
        return totalThresholdForPoints(points, Tales.chanting.magicalExperienceBaseThreshold,
                Tales.chanting.magicalExperienceGrowthPerPoint);
    }

    static long totalThresholdForPoints(int points, int configuredBase, double configuredGrowth) {
        long total = 0L;
        int bounded = Math.max(0, Math.min(200, points));
        for (int i = 0; i < bounded; i++) {
            long cost = costForPoint(i, configuredBase, configuredGrowth);
            if (Long.MAX_VALUE - total < cost) return Long.MAX_VALUE;
            total += cost;
        }
        return total;
    }

    private static int pointsFromMagicalExperience(long experience) {
        return pointsFromMagicalExperience(experience, getPointPool(),
                Tales.chanting.magicalExperienceBaseThreshold, Tales.chanting.magicalExperienceGrowthPerPoint);
    }

    static int pointsFromMagicalExperience(long experience, int maximumPoints,
                                           int configuredBase, double configuredGrowth) {
        long remaining = Math.max(0L, experience);
        int points = 0;
        int maximum = Math.max(0, Math.min(200, maximumPoints));
        while (points < maximum) {
            long next = costForPoint(points, configuredBase, configuredGrowth);
            if (remaining < next) break;
            remaining -= next;
            points++;
        }
        return points;
    }

    private static double totalMagicalExperience(NBTTagCompound data) {
        return Math.max(0L, data.getLong(MAGICAL_XP_KEY))
                + Math.max(0.0D, Math.min(0.999999D, data.getDouble(MAGICAL_XP_FRACTION_KEY)));
    }

    public static long getMagicalExperience(EntityPlayer player) {
        if (player == null) return 0L;
        if (player.world.isRemote) return clientMagicalExperience;
        migrateLegacyAffinity(player);
        migrateMagicalExperience(player);
        return Math.max(0L, getTreeData(player, true).getLong(MAGICAL_XP_KEY));
    }

    public static long getMagicalExperienceProgress(EntityPlayer player) {
        if (player == null) return 0L;
        if (player.world.isRemote) return clientMagicalExperienceProgress;
        long experience = getMagicalExperience(player);
        int points = pointsFromMagicalExperience(experience);
        if (points >= getPointPool()) return 0L;
        return Math.max(0L, experience - totalThresholdForPoints(points));
    }

    public static long getMagicalExperienceRequired(EntityPlayer player) {
        if (player == null) return 0L;
        if (player.world.isRemote) return clientMagicalExperienceRequired;
        int points = pointsFromMagicalExperience(getMagicalExperience(player));
        return points >= getPointPool() ? 0L : costForPoint(points);
    }

    public static boolean isClientTreeEnabled() { return clientTreeEnabled; }

    public static boolean isClientResetEnabled() { return clientResetEnabled; }

    public static long getClientMagicalExperience() { return clientMagicalExperience; }
    public static long getClientMagicalExperienceProgress() { return clientMagicalExperienceProgress; }
    public static long getClientMagicalExperienceRequired() { return clientMagicalExperienceRequired; }

    public static double getClientWandManaReductionPerRank() { return clientWandManaReductionPerRank; }
    public static double getClientWandCastSpeedPerRank() { return clientWandCastSpeedPerRank; }
    public static double getClientWandPotencyPerRank() { return clientWandPotencyPerRank; }
    public static double getClientWandMasteryPotencyPerRank() { return clientWandMasteryPotencyPerRank; }
    public static double getClientWandCooldownReductionPerRank() { return clientWandCooldownReductionPerRank; }
    public static double getClientChantManaReductionPerRank() { return clientChantManaReductionPerRank; }
    public static double getClientChantPotencyPerRank() { return clientChantPotencyPerRank; }
    public static double getClientStrainReductionPerSkillRank() { return clientStrainReductionPerSkillRank; }

    public static int getEarned(EntityPlayer player) {
        if (player == null) return 0;
        if (player.world.isRemote) return clientEarned;
        migrateLegacyAffinity(player);
        migrateMagicalExperience(player);
        int earned = Math.max(0, Math.min(getPointPool(), getTreeData(player, true).getInteger(EARNED_KEY)));
        // An administrator-granted full tree may exceed the ordinary point pool.
        // Count the granted ranks as spent so they cannot fund additional ranks.
        return hasFullSkillTree(player) ? Math.max(earned, getSpent(player)) : earned;
    }

    public static int getRank(EntityPlayer player, String nodeId) {
        Node node = getNode(nodeId);
        if (player == null || node == null) return 0;
        if (player.world.isRemote) return clientRanks.containsKey(nodeId) ? clientRanks.get(nodeId) : 0;
        if (hasFullSkillTree(player)) return node.maxRanks;
        migrateLegacyAffinity(player);
        migrateMagicalExperience(player);
        return Math.max(0, Math.min(node.maxRanks, getRanks(player, true).getInteger(nodeId)));
    }

    private static boolean hasFullSkillTree(EntityPlayer player) {
        return ChantingPermissions.hasFullSkillTreeGrant(player);
    }

    public static int getSpent(EntityPlayer player) {
        int spent = 0;
        for (Node node : NODES.values()) spent += getRank(player, node.id) * getCostPerRank(node);
        return spent;
    }

    public static int getBranchSpent(EntityPlayer player, Branch branch) {
        int spent = 0;
        for (Node node : NODES.values()) {
            if (node.branch == branch) spent += getRank(player, node.id) * getCostPerRank(node);
        }
        return spent;
    }

    public static int getClientBranchSpent(Branch branch) {
        int spent = 0;
        for (Node node : NODES.values()) {
            if (node.branch == branch) {
                int rank = clientRanks.containsKey(node.id) ? clientRanks.get(node.id) : 0;
                spent += rank * getClientCostPerRank(node);
            }
        }
        return spent;
    }

    public static int getAvailable(EntityPlayer player) {
        return Math.max(0, getEarned(player) - getSpent(player));
    }

    public static boolean bypassesTree(EntityPlayer player) {
        if (player == null || !Tales.chanting.skillTreeBypass) return false;
        return Tales.chanting.skillTreeBypassCreative && player.capabilities.isCreativeMode;
    }

    public static boolean purchase(EntityPlayerMP player, String nodeId) {
        if (player == null || !Tales.chanting.skillTreeEnabled) return false;
        Node node = getNode(nodeId);
        if (node == null || getRank(player, node.id) >= node.maxRanks) return false;
        for (String prerequisite : getPrerequisites(node)) {
            String[] parts = prerequisite.split(":", 2);
            int required = parts.length == 2 ? parseInt(parts[1], 1) : 1;
            if (getRank(player, parts[0]) < required) return false;
        }
        if (getAvailable(player) < getCostPerRank(node)) return false;
        getRanks(player, true).setInteger(node.id, getRank(player, node.id) + 1);
        sync(player);
        player.sendMessage(new TextComponentString("Skill unlocked: " + node.name + " (rank "
                + getRank(player, node.id) + "/" + node.maxRanks + ")."));
        return true;
    }

    public static boolean canPurchase(EntityPlayer player, Node node) {
        if (!Tales.chanting.skillTreeEnabled || player == null || node == null || getRank(player, node.id) >= node.maxRanks
                || getAvailable(player) < getCostPerRank(node)) return false;
        for (String prerequisite : getPrerequisites(node)) {
            String[] parts = prerequisite.split(":", 2);
            if (getRank(player, parts[0]) < (parts.length == 2 ? parseInt(parts[1], 1) : 1)) return false;
        }
        return true;
    }

    public static boolean reset(EntityPlayerMP player) {
        if (player == null || !Tales.chanting.skillTreeResetEnabled) return false;
        getTreeData(player, true).setTag(RANKS_KEY, new NBTTagCompound());
        sync(player);
        player.sendMessage(new TextComponentString("Your magical skill points have been refunded."));
        return true;
    }

    public static boolean setEarned(EntityPlayerMP player, int points) {
        if (player == null) return false;
        migrateLegacyAffinity(player);
        migrateMagicalExperience(player);
        int spent = getSpent(player);
        int value = Math.max(spent, Math.min(getPointPool(), points));
        NBTTagCompound data = getTreeData(player, true);
        int xpPoints = pointsFromMagicalExperience(data.getLong(MAGICAL_XP_KEY));
        if (xpPoints > value) {
            xpPoints = value;
            data.setLong(MAGICAL_XP_KEY, totalThresholdForPoints(xpPoints));
            data.setDouble(MAGICAL_XP_FRACTION_KEY, 0.0D);
        }
        int bonusPoints = Math.max(0, value - xpPoints);
        data.setInteger(EARNED_KEY, value);
        data.setInteger(XP_POINTS_KEY, xpPoints);
        data.setInteger(BONUS_POINTS_KEY, bonusPoints);
        sync(player);
        return true;
    }

    /** Retained as a migration hook for existing login/tick callers; vanilla XP is never read after migration. */
    public static void updateExperienceProgress(EntityPlayer player) {
        if (player == null || player.world.isRemote) return;
        migrateLegacyAffinity(player);
        NBTTagCompound data = getTreeData(player, true);
        migrateMagicalExperience(player);
        if (player instanceof EntityPlayerMP && player.ticksExisted % 20 == 0) {
            long tick = player.world.getTotalWorldTime();
            if (data.getLong(MAGICAL_XP_LAST_SYNC_KEY) != tick) {
                data.setLong(MAGICAL_XP_LAST_SYNC_KEY, tick);
                ChantingCodex.sync((EntityPlayerMP) player);
            }
        }
    }

    /** Awards progression only for successful, paid, non-creative magical actions. */
    public static void recordMagicalAction(EntityPlayerMP player, double manaConsumed, double strainGenerated,
                                           int complexity, boolean automated, String actionKey) {
        if (player == null || player.world.isRemote || player.isCreative() || !Tales.chanting.skillTreeEnabled) return;
        migrateLegacyAffinity(player);
        migrateMagicalExperience(player);
        NBTTagCompound data = getTreeData(player, true);
        int before = Math.max(0, data.getInteger(EARNED_KEY));
        int pointsFromXp = pointsFromMagicalExperience(data.getLong(MAGICAL_XP_KEY));
        if (pointsFromXp >= getPointPool()) return;

        double mana = Math.max(0.0D, manaConsumed);
        if (!Double.isFinite(mana) || mana <= 0.0D) return;
        double strain = Math.max(0.0D, Math.min(100.0D, strainGenerated));
        int tier = Math.max(0, Math.min(4, complexity));
        double reward = (2.0D * Math.sqrt(mana) + 2.0D * Math.log1p(mana)
                + strain * Math.max(0.0D, Tales.chanting.magicalExperienceStrainMultiplier)
                + tier * 1.5D);
        reward *= Math.max(0.0D, automated
                ? Tales.chanting.automatedMagicalExperienceMultiplier
                : (actionKey != null && actionKey.startsWith("wand:")
                    ? Tales.chanting.wandMagicalExperienceMultiplier
                    : Tales.chanting.chantingMagicalExperienceMultiplier));

        long nowTick = player.world.getTotalWorldTime();
        String normalizedAction = actionKey == null ? "magic:unknown" : actionKey.toLowerCase(java.util.Locale.ROOT);
        if (normalizedAction.equals(data.getString(XP_LAST_ACTION_KEY))
                && nowTick - data.getLong(XP_LAST_ACTION_TICK_KEY) <= 40L) {
            int streak = Math.min(1000, Math.max(0, data.getInteger(XP_ACTION_STREAK_KEY)) + 1);
            data.setInteger(XP_ACTION_STREAK_KEY, streak);
            reward *= Math.max(0.25D, 1.0D / Math.sqrt(streak));
        } else {
            data.setInteger(XP_ACTION_STREAK_KEY, 0);
        }
        data.setString(XP_LAST_ACTION_KEY, normalizedAction);
        data.setLong(XP_LAST_ACTION_TICK_KEY, nowTick);
        reward = Math.min(Math.max(1.0D, Tales.chanting.magicalExperienceMaximumPerAction), reward);

        if (automated) {
            long now = player.world.getTotalWorldTime();
            long window = data.getLong(XP_AUTO_WINDOW_KEY);
            if (window <= 0L || now - window >= 1200L || now < window) {
                window = now;
                data.setLong(XP_AUTO_WINDOW_KEY, window);
                data.setInteger(XP_AUTO_WINDOW_TOTAL_KEY, 0);
            }
            int capPerMinute = Math.max(0, Tales.chanting.automatedMagicalExperiencePerMinuteCap);
            int already = Math.max(0, data.getInteger(XP_AUTO_WINDOW_TOTAL_KEY));
            reward = Math.min(reward, Math.max(0, capPerMinute - already));
            data.setInteger(XP_AUTO_WINDOW_TOTAL_KEY,
                    Math.min(capPerMinute, already + (int) Math.ceil(reward)));
        }
        if (reward <= 0.0D) return;

        double accumulated = totalMagicalExperience(data) + reward;
        long stored = Math.max(0L, (long) Math.floor(accumulated));
        double fraction = Math.max(0.0D, accumulated - stored);
        data.setLong(MAGICAL_XP_KEY, stored);
        data.setDouble(MAGICAL_XP_FRACTION_KEY, fraction);

        int newXpPoints = pointsFromMagicalExperience(stored);
        int bonus = Math.max(0, data.getInteger(BONUS_POINTS_KEY));
        int earned = Math.max(before, Math.min(getPointPool(), newXpPoints + bonus));
        data.setInteger(XP_POINTS_KEY, newXpPoints);
        data.setInteger(EARNED_KEY, Math.max(earned,
                Math.min(getPointPool(), getStoredSpentForMigration(player))));
        if (earned > before) {
            player.sendMessage(new TextComponentString("Magical Experience earned a Skill Point. Available: "
                    + Math.max(0, earned - getSpent(player)) + "."));
            sync(player);
        }
    }

    /** Capability gate used by the Codex and the central Chanting executor. */
    public static boolean canUseFeature(EntityPlayer player, ChantingCodex.Feature feature) {
        if (!Tales.chanting.skillTreeEnabled || bypassesTree(player)) return true;
        String required = requiredNode(feature);
        return required == null || getRank(player, required) > 0;
    }

    public static String getFeatureRequirement(EntityPlayer player, ChantingCodex.Feature feature) {
        if (!Tales.chanting.skillTreeEnabled || bypassesTree(player)) return "Available";
        String required = requiredNode(feature);
        if (required == null || getRank(player, required) > 0) return "Available";
        Node node = NODES.get(required);
        return specializationRequirement(node, required, false);
    }

    public static String getFeatureNodeRequirement(ChantingCodex.Feature feature) {
        return requiredNode(feature);
    }

    private static String requiredNode(ChantingCodex.Feature feature) {
        return requiredNode(feature, Tales.chanting.chantingFeatureNodeRequirements);
    }

    private static String requiredNode(ChantingCodex.Feature feature, String[] overrides) {
        if (feature == null) return null;
        String id = feature.id;
        if (overrides != null) {
            for (String entry : overrides) {
                if (entry == null) continue;
                String[] pair = entry.split("=", 2);
                if (pair.length == 2 && (pair[0].trim().equalsIgnoreCase(id)
                        || pair[0].trim().equalsIgnoreCase(id.substring(id.indexOf('.') + 1)))) {
                    String value = pair[1].trim().toLowerCase(java.util.Locale.ROOT);
                    if ("none".equals(value) || value.isEmpty()) return null;
                    if (NODES.containsKey(value)) return value;
                    break;
                }
            }
        }
        switch (feature.difficulty) {
            case NOVICE: return null;
            case APPRENTICE: return "chanting_apprentice";
            case ADEPT: return "chanting_practitioner";
            case EXPERT: return "chanting_expert";
            default: return "chanting_master";
        }
    }

    public static float getChantManaMultiplier(EntityPlayer player) {
        if (!Tales.chanting.skillTreeEnabled || bypassesTree(player)) return 1.0F;
        float reduction = (float) Math.max(0.0D, Tales.chanting.chantManaReductionPerRank)
                * getRank(player, "chanting_efficiency");
        return Math.max(0.05F, 1.0F - Math.min(0.75F, reduction));
    }

    public static float getChantPotencyMultiplier(EntityPlayer player) {
        if (!Tales.chanting.skillTreeEnabled || bypassesTree(player)) return 1.0F;
        float increase = (float) Math.max(0.0D, Tales.chanting.chantPotencyPerRank)
                * (getRank(player, "chanting_potency") + getRank(player, "chanting_focus"));
        return 1.0F + Math.min(2.0F, increase);
    }

    public static double getChantStrainMultiplier(EntityPlayer player) {
        if (!Tales.chanting.skillTreeEnabled || player == null || bypassesTree(player)) return 1.0D;
        return Math.max(0.2D, 1.0D - getRank(player, "chanting_resilience")
                * Math.max(0.0D, Tales.chanting.strainReductionPerSkillRank));
    }

    public static float getWandManaMultiplier(EntityPlayer player) {
        if (!Tales.chanting.skillTreeEnabled) return 1.0F;
        float reduction = (float) Math.max(0.0D, Tales.chanting.wandManaReductionPerRank)
                * getRank(player, "wand_efficiency");
        return Math.max(0.05F, 1.0F - Math.min(0.75F, reduction));
    }

    public static float getWandSpeedMultiplier(EntityPlayer player) {
        if (!Tales.chanting.skillTreeEnabled) return 1.0F;
        float reduction = (float) Math.max(0.0D, Tales.chanting.wandCastSpeedPerRank)
                * getRank(player, "wand_speed");
        return Math.max(0.1F, 1.0F - Math.min(0.75F, reduction));
    }

    public static float getWandPotencyMultiplier(EntityPlayer player) {
        if (!Tales.chanting.skillTreeEnabled) return 1.0F;
        float increase = (float) Math.max(0.0D, Tales.chanting.wandPotencyPerRank)
                * getRank(player, "wand_potency")
                + (float) Math.max(0.0D, Tales.chanting.wandMasteryPotencyPerRank)
                * (getRank(player, "wand_resilience") + getRank(player, "wand_focus"));
        return 1.0F + Math.min(2.0F, increase);
    }

    public static float getWandCooldownMultiplier(EntityPlayer player) {
        if (!Tales.chanting.skillTreeEnabled) return 1.0F;
        float reduction = (float) Math.max(0.0D, Tales.chanting.wandCooldownReductionPerRank)
                * getRank(player, "wand_cooldown");
        return Math.max(0.1F, 1.0F - Math.min(0.75F, reduction));
    }

    public static void sync(EntityPlayerMP player) {
        if (player == null) return;
        ChantingCodex.sync(player);
    }

    public static String getClientRanksForPlayer(EntityPlayer player) {
        return serializeRanks(player);
    }

    private static String serializeRanks(EntityPlayer player) {
        StringBuilder value = new StringBuilder();
        for (Node node : NODES.values()) {
            int rank = getRank(player, node.id);
            if (rank <= 0) continue;
            if (value.length() > 0) value.append(',');
            value.append(node.id).append(':').append(rank);
        }
        return value.toString();
    }

    public static void updateClientSnapshot(int earned, int spent, long magicalExperience,
                                            long magicalExperienceProgress, long magicalExperienceRequired,
                                            String serializedRanks, boolean bypass, String configSnapshot) {
        applyClientConfigSnapshot(configSnapshot);
        // An administrator-granted full tree may cost more than the configured pool.
        clientPointPool = Math.max(clientPointPool, Math.max(0, earned));
        clientEarned = Math.max(0, Math.min(getClientPointPool(), earned));
        clientSpent = Math.max(0, spent);
        clientMagicalExperience = Math.max(0L, magicalExperience);
        clientMagicalExperienceProgress = Math.max(0L, magicalExperienceProgress);
        clientMagicalExperienceRequired = Math.max(0L, magicalExperienceRequired);
        clientRanks = new LinkedHashMap<>();
        if (serializedRanks != null && !serializedRanks.isEmpty()) {
            for (String entry : serializedRanks.split(",")) {
                String[] pair = entry.split(":", 2);
                if (pair.length == 2 && NODES.containsKey(pair[0])) {
                    clientRanks.put(pair[0], Math.min(NODES.get(pair[0]).maxRanks, parseInt(pair[1], 0)));
                }
            }
        }
        clientBypass = bypass;
    }

    public static String getClientRanks() {
        StringBuilder value = new StringBuilder();
        for (Map.Entry<String, Integer> entry : clientRanks.entrySet()) {
            if (value.length() > 0) value.append(',');
            value.append(entry.getKey()).append(':').append(entry.getValue());
        }
        return value.toString();
    }

    public static int getClientEarned() { return clientEarned; }

    public static int getClientSpent() { return clientSpent; }

    public static int getClientRank(String nodeId) {
        return clientRanks.containsKey(nodeId) ? clientRanks.get(nodeId) : 0;
    }

    public static boolean canClientPurchase(Node node) {
        if (!clientTreeEnabled || node == null || getClientRank(node.id) >= node.maxRanks
                || clientEarned - clientSpent < getClientCostPerRank(node)) return false;
        for (String prerequisite : getClientPrerequisites(node)) {
            String[] parts = prerequisite.split(":", 2);
            if (getClientRank(parts[0]) < (parts.length == 2 ? parseInt(parts[1], 1) : 1)) return false;
        }
        return true;
    }

    public static void copyOnDeath(EntityPlayer original, EntityPlayer replacement) {
        if (original == null || replacement == null) return;
        NBTTagCompound oldEntity = original.getEntityData();
        if (!oldEntity.hasKey(EntityPlayer.PERSISTED_NBT_TAG, Constants.NBT.TAG_COMPOUND)) return;
        NBTTagCompound oldPersisted = oldEntity.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if (!oldPersisted.hasKey(DATA_KEY, Constants.NBT.TAG_COMPOUND)) return;
        NBTTagCompound newEntity = replacement.getEntityData();
        if (!newEntity.hasKey(EntityPlayer.PERSISTED_NBT_TAG, Constants.NBT.TAG_COMPOUND)) {
            newEntity.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        newEntity.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG)
                .setTag(DATA_KEY, oldPersisted.getCompoundTag(DATA_KEY).copy());
    }

    public static boolean clientCanUseFeature(ChantingCodex.Feature feature) {
        if (!clientTreeEnabled || clientBypass) return true;
        String required = requiredNode(feature, clientFeatureNodeOverrides);
        return required == null || (clientRanks.containsKey(required) && clientRanks.get(required) > 0);
    }

    public static String getClientFeatureRequirement(ChantingCodex.Feature feature) {
        if (!clientTreeEnabled || clientBypass) return "Available";
        String required = requiredNode(feature, clientFeatureNodeOverrides);
        if (required == null || (clientRanks.containsKey(required) && clientRanks.get(required) > 0)) return "Available";
        Node node = NODES.get(required);
        return specializationRequirement(node, required);
    }

    private static String specializationRequirement(Node node, String id) {
        if (node == null) return "Specialization required: " + id;
        return specializationRequirement(node, id, true);
    }

    private static String specializationRequirement(Node node, String id, boolean client) {
        if (node == null) return "Specialization required: " + id;
        int cost = client ? getClientCostPerRank(node) : getCostPerRank(node);
        return "Specialization required: " + node.name + " (1 rank; " + cost + " skill point(s))";
    }

    public static String getClientFeatureNodeRequirement(ChantingCodex.Feature feature) {
        return requiredNode(feature, clientFeatureNodeOverrides);
    }

    private static int parseInt(String value, int fallback) {
        try { return Integer.parseInt(value); }
        catch (NumberFormatException ignored) { return fallback; }
    }
}
