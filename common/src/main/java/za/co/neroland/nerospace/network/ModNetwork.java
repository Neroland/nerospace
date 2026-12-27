package za.co.neroland.nerospace.network;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerospace.platform.Services;

/**
 * Cross-loader networking registry. Subsystems declare their payloads here once (type + stream codec +
 * handler); each loader iterates these lists and wires them to its own networking API (NeoForge
 * {@code PayloadRegistrar} during {@code RegisterPayloadHandlersEvent}; Fabric
 * {@code PayloadTypeRegistry.clientboundPlay()/serverboundPlay()} + {@code Server|ClientPlayNetworking}
 * receivers). Sending goes through the {@link Services#NETWORK} seam.
 *
 * <p><b>Client-safety contract.</b> A clientbound {@link Clientbound#handler()} runs on the physical
 * client; register it from client-reachable code only and do not let its method statically load a
 * client-only class on a dedicated server before the handler actually runs. (No payloads are registered
 * yet — the consuming subsystems — oxygen field, meteors, pipe modes — add theirs here as they are ported.)</p>
 */
public final class ModNetwork {

    /** A server → client payload + the client-side handler that consumes it. */
    public record Clientbound<T extends CustomPacketPayload>(
            CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            Consumer<T> handler) {
    }

    /** A client → server payload + the server-side handler (with the sending player). */
    public record Serverbound<T extends CustomPacketPayload>(
            CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            BiConsumer<T, ServerPlayer> handler) {
    }

    /**
     * Wire-format version of every Nerospace payload, announced to the loader's channel negotiation (NeoForge
     * payload registrar version, Forge channel protocol version). <b>Bump it whenever any payload's encoding
     * changes</b> (field added, removed, reordered or retyped). A client and server on different values are then
     * refused at login with the loader's "channel version mismatch" screen instead of joining and failing to
     * decode a packet mid-game. MC-NEROSPACE-13: a 2.1 client on a 2.0 server joined (both announced "1")
     * and died decoding {@code nerospace:station_sync}, whose rows gained a relation byte in 2.1.
     * 1 = up to 2.1.0-beta.1, 2 = from the release after it.
     * 3 = the Pathfinder Suit payloads (suit_status, suit_toggle, suit_input, suit_pulse, suit_scan).
     * 4 = suit_status carries the Rad Gauge reading (2.23.0).
     * 5 = the Ground Station view and satellite notices (2.24.0).
     */
    public static final int PROTOCOL_VERSION = 5;

    private static final List<Clientbound<?>> CLIENTBOUND = new ArrayList<>();
    private static final List<Serverbound<?>> SERVERBOUND = new ArrayList<>();

    private ModNetwork() {
    }

    public static <T extends CustomPacketPayload> void clientbound(
            CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, Consumer<T> handler) {
        CLIENTBOUND.add(new Clientbound<>(type, codec, handler));
    }

    public static <T extends CustomPacketPayload> void serverbound(
            CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) {
        SERVERBOUND.add(new Serverbound<>(type, codec, handler));
    }

    public static List<Clientbound<?>> clientbound() {
        return CLIENTBOUND;
    }

    public static List<Serverbound<?>> serverbound() {
        return SERVERBOUND;
    }

