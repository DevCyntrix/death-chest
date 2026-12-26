package com.github.devcyntrix.deathchest.command;

import cloud.commandframework.Command;
import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import com.github.devcyntrix.deathchest.feature.history.ChestHistoryService;
import com.github.devcyntrix.deathchest.feature.placeholder.PlaceholderService;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.List;

/**
 * Shows the player where the own death chests are.
 */
public class ListCommandProvider implements CommandProvider {

    private final DeathChestPlugin plugin;

    public ListCommandProvider(DeathChestPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Command.Builder<CommandSender> provide(Command.Builder<CommandSender> builder) {
        return builder
                .permission("deathchest.command.list")
                .handler(commandContext -> {
                    CommandSender sender = commandContext.getSender();
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage("§cYou have to be in game");
                        return;
                    }

                    List<DeathChestModel> chests = plugin.getChests()
                            .filter(model -> model.getOwner() != null && player.getUniqueId().equals(model.getOwner().getUniqueId()))
                            .sorted(Comparator.comparingLong(DeathChestModel::getCreatedAt).reversed())
                            .toList();
                    if (chests.isEmpty()) {
                        player.sendMessage(plugin.getPrefix() + "§7You have no death chests");
                        return;
                    }

                    // The ids are only available in the history
                    ChestHistoryService historyService = player.hasPermission("deathchest.command.teleport") ? plugin.getChestHistoryService() : null;
                    Audience audience = plugin.getAudience(player);
                    PlaceholderService placeholderService = plugin.getPlaceHolderService();
                    player.sendMessage(plugin.getPrefix() + "§7Your death chests:");
                    for (DeathChestModel model : chests) {
                        String remaining = model.isExpiring() ? "disappears in §c${duration}" : "never disappears";
                        Component line = LegacyComponentSerializer.legacySection().deserialize(placeholderService.replace(model, "§8- §f${x} ${y} ${z} §7in §f${world_alias}§7, " + remaining));
                        Integer id = historyService != null ? historyService.getId(model) : null;
                        if (id != null)
                            line = line.append(CommandButton.create("Teleport", ClickEvent::runCommand, "/deathchest teleport %s %d".formatted(player.getName(), id)));
                        audience.sendMessage(line);
                    }
                });
    }
}
