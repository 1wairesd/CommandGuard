package com.wairesdindustries.commandguard.common.platform;

import com.wairesdindustries.commandguard.api.platform.Platform;

import java.nio.file.Path;

/**
 * Abstract base for all platform backends.
 *
 * <p>Extends {@link Platform} with lifecycle hooks and access to the data directory
 * as a {@link Path}. Platform modules ({@code spigot}, {@code velocity}) extend this.</p>
 */
public abstract class BackendPlatform implements Platform {

    /**
     * Called after {@code CGCore} is constructed. Register listeners, commands,
     * messaging channels, etc. here.
     */
    public abstract void load();

    /**
     * Called on plugin disable. Clean up resources here.
     */
    public abstract void unload();

    /**
     * Returns the plugin data directory as a {@link Path}.
     *
     * @return data directory path
     */
    public Path getDataDirectoryPath() {
        return getDataFolder().toPath();
    }
}
