package com.wairovel.commandguard.spigot.listener;

import com.wairovel.commandguard.api.data.UseCommandResult;
import com.wairovel.commandguard.api.manager.CommandManager;
import com.wairovel.commandguard.common.CGCore;
import com.wairovel.commandguard.spigot.api.BukkitCommandBlockedEvent;
import com.wairovel.commandguard.spigot.messaging.BungeeMessagingManager;
import com.wairovel.commandguard.spigot.utils.ActionExecutor;
import com.wairovel.commandguard.spigot.utils.ColorUtils;
import com.wairovel.commandguard.spigot.utils.PermissionUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.server.TabCompleteEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Handles command blocking, server-side tab-complete spy protection, and
 * update notifications on join.
 */
public class PlayerListener implements Listener {

    private final CGCore core;
    private final BungeeMessagingManager bungeeMessaging;
    private final ActionExecutor actionExecutor;

    public PlayerListener(CGCore core, BungeeMessagingManager bungeeMessaging, ActionExecutor actionExecutor) {
        this.core = core;
        this.bungeeMessaging = bungeeMessaging;
        this.actionExecutor = actionExecutor;
    }

    // -------------------------------------------------------------------------
    // Command blocking
    // -------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.LOWEST)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (player.isOp() || player.hasPermission("commandguard.bypass.commands")) return;

        CommandManager cm = core.getCommandManager();
        UseCommandResult result = cm.useCommand(event.getMessage(), player.getWorld().getName());

        if (!result.canUseCommand()) {
            BukkitCommandBlockedEvent blockedEvent = new BukkitCommandBlockedEvent(
                    player, result.getFoundCommand(), event.getMessage());
            player.getServer().getPluginManager().callEvent(blockedEvent);

            if (!blockedEvent.isCancelled()) {
                List<String> actions = cm.getActionsForCommand(result.getFoundCommand());
                if (actions == null) {
                    // check for world-specific blocked actions
                    actions = cm.getBlockCommandActionsForWorld(player.getWorld().getName());
                }
                if (actions == null) actions = cm.getBlockCommandDefaultActions();
                actionExecutor.executeActions(actions, player);
                event.setCancelled(true);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Spy-client protection (raw TAB_COMPLETE packet filtering)
    // -------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTabComplete(TabCompleteEvent event) {
        if (!(event.getSender() instanceof Player)) return;
        Player player = (Player) event.getSender();
        if (player.isOp() || player.hasPermission("commandguard.bypass.tab")) return;

        String buffer = event.getBuffer();
        if (!buffer.startsWith("/")) return;

        Set<String> allowedSet = buildAllowedSet(player);
        if (allowedSet.isEmpty()) return;

        event.getCompletions().removeIf(completion -> {
            if (!buffer.contains(" ")) {
                String cmd = extractRoot(completion.startsWith("/") ? completion.substring(1) : completion);
                return !allowedSet.contains(cmd);
            }
            return false;
        });
    }

    // -------------------------------------------------------------------------
    // Update notification on join
    // -------------------------------------------------------------------------

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!player.isOp()) return;
        if (!core.isUpdateNotifyEnabled()) return;

        String latest = core.getUpdateCheckerManager().getLatestVersion();
        if (latest == null || !core.getUpdateCheckerManager().isUpdateAvailable()) return;

        String prefix = core.getLangManager().getPrefix();
        player.sendMessage(ColorUtils.colorize(prefix + " &fNew version available. &8(&c" + latest + "&8)"));
        player.sendMessage(ColorUtils.colorize("&fDownload: &chttps://modrinth.com/plugin/commandguard"));
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private Set<String> buildAllowedSet(Player player) {
        boolean isNetwork = core.isNetworkMode();
        List<String> permissions = PermissionUtils.getPermissions(player);

        Set<String> allowed = new HashSet<>();
        List<String> local = core.getTabGroupManager().getTabCommands(permissions);
        if (local != null) {
            for (String cmd : local) allowed.add(normalize(cmd));
        }

        if (isNetwork && bungeeMessaging != null) {
            List<String> proxy = bungeeMessaging.getProxyTabCommands(player.getUniqueId());
            if (proxy != null) {
                for (String cmd : proxy) allowed.add(normalize(cmd));
            }
        }
        return allowed;
    }

    private String normalize(String cmd) {
        return extractRoot(cmd.startsWith("/") ? cmd.substring(1) : cmd);
    }

    private String extractRoot(String input) {
        int space = input.indexOf(' ');
        return (space == -1 ? input : input.substring(0, space)).toLowerCase(Locale.ROOT);
    }
}
