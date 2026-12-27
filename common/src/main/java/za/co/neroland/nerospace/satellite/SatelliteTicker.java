package za.co.neroland.nerospace.satellite;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.link.LinkAlert;
import za.co.neroland.nerolandcore.map.MapAlert;
import za.co.neroland.nerolandcore.map.MapAlerts;
import za.co.neroland.nerolandcore.map.MapEvents;
import za.co.neroland.nerolandcore.map.MapLabel;
import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.link.NerospaceLinkEvents;
import za.co.neroland.nerospace.map.NerospaceMapLayers;
import za.co.neroland.nerospace.network.ModNetwork;
import za.co.neroland.nerospace.network.SatelliteNoticePayload;
import za.co.neroland.nerospace.telemetry.NerospaceTelemetry;

/**
 * Runs every satellite once per server tick, from the same place the cargo flights tick. Nothing here loads a chunk,
 * and it costs one map check while nobody has a satellite.
 */
public final class SatelliteTicker {

    private static final int SECOND = 20;
    private static final String METEOR_ALERT = "meteor_watch";

    /** What one player's relay did over one world in the last tick. Memory only. */
    public record RelayReadout(long sent, long received, int links, long tick) {
        public static final RelayReadout NONE = new RelayReadout(0L, 0L, 0, Long.MIN_VALUE);
    }

    private record Group(String dim, String owner) {
    }

    private static final Map<Group, RelayReadout> READOUTS = new HashMap<>();
    private static WeakReference<MinecraftServer> running = new WeakReference<>(null);
    private static long tick;
    private static boolean reported;

    private SatelliteTicker() {
    }

    public static void tick(MinecraftServer server) {
        if (running.get() != server) {
            running = new WeakReference<>(server);
            READOUTS.clear();
            reported = false;
        }
        tick++;
        SatelliteRegistry registry = SatelliteRegistry.get(server);
        if (!registry.hasSatellites()) {
            return;
        }
        try {
            long now = server.overworld().getGameTime();
            boolean second = tick % SECOND == 0;
            if (second) {
                for (SatelliteRecord gone : registry.sweep(now)) {
                    notifyOwner(server, gone.owner(), SatelliteNoticePayload.expired(gone.type()));
                    NerospaceLinkEvents.satelliteBurnedUp(uuid(gone.owner()), gone.type(), gone.dim());
                }
            }
            if (!NerospaceConfig.satellitesEnabled()) {
                return;
            }
            relay(server, registry, now, second);
            if (second) {
                survey(server, registry);
            }
        } catch (RuntimeException e) {
            // A satellite must never stop the server. Reported once per server; no ids, no places.
            if (!reported) {
                reported = true;
                NerospaceCommon.LOGGER.warn("[Nerospace] A satellite tick failed; it will be tried again.", e);
                NerospaceTelemetry.captureHandledException(e, "satellites", "tick");
            }
        }
    }

    // --- Survey ------------------------------------------------------------------------------

    private static void survey(MinecraftServer server, SatelliteRegistry registry) {
        int radius = NerospaceConfig.surveyRadiusChunks();
        SurveyStore store = null;
        for (SatelliteRecord satellite : registry.all()) {
            if (satellite.type() != SatelliteType.SURVEY) {
                continue;
            }
            ServerLevel level = level(server, satellite.dim());
            if (level == null) {
                continue;
            }
            if (store == null) {
                store = SurveyStore.get(server);
            }
            ServerPlayer owner = player(server, satellite.owner());
            int cursor = satellite.cursor();
            int budget = NerospaceConfig.surveyChunksPerSecond();
            for (int looks = 0; looks < SurveyRules.MAX_LOOKS && budget > 0; looks++) {
                int[] cell = SurveyRules.cell(cursor, radius);
                int x = satellite.centreX() + cell[0];
                int z = satellite.centreZ() + cell[1];
                boolean wanted = SurveyRules.firstPass(cursor, radius)
                        || store.count(satellite.dim(), x, z) == SurveyStore.UNKNOWN;
                LevelChunk chunk = wanted ? level.getChunkSource().getChunkNow(x, z) : null;
                if (chunk != null) {
                    store.record(satellite.dim(), x, z, countOres(chunk));
                    budget--;
                    if (owner != null) {
                        MapEvents.fireMeasured(owner.getUUID(), NerospaceMapLayers.SURVEY_FIELD, level.dimension(), x,
                                z, 0);
                    }
                }
                cursor = SurveyRules.advance(cursor, radius);
            }
            if (cursor != satellite.cursor()) {
                registry.update(satellite.withCursor(cursor));
            }
        }
    }

