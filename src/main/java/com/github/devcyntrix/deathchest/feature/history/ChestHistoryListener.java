package com.github.devcyntrix.deathchest.feature.history;

import com.github.devcyntrix.deathchest.api.event.DeathChestDestroyEvent;
import com.github.devcyntrix.deathchest.api.event.DeathChestSpawnEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;

public class ChestHistoryListener implements Listener {

    private final ChestHistoryService historyService;

    public ChestHistoryListener(@NotNull ChestHistoryService historyService) {
        this.historyService = historyService;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSpawn(DeathChestSpawnEvent event) {
        historyService.add(event.getDeathChest());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDestroy(DeathChestDestroyEvent event) {
        historyService.markAsDestroyed(event.getDeathChest());
    }
}
