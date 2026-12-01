package za.co.neroland.nerospace.client;

import za.co.neroland.nerospace.network.SuitScanPayload;

/**
 * Hand-off for the latest {@link SuitScanPayload}: the network handler drops it here and {@link SuitScanHighlights}
 * picks it up on the next client tick. A pure data holder (no client-only imports), so its {@link #accept} method
 * reference is safe to register from common code. Memory only; never saved or logged.
 */
public final class ClientScanMarks {

    private static volatile SuitScanPayload pending;

    private ClientScanMarks() {
    }

    public static void accept(SuitScanPayload payload) {
        pending = payload;
    }

    /** The marks received since the last call, or null. */
    static SuitScanPayload take() {
        SuitScanPayload p = pending;
        pending = null;
        return p;
    }

    /** Forget anything not yet shown (on leaving a world). */
    static void clear() {
        pending = null;
    }
}
