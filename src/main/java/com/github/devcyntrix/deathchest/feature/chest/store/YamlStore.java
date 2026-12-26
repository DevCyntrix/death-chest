package com.github.devcyntrix.deathchest.feature.chest.store;

import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.api.DeathChestStore;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import com.github.devcyntrix.deathchest.feature.history.ChestHistoryService;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.Lists;
import com.google.common.collect.Multimap;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * Currently not used but will be implemented soon.
 */
public class YamlStore implements DeathChestStore {

    private final Multimap<World, DeathChestModel> deathChestsCache = HashMultimap.create();
    private final Set<World> loadedWorlds = new HashSet<>();

    private DeathChestPlugin plugin;

    @Override
    public ConfigurationSection getDefaultOptions() {
        return new MemoryConfiguration();
    }

    private File getFile(World world, boolean create) throws IOException {
        File worldFolder = world.getWorldFolder();
        File file = new File(worldFolder, "death-chests.yml");
        if (create && !file.isFile() && !file.createNewFile())
            throw new IOException("Failed to create file \"%s\"".formatted(file));

        return file;
    }

    /**
     * Migrates the chests out of the saved-chests.yml file to the chests folder which separates the chests by world
     *
     * @param fromFile the saved-chests file
     */
    private void migrateChests(DeathChestPlugin plugin, File[] files, Logger logger) {
        logger.info("Starting death chest migration...");

        for (File file : files) {
            String name = file.getName();
            String realName = name.substring(0, name.lastIndexOf('.'));

            World world = Bukkit.getWorld(realName);
            if (world == null) {
                continue;
            }

            try {
                File newLocation = getFile(world, false);
                if (!file.renameTo(newLocation))
                    logger.severe("Failed to move the file \"" + file + "\" to \"" + newLocation + "\".");
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

    }

    @Override
    public void init(@NotNull DeathChestPlugin plugin, @NotNull ConfigurationSection section) throws IOException {
        this.plugin = plugin;
        Logger logger = plugin.getLogger();

        String filename = section.getString("folder", "chests");
        File chestsFolder = new File(plugin.getDataFolder(), filename);
        File[] files = chestsFolder.listFiles();
        if (files != null) {
            migrateChests(plugin, files, logger);
            files = chestsFolder.listFiles();
            if (files != null && files.length == 0) {
                if (!chestsFolder.delete()) {
                    logger.info("Failed to delete old \"" + chestsFolder + "\" folder");
                }
            }
        }

        // Load all chests of loaded worlds
        for (World world : Bukkit.getWorlds()) {
            loadWorld(world);
        }

    }

    @Override
    public void loadWorld(@NotNull World world) throws IOException {
        if (this.loadedWorlds.contains(world))
            return;

        File worldFile = getFile(world, false);
        if (worldFile.isFile()) {
            YamlConfiguration configuration = new YamlConfiguration();
            try {
                configuration.load(worldFile);
            } catch (InvalidConfigurationException e) {
                throw new IOException("Failed to parse the file \"%s\"".formatted(worldFile), e);
            }

            List<Map<String, Object>> chests = (List<Map<String, Object>>) configuration.getList("chests", Collections.emptyList());
            List<Map<String, Object>> validChests = removeInvalidEntries(chests);
            if (validChests.size() != chests.size()) {
                plugin.getLogger().warning("Removed %d empty or duplicated death chests of the world \"%s\"".formatted(chests.size() - validChests.size(), world.getName()));
            }

            // Older files don't have the time
            long savedAt = configuration.getLong("saved-at", worldFile.lastModified());
            ChestHistoryService historyService = plugin.getChestHistoryService();

            validChests.stream()
                    .map(map -> DeathChestModel.deserialize(map, plugin.getDeathChestConfig().inventoryOptions(), plugin.getPlaceHolderService()))
                    .filter(Objects::nonNull)
                    .filter(model -> historyService == null || historyService.synchronize(model, savedAt))
                    .forEach(model -> this.deathChestsCache.put(world, model));
        }

        // Only worlds which were read successfully are allowed to be saved. Otherwise, the existing chests would be lost.
        this.loadedWorlds.add(world);
    }

    @Override
    public void unloadWorld(@NotNull World world) throws IOException {
        if (!this.loadedWorlds.contains(world))
            return;
        saveWorld(world);
        this.loadedWorlds.remove(world);
        this.deathChestsCache.removeAll(world);
    }

    /**
     * Removes empty chests and keeps only one chest per location.
     * <p>
     * The versions 3.0.0 and 3.0.1 saved copies of the same chest and did not remove looted chests. The copy with the
     * fewest items is the most recent state of the chest. If it is empty, the chest has already been looted.
     */
    private static List<Map<String, Object>> removeInvalidEntries(List<Map<String, Object>> chests) {
        Map<Location, Map<String, Object>> result = new LinkedHashMap<>();
        for (Map<String, Object> chest : chests) {
            if (!(chest.get("location") instanceof Location location))
                continue;
            result.merge(location, chest, (first, second) -> {
                int compare = Long.compare(getCreatedAt(first), getCreatedAt(second));
                if (compare != 0)
                    return compare > 0 ? first : second; // Only the newest chest exists in the world
                return countItems(first) <= countItems(second) ? first : second;
            });
        }
        return result.values().stream().filter(chest -> countItems(chest) > 0).toList();
    }

    private static long getCreatedAt(Map<String, Object> chest) {
        return Long.parseLong(chest.get("createdAt").toString());
    }

    private static int countItems(Map<String, Object> chest) {
        if (!(chest.get("items") instanceof List<?> items))
            return 0;
        return items.stream()
                .filter(ItemStack.class::isInstance)
                .mapToInt(item -> ((ItemStack) item).getAmount())
                .sum();
    }

    @Override
    public void put(DeathChestModel chest) {
        this.deathChestsCache.put(chest.getWorld(), chest);
    }

    @Override
    public void update(Collection<DeathChestModel> chests) {
        for (DeathChestModel chest : chests) {
            this.deathChestsCache.put(chest.getWorld(), chest);
        }
    }

    @Override
    public Set<DeathChestModel> getChests() {
        return new HashSet<>(this.deathChestsCache.values());
    }

    @Override
    public Set<DeathChestModel> getChests(@NotNull World world) {
        return new HashSet<>(this.deathChestsCache.get(world));
    }

    @Override
    public void remove(@NotNull DeathChestModel chest) {
        this.deathChestsCache.remove(chest.getWorld(), chest);
    }

    @Override
    public void close() throws IOException {
        // It is important to save all loaded worlds, even without chests, to avoid duplication bugs because the last death chest in the worlds cannot be overwritten
        for (World world : this.loadedWorlds) {
            saveWorld(world);
        }
    }

    private void saveWorld(World world) throws IOException {
        File worldFile = getFile(world, true);

        List<Map<String, Object>> collect = deathChestsCache.get(world).stream()
                .map(DeathChestModel::serialize)
                .collect((Supplier<List<Map<String, Object>>>) Lists::newArrayList, List::add, List::addAll);
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set("chests", collect);
        configuration.set("saved-at", System.currentTimeMillis());
        configuration.save(worldFile);
    }
}
