package com.wairesdindustries.commandguard.velocity;

import com.wairesdindustries.commandguard.common.CGCore;
import com.wairesdindustries.commandguard.common.platform.BackendPlatform;
import com.wairesdindustries.commandguard.velocity.command.MainCommand;
import com.wairesdindustries.commandguard.velocity.listener.PlayerListener;
import com.wairesdindustries.commandguard.velocity.utils.PluginMessagingUtils;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.nio.file.Path;
import java.util.logging.Logger;

import com.velocitypowered.api.proxy.ProxyServer;

/**
 * Velocity platform backend — wires up {@link CGCore}, registers listeners and commands.
 */
public class VelocityBackend extends BackendPlatform {

    private final VelocityCommandGuard plugin;
    private final ProxyServer server;
    private final Path dataDirectory;
    private final Logger logger;
    private CGCore core;

    public VelocityBackend(VelocityCommandGuard plugin, ProxyServer server,
                           Path dataDirectory, Logger logger) {
        this.plugin = plugin;
        this.server = server;
        this.dataDirectory = dataDirectory;
        this.logger = logger;
    }

    @Override
    public void load() {
        // CGCore registers itself with CGAPIProvider in its constructor
        core = new CGCore(this, "config.yml", "config.yml", true);

        // Register messaging channel
        server.getChannelRegistrar().register(PluginMessagingUtils.IDENTIFIER);

        // Register listener and command
        server.getEventManager().register(plugin, new PlayerListener(core, server, logger));
        server.getCommandManager().register(
                server.getCommandManager().metaBuilder("commandguardvelocity").aliases("cgv").build(),
                new MainCommand(core, server));

        // Handle plugin messages arriving at the proxy (mark as handled so they don't forward)
        server.getEventManager().register(plugin,
                com.velocitypowered.api.event.connection.PluginMessageEvent.class,
                event -> {
                    if (PluginMessagingUtils.IDENTIFIER.equals(event.getIdentifier())) {
                        event.setResult(
                                com.velocitypowered.api.event.connection.PluginMessageEvent.ForwardResult.handled());
                    }
                });

        // Async update check
        server.getScheduler().buildTask(plugin, () -> core.getUpdateCheckerManager().check())
                .schedule();

        logger.info("Enabled! Version: " + getVersion());
        core.printBanner();
    }

    @Override
    public void unload() {
        logger.info("Disabled! Version: " + getVersion());
        core.unload(); // unregisters CGAPIProvider
    }

    // -------------------------------------------------------------------------
    // Platform interface
    // -------------------------------------------------------------------------

    @Override
    @NotNull
    public String getIdentifier() { return "Velocity"; }

    @Override
    @NotNull
    public String getVersion() {
        return server.getPluginManager()
                .fromInstance(plugin)
                .flatMap(c -> c.getDescription().getVersion())
                .orElse("unknown");
    }

    @Override
    @NotNull
    public File getDataFolder() { return dataDirectory.toFile(); }

    @Override
    @NotNull
    public Path getDataDirectoryPath() { return dataDirectory; }

    @Override
    @NotNull
    public Logger getLogger() { return logger; }

    @Override
    public void dispatchConsoleCommand(@NotNull String command) {
        server.getCommandManager().executeAsync(server.getConsoleCommandSource(), command);
    }
}
