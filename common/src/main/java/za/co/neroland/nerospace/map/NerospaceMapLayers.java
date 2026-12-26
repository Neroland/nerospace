package za.co.neroland.nerospace.map;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

import za.co.neroland.nerolandcore.map.MapArea;
import za.co.neroland.nerolandcore.map.MapAreaStyle;
import za.co.neroland.nerolandcore.map.MapBody;
import za.co.neroland.nerolandcore.map.MapBodyLink;
import za.co.neroland.nerolandcore.map.MapBounds;
import za.co.neroland.nerolandcore.map.MapCard;
import za.co.neroland.nerolandcore.map.MapDimensionBadge;
import za.co.neroland.nerolandcore.map.MapFieldInfo;
import za.co.neroland.nerolandcore.map.MapFieldSink;
import za.co.neroland.nerolandcore.map.MapFlow;
import za.co.neroland.nerolandcore.map.MapLabel;
import za.co.neroland.nerolandcore.map.MapLayerInfo;
import za.co.neroland.nerolandcore.map.MapLayerProvider;
import za.co.neroland.nerolandcore.map.MapLayerRegistry;
import za.co.neroland.nerolandcore.map.MapLayerSink;
import za.co.neroland.nerolandcore.map.MapLine;
import za.co.neroland.nerolandcore.map.MapMarker;
import za.co.neroland.nerolandcore.map.MapRange;
import za.co.neroland.nerolandcore.map.MapScope;
import za.co.neroland.nerolandcore.map.MapSystem;
import za.co.neroland.nerolandcore.map.MapViewer;
import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.api.PlanetId;
import za.co.neroland.nerospace.registry.ModDimensions;
import za.co.neroland.nerospace.rocket.PadRegistry;
import za.co.neroland.nerospace.rocket.StationRegistry;
import za.co.neroland.nerospace.rocket.StationStructure;
import za.co.neroland.nerospace.world.OxygenManager;
import za.co.neroland.nerospace.route.PadRecord;

/**
 * Nerospace's layers for Neroland Core's map API (NeroMaps and the companion app draw them; Nerospace draws
 * nothing). One scope per layer:
 * <ul>
 *   <li>{@code stations} (MEMBERS): stations the viewer owns or is a member of. Same rule as the link
 *       module's station section ({@link #stationVisibleTo}); an unowned or anonymised station is nobody's.</li>
 *   <li>{@code launch_pads} (MEMBERS): cargo pads the viewer owns or is on the access list of, anywhere.</li>
 *   <li>{@code pads_nearby} (PROXIMITY, 64): other players' public cargo pads and unowned pads/launch-pad
 *       nodes, only within 64 blocks of the online viewer's own position. No name and no owner on them: the
 *       public flag is permission to land, not consent to be advertised.</li>
 *   <li>{@code rockets} (PROXIMITY, 64): landed, empty rockets among the loaded entities near the viewer. A
 *       crewed, launching or descending rocket is a player position and is never drawn.</li>
 *   <li>{@code terraform_regions} (PROXIMITY, 64): the reach of a terraformer as a chunk area. The machine
 *       centre is never drawn as a marker.</li>
 *   <li>{@code habitats} (PROXIMITY, 64; 2.4.0): alien village cores in the loaded chunks near the online viewer,
 *       in the viewer's dimension (so Europa's under-ice habitats appear once the player is actually there).
 *       Position and culture only; no owner, no reputation, nothing stored.</li>
 * </ul>
 * <ul>
 *   <li>{@code cargo_routes} (OWNER; 2.12.0): the viewer's own cargo routes whose two ends stand in the same world,
 *       as a directed line from pad to pad, flowing, idle or stalled ({@link RouteFlowRule}). A route between
 *       worlds is a link on the system chart instead.</li>
 * </ul>
 * Dimension badges: one per world the viewer has visited (their own visit record), for the star chart.
 *
 * <p><b>Core 1.27.0 answers (2.12.0).</b> {@link #ranges}: the online viewer's own oxygen range on an airless world
 * ({@link OxygenReach}), with up to four places to breathe they may already see. {@link #system}: the
 * {@link StarChart}, with {@code visited} from the viewer's own visit record, their own and member stations as
 * station bodies, and their own cross-world cargo routes as links. {@link #fields}: {@code nerospace:terraform},
 * the terraform stage per chunk ({@link TerraformStageField}), the same for every viewer. Station markers carry a
 * card pointing at the link module's {@code stations} section for that one station, without its member list.</p>
 *
 * <p>POPIA/GDPR: no marker id, label, detail or colour carries a player's name, UUID or online state. A
 * station's or pad's own name appears only to the viewer entitled to that station or pad.</p>
 */
