package za.co.neroland.nerospace.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerospace.NerospaceCommon;

/**
 * Client (Suit Panel) → server: fire the helmet's Survey Scanner. No fields; the server checks the module is fitted,
 * on, charged and off cooldown. Wire format: empty.
 */
public record SuitPulsePayload() implements CustomPacketPayload {

    public static final SuitPulsePayload INSTANCE = new SuitPulsePayload();

    public static final Type<SuitPulsePayload> TYPE =
            //? if >=1.20.5 {
            new Type<>(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "suit_pulse"));
            //?} else {
            /*new Type<>(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "suit_pulse"), SuitPulsePayload.class);
            *///?}

    public static final StreamCodec<RegistryFriendlyByteBuf, SuitPulsePayload> STREAM_CODEC =
            StreamCodec.of((buf, p) -> {
            }, buf -> INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
