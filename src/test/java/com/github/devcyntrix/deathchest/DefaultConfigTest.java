package com.github.devcyntrix.deathchest;

import com.github.devcyntrix.deathchest.config.DeathChestConfig;
import com.github.devcyntrix.deathchest.config.InventoryOptions;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@DisplayName("Default configuration tests")
public class DefaultConfigTest {

    @BeforeEach
    public void setUp() {
        MockBukkit.getOrCreateMock();
    }

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    @DisplayName("Shipped config.yml is valid and up to date")
    public void shippedConfig() throws IOException, InvalidConfigurationException {
        YamlConfiguration configuration = new YamlConfiguration();
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("config.yml")) {
            Assertions.assertNotNull(stream, "Missing config");
            configuration.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
        DeathChestConfig config = DeathChestConfig.load(configuration);

        // Otherwise, the configuration of the user would be replaced after every start
        Assertions.assertEquals(DeathChestConfig.CONFIG_VERSION, config.configVersion());
        Assertions.assertFalse(config.debug());
        Assertions.assertEquals(Duration.ofSeconds(600), config.chestOptions().expiration());
        Assertions.assertEquals(InventoryOptions.InventorySize.FLEXIBLE, config.inventoryOptions().size());
    }

    @Test
    @DisplayName("Flexible inventory is large enough")
    public void flexibleInventorySize() {
        for (int items = 1; items <= 54; items++) {
            int size = InventoryOptions.InventorySize.FLEXIBLE.getSize(items);
            Assertions.assertTrue(size >= items && size - items < 9 && size % 9 == 0, items + " items -> " + size);
        }
    }
}
