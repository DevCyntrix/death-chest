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
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Saves every chest in its own file immediately after the creation, so they are still available after a server crash.
 * All file operations run in the same thread to keep their order without blocking the server.
 */
public class ChestHistoryStore implements Closeable {

    // <id>-<creation time>.yml
    private static final Pattern FILE_NAME = Pattern.compile("([0-9]{1,9})-([0-9]{1,18})\\.yml");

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
     * Adds a new chest with the next free id and deletes the oldest ones if there are too many.
     */
    public void add(@NotNull ChestHistoryEntry entry) {
        String content = entry.serialize(); // The items must be read in the server thread
        write(() -> {
            List<ChestFile> files = readFiles(entry.owner());
            // The newest chest is never deleted, so the ids are never used again
            int nextId = files.isEmpty() ? 1 : files.get(0).id() + 1;
            ChestFile file = files.stream()
                    .filter(existing -> existing.createdAt() == entry.createdAt())
                    .findFirst()
                    .orElse(new ChestFile(nextId, entry.createdAt()));

            Path path = getPath(entry.owner(), file);
            Files.createDirectories(path.getParent());
            replaceFile(path, content);
            for (ChestFile oldFile : readFiles(entry.owner()).stream().skip(maxChestsPerPlayer).toList()) {
                Files.deleteIfExists(getPath(entry.owner(), oldFile));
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
            for (ChestFile file : readFiles(entry.owner())) {
                if (file.createdAt() == entry.createdAt())
                    replaceFile(getPath(entry.owner(), file), content);
            }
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
    public @NotNull List<Integer> getIds(@NotNull UUID owner) {
        List<Integer> ids = read(() -> readFiles(owner).stream().map(ChestFile::id).toList());
        return ids != null ? ids : List.of();
    }

    public @Nullable Integer getId(@NotNull UUID owner, long createdAt) {
        return read(() -> readFiles(owner).stream()
                .filter(file -> file.createdAt() == createdAt)
                .map(ChestFile::id)
                .findFirst()
                .orElse(null));
    }

    public @Nullable ChestHistoryEntry getEntry(@NotNull UUID owner, int id) {
        return readEntry(owner, file -> file.id() == id);
    }

    public @Nullable ChestHistoryEntry getEntryByCreation(@NotNull UUID owner, long createdAt) {
        return readEntry(owner, file -> file.createdAt() == createdAt);
    }

    private @Nullable ChestHistoryEntry readEntry(UUID owner, Predicate<ChestFile> filter) {
        return read(() -> {
            ChestFile file = readFiles(owner).stream().filter(filter).findFirst().orElse(null);
            if (file == null)
                return null;
            Path path = getPath(owner, file);
            YamlConfiguration configuration = new YamlConfiguration();
            try {
                configuration.load(path.toFile());
            } catch (InvalidConfigurationException e) {
                throw new IOException("Failed to parse the file \"%s\"".formatted(path), e);
            }
            return ChestHistoryEntry.deserialize(file.id(), configuration);
        });
    }

    /**
     * Reads only the file names. The newest chest is the first one.
     */
    private List<ChestFile> readFiles(UUID owner) {
        String[] names = new File(folder, owner.toString()).list();
        if (names == null)
            return List.of();
        return Arrays.stream(names)
                .map(FILE_NAME::matcher)
                .filter(Matcher::matches)
                .map(matcher -> new ChestFile(Integer.parseInt(matcher.group(1)), Long.parseLong(matcher.group(2))))
                .sorted(Comparator.comparingInt(ChestFile::id).reversed())
                .toList();
    }

    private Path getPath(UUID owner, ChestFile file) {
        return folder.toPath().resolve(owner.toString()).resolve("%d-%d.yml".formatted(file.id(), file.createdAt()));
    }

    private record ChestFile(int id, long createdAt) {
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
