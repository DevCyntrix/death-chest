package com.github.devcyntrix.deathchest.command.admin.history;

import cloud.commandframework.Command;
import cloud.commandframework.bukkit.parsers.OfflinePlayerArgument;
import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.command.CommandProvider;
import com.github.devcyntrix.deathchest.feature.history.ChestHistoryEntry;
import com.github.devcyntrix.deathchest.feature.history.ChestHistoryService;
import com.github.devcyntrix.deathchest.util.SafeLocationFinder;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Teleports an admin next to a death chest. It also works if the chest doesn't exist anymore.
 */
public class TeleportCommandProvider implements CommandProvider {

    private final DeathChestPlugin plugin;

    public TeleportCommandProvider(DeathChestPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Command.Builder<CommandSender> provide(Command.Builder<CommandSender> builder) {
        return builder
                .permission("deathchest.command.teleport")
                .argument(OfflinePlayerArgument.of("player"))
                .argument(ChestIdArgument.of(plugin, "id"))
                .handler(commandContext -> {
                    CommandSender sender = commandContext.getSender();
                    if (!(sender instanceof Player admin)) {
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

                    World world = Bukkit.getWorld(entry.world());
                    if (world == null) {
                        sender.sendMessage(plugin.getPrefix() + "§cThe world \"%s\" is not loaded".formatted(entry.world()));
                        return;
                    }

                    Location chest = new Location(world, entry.x(), entry.y(), entry.z());
                    Location target = SafeLocationFinder.findNextTo(chest);
                    if (target == null) {
                        if (admin.getGameMode() != GameMode.CREATIVE && admin.getGameMode() != GameMode.SPECTATOR) {
                            sender.sendMessage(plugin.getPrefix() + "§cThere is no safe position next to the death chest at %d %d %d. Use the creative or spectator mode to teleport anyway.".formatted(entry.x(), entry.y(), entry.z()));
                            return;
                        }
                        target = chest.clone().add(0.5, 1, 0.5);
                    }

                    if (!admin.teleport(target)) {
                        sender.sendMessage(plugin.getPrefix() + "§cThe teleport was cancelled");
                        return;
                    }
                    boolean exists = historyService.getState(entry) == ChestHistoryService.State.ACTIVE;
                    sender.sendMessage(plugin.getPrefix() + "§7You were teleported to the death chest %d of %s%s".formatted(entry.id(), player.getName(), exists ? "" : ". §cIt doesn't exist anymore"));
                });
    }
}