public final class NerospaceMapLayers implements MapLayerProvider {

    public static final Identifier STATIONS = id("stations");
    public static final Identifier LAUNCH_PADS = id("launch_pads");
    public static final Identifier PADS_NEARBY = id("pads_nearby");
    public static final Identifier ROCKETS = id("rockets");
    public static final Identifier TERRAFORM_REGIONS = id("terraform_regions");
    /** 2.4.0: village cores near the viewer. */
    public static final Identifier HABITATS = id("habitats");
    /** 2.12.0: the viewer's own same-world cargo routes, as lines. */
    public static final Identifier CARGO_ROUTES = id("cargo_routes");

    /** 2.12.0: the oxygen range id. */
    public static final Identifier OXYGEN_RANGE = id("oxygen");
    /** 2.12.0: the terraform stage field id. */
    public static final Identifier TERRAFORM_FIELD = id("terraform");
    /** Ore blocks per chunk, as Survey Satellites counted them. A map shows a player only chunks they have surveyed. */
    public static final Identifier SURVEY_FIELD = id("survey_ores");
    private static final int SURVEY_MAX = 512;

    /** The link module and section a station marker's card shows (2.12.0). */
    static final String CARD_MODULE = NerospaceCommon.MOD_ID;
    static final String CARD_SECTION = "stations";
    /** The stations section's one-station parameter, and the parameter that leaves the member list out. */
    static final String CARD_PARAM_STATION = "station";
    static final String CARD_PARAM_MEMBERS = "members";
    static final String CARD_MEMBERS_OMIT = "omit";

    private static final int ROUTE_FLOWING = 0xFF56B4E9;
    private static final int ROUTE_IDLE = 0xFF8899AA;
    private static final int ROUTE_STALLED = 0xFFE69F00;
    private static final int OXYGEN_RING = 0xFF56B4E9;

    /** Proximity radius for player-built things (rule G4). */
    static final int NEAR = MapLayerInfo.BUILT_PROXIMITY;

    private static final int TERRAFORM_FILL = 0x33009E73;
    private static final int TERRAFORM_BORDER = 0xCC009E73;

    private static final List<MapLayerInfo> LAYERS = List.of(
            MapLayerInfo.of(STATIONS, "map.layer.nerospace.stations", id("station"), MapScope.MEMBERS),
            MapLayerInfo.of(LAUNCH_PADS, "map.layer.nerospace.launch_pads", id("launch_pad"), MapScope.MEMBERS),
            MapLayerInfo.proximityBuilt(PADS_NEARBY, "map.layer.nerospace.pads_nearby", id("launch_pad")),
            MapLayerInfo.proximityBuilt(ROCKETS, "map.layer.nerospace.rockets", id("rocket")),
            MapLayerInfo.proximityBuilt(TERRAFORM_REGIONS, "map.layer.nerospace.terraform_regions",
                    id("terraform_region")),
            MapLayerInfo.proximityBuilt(HABITATS, "map.layer.nerospace.habitats", id("habitat")),
            MapLayerInfo.of(CARGO_ROUTES, "map.layer.nerospace.cargo_routes", id("cargo_route"), MapScope.OWNER));

    private static final List<MapFieldInfo> FIELDS = List.of(
            MapFieldInfo.of(TERRAFORM_FIELD, "map.field.nerospace.terraform", 0.0F,
                    (float) TerraformStageField.MAX_STAGE, MapFieldInfo.Ramp.GROWTH)
                    .withUnit("map.field.nerospace.terraform.unit"),
            MapFieldInfo.of(SURVEY_FIELD, "map.field.nerospace.survey_ores", 0.0F, SURVEY_MAX,
                    MapFieldInfo.Ramp.RESOURCE)
                    .withUnit("map.field.nerospace.survey_ores.unit").withMeasuredOnly(true));

    private final NerospaceMapSource source;

    public NerospaceMapLayers() {
        this(new ServerMapSource());
    }