    /** The ore blocks in one chunk, read from the sections' own tallies. */
    private static int countOres(LevelChunk chunk) {
        int[] found = new int[1];
        for (LevelChunkSection section : chunk.getSections()) {
            if (!section.hasOnlyAir() && section.maybeHas(state -> state.is(SatelliteContent.SURVEY_ORES))) {
                section.getStates().count((state, amount) -> {
                    if (state.is(SatelliteContent.SURVEY_ORES)) {
                        found[0] += amount;
                    }
                });
            }
        }
        return found[0];
    }

    // --- Relay -------------------------------------------------------------------------------

    private static void relay(MinecraftServer server, SatelliteRegistry registry, long now, boolean second) {
        Map<Group, Integer> live = new LinkedHashMap<>();
        for (SatelliteRecord satellite : registry.all()) {
            if (satellite.type() == SatelliteType.RELAY && satellite.liveAt(now)) {
                live.merge(new Group(satellite.dim(), satellite.owner()), 1, Integer::sum);
            }
        }
        if (second) {
            READOUTS.keySet().removeIf(group -> !live.containsKey(group));
        }
        if (live.isEmpty()) {
            return;
        }
        List<DishRecord> dishes = registry.dishes();
        live.forEach((group, relays) -> {
            ServerLevel level = level(server, group.dim());
            READOUTS.put(group, level == null ? RelayReadout.NONE
                    : relay(level, registry, group, dishes, (long) relays * NerospaceConfig.relayMaxPerTick()));
        });
    }

    private static RelayReadout relay(ServerLevel level, SatelliteRegistry registry, Group group,
            List<DishRecord> dishes, long cap) {
        List<RelayDishBlockEntity> up = new ArrayList<>();
        List<RelayDishBlockEntity> down = new ArrayList<>();
        for (DishRecord dish : dishes) {
            if (!dish.dim().equals(group.dim()) || !dish.owner().equals(group.owner())) {
                continue;
            }
            LevelChunk chunk = level.getChunkSource().getChunkNow(dish.pos().getX() >> 4, dish.pos().getZ() >> 4);
            if (chunk == null) {
                continue;
            }
            if (!(chunk.getBlockState(dish.pos()).getBlock() instanceof RelayDishBlock block)
                    || block.isUplink() != dish.uplink()) {
                registry.removeDish(dish.dim(), dish.pos()); // the dish went without telling us
            } else if (level.getBlockEntity(dish.pos()) instanceof RelayDishBlockEntity entity) {
                (dish.uplink() ? up : down).add(entity);
            }
        }
        if (up.isEmpty() || down.isEmpty()) {
            return new RelayReadout(0L, 0L, 0, tick);
        }
        long[] available = new long[up.size()];
        long[] room = new long[down.size()];
        int[][] loss = new int[up.size()][down.size()];
        int links = 0;
        for (int u = 0; u < available.length; u++) {
            available[u] = up.get(u).stored();
            for (int d = 0; d < room.length; d++) {
                loss[u][d] = loss(up.get(u).getBlockPos(), down.get(d).getBlockPos());
                links += loss[u][d] >= 0 ? 1 : 0;
            }
        }
        for (int d = 0; d < room.length; d++) {
            room[d] = down.get(d).room();
        }
        long gameTime = level.getGameTime();
        long sent = 0L;
        long received = 0L;
        for (RelayRules.Transfer transfer : RelayRules.share(available, room, loss, cap, tick)) {
            up.get(transfer.from()).send(transfer.sent(), gameTime);
            down.get(transfer.to()).receive(transfer.received(), gameTime);
            sent += transfer.sent();
            received += transfer.received();
        }
        return new RelayReadout(sent, received, links, tick);
    }

