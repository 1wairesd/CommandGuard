package com.wairovel.commandguard.spigot.command;

import com.wairovel.commandguard.common.CGCore;
import com.wairovel.commandguard.spigot.utils.ColorUtils;
import com.wairovel.commandguard.spigot.utils.PermissionUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Handles the {@code /cg} command with tab-complete support.
 *
 * <p>Subcommands: {@code reload}, {@code check <player>}, {@code updategroup <player>}.</p>
 */
public class MainCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = Arrays.asList("reload", "check", "updategroup");

    private final CGCore core;

    public MainCommand(CGCore core) {
        this.core = core;
    }

    // -------------------------------------------------------------------------
    // Execution
    // -------------------------------------------------------------------------

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        if (!sender.isOp() && !sender.hasPermission("commandguard.admin")) {
            sender.sendMessage(msg("cmd.no_permission"));
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload":
                reload(sender);
                break;
            case "check":
                if (args.length < 2) sender.sendMessage(msg("cmd.usage.check"));
                else check(sender, args[1]);
                break;
            case "updategroup":
                if (args.length < 2) sender.sendMessage(msg("cmd.usage.updategroup"));
                else updateGroup(sender, args[1]);
                break;
            default:
                sendHelp(sender);
        }
        return true;
    }

    // -------------------------------------------------------------------------
    // Tab completion
    // -------------------------------------------------------------------------

    @Override
    @Nullable
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, @NotNull String[] args) {

        if (!sender.isOp() && !sender.hasPermission("commandguard.admin")) {
            return Collections.emptyList();
        }

        if (args.length == 1) {
            String partial = args[0].toLowerCase(Locale.ROOT);
            return SUBCOMMANDS.stream()
                    .filter(s -> s.startsWith(partial))
                    .collect(Collectors.toList());
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("check") || sub.equals("updategroup")) {
                String partial = args[1].toLowerCase(Locale.ROOT);
                return Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(partial))
                        .collect(Collectors.toList());
            }
        }

        return Collections.emptyList();
    }

    // -------------------------------------------------------------------------

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(msg("cmd.help.header"));
        sender.sendMessage(raw("cmd.help.reload"));
        sender.sendMessage(raw("cmd.help.check"));
        sender.sendMessage(raw("cmd.help.updategroup"));
    }

    private void reload(CommandSender sender) {
        core.reload();
        sender.sendMessage(msg("cmd.reload.success"));
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.updateCommands();
        }
    }

    private void check(CommandSender sender, String playerName) {
        Player player = Bukkit.getPlayer(playerName);
        if (player == null) {
            sender.sendMessage(msg("cmd.check.not_found", "player", playerName));
            return;
        }
        List<String> permissions = PermissionUtils.getPermissions(player);
        List<String> groups   = core.getTabGroupManager().getActiveGroupNames(permissions, null);
        List<String> commands = core.getTabGroupManager().getTabCommands(permissions, null);

        sender.sendMessage(msg("cmd.check.player", "player", player.getName()));
        sender.sendMessage(raw("cmd.check.groups",   "groups",   String.join(", ", groups)));
        sender.sendMessage(raw("cmd.check.commands", "count",    commands.size(),
                                                     "commands", String.join(", ", commands)));
    }

    private void updateGroup(CommandSender sender, String playerName) {
        Player player = Bukkit.getPlayer(playerName);
        if (player == null) {
            sender.sendMessage(msg("cmd.updategroup.not_found", "player", playerName));
            return;
        }
        player.updateCommands();
        sender.sendMessage(msg("cmd.updategroup.success", "player", player.getName()));
    }

    // -------------------------------------------------------------------------

    private String msg(String key, Object... replacements) {
        return ColorUtils.colorize(
                core.getLangManager().getPrefix() + " " + core.getLangManager().get(key, replacements));
    }

    private String raw(String key, Object... replacements) {
        return ColorUtils.colorize(core.getLangManager().get(key, replacements));
    }
}
