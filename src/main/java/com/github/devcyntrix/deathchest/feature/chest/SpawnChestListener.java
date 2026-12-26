package com.github.devcyntrix.deathchest.feature.chest;

import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.api.event.DeathChestSpawnEvent;
import com.github.devcyntrix.deathchest.api.event.PreDeathChestSpawnEvent;
import com.github.devcyntrix.deathchest.config.ChangeDeathMessageOptions;
import com.github.devcyntrix.deathchest.config.DeathChestConfig;
import com.github.devcyntrix.deathchest.config.NoExpirationPermission;
import com.github.devcyntrix.deathchest.config.ThiefProtectionOptions;
import com.github.devcyntrix.deathchest.feature.lastsafelocation.LastSafeLocationService;
import me.clip.placeholderapi.PlaceholderAPI;
import org.apache.commons.text.StringSubstitutor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.NumberConversions;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * This class is only for handling if a player dies. Here is the spawning of a death chest written and some checks if a
 * chest should spawn. Additionally, here is the death message, custom info and broadcast message implemented.
 */
public class SpawnChestListener implements Listener {

    private static final int SEARCH_RADIUS = 3;

    private final DeathChestPlugin plugin;

    public SpawnChestListener(DeathChestPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Necessary for detecting multi dying at once.
     */
    private final Set<Player> set = Collections.newSetFromMap(new WeakHashMap<>());

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        set.remove(event.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        set.remove(event.getPlayer());
    }

    /**
     * Creates the death chest if the player dies.
     * It only spawns a chest if the player has the permission to build in the region.
     * It puts the drops into the chest and clears the drops.
     *
     * @param event the event from the bukkit api
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {

        plugin.debug(0, "Spawning death chest...");

        Player player = event.getEntity();
        plugin.debug(1, "Checking multiple deaths at once...");
        if (set.contains(player)) {
            event.getDrops().clear();
            return;
        }
        set.add(player);

        World world = player.getWorld();
        DeathChestConfig config = plugin.getDeathChestConfig();

        plugin.debug(1, "Checking keep inventory...");
        if (event.getKeepInventory())
            return;

        plugin.debug(1, "Removing air and blacklisted items...");
        List<ItemStack> drops = event.getDrops();
        boolean removed = drops
                .removeIf(itemStack -> itemStack == null || itemStack.getType().isAir() || itemStack.getAmount() <= 0 || !plugin.getBlacklist().isValidItem(itemStack)); // Prevent spawning an empty chest
        if (removed) {
            plugin.debug(2, "Inventory has been updated.");
        }

        if (drops.isEmpty()) {
            plugin.debug(1, "Clearing drops because the inventory was empty after removing blacklisted items");
            return;
        }

        ItemStack[] items = event.getDrops().toArray(ItemStack[]::new);

        plugin.debug(1, "Checking world filter...");
        if (!config.worldFilterConfig().test(player.getWorld()))
            return;

        plugin.debug(1, "Getting expiration time...");
        Duration expiration = config.chestOptions().expiration();
        if (expiration == null)
            expiration = Duration.ofSeconds(-1);

        plugin.debug(1, "Checking no expiration permission...");
        NoExpirationPermission permission = config.chestOptions().noExpirationPermission();
        boolean expires = !permission.enabled() || !player.hasPermission(permission.permission());
        long createdAt = System.currentTimeMillis();
        long expireAt = !expiration.isNegative() && !expiration.isZero() && expires ? createdAt + expiration.toMillis() : -1;
        if (expireAt <= 0) {
            plugin.debug(1, "The chest will never expire");
        } else {
            plugin.debug(1, "The chest will expire at " + new Date(expireAt));
        }

        LastSafeLocationService controller = plugin.getLastSafeLocationService();
        controller.updatePosition(player);
        Location lastSafePos = controller.getPosition(player);

        if (lastSafePos == null) {
            lastSafePos = player.getLocation().getBlock().getLocation().clone();
        } else if (Objects.equals(player.getLocation().getWorld(), lastSafePos.getWorld())
                && horizontalDistanceSquared(player.getLocation(), lastSafePos) >= 20 * 20) {
            // Spawn the chest near to the player death location if the safe position distance is higher than 20 Blocks
            lastSafePos = player.getLocation().getBlock().getLocation().clone();
            int it = 0;
            while (lastSafePos.getBlock().isEmpty() && lastSafePos.getBlockY() >= world.getMinHeight() && it <= 20) {
                lastSafePos = lastSafePos.subtract(0, 1, 0);
                it++;
            }
            if (!lastSafePos.getBlock().isEmpty())
                lastSafePos.add(0, 1, 0); // Spawn the chest on top of the highest block
        }

        // Clip the chest spawn to the world heights
        lastSafePos.setY(Math.min(Math.max(lastSafePos.getBlockY(), world.getMinHeight()), world.getMaxHeight() - 1)); // -1 because the max height is exclusive

        if (plugin.getDeathChestService().getChest(lastSafePos) != null) {
            plugin.debug(1, "Searching for another position because there is already a death chest...");
            lastSafePos = findFreePosition(lastSafePos);
            if (lastSafePos == null) {
                plugin.debug(1, "No free position found. The items will be dropped.");
                return;
            }
        }

        plugin.debug(1, "Checking protection service...");
        boolean build = plugin.getProtectionService().canBuild(player, lastSafePos, Material.CHEST);
        if (!build)
            return;

        ChangeDeathMessageOptions changeDeathMessageOptions = config.changeDeathMessageOptions();
        if (changeDeathMessageOptions.enabled()) {
            plugin.debug(1, "Changing death message...");
            if (changeDeathMessageOptions.message() != null && lastSafePos.getWorld() != null) {
                StringSubstitutor substitution = new StringSubstitutor(Map.of("x", lastSafePos.getBlockX(), "y", lastSafePos.getBlockY(), "z", lastSafePos.getBlockZ(), "world", lastSafePos.getWorld().getName(), "player_name", player.getName(), "player_display_name", player.getDisplayName()));

                event.setDeathMessage(Arrays.stream(changeDeathMessageOptions.message()).map(substitution::replace).map(s -> {
                    if (DeathChestPlugin.isPlaceholderAPIEnabled()) {
                        return PlaceholderAPI.setPlaceholders(player, s);
                    }
                    return s;
                }).collect(Collectors.joining("\n")));
            } else {
                event.setDeathMessage(null); // Disable death message
            }
        }


        try {
            ThiefProtectionOptions thiefProtectionOptions = config.chestOptions().thiefProtectionOptions();
            boolean protectedChest = thiefProtectionOptions.enabled() && player.hasPermission(thiefProtectionOptions.permission()) && config.worldChestProtectionFilter().test(lastSafePos.getWorld());
            plugin.debug(1, "Protected chest: %s".formatted(protectedChest));

            PreDeathChestSpawnEvent preSpawn = new PreDeathChestSpawnEvent(player, lastSafePos, protectedChest, createdAt, expireAt, items);
            Bukkit.getPluginManager().callEvent(preSpawn);

            if (preSpawn.isCancelled())
                return;

            lastSafePos = preSpawn.getLocation();
            protectedChest = preSpawn.isProtectedChest();
            createdAt = preSpawn.getCreatedAt();
            expireAt = preSpawn.getExpireAt();
            items = preSpawn.getItems();

            DeathChestModel deathChest = plugin.createDeathChest(lastSafePos, createdAt, expireAt, player, protectedChest, items);

            DeathChestSpawnEvent deathChestSpawnEvent = new DeathChestSpawnEvent(player, deathChest);
            Bukkit.getPluginManager().callEvent(deathChestSpawnEvent);

            // Clears the drops
            plugin.debug(1, "Clearing drops...");
            event.getDrops().clear();
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    /**
     * Searches for the nearest position around the origin where a chest can be placed. Positions on top of a block are preferred.
     *
     * @param origin the block location which is already in use
     * @return the nearest free position or null if there is none
     */
    private @Nullable Location findFreePosition(Location origin) {
        List<Location> positions = new ArrayList<>();
        for (int x = -SEARCH_RADIUS; x <= SEARCH_RADIUS; x++) {
            for (int y = -SEARCH_RADIUS; y <= SEARCH_RADIUS; y++) {
                for (int z = -SEARCH_RADIUS; z <= SEARCH_RADIUS; z++) {
                    Location position = origin.clone().add(x, y, z);
                    if (plugin.canPlaceChestAt(position))
                        positions.add(position);
                }
            }
        }
        return positions.stream()
                .min(Comparator.<Location, Boolean>comparing(position -> !position.clone().subtract(0, 1, 0).getBlock().getType().isSolid())
                        .thenComparingDouble(position -> position.distanceSquared(origin)))
                .orElse(null);
    }

    private double horizontalDistanceSquared(Location location, Location location1) {
        return NumberConversions.square(location.getX() - location1.getX()) + NumberConversions.square(location.getZ() - location1.getZ());
    }

}
