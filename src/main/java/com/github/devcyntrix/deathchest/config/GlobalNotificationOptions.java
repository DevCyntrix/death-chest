package com.github.devcyntrix.deathchest.config;

import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import com.github.devcyntrix.deathchest.feature.placeholder.PlaceholderService;
import com.google.gson.annotations.SerializedName;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public record GlobalNotificationOptions(
        @SerializedName("enabled") boolean enabled,
        @SerializedName("exclude-died-player") boolean excludeDiedPlayer,
        @SerializedName("message") String[] message) {

    public static @NotNull GlobalNotificationOptions load(@Nullable ConfigurationSection section) {
        if (section == null)
            return new GlobalNotificationOptions(false, false, null);

        boolean enabled = section.getBoolean("enabled", false);
        boolean excludeDiedPlayer = section.getBoolean("exclude-died-player", false);
        String message = section.getString("message");
        String[] coloredMessage = null;
        if (message != null) {
            TextComponent deserialize = LegacyComponentSerializer.legacyAmpersand().deserialize(message);
            String serialize = MiniMessage.miniMessage().serialize(deserialize)
                    .replace("\\", ""); // Necessary to combine legacy color codes with mini message
            coloredMessage = serialize.split("\n");
        }

        return new GlobalNotificationOptions(enabled, excludeDiedPlayer, coloredMessage);
    }

    public void showNotification(DeathChestPlugin plugin, DeathChestModel model, Player diedPlayer, PlaceholderService controller) {
        List<CommandSender> receivers = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (excludeDiedPlayer)
            receivers.removeIf(diedPlayer::equals);
        receivers.add(Bukkit.getConsoleSender());

        for (String message : message()) {
            Component component = MiniMessage.miniMessage().deserialize(controller.replace(model, message));
            receivers.forEach(receiver -> plugin.getAudience(receiver).sendMessage(component));
        }
    }

}
