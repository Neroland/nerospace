package za.co.neroland.nerospace.network;

import java.util.List;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.suit.SuitScanMarks;

/**
 * Server → the wearer's client: the ores one Survey Scanner pulse marked, so the client can outline them for
 * {@link SuitScanMarks#MARK_TICKS}. Sent once per pulse, to the player who fired it only.
 *
 * <p>Wire format: VarInt count (at most {@link SuitScanMarks#MAX_MARKS}), then per mark a packed block position
 * (long, {@code BlockPos.asLong}) and an outline colour (int, 0xRRGGBB). A count above the cap is refused.</p>
 *
 * <p><b>Privacy (POPIA/GDPR):</b> positions of world-generated ore near the wearer only; no player identity. The
 * client keeps them in memory for the marking window and drops them after it, on a level change or on leaving.
 * Nothing is logged or saved on either side.</p>
 */
public record SuitScanPayload(long[] positions, int[] colours) implements CustomPacketPayload {

    public static final Type<SuitScanPayload> TYPE =
            //? if >=1.20.5 {
            new Type<>(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "suit_scan"));
            //?} else {
            /*new Type<>(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "suit_scan"), SuitScanPayload.class);
            *///?}

    public static final StreamCodec<RegistryFriendlyByteBuf, SuitScanPayload> STREAM_CODEC =
            StreamCodec.of(SuitScanPayload::write, SuitScanPayload::read);

    /** Marks, nearest first, capped at {@link SuitScanMarks#MAX_MARKS}. A missing colour is sent as 0. */
    public static SuitScanPayload of(List<Long> positions, List<Integer> colours) {
        int n = Math.min(positions.size(), SuitScanMarks.MAX_MARKS);
        long[] pos = new long[n];
        int[] col = new int[n];
        for (int i = 0; i < n; i++) {
            pos[i] = positions.get(i);
            col[i] = i < colours.size() ? colours.get(i) & 0xFFFFFF : 0;
        }
        return new SuitScanPayload(pos, col);
    }

    public int size() {
        return this.positions.length;
    }

    static void write(FriendlyByteBuf buf, SuitScanPayload payload) {
        int n = Math.min(payload.positions.length, SuitScanMarks.MAX_MARKS);
        buf.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            buf.writeLong(payload.positions[i]);
            buf.writeInt(i < payload.colours.length ? payload.colours[i] & 0xFFFFFF : 0);
        }
    }

    static SuitScanPayload read(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        if (n < 0 || n > SuitScanMarks.MAX_MARKS) {
            throw new IllegalArgumentException("suit_scan: " + n + " marks, at most " + SuitScanMarks.MAX_MARKS);
        }
        long[] pos = new long[n];
        int[] col = new int[n];
        for (int i = 0; i < n; i++) {
            pos[i] = buf.readLong();
            col[i] = buf.readInt() & 0xFFFFFF;
        }
        return new SuitScanPayload(pos, col);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
