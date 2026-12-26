package com.github.devcyntrix.deathchest.feature.hologram;

import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import com.github.devcyntrix.deathchest.feature.placeholder.PlaceholderService;
import com.github.devcyntrix.hologram.api.HologramTextLine;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;

/**
 * Updates the hologram lines whose text can change. It has to run in the server thread.
 */
public class HologramRunnable extends BukkitRunnable {

    private final DeathChestModel chest;
    private final Map<HologramTextLine, String> preparedLines;
    private final Map<HologramTextLine, String> currentTexts = new HashMap<>();
    private final PlaceholderService controller;

    public HologramRunnable(DeathChestModel chest, Map<HologramTextLine, String> preparedLines, PlaceholderService controller) {
        this.chest = chest;
        this.preparedLines = preparedLines;
        this.controller = controller;
    }

    @Override
    public void run() {
        preparedLines.forEach((line, prepared) -> {
            String text = controller.render(chest, prepared);
            if (!text.equals(currentTexts.put(line, text)))
                line.rename(text);
        });
    }
}
