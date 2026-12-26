package com.github.devcyntrix.deathchest.util;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Searches for positions where a player neither falls, suffocates nor burns.
 */
public final class SafeLocationFinder {

    private static final int RADIUS = 2;

    private SafeLocationFinder() {
    }

    /**
     * @param block the location of a block, e.g. a chest
     * @return the nearest safe position which looks at the block or null if there is none. It is the location of the block
     * itself if the block doesn't exist anymore.
     */
    public static @Nullable Location findNextTo(@NotNull Location block) {
        List<Location> positions = new ArrayList<>();
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int y = -RADIUS; y <= RADIUS; y++) {
                for (int z = -RADIUS; z <= RADIUS; z++) {
                    Location position = block.clone().add(x, y, z);
                    if (isSafe(position))
                        positions.add(position);
                }
            }
        }
        return positions.stream()
                .min(Comparator.comparingDouble(position -> position.distanceSquared(block)))
                .map(position -> {
                    Location target = position.clone().add(0.5, 0, 0.5);
                    if (position.equals(block))
                        return target;
                    Location center = block.clone().add(0.5, 0.5, 0.5);
                    return target.setDirection(center.toVector().subtract(target.toVector().setY(target.getY() + 1.62))); // Height of the eyes
                })
                .orElse(null);
    }

    private static boolean isSafe(Location feet) {
        World world = feet.getWorld();
        if (world == null || feet.getBlockY() <= world.getMinHeight() || feet.getBlockY() + 1 >= world.getMaxHeight())
            return false;

        Material ground = feet.clone().subtract(0, 1, 0).getBlock().getType();
        return ground.isSolid() && ground != Material.MAGMA_BLOCK && ground != Material.CACTUS && !Tag.CAMPFIRES.isTagged(ground)
                && isFree(feet.getBlock())
                && isFree(feet.clone().add(0, 1, 0).getBlock());
    }

    private static boolean isFree(Block block) {
        Material type = block.getType();
        return !type.isSolid() && !block.isLiquid() && !Tag.FIRE.isTagged(type) && type != Material.POWDER_SNOW && type != Material.SWEET_BERRY_BUSH;
    }
}
