package com.github.devcyntrix.deathchest.config;

import com.github.devcyntrix.deathchest.util.FilterType;
import org.bukkit.World;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import java.time.Duration;
import java.util.List;
import java.util.Set;

@DisplayName("Config option tests")
public class ConfigOptionsTest {

    private World world;
    private World nether;

    @BeforeEach
    public void setUp() {
        ServerMock server = MockBukkit.getOrCreateMock();
        this.world = server.addSimpleWorld("world");
        this.nether = server.addSimpleWorld("world_nether");
    }

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    private static YamlConfiguration yaml(String text) throws InvalidConfigurationException {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString(text);
        return configuration;
    }

    @Test
    @DisplayName("The config can be loaded without any section")
    public void emptyConfig() {
        DeathChestConfig config = DeathChestConfig.load(new YamlConfiguration());

        Assertions.assertEquals("mm:ss", config.durationFormat());
        Assertions.assertNull(config.chestOptions().expiration());
        Assertions.assertFalse(config.chestOptions().thiefProtectionOptions().enabled());
        Assertions.assertFalse(config.hologramOptions().enabled());
        Assertions.assertFalse(config.changeDeathMessageOptions().enabled());
        Assertions.assertTrue(config.worldFilterConfig().test(world));
        Assertions.assertEquals("world", config.worldAlias().getAlias("world"));
    }

    @Test
    @DisplayName("The world filter supports blacklists and whitelists")
    public void worldFilter() throws InvalidConfigurationException {
        WorldFilterConfig blacklist = WorldFilterConfig.load(yaml("filter: blacklist\nworlds: [world_nether]"));
        Assertions.assertTrue(blacklist.test(world));
        Assertions.assertFalse(blacklist.test(nether));

        WorldFilterConfig whitelist = WorldFilterConfig.load(yaml("filter: WhiteList\nworlds: [world_nether]"));
        Assertions.assertFalse(whitelist.test(world));
        Assertions.assertTrue(whitelist.test(nether));
    }

    @Test
    @DisplayName("An unknown world filter allows all worlds")
    public void unknownWorldFilter() throws InvalidConfigurationException {
        WorldFilterConfig filter = WorldFilterConfig.load(yaml("filter: unknown\nworlds: [world]"));
        Assertions.assertEquals(new WorldFilterConfig(FilterType.BLACKLIST, Set.of()), filter);
        Assertions.assertTrue(filter.test(world));
    }

    @Test
    @DisplayName("The chest expires only with a positive number")
    public void expiration() throws InvalidConfigurationException {
        Assertions.assertEquals(Duration.ofMinutes(10), ChestOptions.load(yaml("expiration: 600")).expiration());
        Assertions.assertNull(ChestOptions.load(yaml("expiration: 0")).expiration());
        Assertions.assertNull(ChestOptions.load(yaml("expiration: -1")).expiration());
    }

    @Test
    @DisplayName("The thief protection never has a negative expiration")
    public void thiefProtection() throws InvalidConfigurationException {
        ThiefProtectionOptions options = ThiefProtectionOptions.load(yaml("enabled: true\nexpiration: -5\nmessage: '&cNo'"));
        Assertions.assertTrue(options.enabled());
        Assertions.assertEquals(Duration.ZERO, options.expiration());
        Assertions.assertEquals(ThiefProtectionOptions.DEFAULT_PERMISSION, options.permission());
        Assertions.assertArrayEquals(new String[]{"§cNo"}, options.message());
        Assertions.assertNull(options.sound());
    }

    @Test
    @DisplayName("Color codes of the hologram are translated")
    public void hologram() throws InvalidConfigurationException {
        HologramOptions options = HologramOptions.load(yaml("lines: ['&7R.I.P', 5]"));
        Assertions.assertTrue(options.enabled());
        Assertions.assertEquals(HologramOptions.DEFAULT_LINE_HEIGHT, options.lineHeight());
        Assertions.assertEquals(List.of("§7R.I.P", "5"), List.copyOf(options.lines()));
    }

    @Test
    @DisplayName("The history keeps at least one chest")
    public void history() throws InvalidConfigurationException {
        Assertions.assertEquals(1, ChestHistoryOptions.load(yaml("max-chests-per-player: -3")).maxChestsPerPlayer());
        Assertions.assertEquals(ChestHistoryOptions.DEFAULT_MAX_CHESTS_PER_PLAYER, ChestHistoryOptions.load(yaml("enabled: true")).maxChestsPerPlayer());
    }
}