    /** For tests: the same rules over a seeded source. */
    public NerospaceMapLayers(NerospaceMapSource source) {
        this.source = source;
    }

    /** Registers the provider with Core. A failure is logged and never takes the mod down. */
    public static void register() {
        try {
            MapLayerRegistry.register(new NerospaceMapLayers());
        } catch (RuntimeException e) {
            NerospaceCommon.LOGGER.warn("[Nerospace] map layers not registered: {}", e.getClass().getSimpleName());
        }
    }

    @Override
    public String modId() {
        return NerospaceCommon.MOD_ID;
    }

    @Override
    public List<MapLayerInfo> layers() {
        return LAYERS;
    }

    @Override
    public void query(MapViewer viewer, ResourceKey<Level> dimension, MapBounds bounds, MapLayerSink sink) {
        MinecraftServer server = viewer.server();
        String me = viewer.id().toString();
        stations(server, me, dimension, sink);
        ownPads(server, viewer.id(), dimension, sink);
        cargoRoutes(server, viewer.id(), dimension, sink);
        if (!viewer.online() || !viewer.dimension().map(dimension::equals).orElse(false)) {
            return; // every remaining layer is proximity: nothing for an offline viewer or another dimension
        }
        padsNearby(server, viewer, dimension, sink);
        rockets(server, viewer, dimension, sink);
        terraform(server, viewer, dimension, sink);
        habitats(server, viewer, dimension, sink);
    }

    @Override
    public List<MapDimensionBadge> dimensionBadges(MapViewer viewer) {
        Set<PlanetId> visited = this.source.visited(viewer.server(), viewer.id());
        List<MapDimensionBadge> out = new ArrayList<>();
        Identifier icon = Identifier.fromNamespaceAndPath("neromaps", "star_chart");
        for (PlanetId planet : visited) {
            if (out.size() == MapDimensionBadge.MAX_PER_PROVIDER) {
                break;
            }
            out.add(new MapDimensionBadge(id("visited/" + planet.id().getPath()), planet.dimension(), icon,
                    MapLabel.translatable("map.badge.nerospace.visited")));
        }
        return out;
    }

    // --- MEMBERS layers -------------------------------------------------------------------------

    private void stations(@Nullable MinecraftServer server, String me, ResourceKey<Level> dimension,
            MapLayerSink sink) {
        if (!ModDimensions.STATION_LEVEL.equals(dimension)) {
            return;
        }
        for (StationRegistry.StationEntry entry : this.source.stations(server)) {
            if (sink.isFull(STATIONS)) {
                return;
            }
            if (!stationVisibleTo(entry, me)) {
                continue;
            }
            MapLabel name = entry.name() == null || entry.name().isBlank()
                    ? MapLabel.translatable("map.marker.nerospace.station", Integer.toString(entry.slot()))
                    : MapLabel.literal(entry.name());
            sink.marker(MapMarker.builder("station." + entry.slot(), STATIONS, dimension, entry.center())
                    .label(name)
                    .detail(MapLabel.translatable(me.equals(entry.owner())
                            ? "map.detail.nerospace.yours" : "map.detail.nerospace.member"))
                    .card(stationCard(entry.slot()))
                    .build());
        }
    }

    private void ownPads(@Nullable MinecraftServer server, UUID me, ResourceKey<Level> dimension,
            MapLayerSink sink) {
        String dimId = PadRegistry.dimId(dimension);
        for (PadRecord pad : this.source.routePads(server)) {
            if (sink.isFull(LAUNCH_PADS)) {
                return;
            }
            if (!dimId.equals(pad.dim()) || !padListed(pad, me)) {
                continue;
            }
            MapLabel name = pad.name().isBlank()
                    ? MapLabel.translatable("map.marker.nerospace.cargo_pad")
                    : MapLabel.literal(pad.name());
            MapMarker.Builder marker = MapMarker.builder("pad." + pad.id(), LAUNCH_PADS, dimension, pad.pos())
                    .label(name)
                    .detail(MapLabel.translatable(pad.ownedBy(me)
                            ? "map.detail.nerospace.yours" : "map.detail.nerospace.access"));
            if (pad.isPublic()) {
                marker.detail(MapLabel.translatable("map.detail.nerospace.public_pad"));
            }
            sink.marker(marker.build());
        }
    }

