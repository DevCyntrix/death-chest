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
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;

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
         * The chest expired or was deleted and still had items
         */
        REMOVED,
        /**
         * All items were taken out or dropped
         */
        EMPTY,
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

    /**
     * The hashes of the saved items to avoid writing the same state again
     */
    private final Map<DeathChestModel, Integer> savedItems = new WeakHashMap<>();

    public ChestHistoryService(@NotNull DeathChestPlugin plugin, @NotNull ChestHistoryStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    public void add(@NotNull DeathChestModel model) {
        if (model.getOwner() == null || model.getWorld() == null)
            return;
        ChestHistoryEntry entry = createEntry(model, 0);
        savedItems.put(model, entry.items().hashCode());
        store.add(entry);
    }

    /**
     * Saves the current items of the chest.
     *
     * @return true if the items have been changed since the last time
     */
    public boolean update(@NotNull DeathChestModel model) {
        if (model.getOwner() == null || model.getWorld() == null)
            return false;
        ChestHistoryEntry entry = createEntry(model, 0);
        Integer previous = savedItems.put(model, entry.items().hashCode());
        if (previous != null && previous == entry.items().hashCode())
            return false;
        store.update(entry);
        return true;
    }

    /**
     * Saves the items which were left in the chest. Items which have already been taken or dropped cannot be restored.
     */
    public void markAsDestroyed(@NotNull DeathChestModel model) {
        if (model.getOwner() == null || model.getWorld() == null)
            return;
        savedItems.remove(model);
        store.update(createEntry(model, System.currentTimeMillis()));
    }

    /**
     * Applies the changes which are not in the storage because of a server crash. Otherwise, items which have already been
     * taken out would be in the chest again.
     *
     * @param model   the chest from the storage
     * @param savedAt the time when the storage was saved
     * @return false if the chest has already been destroyed
     */
    public boolean synchronize(@NotNull DeathChestModel model, long savedAt) {
        if (model.getOwner() == null)
            return true;
        ChestHistoryEntry entry = store.getEntryByCreation(model.getOwner().getUniqueId(), model.getCreatedAt());
        if (entry == null || entry.updatedAt() <= savedAt)
            return true;
        if (entry.destroyedAt() > 0 || entry.restoredAt() > 0 || entry.items().isEmpty())
            return false;

        model.getInventory().clear();
        model.getInventory().addItem(entry.items().toArray(ItemStack[]::new));
        return true;
    }

    private ChestHistoryEntry createEntry(DeathChestModel model, long destroyedAt) {
        Location location = model.getLocation();
        List<ItemStack> items = Arrays.stream(model.getInventory().getContents())
                .filter(Objects::nonNull)
                .filter(item -> !item.getType().isAir())
                .map(ItemStack::clone)
                .toList();
        return new ChestHistoryEntry(
                0, // The store knows the id
                model.getOwner().getUniqueId(),
                model.getWorld().getName(), location.getBlockX(), location.getBlockY(), location.getBlockZ(),
                model.getCreatedAt(), model.getExpireAt(),
                model.isProtected(),
                items,
                System.currentTimeMillis(), destroyedAt, 0
        );
    }

    public @NotNull List<Integer> getIds(@NotNull UUID owner) {
        return store.getIds(owner);
    }

    /**
     * @return the id of the chest or null if it isn't in the history, for example because it was created by an older version
     */
    public @Nullable Integer getId(@NotNull DeathChestModel model) {
        if (model.getOwner() == null)
            return null;
        return store.getId(model.getOwner().getUniqueId(), model.getCreatedAt());
    }

    public @NotNull List<ChestHistoryEntry> getEntries(@NotNull UUID owner) {
        return store.getIds(owner).stream()
                .map(id -> store.getEntry(owner, id))
                .filter(Objects::nonNull)
                .toList();
    }

    public @Nullable ChestHistoryEntry getEntry(@NotNull UUID owner, int id) {
        return store.getEntry(owner, id);
    }

    public @NotNull State getState(@NotNull ChestHistoryEntry entry) {
        if (entry.restoredAt() > 0)
            return State.RESTORED;
        if (entry.destroyedAt() > 0)
            return entry.items().isEmpty() ? State.EMPTY : State.REMOVED;
        World world = Bukkit.getWorld(entry.world());
        if (world == null)
            return State.WORLD_NOT_LOADED;
        boolean active = plugin.getChests(world)
                .anyMatch(model -> model.getCreatedAt() == entry.createdAt() && model.getOwner() != null && entry.owner().equals(model.getOwner().getUniqueId()));
        return active ? State.ACTIVE : State.LOST;
    }

    /**
     * Creates a new chest with the last known items of the chest. The chest is placed at the previous location
     * or next to it if the location is occupied.
     *
     * @param entry the chest to restore
     * @return the new chest
     * @throws IllegalStateException if the chest cannot be restored
     */
    public @NotNull DeathChestModel restore(@NotNull ChestHistoryEntry entry) {
        switch (getState(entry)) {
            case ACTIVE -> throw new IllegalStateException("The chest still exists");
            case EMPTY -> throw new IllegalStateException("All items of the chest were already taken out or dropped");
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

        store.update(entry.withRestoredAt(createdAt));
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
