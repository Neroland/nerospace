package za.co.neroland.nerospace.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import net.minecraft.resources.Identifier;

import za.co.neroland.nerolandcore.map.MapBody;
import za.co.neroland.nerospace.registry.ModDimensions;

/** 2.12.0: the system chart table. */
class StarChartTest {

    @Test
    void everyParentIsChartedBeforeItsChildrenAndIdsAreUnique() {
        Set<Identifier> seen = new HashSet<>();
        for (StarChart.Row row : StarChart.ROWS) {
            if (row.parent() != null) {
                assertTrue(seen.contains(row.parent()), row.id() + " names a parent above it");
            } else {
                assertEquals(MapBody.Kind.STAR, row.kind(), "only stars are roots");
            }
            assertTrue(seen.add(row.id()), "unique id " + row.id());
            assertEquals("nerospace", row.id().getNamespace());
        }
    }

    @Test
    void everyNerospaceWorldAndTheOverworldHasABody() {
        for (var dim : List.of(ModDimensions.OVERWORLD, ModDimensions.STATION_LEVEL, ModDimensions.GREENXERTZ_LEVEL,
                ModDimensions.CINDARA_LEVEL, ModDimensions.GLACIRA_LEVEL, ModDimensions.LUNA_LEVEL,
                ModDimensions.MARS_LEVEL, ModDimensions.NYXARA_LEVEL, ModDimensions.EUROPA_LEVEL,
                ModDimensions.TITAN_LEVEL, ModDimensions.ASTEROID_BELT_LEVEL, ModDimensions.MERCURY_LEVEL,
                ModDimensions.VENUS_LEVEL, ModDimensions.JUPITER_LEVEL, ModDimensions.SATURN_LEVEL,
                ModDimensions.URANUS_LEVEL, ModDimensions.NEPTUNE_LEVEL, ModDimensions.PLUTO_LEVEL,
                ModDimensions.GANYMEDE_LEVEL, ModDimensions.CALLISTO_LEVEL)) {
            assertTrue(StarChart.bodyFor(dim).isPresent(), dim.identifier().toString());
        }
        assertEquals(StarChart.EARTH, StarChart.bodyFor(ModDimensions.OVERWORLD).orElseThrow());
        assertEquals(StarChart.ORBIT, StarChart.bodyFor(ModDimensions.STATION_LEVEL).orElseThrow());
    }

    @Test
    void visitedComesFromTheVisitRecordAndEarthIsHome() {
        List<MapBody> bodies = StarChart.bodies(d -> true, Set.of(ModDimensions.MARS_LEVEL.identifier()));
        assertTrue(find(bodies, "earth").visited());
        assertTrue(find(bodies, "mars").visited());
        assertFalse(find(bodies, "luna").visited());
        assertFalse(find(bodies, "sol").visited(), "a star cannot be entered");
        assertEquals(StarChart.ROWS.size(), bodies.size());
    }

    @Test
    void hiddenWorldsAndEmptySystemsAreLeftOut() {
        List<MapBody> bodies = StarChart.bodies(d -> !d.equals(ModDimensions.NYXARA_LEVEL), Set.of());
        assertTrue(bodies.stream().noneMatch(b -> b.id().getPath().equals("nyxara")));
        assertTrue(bodies.stream().noneMatch(b -> b.id().getPath().equals("nyxara_sun")));
        assertTrue(bodies.stream().anyMatch(b -> b.id().getPath().equals("earth")), "the Overworld always stays");
        List<MapBody> none = StarChart.bodies(d -> false, Set.of());
        assertEquals(Set.of("sol", "earth"), Set.copyOf(none.stream().map(b -> b.id().getPath()).toList()));
    }

    @Test
    void aGiantWithoutItsWorldStaysForItsMoons() {
        List<MapBody> bodies = StarChart.bodies(d -> !d.equals(ModDimensions.JUPITER_LEVEL), Set.of());
        assertNull(find(bodies, "jupiter").dimension());
        assertEquals("jupiter", find(bodies, "europa").parent().getPath());
    }

    @Test
    void everyBodyHasAName() throws java.io.IOException {
        try (var in = StarChartTest.class.getResourceAsStream("/assets/nerospace/lang/en_us.json")) {
            String lang = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            for (StarChart.Row row : StarChart.ROWS) {
                assertTrue(lang.contains("\"map.body.nerospace." + row.id().getPath() + "\""), row.id().toString());
            }
        }
    }

    private static MapBody find(List<MapBody> bodies, String path) {
        return bodies.stream().filter(b -> b.id().getPath().equals(path)).findFirst().orElseThrow();
    }
}
