package com.github.devcyntrix.deathchest.feature.hologram;

import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.api.ChestListener;
import com.github.devcyntrix.deathchest.config.HologramOptions;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import com.github.devcyntrix.deathchest.feature.placeholder.PlaceholderService;
import com.github.devcyntrix.hologram.api.Hologram;
import com.github.devcyntrix.hologram.api.HologramTextLine;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.scheduler.BukkitTask;

import java.util.LinkedHashMap;
import java.util.Map;

public class HologramChestListener implements ChestListener {

    private final DeathChestPlugin plugin;
    private final HologramService controller;
    private final HologramOptions options;

    private final PlaceholderService placeHolderService;

    public HologramChestListener(DeathChestPlugin plugin, HologramService controller, HologramOptions options, PlaceholderService placeHolderService) {
        this.plugin = plugin;
        this.controller = controller;
        this.options = options;
        this.placeHolderService = placeHolderService;
    }

    @Override
    public void onCreate(DeathChestModel model) {
        Chunk chunk = model.getLocation().getChunk();
        boolean loaded = chunk.isLoaded();
        if (!loaded)
            chunk.load();

        Location holoPos = model.getLocation().clone().add(0.5, options.height(), 0.5);
        Hologram hologram = controller.spawnHologram(holoPos, options.lineHeight());
        model.setHologram(hologram);

        Map<HologramTextLine, String> dynamicLines = new LinkedHashMap<>();
        for (String line : options.lines()) {
            String prepared = placeHolderService.prepare(model, line);
            HologramTextLine textLine = hologram.appendLine(placeHolderService.render(model, prepared));
            if (placeHolderService.isDynamic(prepared))
                dynamicLines.put(textLine, prepared);
        }

        if (!dynamicLines.isEmpty()) {
            plugin.debug(0, "Starting hologram updater...");
            BukkitTask bukkitTask = new HologramRunnable(model, dynamicLines, placeHolderService).runTaskTimer(plugin, 20, 20);
            model.getTasks().add(bukkitTask::cancel);
        }

        if (!loaded)
            chunk.unload();
    }

    @Override
    public void onDestroy(DeathChestModel model) {
        Hologram hologram = model.getHologram();
        if (hologram == null)
            return;

        Chunk chunk = hologram.getLocation().getChunk();
        boolean loaded = chunk.isLoaded();
        if (!loaded)
            chunk.load();

        hologram.delete();

        if (!loaded)
            chunk.unload();
        model.setHologram(null);
    }

    @Override
    public void onLoad(DeathChestModel model) {
        onCreate(model);
    }

    @Override
    public void onUnload(DeathChestModel model) {
        onDestroy(model);
    }
}
