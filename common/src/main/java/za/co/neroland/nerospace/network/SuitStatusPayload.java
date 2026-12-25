package za.co.neroland.nerospace.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerospace.NerospaceCommon;

/**
 * Server → the wearer's client: the worn chest's live suit readings for the HUD. Sent by
 * {@code suit.SuitStatusSync} at most every 5 ticks and only when a value changed. Render-only: the client never
 * decides flight or energy from it.
 *
 * <p>Wire format (all VarInt): energy FE, capacity FE, RCS mB, heat 0..255, flight mode ordinal
 * ({@code SuitFlightMath.Mode}), flags ({@link #FLAG_SUIT} / {@link #FLAG_BREACHED} / {@link #FLAG_GROUNDED} /
 * {@link #FLAG_GAUGE} / {@link #FLAG_SHADED}), local gravity in hundredths of overworld gravity (may be negative
 * under a Gravity Shard), the Rad Gauge reading on Neroland Core's 0..100 scale (0 without a gauge).</p>
 *
 * <p><b>Privacy (POPIA/GDPR):</b> numbers about the item only, sent to its wearer. No identity or position.</p>
 */
public record SuitStatusPayload(int energy, int capacity, int rcs, int heat, int mode, int flags, int gravity,
        int radiation) implements CustomPacketPayload {

    /** A suit chest is worn. 0 means the chest came off: the client clears its readout. */
    public static final int FLAG_SUIT = 1;
    /** The chest piece is breached (no flight, no passive modules). */
    public static final int FLAG_BREACHED = 2;
    /** The wearer stands on the ground. */
    public static final int FLAG_GROUNDED = 4;

    /** A switched-on Rad Gauge is fitted: {@link #radiation} is a reading. */
    public static final int FLAG_GAUGE = 8;
    /** Something solid stands between the wearer and the belt's sun. */
    public static final int FLAG_SHADED = 16;
    /** Mag Boots hold the wearer to the ground: gravity is normal for them. */
    public static final int FLAG_MAG = 32;

    public static final SuitStatusPayload NONE = new SuitStatusPayload(0, 0, 0, 0, 0, 0, 100, 0);

    public static final Type<SuitStatusPayload> TYPE =
            //? if >=1.20.5 {
            new Type<>(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "suit_status"));
            //?} else {
            /*new Type<>(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "suit_status"), SuitStatusPayload.class);
            *///?}

    public static final StreamCodec<RegistryFriendlyByteBuf, SuitStatusPayload> STREAM_CODEC =
            StreamCodec.of((buf, p) -> {
                buf.writeVarInt(p.energy);
                buf.writeVarInt(p.capacity);
                buf.writeVarInt(p.rcs);
                buf.writeVarInt(p.heat);
                buf.writeVarInt(p.mode);
                buf.writeVarInt(p.flags);
                buf.writeVarInt(p.gravity);
                buf.writeVarInt(p.radiation);
            }, buf -> new SuitStatusPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
