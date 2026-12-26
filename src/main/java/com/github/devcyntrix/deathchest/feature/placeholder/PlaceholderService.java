package com.github.devcyntrix.deathchest.feature.placeholder;

import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.config.DeathChestConfig;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestService;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import com.github.devcyntrix.deathchest.util.ChestModelStringLookup;
import com.github.devcyntrix.deathchest.util.DurationFormatter;
import com.google.inject.Singleton;
import me.clip.placeholderapi.PlaceholderAPI;
import org.apache.commons.text.StringSubstitutor;

@Singleton
public class PlaceholderService {

    // Characters of the private use area which cannot conflict with the configured text
    private static final String MARKER_PREFIX = "\uE000";
    private static final String MARKER_SUFFIX = "\uE001";
    private static final char MARKER_ESCAPE = '\uE002';

    private final DeathChestConfig config;
    private final DeathChestService controller;
    private final DurationFormatter durationFormatter;

    public PlaceholderService(DeathChestConfig config, DeathChestService controller) {
        this.config = config;
        this.controller = controller;
        this.durationFormatter = new DurationFormatter(config.durationFormat());
    }

    /**
     * Replaces all placeholders which never change for the chest. The other ones are marked for {@link #render}.
     * That avoids resolving expensive placeholders like the player name again and again.
     *
     * @param model the chest
     * @param base  the text with placeholders
     * @return the prepared text
     */
    public String prepare(DeathChestModel model, String base) {
        ChestModelStringLookup lookup = new ChestModelStringLookup(controller, config, model, durationFormatter);
        return new StringSubstitutor(key -> isChanging(model, key) ? MARKER_PREFIX + key + MARKER_SUFFIX : lookup.lookup(key)).replace(base);
    }

    /**
     * Replaces the remaining placeholders of a prepared text.
     *
     * @param model    the chest
     * @param prepared the text from {@link #prepare}
     * @return the text to display
     */
    public String render(DeathChestModel model, String prepared) {
        ChestModelStringLookup lookup = new ChestModelStringLookup(controller, config, model, durationFormatter);
        String text = new StringSubstitutor(lookup, MARKER_PREFIX, MARKER_SUFFIX, MARKER_ESCAPE).replace(prepared);
        if (DeathChestPlugin.isPlaceholderAPIEnabled()) text = PlaceholderAPI.setPlaceholders(model.getOwner(), text);
        return text;
    }

    /**
     * Checks if the prepared text can change and has to be rendered periodically.
     */
    public boolean isDynamic(String prepared) {
        return prepared.contains(MARKER_PREFIX) || DeathChestPlugin.isPlaceholderAPIEnabled() && PlaceholderAPI.containsPlaceholders(prepared);
    }

    private boolean isChanging(DeathChestModel model, String key) {
        return switch (key) {
            case "duration" -> model.isExpiring();
            case "thief_duration" -> controller.getProtectionExpiresAt(model) > 0;
            default -> false;
        };
    }

    public String replace(DeathChestModel model, String base) {
        StringSubstitutor substitutor = new StringSubstitutor(new ChestModelStringLookup(controller, config, model, durationFormatter));
        base = substitutor.replace(base);
        if (DeathChestPlugin.isPlaceholderAPIEnabled()) base = PlaceholderAPI.setPlaceholders(model.getOwner(), base);
        return base;
    }

}
