package com.github.devcyntrix.deathchest.feature.history;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Saves every chest in its own file immediately after the creation, so they are still available after a server crash.
 * All file operations run in the same thread to keep their order without blocking the server.
 */
public class ChestHistoryStore implements Closeable {

    private static final String EXTENSION = ".yml";

    private final File folder;
    private final int maxChestsPerPlayer;
    private final Logger logger;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> new Thread(runnable, "DeathChest history"));

    public ChestHistoryStore(@NotNull File folder, int maxChestsPerPlayer, @NotNull Logger logger) {
        this.folder = folder;
        this.maxChestsPerPlayer = maxChestsPerPlayer;
        this.logger = logger;
    }

    /**
     * Adds a new chest and deletes the oldest ones if there are too many.
     */
    public void add(@NotNull ChestHistoryEntry entry) {
        String content = entry.serialize(); // The items must be read in the server thread
        write(() -> {
            Path path = getPath(entry.owner(), entry.id());
            Files.createDirectories(path.getParent());
            replaceFile(path, content);
            for (long id : readIds(entry.owner()).stream().skip(maxChestsPerPlayer).toList()) {
                Files.deleteIfExists(getPath(entry.owner(), id));
            }
            return null;
        });
    }

    /**
     * Updates the chest if it is still in the history.
     */
    public void update(@NotNull ChestHistoryEntry entry) {
        String content = entry.serialize(); // The items must be read in the server thread
        write(() -> {
            Path path = getPath(entry.owner(), entry.id());
            if (Files.isRegularFile(path))
                replaceFile(path, content);
            return null;
        });
    }

    /**
     * Replaces the file at once, so it is never incomplete if the server crashes.
     */
    private static void replaceFile(Path path, String content) throws IOException {
        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
        Files.writeString(temporary, content);
        Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * @return the ids of the saved chests. The newest chest is the first one.
     */
    public @NotNull List<Long> getIds(@NotNull UUID owner) {
        List<Long> ids = read(() -> readIds(owner));
        return ids != null ? ids : List.of();
    }

    public @Nullable ChestHistoryEntry getEntry(@NotNull UUID owner, long id) {
        return read(() -> {
            Path path = getPath(owner, id);
            if (!Files.isRegularFile(path))
                return null;
            YamlConfiguration configuration = new YamlConfiguration();
            try {
                configuration.load(path.toFile());
            } catch (InvalidConfigurationException e) {
                throw new IOException("Failed to parse the file \"%s\"".formatted(path), e);
            }
            return ChestHistoryEntry.deserialize(configuration);
        });
    }

    private List<Long> readIds(UUID owner) {
        String[] names = new File(folder, owner.toString()).list((dir, name) -> name.matches("\\d{1,18}\\" + EXTENSION));
        if (names == null)
            return List.of();
        return Arrays.stream(names)
                .map(name -> Long.parseLong(name.substring(0, name.length() - EXTENSION.length())))
                .sorted(Collections.reverseOrder())
                .toList();
    }

    private Path getPath(UUID owner, long id) {
        return folder.toPath().resolve(owner.toString()).resolve(id + EXTENSION);
    }

    private void write(Callable<Void> task) {
        executor.execute(() -> {
            try {
                task.call();
            } catch (Exception e) {
                logger.log(Level.SEVERE, "Failed to update the death chest history", e);
            }
        });
    }

    private <T> @Nullable T read(Callable<T> task) {
        try {
            return executor.submit(task).get();
        } catch (ExecutionException e) {
            logger.log(Level.SEVERE, "Failed to read the death chest history", e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return null;
    }

    @Override
    public void close() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS))
                logger.warning("The death chest history could not be saved completely");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