    /** Server → one client. */
    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        Services.NETWORK.sendToPlayer(player, payload);
    }

    /** Client → server (call only on the physical client). */
    public static void sendToServer(CustomPacketPayload payload) {
        Services.NETWORK.sendToServer(payload);
    }

    /** Called from common init so the payload lists are populated before each loader registers them. */
    public static void init() {
        // Meteor Tracker: server → tracker-holders nearest-site snapshot. The handler runs only on the
        // physical client; ClientMeteorTracker is a pure data holder (no client-only imports), so the
        // method reference is safe to register from common code.
        clientbound(MeteorSyncPayload.TYPE, MeteorSyncPayload.STREAM_CODEC,
                za.co.neroland.nerospace.client.ClientMeteorTracker::accept);
        // Oxygen field: server → nearby clients range-limited concentration snapshot for the visual layers.
        clientbound(OxygenFieldSyncPayload.TYPE, OxygenFieldSyncPayload.STREAM_CODEC,
                za.co.neroland.nerospace.client.ClientOxygenField::accept);
        // Founded-station names: server → a player opening a rocket, so the "Dock:" cycler shows real names.
        clientbound(StationSyncPayload.TYPE, StationSyncPayload.STREAM_CODEC,
                za.co.neroland.nerospace.client.ClientStations::accept);
        // Free docks: server → a player opening a rocket's console, the hand-built rings that rocket may pick.
        clientbound(FreeDockSyncPayload.TYPE, FreeDockSyncPayload.STREAM_CODEC,
                za.co.neroland.nerospace.client.ClientStations::acceptFreeDocks);
        // Landing-node labels: server → a player opening a rocket, so the planet card names the chosen pad.
        clientbound(PadSyncPayload.TYPE, PadSyncPayload.STREAM_CODEC,
                za.co.neroland.nerospace.client.ClientPads::accept);
        // Cargo Pad: server → the viewer of one open pad menu, the destination labels they may pick from.
        clientbound(CargoPadSyncPayload.TYPE, CargoPadSyncPayload.STREAM_CODEC,
                za.co.neroland.nerospace.client.ClientCargoPads::accept);
        // Planet clock + weather: server → the player's client, render-only (sky, HUD dial). Pure data holders.
        clientbound(PlanetClockPayload.TYPE, PlanetClockPayload.STREAM_CODEC,
                za.co.neroland.nerospace.client.ClientPlanetClock::accept);
        clientbound(PlanetWeatherPayload.TYPE, PlanetWeatherPayload.STREAM_CODEC,
                za.co.neroland.nerospace.client.ClientPlanetWeather::accept);
        // Station Charter: client (naming screen) → server, founds the named station without teleporting.
        serverbound(FoundStationPayload.TYPE, FoundStationPayload.STREAM_CODEC,
                (payload, player) -> za.co.neroland.nerospace.item.StationCharterItem.foundFromUi(player, payload.name(),
                        payload.claimHere(), payload.buildStarter()));
        // Station Core rename: client (rename screen) → server, renames the station by slot.
        serverbound(RenameStationPayload.TYPE, RenameStationPayload.STREAM_CODEC,
                (payload, player) -> za.co.neroland.nerospace.item.StationCharterItem.renameStation(
                        player, payload.slot(), payload.name()));
        // Station Console: server -> the console viewer (UUIDs only to canUse viewers; names resolved client-side).
        clientbound(StationConsoleSyncPayload.TYPE, StationConsoleSyncPayload.STREAM_CODEC,
                za.co.neroland.nerospace.client.ClientStationConsole::accept);
        // Station Console: client -> server, add an online player (picked from the tab list) as a member.
        serverbound(StationMemberPayload.TYPE, StationMemberPayload.STREAM_CODEC,
                (payload, player) -> za.co.neroland.nerospace.menu.StationConsoleMenu.addMember(
                        player, payload.slot(), payload.uuid()));
        // Pathfinder Suit: server -> the wearer, live chest readings for the HUD (render-only, pure data holder).
        clientbound(SuitStatusPayload.TYPE, SuitStatusPayload.STREAM_CODEC,
                za.co.neroland.nerospace.client.ClientSuit::accept);
        // Pathfinder Suit: server -> the wearer only, the ores one Survey Scanner pulse marked (positions + colours,
        // at most 24). ClientScanMarks is a pure hand-off; the client outlines them for the marking window.
        clientbound(SuitScanPayload.TYPE, SuitScanPayload.STREAM_CODEC,
                za.co.neroland.nerospace.client.ClientScanMarks::accept);
        // Ground Station: server -> the viewer only, what the open screen shows (their own satellites and dishes).
        clientbound(GroundStationViewPayload.TYPE, GroundStationViewPayload.STREAM_CODEC,
                za.co.neroland.nerospace.client.ClientGroundStation::accept);
        // Satellites: server -> the owner only, one short on-screen notice (launched, ran out, meteor on its way).
        clientbound(SatelliteNoticePayload.TYPE, SatelliteNoticePayload.STREAM_CODEC,
                za.co.neroland.nerospace.client.ClientSatelliteNotices::accept);
        // Pathfinder Suit: client -> server held flight inputs, module toggles and the scanner pulse. Rate limited,
        // then forwarded to suit.SuitControl, which owns every rule.
        serverbound(SuitInputPayload.TYPE, SuitInputPayload.STREAM_CODEC, SuitPayloadGate::input);
        serverbound(SuitTogglePayload.TYPE, SuitTogglePayload.STREAM_CODEC, SuitPayloadGate::toggle);
        serverbound(SuitPulsePayload.TYPE, SuitPulsePayload.STREAM_CODEC, SuitPayloadGate::pulse);
    }
}
