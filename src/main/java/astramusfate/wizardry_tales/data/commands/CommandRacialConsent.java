package astramusfate.wizardry_tales.data.commands;

import astramusfate.wizardry_tales.api.wizardry.RacialData;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;

import java.util.Arrays;
import java.util.List;

/** Lets each player opt in or out of consent-based racial interactions for their own character. */
public final class CommandRacialConsent extends CommandBase {
    @Override public String getName() { return "racialconsent"; }
    @Override public String getUsage(ICommandSender sender) { return "/racialconsent <familiar|disguise|mana|sense|magical_sense|telepathy|telekinesis> <on|off>"; }
    @Override public int getRequiredPermissionLevel() { return 0; }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (!(sender instanceof EntityPlayer)) throw new CommandException("This command can only be used by a player.");
        if (args.length != 2) throw new WrongUsageException(getUsage(sender));
        String kind = args[0].toLowerCase(java.util.Locale.ROOT);
        boolean enabled;
        if (args[1].equalsIgnoreCase("on") || args[1].equalsIgnoreCase("true")) enabled = true;
        else if (args[1].equalsIgnoreCase("off") || args[1].equalsIgnoreCase("false")) enabled = false;
        else throw new WrongUsageException(getUsage(sender));
        String key;
        if (kind.equals("familiar")) key = "AllowFamiliar";
        else if (kind.equals("disguise")) key = "AllowDisguiseCopy";
        else if (kind.equals("mana")) key = "AllowManaTransfer";
        else if (kind.equals("sense")) key = "AllowWerewolfSense";
        else if (kind.equals("magical_sense")) key = "AllowMagicalAwareness";
        else if (kind.equals("telepathy")) key = "AllowTelepathy";
        else if (kind.equals("telekinesis")) key = "AllowTelekinesis";
        else throw new WrongUsageException(getUsage(sender));
        RacialData.setFlag((EntityPlayer) sender, key, enabled);
        sender.sendMessage(new TextComponentString(kind + " consent is now " + (enabled ? "on" : "off") + "."));
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                          net.minecraft.util.math.BlockPos targetPos) {
        if (args.length == 1) return getListOfStringsMatchingLastWord(args, "familiar", "disguise", "mana", "sense", "magical_sense", "telepathy", "telekinesis");
        if (args.length == 2) return getListOfStringsMatchingLastWord(args, "on", "off");
        return java.util.Collections.emptyList();
    }
}
