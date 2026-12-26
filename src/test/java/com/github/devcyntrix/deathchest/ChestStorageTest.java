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
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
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
        this.service.registerAdapter(new BlockCreationChestListener(plugin));
        this.service.registerAdapter(new ExpirationChestListener(plugin));
        this.service.loadChests();
        this.server.getScheduler().performOneTick();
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
}
