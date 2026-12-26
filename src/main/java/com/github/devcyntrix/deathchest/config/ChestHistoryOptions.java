package com.github.devcyntrix.deathchest.config;

import com.google.gson.annotations.SerializedName;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record ChestHistoryOptions(
        @SerializedName("enabled") boolean enabled,
        @SerializedName("max-chests-per-player") int maxChestsPerPlayer) {

    public static final int DEFAULT_MAX_CHESTS_PER_PLAYER = 10;

    @Contract("null -> new")
    public static @NotNull ChestHistoryOptions load(@Nullable ConfigurationSection section) {
        if (section == null)
            return new ChestHistoryOptions(true, DEFAULT_MAX_CHESTS_PER_PLAYER);

        boolean enabled = section.getBoolean("enabled", true);
        int maxChestsPerPlayer = Math.max(1, section.getInt("max-chests-per-player", DEFAULT_MAX_CHESTS_PER_PLAYER));
        return new ChestHistoryOptions(enabled, maxChestsPerPlayer);
    }
}
