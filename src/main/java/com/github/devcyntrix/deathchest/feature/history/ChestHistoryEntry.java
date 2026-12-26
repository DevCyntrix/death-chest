package com.github.devcyntrix.deathchest.feature.history;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The last known state of a death chest.
 *
 * @param id          the number of the chest which is unique for the player. Zero if it isn't in the history yet.
 * @param createdAt   the creation time which identifies the chest in the world
 * @param items       the items which are still in the chest or which were left when the chest was destroyed
 * @param updatedAt   the time of the last known state
 * @param destroyedAt the time when the chest was looted, destroyed or expired. Zero if it never happened.
 * @param restoredAt  the time when the chest was restored by an admin. Zero if it never happened.
 */
public record ChestHistoryEntry(
        int id,
        @NotNull UUID owner,
        @NotNull String world, int x, int y, int z,
        long createdAt, long expireAt,
        boolean protectedChest,
        @NotNull List<ItemStack> items,
        long updatedAt,
        long destroyedAt,
        long restoredAt) {

    @NotNull ChestHistoryEntry withRestoredAt(long restoredAt) {
        return new ChestHistoryEntry(id, owner, world, x, y, z, createdAt, expireAt, protectedChest, items, restoredAt, destroyedAt, restoredAt);
    }

    @NotNull String serialize() {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set("owner", owner.toString());
        // Don't use the location object because it cannot be read if the world isn't loaded
        configuration.set("world", world);
        configuration.set("x", x);
        configuration.set("y", y);
        configuration.set("z", z);
        configuration.set("created-at", createdAt);
        configuration.set("expire-at", expireAt);
        configuration.set("protected", protectedChest);
        configuration.set("items", items);
        configuration.set("updated-at", updatedAt);
        configuration.set("destroyed-at", destroyedAt);
        configuration.set("restored-at", restoredAt);
        return configuration.saveToString();
    }

    static @NotNull ChestHistoryEntry deserialize(int id, @NotNull YamlConfiguration configuration) {
        List<ItemStack> items = configuration.getList("items", List.of()).stream()
                .filter(ItemStack.class::isInstance)
                .map(ItemStack.class::cast)
                .toList();
        return new ChestHistoryEntry(
                id,
                UUID.fromString(Objects.requireNonNull(configuration.getString("owner"), "owner")),
                Objects.requireNonNull(configuration.getString("world"), "world"),
                configuration.getInt("x"), configuration.getInt("y"), configuration.getInt("z"),
                configuration.getLong("created-at"), configuration.getLong("expire-at"),
                configuration.getBoolean("protected"),
                items,
                configuration.getLong("updated-at"), configuration.getLong("destroyed-at"), configuration.getLong("restored-at")
        );
    }
}