    /**
     * The card on one of the viewer's station markers: the link module's {@code stations} section narrowed to this
     * slot (the section already answers only the requester's own and member stations), with the member list left
     * out. No actions: the module's only station action ({@code rename_station}) needs a name.
     */
    public static MapCard stationCard(int slot) {
        return MapCard.of(CARD_MODULE, CARD_SECTION)
                .withParam(CARD_PARAM_STATION, Integer.toString(slot))
                .withParam(CARD_PARAM_MEMBERS, CARD_MEMBERS_OMIT);
    }

    // --- OWNER layer: cargo routes as lines (2.12.0) --------------------------------------------

    private void cargoRoutes(@Nullable MinecraftServer server, UUID me, ResourceKey<Level> dimension,
            MapLayerSink sink) {
        for (NerospaceMapSource.RouteLeg leg : this.source.routeLegs(server, me)) {
            if (sink.isFull(CARGO_ROUTES)) {
                return;
            }
            if (!leg.ownedBy(me) || !dimension.equals(leg.fromDimension()) || !dimension.equals(leg.toDimension())) {
                continue; // someone else's route, or one between worlds (a chart link instead)
            }
            MapLine line = routeLine(leg, dimension);
            if (line != null) {
                sink.line(line);
            }
        }
    }

    /** A same-world route as a directed pad-to-pad line, or {@code null} when it is too long for one line. */
    @Nullable
    static MapLine routeLine(NerospaceMapSource.RouteLeg leg, ResourceKey<Level> dimension) {
        BlockPos a = leg.from();
        BlockPos b = leg.to();
        if (Math.abs((long) a.getX() - b.getX()) > MapBounds.MAX_SPAN
                || Math.abs((long) a.getZ() - b.getZ()) > MapBounds.MAX_SPAN) {
            return null;
        }
        MapFlow flow = RouteFlowRule.of(leg.liveFlights());
        return MapLine.builder("route." + leg.id(), CARGO_ROUTES, dimension)
                .point(a.getX(), a.getZ())
                .point(b.getX(), b.getZ())
                .directed(true)
                .flow(flow)
                .argb(flowColour(flow))
                .label(MapLabel.translatable("map.line.nerospace.cargo_route"))
                .detail(MapLabel.translatable("map.detail.nerospace.route." + flowKey(flow)))
                .build();
    }

    private static int flowColour(MapFlow flow) {
        return switch (flow) {
            case FLOWING -> ROUTE_FLOWING;
            case STALLED -> ROUTE_STALLED;
            case IDLE -> ROUTE_IDLE;
        };
    }

    private static String flowKey(MapFlow flow) {
        return switch (flow) {
            case FLOWING -> "flowing";
            case STALLED -> "stalled";
            case IDLE -> "idle";
        };
    }

    // --- PROXIMITY layers -----------------------------------------------------------------------

    private void padsNearby(@Nullable MinecraftServer server, MapViewer viewer, ResourceKey<Level> dimension,
            MapLayerSink sink) {
        String dimId = PadRegistry.dimId(dimension);
        for (PadRecord pad : this.source.routePads(server)) {
            if (sink.isFull(PADS_NEARBY)) {
                return;
            }
            if (!dimId.equals(pad.dim()) || padListed(pad, viewer.id())
                    || !(pad.isPublic() || pad.owner().isEmpty())
                    || !viewer.within(dimension, pad.pos().getX(), pad.pos().getZ(), NEAR)) {
                continue;
            }
            sink.marker(MapMarker.builder("pad." + pad.id(), PADS_NEARBY, dimension, pad.pos())
                    .label(MapLabel.translatable("map.marker.nerospace.cargo_pad"))
                    .build());
        }
        for (PadRegistry.PadNode node : this.source.padNodes(server, dimension)) {
            if (sink.isFull(PADS_NEARBY)) {
                return;
            }
            BlockPos pos = node.centerOrPos();
            if (!dimId.equals(node.dim()) || !viewer.within(dimension, pos.getX(), pos.getZ(), NEAR)) {
                continue;
            }
            sink.marker(MapMarker.builder("node." + node.id(), PADS_NEARBY, dimension, pos)
                    .label(MapLabel.translatable("map.marker.nerospace.launch_pad"))
                    .build());
        }
    }

