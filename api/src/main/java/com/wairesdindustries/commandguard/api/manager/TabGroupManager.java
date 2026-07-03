package com.wairesdindustries.commandguard.api.manager;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Manages tab-complete command groups with priority and inheritance support.
 */
public interface TabGroupManager {

    /**
     * Returns the allowed tab-complete commands for a player based on their permissions.
     * No server filtering — used on backend where server context is implicit.
     *
     * @param permissions list of permission nodes the player has
     * @return list of allowed command strings (with leading slash)
     */
    @NotNull List<String> getTabCommands(@NotNull List<String> permissions);

    /**
     * Returns the allowed tab-complete commands for a player based on their permissions
     * and the server they are currently on.
     *
     * <p>Groups with the same highest priority are merged.
     * Groups with a {@code servers} restriction only apply when the player is on that server.</p>
     *
     * @param permissions list of permission nodes the player has
     * @param serverName  current server name, or {@code null} to skip server filtering
     * @return list of allowed command strings (with leading slash)
     */
    @NotNull List<String> getTabCommands(@NotNull List<String> permissions, @Nullable String serverName);

    /**
     * Returns the name(s) of the tab group(s) that would be applied to a player.
     *
     * @param permissions list of permission nodes the player has
     * @param serverName  current server name, or {@code null} to skip server filtering
     * @return list of active group names (at least {@code ["default"]})
     */
    @NotNull List<String> getActiveGroupNames(@NotNull List<String> permissions, @Nullable String serverName);

    /**
     * Returns all permission nodes that correspond to configured tab groups.
     * Used by proxy platforms to check which groups a player has.
     *
     * @return list of permission strings like {@code "commandguard.tab.vip"}
     */
    @NotNull List<String> getAllGroupPermissions();

    /**
     * Reloads the tab group state from config.
     */
    void reload();
}
