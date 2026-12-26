package com.github.devcyntrix.deathchest.feature.history;

import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.config.DeathChestConfig;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;

@DisplayName("Chest history tests")
public class ChestHistoryTest {

    private ServerMock server;
    private DeathChestPlugin plugin;
    private WorldMock world;
    private PlayerMock player;
    private Location location;

    @BeforeEach
    public void setUp() throws IOException {
        load(new YamlConfiguration());
    }

    private void load(YamlConfiguration overrides) throws IOException {
        this.server = MockBukkit.getOrCreateMock();
        this.server.setSpawnRadius(0);
        this.world = server.addSimpleWorld("world");

        DeathChestConfig config;
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("default-config.yml")) {
            Assertions.assertNotNull(stream, "Missing config");
            YamlConfiguration configuration = YamlConfiguration.loadConfiguration(new InputStreamReader(stream));
            overrides.getValues(true).forEach(configuration::set);
            config = DeathChestConfig.load(configuration);
        }

        DeathChestPlugin.setTest(true);
        this.plugin = MockBukkit.load(DeathChestPlugin.class, config);
        this.player = server.addPlayer("Steve");
        this.location = new Location(world, 10, 5, 10);
        Assertions.assertTrue(this.location.getBlock().isEmpty());
    }

    private void reload(String key, Object value) throws IOException {
        MockBukkit.unmock();
        YamlConfiguration overrides = new YamlConfiguration();
        overrides.set(key, value);
        load(overrides);
    }

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    private static ItemStack createSword() {
        ItemStack sword = new ItemStack(Material.DIAMOND_SWORD);
        ItemMeta meta = sword.getItemMeta();
        meta.setDisplayName("Excalibur");
        meta.setLore(List.of("Epic"));
        meta.addEnchant(Enchantment.UNBREAKING, 3, true);
        sword.setItemMeta(meta);
        return sword;
    }

    private DeathChestModel die(ItemStack... items) {
        player.teleport(location);
        player.getInventory().clear();
        player.getInventory().addItem(items);
        player.setHealth(0);
        server.getScheduler().performOneTick();
        player.respawn();
        return plugin.getLastChest(player);
    }

    /**
     * After a crash the chest is neither in the storage nor destroyed regularly.
     */
    private void loseChests() {
        plugin.getDeathChestService().unloadChests(world, false);
        Assertions.assertEquals(0, plugin.getChests().count());
    }

    private ChestHistoryService history() {
        return plugin.getChestHistoryService();
    }

    private ChestHistoryEntry latestEntry() {
        return history().getEntries(player.getUniqueId()).get(0);
    }

    @Test
    @DisplayName("Chests are written to the disk immediately")
    public void chestIsSavedImmediately() {
        DeathChestModel model = die(createSword(), new ItemStack(Material.DIAMOND, 5));
        history().getIds(player.getUniqueId()); // Waits for the writing thread

        // Reads the files without closing the plugin like after a crash
        try (ChestHistoryStore store = new ChestHistoryStore(new File(plugin.getDataFolder(), "history"), 10, plugin.getLogger())) {
            Assertions.assertEquals(List.of(model.getCreatedAt()), store.getIds(player.getUniqueId()));
            ChestHistoryEntry entry = store.getEntry(player.getUniqueId(), model.getCreatedAt());
            Assertions.assertNotNull(entry);
            Assertions.assertEquals(List.of(createSword(), new ItemStack(Material.DIAMOND, 5)), entry.items());
            Assertions.assertEquals(model.getExpireAt(), entry.expireAt());
            Assertions.assertEquals(model.getLocation(), new Location(world, entry.x(), entry.y(), entry.z()));
        }
    }

    @Test
    @DisplayName("Lost chest can be restored once")
    public void lostChestIsRestored() {
        DeathChestModel lost = die(createSword(), new ItemStack(Material.DIAMOND, 5));
        loseChests();
        Assertions.assertEquals(ChestHistoryService.State.LOST, history().getState(latestEntry()));

        ChestHistoryEntry entry = latestEntry();
        DeathChestModel restored = history().restore(entry);
        server.getScheduler().performOneTick();

        Assertions.assertEquals(lost.getLocation(), restored.getLocation());
        Assertions.assertEquals(Material.CHEST, restored.getLocation().getBlock().getType());
        Assertions.assertTrue(restored.getInventory().contains(createSword()));
        Assertions.assertTrue(restored.getInventory().contains(Material.DIAMOND, 5));
        Assertions.assertEquals(player.getUniqueId(), restored.getOwner().getUniqueId());
        Assertions.assertEquals(lost.getExpireAt() - lost.getCreatedAt(), restored.getExpireAt() - restored.getCreatedAt());
        Assertions.assertSame(restored, plugin.getLastChest(player));

        ChestHistoryEntry updated = history().getEntry(player.getUniqueId(), entry.id());
        Assertions.assertEquals(ChestHistoryService.State.RESTORED, history().getState(updated));
        Assertions.assertThrows(IllegalStateException.class, () -> history().restore(updated));
        Assertions.assertEquals(1, plugin.getChests().count());
        Assertions.assertEquals(ChestHistoryService.State.ACTIVE, history().getState(latestEntry()), "The restored chest has its own entry");
    }

    @Test
    @DisplayName("Existing chest cannot be restored")
    public void existingChestIsNotDuplicated() {
        die(new ItemStack(Material.DIAMOND));
        Assertions.assertEquals(ChestHistoryService.State.ACTIVE, history().getState(latestEntry()));
        Assertions.assertThrows(IllegalStateException.class, () -> history().restore(latestEntry()));
        Assertions.assertEquals(1, plugin.getChests().count());
    }

    @Test
    @DisplayName("Destroyed chest is marked and can be restored")
    public void destroyedChest() {
        DeathChestModel model = die(new ItemStack(Material.DIAMOND, 5));
        model.getInventory().clear();
        plugin.getDeathChestService().destroyChest(model);

        Assertions.assertEquals(ChestHistoryService.State.REMOVED, history().getState(latestEntry()));
        Assertions.assertTrue(history().restore(latestEntry()).getInventory().contains(Material.DIAMOND, 5));
    }

    @Test
    @DisplayName("Restored chest does not replace blocks or chests")
    public void restoreAtOccupiedLocation() {
        DeathChestModel lost = die(new ItemStack(Material.DIAMOND));
        loseChests();
        Location block = lost.getLocation();
        block.getBlock().setType(Material.STONE);

        DeathChestModel restored = history().restore(latestEntry());
        Assertions.assertNotEquals(block, restored.getLocation());
        Assertions.assertTrue(restored.getLocation().distance(block) <= 2);
        Assertions.assertEquals(Material.STONE, block.getBlock().getType());
    }

    @Test
    @DisplayName("Chest of an unloaded world cannot be restored")
    public void unloadedWorld() {
        ChestHistoryEntry entry = new ChestHistoryEntry(player.getUniqueId(), "missing", 0, 0, 0, 1000, -1, false, List.of(new ItemStack(Material.DIAMOND)), 0, 0);
        Assertions.assertEquals(ChestHistoryService.State.WORLD_NOT_LOADED, history().getState(entry));
        Assertions.assertThrows(IllegalStateException.class, () -> history().restore(entry));
    }

    @Test
    @DisplayName("Oldest chests are deleted")
    public void limit() {
        ChestHistoryEntry template = new ChestHistoryEntry(player.getUniqueId(), "world", 0, 0, 0, 0, -1, false, List.of(new ItemStack(Material.DIAMOND)), 0, 0);
        try (ChestHistoryStore store = new ChestHistoryStore(new File(plugin.getDataFolder(), "limit"), 3, plugin.getLogger())) {
            for (long id = 1; id <= 12; id++) {
                store.save(new ChestHistoryEntry(template.owner(), "world", 0, 0, 0, id, -1, false, template.items(), 0, 0));
            }
            Assertions.assertEquals(List.of(12L, 11L, 10L), store.getIds(player.getUniqueId()));
        }
    }

    @Test
    @DisplayName("History can be disabled")
    public void disabled() throws IOException {
        reload("chest-history.enabled", false);
        Assertions.assertNull(history());
        die(new ItemStack(Material.DIAMOND));
        Assertions.assertFalse(new File(plugin.getDataFolder(), "history").exists());
    }

    @Test
    @DisplayName("Admins can restore a chest of an offline player with the commands")
    public void commands() {
        die(new ItemStack(Material.DIAMOND, 5));
        loseChests();
        long id = latestEntry().id();
        PlayerMock admin = server.addPlayer("Admin");
        player.disconnect();

        server.dispatchCommand(admin, "deathchest restore Steve " + id);
        Assertions.assertEquals(0, plugin.getChests().count(), "Command is available without permission");

        admin.setOp(true);
        server.dispatchCommand(admin, "deathchest history Steve");
        StringBuilder messages = new StringBuilder();
        for (String message = admin.nextMessage(); message != null; message = admin.nextMessage()) {
            messages.append(message).append('\n');
        }
        Assertions.assertTrue(messages.toString().contains(String.valueOf(id)), messages.toString());
        Assertions.assertTrue(messages.toString().contains("lost"), messages.toString());

        server.dispatchCommand(admin, "deathchest restore Steve " + id);
        server.dispatchCommand(admin, "deathchest restore Steve " + id);
        List<DeathChestModel> chests = plugin.getChests().toList();
        Assertions.assertEquals(1, chests.size());
        Assertions.assertTrue(chests.get(0).getInventory().contains(Material.DIAMOND, 5));
    }
}