    private void rockets(@Nullable MinecraftServer server, MapViewer viewer, ResourceKey<Level> dimension,
            MapLayerSink sink) {
        BlockPos at = viewer.position().orElse(null);
        if (at == null) {
            return;
        }
        for (NerospaceMapSource.ParkedRocket rocket : this.source.parkedRockets(server, dimension, at, NEAR)) {
            if (sink.isFull(ROCKETS)) {
                return;
            }
            if (!viewer.within(dimension, rocket.pos().getX(), rocket.pos().getZ(), NEAR)) {
                continue;
            }
            sink.marker(MapMarker.builder("rocket." + rocket.entityId(), ROCKETS, dimension, rocket.pos())
                    .label(MapLabel.translatable("map.marker.nerospace.rocket_parked"))
                    .build());
        }
    }

    private void terraform(@Nullable MinecraftServer server, MapViewer viewer, ResourceKey<Level> dimension,
            MapLayerSink sink) {
        for (NerospaceMapSource.Terraformed reach : this.source.terraformed(server, dimension)) {
            if (sink.isFull(TERRAFORM_REGIONS)) {
                return;
            }
            int radius = Math.max(1, Math.min(MapArea.Circle.MAX_RADIUS, reach.radius()));
            BlockPos c = reach.centre();
            if (!viewer.within(dimension, MapBounds.around(c.getX(), c.getZ(), radius), NEAR)) {
                continue;
            }
            MapArea area = terraformArea(dimension, c, radius);
            if (viewer.within(dimension, area.bounds(), NEAR)) {
                sink.area(area);
            }
        }
    }

    private void habitats(@Nullable MinecraftServer server, MapViewer viewer, ResourceKey<Level> dimension,
            MapLayerSink sink) {
        BlockPos at = viewer.position().orElse(null);
        if (at == null) {
            return;
        }
        for (NerospaceMapSource.Habitat habitat : this.source.habitatsNear(server, dimension, at, NEAR)) {
            if (sink.isFull(HABITATS)) {
                return;
            }
            BlockPos pos = habitat.pos();
            if (!viewer.within(dimension, pos.getX(), pos.getZ(), NEAR)) {
                continue;
            }
            sink.marker(MapMarker.builder("habitat." + pos.getX() + "." + pos.getY() + "." + pos.getZ(), HABITATS,
                    dimension, pos)
                    .label(MapLabel.translatable("map.marker.nerospace.habitat"))
                    .detail(MapLabel.translatable("map.detail.nerospace.culture." + cultureName(habitat.culture())))
                    .build());
        }
    }

    /** The path of a culture id ({@code nerospace:brinekin} -> {@code brinekin}). */
    static String cultureName(String cultureId) {
        int colon = cultureId.indexOf(':');
        return colon < 0 ? cultureId : cultureId.substring(colon + 1);
    }

    /**
     * The terraformed reach as whole chunks (so the machine's own block is not pinpointed); a reach too large
     * for one chunk area falls back to a disc centred on the machine's chunk, not on the machine.
     */
    static MapArea terraformArea(ResourceKey<Level> dimension, BlockPos centre, int radius) {
        int ccx = centre.getX() >> 4;
        int ccz = centre.getZ() >> 4;
        String areaId = "terraform." + ccx + "." + ccz;
        MapAreaStyle style = MapAreaStyle.of(TERRAFORM_FILL, TERRAFORM_BORDER)
                .withLabel(MapLabel.translatable("map.area.nerospace.terraform_region"));
        int span = (radius >> 4) + 1;
        long r2 = (long) radius * radius;
        List<Long> chunks = new ArrayList<>();
        for (int dx = -span; dx <= span && chunks.size() <= MapArea.Chunks.MAX_CHUNKS; dx++) {
            for (int dz = -span; dz <= span; dz++) {
                long ex = ((long) (ccx + dx) << 4) + 8 - centre.getX();
                long ez = ((long) (ccz + dz) << 4) + 8 - centre.getZ();
                if (ex * ex + ez * ez <= r2) {
                    chunks.add(MapArea.Chunks.pack(ccx + dx, ccz + dz));
                }
            }
        }
        if (chunks.isEmpty()) {
            chunks.add(MapArea.Chunks.pack(ccx, ccz));
        }
        if (chunks.size() > MapArea.Chunks.MAX_CHUNKS) {
            return new MapArea.Circle(areaId, TERRAFORM_REGIONS, dimension, style, (ccx << 4) + 8, (ccz << 4) + 8,
                    radius);
        }
        long[] packed = new long[chunks.size()];
        for (int i = 0; i < packed.length; i++) {
            packed[i] = chunks.get(i);
        }
        return new MapArea.Chunks(areaId, TERRAFORM_REGIONS, dimension, style, packed);
    }

