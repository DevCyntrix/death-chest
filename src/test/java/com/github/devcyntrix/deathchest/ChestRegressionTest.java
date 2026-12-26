package com.github.devcyntrix.deathchest;

import com.github.devcyntrix.deathchest.api.protection.ProtectionService;
import com.github.devcyntrix.deathchest.config.DeathChestConfig;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import com.github.devcyntrix.deathchest.feature.protection.service.CombinedProtectionService;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;

@DisplayName("Regression tests")
public class ChestRegressionTest {

    private ServerMock server;
    private DeathChestPlugin plugin;
    private World world;

    @BeforeEach
    public void setUp() throws IOException {
        this.server = MockBukkit.getOrCreateMock();
        this.world = server.addSimpleWorld("world");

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

    @Test
    @DisplayName("Dying twice at the same location keeps both chests")
    public void dyingTwiceKeepsBothChests() {
        Location location = new Location(world, 200, 4, 200); // Outside the spawn protection
        PlayerMock player = server.addPlayer();

        for (Material material : List.of(Material.DIAMOND, Material.EMERALD)) {
            player.teleport(location);
            player.getInventory().clear();
            player.getInventory().addItem(new ItemStack(material, 3));
            player.setHealth(0);
            server.getScheduler().performOneTick();
            player.respawn();
        }

        List<DeathChestModel> chests = plugin.getChests().toList();
        Assertions.assertEquals(2, chests.size());
        Assertions.assertTrue(chests.stream().anyMatch(chest -> chest.getInventory().contains(Material.DIAMOND, 3)));
        Assertions.assertTrue(chests.stream().anyMatch(chest -> chest.getInventory().contains(Material.EMERALD, 3)));
        chests.forEach(chest -> {
            Assertions.assertEquals(Material.CHEST, chest.getLocation().getBlock().getType());
            Assertions.assertTrue(chest.getLocation().distance(location) <= 2);
        });
    }

    @Test
    @DisplayName("A chest cannot replace another chest")
    public void chestCannotBeReplaced() {
        Location location = new Location(world, 200, 10, 200);
        DeathChestModel model = plugin.createDeathChest(location, new ItemStack(Material.DIAMOND));
        Assertions.assertThrows(IllegalStateException.class, () -> plugin.createDeathChest(location.clone(), new ItemStack(Material.EMERALD)));
        Assertions.assertSame(model, plugin.getDeathChestService().getChest(location));
    }

    @Test
    @DisplayName("deleteinworld deletes only the chests of the given world")
    public void deleteInWorld() {
        World other = server.addSimpleWorld("other");
        for (int i = 0; i < 4; i++) {
            plugin.createDeathChest(new Location(world, i, 10, 0), new ItemStack(Material.DIRT));
            plugin.createDeathChest(new Location(other, i, 10, 0), new ItemStack(Material.DIRT));
        }
        PlayerMock admin = server.addPlayer();
        admin.setOp(true);

        server.dispatchCommand(admin, "deathchest deleteinworld " + other.getName());

        Assertions.assertEquals(0, plugin.getChests(other).count());
        Assertions.assertEquals(4, plugin.getChests(world).count());
    }

    @Test
    @DisplayName("Every protection service has to allow the chest")
    public void combinedProtection() {
        ProtectionService allow = (player, location, material) -> true;
        ProtectionService deny = (player, location, material) -> false;
        Assertions.assertTrue(canBuild());
        Assertions.assertTrue(canBuild(allow, allow));
        Assertions.assertFalse(canBuild(allow, deny));
        Assertions.assertFalse(canBuild(deny, deny));
    }

    private boolean canBuild(ProtectionService... services) {
        PlayerMock player = server.addPlayer();
        return new CombinedProtectionService(services).canBuild(player, player.getLocation(), Material.CHEST);
    }

    @Test
    @DisplayName("Blacklist compares all properties")
    public void blacklistComparesAllProperties() {
        ItemStack plain = new ItemStack(Material.DIAMOND_SWORD);
        ItemStack junk = createSword("Junk", null);
        ItemStack epicJunk = createSword("Junk", "Epic");
        ItemStack excalibur = createSword("Excalibur", "Epic");

        Assertions.assertTrue(plugin.getBlacklist().compareItem(plain, excalibur));
        Assertions.assertTrue(plugin.getBlacklist().compareItem(junk, junk));
        Assertions.assertTrue(plugin.getBlacklist().compareItem(junk, epicJunk));
        Assertions.assertFalse(plugin.getBlacklist().compareItem(junk, excalibur));
        Assertions.assertFalse(plugin.getBlacklist().compareItem(epicJunk, junk));
        Assertions.assertFalse(plugin.getBlacklist().compareItem(junk, plain));
    }

    private static ItemStack createSword(String name, String lore) {
        ItemStack stack = new ItemStack(Material.DIAMOND_SWORD);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(name);
        if (lore != null)
            meta.setLore(List.of(lore));
        stack.setItemMeta(meta);
        return stack;
    }
}
