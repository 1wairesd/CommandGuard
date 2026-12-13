package com.wairovel.commandguard.api.manager;

import com.wairovel.commandguard.api.data.UseCommandResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Manages command blocking and whitelist/blacklist logic.
 */
public interface CommandManager {

    /**
     * Checks whether a player is allowed to use the given command in a specific world.
     * Falls back to global rules if no world-specific override is configured.
     *
     * @param command   the full command string including leading slash (e.g. {@code "/version"})
     * @param worldName the world the player is currently in, or {@code null} to use global rules
     * @return a {@link UseCommandResult} describing the outcome
     */
    @NotNull UseCommandResult useCommand(@NotNull String command, @Nullable String worldName);

    /**
     * Checks whether a player is allowed to use the given command.
     * Uses global rules (no world context).
     *
     * @param command the full command string including leading slash (e.g. {@code "/version"})
     * @return a {@link UseCommandResult} describing the outcome
     */
    @NotNull UseCommandResult useCommand(@NotNull String command);

    /**
     * Returns the default actions to execute when a command is blocked
     * and no custom action group matches.
     *
     * @return list of action strings
     */
    @NotNull List<String> getBlockCommandDefaultActions();

    /**
     * Returns the custom action list for a specific blocked command, or {@code null}
     * if no custom group is configured for that command.
     *
     * @param command the matched blocked command string
     * @return list of action strings, or {@code null}
     */
    @Nullable List<String> getActionsForCommand(@NotNull String command);

    /**
     * Returns the blocked actions for a specific world, or {@code null} if no
     * world-specific actions are configured (caller should fall back to
     * {@link #getBlockCommandDefaultActions()}).
     *
     * @param worldName the world name
     * @return world-specific action list, or {@code null}
     */
    @Nullable List<String> getBlockCommandActionsForWorld(@Nullable String worldName);

    /**
     * Reloads the command manager state from the provided config.
     */
    void reload();
}