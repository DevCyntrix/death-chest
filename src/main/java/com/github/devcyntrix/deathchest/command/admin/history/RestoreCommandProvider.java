package com.github.devcyntrix.deathchest.command.admin.history;

import cloud.commandframework.Command;
import cloud.commandframework.arguments.standard.LongArgument;
import cloud.commandframework.bukkit.parsers.OfflinePlayerArgument;
import cloud.commandframework.context.CommandContext;
import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.command.CommandProvider;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import com.github.devcyntrix.deathchest.feature.history.ChestHistoryEntry;
import com.github.devcyntrix.deathchest.feature.history.ChestHistoryService;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.logging.Level;

public class RestoreCommandProvider implements CommandProvider {

    private final DeathChestPlugin plugin;

    public RestoreCommandProvider(DeathChestPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Command.Builder<CommandSender> provide(Command.Builder<CommandSender> builder) {
        return builder
                .permission("deathchest.command.restore")
                .argument(OfflinePlayerArgument.of("player"))
                .argument(LongArgument.<CommandSender>builder("id").withSuggestionsProvider(this::getSuggestions))
                .handler(commandContext -> {
                    CommandSender sender = commandContext.getSender();
                    OfflinePlayer player = commandContext.get("player");
                    long id = commandContext.get("id");

                    ChestHistoryService historyService = plugin.getChestHistoryService();
                    if (historyService == null) {
                        sender.sendMessage(plugin.getPrefix() + "§cThe chest history is disabled in the config.yml");
                        return;
                    }

                    ChestHistoryEntry entry = historyService.getEntry(player.getUniqueId(), id);
                    if (entry == null) {
                        sender.sendMessage(plugin.getPrefix() + "§cDeath chest not found");
                        return;
                    }

                    try {
                        DeathChestModel model = historyService.restore(entry);
                        Location location = model.getLocation();
                        plugin.getLogger().info("%s restored the death chest %d of %s".formatted(sender.getName(), id, player.getName()));
                        sender.sendMessage(plugin.getPrefix() + "§7The death chest was restored at %d %d %d in world %s".formatted(location.getBlockX(), location.getBlockY(), location.getBlockZ(), entry.world()));
                    } catch (IllegalStateException e) {
                        sender.sendMessage(plugin.getPrefix() + "§c" + e.getMessage());
                    } catch (Exception e) {
                        plugin.getLogger().log(Level.SEVERE, "Failed to restore the death chest " + id, e);
                        sender.sendMessage(plugin.getPrefix() + "§cFailed to restore the death chest. Please check the console.");
                    }
                });
    }

    private List<String> getSuggestions(CommandContext<CommandSender> context, String input) {
        ChestHistoryService historyService = plugin.getChestHistoryService();
        OfflinePlayer player = context.getOrDefault("player", null);
        if (historyService == null || player == null)
            return List.of();
        return historyService.getIds(player.getUniqueId()).stream().map(String::valueOf).filter(id -> id.startsWith(input)).toList();
    }
}
