package com.github.devcyntrix.deathchest.feature.lastchest;

import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.api.event.DeathChestSpawnEvent;
import com.github.devcyntrix.deathchest.config.DeathChestConfig;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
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
import java.util.Objects;

@DisplayName("Last death chest tests")
public class LastDeathChestTest {

    private ServerMock server;
    private DeathChestPlugin plugin;
    private World world;
    private PlayerMock player;

    @BeforeEach
    public void setUp() throws IOException {
        this.server = MockBukkit.getOrCreateMock();
        this.world = server.addSimpleWorld("world");

        DeathChestConfig config;
        try (InputStreamReader reader = new InputStreamReader(Objects.requireNonNull(getClass().getClassLoader().getResourceAsStream("default-config.yml")))) {
            config = DeathChestConfig.load(YamlConfiguration.loadConfiguration(reader));
        }
        DeathChestPlugin.setTest(true);
        this.plugin = MockBukkit.load(DeathChestPlugin.class, config);
        this.player = server.addPlayer("Steve");
    }

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    private DeathChestModel spawn(PlayerMock owner, int x, long createdAt) {
        DeathChestModel model = plugin.createDeathChest(new Location(world, x, 10, 0), createdAt, -1, owner, new ItemStack(Material.DIAMOND));
        server.getPluginManager().callEvent(new DeathChestSpawnEvent(owner, model));
        return model;
    }

    @Test
    @DisplayName("The newest chest of the player is the last one")
    public void newestChest() {
        Assertions.assertNull(plugin.getLastChest(player));

        DeathChestModel newest = spawn(player, 1, 2000);
        spawn(player, 2, 1000);
        spawn(server.addPlayer("Alex"), 3, 3000);
        Assertions.assertSame(newest, plugin.getLastChest(player));
    }

    @Test
    @DisplayName("The previous chest is the last one if the newest was destroyed")
    public void destroyedChest() {
        DeathChestModel previous = spawn(player, 1, 1000);
        DeathChestModel newest = spawn(player, 2, 2000);

        plugin.getDeathChestService().destroyChest(newest);
        Assertions.assertSame(previous, plugin.getLastChest(player));

        plugin.getDeathChestService().destroyChest(previous);
        Assertions.assertNull(plugin.getLastChest(player));
    }

    @Test
    @DisplayName("The last chest is known after the player joined again")
    public void join() {
        plugin.createDeathChest(new Location(world, 1, 10, 0), 1000, -1, player, new ItemStack(Material.DIAMOND));
        DeathChestModel newest = plugin.createDeathChest(new Location(world, 2, 10, 0), 2000, -1, player, new ItemStack(Material.DIAMOND));
        Assertions.assertNull(plugin.getLastChest(player)); // Like after a restart of the server

        player.disconnect();
        player.reconnect();
        Assertions.assertSame(newest, plugin.getLastChest(player));
    }
}
