package com.github.devcyntrix.deathchest.command;

import cloud.commandframework.Command;
import cloud.commandframework.CommandManager;
import cloud.commandframework.meta.CommandMeta;
import com.github.devcyntrix.deathchest.DeathChestPlugin;
import org.bukkit.command.CommandSender;

import java.util.List;

/**
 * Lists all commands the sender is permitted to use. Commands without a description are not listed.
 */
public class HelpCommandProvider implements CommandProvider {

    private final DeathChestPlugin plugin;
    private final CommandManager<CommandSender> commandManager;

    public HelpCommandProvider(DeathChestPlugin plugin, CommandManager<CommandSender> commandManager) {
        this.plugin = plugin;
        this.commandManager = commandManager;
    }

    @Override
    public Command.Builder<CommandSender> provide(Command.Builder<CommandSender> builder) {
        return builder.handler(commandContext -> {
            CommandSender sender = commandContext.getSender();
            List<String> lines = commandManager.commands().stream()
                    .filter(command -> commandManager.hasPermission(sender, command.getCommandPermission()))
                    .flatMap(command -> command.getCommandMeta().get(CommandMeta.DESCRIPTION).stream()
                            .filter(description -> !description.isBlank())
                            .map(description -> "§f/" + commandManager.commandSyntaxFormatter().apply(command.getArguments(), null) + " §8- §7" + description))
                    .sorted()
                    .toList();
            sender.sendMessage(plugin.getPrefix() + "§7Available commands:");
            lines.forEach(sender::sendMessage);
        });
    }
}
