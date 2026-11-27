package za.co.neroland.nerospace.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerospace.NerospaceCommon;

/**
 * Client (Suit Panel) → server: switch one installed module on or off. {@code piece} is a {@code SuitPiece} ordinal,
 * {@code index} the module's position in that worn piece's loadout. Toggling only, never installing; the server
 * ignores out-of-range values. Wire format: VarInt piece, VarInt index, boolean on.
 *
 * <p><b>Privacy (POPIA/GDPR):</b> two small ints and a flag. No identity.</p>
 */
public record SuitTogglePayload(int piece, int index, boolean on) implements CustomPacketPayload {

    public static final Type<SuitTogglePayload> TYPE =
            //? if >=1.20.5 {
            new Type<>(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "suit_toggle"));
            //?} else {
            /*new Type<>(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "suit_toggle"), SuitTogglePayload.class);
            *///?}

    public static final StreamCodec<RegistryFriendlyByteBuf, SuitTogglePayload> STREAM_CODEC =
            StreamCodec.of((buf, p) -> {
                buf.writeVarInt(p.piece);
                buf.writeVarInt(p.index);
                buf.writeBoolean(p.on);
            }, buf -> new SuitTogglePayload(buf.readVarInt(), buf.readVarInt(), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
