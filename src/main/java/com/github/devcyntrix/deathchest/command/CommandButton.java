package com.github.devcyntrix.deathchest.command;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;

/**
 * A clickable text in the chat which runs or suggests a command.
 */
public final class CommandButton {

    private CommandButton() {
    }

    public static @NotNull Component create(@NotNull String text, @NotNull Function<String, ClickEvent> clickEvent, @NotNull String command) {
        return Component.text(" [" + text + "]", NamedTextColor.GOLD)
                .clickEvent(clickEvent.apply(command))
                .hoverEvent(HoverEvent.showText(Component.text(command)));
    }
}
