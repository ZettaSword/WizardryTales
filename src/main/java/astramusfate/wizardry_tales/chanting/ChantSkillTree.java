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
    private static final String MIGRATED_KEY = "LegacyAffinityMigrated";
    private static final Map<String, Node> NODES = new LinkedHashMap<>();
    private static int clientEarned;
    private static int clientSpent;
    private static int clientPointPool = 30;
    private static int clientExperienceLevelsPerPoint = 5;
    private static boolean clientTreeEnabled = true;
    private static boolean clientResetEnabled = true;
    private static int clientResetExperienceLevels = 5;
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
        return "5\n" + getPointPool() + "\n" + bool(config.skillTreeEnabled) + "\n"
                + bool(config.skillTreeResetEnabled) + "\n" + Math.max(0, config.skillTreeResetExperienceLevels) + "\n"
                + joinConfig(config.skillNodeCostOverrides) + "\n"
                + joinConfig(config.skillNodePrerequisiteOverrides) + "\n"
                + joinConfig(config.chantingFeatureNodeRequirements) + "\n"
                + config.wandManaReductionPerRank + "\n" + config.wandCastSpeedPerRank + "\n"
                + config.wandPotencyPerRank + "\n" + config.wandMasteryPotencyPerRank + "\n"
                + config.wandCooldownReductionPerRank + "\n"
                + config.chantManaReductionPerRank + "\n" + config.chantPotencyPerRank + "\n"
                + config.strainReductionPerSkillRank + "\n"
                + getExperienceLevelsPerSkillPoint();
    }

    public static void applyClientConfigSnapshot(String snapshot) {
        if (snapshot == null || snapshot.isEmpty()) return;
        String[] values = snapshot.split("\\n", -1);
        if (values.length < 17 || !"5".equals(values[0])) return;
        clientPointPool = Math.max(20, Math.min(200, parseInt(values[1], clientPointPool)));
        clientTreeEnabled = parseBoolean(values[2], clientTreeEnabled);
        clientResetEnabled = parseBoolean(values[3], clientResetEnabled);
        clientResetExperienceLevels = Math.max(0, Math.min(100, parseInt(values[4], clientResetExperienceLevels)));
        clientNodeCostOverrides = splitConfig(values[5]);
        clientNodePrerequisiteOverrides = splitConfig(values[6]);
        clientFeatureNodeOverrides = splitConfig(values[7]);
        clientWandManaReductionPerRank = parseDouble(values[8], clientWandManaReductionPerRank);
        clientWandCastSpeedPerRank = parseDouble(values[9], clientWandCastSpeedPerRank);
        clientWandPotencyPerRank = parseDouble(values[10], clientWandPotencyPerRank);
        clientWandMasteryPotencyPerRank = parseDouble(values[11], clientWandMasteryPotencyPerRank);
        clientWandCooldownReductionPerRank = parseDouble(values[12], clientWandCooldownReductionPerRank);
        clientChantManaReductionPerRank = parseDouble(values[13], clientChantManaReductionPerRank);
        clientChantPotencyPerRank = parseDouble(values[14], clientChantPotencyPerRank);
        clientStrainReductionPerSkillRank = parseDouble(values[15], clientStrainReductionPerSkillRank);
        clientExperienceLevelsPerPoint = Math.max(1, Math.min(100, parseInt(values[16], clientExperienceLevelsPerPoint)));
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
        tree.setInteger(EARNED_KEY, Math.round(getPointPool() * oldAffinity / 100.0F));
        // Convert the legacy percentage once, then retire only old affinity state.
        codex.removeTag("Affinity");
        codex.removeTag("AttunedPowers");
        codex.removeTag("AttunementChangedAt");
        codex.removeTag("AffinityUsedFeatures");
        codex.removeTag("AffinityAwards");
        tree.setBoolean(MIGRATED_KEY, true);
    }

    public static int getPointPool() { return Math.max(20, Math.min(200, Tales.chanting.skillPointPool)); }

    public static int getClientPointPool() { return clientPointPool; }

    public static int getExperienceLevelsPerSkillPoint() {
        return Math.max(1, Math.min(100, Tales.chanting.skillPointExperienceLevelsPerPoint));
    }

    public static int getClientExperienceLevelsPerPoint() { return clientExperienceLevelsPerPoint; }

    public static boolean isClientTreeEnabled() { return clientTreeEnabled; }

    public static boolean isClientResetEnabled() { return clientResetEnabled; }

    public static int getClientResetExperienceLevels() { return clientResetExperienceLevels; }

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
        int cost = Math.max(0, Tales.chanting.skillTreeResetExperienceLevels);
        if (player.experienceLevel < cost) return false;
        player.addExperienceLevel(-cost);
        getTreeData(player, true).setTag(RANKS_KEY, new NBTTagCompound());
        sync(player);
        player.sendMessage(new TextComponentString("Your magical skill points have been refunded."));
        return true;
    }

    public static boolean setEarned(EntityPlayerMP player, int points) {
        if (player == null) return false;
        int spent = getSpent(player);
        int value = Math.max(spent, Math.min(getPointPool(), points));
        NBTTagCompound data = getTreeData(player, true);
        int xpPoints = Math.min(getPointPool(), Math.max(0, player.experienceLevel)
                / getExperienceLevelsPerSkillPoint());
        data.setInteger(EARNED_KEY, value);
        data.setInteger(HIGHEST_XP_LEVEL_KEY, Math.max(0, player.experienceLevel));
        data.setInteger(XP_POINTS_KEY, xpPoints);
        data.setInteger(BONUS_POINTS_KEY, Math.max(0, value - xpPoints));
        data.setBoolean(XP_PROGRESS_INITIALIZED_KEY, true);
        data.setBoolean(MIGRATED_KEY, true);
        sync(player);
        return true;
    }

    /** Keeps XP-earned points tied to current levels, so spending levels also spends those points. */
    public static void updateExperienceProgress(EntityPlayer player) {
        if (player == null || player.world.isRemote) return;
        migrateLegacyAffinity(player);
        NBTTagCompound data = getTreeData(player, true);
        int old = data.getInteger(EARNED_KEY);
        int level = Math.max(0, player.experienceLevel);
        int xpEarned = Math.min(getPointPool(), level / getExperienceLevelsPerSkillPoint());
        if (!data.getBoolean(XP_PROGRESS_INITIALIZED_KEY)) {
            // Migrate old high-water progression without treating the old XP-derived points
            // as permanent bonus points. Preserve any admin or legacy-granted excess.
            int previousXpEarned = Math.min(getPointPool(), Math.max(0,
                    data.getInteger(HIGHEST_XP_LEVEL_KEY)) / getExperienceLevelsPerSkillPoint());
            data.setInteger(BONUS_POINTS_KEY, Math.max(0, old - previousXpEarned));
            data.setBoolean(XP_PROGRESS_INITIALIZED_KEY, true);
        }
        int bonusPoints = Math.max(0, data.getInteger(BONUS_POINTS_KEY));
        int updated = Math.min(getPointPool(), bonusPoints + xpEarned);
        boolean levelChanged = data.getInteger(HIGHEST_XP_LEVEL_KEY) != level;
        boolean pointsChanged = old != updated || data.getInteger(XP_POINTS_KEY) != xpEarned;
        if (!levelChanged && !pointsChanged) return;
        data.setInteger(HIGHEST_XP_LEVEL_KEY, level);
        data.setInteger(XP_POINTS_KEY, xpEarned);
        data.setInteger(EARNED_KEY, updated);
        if (player instanceof EntityPlayerMP && old != updated) {
            int difference = updated - old;
            player.sendMessage(new TextComponentString("Specialization: "
                    + (difference > 0 ? "+" : "") + difference + " skill point"
                    + (Math.abs(difference) == 1 ? "" : "s")
                    + " (" + Math.max(0, updated - getSpent(player))
                    + " available from your current XP level)."));
            sync((EntityPlayerMP) player);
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

    public static void updateClientSnapshot(int earned, int spent, String serializedRanks, boolean bypass,
                                            String configSnapshot) {
        applyClientConfigSnapshot(configSnapshot);
        // An administrator-granted full tree may cost more than the configured pool.
        clientPointPool = Math.max(clientPointPool, Math.max(0, earned));
        clientEarned = Math.max(0, Math.min(getClientPointPool(), earned));
        clientSpent = Math.max(0, spent);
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
