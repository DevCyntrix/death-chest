package com.github.devcyntrix.deathchest.command.admin.history;

import cloud.commandframework.Command;
import cloud.commandframework.bukkit.parsers.OfflinePlayerArgument;
import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.command.CommandProvider;
import com.github.devcyntrix.deathchest.feature.history.ChestHistoryEntry;
import com.github.devcyntrix.deathchest.feature.history.ChestHistoryService;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import java.util.function.Function;

public class HistoryCommandProvider implements CommandProvider {

    private final DeathChestPlugin plugin;

    public HistoryCommandProvider(DeathChestPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Command.Builder<CommandSender> provide(Command.Builder<CommandSender> builder) {
        return builder
                .permission("deathchest.command.history")
                .argument(OfflinePlayerArgument.of("player"))
                .handler(commandContext -> {
                    CommandSender sender = commandContext.getSender();
                    OfflinePlayer player = commandContext.get("player");

                    ChestHistoryService historyService = plugin.getChestHistoryService();
                    if (historyService == null) {
                        sender.sendMessage(plugin.getPrefix() + "§cThe chest history is disabled in the config.yml");
                        return;
                    }

                    List<ChestHistoryEntry> entries = historyService.getEntries(player.getUniqueId());
                    if (entries.isEmpty()) {
                        sender.sendMessage(plugin.getPrefix() + "§cNo death chests found");
                        return;
                    }

                    sender.sendMessage(plugin.getPrefix() + "§7Latest death chests of " + player.getName() + ":");
                    Audience audience = plugin.getAudience(sender);
                    entries.forEach(entry -> audience.sendMessage(createLine(player, entry, historyService.getState(entry))));
                });
    }

    private Component createLine(OfflinePlayer player, ChestHistoryEntry entry, ChestHistoryService.State state) {
        String date = DateFormat.getDateTimeInstance().format(new Date(entry.createdAt()));
        int items = entry.items().stream().mapToInt(ItemStack::getAmount).sum();

        TextComponent line = Component.text("%d: %s, %s %d %d %d, %d items, ".formatted(entry.id(), date, entry.world(), entry.x(), entry.y(), entry.z(), items), NamedTextColor.GRAY)
                .append(switch (state) {
                    case ACTIVE -> Component.text("still exists", NamedTextColor.GREEN);
                    case REMOVED -> Component.text("expired or deleted", NamedTextColor.YELLOW);
                    case EMPTY -> Component.text("empty", NamedTextColor.DARK_GRAY);
                    case LOST -> Component.text("lost", NamedTextColor.RED);
                    case RESTORED -> Component.text("already restored", NamedTextColor.AQUA);
                    case WORLD_NOT_LOADED -> Component.text("world not loaded", NamedTextColor.DARK_GRAY);
                });
        if (!entry.items().isEmpty())
            line = line.append(createButton("View", ClickEvent::runCommand, "/deathchest inspect %s %d".formatted(player.getName(), entry.id())));
        if (state != ChestHistoryService.State.WORLD_NOT_LOADED)
            line = line.append(createButton("Teleport", ClickEvent::runCommand, "/deathchest teleport %s %d".formatted(player.getName(), entry.id())));
        if (state == ChestHistoryService.State.LOST || state == ChestHistoryService.State.REMOVED)
            line = line.append(createButton("Restore", ClickEvent::suggestCommand, "/deathchest restore %s %d".formatted(player.getName(), entry.id())));
        return line;
    }

    private Component createButton(String text, Function<String, ClickEvent> clickEvent, String command) {
        return Component.text(" [" + text + "]", NamedTextColor.GOLD)
                .clickEvent(clickEvent.apply(command))
                .hoverEvent(HoverEvent.showText(Component.text(command)));
    }
}
