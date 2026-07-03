package com.wairesdindustries.commandguard.velocity.api;

import com.velocitypowered.api.event.ResultedEvent;
import com.velocitypowered.api.proxy.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Fired when a player attempts to use a blocked proxy command on Velocity.
 *
 * <p>Uses Velocity's {@link ResultedEvent} pattern — set the result to
 * {@link GenericResult#denied()} to allow the command through.</p>
 */
public class VelocityCommandBlockedEvent implements ResultedEvent<ResultedEvent.GenericResult> {

    private GenericResult result = GenericResult.allowed();

    private final Player player;
    private final String command;
    private final String fullCommand;

    /**
     * @param player      the player who issued the command
     * @param command     the matched rule string, may be {@code null}
     * @param fullCommand the full command string typed by the player (with leading slash)
     */
    public VelocityCommandBlockedEvent(@NotNull Player player,
                                       @Nullable String command,
                                       @NotNull String fullCommand) {
        this.player = player;
        this.command = command;
        this.fullCommand = fullCommand;
    }

    /** @return the player who issued the blocked command */
    @NotNull
    public Player getPlayer() { return player; }

    /** @return the matched rule string, or {@code null} */
    @Nullable
    public String getCommand() { return command; }

    /** @return the full command the player typed */
    @NotNull
    public String getFullCommand() { return fullCommand; }

    @Override
    @NotNull
    public GenericResult getResult() { return result; }

    @Override
    public void setResult(@NotNull GenericResult result) { this.result = result; }
}
