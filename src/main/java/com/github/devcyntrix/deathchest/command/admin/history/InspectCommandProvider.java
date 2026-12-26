package com.github.devcyntrix.deathchest.command.admin.history;

import cloud.commandframework.Command;
import cloud.commandframework.bukkit.parsers.OfflinePlayerArgument;
import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.command.CommandProvider;
import com.github.devcyntrix.deathchest.feature.history.ChestHistoryEntry;
import com.github.devcyntrix.deathchest.feature.history.ChestHistoryService;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class InspectCommandProvider implements CommandProvider {

    private final DeathChestPlugin plugin;

    public InspectCommandProvider(DeathChestPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Command.Builder<CommandSender> provide(Command.Builder<CommandSender> builder) {
        return builder
                .permission("deathchest.command.inspect")
                .argument(OfflinePlayerArgument.of("player"))
                .argument(ChestIdArgument.of(plugin, "id"))
                .handler(commandContext -> {
                    CommandSender sender = commandContext.getSender();
                    if (!(sender instanceof Player viewer)) {
                        sender.sendMessage("§cYou have to be in game");
                        return;
                    }

                    ChestHistoryService historyService = plugin.getChestHistoryService();
                    if (historyService == null) {
                        sender.sendMessage(plugin.getPrefix() + "§cThe chest history is disabled in the config.yml");
                        return;
                    }

                    OfflinePlayer player = commandContext.get("player");
                    ChestHistoryEntry entry = historyService.getEntry(player.getUniqueId(), commandContext.<Integer>get("id"));
                    if (entry == null) {
                        sender.sendMessage(plugin.getPrefix() + "§cDeath chest not found");
                        return;
                    }
                    if (entry.items().isEmpty()) {
                        sender.sendMessage(plugin.getPrefix() + "§cThe death chest is empty");
                        return;
                    }
                    plugin.getChestInspectionService().open(viewer, "Death chest of " + player.getName(), entry);
                });
    }
}
