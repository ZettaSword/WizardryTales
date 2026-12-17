package astramusfate.wizardry_tales.data.commands;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.api.wizardry.Race;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.cap.ISoul;
import astramusfate.wizardry_tales.data.cap.Mana;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.ArrayList;

public class CommandSetRace extends CommandBase {
    @Nonnull
    @Override
    public String getName() {
        return "setRace";
    }

    @Override
    public int getRequiredPermissionLevel() {
        // I *think* it's something like 0 = everyone, 1 = moderator, 2 = op/admin, 3 = op/console...
        return 3;
    }

    @Override
    public boolean checkPermission(@Nonnull MinecraftServer server, @Nonnull ICommandSender p_71519_1_) {
        return Tales.races.allowPublicRaceTransforms || p_71519_1_.canUseCommand(getRequiredPermissionLevel(), getName());
    }

    @Nonnull
    @Override
    public String getUsage(@Nonnull ICommandSender p_71518_1_) {
        // Not ideal, but the way this is implemented means I have no choice. Only used in the help command, so in there
        // the custom command name will not display.
        return "commands." + WizardryTales.MODID + ":setRace.usage";
        // return I18n.format("commands." + Wizardry.MODID + ":ally.usage", Wizardry.settings.allyCommandName);
    }

    public static final String[] races = Race.ids().toArray(new String[0]);

    @Nonnull
    @Override
    public List<String> getTabCompletions(@Nonnull MinecraftServer server, @Nonnull ICommandSender sender, String[] arguments,
                                          BlockPos pos) {
        if (arguments.length == 1) {
            return getListOfStringsMatchingLastWord(arguments, server.getOnlinePlayerNames());
        }

        if (arguments.length == 2) {
            return getListOfStringsMatchingLastWord(arguments, races);
        }
        return super.getTabCompletions(server, sender, arguments, pos);
    }

    @Override
    public void execute(@Nonnull MinecraftServer server, @Nonnull ICommandSender sender, @Nonnull String[] args) throws CommandException {
        if (args.length != 2) {
            throw new WrongUsageException("commands." + WizardryTales.MODID + ":setRace.usage", "setRace");
        }

        EntityPlayerMP raceOf = getPlayer(server, sender, args[0]);

        if (!Race.isKnown(args[1])) throw new CommandException("Unknown race: " + args[1]);
        String race = Race.normalize(args[1]);
        if (!Tales.races.isRaceEnabled(race)) throw new CommandException("That race is disabled by server configuration.");
        Race.set(raceOf, race);

    }
}
