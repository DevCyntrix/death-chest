package com.github.devcyntrix.deathchest.util;

import com.github.devcyntrix.deathchest.feature.lastsafelocation.LastSafeLocationListener;
import com.github.devcyntrix.deathchest.util.adapter.DurationAdapter;
import com.github.devcyntrix.deathchest.util.adapter.LocationAdapter;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.player.PlayerMoveEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Duration;

@DisplayName("Utility tests")
public class UtilTest {

    private final Gson gson = new GsonBuilder()
            .registerTypeAdapter(Location.class, new LocationAdapter())
            .registerTypeAdapter(Duration.class, new DurationAdapter())
            .create();

    private ServerMock server;
    private World world;

    @BeforeEach
    public void setUp() {
        this.server = MockBukkit.getOrCreateMock();
        this.world = server.addSimpleWorld("world");
    }

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    @DisplayName("Durations are formatted and never negative")
    public void durationFormatter() {
        Assertions.assertEquals("10:00", new DurationFormatter("mm:ss").apply(600_000L));
        Assertions.assertEquals("00:59", new DurationFormatter("mm:ss").apply(59_999L));
        Assertions.assertEquals("00:00", new DurationFormatter("mm:ss").apply(-5000L));
        Assertions.assertEquals("1h 5m", new DurationFormatter("H'h' m'm'").apply(3_900_000L));
    }

    @Test
    @DisplayName("Locations are the same after reading them again")
    public void locationAdapter() {
        for (Location location : new Location[]{
                new Location(world, 1.5, -60, 3),
                new Location(world, 1, 2, 3, 90F, -45F),
                new Location(null, 1, 2, 3)}) {
            Assertions.assertEquals(location, gson.fromJson(gson.toJson(location), Location.class));
        }
    }

    @Test
    @DisplayName("Durations are saved as seconds")
    public void durationAdapter() {
        Assertions.assertEquals("90", gson.toJson(Duration.ofSeconds(90)));
        Assertions.assertEquals(Duration.ofSeconds(90), gson.fromJson("90", Duration.class));
        Assertions.assertNull(gson.fromJson("null", Duration.class));
    }

    @Test
    @DisplayName("Only movements to another block are recognized")
    public void hasBlockChanged() {
        PlayerMock player = server.addPlayer();
        Location from = new Location(world, 1.1, 5, 1.1);

        Assertions.assertFalse(LastSafeLocationListener.hasBlockChanged(new PlayerMoveEvent(player, from, new Location(world, 1.9, 5.5, 1.9, 90F, 0F))));
        Assertions.assertTrue(LastSafeLocationListener.hasBlockChanged(new PlayerMoveEvent(player, from, new Location(world, 1.1, 6, 1.1))));
        Assertions.assertTrue(LastSafeLocationListener.hasBlockChanged(new PlayerMoveEvent(player, from, new Location(world, 0.9, 5, 1.1))));
        Assertions.assertTrue(LastSafeLocationListener.hasBlockChanged(new PlayerMoveEvent(player, from, new Location(server.addSimpleWorld("other"), 1.1, 5, 1.1))));
    }
}
