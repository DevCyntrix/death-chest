package com.github.devcyntrix.deathchest.feature.history;

import com.github.devcyntrix.deathchest.config.InventoryOptions;
import org.bukkit.Bukkit;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.io.Closeable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Shows copies of the items of a chest. It must not be possible to take them out.
 */
public class ChestInspectionService implements Listener, Closeable {

    private static final class InspectionHolder implements InventoryHolder {
        private Inventory inventory;

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }

    private final Set<InspectionHolder> openInspections = new HashSet<>();

    public void open(@NotNull Player player, @NotNull String title, @NotNull ChestHistoryEntry entry) {
        ItemStack[] items = entry.items().stream().map(ItemStack::clone).toArray(ItemStack[]::new);

        InspectionHolder holder = new InspectionHolder();
        holder.inventory = Bukkit.createInventory(holder, InventoryOptions.InventorySize.FLEXIBLE.getSize(items.length), title);
        holder.inventory.setContents(items);

        openInspections.add(holder);
        player.openInventory(holder.inventory);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        if (event.getInventory().getHolder() instanceof InspectionHolder)
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof InspectionHolder)
            event.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof InspectionHolder holder)
            openInspections.remove(holder);
    }

    /**
     * Closes all inventories because the items could be taken out without the listener.
     */
    @Override
    public void close() {
        for (InspectionHolder holder : List.copyOf(openInspections)) {
            new ArrayList<>(holder.inventory.getViewers()).forEach(HumanEntity::closeInventory);
        }
        openInspections.clear();
    }
}
