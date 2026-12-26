package com.github.devcyntrix.deathchest.command;

import cloud.commandframework.Command;
import cloud.commandframework.CommandManager;
import cloud.commandframework.bukkit.BukkitCommandManager;
import cloud.commandframework.execution.CommandExecutionCoordinator;
import cloud.commandframework.meta.CommandMeta;
import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.command.admin.BlacklistCommandProvider;
import com.github.devcyntrix.deathchest.command.admin.DeleteinworldCommandProvider;
import com.github.devcyntrix.deathchest.command.admin.ReloadCommandProvider;
import com.github.devcyntrix.deathchest.command.admin.history.HistoryCommandProvider;
import com.github.devcyntrix.deathchest.command.admin.history.InspectCommandProvider;
import com.github.devcyntrix.deathchest.command.admin.history.RestoreCommandProvider;
import com.github.devcyntrix.deathchest.command.admin.history.TeleportCommandProvider;
import com.github.devcyntrix.deathchest.command.admin.report.*;
import org.bukkit.command.CommandSender;

import java.util.function.Function;

public class CommandRegistry {

    private final CommandManager<CommandSender> commandManager;

    public static CommandRegistry create(DeathChestPlugin plugin) throws Exception {
        return new CommandRegistry(
                new BukkitCommandManager<>(
                        plugin,
                        CommandExecutionCoordinator.simpleCoordinator(),
                        Function.identity(),
                        Function.identity()
                )
        );
    }

    CommandRegistry(CommandManager<CommandSender> commandManager) {
        this.commandManager = commandManager;
    }

    public void registerCommands(DeathChestPlugin plugin) {
        Command.Builder<CommandSender> root = commandManager.commandBuilder("deathchest");

        CommandProvider help = new HelpCommandProvider(plugin, commandManager);
        commandManager.command(help.provide(root));
        register(root.literal("help"), help, "Shows all available commands");

        register(root.literal("list"), new ListCommandProvider(plugin), "Shows the locations of your death chests");
        register(root.literal("reload"), new ReloadCommandProvider(plugin), "Reloads the configuration");
        register(root.literal("deleteinworld"), new DeleteinworldCommandProvider(plugin), "Deletes all death chests in a world");
        register(root.literal("blacklist"), new BlacklistCommandProvider(plugin), "Opens the item blacklist");
        register(root.literal("history"), new HistoryCommandProvider(plugin), "Lists the latest death chests of a player");
        register(root.literal("inspect"), new InspectCommandProvider(plugin), "Shows the items of a previous death chest");
        register(root.literal("restore"), new RestoreCommandProvider(plugin), "Restores a previous death chest");
        register(root.literal("teleport", "tp"), new TeleportCommandProvider(plugin), "Teleports you to a death chest of a player");

        Command.Builder<CommandSender> report = new ReportCommandProvider().provide(root.literal("report"));
        commandManager.command(report);
        register(report.literal("create"), new ReportCreateCommandProvider(plugin), "Creates a report");
        register(report.literal("deleteall"), new ReportDeleteallCommandProvider(plugin), "Deletes all reports");
        register(report.literal("delete"), new ReportDeleteCommandProvider(plugin), "Deletes a report");
        register(report.literal("latest"), new ReportLatestCommandProvider(plugin), "Shows the latest report");
        register(report.literal("list"), new ReportListCommandProvider(plugin), "Lists all reports");
    }

    private void register(Command.Builder<CommandSender> builder, CommandProvider provider, String description) {
        commandManager.command(provider.provide(builder).meta(CommandMeta.DESCRIPTION, description));
    }

    CommandManager<CommandSender> getCommandManager() {
        return commandManager;
    }
}
