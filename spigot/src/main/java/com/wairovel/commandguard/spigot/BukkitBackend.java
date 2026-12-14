package com.wairovel.commandguard.spigot;

import com.wairovel.commandguard.common.CGCore;
import com.wairovel.commandguard.common.platform.BackendPlatform;
import com.wairovel.commandguard.spigot.command.MainCommand;
import com.wairovel.commandguard.spigot.listener.PlayerListener;
import com.wairovel.commandguard.spigot.listener.TabCompleteListener;
import com.wairovel.commandguard.spigot.messaging.BungeeMessagingManager;
import com.wairovel.commandguard.spigot.utils.ActionExecutor;
import com.wairovel.commandguard.spigot.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.logging.Logger;

/**
 * Bukkit platform backend — wires up {@link CGCore}, registers listeners and commands.
 *
 * <p>Created by {@link BukkitCommandGuard} in {@code onLoad()} and owned for the
 * plugin lifetime.</p>
 */
public class BukkitBackend extends BackendPlatform {

    private final BukkitCommandGuard plugin;
    private CGCore core;
    private BungeeMessagingManager bungeeMessaging;
    private ActionExecutor actionExecutor;

    public BukkitBackend(BukkitCommandGuard plugin) {
        this.plugin = plugin;
    }

    @Override
    public void load() {
        // CGCore registers itself with CGAPIProvider in its constructor
        core = new CGCore(this, "config.yml", "config.yml", false);

        actionExecutor = new ActionExecutor(plugin.getLogger());
        bungeeMessaging = new BungeeMessagingManager(plugin, core, actionExecutor);

        registerListeners();
        registerCommands();

        // Anonymous usage stats (server count, players, versions) via bStats
        if (CGCore.BSTATS_BUKKIT_SERVICE_ID > 0) {
            new org.bstats.bukkit.Metrics(plugin, CGCore.BSTATS_BUKKIT_SERVICE_ID);
        } else {
            plugin.getLogger().info("bStats disabled: register CommandGuard (Bukkit) at bstats.org and set CGCore.BSTATS_BUKKIT_SERVICE_ID");
        }

        // Async update check
        Bukkit.getScheduler().runTaskAsynchronously(plugin,
                () -> core.getUpdateCheckerManager().check());

        plugin.getLogger().info("Enabled! Version: " + getVersion());
        core.printBanner();
    }

    @Override
    public void unload() {
        plugin.getLogger().info("Disabled! Version: " + getVersion());
        core.unload(); // unregisters CGAPIProvider
    }

    // -------------------------------------------------------------------------
    // Platform interface
    // -------------------------------------------------------------------------

    @Override
    @NotNull
    public String getIdentifier() { return "Bukkit"; }

    @Override
    @NotNull
    public String getVersion() { return plugin.getDescription().getVersion(); }

    @Override
    @NotNull
    public File getDataFolder() { return plugin.getDataFolder(); }

    @Override
    @NotNull
    public Logger getLogger() { return plugin.getLogger(); }

    @Override
    public void dispatchConsoleCommand(@NotNull String command) {
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
    }

    // -------------------------------------------------------------------------
    // Internal helpers
    // -------------------------------------------------------------------------

    private void registerListeners() {
        var pm = plugin.getServer().getPluginManager();
        pm.registerEvents(new PlayerListener(core, bungeeMessaging, actionExecutor), plugin);
        pm.registerEvents(new TabCompleteListener(core, bungeeMessaging), plugin);
    }

    private void registerCommands() {
        PluginCommand cmd = plugin.getCommand("commandguard");
        if (cmd != null) {
            MainCommand executor = new MainCommand(core);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }
    }
}
