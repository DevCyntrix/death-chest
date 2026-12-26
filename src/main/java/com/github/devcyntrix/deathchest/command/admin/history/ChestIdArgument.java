package com.github.devcyntrix.deathchest.command.admin.history;

import cloud.commandframework.arguments.CommandArgument;
import cloud.commandframework.arguments.standard.LongArgument;
import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.feature.history.ChestHistoryService;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;

import java.util.List;

/**
 * The id of a chest in the history of the player from the argument "player".
 */
final class ChestIdArgument {

    private ChestIdArgument() {
    }

    static CommandArgument<CommandSender, Long> of(DeathChestPlugin plugin, String name) {
        return LongArgument.<CommandSender>builder(name)
                .withSuggestionsProvider((context, input) -> {
                    ChestHistoryService historyService = plugin.getChestHistoryService();
                    OfflinePlayer player = context.getOrDefault("player", null);
                    if (historyService == null || player == null)
                        return List.of();
                    return historyService.getIds(player.getUniqueId()).stream().map(String::valueOf).filter(id -> id.startsWith(input)).toList();
                })
                .build();
    }
}
