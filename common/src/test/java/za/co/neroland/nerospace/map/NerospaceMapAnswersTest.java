package za.co.neroland.nerospace.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerolandcore.map.MapBody;
import za.co.neroland.nerolandcore.map.MapBodyLink;
import za.co.neroland.nerolandcore.map.MapBounds;
import za.co.neroland.nerolandcore.map.MapCard;
import za.co.neroland.nerolandcore.map.MapFlow;
import za.co.neroland.nerolandcore.map.MapLayerRegistry;
import za.co.neroland.nerolandcore.map.MapLine;
import za.co.neroland.nerolandcore.map.MapMarker;
import za.co.neroland.nerolandcore.map.MapRange;
import za.co.neroland.nerolandcore.map.MapSystem;
import za.co.neroland.nerolandcore.map.MapViewer;
import za.co.neroland.nerospace.api.route.FlightState;
import za.co.neroland.nerospace.link.NerospaceLinkModule;
import za.co.neroland.nerospace.registry.ModDimensions;
import za.co.neroland.nerospace.rocket.StationStructure;
import za.co.neroland.nerospace.world.OxygenManager;

/** 2.12.0: Nerospace's answers to Core 1.27.0's ranges, system chart, lines, field and marker cards. */
class NerospaceMapAnswersTest {

    static final UUID OWNER = NerospaceMapLayersTest.OWNER;
    static final UUID MEMBER = NerospaceMapLayersTest.MEMBER;
    static final UUID STRANGER = NerospaceMapLayersTest.STRANGER;
    static final UUID THIRD = NerospaceMapLayersTest.THIRD;

    static MapViewer at(UUID who, int x, int z) {
        return NerospaceMapLayersTest.at(who, x, z);
    }

    // --- Lifeline ---------------------------------------------------------------------------------

    @Test
    void oxygenRangeIsTheViewersOwnWithNearestSafePlaces() {
        NerospaceMapLayers layers = new NerospaceMapLayers(NerospaceMapLayersTest.seeded());
        List<MapRange> ranges = layers.ranges(at(OWNER, 0, 0));
        assertEquals(1, ranges.size());
        MapRange range = ranges.get(0);
        assertEquals(NerospaceMapLayers.OXYGEN_RANGE, range.id());
        assertEquals(NerospaceMapLayersTest.STATION, range.dimension());
        assertEquals(OxygenReach.reachBlocks(600, 3, OxygenManager.CHECK_INTERVAL_TICKS), range.reachBlocks());
        assertEquals(OxygenReach.warnBlocks(900, OxygenManager.LOW_PERCENT, 3, OxygenManager.CHECK_INTERVAL_TICKS),
                range.warnBlocks());
        assertTrue(range.safePoints().size() <= OxygenReach.MAX_SAFE_POINTS);
        BlockPos ownRing = StationStructure.padCenter(new BlockPos(10, 64, 10));
        BlockPos thirdRing = StationStructure.padCenter(new BlockPos(20, 64, 20));
        assertTrue(range.safePoints().contains(new MapRange.SafePoint(ownRing.getX(), ownRing.getZ())),
                "the viewer's own station is a place to breathe");
        assertFalse(range.safePoints().contains(new MapRange.SafePoint(thirdRing.getX(), thirdRing.getZ())),
                "another player's station never is");
        assertFalse(range.safePoints().contains(new MapRange.SafePoint(900, 0)),
                "an unowned oxygen source counts only within 64 blocks");
    }

    @Test
    void noRangeOfflineOrWhileBreathing() {
        NerospaceMapLayersTest.Seeded seeded = NerospaceMapLayersTest.seeded();
        NerospaceMapLayers layers = new NerospaceMapLayers(seeded);
        assertTrue(layers.ranges(MapViewer.forTest(OWNER, null, null, null)).isEmpty());
        assertTrue(layers.ranges(MapViewer.forTest(OWNER, null, ModDimensions.OVERWORLD, BlockPos.ZERO)).isEmpty(),
                "a breathable world has no range");
        seeded.breath = null;
        assertTrue(layers.ranges(at(OWNER, 0, 0)).isEmpty());
    }

