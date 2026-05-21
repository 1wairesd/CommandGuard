package com.wairesdindustries.commandguard.spigot.listeners;

import com.wairesdindustries.commandguard.core.managers.CommandsManager;
import com.wairesdindustries.commandguard.core.model.internal.UseCommandResult;
import com.wairesdindustries.commandguard.spigot.CommandGuard;
import com.wairesdindustries.commandguard.spigot.api.CommandBlockedEvent;
import com.wairesdindustries.commandguard.spigot.managers.BungeeMessagingManager;
import com.wairesdindustries.commandguard.spigot.utils.ActionsUtils;
import com.wairesdindustries.commandguard.spigot.utils.MessagesUtils;
import com.wairesdindustries.commandguard.spigot.utils.OtherUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.server.TabCompleteEvent;

import java.util.*;

public class PlayerListener implements Listener {

    private final CommandGuard plugin;

    public PlayerListener(CommandGuard plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (player.isOp() || player.hasPermission("commandguard.bypass.commands")) {
            return;
        }

        CommandsManager commandsManager = plugin.getCommandsManager();
        UseCommandResult result = commandsManager.useCommand(event.getMessage());

        if (!result.isCanUseCommand()) {
            CommandBlockedEvent commandBlockedEvent = new CommandBlockedEvent(
                    player, result.getFoundCommand(), event.getMessage()
            );

            plugin.getServer().getPluginManager().callEvent(commandBlockedEvent);

            if (!commandBlockedEvent.isCancelled()) {
                List<String> actions = commandsManager.getActionsForCustomCommand(result.getFoundCommand());
                if (actions == null) actions = commandsManager.getBlockCommandDefaultActions();

                ActionsUtils.executeActions(actions, player);
                event.setCancelled(true);
            }
        }
    }

    /**
     * Spy-client protection: cancel server-side tab-complete responses for commands
     * the player is not allowed to see. This prevents hack clients from discovering
     * hidden commands by sending raw TAB_COMPLETE packets.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTabComplete(TabCompleteEvent event) {
        if (!(event.getSender() instanceof Player player)) return;

        if (player.isOp() || player.hasPermission("commandguard.bypass.tab")) return;

        String buffer = event.getBuffer();
        if (!buffer.startsWith("/")) return;

        boolean isNetwork = plugin.getConfigManager().getConfig().getBoolean("is_network");
        CommandsManager commandsManager = plugin.getCommandsManager();

        // ===== BUILD ALLOWED COMMANDS SET (FAST LOOKUP) =====
        Set<String> allowedSet = new HashSet<>();

        List<String> localCommands = commandsManager
                .getTabCommands(OtherUtils.getPlayerPermissionsList(player));

        if (localCommands != null) {
            for (String cmd : localCommands) {
                allowedSet.add(normalize(cmd));
            }
        }

        if (isNetwork) {
            BungeeMessagingManager bungeeManager = plugin.getBungeeMessagingManager();

            if (bungeeManager != null) {
                List<String> proxyCommands = bungeeManager
                        .getProxyTabCommands(player.getUniqueId());

                if (proxyCommands != null) {
                    for (String cmd : proxyCommands) {
                        allowedSet.add(normalize(cmd));
                    }
                }
            }
        }

        if (allowedSet.isEmpty()) return;

        // Extract the root command from the buffer (e.g. "/gam test" -> "gam")
        String typed = extractRoot(buffer);

        // Remove completions that suggest commands the player shouldn't see
        event.getCompletions().removeIf(completion -> {

            String cmd = extractRoot(completion.startsWith("/") ? completion.substring(1) : completion);

            // Only filter if this looks like a command suggestion
            if (!buffer.contains(" ")) {
                return !allowedSet.contains(cmd);
            }

            return false;
        });
    }

    private String extractRoot(String input) {
        int space = input.indexOf(' ');
        if (space == -1) {
            return input.toLowerCase(Locale.ROOT);
        }
        return input.substring(0, space).toLowerCase(Locale.ROOT);
    }

    private String normalize(String cmd) {
        return extractRoot(cmd.startsWith("/") ? cmd.substring(1) : cmd);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        String latestVersion = plugin.getUpdateCheckerManager().getLatestVersion();

        if (player.isOp()
                && plugin.getConfigManager().getConfig().getBoolean("update_notify")
                && !plugin.version.equals(latestVersion)) {

            player.sendMessage(MessagesUtils.getColoredMessage(
                    CommandGuard.getPrefix() + " " + plugin.getLangManager()
                            .get("update.available", "version", latestVersion)));

            player.sendMessage(MessagesUtils.getColoredMessage(
                    plugin.getLangManager().get("update.download")));
        }
    }
}