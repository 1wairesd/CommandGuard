package com.wairesdindustries.commandguard.velocity.listener;

import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import com.velocitypowered.api.command.BrigadierCommand;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.event.PostOrder;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.command.CommandExecuteEvent;
import com.velocitypowered.api.event.command.PlayerAvailableCommandsEvent;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.wairesdindustries.commandguard.api.data.UseCommandResult;
import com.wairesdindustries.commandguard.api.manager.CommandManager;
import com.wairesdindustries.commandguard.common.CGCore;
import com.wairesdindustries.commandguard.velocity.api.VelocityCommandBlockedEvent;
import com.wairesdindustries.commandguard.velocity.utils.ActionExecutor;
import com.wairesdindustries.commandguard.velocity.utils.PermissionUtils;
import com.wairesdindustries.commandguard.velocity.utils.PluginMessagingUtils;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Handles command blocking, tab-complete filtering, and TabSync on Velocity.
 */
public class PlayerListener {

    private final CGCore core;
    private final ProxyServer server;
    private final Logger logger;

    /**
     * Cached internal Brigadier dispatcher root — used to inject full command nodes
     * with arguments when filtering the client command tree.
     */
    private RootCommandNode<CommandSource> internalDispatcherRoot = null;

    public PlayerListener(CGCore core, ProxyServer server, Logger logger) {
        this.core = core;
        this.server = server;
        this.logger = logger;
        initDispatcherRoot();
    }

    @SuppressWarnings("unchecked")
    private void initDispatcherRoot() {
        try {
            Field f = server.getCommandManager().getClass().getDeclaredField("dispatcher");
            f.setAccessible(true);
            com.mojang.brigadier.CommandDispatcher<CommandSource> dispatcher =
                    (com.mojang.brigadier.CommandDispatcher<CommandSource>) f.get(server.getCommandManager());
            internalDispatcherRoot = dispatcher.getRoot();
        } catch (Exception e) {
            logger.log(Level.WARNING,
                    "Could not cache internal Velocity dispatcher root. " +
                    "Tab-complete arguments for proxy commands may not work: " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Command blocking
    // -------------------------------------------------------------------------

    @Subscribe(order = PostOrder.FIRST)
    public void onCommandExecute(CommandExecuteEvent event) {
        if (!(event.getCommandSource() instanceof Player)) return;
        Player player = (Player) event.getCommandSource();

        String rawCmd = event.getCommand();
        boolean isProxyCommand = server.getCommandManager()
                .hasCommand(rawCmd.split(" ")[0].toLowerCase());
        if (!isProxyCommand) return;
        if (player.hasPermission("commandguard.bypass.commands")) return;

        CommandManager cm = core.getCommandManager();
        UseCommandResult result = cm.useCommand("/" + rawCmd);

        if (!result.canUseCommand()) {
            VelocityCommandBlockedEvent blockedEvent = new VelocityCommandBlockedEvent(
                    player, result.getFoundCommand(), "/" + rawCmd);

            server.getEventManager().fire(blockedEvent).thenAccept(fired -> {
                if (!fired.getResult().isAllowed()) return; // plugin allowed it
                List<String> actions = cm.getActionsForCommand(result.getFoundCommand());
                if (actions == null) actions = cm.getBlockCommandDefaultActions();
                ActionExecutor.executeActions(actions, player);
                event.setResult(CommandExecuteEvent.CommandResult.denied());
            });
        }
    }

    // -------------------------------------------------------------------------
    // Tab-complete filtering (Brigadier tree)
    // -------------------------------------------------------------------------

    @Subscribe(order = PostOrder.FIRST)
    public void onAvailableCommands(PlayerAvailableCommandsEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("commandguard.bypass.tab")) return;

        boolean isNetwork = core.isNetworkMode();
        List<String> permissions = PermissionUtils.getPermissions(player, core);
        String serverName = player.getCurrentServer()
                .map(s -> s.getServerInfo().getName()).orElse(null);
        List<String> allowed = core.getTabGroupManager().getTabCommands(permissions, serverName);

        // Remove disallowed proxy commands from the Brigadier tree
        event.getRootNode().getChildren().removeIf(child -> {
            String name = child.getName().toLowerCase();
            boolean isProxy = server.getCommandManager().hasCommand(name);
            if (isNetwork && !isProxy) return false; // backend handles its own commands
            return !allowed.contains("/" + name);
        });

        // In network mode: inject missing allowed proxy commands into the tree
        if (isNetwork) {
            Set<String> existing = event.getRootNode().getChildren().stream()
                    .map(c -> c.getName().toLowerCase())
                    .collect(Collectors.toSet());

            @SuppressWarnings("unchecked")
            RootCommandNode<CommandSource> root =
                    (RootCommandNode<CommandSource>) (RootCommandNode<?>) event.getRootNode();

            for (String cmd : allowed) {
                String name = cmd.replaceFirst("/", "").split(" ")[0].toLowerCase();
                if (!server.getCommandManager().hasCommand(name)) continue;
                if (existing.contains(name)) continue;

                CommandNode<CommandSource> original =
                        internalDispatcherRoot != null ? internalDispatcherRoot.getChild(name) : null;
                if (original != null) {
                    root.addChild(original);
                } else {
                    root.addChild(BrigadierCommand.literalArgumentBuilder(name).executes(ctx -> 1).build());
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // TabSync — push allowed list to backend on server connect
    // -------------------------------------------------------------------------

    @Subscribe(order = PostOrder.LAST)
    public void onServerPostConnect(ServerPostConnectEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("commandguard.bypass.tab")) return;
        if (!core.isNetworkMode()) return;

        List<String> permissions = PermissionUtils.getPermissions(player, core);
        String serverName = player.getCurrentServer()
                .map(s -> s.getServerInfo().getName()).orElse(null);
        List<String> allowed = core.getTabGroupManager().getTabCommands(permissions, serverName);
        PluginMessagingUtils.sendTabSync(player, allowed);
    }
}
