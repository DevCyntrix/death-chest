package com.github.devcyntrix.deathchest.feature.chest;

import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.api.ChestListener;
import com.github.devcyntrix.deathchest.api.audit.AuditAction;
import com.github.devcyntrix.deathchest.api.audit.AuditItem;
import com.github.devcyntrix.deathchest.api.audit.info.CreateChestInfo;
import com.github.devcyntrix.deathchest.api.event.DeathChestDestroyEvent;
import com.github.devcyntrix.deathchest.api.DeathChestStore;
import com.github.devcyntrix.deathchest.config.DeathChestConfig;
import com.github.devcyntrix.deathchest.config.InventoryOptions;
import com.github.devcyntrix.deathchest.config.ThiefProtectionOptions;
import com.github.devcyntrix.deathchest.feature.audit.AuditService;
import com.github.devcyntrix.deathchest.util.ChestModelStringLookup;
import com.github.devcyntrix.deathchest.util.DurationFormatter;
import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import com.google.inject.Singleton;
import me.clip.placeholderapi.PlaceholderAPI;
import org.apache.commons.text.StringSubstitutor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.Closeable;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

@Singleton
public class DeathChestService implements Closeable {

    private static final int SEARCH_RADIUS = 3;

    private final DeathChestPlugin plugin;
    private final Logger logger;
    private final AuditService auditService;
    private final DeathChestStore storage;

    private final Set<ChestListener> listeners = new HashSet<>();

    protected final Table<World, Location, DeathChestModel> loadedChests = HashBasedTable.create();

    private final DurationFormatter durationFormatter;

    public DeathChestService(DeathChestPlugin plugin, Logger logger, AuditService auditService, DeathChestStore storage) {
        this.plugin = plugin;
        this.logger = logger;
        this.auditService = auditService;
        this.storage = storage;

        this.durationFormatter = new DurationFormatter(getConfig().durationFormat());
    }

    public void registerAdapter(ChestListener adapter) {
        this.listeners.add(adapter);
    }

    public void loadChests() {
        Bukkit.getWorlds()
                .forEach(this::loadChests);
    }

    public void loadChests(World world) {
        try {
            this.storage.loadWorld(world);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Failed to load the death chests of the world \"" + world.getName() + "\". New chests in this world will not be saved.", e);
        }

