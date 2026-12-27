package za.co.neroland.nerospace.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Optional;

import io.netty.buffer.Unpooled;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.satellite.SatelliteType;

/** ground_station_view and satellite_notice: round trips, and a forged list length is refused. */
class GroundStationViewPayloadTest {

    @Test
    void roundTrip() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        GroundStationViewPayload.write(buf, PAYLOAD);
        assertEquals(PAYLOAD, GroundStationViewPayload.read(buf));
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void forgedLengthIsRefused() {
        FriendlyByteBuf forged = new FriendlyByteBuf(Unpooled.buffer());
        forged.writeVarInt(1);
        forged.writeVarInt(1_000_000);
        assertThrows(RuntimeException.class, () -> GroundStationViewPayload.read(forged));
    }

    @Test
    void noticeRoundTrip() {
        for (SatelliteNoticePayload sent : List.of(SatelliteNoticePayload.meteor(120, -1, 3),
                SatelliteNoticePayload.expired(SatelliteType.RELAY),
                SatelliteNoticePayload.launched(SatelliteType.SURVEY, true))) {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            SatelliteNoticePayload.write(buf, sent);
            assertEquals(sent, SatelliteNoticePayload.read(buf));
        }
    }

    private static final GroundStationViewPayload PAYLOAD = new GroundStationViewPayload(7,
            List.of("minecraft:overworld", "nerospace:cindara"), 1, GroundStationViewPayload.REASON_NONE,
            List.of(new GroundStationViewPayload.Row(3, 1, 280)), 3, 0, 1_000, 4_000, 4,
            Optional.of(new GroundStationViewPayload.Survey(-5, 9, 1, 8, List.of(-1, 0, 1, 2, 3, 4, 5, 6, 40))),
            Optional.of(new GroundStationViewPayload.Relay(1, 1, 100, 90,
                    List.of(new GroundStationViewPayload.Dish(true, false, new BlockPos(-30, 70, 12), -1)))),
            Optional.of(new GroundStationViewPayload.Watch(-1, BlockPos.ZERO, -1, 0)));
}
