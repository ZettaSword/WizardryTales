package astramusfate.wizardry_tales.data.commands;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.chanting.ChantingCodex;
import astramusfate.wizardry_tales.chanting.ChantSkillTree;
import astramusfate.wizardry_tales.chanting.MagicalLoad;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.ChantingPermissionData;
import astramusfate.wizardry_tales.data.DisguiseSkinConsentData;
import com.mojang.authlib.GameProfile;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Operator command for specialization management and server-wide Chanting switches. */
public final class CommandChanting extends CommandBase {
    @Nonnull
    @Override
    public String getName() {
        return "chanting";
    }

    @Nonnull
    @Override
    public String getUsage(@Nonnull ICommandSender sender) {
        return "/chanting <enable|disable|status|points|skill|reset|strain|strainimmunity|secondvoice|skilltree|skinlookup> ...";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public void execute(@Nonnull MinecraftServer server, @Nonnull ICommandSender sender, @Nonnull String[] args)
            throws CommandException {
        if (args.length > 0 && "secondvoice".equalsIgnoreCase(args[0])) {
            manageSecondVoice(server, sender, args);
            return;
        }
        if (args.length > 0 && "skinlookup".equalsIgnoreCase(args[0])) {
            manageSkinLookupConsent(server, sender, args);
            return;
        }
        if (args.length > 0 && "skilltree".equalsIgnoreCase(args[0])) {
            manageFullSkillTree(server, sender, args);
            return;
        }
        if (args.length == 1 && "status".equalsIgnoreCase(args[0])) {
            if (!(sender instanceof EntityPlayerMP)) throw new CommandException("Run status as a player.");
            EntityPlayerMP player = (EntityPlayerMP) sender;
            sendSkillStatus(sender, player);
            return;
        }
        if (args.length == 1 && "reset".equalsIgnoreCase(args[0])) {
            if (!(sender instanceof EntityPlayerMP)) throw new CommandException("Run reset as a player.");
            EntityPlayerMP player = (EntityPlayerMP) sender;
            if (!ChantSkillTree.reset(player)) {
                throw new CommandException("The skill tree could not be reset. Check the reset setting.");
            }
            return;
        }
        if (args.length > 0 && "points".equalsIgnoreCase(args[0]) && args.length == 1) {
            if (!(sender instanceof EntityPlayerMP)) throw new CommandException("Run points as a player.");
            sendSkillStatus(sender, (EntityPlayerMP) sender);
            return;
        }
        if (args.length > 0 && "points".equalsIgnoreCase(args[0]) && (args.length == 2 || args.length == 3)) {
            requireOperator(sender);
            EntityPlayerMP target = server.getPlayerList().getPlayerByUsername(args[1]);
            if (target == null) throw new CommandException("That player is not online.");
            if (args.length == 3) {
                int points;
                try { points = Integer.parseInt(args[2]); }
                catch (NumberFormatException exception) { throw new CommandException("Skill points must be a whole number."); }
                ChantSkillTree.setEarned(target, points);
            }
            sendSkillStatus(sender, target);
            return;
        }
        if (args.length == 3 && "strain".equalsIgnoreCase(args[0])) {
            requireOperator(sender);
            EntityPlayerMP target = server.getPlayerList().getPlayerByUsername(args[1]);
            if (target == null) throw new CommandException("That player is not online.");
            double value;
            if ("clear".equalsIgnoreCase(args[2])) value = 0.0D;
            else {
                try { value = Double.parseDouble(args[2]); }
                catch (NumberFormatException exception) { throw new CommandException("Strain must be a number or clear."); }
            }
            MagicalLoad.setStrain(target, value);
            sender.sendMessage(new TextComponentString(target.getName() + " magical strain set to "
                    + Math.max(0.0D, Math.min(MagicalLoad.maxStrain(), value)) + "."));
            return;
        }
        if (args.length == 3 && "strainimmunity".equalsIgnoreCase(args[0])) {
            requireOperator(sender);
            EntityPlayerMP target = server.getPlayerList().getPlayerByUsername(args[1]);
            if (target == null) throw new CommandException("That player is not online.");
            Boolean immune = parseBooleanArg(args[2]);
            if (immune == null) throw new CommandException("Use true or false.");
            MagicalLoad.setStrainImmunity(target, immune);
            sender.sendMessage(new TextComponentString(target.getName() + " strain immunity "
                    + (immune ? "enabled." : "disabled.")));
            return;
        }
        if (args.length > 0 && "skill".equalsIgnoreCase(args[0]) && args.length == 2) {
            if (!(sender instanceof EntityPlayerMP)) throw new CommandException("Run skill as a player.");
            EntityPlayerMP player = (EntityPlayerMP) sender;
            if (!ChantSkillTree.purchase(player, args[1])) {
                throw new CommandException("That rank is unavailable. Check its prerequisites and available skill points.");
            }
            return;
        }
        if (args.length != 2) throw new WrongUsageException(getUsage(sender));
        String action = args[0].toLowerCase(java.util.Locale.ROOT);
        boolean enable = "enable".equals(action);
        boolean disable = "disable".equals(action);
        if (!enable && !disable) {
            throw new WrongUsageException(getUsage(sender));
        }
        requireOperator(sender);
        String key = args[1];
        Set<String> disabled = new LinkedHashSet<>();
        if (Tales.chanting.disabledPowers != null) {
            for (String entry : Tales.chanting.disabledPowers) {
                if (entry != null) disabled.add(entry.toLowerCase(java.util.Locale.ROOT));
            }
        }

        if ("everything".equalsIgnoreCase(key)) {
            if (disable) {
                for (ChantingCodex.Feature feature : ChantingCodex.getAllFeatures()) {
                    disabled.add(feature.id);
                }
            } else {
                disabled.clear();
            }
            Tales.chanting.disabledPowers = disabled.toArray(new String[0]);
            ConfigManager.sync(WizardryTales.MODID, Config.Type.INSTANCE);
            syncDisabledFeatureState(server);
            sender.sendMessage(new TextComponentString("Chanting features "
                    + (disable ? "disabled." : "enabled.")));
            return;
        }

        ChantingCodex.Feature feature = ChantingCodex.findFeature(key);
        if (feature == null) {
            throw new CommandException("Unknown chanting feature: " + key
                    + ". Use its tab id, such as powers.freeze, shapes.zone, parameters.delay, conditions.hit, cosmetics.hidden, or filters.filter_mobs.");
        }
        if (disable) disabled.add(feature.id);
        else {
            disabled.remove(feature.id.toLowerCase(java.util.Locale.ROOT));
            if (feature.category == ChantingCodex.Category.POWERS) {
                disabled.remove(feature.id.substring(feature.id.indexOf('.') + 1)
                        .toLowerCase(java.util.Locale.ROOT));
            }
        }
        Tales.chanting.disabledPowers = disabled.toArray(new String[0]);
        ConfigManager.sync(WizardryTales.MODID, Config.Type.INSTANCE);
        syncDisabledFeatureState(server);
        sender.sendMessage(new TextComponentString("Chanting feature " + feature.name
                + (disable ? " disabled." : " enabled.")));
    }

    private static void manageSkinLookupConsent(MinecraftServer server, ICommandSender sender, String[] args)
            throws CommandException {
        if (!(sender instanceof EntityPlayerMP)) {
            throw new CommandException("Run /chanting skinlookup as the player whose consent is being changed.");
        }
        if (args.length != 2) {
            throw new WrongUsageException("Usage: /chanting skinlookup <allow|deny|status|info>");
        }

        EntityPlayerMP player = (EntityPlayerMP) sender;
        DisguiseSkinConsentData data = DisguiseSkinConsentData.get(server);
        if (data == null) throw new CommandException("Skin lookup consent data is unavailable for this save.");

        String action = args[1].toLowerCase(java.util.Locale.ROOT);
        if ("allow".equals(action)) {
            data.setConsent(player.getUniqueID(), true);
            player.sendMessage(new TextComponentString("Consent enabled for this world. When a disguise target has no local skin profile, this server may send that target name to Mojang's public profile service to retrieve its public skin. Mojang also sees the server's network address; no Minecraft login or session token is sent. Revoke with /chanting skinlookup deny."));
            return;
        }
        if ("deny".equals(action)) {
            data.setConsent(player.getUniqueID(), false);
            player.sendMessage(new TextComponentString("Mojang skin lookups are disabled for you in this world. The display-name disguise still works and uses a locally available skin."));
            return;
        }
        if ("status".equals(action)) {
            player.sendMessage(new TextComponentString("Mojang skin lookup consent for this world: "
                    + (data.hasConsent(player.getUniqueID()) ? "allowed" : "off (default)")));
            return;
        }
        if ("info".equals(action)) {
            player.sendMessage(new TextComponentString("When allowed, the server sends only the selected disguise target name to Mojang's public profile and session services if no local skin is available. The server's network address is visible to Mojang. No login/session token is sent. Nothing is requested before you allow it; consent is saved for this world and can be revoked at any time."));
            return;
        }
        throw new WrongUsageException("Usage: /chanting skinlookup <allow|deny|status|info>");
    }

    private static void manageSecondVoice(MinecraftServer server, ICommandSender sender, String[] args)
            throws CommandException {
        requireOperator(sender);
        ChantingPermissionData data = ChantingPermissionData.get(server);
        if (data == null) throw new CommandException("Chanting permission data is unavailable for this save.");
        if (args.length == 2 && "list".equalsIgnoreCase(args[1])) {
            sender.sendMessage(new TextComponentString("Second Voice is "
                    + (Tales.chanting.enableSecondVoice ? "enabled" : "disabled") + " by server configuration."));
            if (data.getSecondVoicePlayers().isEmpty()) {
                sender.sendMessage(new TextComponentString("No players have a Second Voice grant."));
            } else {
                for (ChantingPermissionData.PermissionEntry entry : data.getSecondVoicePlayers()) {
                    sender.sendMessage(new TextComponentString(entry.name + " (" + entry.player + ")"));
                }
            }
            return;
        }
        if (args.length == 3 && "status".equalsIgnoreCase(args[1])) {
            GameProfile profile = resolveProfile(server, args[2]);
            boolean granted = data.hasSecondVoice(profile.getId());
            sender.sendMessage(new TextComponentString(profile.getName() + ": Second Voice "
                    + (granted ? "granted" : "not granted") + "; server feature "
                    + (Tales.chanting.enableSecondVoice ? "enabled" : "disabled") + "; currently usable "
                    + (granted && Tales.chanting.enableSecondVoice ? "yes" : "no") + "."));
            return;
        }
        if (args.length == 3 && ("grant".equalsIgnoreCase(args[1]) || "revoke".equalsIgnoreCase(args[1]))) {
            GameProfile profile = resolveProfile(server, args[2]);
            EntityPlayerMP online = server.getPlayerList().getPlayerByUUID(profile.getId());
            boolean changed;
            if ("grant".equalsIgnoreCase(args[1])) {
                changed = data.grantSecondVoice(profile.getId(), profile.getName());
                sender.sendMessage(new TextComponentString(profile.getName() + (changed
                        ? " was granted Second Voice." : " already has Second Voice.")));
            } else {
                changed = data.revokeSecondVoice(profile.getId());
                sender.sendMessage(new TextComponentString(profile.getName() + (changed
                        ? " had Second Voice revoked." : " did not have Second Voice.")));
                if (changed && online != null) {
                    astramusfate.wizardry_tales.chanting.beam.ChantBeamManager.onSecondVoicePermissionRevoked(online);
                }
            }
            if (online != null) ChantingCodex.sync(online);
            return;
        }
        throw new WrongUsageException("Usage: /chanting secondvoice <grant|revoke> <player>, list, or status <player>");
    }

    private static void manageFullSkillTree(MinecraftServer server, ICommandSender sender, String[] args)
            throws CommandException {
        requireOperator(sender);
        ChantingPermissionData data = ChantingPermissionData.get(server);
        if (data == null) throw new CommandException("Chanting permission data is unavailable for this save.");
        if (args.length == 2 && "list".equalsIgnoreCase(args[1])) {
            if (data.getFullSkillTreePlayers().isEmpty()) {
                sender.sendMessage(new TextComponentString("No players have an administrator-granted full skill tree."));
            } else {
                for (ChantingPermissionData.PermissionEntry entry : data.getFullSkillTreePlayers()) {
                    sender.sendMessage(new TextComponentString(entry.name + " (" + entry.player + ")"));
                }
            }
            return;
        }
        if (args.length == 3 && "status".equalsIgnoreCase(args[1])) {
            GameProfile profile = resolveProfile(server, args[2]);
            sender.sendMessage(new TextComponentString(profile.getName() + ": full skill tree "
                    + (data.hasFullSkillTree(profile.getId()) ? "granted." : "not granted.")));
            return;
        }
        if (args.length == 3 && ("grant".equalsIgnoreCase(args[1]) || "revoke".equalsIgnoreCase(args[1]))) {
            GameProfile profile = resolveProfile(server, args[2]);
            EntityPlayerMP online = server.getPlayerList().getPlayerByUUID(profile.getId());
            boolean changed;
            if ("grant".equalsIgnoreCase(args[1])) {
                changed = data.grantFullSkillTree(profile.getId(), profile.getName());
                sender.sendMessage(new TextComponentString(profile.getName() + (changed
                        ? " was granted all Wand Casting and Chanting skill ranks." : " already has the full skill tree.")));
            } else {
                changed = data.revokeFullSkillTree(profile.getId());
                sender.sendMessage(new TextComponentString(profile.getName() + (changed
                        ? " had the full skill tree grant revoked." : " did not have the full skill tree grant.")));
            }
            if (online != null) ChantingCodex.sync(online);
            return;
        }
        throw new WrongUsageException("Usage: /chanting skilltree <grant|revoke> <player>, list, or status <player>");
    }

    private static GameProfile resolveProfile(MinecraftServer server, String name) throws CommandException {
        EntityPlayerMP online = server.getPlayerList().getPlayerByUsername(name);
        if (online != null) return online.getGameProfile();
        GameProfile cached = server.getPlayerProfileCache().getGameProfileForUsername(name);
        if (cached == null || cached.getId() == null) throw new CommandException("Unknown player: " + name);
        return cached;
    }

    private static void sendSkillStatus(ICommandSender sender, EntityPlayerMP player) {
        sender.sendMessage(new TextComponentString(player.getName() + " skill points: "
                + ChantSkillTree.getAvailable(player) + " available, " + ChantSkillTree.getSpent(player)
                + " spent, " + ChantSkillTree.getEarned(player) + "/" + ChantSkillTree.getPointPool() + " earned."));
        long required = ChantSkillTree.getMagicalExperienceRequired(player);
        sender.sendMessage(new TextComponentString("Magical Experience: "
                + ChantSkillTree.getMagicalExperience(player) + "; progress toward next Skill Point: "
                + (required <= 0L ? "mastery reached" : ChantSkillTree.getMagicalExperienceProgress(player)
                        + "/" + required) + "."));
        sender.sendMessage(new TextComponentString("Wand Casting: "
                + ChantSkillTree.getBranchSpent(player, ChantSkillTree.Branch.WAND)
                + " points; Chanting: " + ChantSkillTree.getBranchSpent(player, ChantSkillTree.Branch.CHANTING) + " points."));
        sender.sendMessage(new TextComponentString("Magical strain: "
                + String.format(java.util.Locale.ROOT, "%.1f/%.1f", MagicalLoad.getStrain(player), MagicalLoad.maxStrain())
                + "; stage " + MagicalLoad.getStage(MagicalLoad.getStrain(player)) + "."));
    }

    private static Boolean parseBooleanArg(String value) {
        if ("true".equalsIgnoreCase(value)) return true;
        if ("false".equalsIgnoreCase(value)) return false;
        return null;
    }

    private static void requireOperator(ICommandSender sender) throws CommandException {
        if (!sender.canUseCommand(2, "chanting")) throw new CommandException("You need operator permission to manage server Chanting progression.");
    }

    private static void syncDisabledFeatureState(MinecraftServer server) {
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) ChantingCodex.sync(player);
    }