    @Test
    void strangerRangeListsNoStation() {
        NerospaceMapLayers layers = new NerospaceMapLayers(NerospaceMapLayersTest.seeded());
        MapRange range = layers.ranges(at(STRANGER, 4, 0)).get(0);
        for (MapRange.SafePoint p : range.safePoints()) {
            assertTrue(Math.abs(p.x() - 4) <= NerospaceMapLayers.NEAR && Math.abs(p.z()) <= NerospaceMapLayers.NEAR,
                    "only unowned places near the stranger");
        }
    }

    // --- Star Chart -------------------------------------------------------------------------------

    @Test
    void chartShowsOwnStationsAndOwnCrossWorldRoutesOnly() {
        NerospaceMapLayers layers = new NerospaceMapLayers(NerospaceMapLayersTest.seeded());
        MapSystem mine = layers.system(MapViewer.forTest(OWNER, null, null, null));
        List<MapBody> stations = mine.bodies().stream().filter(b -> b.kind() == MapBody.Kind.STATION).toList();
        assertEquals(1, stations.size());
        assertEquals(NerospaceMapLayers.stationBody(1), stations.get(0).id());
        assertEquals(StarChart.ORBIT, stations.get(0).parent());

        assertEquals(Set.of("route.3", "route.4"),
                Set.copyOf(mine.links().stream().map(MapBodyLink::id).toList()),
                "own routes between worlds only; the same-world route is a line, the third's route is absent");
        MapBodyLink toStation = mine.links().stream().filter(l -> l.id().equals("route.3")).findFirst().orElseThrow();
        assertEquals(StarChart.EARTH, toStation.from());
        assertEquals(NerospaceMapLayers.stationBody(1), toStation.to());
        assertEquals(MapFlow.STALLED, toStation.flow());

        MapBody luna = mine.bodies().stream().filter(b -> b.id().getPath().equals("luna")).findFirst().orElseThrow();
        assertTrue(luna.visited(), "Luna is in the viewer's visit record");
        MapBody mars = mine.bodies().stream().filter(b -> b.id().getPath().equals("mars")).findFirst().orElseThrow();
        assertFalse(mars.visited());

        MapSystem member = layers.system(MapViewer.forTest(MEMBER, null, null, null));
        assertEquals(1, member.bodies().stream().filter(b -> b.kind() == MapBody.Kind.STATION).count());
        assertTrue(member.links().isEmpty(), "a member does not own the owner's routes");

        MapSystem stranger = layers.system(at(STRANGER, 0, 0));
        assertTrue(stranger.links().isEmpty());
        assertTrue(stranger.bodies().stream().noneMatch(b -> b.kind() == MapBody.Kind.STATION));
        assertFalse(stranger.bodies().isEmpty(), "the public worlds are still charted");
    }

    @Test
    void hiddenWorldsLeaveTheChart() {
        NerospaceMapLayersTest.Seeded seeded = NerospaceMapLayersTest.seeded();
        seeded.hidden = Set.of(ModDimensions.TITAN_LEVEL, ModDimensions.SATURN_LEVEL);
        MapSystem chart = new NerospaceMapLayers(seeded).system(at(OWNER, 0, 0));
        assertTrue(chart.bodies().stream().noneMatch(b -> b.id().getPath().equals("titan")));
        assertTrue(chart.bodies().stream().noneMatch(b -> b.id().getPath().equals("saturn")),
                "a gas giant with nothing left under it goes too");
    }

    // --- Flow Lines -------------------------------------------------------------------------------

