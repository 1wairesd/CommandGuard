package com.wairesdindustries.commandguard.spigot.listeners;

import com.wairesdindustries.commandguard.core.managers.CommandsManager;
import com.wairesdindustries.commandguard.spigot.CommandGuard;
import com.wairesdindustries.commandguard.spigot.managers.BungeeMessagingManager;
import com.wairesdindustries.commandguard.spigot.utils.OtherUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TabCompleteListener implements Listener {

    private final CommandGuard plugin;

    public TabCompleteListener(CommandGuard plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCommandSend(PlayerCommandSendEvent event) {
        Player player = event.getPlayer();
        boolean isNetwork = plugin.getConfigManager().getConfig().getBoolean("is_network");

        // bypass.tab or OP in non-network mode — skip all filtering
        if (player.hasPermission("commandguard.bypass.tab") || player.isOp()) {
            if (!isNetwork) return;

            injectProxy(event, player);
            return;
        }

        CommandsManager commandsManager = plugin.getCommandsManager();

        Set<String> allowed = new HashSet<>();

        List<String> localCommands = commandsManager
                .getTabCommands(OtherUtils.getPlayerPermissionsList(player));

        addToSet(allowed, localCommands);

        if (isNetwork) {
            injectProxyIntoSet(allowed, player);
        }

        event.getCommands().clear();
        event.getCommands().addAll(allowed);
    }

    private void injectProxy(PlayerCommandSendEvent event, Player player) {
        BungeeMessagingManager bungeeManager = plugin.getBungeeMessagingManager();
        if (bungeeManager == null) return;

        List<String> proxyCommands = bungeeManager.getProxyTabCommands(player.getUniqueId());
        if (proxyCommands == null) return;

        for (String cmd : proxyCommands) {
            String norm = normalize(cmd);
            if (!norm.isEmpty()) {
                event.getCommands().add(norm);
            }
        }
    }

    private void injectProxyIntoSet(Set<String> set, Player player) {
        BungeeMessagingManager bungeeManager = plugin.getBungeeMessagingManager();
        if (bungeeManager == null) return;

        List<String> proxyCommands = bungeeManager.getProxyTabCommands(player.getUniqueId());
        if (proxyCommands == null) return;

        for (String cmd : proxyCommands) {
            String norm = normalize(cmd);
            if (!norm.isEmpty()) {
                set.add(norm);
            }
        }
    }

    private void addToSet(Set<String> set, List<String> commands) {
        if (commands == null) return;

        for (String cmd : commands) {
            String norm = normalize(cmd);
            if (!norm.isEmpty()) {
                set.add(norm);
            }
        }
    }

    private String normalize(String input) {
        if (input == null || input.isEmpty()) return "";

        String lower = input.toLowerCase();
        int start = lower.startsWith("/") ? 1 : 0;
        int space = lower.indexOf(' ', start);

        if (space == -1) {
            return start == 0 ? lower : lower.substring(start);
        }
        return lower.substring(start, space);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        BungeeMessagingManager bungeeManager = plugin.getBungeeMessagingManager();
        if (bungeeManager != null) {
            bungeeManager.clearCache(event.getPlayer().getUniqueId());
        }
    }
}