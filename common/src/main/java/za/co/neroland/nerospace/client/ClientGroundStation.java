package za.co.neroland.nerospace.client;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerospace.network.GroundStationViewPayload;

/**
 * Client-side holder for the open Ground Station's last {@link GroundStationViewPayload}. A pure data holder, so
 * {@link #accept} is safe to register from common code. Memory only; dropped when the screen closes.
 */
public final class ClientGroundStation {

    @Nullable
    private static volatile GroundStationViewPayload current;

    private ClientGroundStation() {
    }

    public static void accept(GroundStationViewPayload payload) {
        current = payload;
    }

    /** The view for {@code containerId}, or {@code null} until it arrives. */
    @Nullable
    public static GroundStationViewPayload forContainer(int containerId) {
        GroundStationViewPayload view = current;
        return view != null && view.containerId() == containerId ? view : null;
    }

    public static void clear() {
        current = null;
    }
}
