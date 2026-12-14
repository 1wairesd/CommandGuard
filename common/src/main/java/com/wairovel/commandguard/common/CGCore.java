package com.wairovel.commandguard.common;

import com.wairovel.commandguard.api.CGAPI;
import com.wairovel.commandguard.api.CGAPIProvider;
import com.wairovel.commandguard.api.manager.CommandManager;
import com.wairovel.commandguard.api.manager.TabGroupManager;
import com.wairovel.commandguard.api.platform.Platform;
import com.wairovel.commandguard.common.config.ConfigLoader;
import com.wairovel.commandguard.common.config.ConfigMigrator;
import com.wairovel.commandguard.common.managers.CommandManagerImpl;
import com.wairovel.commandguard.common.managers.LangManagerImpl;
import com.wairovel.commandguard.common.managers.TabGroupManagerImpl;
import com.wairovel.commandguard.common.managers.UpdateCheckerManager;
import com.wairovel.commandguard.common.platform.BackendPlatform;
import org.jetbrains.annotations.NotNull;
import org.simpleyaml.configuration.file.YamlFile;

import java.util.logging.Logger;

/**
 * Core implementation of {@link CGAPI}.
 *
 * <p>Constructed by the platform backend ({@code BukkitBackend} / {@code VelocityBackend}).
 * Wires all managers together and registers itself with {@link CGAPIProvider}.</p>
 *
 * <p>Lifecycle:</p>
 * <ol>
 *   <li>Platform backend creates {@code new CGCore(backend, configFileName, isProxy)}</li>
 *   <li>CGCore loads config, runs migrations, loads managers</li>
 *   <li>CGCore registers itself: {@code CGAPIProvider.register(this)}</li>
 *   <li>On shutdown: {@code core.unload()} → {@code CGAPIProvider.unregister()}</li>
 * </ol>
 */
public class CGCore implements CGAPI {

    /**
     * bStats service ids. Register the plugin separately per platform at
     * https://bstats.org/add-plugin and put the numeric ids here; while an id
     * stays 0 the metrics collection for that platform stays disabled.
     */
    public static final int BSTATS_BUKKIT_SERVICE_ID = 36058;
    public static final int BSTATS_VELOCITY_SERVICE_ID = 36059;

    private final BackendPlatform platform;

    private final ConfigLoader configLoader;
    private final ConfigMigrator configMigrator;
    private final LangManagerImpl langManager;
    private final CommandManagerImpl commandManager;
    private final TabGroupManagerImpl tabGroupManager;
    private final UpdateCheckerManager updateCheckerManager;

    // cached config values — updated on every reload()
    private boolean networkMode;
    private boolean updateNotify;

    /**
     * Creates a new CGCore, loads config + lang, wires managers, and registers the API.
     *
     * @param platform       the platform backend
     * @param configResource classpath resource name for the default config (e.g. {@code "config.yml"})
     * @param configFileName the on-disk config file name
     * @param isProxy        {@code true} when running on a proxy (Velocity)
     */
    public CGCore(BackendPlatform platform, String configResource, String configFileName, boolean isProxy) {
        this.platform = platform;

        // Config
        this.configLoader = new ConfigLoader(
                platform.getDataDirectoryPath(), configResource, configFileName, platform.getLogger());
        configLoader.load();

        this.configMigrator = new ConfigMigrator(platform.getLogger());
        configMigrator.migrateCommon(configLoader.getConfig());
        if (isProxy) {
            configMigrator.migrateProxy(configLoader.getConfig());
        } else {
            configMigrator.migrateBackend(configLoader.getConfig());
        }

        // Lang
        this.langManager = new LangManagerImpl(platform.getDataDirectoryPath(), platform.getLogger());
        langManager.load(configLoader.getConfig().getString("lang", "en_EN"));

        // Managers
        this.commandManager = new CommandManagerImpl(this);
        commandManager.load(configLoader.getConfig());

        this.tabGroupManager = new TabGroupManagerImpl(this);
        tabGroupManager.load(configLoader.getConfig());

        this.updateCheckerManager = new UpdateCheckerManager(platform.getVersion(), platform.getLogger());

        // cache hot config values
        cacheConfigValues();

        // Register API
        CGAPIProvider.register(this);
    }

    /**
     * Reloads config, lang and all managers. Called by the {@code /cg reload} command.
     */
    public void reload() {
        configLoader.load();
        langManager.load(configLoader.getConfig().getString("lang", "en_EN"));
        commandManager.load(configLoader.getConfig());
        tabGroupManager.load(configLoader.getConfig());
        cacheConfigValues();
    }

    /**
     * Unregisters the API. Called on plugin disable.
     */
    public void unload() {
        CGAPIProvider.unregister();
    }

    // -------------------------------------------------------------------------
    // CGAPI
    // -------------------------------------------------------------------------

    @Override
    @NotNull
    public CommandManager getCommandManager() {
        return commandManager;
    }

    @Override
    @NotNull
    public TabGroupManager getTabGroupManager() {
        return tabGroupManager;
    }

    @Override
    @NotNull
    public Platform getPlatform() {
        return platform;
    }

    // -------------------------------------------------------------------------
    // Internal helpers for manager self-reload
    // -------------------------------------------------------------------------

    /** Returns the raw config — used by managers on {@code reload()}. */
    public YamlFile getConfig() {
        return configLoader.getConfig();
    }

    // -------------------------------------------------------------------------
    // Typed config accessors — use these instead of getConfig().getBoolean(...)
    // -------------------------------------------------------------------------

    /** @return {@code true} if TabSync with proxy is enabled */
    public boolean isNetworkMode() {
        return networkMode;
    }

    /** @return {@code true} if update notifications should be shown */
    public boolean isUpdateNotifyEnabled() {
        return updateNotify;
    }

    private void cacheConfigValues() {
        networkMode   = configLoader.getConfig().getBoolean("is_network", false);
        updateNotify  = configLoader.getConfig().getBoolean("update_notify", true);
    }

    /**
     * Prints the startup banner to the platform logger.
     */
    public void printBanner() {
        Logger log = platform.getLogger();
        log.info("  _________   ________");
        log.info("  \\_   ___ \\ /  _____/");
        log.info("  /    \\  \\//   \\  ___");
        log.info("  \\     \\___\\    \\_\\  \\");
        log.info("   \\______  /\\______  /");
        log.info("          \\/        \\/");
        log.info("  CommandGuard v" + platform.getVersion());
    }

    public LangManagerImpl getLangManager() {
        return langManager;
    }

    public UpdateCheckerManager getUpdateCheckerManager() {
        return updateCheckerManager;
    }
}
