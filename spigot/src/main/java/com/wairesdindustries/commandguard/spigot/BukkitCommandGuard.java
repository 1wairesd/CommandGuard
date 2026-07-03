package com.wairesdindustries.commandguard.spigot;

import org.bukkit.plugin.java.JavaPlugin;

/**
 * Spigot entry point — thin shell that delegates everything to {@link BukkitBackend}.
 *
 * <p>Keep this class as small as possible. All logic lives in {@link BukkitBackend}.</p>
 */
public final class BukkitCommandGuard extends JavaPlugin {

    private BukkitBackend backend;

    @Override
    public void onLoad() {
        backend = new BukkitBackend(this);
    }

    @Override
    public void onEnable() {
        backend.load();
    }

    @Override
    public void onDisable() {
        backend.unload();
    }
}
