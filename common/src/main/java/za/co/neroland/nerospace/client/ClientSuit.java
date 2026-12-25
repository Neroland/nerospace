package za.co.neroland.nerospace.client;

import za.co.neroland.nerospace.network.SuitStatusPayload;

/**
 * Client-side copy of the latest {@link SuitStatusPayload} for the HUD. A pure data holder (no client-only imports),
 * so its {@link #accept} method reference is safe to register from common code. Render-only: nothing here feeds
 * back into flight or energy, which stay server-authoritative.
 */
public final class ClientSuit {

    private static volatile SuitStatusPayload status = SuitStatusPayload.NONE;

    private ClientSuit() {
    }

    public static void accept(SuitStatusPayload payload) {
        status = payload == null ? SuitStatusPayload.NONE : payload;
    }

    /** Forget the readout (on leaving a world). */
    public static void clear() {
        status = SuitStatusPayload.NONE;
    }

    public static SuitStatusPayload status() {
        return status;
    }

    /** Whether the server reports a worn suit chest. */
    public static boolean active() {
        return (status.flags() & SuitStatusPayload.FLAG_SUIT) != 0;
    }

    /** Whether a switched-on Rad Gauge is worn. */
    public static boolean gauge() {
        return (status.flags() & SuitStatusPayload.FLAG_GAUGE) != 0;
    }

    /** Whether Mag Boots hold the wearer to the ground. */
    public static boolean magBooted() {
        return (status.flags() & SuitStatusPayload.FLAG_MAG) != 0;
    }

    /** Stored energy as a fraction of capacity, 0..1 (0 with no capacity). */
    public static float energyFraction() {
        SuitStatusPayload s = status;
        return s.capacity() <= 0 ? 0.0F : Math.max(0.0F, Math.min(1.0F, (float) s.energy() / s.capacity()));
    }

    /** Local gravity as a factor of the overworld's. */
    public static double gravity() {
        return status.gravity() / 100.0D;
    }
}
