package com.wairesdindustries.commandguard.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;

import java.nio.file.Path;
import java.util.logging.Logger;

/**
 * Velocity entry point — thin shell that delegates everything to {@link VelocityBackend}.
 *
 * <p>Keep this class as small as possible. All logic lives in {@link VelocityBackend}.</p>
 */
@Plugin(
        id = "commandguard",
        name = "CommandGuard",
        version = "2025.04.4",
        authors = {"1wairesd"}
)
public final class VelocityCommandGuard {

    private final VelocityBackend backend;

    @Inject
    public VelocityCommandGuard(ProxyServer server, Logger logger, @DataDirectory Path dataDirectory) {
        backend = new VelocityBackend(this, server, dataDirectory, logger);
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        backend.load();
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        backend.unload();
    }
}
