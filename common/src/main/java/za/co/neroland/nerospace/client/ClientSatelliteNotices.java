package za.co.neroland.nerospace.client;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import za.co.neroland.nerospace.network.SatelliteNoticePayload;

/**
 * Hand-off for satellite notices: the network handler drops them here and {@link SatelliteNoticeHud} shows them on the
 * next client tick. No client-only imports, so {@link #accept} is safe to register from common code. Memory only.
 */
public final class ClientSatelliteNotices {

    private static final int MAX_WAITING = 8;
    private static final Queue<SatelliteNoticePayload> WAITING = new ConcurrentLinkedQueue<>();

    private ClientSatelliteNotices() {
    }

    public static void accept(SatelliteNoticePayload notice) {
        if (WAITING.size() < MAX_WAITING) {
            WAITING.add(notice);
        }
    }

    /** The next notice to show, or {@code null}. */
    static SatelliteNoticePayload take() {
        return WAITING.poll();
    }
}
