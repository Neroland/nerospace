package za.co.neroland.nerospace.suit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.network.SuitStatusPayload;

class SuitStatusSyncTest {

    private static SuitStatusPayload status(int energy, int heat, int mode) {
        return new SuitStatusPayload(energy, 250_000, 0, heat, mode, SuitStatusPayload.FLAG_SUIT, 38, 0);
    }

    @Test
    void sendsTheFirstSnapshotAndThenOnlyChanges() {
        SuitStatusPayload a = status(1000, 0, 0);
        assertTrue(SuitStatusSync.changed(null, a));
        assertFalse(SuitStatusSync.changed(a, status(1000, 0, 0)));
        assertTrue(SuitStatusSync.changed(a, status(999, 0, 0)));
        assertTrue(SuitStatusSync.changed(a, status(1000, 5, 0)));
        assertTrue(SuitStatusSync.changed(a, status(1000, 0, SuitFlightMath.Mode.HOVER.ordinal())));
    }

    @Test
    void periodIsFourHertz() {
        assertEquals(20 / 4, SuitStatusSync.PERIOD);
    }

    @Test
    void gravityIsSentAsClampedHundredths() {
        assertEquals(38, SuitStatusSync.gravityHundredths(0.38D));
        assertEquals(100, SuitStatusSync.gravityHundredths(1.0D));
        assertEquals(-20, SuitStatusSync.gravityHundredths(-0.2D));
        assertEquals(100, SuitStatusSync.gravityHundredths(Double.NaN));
        assertEquals(10_000, SuitStatusSync.gravityHundredths(1e9));
    }

    @Test
    void theClearingPacketCarriesNoSuitFlag() {
        assertEquals(0, SuitStatusPayload.NONE.flags() & SuitStatusPayload.FLAG_SUIT);
    }
}
