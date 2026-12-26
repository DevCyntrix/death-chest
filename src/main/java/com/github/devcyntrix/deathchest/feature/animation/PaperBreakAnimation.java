package com.github.devcyntrix.deathchest.feature.animation;

import com.github.devcyntrix.deathchest.api.animation.BreakAnimationService;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Range;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.stream.Stream;

public class PaperBreakAnimation implements BreakAnimationService {

    static Method sendBlockDamageMethod;

    static {
        try {
            sendBlockDamageMethod = Player.class.getMethod("sendBlockDamage", Location.class, float.class, int.class);
        } catch (NoSuchMethodException ignored) {
        }
    }

    @Override
    public void spawnBlockBreakAnimation(int entityId, @NotNull Vector location, @Range(from = -1, to = 9) int state, @NotNull Stream<? extends Player> players) {
        if (sendBlockDamageMethod == null)
            return;

        // sendBlockDamage only accepts a progress between 0.0 and 1.0
        float progress = Math.max(0, Math.min(9, state)) / 9f;

        players.forEach(player -> {
            try {
                sendBlockDamageMethod.invoke(player, location.toLocation(player.getWorld()), progress, entityId);
            } catch (IllegalAccessException | InvocationTargetException e) {
                e.printStackTrace();
            }
        });
    }
}
