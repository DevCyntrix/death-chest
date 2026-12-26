package com.github.devcyntrix.deathchest.api;

import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

import java.io.Closeable;
import java.io.IOException;
import java.util.Collection;
import java.util.Set;

public interface DeathChestStore extends Closeable {

    ConfigurationSection getDefaultOptions();

    void init(DeathChestPlugin plugin, ConfigurationSection section) throws IOException;

    /**
     * Loads the chests of a world which has been loaded after the initialization of the store.
     * Does nothing if the chests of the world are already loaded.
     *
     * @param world the loaded world
     * @throws IOException if the chests cannot be read
     */
    default void loadWorld(@NotNull World world) throws IOException {
    }

    /**
     * Saves the chests of a world and removes them from the store because the world is unloading.
     *
     * @param world the unloading world
     * @throws IOException if the chests cannot be saved
     */
    default void unloadWorld(@NotNull World world) throws IOException {
    }

    void put(DeathChestModel chest);

    void update(Collection<DeathChestModel> chests);

    Set<DeathChestModel> getChests();

    Set<DeathChestModel> getChests(@NotNull World world);

    void remove(DeathChestModel chest);

}
