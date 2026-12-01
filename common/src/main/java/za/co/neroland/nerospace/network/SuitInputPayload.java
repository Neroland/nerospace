package za.co.neroland.nerospace.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerospace.NerospaceCommon;

/**
 * Client → server: the held suit-flight inputs as a bitmask ({@code SuitControl.INPUT_*}), sent only while a
 * Jump-Jet or Flight Harness is worn and only when the mask changes. The server masks unknown bits and decides
 * everything else. Wire format: one VarInt.
 *
 * <p><b>Privacy (POPIA/GDPR):</b> a bitmask of held keys. No identity, no typed text.</p>
 */
public record SuitInputPayload(int flags) implements CustomPacketPayload {

    public static final Type<SuitInputPayload> TYPE =
            //? if >=1.20.5 {
            new Type<>(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "suit_input"));
            //?} else {
            /*new Type<>(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "suit_input"), SuitInputPayload.class);
            *///?}

    public static final StreamCodec<RegistryFriendlyByteBuf, SuitInputPayload> STREAM_CODEC =
            StreamCodec.of((buf, p) -> buf.writeVarInt(p.flags), buf -> new SuitInputPayload(buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