    @Nonnull
    @Override
    public List<String> getTabCompletions(@Nonnull MinecraftServer server, @Nonnull ICommandSender sender,
                                          String[] args, BlockPos pos) {
        if (args.length == 1) return getListOfStringsMatchingLastWord(args,
                "enable", "disable", "status", "points", "skill", "reset",
                "strain", "strainimmunity", "secondvoice", "skilltree", "skinlookup");
        if (args.length == 2) {
            List<String> choices = new ArrayList<>();
            if ("skinlookup".equalsIgnoreCase(args[0])) {
                return getListOfStringsMatchingLastWord(args, "allow", "deny", "status", "info");
            }
            if ("secondvoice".equalsIgnoreCase(args[0]) || "skilltree".equalsIgnoreCase(args[0])) {
                return getListOfStringsMatchingLastWord(args, "grant", "revoke", "list", "status");
            }
            if ("skill".equalsIgnoreCase(args[0])) {
                for (ChantSkillTree.Node node : ChantSkillTree.getNodes(ChantSkillTree.Branch.WAND)) choices.add(node.id);
                for (ChantSkillTree.Node node : ChantSkillTree.getNodes(ChantSkillTree.Branch.CHANTING)) choices.add(node.id);
                return getListOfStringsMatchingLastWord(args, choices);
            }
            if ("points".equalsIgnoreCase(args[0])) {
                for (EntityPlayerMP player : server.getPlayerList().getPlayers()) choices.add(player.getName());
                return getListOfStringsMatchingLastWord(args, choices);
            }
            if ("strain".equalsIgnoreCase(args[0]) || "strainimmunity".equalsIgnoreCase(args[0])) {
                for (EntityPlayerMP player : server.getPlayerList().getPlayers()) choices.add(player.getName());
                return getListOfStringsMatchingLastWord(args, choices);
            }
            if ("enable".equalsIgnoreCase(args[0]) || "disable".equalsIgnoreCase(args[0])) {
                choices.add("everything");
                for (ChantingCodex.Feature feature : ChantingCodex.getAllFeatures()) {
                    choices.add(feature.id);
                    choices.add(feature.name.toLowerCase(java.util.Locale.ROOT));
                }
            } else {
                choices.add("everything");
                for (ChantingCodex.Feature feature : ChantingCodex.getAllFeatures()) choices.add(feature.id);
            }
            return getListOfStringsMatchingLastWord(args, choices);
        }
        if (args.length == 3) {
            if ("secondvoice".equalsIgnoreCase(args[0]) || "skilltree".equalsIgnoreCase(args[0])) {
                List<String> onlineNames = new ArrayList<>();
                for (EntityPlayerMP player : server.getPlayerList().getPlayers()) onlineNames.add(player.getName());
                return getListOfStringsMatchingLastWord(args, onlineNames);
            }
            if ("strainimmunity".equalsIgnoreCase(args[0])) return getListOfStringsMatchingLastWord(args, "true", "false");
            if ("strain".equalsIgnoreCase(args[0])) return getListOfStringsMatchingLastWord(args, "clear");
            return getListOfStringsMatchingLastWord(args, "everything");
        }
        return super.getTabCompletions(server, sender, args, pos);
    }
}
