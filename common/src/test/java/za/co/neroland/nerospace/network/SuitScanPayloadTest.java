package za.co.neroland.nerospace.network;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.suit.SuitScanMarks;

/** suit_scan: round trip, the 24-mark cap on both ends, colours kept to 24 bits. */
class SuitScanPayloadTest {

    @Test
    void roundTrip() {
        SuitScanPayload sent = SuitScanPayload.of(List.of(123456789L, -42L, 0L),
                List.of(0x4AEDD9, 0xFF000000 | 0x17DD62));
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SuitScanPayload.write(buf, sent);
        SuitScanPayload got = SuitScanPayload.read(buf);
        assertArrayEquals(new long[] {123456789L, -42L, 0L}, got.positions());
        assertArrayEquals(new int[] {0x4AEDD9, 0x17DD62, 0}, got.colours());
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void cappedAtTheMarkLimit() {
        List<Long> many = new ArrayList<>();
        for (long i = 0; i < 40; i++) {
            many.add(i);
        }
        SuitScanPayload capped = SuitScanPayload.of(many, List.of());
        assertEquals(SuitScanMarks.MAX_MARKS, capped.size());
        assertEquals(24, SuitScanMarks.MAX_MARKS);

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SuitScanPayload.write(buf, new SuitScanPayload(new long[40], new int[40]));
        assertEquals(SuitScanMarks.MAX_MARKS, SuitScanPayload.read(buf).size());

        FriendlyByteBuf forged = new FriendlyByteBuf(Unpooled.buffer());
        forged.writeVarInt(25);
        assertThrows(IllegalArgumentException.class, () -> SuitScanPayload.read(forged));
    }
}
