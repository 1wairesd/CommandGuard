package com.wairesdindustries.commandguard.api.data;

import org.jetbrains.annotations.Nullable;

/**
 * Value object representing the result of a command use check.
 *
 * @see com.wairesdindustries.commandguard.api.manager.CommandManager#useCommand(String)
 */
public final class UseCommandResult {

    private final boolean canUseCommand;
    private final String foundCommand;

    public UseCommandResult(boolean canUseCommand, @Nullable String foundCommand) {
        this.canUseCommand = canUseCommand;
        this.foundCommand = foundCommand;
    }

    /**
     * Returns {@code true} if the player is allowed to use the command.
     *
     * @return whether the command can be used
     */
    public boolean canUseCommand() {
        return canUseCommand;
    }

    /**
     * Returns the matched rule string (the command entry from the config list),
     * or {@code null} if no rule was matched.
     *
     * @return the matched command rule, or {@code null}
     */
    @Nullable
    public String getFoundCommand() {
        return foundCommand;
    }
}
