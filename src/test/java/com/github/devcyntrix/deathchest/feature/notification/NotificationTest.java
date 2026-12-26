package com.github.devcyntrix.deathchest.feature.notification;

import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.api.event.DeathChestSpawnEvent;
import com.github.devcyntrix.deathchest.config.DeathChestConfig;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@DisplayName("Notification tests")
public class NotificationTest {

    private ServerMock server;
    private YamlConfiguration config;

    @BeforeEach
    public void setUp() throws IOException {
        this.server = MockBukkit.getOrCreateMock();
        this.server.addSimpleWorld("world");
        try (InputStreamReader reader = new InputStreamReader(Objects.requireNonNull(getClass().getClassLoader().getResourceAsStream("default-config.yml")))) {
            this.config = YamlConfiguration.loadConfiguration(reader);
        }
        config.set("player-notification.enabled", false);
        config.set("global-notification.enabled", false);
    }

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    /**
     * Spawns a chest for Steve while Alex is also online
     *
     * @return the messages of Steve and the ones of Alex
     */
    private List<List<String>> spawnChest() {
        DeathChestPlugin.setTest(true);
        DeathChestPlugin plugin = MockBukkit.load(DeathChestPlugin.class, DeathChestConfig.load(config));
        PlayerMock steve = server.addPlayer("Steve");
        PlayerMock alex = server.addPlayer("Alex");
        readMessages(steve);
        readMessages(alex);

        DeathChestModel model = plugin.createDeathChest(new Location(server.getWorld("world"), 1, 10, 3), -1, steve, new ItemStack(Material.DIAMOND));
        server.getPluginManager().callEvent(new DeathChestSpawnEvent(steve, model));
        return List.of(readMessages(steve), readMessages(alex));
    }

    private static List<String> readMessages(PlayerMock player) {
        List<String> messages = new ArrayList<>();
        for (String message = player.nextMessage(); message != null; message = player.nextMessage()) {
            messages.add(message);
        }
        return messages;
    }

    @Test
    @DisplayName("The dead player gets every line of the message")
    public void playerNotification() {
        config.set("player-notification.enabled", true);
        config.set("player-notification.message", "&7Chest at &c${x} ${y} ${z}\n${player_name} in ${world}");

        Assertions.assertEquals(List.of(List.of("§7Chest at §c1 10 3", "Steve in world"), List.of()), spawnChest());
    }

    @Test
    @DisplayName("All players get the global message")
    public void globalNotification() {
        config.set("global-notification.enabled", true);
        config.set("global-notification.message", "${player_name} died");

        Assertions.assertEquals(List.of(List.of("Steve died"), List.of("Steve died")), spawnChest());
    }

    @Test
    @DisplayName("The dead player can be excluded from the global message")
    public void excludeDiedPlayer() {
        config.set("global-notification.enabled", true);
        config.set("global-notification.exclude-died-player", true);
        config.set("global-notification.message", "${player_name} died");

        Assertions.assertEquals(List.of(List.of(), List.of("Steve died")), spawnChest());
    }

    @Test
    @DisplayName("No messages if the notifications are disabled")
    public void disabled() {
        Assertions.assertEquals(List.of(List.of(), List.of()), spawnChest());
    }
}
