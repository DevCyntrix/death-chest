package com.github.devcyntrix.deathchest.feature.history;

import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import com.github.devcyntrix.deathchest.feature.lastchest.LastDeathChestService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.Closeable;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Remembers the latest death chests of the players and restores them, for example after a server crash.
 */
public class ChestHistoryService implements Closeable {

    public enum State {
        /**
         * The chest is still in the world
         */
        ACTIVE,
        /**
         * The chest was looted, destroyed or expired
         */
        REMOVED,
        /**
         * The chest disappeared without being removed, for example because of a server crash
         */
        LOST,
        /**
         * The chest has already been restored
         */
        RESTORED,
        /**
         * The world of the chest isn't loaded
         */
        WORLD_NOT_LOADED
    }

    private final DeathChestPlugin plugin;
    private final ChestHistoryStore store;

    public ChestHistoryService(@NotNull DeathChestPlugin plugin, @NotNull ChestHistoryStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    public void add(@NotNull DeathChestModel model) {
        if (model.getOwner() == null || model.getWorld() == null)
            return;
        Location location = model.getLocation();
        List<ItemStack> items = Arrays.stream(model.getInventory().getContents())
                .filter(Objects::nonNull)
                .filter(item -> !item.getType().isAir())
                .toList();
        store.save(new ChestHistoryEntry(
                model.getOwner().getUniqueId(),
                model.getWorld().getName(), location.getBlockX(), location.getBlockY(), location.getBlockZ(),
                model.getCreatedAt(), model.getExpireAt(),
                model.isProtected(),
                items,
                0, 0
        ));
    }

    public void markAsDestroyed(@NotNull DeathChestModel model) {
        if (model.getOwner() == null)
            return;
        store.markAsDestroyed(model.getOwner().getUniqueId(), model.getCreatedAt());
    }

    public @NotNull List<Long> getIds(@NotNull UUID owner) {
        return store.getIds(owner);
    }

    public @NotNull List<ChestHistoryEntry> getEntries(@NotNull UUID owner) {
        return store.getIds(owner).stream()
                .map(id -> store.getEntry(owner, id))
                .filter(Objects::nonNull)
                .toList();
    }

    public @Nullable ChestHistoryEntry getEntry(@NotNull UUID owner, long id) {
        return store.getEntry(owner, id);
    }

    public @NotNull State getState(@NotNull ChestHistoryEntry entry) {
        if (entry.restoredAt() > 0)
            return State.RESTORED;
        if (entry.destroyedAt() > 0)
            return State.REMOVED;
        World world = Bukkit.getWorld(entry.world());
        if (world == null)
            return State.WORLD_NOT_LOADED;
        boolean active = plugin.getChests(world)
                .anyMatch(model -> model.getCreatedAt() == entry.createdAt() && model.getOwner() != null && entry.owner().equals(model.getOwner().getUniqueId()));
        return active ? State.ACTIVE : State.LOST;
    }

    /**
     * Creates a new chest with the items the chest had when it was created. The chest is placed at the previous location
     * or next to it if the location is occupied.
     *
     * @param entry the chest to restore
     * @return the new chest
     * @throws IllegalStateException if the chest cannot be restored
     */
    public @NotNull DeathChestModel restore(@NotNull ChestHistoryEntry entry) {
        switch (getState(entry)) {
            case ACTIVE -> throw new IllegalStateException("The chest still exists");
            case RESTORED -> throw new IllegalStateException("The chest has already been restored");
            case WORLD_NOT_LOADED ->
                    throw new IllegalStateException("The world \"%s\" is not loaded".formatted(entry.world()));
        }
        if (entry.items().isEmpty())
            throw new IllegalStateException("The chest has no items");

        Location location = plugin.getDeathChestService().findFreePosition(new Location(Bukkit.getWorld(entry.world()), entry.x(), entry.y(), entry.z()));
        if (location == null)
            throw new IllegalStateException("There is no free position near the previous location");

        long createdAt = System.currentTimeMillis();
        long expireAt = entry.expireAt() > 0 ? createdAt + entry.expireAt() - entry.createdAt() : -1;
        DeathChestModel model = plugin.getDeathChestService().createChest(location, createdAt, expireAt, Bukkit.getOfflinePlayer(entry.owner()), entry.protectedChest(), entry.items().toArray(ItemStack[]::new));

        store.markAsRestored(entry.owner(), entry.id());
        add(model);

        Player player = Bukkit.getPlayer(entry.owner());
        if (player != null) {
            LastDeathChestService lastDeathChestService = plugin.getLastDeathChestService();
            lastDeathChestService.getLastDeathChests().put(player, model);
        }
        return model;
    }

    @Override
    public void close() {
        store.close();
    }
}
