package com.github.devcyntrix.deathchest.feature.history;

import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.api.event.DeathChestSpawnEvent;
import com.github.devcyntrix.deathchest.config.DeathChestConfig;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.RegisteredListener;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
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
            overrides.getKeys(true).stream()
                    .filter(key -> !overrides.isConfigurationSection(key))
                    .forEach(key -> configuration.set(key, overrides.get(key)));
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
            Assertions.assertEquals(List.of(1), store.getIds(player.getUniqueId()));
            ChestHistoryEntry entry = store.getEntry(player.getUniqueId(), 1);
            Assertions.assertNotNull(entry);
            Assertions.assertEquals(entry, store.getEntryByCreation(player.getUniqueId(), model.getCreatedAt()));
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

    private void take(DeathChestModel model, Material material) {
        player.openInventory(model.getInventory());
        model.getInventory().remove(material);
        player.closeInventory();
        server.getScheduler().performOneTick();
    }

    private void assertNotRestorable() {
        Assertions.assertEquals(ChestHistoryService.State.EMPTY, history().getState(latestEntry()));
        Assertions.assertThrows(IllegalStateException.class, () -> history().restore(latestEntry()));
        Assertions.assertEquals(0, plugin.getChests().count());
    }

    private void expire(DeathChestModel model) {
        server.getScheduler().performTicks((model.getExpireAt() - model.getCreatedAt()) / 1000 * 20 + 20);
        Assertions.assertEquals(0, plugin.getChests().count());
    }

    @Test
    @DisplayName("Looted chest cannot be restored")
    public void lootedChest() {
        take(die(new ItemStack(Material.DIAMOND, 5)), Material.DIAMOND);
        assertNotRestorable();
    }

    @Test
    @DisplayName("Broken chest cannot be restored")
    public void brokenChest() {
        player.simulateBlockBreak(die(new ItemStack(Material.DIAMOND, 5)).getLocation().getBlock());
        assertNotRestorable();
    }

    @Test
    @DisplayName("Only the remaining items of an expired chest are restored")
    public void expiredChest() {
        DeathChestModel model = die(new ItemStack(Material.DIAMOND, 5), new ItemStack(Material.EMERALD, 2));
        take(model, Material.DIAMOND);
        expire(model);

        Assertions.assertEquals(ChestHistoryService.State.REMOVED, history().getState(latestEntry()));
        DeathChestModel restored = history().restore(latestEntry());
        Assertions.assertTrue(restored.getInventory().contains(Material.EMERALD, 2));
        Assertions.assertFalse(restored.getInventory().contains(Material.DIAMOND));
    }

    @Test
    @DisplayName("Dropped items of an expired chest cannot be restored")
    public void expiredChestWithDrops() throws IOException {
        reload("chest.drop-items-after-expiration", true);
        expire(die(new ItemStack(Material.DIAMOND, 5)));
        assertNotRestorable();
    }

    @Test
    @DisplayName("Lost chest is restored without the items which were taken out")
    public void lostChestAfterPartialLoot() {
        take(die(new ItemStack(Material.DIAMOND, 5), new ItemStack(Material.EMERALD, 2)), Material.DIAMOND);
        loseChests();

        DeathChestModel restored = history().restore(latestEntry());
        Assertions.assertTrue(restored.getInventory().contains(Material.EMERALD, 2));
        Assertions.assertFalse(restored.getInventory().contains(Material.DIAMOND));
    }

    @Test
    @DisplayName("Players are saved after the death")
    public void playersAreSaved() {
        List<Player> saved = new ArrayList<>();
        server.getPluginManager().registerEvents(new ChestHistoryListener(plugin, history(), saved::add) {
            @Override
            @EventHandler
            public void onSpawn(DeathChestSpawnEvent event) {
                Assertions.assertTrue(saved.isEmpty());
                super.onSpawn(event);
                Assertions.assertTrue(saved.isEmpty(), "The player still has the items during the event");
            }
        }, plugin);

        die(new ItemStack(Material.DIAMOND, 5));
        Assertions.assertEquals(List.of(player), saved);
    }

    @Test
    @DisplayName("Players are saved only if the items of the chest changed")
    public void playersAreSavedAfterLooting() {
        DeathChestModel model = die(new ItemStack(Material.DIAMOND, 5), new ItemStack(Material.EMERALD, 2));
        HandlerList.getHandlerLists().forEach(handlers -> Arrays.stream(handlers.getRegisteredListeners())
                .map(RegisteredListener::getListener)
                .filter(ChestHistoryListener.class::isInstance)
                .forEach(handlers::unregister));
        List<Player> saved = new ArrayList<>();
        server.getPluginManager().registerEvents(new ChestHistoryListener(plugin, history(), saved::add), plugin);

        player.openInventory(model.getInventory());
        player.closeInventory();
        server.getScheduler().performOneTick();
        Assertions.assertTrue(saved.isEmpty());

        take(model, Material.DIAMOND);
        Assertions.assertEquals(List.of(player), saved);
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
        ChestHistoryEntry entry = new ChestHistoryEntry(0, player.getUniqueId(), "missing", 0, 0, 0, 1000, -1, false, List.of(new ItemStack(Material.DIAMOND)), 0, 0, 0);
        Assertions.assertEquals(ChestHistoryService.State.WORLD_NOT_LOADED, history().getState(entry));
        Assertions.assertThrows(IllegalStateException.class, () -> history().restore(entry));
    }

    @Test
    @DisplayName("Oldest chests are deleted")
    public void limit() {
        ChestHistoryEntry template = new ChestHistoryEntry(0, player.getUniqueId(), "world", 0, 0, 0, 0, -1, false, List.of(new ItemStack(Material.DIAMOND)), 0, 0, 0);
        try (ChestHistoryStore store = new ChestHistoryStore(new File(plugin.getDataFolder(), "limit"), 3, plugin.getLogger())) {
            for (long createdAt = 1; createdAt <= 12; createdAt++) {
                store.add(new ChestHistoryEntry(0, template.owner(), "world", 0, 0, 0, createdAt, -1, false, template.items(), 0, 0, 0));
            }
            Assertions.assertEquals(List.of(12, 11, 10), store.getIds(player.getUniqueId()));
        }
    }

    @Test
    @DisplayName("The id of a chest never changes")
    public void stableIds() {
        DeathChestModel first = die(new ItemStack(Material.DIAMOND));
        history().add(first); // The same chest doesn't get another id
        long firstCreatedAt = first.getCreatedAt();
        Assertions.assertEquals(1, latestEntry().id());

        for (int id = 2; id <= 4; id++) {
            history().add(plugin.createDeathChest(new Location(world, id * 5, 5, 0), firstCreatedAt + id, -1, player, new ItemStack(Material.EMERALD, id)));
        }
        Assertions.assertEquals(List.of(4, 3, 2, 1), history().getIds(player.getUniqueId()));
        Assertions.assertEquals(firstCreatedAt, history().getEntry(player.getUniqueId(), 1).createdAt());
        Assertions.assertEquals(List.of(new ItemStack(Material.EMERALD, 3)), history().getEntry(player.getUniqueId(), 3).items());

        // Another player has own ids
        PlayerMock other = server.addPlayer("Alex");
        history().add(plugin.createDeathChest(new Location(world, 30, 5, 0), firstCreatedAt, -1, other, new ItemStack(Material.DIAMOND)));
        Assertions.assertEquals(List.of(1), history().getIds(other.getUniqueId()));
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
        int id = latestEntry().id();
        Assertions.assertEquals(1, id);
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
        Assertions.assertTrue(messages.toString().contains("1: "), messages.toString());
        Assertions.assertTrue(messages.toString().contains("lost"), messages.toString());

        server.dispatchCommand(admin, "deathchest restore Steve " + id);
        server.dispatchCommand(admin, "deathchest restore Steve " + id);
        List<DeathChestModel> chests = plugin.getChests().toList();
        Assertions.assertEquals(1, chests.size());
        Assertions.assertTrue(chests.get(0).getInventory().contains(Material.DIAMOND, 5));
    }
}
