package com.wairesdindustries.commandguard.api;

import com.wairesdindustries.commandguard.api.manager.CommandManager;
import com.wairesdindustries.commandguard.api.manager.TabGroupManager;
import com.wairesdindustries.commandguard.api.platform.Platform;
import org.jetbrains.annotations.NotNull;

/**
 * The CommandGuard API interface.
 *
 * <p>Provides access to all subsystem managers. Use {@link CGAPIProvider#get()}
 * to obtain the current instance.</p>
 */
public interface CGAPI {

    /**
     * Returns the {@link CommandManager} responsible for command blocking logic.
     *
     * @return the command manager
     */
    @NotNull CommandManager getCommandManager();

    /**
     * Returns the {@link TabGroupManager} responsible for tab-complete group logic.
     *
     * @return the tab group manager
     */
    @NotNull TabGroupManager getTabGroupManager();

    /**
     * Returns the {@link Platform} this instance is running on.
     *
     * @return the platform
     */
    @NotNull Platform getPlatform();
}
