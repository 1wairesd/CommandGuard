package com.wairesdindustries.commandguard.api;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Provides static access to the {@link CGAPI} instance.
 *
 * <p>Use {@link #get()} to obtain the API. The instance is registered
 * automatically by {@code CGCore} on plugin enable and unregistered on disable.</p>
 *
 * <p>Do not call {@link #register} or {@link #unregister} from platform modules
 * or third-party plugins — those are reserved for {@code CGCore} only.</p>
 */
public final class CGAPIProvider {

    private static CGAPI instance;

    /**
     * Returns the current {@link CGAPI} instance.
     *
     * @return the API instance
     * @throws IllegalStateException if CommandGuard is not loaded yet
     */
    @NotNull
    public static CGAPI get() {
        if (instance == null) {
            throw new IllegalStateException(
                    "CommandGuard API is not loaded yet. " +
                    "Make sure CommandGuard is enabled before accessing the API.");
        }
        return instance;
    }

    /**
     * Registers the API instance. Internal use only — called by {@code CGCore}.
     *
     * @param api the API implementation to register
     */
    @ApiStatus.Internal
    public static void register(@NotNull CGAPI api) {
        instance = Objects.requireNonNull(api, "api");
    }

    /**
     * Unregisters the API instance. Internal use only — called by {@code CGCore} on shutdown.
     */
    @ApiStatus.Internal
    public static void unregister() {
        instance = null;
    }

    private CGAPIProvider() {
        throw new UnsupportedOperationException("Utility class");
    }
}