    // --- Core 1.27.0: ranges, system chart, fields (2.12.0) ------------------------------------

    @Override
    public List<MapRange> ranges(MapViewer viewer) {
        ResourceKey<Level> here = viewer.dimension().orElse(null);
        BlockPos at = viewer.position().orElse(null);
        if (here == null || at == null) {
            return List.of(); // offline: nothing
        }
        Optional<NerospaceMapSource.Breath> breath = this.source.breath(viewer.server(), viewer.id(), here);
        if (breath.isEmpty()) {
            return List.of(); // breathable world, creative, spectator or riding: no range
        }
        NerospaceMapSource.Breath b = breath.get();
        int reach = OxygenReach.reachBlocks(b.oxygen(), b.drainPerCheck(), OxygenManager.CHECK_INTERVAL_TICKS);
        int warn = OxygenReach.warnBlocks(b.max(), OxygenManager.LOW_PERCENT, b.drainPerCheck(),
                OxygenManager.CHECK_INTERVAL_TICKS);
        List<MapRange.SafePoint> safe = OxygenReach.nearest(at.getX(), at.getZ(), safePoints(viewer, here),
                OxygenReach.MAX_SAFE_POINTS);
        return List.of(new MapRange(OXYGEN_RANGE, here, reach, warn, id("oxygen"),
                MapLabel.translatable("map.range.nerospace.oxygen"), OXYGEN_RING, safe));
    }

    /**
     * Places to breathe the viewer may already see in {@code dimension}: the docking ring of each station they own
     * or are a member of (any distance), and, within the 64-block proximity of their own position, unowned
     * launch-pad nodes (a launch pad keeps a breathable zone around it) and oxygen sources (Oxygen Generators carry
     * no owner). Rockets carry no owner either, and a rocket is not a place to breathe once you step out.
     */
    private List<MapRange.SafePoint> safePoints(MapViewer viewer, ResourceKey<Level> dimension) {
        MinecraftServer server = viewer.server();
        String me = viewer.id().toString();
        List<MapRange.SafePoint> out = new ArrayList<>();
        if (ModDimensions.STATION_LEVEL.equals(dimension)) {
            for (StationRegistry.StationEntry entry : this.source.stations(server)) {
                if (stationVisibleTo(entry, me)) {
                    BlockPos ring = StationStructure.padCenter(entry.center());
                    out.add(new MapRange.SafePoint(ring.getX(), ring.getZ()));
                }
            }
        }
        String dimId = PadRegistry.dimId(dimension);
        for (PadRegistry.PadNode node : this.source.padNodes(server, dimension)) {
            BlockPos pos = node.centerOrPos();
            if (dimId.equals(node.dim()) && viewer.within(dimension, pos.getX(), pos.getZ(), NEAR)) {
                out.add(new MapRange.SafePoint(pos.getX(), pos.getZ()));
            }
        }
        for (BlockPos pos : this.source.oxygenSources(server, dimension)) {
            if (viewer.within(dimension, pos.getX(), pos.getZ(), NEAR)) {
                out.add(new MapRange.SafePoint(pos.getX(), pos.getZ()));
            }
        }
        return out;
    }

