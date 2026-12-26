package za.co.neroland.nerospace.network;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerospace.NerospaceCommon;

/**
 * Server → the player with a Ground Station open: everything its screen shows, sent on open and whenever it changes
 * (looked at once a second). The client works nothing out by itself.
 *
 * <p>Every list is length-checked on both sides; a longer one is refused.</p>
 *
 * <p><b>Privacy (POPIA/GDPR):</b> the viewer's own satellites and dishes only, with no player id or name in it. The
 * client keeps it in memory while the screen is open.</p>
 *
 * @param worlds      the worlds this station can work on, as dimension ids; empty with {@code reason} set
 * @param world       the selected world's place in {@code worlds}
 * @param reason      why there is no world: 0 none, 1 no control room, 2 no sky
 * @param selected    the selected satellite's id, or 0
 * @param launch      a {@code SatelliteRules.Launch} ordinal
 */
public record GroundStationViewPayload(int containerId, List<String> worlds, int world, int reason, List<Row> rows,
        int selected, int launch, int fuelNeeded, int fuel, int limit, Optional<Survey> survey, Optional<Relay> relay,
        Optional<Watch> watch) implements CustomPacketPayload {

    public static final int REASON_NONE = 0;
    public static final int REASON_CONTROL_ROOM = 1;
    public static final int REASON_NO_SKY = 2;

    public static final int MAX_WORLDS = 64;
    public static final int MAX_ROWS = 6;
    public static final int MAX_DISHES = 7;
    /** (2 x 16 + 1) squared. */
    public static final int MAX_CELLS = 1089;

    /** One satellite of the viewer's. */
    public record Row(int id, int type, int minutesLeft) {
    }

    /** The surveyed square, row by row from the north west corner; -1 is a chunk nobody has looked at. */
    public record Survey(int centreX, int centreZ, int radius, int known, List<Integer> counts) {
    }

    /** The relay's last tick, and the viewer's dishes in this world. */
    public record Relay(int uplinks, int receivers, int sent, int received, List<Dish> dishes) {
    }

    /** One dish; {@code loss} is its best link's loss in percent, or -1 with nothing in reach. */
    public record Dish(boolean uplink, boolean loaded, BlockPos pos, int loss) {
    }

    /** The next impact: {@code seconds} 0 when none is on its way, -1 where none ever falls; {@code distance} -1 from another world. */
    public record Watch(int seconds, BlockPos pos, int distance, int direction) {
    }

    public static final Type<GroundStationViewPayload> TYPE =
            //? if >=1.20.5 {
            new Type<>(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "ground_station_view"));
            //?} else {
            /*new Type<>(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "ground_station_view"), GroundStationViewPayload.class);
            *///?}

    public static final StreamCodec<RegistryFriendlyByteBuf, GroundStationViewPayload> STREAM_CODEC =
            StreamCodec.of(GroundStationViewPayload::write, GroundStationViewPayload::read);

    static void write(FriendlyByteBuf buf, GroundStationViewPayload p) {
        buf.writeVarInt(p.containerId);
        size(buf, p.worlds.size(), MAX_WORLDS);
        p.worlds.forEach(world -> buf.writeUtf(world, 256));
        buf.writeVarInt(p.world);
        buf.writeVarInt(p.reason);
        size(buf, p.rows.size(), MAX_ROWS);
        for (Row row : p.rows) {
            buf.writeVarInt(row.id);
            buf.writeVarInt(row.type);
            buf.writeVarInt(row.minutesLeft);
        }
        buf.writeVarInt(p.selected);
        buf.writeVarInt(p.launch);
        buf.writeVarInt(p.fuelNeeded);
        buf.writeVarInt(p.fuel);
        buf.writeVarInt(p.limit);
        buf.writeBoolean(p.survey.isPresent());
        p.survey.ifPresent(s -> {
            buf.writeInt(s.centreX);
            buf.writeInt(s.centreZ);
            buf.writeVarInt(s.radius);
            buf.writeVarInt(s.known);
            size(buf, s.counts.size(), MAX_CELLS);
            s.counts.forEach(count -> buf.writeVarInt(count + 1));
        });
        buf.writeBoolean(p.relay.isPresent());
        p.relay.ifPresent(r -> {
            buf.writeVarInt(r.uplinks);
            buf.writeVarInt(r.receivers);
            buf.writeVarInt(r.sent);
            buf.writeVarInt(r.received);
            size(buf, r.dishes.size(), MAX_DISHES);
            for (Dish dish : r.dishes) {
                buf.writeBoolean(dish.uplink);
                buf.writeBoolean(dish.loaded);
                buf.writeLong(dish.pos.asLong());
                buf.writeInt(dish.loss);
            }
        });
        buf.writeBoolean(p.watch.isPresent());
        p.watch.ifPresent(w -> {
            buf.writeVarInt(w.seconds);
            buf.writeLong(w.pos.asLong());
            buf.writeInt(w.distance);
            buf.writeVarInt(w.direction);
        });
    }

    static GroundStationViewPayload read(FriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        List<String> worlds = new ArrayList<>();
        for (int i = size(buf, MAX_WORLDS); i > 0; i--) {
            worlds.add(buf.readUtf(256));
        }
        int world = buf.readVarInt();
        int reason = buf.readVarInt();
        List<Row> rows = new ArrayList<>();
        for (int i = size(buf, MAX_ROWS); i > 0; i--) {
            rows.add(new Row(buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));
        }
        int selected = buf.readVarInt();
        int launch = buf.readVarInt();
        int needed = buf.readVarInt();
        int fuel = buf.readVarInt();
        int limit = buf.readVarInt();
        Optional<Survey> survey = buf.readBoolean() ? Optional.of(readSurvey(buf)) : Optional.empty();
        Optional<Relay> relay = buf.readBoolean() ? Optional.of(readRelay(buf)) : Optional.empty();
        Optional<Watch> watch = buf.readBoolean() ? Optional.of(new Watch(buf.readVarInt(),
                BlockPos.of(buf.readLong()), buf.readInt(), buf.readVarInt())) : Optional.empty();
        return new GroundStationViewPayload(containerId, List.copyOf(worlds), world, reason, List.copyOf(rows),
                selected, launch, needed, fuel, limit, survey, relay, watch);
    }

    private static Survey readSurvey(FriendlyByteBuf buf) {
        int x = buf.readInt();
        int z = buf.readInt();
        int radius = buf.readVarInt();
        int known = buf.readVarInt();
        int cells = size(buf, MAX_CELLS);
        if (radius < 0 || radius > 16 || cells != (2 * radius + 1) * (2 * radius + 1)) {
            throw new IllegalArgumentException("ground_station_view: a survey of the wrong size");
        }
        List<Integer> counts = new ArrayList<>(cells);
        for (int i = 0; i < cells; i++) {
            counts.add(buf.readVarInt() - 1);
        }
        return new Survey(x, z, radius, known, List.copyOf(counts));
    }

    private static Relay readRelay(FriendlyByteBuf buf) {
        int uplinks = buf.readVarInt();
        int receivers = buf.readVarInt();
        int sent = buf.readVarInt();
        int received = buf.readVarInt();
        List<Dish> dishes = new ArrayList<>();
        for (int i = size(buf, MAX_DISHES); i > 0; i--) {
            dishes.add(new Dish(buf.readBoolean(), buf.readBoolean(), BlockPos.of(buf.readLong()), buf.readInt()));
        }
        return new Relay(uplinks, receivers, sent, received, List.copyOf(dishes));
    }

    private static void size(FriendlyByteBuf buf, int size, int max) {
        if (size > max) {
            throw new IllegalArgumentException("ground_station_view: " + size + " entries, at most " + max);
        }
        buf.writeVarInt(size);
    }

    private static int size(FriendlyByteBuf buf, int max) {
        int size = buf.readVarInt();
        if (size < 0 || size > max) {
            throw new IllegalArgumentException("ground_station_view: " + size + " entries, at most " + max);
        }
        return size;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
