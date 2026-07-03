package com.wairesdindustries.commandguard.velocity.command;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.wairesdindustries.commandguard.common.CGCore;
import com.wairesdindustries.commandguard.velocity.utils.ColorUtils;
import com.wairesdindustries.commandguard.velocity.utils.PermissionUtils;
import com.wairesdindustries.commandguard.velocity.utils.PluginMessagingUtils;
import net.kyori.adventure.text.Component;

import java.util.List;
import java.util.Optional;

/**
 * Handles the {@code /cgv} command on Velocity.
 *
 * <p>Subcommands: {@code reload}, {@code check <player>}, {@code updategroup <player>}.</p>
 */
public class MainCommand implements SimpleCommand {

    private final CGCore core;
    private final ProxyServer server;

    public MainCommand(CGCore core, ProxyServer server) {
        this.core = core;
        this.server = server;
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
        return true; // checked inside execute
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
            int count = 0;
            for (Player player : server.getAllPlayers()) {
                sendTabSync(player);
                count++;
            }
            source.sendMessage(msg("cmd.reload.tabsync_sent", "count", count));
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