        this.storage.getChests(world)
                .forEach(model -> {
                    for (ChestListener listener : listeners) {
                        listener.onLoad(model);
                    }
                    this.loadedChests.put(model.getWorld(), model.getLocation(), model);
                });
        logger.info(this.loadedChests.row(world).size() + " death chests loaded in world \"" + world.getName() + "\"");
        long time = System.currentTimeMillis();
        logger.info("  Of these %d have expired".formatted(this.loadedChests.row(world).values().stream().filter(model1 -> model1.getExpireAt() < time).count()));
    }

    public @NotNull DeathChestModel createChest(@NotNull Location location, long expireAt, @Nullable Player player, ItemStack @NotNull ... items) {
        boolean protectedChest = player != null && player.hasPermission(getConfig().chestOptions().thiefProtectionOptions().permission());
        return createChest(location, System.currentTimeMillis(), expireAt, player, protectedChest, items);
    }

    public @NotNull DeathChestModel createChest(@NotNull Location location, long createdAt, long expireAt, @Nullable OfflinePlayer player, boolean isProtected, ItemStack @NotNull ... items) {
        // Another chest at the same location would be replaced and its items would be lost
        if (getChest(location) != null)
            throw new IllegalStateException("There is already a death chest at " + location);

        DeathChestModel model = new DeathChestModel(location, createdAt, expireAt, player, isProtected);
        StringSubstitutor substitution = new StringSubstitutor(new ChestModelStringLookup(this, plugin.getDeathChestConfig(), model, durationFormatter));

        // Creates inventory
        InventoryOptions inventoryOptions = getConfig().inventoryOptions();

        model.setInventory(inventoryOptions.createInventory(model, title -> {
            title = substitution.replace(title);
            if (DeathChestPlugin.isPlaceholderAPIEnabled()) {
                title = PlaceholderAPI.setPlaceholders(player, title);
            }
            return title;
        }, items));

        for (ChestListener listener : listeners) {
            listener.onCreate(model);
        }

        this.loadedChests.put(model.getWorld(), model.getLocation(), model);

        if (auditService != null)
            auditService.log(new AuditItem(new Date(), AuditAction.CREATE_CHEST, new CreateChestInfo(model)));

        return model;
    }

    /**
     * Searches for the nearest position where a chest can be placed. Positions on top of a block are preferred if the
     * origin is already in use.
     *
     * @param origin the preferred block location
     * @return the origin, the nearest free position or null if there is none
     */
    public @Nullable Location findFreePosition(@NotNull Location origin) {
        if (plugin.canPlaceChestAt(origin))
            return origin;

        List<Location> positions = new ArrayList<>();
        for (int x = -SEARCH_RADIUS; x <= SEARCH_RADIUS; x++) {
            for (int y = -SEARCH_RADIUS; y <= SEARCH_RADIUS; y++) {
                for (int z = -SEARCH_RADIUS; z <= SEARCH_RADIUS; z++) {
                    Location position = origin.clone().add(x, y, z);
                    if (plugin.canPlaceChestAt(position))
                        positions.add(position);
                }
            }
        }
        return positions.stream()
                .min(Comparator.<Location, Boolean>comparing(position -> !position.clone().subtract(0, 1, 0).getBlock().getType().isSolid())
                        .thenComparingDouble(position -> position.distanceSquared(origin)))
                .orElse(null);
    }

    public @Nullable DeathChestModel getChest(@NotNull Location location) {
        return this.loadedChests.get(location.getWorld(), location);
    }

    public @NotNull Collection<DeathChestModel> getChests() {
        return this.loadedChests.values();
    }

    public @NotNull Collection<DeathChestModel> getChests(World world) {
        return this.loadedChests.row(world).values();
    }

    public long getProtectionExpiresAt(@NotNull DeathChestModel model) {
        ThiefProtectionOptions protectionOptions = plugin.getDeathChestConfig().chestOptions().thiefProtectionOptions();

        long remainingTime = 0L;
        long expiration = protectionOptions.expiration().toMillis();
        if (expiration > 0) {
            remainingTime = expiration + model.getCreatedAt();
        }

        return remainingTime;
    }

    /**
     * Calculates the remaining protection time.
     *
     * @param model the chest
     * @return the remaining protection time
     */
    public long getRemainingProtection(@NotNull DeathChestModel model) {
        long protectionExpiresAt = getProtectionExpiresAt(model);

        // Because it is zero if there is no expiration
        if (protectionExpiresAt <= 0)
            return 0;

        return protectionExpiresAt - System.currentTimeMillis();
    }

    public boolean isAccessibleBy(@NotNull DeathChestModel model, @NotNull Player player) {
        ThiefProtectionOptions protectionOptions = plugin.getDeathChestConfig().chestOptions().thiefProtectionOptions();

        long remainingTime = getRemainingProtection(model);

        return !model.isProtected() ||
                model.getOwner() == null ||
                model.getOwner().getUniqueId().equals(player.getUniqueId()) ||
                player.hasPermission(protectionOptions.bypassPermission()) ||
                remainingTime < 0;
    }

    public void destroyChest(DeathChestModel model) {
        // Prevent multiple invocation
        if (model.isDeleting())
            return;
        model.setDeleting(true);

        model.cancelTasks();
        for (ChestListener listener : this.listeners) {
            listener.onDestroy(model);
        }

        model = this.loadedChests.remove(model.getWorld(), model.getLocation()); // Remove from cache
        if (model == null)
            throw new IllegalArgumentException("Invalid model");

        this.storage.remove(model); // Remove from database

        Bukkit.getPluginManager().callEvent(new DeathChestDestroyEvent(model));
    }


    /**
     * Unloads the death chests in all worlds.
     */
    @Override
    public void close() {
        unloadChests();
    }

    private void unloadChests() {
        saveChests();

        this.loadedChests.values().forEach(model -> {
            this.listeners.forEach(listener -> listener.onUnload(model));
            model.cancelTasks();
        });
        this.loadedChests.clear();
    }

    public void unloadChests(World world, boolean save) {
        if (save) {
            saveChests(world);
        }

        Collection<DeathChestModel> values = this.loadedChests.row(world).values();
        for (DeathChestModel model : values) {
            this.listeners.forEach(listener -> listener.onUnload(model));
            model.cancelTasks();
        }
        values.clear();

        try {
            this.storage.unloadWorld(world);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Failed to save the death chests of the world \"" + world.getName() + "\"", e);
        }
    }

    public void saveChests() {
        this.storage.update(this.loadedChests.values());
    }

    public void saveChests(@NotNull World world) {
        Collection<DeathChestModel> values = this.loadedChests.row(world).values();
        this.storage.update(values);
    }


    public DeathChestConfig getConfig() {
        return this.plugin.getDeathChestConfig();
    }
}
