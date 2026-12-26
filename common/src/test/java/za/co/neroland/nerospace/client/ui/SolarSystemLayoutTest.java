package za.co.neroland.nerospace.client.ui;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.rocket.Destinations;

/**
 * The rocket console's static solar-system map: no two bodies overlap, every body sits well inside the map and clear
 * of the title and counter, every destination has exactly one body, and the computed centres are the design table.
 */
class SolarSystemLayoutTest {

    /** {x, y, radius} for every body, the sun first. */
    private static List<double[]> bodies() {
        List<double[]> out = new ArrayList<>();
        out.add(new double[] { SolarSystemLayout.CX, SolarSystemLayout.CY, SolarSystemLayout.SUN_R });
        for (SolarSystemLayout.Node node : SolarSystemLayout.nodes()) {
            int[] c = SolarSystemLayout.position(node);
            out.add(new double[] { c[0], c[1], node.size() / 2.0 });
        }
        return out;
    }

    @Test
    @DisplayName("every pair of bodies is at least 2 px apart, edge to edge")
    void noOverlap() {
        List<double[]> b = bodies();
        for (int i = 0; i < b.size(); i++) {
            for (int j = i + 1; j < b.size(); j++) {
                double[] p = b.get(i);
                double[] q = b.get(j);
                double d = Math.hypot(p[0] - q[0], p[1] - q[1]);
                assertTrue(d >= p[2] + q[2] + 2, "bodies " + i + " and " + j + " are " + d + " apart");
            }
        }
    }

    @Test
    @DisplayName("every body is at least 4 px inside the map")
    void insideMap() {
        for (double[] p : bodies()) {
            assertTrue(p[0] - p[2] >= 4 && p[1] - p[2] >= 4, "body at " + p[0] + "," + p[1]);
            assertTrue(p[0] + p[2] <= SolarSystemLayout.MAP_W - 4 && p[1] + p[2] <= SolarSystemLayout.MAP_H - 4,
                    "body at " + p[0] + "," + p[1]);
        }
    }

    @Test
    @DisplayName("no body is within 3 px of the title or the counter")
    void clearOfLabels() {
        for (int[] zone : new int[][] { SolarSystemLayout.TITLE_ZONE, SolarSystemLayout.COUNTER_ZONE }) {
            for (double[] p : bodies()) {
                double dx = Math.max(Math.max(zone[0] - p[0], 0), p[0] - (zone[0] + zone[2]));
                double dy = Math.max(Math.max(zone[1] - p[1], 0), p[1] - (zone[1] + zone[3]));
                assertTrue(Math.hypot(dx, dy) - p[2] >= 3, "body at " + p[0] + "," + p[1] + " crowds a label");
            }
        }
    }

    @Test
    @DisplayName("every destination has exactly one body")
    void oneNodePerDestination() {
        int count = Destinations.all().size();
        assertEquals(count, SolarSystemLayout.nodes().size());
        for (int i = 0; i < count; i++) {
            SolarSystemLayout.Node node = SolarSystemLayout.byIndex(i);
            assertNotNull(node, "no body for destination " + i);
            assertEquals(i, node.index());
        }
    }

    @Test
    @DisplayName("the computed centres are the design table")
    void centres() {
        int[][] table = {
            { Destinations.MERCURY, 81, 91 }, { Destinations.VENUS, 122, 89 }, { Destinations.HOME, 76, 67 },
            { Destinations.MARS, 110, 113 }, { Destinations.GREENXERTZ, 82, 118 }, { Destinations.JUPITER, 118, 48 },
            { Destinations.CINDARA, 44, 88 }, { Destinations.SATURN, 55, 120 }, { Destinations.GLACIRA, 156, 59 },
            { Destinations.URANUS, 44, 45 }, { Destinations.NYXARA, 127, 146 }, { Destinations.NEPTUNE, 78, 153 },
            { Destinations.PLUTO, 161, 31 }, { Destinations.LUNA, 66, 72 }, { Destinations.STATION, 84, 59 },
            { Destinations.EUROPA, 125, 37 }, { Destinations.GANYMEDE, 125, 59 }, { Destinations.CALLISTO, 105, 49 },
            { Destinations.TITAN, 44, 113 }, { Destinations.ASTEROID_BELT, 138, 75 } };
        for (int[] row : table) {
            assertArrayEquals(new int[] { row[1], row[2] }, SolarSystemLayout.position(SolarSystemLayout.byIndex(row[0])),
                    "centre of destination " + row[0]);
        }
    }

    @Test
    @DisplayName("the name tag of every world stays 2 px inside the map")
    void tagsInside() {
        for (SolarSystemLayout.Node node : SolarSystemLayout.nodes()) {
            for (int tagW : new int[] { 40, 90 }) {
                int[] r = SolarSystemLayout.tagRect(node.index(), tagW);
                assertTrue(r[0] >= 2 && r[1] >= 2 && r[0] + r[2] <= SolarSystemLayout.MAP_W - 2
                        && r[1] + r[3] <= SolarSystemLayout.MAP_H - 2, "tag of destination " + node.index());
            }
        }
    }

    @Test
    @DisplayName("a click hits the body under it, nothing outside the map")
    void hit() {
        for (SolarSystemLayout.Node node : SolarSystemLayout.nodes()) {
            int[] c = SolarSystemLayout.position(node);
            assertEquals(node.index(), SolarSystemLayout.hit(c[0], c[1]));
        }
        assertEquals(-1, SolarSystemLayout.hit(-1, 10));
        assertEquals(-1, SolarSystemLayout.hit(SolarSystemLayout.MAP_W, 10));
        assertEquals(-1, SolarSystemLayout.hit(2, 2));
    }

    @Test
    @DisplayName("stepping walks map order and stops at the ends")
    void step() {
        List<SolarSystemLayout.Node> nodes = SolarSystemLayout.nodes();
        int first = nodes.get(0).index();
        int last = nodes.get(nodes.size() - 1).index();
        assertEquals(nodes.get(1).index(), SolarSystemLayout.step(first, 1, i -> true));
        assertEquals(-1, SolarSystemLayout.step(first, -1, i -> true));
        assertEquals(-1, SolarSystemLayout.step(last, 1, i -> true));
        assertEquals(first, SolarSystemLayout.step(-1, 1, i -> true));
        assertEquals(-1, SolarSystemLayout.step(first, 1, i -> false));
    }
}
