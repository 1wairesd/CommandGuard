package com.wairovel.commandguard.velocity;

import com.wairovel.commandguard.common.CGCore;
import com.wairovel.commandguard.common.platform.BackendPlatform;
import com.wairovel.commandguard.velocity.command.MainCommand;
import com.wairovel.commandguard.velocity.listener.PlayerListener;
import com.wairovel.commandguard.velocity.utils.PluginMessagingUtils;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Path;
import java.util.logging.Level;

import com.velocitypowered.api.proxy.ProxyServer;

/**
 * Velocity platform backend — wires up {@link CGCore}, registers listeners and commands.
 */
public class VelocityBackend extends BackendPlatform {

    // Short logger name → [CommandGuard] instead of the full class name
    private static final Logger SLF4J = LoggerFactory.getLogger("CommandGuard");

    private final VelocityCommandGuard plugin;
    private final ProxyServer server;
    private final Path dataDirectory;
    private CGCore core;

    public VelocityBackend(VelocityCommandGuard plugin, ProxyServer server, Path dataDirectory) {
        this.plugin = plugin;
        this.server = server;
        this.dataDirectory = dataDirectory;
    }

    @Override
    public void load() {
        // CGCore registers itself with CGAPIProvider in its constructor
        core = new CGCore(this, "config.yml", "config.yml", true);

        // Register messaging channel
        server.getChannelRegistrar().register(PluginMessagingUtils.IDENTIFIER);

        // Register listener and command
        server.getEventManager().register(plugin, new PlayerListener(core, server));
        server.getCommandManager().register(
                server.getCommandManager().metaBuilder("commandguardvelocity").aliases("cgv").build(),
                new MainCommand(core, server, plugin));

        // Handle plugin messages arriving at the proxy (mark as handled so they don't forward)
        server.getEventManager().register(plugin,
                com.velocitypowered.api.event.connection.PluginMessageEvent.class,
                event -> {
                    if (PluginMessagingUtils.IDENTIFIER.equals(event.getIdentifier())) {
                        event.setResult(
                                com.velocitypowered.api.event.connection.PluginMessageEvent.ForwardResult.handled());
                    }
                });

        // Async update check — notify console when a newer release exists
        server.getScheduler().buildTask(plugin, () -> {
            if (core.getUpdateCheckerManager().check() && core.isUpdateNotifyEnabled()) {
                SLF4J.info("New version available: {} (running {}). Download: https://modrinth.com/plugin/commandguard",
                        core.getUpdateCheckerManager().getLatestVersion(), getVersion());
            }
        }).schedule();

        SLF4J.info("Enabled! Version: {}", getVersion());
        core.printBanner();
    }

    @Override
    public void unload() {
        SLF4J.info("Disabled! Version: {}", getVersion());
        core.unload();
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
    public java.util.logging.Logger getLogger() {
        return java.util.logging.Logger.getLogger("CommandGuard");
    }

    @Override
    public void dispatchConsoleCommand(@NotNull String command) {
        server.getCommandManager().executeAsync(server.getConsoleCommandSource(), command);
    }
}
