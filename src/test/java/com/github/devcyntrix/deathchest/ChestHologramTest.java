package com.github.devcyntrix.deathchest;

import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import com.github.devcyntrix.deathchest.config.DeathChestConfig;
import com.github.devcyntrix.deathchest.config.HologramOptions;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import com.github.devcyntrix.deathchest.feature.placeholder.PlaceholderService;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.*;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@DisplayName("Hologram tests")
public class ChestHologramTest {

    private ServerMock server;
    private DeathChestPlugin plugin;

    private DeathChestModel model;

    @BeforeEach
    public void setUp() {
        this.server = MockBukkit.getOrCreateMock();

        InputStream stream = getClass().getClassLoader().getResourceAsStream("default-config.yml");
        if (stream == null)
            throw new IllegalStateException("Missing config");
        DeathChestConfig config;
        try (InputStreamReader reader = new InputStreamReader(stream)) {
            config = DeathChestConfig.load(YamlConfiguration.loadConfiguration(reader));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        DeathChestPlugin.setTest(true);
        this.plugin = MockBukkit.load(DeathChestPlugin.class, config);

        PlayerMock player = server.addPlayer();
        List<ItemStack> content = new ArrayList<>(List.of(new ItemStack(Material.OAK_LOG)));
        this.model = plugin.createDeathChest(player.getLocation(), content.toArray(ItemStack[]::new));
        server.getScheduler().performOneTick();

        Assertions.assertFalse(model.getLocation().getBlock().isEmpty());
    }

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    @DisplayName("Hologram spawn")
    public void spawnHologram() {
        World world = model.getWorld();
        Assertions.assertNotNull(world);

        Collection<ArmorStand> armorStands = world.getEntitiesByClass(ArmorStand.class);
        HologramOptions hologramOptions = plugin.getDeathChestConfig().hologramOptions();
        boolean enabled = hologramOptions.enabled();

        Assertions.assertEquals(hologramOptions.enabled(), !armorStands.isEmpty());
        if (!enabled)
            return;
        Assertions.assertEquals(hologramOptions.lines().size(), armorStands.size());
    }

    @Test
    @DisplayName("Hologram remove")
    public void removeHologram() {
        World world = model.getWorld();
        Assertions.assertNotNull(world);

        plugin.getDeathChestService().destroyChest(model);

        Collection<ArmorStand> armorStands = world.getEntitiesByClass(ArmorStand.class);
        Assertions.assertTrue(armorStands.isEmpty());
    }

    private DeathChestModel createChest(PlayerMock owner, int x, long expireAt) {
        World world = owner.getWorld();
        return plugin.createDeathChest(new Location(world, x, 10, 100), expireAt, owner, new ItemStack(Material.OAK_LOG));
    }

    private List<ArmorStand> getHologram(DeathChestModel model) {
        return model.getWorld().getEntitiesByClass(ArmorStand.class).stream()
                .filter(stand -> stand.getLocation().getBlockX() == model.getLocation().getBlockX() && stand.getLocation().getBlockZ() == model.getLocation().getBlockZ())
                .toList();
    }

    private static final String OVERWRITTEN = "overwritten";

    private long countUpdatedLines(DeathChestModel model) {
        List<ArmorStand> hologram = getHologram(model);
        Assertions.assertEquals(plugin.getDeathChestConfig().hologramOptions().lines().size(), hologram.size());
        hologram.forEach(stand -> stand.setCustomName(OVERWRITTEN));
        server.getScheduler().performTicks(40);
        return hologram.stream().filter(stand -> !OVERWRITTEN.equals(stand.getCustomName())).count();
    }

    @Test
    @DisplayName("Only the duration is updated")
    public void onlyDurationIsUpdated() {
        PlayerMock owner = server.addPlayer("Steve");
        DeathChestModel chest = createChest(owner, 100, System.currentTimeMillis() + 600_000);
        Assertions.assertTrue(getHologram(chest).stream().anyMatch(stand -> "Steve".equals(stand.getCustomName())));
        Assertions.assertTrue(getHologram(chest).stream().anyMatch(stand -> stand.getCustomName().matches("(10:00|09:59)")));
        Assertions.assertEquals(1, countUpdatedLines(chest));

        chest.setExpireAt(System.currentTimeMillis() + 300_000);
        server.getScheduler().performTicks(20);
        Assertions.assertTrue(getHologram(chest).stream().anyMatch(stand -> stand.getCustomName().matches("(05:00|04:59)")));
    }

    @Test
    @DisplayName("Chests without expiration have no hologram updater")
    public void permanentChestIsNotUpdated() {
        DeathChestModel chest = createChest(server.addPlayer("Steve"), 100, -1);
        Assertions.assertTrue(getHologram(chest).stream().anyMatch(stand -> "00:00".equals(stand.getCustomName())));
        Assertions.assertEquals(0, countUpdatedLines(chest));
    }

    @Test
    @DisplayName("Prepared texts show the same as before")
    public void preparedText() {
        DeathChestModel chest = createChest(server.addPlayer("Steve"), 100, System.currentTimeMillis() + 600_000);
        PlaceholderService service = plugin.getPlaceHolderService();
        for (String text : List.of("plain", "${player_name} at ${x} ${y} ${z}", "$ ${world} ${unknown}", "${unknown:-default}")) {
            String prepared = service.prepare(chest, text);
            Assertions.assertFalse(service.isDynamic(prepared), text);
            Assertions.assertEquals(service.replace(chest, text), service.render(chest, prepared));
        }
        String prepared = service.prepare(chest, "${player_name}: $${duration}");
        Assertions.assertEquals("Steve: ${duration}", service.render(chest, prepared));

        prepared = service.prepare(chest, "${player_name}: ${duration}");
        Assertions.assertTrue(service.isDynamic(prepared));
        Assertions.assertTrue(service.render(chest, prepared).matches("Steve: (10:00|09:59)"));
    }

}
