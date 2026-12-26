package com.github.devcyntrix.deathchest;

import com.github.devcyntrix.deathchest.api.event.DeathChestDestroyEvent;
import com.github.devcyntrix.deathchest.config.DeathChestConfig;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

@DisplayName("Chest loot tests")
public class ChestLootTest {

    private ServerMock server;
    private DeathChestPlugin plugin;
    private WorldMock world;
    private PlayerMock player;
    private DeathChestModel chest;

    private final DestroyRecorder recorder = new DestroyRecorder();

    public static class DestroyRecorder implements Listener {
        private final List<DeathChestModel> chests = new ArrayList<>();

        @EventHandler
        public void onDestroy(DeathChestDestroyEvent event) {
            chests.add(event.getDeathChest());
        }
    }

    @BeforeEach
    public void setUp() throws IOException {
        this.server = MockBukkit.getOrCreateMock();
        this.world = server.addSimpleWorld("world");

        DeathChestConfig config;
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("default-config.yml")) {
            Assertions.assertNotNull(stream, "Missing config");
            config = DeathChestConfig.load(YamlConfiguration.loadConfiguration(new InputStreamReader(stream)));
        }

        DeathChestPlugin.setTest(true);
        this.plugin = MockBukkit.load(DeathChestPlugin.class, config);
        this.server.getPluginManager().registerEvents(recorder, plugin);
        this.player = server.addPlayer();

        Location location = new Location(world, 50, 10, 50);
        location.getBlock().setType(Material.WATER);
        this.chest = plugin.createDeathChest(location, player, new ItemStack(Material.DIAMOND, 3), new ItemStack(Material.EMERALD, 2));
        this.server.getScheduler().performOneTick();
        Assertions.assertEquals(Material.CHEST, location.getBlock().getType());
    }

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    private void open(PlayerMock player) {
        Block block = chest.getLocation().getBlock();
        server.getPluginManager().callEvent(new PlayerInteractEvent(player, Action.RIGHT_CLICK_BLOCK, null, block, BlockFace.UP));
        Assertions.assertSame(chest.getInventory(), player.getOpenInventory().getTopInventory());
    }

    private void close(PlayerMock player) {
        player.closeInventory();
        server.getScheduler().performOneTick();
    }

    @Test
    @DisplayName("Partially looted chest stays")
    public void partiallyLooted() {
        open(player);
        chest.getInventory().remove(Material.DIAMOND);
        close(player);

        Assertions.assertSame(chest, plugin.getDeathChestService().getChest(chest.getLocation()));
        Assertions.assertEquals(Material.CHEST, chest.getLocation().getBlock().getType());
        Assertions.assertTrue(chest.getInventory().contains(Material.EMERALD, 2));
        Assertions.assertTrue(recorder.chests.isEmpty());
    }

    @Test
    @DisplayName("Empty chest disappears and restores the previous block")
    public void completelyLooted() {
        open(player);
        chest.getInventory().clear();
        close(player);

        Assertions.assertEquals(0, plugin.getChests().count());
        Assertions.assertEquals(Material.WATER, chest.getLocation().getBlock().getType());
        Assertions.assertEquals(List.of(chest), recorder.chests);
        Assertions.assertTrue(world.getEntitiesByClass(Item.class).isEmpty());
    }

    @Test
    @DisplayName("Chest is destroyed only once with multiple viewers")
    public void multipleViewers() {
        PlayerMock other = server.addPlayer();
        open(player);
        open(other);
        chest.getInventory().clear();
        close(player);
        close(other);

        Assertions.assertNotSame(chest.getInventory(), other.getOpenInventory().getTopInventory());
        Assertions.assertEquals(List.of(chest), recorder.chests);
    }

    @Test
    @DisplayName("Breaking an opened chest does not duplicate the items")
    public void breakOpenedChest() {
        PlayerMock other = server.addPlayer();
        open(other);
        player.simulateBlockBreak(chest.getLocation().getBlock());
        server.getScheduler().performOneTick();

        Assertions.assertNotSame(chest.getInventory(), other.getOpenInventory().getTopInventory());
        Assertions.assertTrue(chest.getInventory().isEmpty());
        Assertions.assertEquals(5, world.getEntitiesByClass(Item.class).stream().mapToInt(item -> item.getItemStack().getAmount()).sum());
        Assertions.assertEquals(List.of(chest), recorder.chests);
    }

    @Test
    @DisplayName("Last chest falls back to the previous one")
    public void lastChest() {
        DeathChestModel newer = plugin.createDeathChest(new Location(world, 60, 10, 60), chest.getCreatedAt() + 1000, -1, player, false, new ItemStack(Material.DIRT));
        plugin.getLastDeathChestService().getLastDeathChests().put(player, newer);

        plugin.getDeathChestService().destroyChest(newer);
        Assertions.assertSame(chest, plugin.getLastChest(player));

        plugin.getDeathChestService().destroyChest(chest);
        Assertions.assertNull(plugin.getLastChest(player));
    }
}