    @Override
    public MapSystem system(MapViewer viewer) {
        MinecraftServer server = viewer.server();
        Set<Identifier> visited = new HashSet<>();
        for (PlanetId planet : this.source.visited(server, viewer.id())) {
            visited.add(planet.id());
        }
        List<MapBody> bodies = new ArrayList<>(StarChart.bodies(d -> this.source.dimensionAvailable(server, d),
                visited));
        Set<Identifier> present = new HashSet<>();
        bodies.forEach(body -> present.add(body.id()));

        // The viewer's own and member stations, on the orbit body.
        String me = viewer.id().toString();
        Set<Integer> myStations = new HashSet<>();
        if (present.contains(StarChart.ORBIT)) {
            boolean orbitVisited = visited.contains(ModDimensions.STATION_LEVEL.identifier());
            int slot = 1;
            for (StationRegistry.StationEntry entry : this.source.stations(server)) {
                if (bodies.size() >= MapSystem.MAX_BODIES) {
                    break;
                }
                if (!stationVisibleTo(entry, me)) {
                    continue;
                }
                myStations.add(entry.slot());
                MapLabel name = entry.name() == null || entry.name().isBlank()
                        ? MapLabel.translatable("map.marker.nerospace.station", Integer.toString(entry.slot()))
                        : MapLabel.literal(entry.name());
                bodies.add(new MapBody(stationBody(entry.slot()), ModDimensions.STATION_LEVEL, StarChart.ORBIT,
                        slot++, 1, MapBody.Kind.STATION, StarChart.icon(MapBody.Kind.STATION), name, orbitVisited));
            }
        }

        // The viewer's own cross-world cargo routes.
        List<MapBodyLink> links = new ArrayList<>();
        for (NerospaceMapSource.RouteLeg leg : this.source.routeLegs(server, viewer.id())) {
            if (!leg.ownedBy(viewer.id()) || leg.fromDimension().equals(leg.toDimension())) {
                continue;
            }
            Optional<Identifier> from = StarChart.bodyFor(leg.fromDimension()).filter(present::contains);
            Optional<Identifier> to = leg.toStationSlot() >= 0 && myStations.contains(leg.toStationSlot())
                    ? Optional.of(stationBody(leg.toStationSlot()))
                    : StarChart.bodyFor(leg.toDimension()).filter(present::contains);
            if (from.isEmpty() || to.isEmpty() || from.get().equals(to.get())) {
                continue;
            }
            MapFlow flow = RouteFlowRule.of(leg.liveFlights());
            links.add(new MapBodyLink("route." + leg.id(), from.get(), to.get(), flow, true,
                    MapLabel.translatable("map.line.nerospace.cargo_route"), flowColour(flow)));
        }
        return new MapSystem(bodies, links);
    }

    /** A station body's id: its slot, never its owner. */
    static Identifier stationBody(int slot) {
        return id("station/" + slot);
    }

    @Override
    public List<MapFieldInfo> fields() {
        return FIELDS;
    }

    @Override
    public void queryField(MapViewer viewer, Identifier field, ResourceKey<Level> dimension, MapBounds bounds,
            MapFieldSink sink) {
        if (SURVEY_FIELD.equals(field)) {
            this.source.surveyCounts(viewer.server(), dimension, (chunkX, chunkZ, count) -> {
                if (!sink.isFull() && bounds.intersects(new MapBounds(chunkX << 4, chunkZ << 4, (chunkX << 4) + 15,
                        (chunkZ << 4) + 15))) {
                    sink.chunk(chunkX, chunkZ, Math.min(SURVEY_MAX, count));
                }
            });
            return;
        }
        if (!TERRAFORM_FIELD.equals(field)) {
            return;
        }
        // World data only: the same chunks and values for every viewer, whoever is asking and wherever they are.
        List<TerraformStageField.Reach> reaches =
                List.copyOf(this.source.terraformReaches(viewer.server(), dimension));
        if (reaches.isEmpty()) {
            return;
        }
        for (TerraformStageField.ChunkStage chunk
                : TerraformStageField.chunks(reaches, bounds, MapFieldSink.MAX_CHUNKS_PER_QUERY)) {
            if (sink.isFull()) {
                return;
            }
            sink.chunk(chunk.chunkX(), chunk.chunkZ(), chunk.stage());
        }
    }

    // --- Visibility rules -----------------------------------------------------------------------

    /**
     * The station rule, re-implemented from the link module (kept in step by a parity test): an owned station
     * whose owner is {@code me} or whose member list holds {@code me}. Unowned or anonymised: nobody's.
     */
    public static boolean stationVisibleTo(StationRegistry.StationEntry entry, @Nullable String me) {
        return me != null && !me.isEmpty() && entry.isOwned()
                && (me.equals(entry.owner()) || entry.members().contains(me));
    }

    /** Whether {@code me} owns the pad or is on its access list (the public flag does not count here). */
    public static boolean padListed(PadRecord pad, @Nullable UUID me) {
        return me != null && (pad.ownedBy(me) || pad.access().contains(me.toString()));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, path);
    }
}
