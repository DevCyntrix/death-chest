package com.github.devcyntrix.deathchest.feature.history;

import com.github.devcyntrix.deathchest.api.event.DeathChestDestroyEvent;
import com.github.devcyntrix.deathchest.api.event.DeathChestSpawnEvent;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * Keeps the history up to date. The players are saved at the same time because the server would reset them to an older
 * state after a crash. Then, the items would be in the inventory of the player and in the chest.
 */
public class ChestHistoryListener implements Listener {

    private final Plugin plugin;
    private final ChestHistoryService historyService;
    private final Consumer<Player> playerSaver;

    public ChestHistoryListener(@NotNull Plugin plugin, @NotNull ChestHistoryService historyService, @NotNull Consumer<Player> playerSaver) {
        this.plugin = plugin;
        this.historyService = historyService;
        this.playerSaver = playerSaver;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSpawn(DeathChestSpawnEvent event) {
        historyService.add(event.getDeathChest());
        savePlayer(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof DeathChestModel model) || model.isDeleting())
            return;
        if (historyService.update(model) && event.getPlayer() instanceof Player player)
            savePlayer(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDestroy(DeathChestDestroyEvent event) {
        historyService.markAsDestroyed(event.getDeathChest());
    }

    private void savePlayer(Player player) {
        // The inventory of the player is updated after the event
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) // Otherwise, the server has already saved the player
                playerSaver.accept(player);
        });
    }
}
