package com.wairesdindustries.commandguard.spigot.messaging;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteStreams;
import com.wairesdindustries.commandguard.api.data.GlobalVariables;
import com.wairesdindustries.commandguard.common.CGCore;
import com.wairesdindustries.commandguard.spigot.BukkitBackend;
import com.wairesdindustries.commandguard.spigot.utils.ActionExecutor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Receives plugin messages from the proxy on channel {@code commandguard:channel}.
 *
 * <p>Handles two sub-channels:</p>
 * <ul>
 *   <li>{@code ActionsSubChannel} — executes a single action string on a player</li>
 *   <li>{@code TabSync} — caches the proxy-pushed allowed command list for a player</li>
 * </ul>
 */
public class BungeeMessagingManager implements PluginMessageListener {

    private final Plugin plugin;
    private final CGCore core;
    private final ActionExecutor actionExecutor;

    /** Proxy-pushed allowed tab commands, keyed by player UUID. Thread-safe. */
    private final Map<UUID, List<String>> proxyTabCache = new ConcurrentHashMap<>();

    public BungeeMessagingManager(Plugin plugin, CGCore core, ActionExecutor actionExecutor) {
        this.plugin = plugin;
        this.core = core;
        this.actionExecutor = actionExecutor;
        Bukkit.getServer().getMessenger().registerIncomingPluginChannel(
                plugin, GlobalVariables.CHANNEL, this);
        Bukkit.getServer().getMessenger().registerOutgoingPluginChannel(
                plugin, GlobalVariables.CHANNEL);
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] bytes) {
        if (!channel.equalsIgnoreCase(GlobalVariables.CHANNEL)) return;

        ByteArrayDataInput in = ByteStreams.newDataInput(bytes);
        String subChannel = in.readUTF();

        if (GlobalVariables.ACTIONS_SUB_CHANNEL.equalsIgnoreCase(subChannel)) {
            if (!core.isNetworkMode()) return;
            actionExecutor.executeAction(in.readUTF(), player);

        } else if (GlobalVariables.TAB_SYNC_SUB_CHANNEL.equalsIgnoreCase(subChannel)) {
            String uuidStr = in.readUTF();
            String commandsCsv = in.readUTF();

            UUID uuid;
            try {
                uuid = UUID.fromString(uuidStr);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().log(Level.WARNING, "TabSync received invalid UUID: " + uuidStr, e);
                return;
            }

            List<String> commands = commandsCsv.isEmpty()
                    ? new ArrayList<>()
                    : new ArrayList<>(Arrays.asList(commandsCsv.split(",")));
            proxyTabCache.put(uuid, commands);

            Player online = Bukkit.getPlayer(uuid);
            if (online != null) {
                Bukkit.getScheduler().runTask(plugin, online::updateCommands);
            }
        }
    }

    /**
     * Returns the proxy-pushed tab command list for a player, or {@code null}
     * if not yet received.
     *
     * @param playerUUID the player UUID
     * @return allowed commands list, or {@code null}
     */
    public List<String> getProxyTabCommands(UUID playerUUID) {
        return proxyTabCache.get(playerUUID);
    }

    /**
     * Removes cached data for a player on disconnect.
     *
     * @param playerUUID the player UUID
     */
    public void clearCache(UUID playerUUID) {
        proxyTabCache.remove(playerUUID);
    }
}
