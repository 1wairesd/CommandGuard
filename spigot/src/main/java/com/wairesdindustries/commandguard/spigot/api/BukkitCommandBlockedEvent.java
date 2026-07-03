package com.wairesdindustries.commandguard.spigot.api;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Fired when a player attempts to use a blocked command on the Spigot backend.
 *
 * <p>Third-party plugins can listen to this event to override the blocking behaviour.
 * If {@link #setCancelled(boolean) cancelled}, the command is <strong>allowed</strong>
 * to pass through.</p>
 */
public class BukkitCommandBlockedEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private boolean cancelled = false;
    private final Player player;
    private final String command;
    private final String fullCommand;

    /**
     * @param player      the player who issued the command
     * @param command     the matched rule string (from config), may be {@code null}
     * @param fullCommand the full command string the player typed (with leading slash)
     */
    public BukkitCommandBlockedEvent(@NotNull Player player, @Nullable String command, @NotNull String fullCommand) {
        this.player = player;
        this.command = command;
        this.fullCommand = fullCommand;
    }

    /** @return the player who issued the blocked command */
    @NotNull
    public Player getPlayer() { return player; }

    /**
     * @return the config entry that matched and caused the block, or {@code null}
     * if blocked by the whitelist fallback
     */
    @Nullable
    public String getCommand() { return command; }

    /** @return the full command string the player typed (with leading slash) */
    @NotNull
    public String getFullCommand() { return fullCommand; }

    @Override
    public boolean isCancelled() { return cancelled; }

    /** Setting cancelled to {@code true} allows the command through. */
    @Override
    public void setCancelled(boolean cancelled) { this.cancelled = cancelled; }

    @Override
    @NotNull
    public HandlerList getHandlers() { return HANDLERS; }

    public static HandlerList getHandlerList() { return HANDLERS; }
}
