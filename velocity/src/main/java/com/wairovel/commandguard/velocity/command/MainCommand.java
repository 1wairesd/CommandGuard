package com.wairovel.commandguard.velocity.command;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.wairovel.commandguard.common.CGCore;
import com.wairovel.commandguard.velocity.utils.ColorUtils;
import com.wairovel.commandguard.velocity.utils.PermissionUtils;
import com.wairovel.commandguard.velocity.utils.PluginMessagingUtils;
import net.kyori.adventure.text.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Handles the {@code /cgv} command on Velocity.
 *
 * <p>Subcommands: {@code reload}, {@code check <player>}, {@code updategroup <player>}.</p>
 */
public class MainCommand implements SimpleCommand {

    private static final List<String> SUBCOMMANDS = Arrays.asList("reload", "check", "updategroup");

    private final CGCore core;
    private final ProxyServer server;
    private final Object pluginInstance;

    public MainCommand(CGCore core, ProxyServer server, Object pluginInstance) {
        this.core = core;
        this.server = server;
        this.pluginInstance = pluginInstance;
    }

    @Override
    public void execute(Invocation invocation) {
        CommandSource source = invocation.source();
        String[] args = invocation.arguments();

        if (!source.hasPermission("commandguard.admin")) {
            source.sendMessage(msg("cmd.no_permission"));
            return;
        }

        if (args.length == 0) {
            sendHelp(source);
            return;
        }

        switch (args[0].toLowerCase()) {
            case "reload":
                reload(source);
                break;
            case "check":
                if (args.length < 2) source.sendMessage(msg("cmd.usage.check"));
                else check(source, args[1]);
                break;
            case "updategroup":
                if (args.length < 2) source.sendMessage(msg("cmd.usage.updategroup"));
                else updateGroup(source, args[1]);
                break;
            default:
                sendHelp(source);
        }
    }

    @Override
    public boolean hasPermission(Invocation invocation) {
        return invocation.source().hasPermission("commandguard.admin");
    }

    @Override
    public List<String> suggest(Invocation invocation) {
        String[] args = invocation.arguments();

        if (args.length == 0 || args.length == 1) {
            String partial = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
            return SUBCOMMANDS.stream()
                    .filter(s -> s.startsWith(partial))
                    .collect(Collectors.toList());
        }

        // For check and updategroup — suggest online player names
        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("check") || sub.equals("updategroup")) {
                String partial = args[1].toLowerCase(Locale.ROOT);
                return server.getAllPlayers().stream()
                        .map(Player::getUsername)
                        .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(partial))
                        .collect(Collectors.toList());
            }
        }

        return List.of();
    }

    // -------------------------------------------------------------------------

    private void sendHelp(CommandSource source) {
        source.sendMessage(msg("cmd.help.header"));
        source.sendMessage(raw("cmd.help.reload"));
        source.sendMessage(raw("cmd.help.check"));
        source.sendMessage(raw("cmd.help.updategroup"));
    }

    private void reload(CommandSource source) {
        core.reload();
        source.sendMessage(msg("cmd.reload.success"));

        if (core.isNetworkMode()) {
            // Snapshot player list immediately, then send TabSync async
            // to avoid blocking Velocity's event thread with many players
            List<Player> players = new ArrayList<>(server.getAllPlayers());
            server.getScheduler()
                    .buildTask(pluginInstance, () -> {
                        for (Player player : players) {
                            sendTabSync(player);
                        }
                        source.sendMessage(msg("cmd.reload.tabsync_sent", "count", players.size()));
                    })
                    .schedule();
        }
    }

    private void check(CommandSource source, String playerName) {
        Optional<Player> opt = server.getPlayer(playerName);
        if (opt.isEmpty()) {
            source.sendMessage(msg("cmd.check.not_found", "player", playerName));
            return;
        }
        Player player = opt.get();
        List<String> permissions = PermissionUtils.getPermissions(player, core);
        String serverName = player.getCurrentServer()
                .map(s -> s.getServerInfo().getName()).orElse("unknown");
        List<String> groups   = core.getTabGroupManager().getActiveGroupNames(permissions, serverName);
        List<String> commands = core.getTabGroupManager().getTabCommands(permissions, serverName);

        source.sendMessage(msg("cmd.check.player",   "player",   player.getUsername()));
        source.sendMessage(raw("cmd.check.server",   "server",   serverName));
        source.sendMessage(raw("cmd.check.groups",   "groups",   String.join(", ", groups)));
        source.sendMessage(raw("cmd.check.commands", "count",    commands.size(),
                                                     "commands", String.join(", ", commands)));
    }

    private void updateGroup(CommandSource source, String playerName) {
        Optional<Player> opt = server.getPlayer(playerName);
        if (opt.isEmpty()) {
            source.sendMessage(msg("cmd.updategroup.not_found", "player", playerName));
            return;
        }
        sendTabSync(opt.get());
        source.sendMessage(msg("cmd.updategroup.success", "player", opt.get().getUsername()));
    }

    private void sendTabSync(Player player) {
        if (player.hasPermission("commandguard.bypass.tab")) return;
        List<String> permissions = PermissionUtils.getPermissions(player, core);
        String serverName = player.getCurrentServer()
                .map(s -> s.getServerInfo().getName()).orElse(null);
        List<String> allowed = core.getTabGroupManager().getTabCommands(permissions, serverName);
        PluginMessagingUtils.sendTabSync(player, allowed);
    }

    // -------------------------------------------------------------------------

    private Component msg(String key, Object... replacements) {
        return ColorUtils.colorize(
                core.getLangManager().getPrefix() + " " + core.getLangManager().get(key, replacements));
    }

    private Component raw(String key, Object... replacements) {
        return ColorUtils.colorize(core.getLangManager().get(key, replacements));
    }
}
