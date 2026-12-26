package com.github.devcyntrix.deathchest;

import com.github.devcyntrix.deathchest.config.DeathChestConfig;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestService;
import com.github.devcyntrix.deathchest.feature.chest.store.YamlStore;
import com.github.devcyntrix.deathchest.feature.chest.views.BlockCreationChestListener;
import com.github.devcyntrix.deathchest.feature.expiration.ExpirationChestListener;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@DisplayName("Chest storage tests")
public class ChestStorageTest {

    @TempDir
    private File worldFolder;

    private ServerMock server;
    private DeathChestPlugin plugin;
    private WorldMock world;

    private YamlStore store;
    private DeathChestService service;

    @BeforeEach
    public void setUp() throws IOException {
        this.server = MockBukkit.getOrCreateMock();
        this.world = new WorldMock() {
            @Override
            public File getWorldFolder() {
                return worldFolder;
            }
        };
        this.world.setName("storage");
        this.server.addWorld(this.world);

        DeathChestConfig config;
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("expire-chest-config.yml")) {
            Assertions.assertNotNull(stream, "Missing config");
            config = DeathChestConfig.load(YamlConfiguration.loadConfiguration(new InputStreamReader(stream)));
        }

        DeathChestPlugin.setTest(true);
        this.plugin = MockBukkit.load(DeathChestPlugin.class, config);
    }

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    private void start() throws IOException {
        this.store = new YamlStore();
        this.store.init(plugin, store.getDefaultOptions());
        this.service = new DeathChestService(plugin, plugin.getLogger(), null, store);
        usePluginService(this.service);
        this.service.registerAdapter(new BlockCreationChestListener(plugin));
        this.service.registerAdapter(new ExpirationChestListener(plugin));
        this.service.loadChests();
        this.server.getScheduler().performOneTick();
    }

    /**
     * The plugin uses the memory store in tests. The tasks of the chests have to use the service with the yaml store instead.
     */
    private void usePluginService(DeathChestService service) {
        try {
            Field field = DeathChestPlugin.class.getDeclaredField("deathChestService");
            field.setAccessible(true);
            field.set(plugin, service);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private void stop() throws IOException {
        this.service.close();
        this.store.close();
    }

    private void restart() throws IOException {
        stop();
        start();
    }

    private void createChest(int x) {
        service.createChest(new Location(world, x, 10, 0), System.currentTimeMillis() + 3_600_000, null, new ItemStack(Material.DIAMOND, 5));
        server.getScheduler().performOneTick();
    }

    private void loot(DeathChestModel model) {
        model.getInventory().clear();
        service.destroyChest(model);
    }

    private File getFile() {
        return new File(worldFolder, "death-chests.yml");
    }

    private int countSavedChests() {
        return YamlConfiguration.loadConfiguration(getFile()).getList("chests", List.of()).size();
    }

    private static int countItems(DeathChestModel model) {
        return Arrays.stream(model.getInventory().getContents()).filter(item -> item != null).mapToInt(ItemStack::getAmount).sum();
    }

    private Map<String, Object> entry(int x, long createdAt, ItemStack... items) {
        return Map.of("location", new Location(world, x, 10, 0), "createdAt", createdAt, "expireAt", -1L, "protected", false, "items", List.of(items));
    }

    private void writeFile(List<Map<String, Object>> chests) throws IOException {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set("chests", chests);
        configuration.save(getFile());
    }

    @Test
    @DisplayName("Restarts don't duplicate chests")
    public void restartsDoNotDuplicateChests() throws IOException {
        start();
        createChest(0);
        for (int i = 0; i < 3; i++) {
            restart();
            Assertions.assertEquals(1, store.getChests().size());
        }
        stop();
        Assertions.assertEquals(1, countSavedChests());
    }

    @Test
    @DisplayName("Looted chests don't come back after a restart")
    public void lootedChestsAreRemoved() throws IOException {
        start();
        createChest(0);
        createChest(1);
        restart();

        loot(service.getChest(new Location(world, 0, 10, 0)));
        Assertions.assertEquals(1, store.getChests().size());

        restart();
        Assertions.assertNull(service.getChest(new Location(world, 0, 10, 0)));
        Assertions.assertEquals(5, countItems(service.getChest(new Location(world, 1, 10, 0))));
    }

    @Test
    @DisplayName("Files of 3.0.0 and 3.0.1 are cleaned up")
    public void corruptedFilesAreCleanedUp() throws IOException {
        List<Map<String, Object>> chests = new ArrayList<>();
        // Partially looted
        chests.add(entry(0, 1000, new ItemStack(Material.DIAMOND, 5)));
        chests.add(entry(0, 1000, new ItemStack(Material.DIAMOND, 2)));
        // Completely looted
        chests.add(entry(1, 1000));
        chests.add(entry(1, 1000, new ItemStack(Material.DIAMOND, 5)));
        // Replaced by a newer chest
        chests.add(entry(2, 2000, new ItemStack(Material.EMERALD, 4)));
        chests.add(entry(2, 1000, new ItemStack(Material.DIAMOND, 1)));
        writeFile(chests);

        start();
        Assertions.assertEquals(2, service.getChests().size());
        Assertions.assertEquals(2, countItems(service.getChest(new Location(world, 0, 10, 0))));
        Assertions.assertNull(service.getChest(new Location(world, 1, 10, 0)));
        Assertions.assertTrue(service.getChest(new Location(world, 2, 10, 0)).getInventory().contains(Material.EMERALD));
        stop();
        Assertions.assertEquals(2, countSavedChests());
    }

    @Test
    @DisplayName("Unreadable files are not overwritten")
    public void unreadableFilesAreNotOverwritten() throws IOException {
        String content = "chests: [unclosed";
        Files.writeString(getFile().toPath(), content);

        YamlStore store = new YamlStore();
        Assertions.assertThrows(IOException.class, () -> store.init(plugin, store.getDefaultOptions()));
        store.close();
        Assertions.assertEquals(content, Files.readString(getFile().toPath()));
    }

    @Test
    @DisplayName("Chests of worlds which are loaded later are kept")
    public void lateLoadedWorldKeepsChests() throws IOException {
        start();
        createChest(0);
        stop();

        server.removeWorld(world);
        start();
        Assertions.assertTrue(service.getChests().isEmpty());

        server.addWorld(world);
        service.loadChests(world);
        Assertions.assertEquals(1, service.getChests(world).size());
        stop();
        Assertions.assertEquals(1, countSavedChests());
    }

    @Test
    @DisplayName("Chests of unloaded worlds are saved")
    public void unloadedWorldKeepsChests() throws IOException {
        start();
        createChest(0);
        service.unloadChests(world, true);
        server.removeWorld(world);
        Assertions.assertEquals(1, countSavedChests());

        server.addWorld(world);
        service.loadChests(world);
        Assertions.assertEquals(1, service.getChests(world).size());

        service.unloadChests(world, true);
        server.removeWorld(world);
        stop();
        Assertions.assertEquals(1, countSavedChests());
    }

    @Test
    @DisplayName("All properties of a chest are restored")
    public void propertiesAreRestored() throws IOException {
        ItemStack sword = new ItemStack(Material.DIAMOND_SWORD);
        ItemMeta meta = sword.getItemMeta();
        meta.setDisplayName("Excalibur");
        meta.setLore(List.of("Epic"));
        meta.addEnchant(Enchantment.UNBREAKING, 3, true);
        sword.setItemMeta(meta);

        PlayerMock owner = server.addPlayer();
        Location location = new Location(world, 0, 10, 0);
        long createdAt = System.currentTimeMillis();
        long expireAt = createdAt + 3_600_000;

        start();
        service.createChest(location, createdAt, expireAt, owner, true, sword, new ItemStack(Material.DIAMOND, 64));
        server.getScheduler().performOneTick();
        restart();

        DeathChestModel model = service.getChest(location);
        Assertions.assertNotNull(model);
        Assertions.assertEquals(createdAt, model.getCreatedAt());
        Assertions.assertEquals(expireAt, model.getExpireAt());
        Assertions.assertTrue(model.isProtected());
        Assertions.assertNotNull(model.getOwner());
        Assertions.assertEquals(owner.getUniqueId(), model.getOwner().getUniqueId());
        Assertions.assertTrue(model.getInventory().contains(sword));
        Assertions.assertTrue(model.getInventory().contains(Material.DIAMOND, 64));
        Assertions.assertEquals(65, countItems(model));
    }

    @Test
    @DisplayName("Chests which expired while the server was offline are removed")
    public void offlineExpiredChestsAreRemoved() throws IOException {
        Map<String, Object> expired = new HashMap<>(entry(0, 1000, new ItemStack(Material.DIAMOND, 5)));
        expired.put("expireAt", 2000L);
        writeFile(List.of(expired, entry(1, 1000, new ItemStack(Material.EMERALD, 5))));

        start();
        server.getScheduler().performTicks(5);
        Assertions.assertNull(service.getChest(new Location(world, 0, 10, 0)));
        Assertions.assertNotNull(service.getChest(new Location(world, 1, 10, 0)));
        Assertions.assertTrue(new Location(world, 0, 10, 0).getBlock().isEmpty());
        stop();
        Assertions.assertEquals(1, countSavedChests());
    }

    @Test
    @DisplayName("Blocks are restored while the server is offline")
    public void blocksAreRestoredOnShutdown() throws IOException {
        Location location = new Location(world, 0, 10, 0);
        location.getBlock().setType(Material.WATER);

        start();
        createChest(0);
        Assertions.assertEquals(Material.CHEST, location.getBlock().getType());
        stop();
        Assertions.assertEquals(Material.WATER, location.getBlock().getType());
        start();
        Assertions.assertEquals(Material.CHEST, location.getBlock().getType());
        loot(service.getChest(location));
        Assertions.assertEquals(Material.WATER, location.getBlock().getType());
    }

    @Test
    @DisplayName("Chests stay if the unloading of the world is cancelled")
    public void cancelledWorldUnload() {
        DeathChestModel model = plugin.createDeathChest(new Location(world, 0, 10, 0), new ItemStack(Material.DIAMOND));
        WorldUnloadEvent event = new WorldUnloadEvent(world);
        event.setCancelled(true);
        server.getPluginManager().callEvent(event);
        Assertions.assertEquals(List.of(model), plugin.getChests(world).toList());

        server.getPluginManager().callEvent(new WorldUnloadEvent(world));
        Assertions.assertEquals(0, plugin.getChests(world).count());
    }

    private DeathChestModel createOwnedChest() {
        DeathChestModel model = service.createChest(new Location(world, 0, 10, 0), System.currentTimeMillis(), -1, server.addPlayer(), false, new ItemStack(Material.DIAMOND, 5), new ItemStack(Material.EMERALD, 2));
        plugin.getChestHistoryService().add(model);
        server.getScheduler().performOneTick();
        return model;
    }

    private void waitForNextMillisecond() {
        long time = System.currentTimeMillis();
        while (System.currentTimeMillis() == time) {
            Thread.onSpinWait();
        }
    }

    @Test
    @DisplayName("Looted chests don't come back after a server crash")
    public void lootedChestAfterCrash() throws IOException {
        start();
        createOwnedChest();
        restart();
        waitForNextMillisecond();
        loot(service.getChests().iterator().next());

        start(); // The server crashed without saving the chests
        Assertions.assertTrue(service.getChests().isEmpty());
    }

    @Test
    @DisplayName("Taken items don't come back after a server crash")
    public void partiallyLootedChestAfterCrash() throws IOException {
        start();
        createOwnedChest();
        restart();
        waitForNextMillisecond();
        DeathChestModel model = service.getChests().iterator().next();
        model.getInventory().remove(Material.DIAMOND);
        plugin.getChestHistoryService().update(model);

        start(); // The server crashed without saving the chests
        DeathChestModel loaded = service.getChests().iterator().next();
        Assertions.assertFalse(loaded.getInventory().contains(Material.DIAMOND));
        Assertions.assertTrue(loaded.getInventory().contains(Material.EMERALD, 2));
    }

    @Test
    @DisplayName("Storage has priority over an older history")
    public void storageIsNewerThanHistory() throws IOException {
        start();
        createOwnedChest().getInventory().addItem(new ItemStack(Material.GOLD_INGOT, 3)); // For example by another plugin
        waitForNextMillisecond();
        restart();
        Assertions.assertTrue(service.getChests().iterator().next().getInventory().contains(Material.GOLD_INGOT, 3));
    }
}
