package com.github.devcyntrix.deathchest;

import com.github.devcyntrix.deathchest.api.event.DeathChestSpawnEvent;
import com.github.devcyntrix.deathchest.api.event.PreDeathChestSpawnEvent;
import com.github.devcyntrix.deathchest.config.DeathChestConfig;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.block.BlockMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The items of a died player must be either in the chest or in the drops, but never in both or none of them.
 */
@DisplayName("Player death tests")
public class PlayerDeathTest {

    private ServerMock server;
    private DeathChestPlugin plugin;
    private WorldMock world;
    private PlayerMock player;

    private final EventRecorder recorder = new EventRecorder();

    public static class EventRecorder implements Listener {
        private final List<ItemStack> drops = new ArrayList<>();
        private final List<DeathChestModel> spawnedChests = new ArrayList<>();
        private Consumer<PreDeathChestSpawnEvent> preSpawn = event -> {
        };
        private boolean keepInventory;

        @EventHandler(priority = EventPriority.LOWEST)
        public void onDeathFirst(PlayerDeathEvent event) {
            event.setKeepInventory(keepInventory); // MockBukkit doesn't apply the game rule to the event
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onDeath(PlayerDeathEvent event) {
            drops.addAll(event.getDrops());
        }

        @EventHandler
        public void onPreSpawn(PreDeathChestSpawnEvent event) {
            preSpawn.accept(event);
        }

        @EventHandler
        public void onSpawn(DeathChestSpawnEvent event) {
            spawnedChests.add(event.getDeathChest());
        }
    }

    @BeforeEach
    public void setUp() throws IOException {
        this.server = MockBukkit.getOrCreateMock();
        this.server.setSpawnRadius(0);
        this.world = new WorldMock() {
            @Override
            public BlockMock getBlockAt(int x, int y, int z) {
                if (y < getMinHeight()) // MockBukkit throws an exception instead of returning void air
                    return new BlockMock(Material.VOID_AIR, new Location(this, x, y, z));
                return super.getBlockAt(x, y, z);
            }
        };
        this.world.setName("world");
        this.server.addWorld(this.world);

        DeathChestConfig config;
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("default-config.yml")) {
            Assertions.assertNotNull(stream, "Missing config");
            config = DeathChestConfig.load(YamlConfiguration.loadConfiguration(new InputStreamReader(stream)));
        }

        DeathChestPlugin.setTest(true);
        this.plugin = MockBukkit.load(DeathChestPlugin.class, config);
        this.server.getPluginManager().registerEvents(recorder, plugin);

        this.player = server.addPlayer();
        this.player.teleport(world.getSpawnLocation().add(10, 0, 10));
        this.player.getInventory().addItem(new ItemStack(Material.DIAMOND, 3));
    }

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    private void kill() {
        player.setHealth(0);
        server.getScheduler().performOneTick();
    }

    private void assertOnlyInDrops() {
        Assertions.assertEquals(0, plugin.getChests().count());
        Assertions.assertEquals(List.of(new ItemStack(Material.DIAMOND, 3)), recorder.drops);
    }

    private DeathChestModel assertOnlyInChest() {
        List<DeathChestModel> chests = plugin.getChests().toList();
        Assertions.assertEquals(1, chests.size());
        Assertions.assertTrue(chests.get(0).getInventory().contains(Material.DIAMOND, 3));
        Assertions.assertTrue(recorder.drops.isEmpty(), "Items are duplicated");
        return chests.get(0);
    }

    @Test
    @DisplayName("Items are moved from the drops into the chest")
    public void itemsAreMovedIntoChest() {
        kill();
        DeathChestModel chest = assertOnlyInChest();
        Assertions.assertEquals(List.of(chest), recorder.spawnedChests);
        Assertions.assertEquals(player.getUniqueId(), chest.getOwner().getUniqueId());
        Assertions.assertSame(chest, plugin.getLastChest(player));
    }

    @Test
    @DisplayName("Chest is placed if the player disconnects immediately")
    public void disconnectAfterDeath() {
        player.setHealth(0);
        player.disconnect();
        server.getScheduler().performOneTick();

        DeathChestModel chest = assertOnlyInChest();
        Assertions.assertEquals(Material.CHEST, chest.getLocation().getBlock().getType());
    }

    @Test
    @DisplayName("No chest if the player keeps the inventory")
    public void keepInventory() {
        recorder.keepInventory = true;
        kill();
        Assertions.assertEquals(0, plugin.getChests().count());
    }

