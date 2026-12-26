package com.github.devcyntrix.deathchest.feature.animation;

import org.bukkit.Location;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

@DisplayName("Paper break animation tests")
public class PaperBreakAnimationTest {

    private ServerMock server;

    private static class RecordingPlayer extends PlayerMock {
        private final List<Float> progress = new ArrayList<>();

        private RecordingPlayer(ServerMock server, String name) {
            super(server, name);
        }

        @Override
        public void sendBlockDamage(@NotNull Location loc, float progress, int sourceId) {
            this.progress.add(progress);
        }
    }

    @BeforeEach
    public void setUp() {
        this.server = MockBukkit.getOrCreateMock();
        this.server.addSimpleWorld("world");
    }

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    @ParameterizedTest(name = "State {0} sends the progress {1}")
    @CsvSource({"-1, 0", "0, 0", "9, 1", "10, 1", "1000, 1", "-1000, 0"})
    public void progressIsValid(int state, float expected) {
        RecordingPlayer first = new RecordingPlayer(server, "first");
        RecordingPlayer second = new RecordingPlayer(server, "second");
        server.addPlayer(first);
        server.addPlayer(second);

        new PaperBreakAnimation().spawnBlockBreakAnimation(1, new Vector(0, 5, 0), state, Stream.of(first, second));

        Assertions.assertEquals(List.of(expected), first.progress);
        Assertions.assertEquals(List.of(expected), second.progress);
    }
}
