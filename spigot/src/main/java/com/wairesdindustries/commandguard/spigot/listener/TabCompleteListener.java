package com.wairesdindustries.commandguard.spigot.listener;

import com.wairesdindustries.commandguard.common.CGCore;
import com.wairesdindustries.commandguard.spigot.messaging.BungeeMessagingManager;
import com.wairesdindustries.commandguard.spigot.utils.PermissionUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Filters the command list sent to the client via {@link PlayerCommandSendEvent} (1.13+).
 *
 * <p>Also cleans up the proxy tab-sync cache when a player disconnects.</p>
 */
public class TabCompleteListener implements Listener {

    private final CGCore core;
    private final BungeeMessagingManager bungeeMessaging;

    public TabCompleteListener(CGCore core, BungeeMessagingManager bungeeMessaging) {
        this.core = core;
        this.bungeeMessaging = bungeeMessaging;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCommandSend(PlayerCommandSendEvent event) {
        Player player = event.getPlayer();
        boolean isNetwork = core.isNetworkMode();

        if (player.hasPermission("commandguard.bypass.tab") || player.isOp()) {
            if (!isNetwork) return;
            injectProxyCommands(event, player);
            return;
        }

        Set<String> allowed = new HashSet<>();
        List<String> local = core.getTabGroupManager()
                .getTabCommands(PermissionUtils.getPermissions(player));
        addNormalized(allowed, local);

        if (isNetwork) {
            injectProxyIntoSet(allowed, player);
        }

        event.getCommands().clear();
        event.getCommands().addAll(allowed);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (bungeeMessaging != null) {
            bungeeMessaging.clearCache(event.getPlayer().getUniqueId());
        }
    }

    // -------------------------------------------------------------------------

    private void injectProxyCommands(PlayerCommandSendEvent event, Player player) {
        if (bungeeMessaging == null) return;
        List<String> proxy = bungeeMessaging.getProxyTabCommands(player.getUniqueId());
        if (proxy == null) return;
        for (String cmd : proxy) {
            String norm = normalize(cmd);
            if (!norm.isEmpty()) event.getCommands().add(norm);
        }
    }

    private void injectProxyIntoSet(Set<String> set, Player player) {
        if (bungeeMessaging == null) return;
        List<String> proxy = bungeeMessaging.getProxyTabCommands(player.getUniqueId());
        if (proxy == null) return;
        for (String cmd : proxy) {
            String norm = normalize(cmd);
            if (!norm.isEmpty()) set.add(norm);
        }
    }

    private void addNormalized(Set<String> set, List<String> commands) {
        if (commands == null) return;
        for (String cmd : commands) {
            String norm = normalize(cmd);
            if (!norm.isEmpty()) set.add(norm);
        }
    }

    private String normalize(String input) {
        if (input == null || input.isEmpty()) return "";
        String lower = input.toLowerCase();
        int start = lower.startsWith("/") ? 1 : 0;
        int space = lower.indexOf(' ', start);
        return space == -1 ? lower.substring(start) : lower.substring(start, space);
    }
}
