package com.github.devcyntrix.deathchest;

import com.github.devcyntrix.deathchest.config.DeathChestConfig;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.InputStreamReader;
import java.util.Objects;

@DisplayName("Change death message tests")
public class ChangeDeathMessageTest {

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    public static class MessageListener implements Listener {
        private String message;

        @EventHandler(priority = EventPriority.MONITOR)
        public void onDeath(PlayerDeathEvent event) {
            this.message = event.getDeathMessage();
        }
    }

    private String getDeathMessage(String message, Object alias) throws Exception {
        ServerMock server = MockBukkit.getOrCreateMock();
        server.setSpawnRadius(0);
        server.addSimpleWorld("world");

        YamlConfiguration config;
        try (InputStreamReader reader = new InputStreamReader(Objects.requireNonNull(getClass().getClassLoader().getResourceAsStream("default-config.yml")))) {
            config = YamlConfiguration.loadConfiguration(reader);
        }
        config.set("change-death-message.enabled", true);
        config.set("change-death-message.message", message);
        config.set("world-alias.world", alias);

        DeathChestPlugin.setTest(true);
        DeathChestPlugin plugin = MockBukkit.load(DeathChestPlugin.class, DeathChestConfig.load(config));
        MessageListener listener = new MessageListener();
        server.getPluginManager().registerEvents(listener, plugin);

        PlayerMock player = server.addPlayer("Steve");
        player.setDisplayName("Admin Steve");
        player.getInventory().addItem(new ItemStack(Material.OAK_LOG));
        player.setHealth(0.0);
        Assertions.assertEquals(1, plugin.getChests().count());
        return listener.message;
    }

    @Test
    @DisplayName("Replaces all documented placeholders")
    public void replacesPlaceholders() throws Exception {
        Assertions.assertEquals("Steve, Admin Steve, world, Overworld",
                getDeathMessage("${player_name}, ${player_displayname}, ${world}, ${world_alias}", "Overworld"));
    }

    @Test
    @DisplayName("Still supports the previous display name placeholder")
    public void supportsPreviousPlaceholder() throws Exception {
        Assertions.assertEquals("Admin Steve", getDeathMessage("${player_display_name}", "Overworld"));
    }

    @Test
    @DisplayName("Supports a number as world alias")
    public void supportsNumberAsAlias() throws Exception {
        Assertions.assertEquals("1", getDeathMessage("${world_alias}", 1));
    }
}
