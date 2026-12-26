package za.co.neroland.nerospace.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.satellite.SatelliteType;

/**
 * Server → one satellite owner: a single on-screen notice.
 *
 * <p>Wire format: VarInt kind, VarInt satellite type, VarInt value (seconds until an impact), int distance (blocks, -1
 * when the impact is on another world), VarInt direction (0..7, clockwise from north).</p>
 *
 * <p><b>Privacy (POPIA/GDPR):</b> sent to the owner only, names nobody, is not stored or logged.</p>
 */
public record SatelliteNoticePayload(int kind, int satellite, int value, int distance, int direction)
        implements CustomPacketPayload {

    public static final int EXPIRED = 0;
    public static final int METEOR = 1;
    public static final int LAUNCHED = 2;
    public static final int REFUELLED = 3;

    public static final Type<SatelliteNoticePayload> TYPE =
            //? if >=1.20.5 {
            new Type<>(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "satellite_notice"));
            //?} else {
            /*new Type<>(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "satellite_notice"), SatelliteNoticePayload.class);
            *///?}

    public static final StreamCodec<RegistryFriendlyByteBuf, SatelliteNoticePayload> STREAM_CODEC =
            StreamCodec.of(SatelliteNoticePayload::write, SatelliteNoticePayload::read);

    public static SatelliteNoticePayload expired(SatelliteType type) {
        return new SatelliteNoticePayload(EXPIRED, type.ordinal(), 0, -1, 0);
    }

    public static SatelliteNoticePayload launched(SatelliteType type, boolean refuel) {
        return new SatelliteNoticePayload(refuel ? REFUELLED : LAUNCHED, type.ordinal(), 0, -1, 0);
    }

    public static SatelliteNoticePayload meteor(int seconds, int distance, int direction) {
        return new SatelliteNoticePayload(METEOR, SatelliteType.WATCH.ordinal(), seconds, distance, direction);
    }

    static void write(FriendlyByteBuf buf, SatelliteNoticePayload p) {
        buf.writeVarInt(p.kind);
        buf.writeVarInt(p.satellite);
        buf.writeVarInt(p.value);
        buf.writeInt(p.distance);
        buf.writeVarInt(p.direction);
    }

    static SatelliteNoticePayload read(FriendlyByteBuf buf) {
        return new SatelliteNoticePayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readInt(),
                buf.readVarInt());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