    @Test
    @DisplayName("Items are dropped if another plugin cancels the chest")
    public void cancelledChest() {
        recorder.preSpawn = event -> event.setCancelled(true);
        kill();
        assertOnlyInDrops();
    }

    @Test
    @DisplayName("Items are dropped in the spawn protection")
    public void spawnProtection() {
        server.setSpawnRadius(16);
        kill();
        assertOnlyInDrops();
    }

    @Test
    @DisplayName("Another plugin can move the chest")
    public void movedChest() {
        Location location = new Location(world, 50, 20, 50);
        recorder.preSpawn = event -> event.setLocation(location);
        kill();
        Assertions.assertEquals(location, assertOnlyInChest().getLocation());
        Assertions.assertEquals(Material.CHEST, location.getBlock().getType());
    }

    @Test
    @DisplayName("Items are dropped if another plugin moves the chest onto a death chest")
    public void movedOntoAnotherChest() {
        Location location = new Location(world, 50, 20, 50);
        DeathChestModel existing = plugin.createDeathChest(location, new ItemStack(Material.EMERALD));
        recorder.preSpawn = event -> event.setLocation(location.clone());
        kill();
        Assertions.assertEquals(List.of(existing), plugin.getChests().toList());
        Assertions.assertTrue(existing.getInventory().contains(Material.EMERALD));
        Assertions.assertEquals(List.of(new ItemStack(Material.DIAMOND, 3)), recorder.drops);
    }

    @ParameterizedTest(name = "The death chest does not replace {0}")
    @EnumSource(value = Material.class, names = {"SAND", "NETHER_PORTAL"})
    public void occupiedPosition(Material material) {
        Location location = player.getLocation().getBlock().getLocation();
        location.getBlock().setType(material);
        kill();

        DeathChestModel chest = assertOnlyInChest();
        Assertions.assertEquals(material, location.getBlock().getType());
        Assertions.assertEquals(Material.CHEST, chest.getLocation().getBlock().getType());
        Assertions.assertTrue(chest.getLocation().distance(location) <= 2);
    }

    @Test
    @DisplayName("Items are dropped if there is no free position")
    public void noFreePosition() {
        Location location = player.getLocation().getBlock().getLocation();
        kill();
        DeathChestModel first = assertOnlyInChest();
        Assertions.assertEquals(location, first.getLocation());

        for (int x = -3; x <= 3; x++) {
            for (int y = -3; y <= 3; y++) {
                for (int z = -3; z <= 3; z++) {
                    Location position = location.clone().add(x, y, z);
                    if (!position.equals(location))
                        position.getBlock().setType(Material.STONE);
                }
            }
        }

        player.respawn();
        player.teleport(location);
        player.getInventory().clear();
        player.getInventory().addItem(new ItemStack(Material.EMERALD, 2));
        kill();

        Assertions.assertEquals(List.of(first), plugin.getChests().toList());
        Assertions.assertEquals(List.of(new ItemStack(Material.EMERALD, 2)), recorder.drops);
    }

    @Test
    @DisplayName("Chest is placed inside the world if the player falls into the void")
    public void voidDeath() {
        player.teleport(new Location(world, 10, world.getMinHeight() - 40, 10));
        kill();
        DeathChestModel chest = assertOnlyInChest();
        Assertions.assertEquals(Material.BEDROCK, world.getBlockAt(10, world.getMinHeight(), 10).getType());
        Assertions.assertTrue(chest.getLocation().getBlockY() >= world.getMinHeight());
        Assertions.assertEquals(Material.CHEST, chest.getLocation().getBlock().getType());
    }

    @Test
    @DisplayName("A full inventory fits into the chest")
    public void fullInventory() {
        player.getInventory().clear();
        ItemStack[] contents = new ItemStack[player.getInventory().getSize()];
        for (int i = 0; i < contents.length; i++) {
            contents[i] = new ItemStack(Material.DIRT, i + 1);
        }
        player.getInventory().setContents(contents);
        kill();

        List<DeathChestModel> chests = plugin.getChests().toList();
        Assertions.assertEquals(1, chests.size());
        Assertions.assertTrue(recorder.drops.isEmpty());
        for (ItemStack content : contents) {
            Assertions.assertTrue(chests.get(0).getInventory().contains(content), "Missing " + content);
        }
    }

    @Test
    @DisplayName("Blacklisted items are not in the chest")
    public void blacklistedItems() {
        plugin.getBlacklistService().addItem(new ItemStack(Material.DIRT));
        player.getInventory().addItem(new ItemStack(Material.DIRT, 5));
        kill();
        Assertions.assertFalse(assertOnlyInChest().getInventory().contains(Material.DIRT));
    }
}