    @Test
    void ownSameWorldRoutesAreDirectedLines() {
        NerospaceMapLayers layers = new NerospaceMapLayers(NerospaceMapLayersTest.seeded());
        MapLayerRegistry.register(layers);
        var mine = MapLayerRegistry.query("nerospace", at(OWNER, 0, 0), NerospaceMapLayersTest.STATION,
                MapBounds.around(0, 0, 4_096));
        List<MapLine> lines = mine.lines().stream().filter(l -> l.layer().equals(NerospaceMapLayers.CARGO_ROUTES))
                .toList();
        assertEquals(1, lines.size());
        MapLine line = lines.get(0);
        assertEquals("route.1", line.id());
        assertTrue(line.directed());
        assertEquals(MapFlow.FLOWING, line.flow());
        assertEquals(5, line.x(0));
        assertEquals(40, line.z(1));

        var stranger = MapLayerRegistry.query("nerospace", at(STRANGER, 0, 0), NerospaceMapLayersTest.STATION,
                MapBounds.around(0, 0, 4_096));
        assertTrue(stranger.lines().isEmpty(), "never another player's route");
    }

    @Test
    void routeTooLongForOneLineIsSkipped() {
        NerospaceMapSource.RouteLeg far = new NerospaceMapSource.RouteLeg(9, OWNER.toString(),
                NerospaceMapLayersTest.STATION, new BlockPos(0, 64, 0), NerospaceMapLayersTest.STATION,
                new BlockPos(MapBounds.MAX_SPAN + 10, 64, 0), -1, List.of(FlightState.IN_FLIGHT));
        assertNull(NerospaceMapLayers.routeLine(far, NerospaceMapLayersTest.STATION));
        NerospaceMapSource.RouteLeg near = new NerospaceMapSource.RouteLeg(9, OWNER.toString(),
                NerospaceMapLayersTest.STATION, new BlockPos(0, 64, 0), NerospaceMapLayersTest.STATION,
                new BlockPos(100, 64, 0), -1, List.of());
        MapLine line = NerospaceMapLayers.routeLine(near, NerospaceMapLayersTest.STATION);
        assertNotNull(line);
        assertEquals(MapFlow.IDLE, line.flow());
    }

    // --- Marker Cards -----------------------------------------------------------------------------

    @Test
    void stationMarkersCarryAOneStationCardWithoutTheCrew() {
        NerospaceMapLayers layers = new NerospaceMapLayers(NerospaceMapLayersTest.seeded());
        MapLayerRegistry.register(layers);
        var mine = MapLayerRegistry.query("nerospace", at(OWNER, 0, 0), NerospaceMapLayersTest.STATION,
                MapBounds.around(0, 0, 4_096));
        MapMarker station = mine.markers().stream().filter(m -> m.layer().equals(NerospaceMapLayers.STATIONS))
                .findFirst().orElseThrow();
        MapCard card = station.card();
        assertNotNull(card);
        assertEquals(NerospaceLinkModule.MODULE_ID, card.moduleId());
        assertEquals(NerospaceLinkModule.SECTION_STATIONS, card.section());
        assertEquals(Map.of("station", "1", "members", "omit"), card.params());
        assertTrue(card.actions().isEmpty(), "rename_station needs a name, so it is not offered");
        for (String value : card.params().values()) {
            assertFalse(value.contains(OWNER.toString()));
        }
    }

    // --- Instrument Maps --------------------------------------------------------------------------

    @Test
    void terraformFieldIsDeclaredOnce() {
        NerospaceMapLayers layers = new NerospaceMapLayers(NerospaceMapLayersTest.seeded());
        assertEquals(2, layers.fields().size());
        assertEquals(NerospaceMapLayers.SURVEY_FIELD, layers.fields().get(1).id());
        assertTrue(layers.fields().get(1).measuredOnly(), "survey counts go only to players who surveyed the chunk");
        var field = layers.fields().get(0);
        assertEquals(NerospaceMapLayers.TERRAFORM_FIELD, field.id());
        assertEquals(0.0F, field.min());
        assertEquals(TerraformStageField.MAX_STAGE, (int) field.max());
        assertFalse(field.measuredOnly());
        assertEquals(Identifier.fromNamespaceAndPath("nerospace", "terraform"), field.id());
    }
}
