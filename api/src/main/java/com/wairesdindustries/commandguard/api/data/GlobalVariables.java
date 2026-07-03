package com.wairesdindustries.commandguard.api.data;

/**
 * Plugin messaging channel constants shared between all platform modules.
 */
public final class GlobalVariables {

    /** Main plugin messaging channel. */
    public static final String CHANNEL = "commandguard:channel";

    /** Sub-channel used to forward non-message actions from proxy to backend. */
    public static final String ACTIONS_SUB_CHANNEL = "ActionsSubChannel";

    /**
     * Sub-channel used by the proxy to push the allowed tab-complete list to the backend.
     * Payload: {@code playerUUID (UTF)} + {@code comma-separated command list (UTF)}.
     */
    public static final String TAB_SYNC_SUB_CHANNEL = "TabSync";

    private GlobalVariables() {
        throw new UnsupportedOperationException("Constants class");
    }
}
