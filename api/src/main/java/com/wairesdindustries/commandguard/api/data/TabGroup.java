package com.wairesdindustries.commandguard.api.data;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Represents a tab-complete command group from config.
 */
public final class TabGroup {

    private final String name;
    private final int priority;
    private final List<String> commands;
    private final String extendsGroup;
    private final List<String> servers;

    public TabGroup(
            @NotNull String name,
            int priority,
            @NotNull List<String> commands,
            @Nullable String extendsGroup,
            @NotNull List<String> servers) {
        this.name = name;
        this.priority = priority;
        this.commands = commands;
        this.extendsGroup = extendsGroup;
        this.servers = servers;
    }

    /** @return the group name (e.g. {@code "vip"}, {@code "default"}) */
    @NotNull
    public String getName() { return name; }

    /** @return the group priority — higher priority wins */
    public int getPriority() { return priority; }

    /** @return the list of allowed commands (with leading slash) */
    @NotNull
    public List<String> getCommands() { return commands; }

    /** @return the name of the parent group to inherit from, or {@code null} */
    @Nullable
    public String getExtendsGroup() { return extendsGroup; }

    /**
     * @return the list of server names this group applies to.
     * Empty list means the group applies on all servers.
     */
    @NotNull
    public List<String> getServers() { return servers; }

    /**
     * Returns the permission node that grants this group.
     *
     * @return {@code "commandguard.tab.<name>"}
     */
    @NotNull
    public String getPermission() { return "commandguard.tab." + name; }

    /**
     * Returns {@code true} if this group applies to the given server
     * (or if no server restriction is configured).
     *
     * @param serverName the server name to check
     * @return whether this group applies
     */
    public boolean appliesToServer(@NotNull String serverName) {
        if (servers.isEmpty()) return true;
        return servers.stream().anyMatch(s -> s.equalsIgnoreCase(serverName));
    }
}