    /** What a link between these two dishes loses, or {@link RelayRules#OUT_OF_RANGE}. */
    public static int loss(BlockPos from, BlockPos to) {
        return RelayRules.lossPercent(Math.sqrt(from.distSqr(to)), NerospaceConfig.relayRange(),
                NerospaceConfig.relayBaseLossPercent(), NerospaceConfig.relayLossPercentPer100Blocks());
    }

    /** What the player's relay over {@code dim} did in the last tick. */
    public static RelayReadout readout(String dim, UUID owner) {
        return READOUTS.getOrDefault(new Group(dim, owner.toString()), RelayReadout.NONE);
    }

    // --- Watch -------------------------------------------------------------------------------

    /** Ticks by which this world's next impact site is picked early: 0 with no watch satellite over it. */
    public static int meteorLead(ServerLevel level) {
        int lead = WatchRules.extraLead(NerospaceConfig.watchWarningSeconds());
        return lead > 0 && !watching(level).isEmpty() ? lead : 0;
    }

    private static List<SatelliteRecord> watching(ServerLevel level) {
        MinecraftServer server = level.getServer();
        SatelliteRegistry registry = SatelliteRegistry.get(server);
        return registry.hasSatellites() && NerospaceConfig.satellitesEnabled()
                ? registry.liveOver(SatelliteType.WATCH, SatelliteRegistry.dimId(level.dimension()),
                        server.overworld().getGameTime())
                : List.of();
    }

    /** A site was picked: each owner of a watch satellite over this world hears of it, and nobody else does. */
    public static void meteorForeseen(ServerLevel level, BlockPos site, int ticks) {
        Set<String> owners = new LinkedHashSet<>();
        for (SatelliteRecord satellite : watching(level)) {
            owners.add(satellite.owner());
        }
        for (String id : owners) {
            ServerPlayer owner = player(level.getServer(), id);
            if (owner == null) {
                continue;
            }
            int seconds = Math.max(1, ticks / SECOND);
            boolean here = owner.level() == level;
            double dx = site.getX() - owner.getX();
            double dz = site.getZ() - owner.getZ();
            ModNetwork.sendToPlayer(owner, SatelliteNoticePayload.meteor(seconds,
                    here ? (int) Math.sqrt(dx * dx + dz * dz) : -1, WatchRules.direction(dx, dz)));
            MapAlerts.raise(owner.getUUID(), MapAlert.of(METEOR_ALERT, NerospaceCommon.MOD_ID,
                    LinkAlert.Severity.WARN, level.dimension(), site, seconds + 10)
                    .withLabel(MapLabel.translatable("map.alert.nerospace.meteor_watch")));
        }
    }

    // --- Helpers -----------------------------------------------------------------------------

    /** Drops what this class remembers about a player (erasure). */
    public static void forgetPlayer(UUID player) {
        READOUTS.keySet().removeIf(group -> group.owner().equals(player.toString()));
        MapAlerts.clear(player, NerospaceCommon.MOD_ID, METEOR_ALERT);
    }

    private static void notifyOwner(MinecraftServer server, String owner, SatelliteNoticePayload notice) {
        ServerPlayer player = player(server, owner);
        if (player != null) {
            ModNetwork.sendToPlayer(player, notice);
        }
    }

    @Nullable
    private static ServerPlayer player(MinecraftServer server, String owner) {
        UUID id = uuid(owner);
        return id == null ? null : server.getPlayerList().getPlayer(id);
    }

    @Nullable
    private static UUID uuid(String owner) {
        try {
            return UUID.fromString(owner);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Nullable
    static ServerLevel level(MinecraftServer server, String dim) {
        Identifier id = Identifier.tryParse(dim);
        ResourceKey<Level> key = id == null ? null : ResourceKey.create(Registries.DIMENSION, id);
        return key == null ? null : server.getLevel(key);
    }
}
