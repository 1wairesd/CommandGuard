package com.wairesdindustries.commandguard.api.platform;

import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.logging.Logger;

/**
 * Abstraction over the server platform (Spigot, Velocity, etc.).
 *
 * <p>All platform-specific operations in {@code common} must go through this interface.
 * Direct calls to {@code Bukkit.*} or Velocity server API are forbidden outside
 * the {@code spigot} and {@code velocity} modules.</p>
 */
public interface Platform {

    /**
     * Returns the platform identifier string (e.g. {@code "Bukkit"}, {@code "Velocity"}).
     *
     * @return platform identifier
     */
    @NotNull String getIdentifier();

    /**
     * Returns the plugin version string.
     *
     * @return version string
     */
    @NotNull String getVersion();

    /**
     * Returns the plugin data folder where config/lang files are stored.
     *
     * @return data folder
     */
    @NotNull File getDataFolder();

    /**
     * Returns the platform logger.
     *
     * @return logger
     */
    @NotNull Logger getLogger();

    /**
     * Dispatches a command as the console.
     *
     * @param command command to dispatch (without leading slash)
     */
    void dispatchConsoleCommand(@NotNull String command);
}
