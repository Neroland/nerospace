package za.co.neroland.nerospace.client.ui;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerospace.rocket.Destinations;

/**
 * The rocket console's solar-system map, in map-relative pixels (the map well is
 * {@link RocketConsoleLayout#MAP}, {@value #MAP_W} x {@value #MAP_H}). Pure: no renderer types, so the layout is
 * unit-tested ({@code SolarSystemLayoutTest}).
 *
 * <p>The sun sits at {@link #CX}, {@link #CY}. Planet ring {@code k} is an ellipse with {@code rx = 18 + 6k} and
 * {@code ry = 0.84 rx}; a moon sits on a small circle round its parent. Positions are static: each node keeps a fixed
 * angle (found by a search that maximises the smallest gap between bodies), so the same table places a body, draws
 * it and hit-tests it.</p>
 */
public final class SolarSystemLayout {

    public static final int MAP_W = 196;
    public static final int MAP_H = 170;
    public static final int CX = 98;
    public static final int CY = 85;
    /** The sun's disc radius and its footprint radius (for the overlap rules and the name tag). */
    public static final int SUN_DISC = 7;
    public static final int SUN_R = 8;
    public static final int RINGS = 13;
    public static final int TAG_H = 11;
    /** "SOLAR SYSTEM" title and the "n / m in range" counter, kept clear of bodies. */
    public static final int[] TITLE_ZONE = { 0, 0, 80, 13 };
    public static final int[] COUNTER_ZONE = { 100, 157, 96, 13 };

    /**
     * One map body. A planet has {@code parent == -1} and a ring {@code 0..12}; a moon (or the station) names its
     * parent's destination index, has {@code ring == -1} and sits {@code orbit} px from it.
     *
     * @param icon texture id under {@code textures/gui/planet/}
     */
    public record Node(int index, int parent, int ring, int orbit, int angle, int size, String icon) {

        public boolean moon() {
            return this.parent >= 0;
        }
    }

    /** Map order (keyboard and wheel stepping): planets outward, each followed by its moons. */
    private static final List<Node> NODES = List.of(
            planet(Destinations.MERCURY, 0, 202, 8, "mercury"),
            planet(Destinations.VENUS, 1, 350, 10, "venus"),
            planet(Destinations.HOME, 2, 136, 10, "home"),
            moon(Destinations.LUNA, Destinations.HOME, 11, 205, "luna"),
            moon(Destinations.STATION, Destinations.HOME, 11, 45, "station"),
            planet(Destinations.MARS, 3, 290, 8, "mars"),
            planet(Destinations.GREENXERTZ, 4, 248, 10, "greenxertz"),
            planet(Destinations.ASTEROID_BELT, 4, 16, 8, "asteroid_belt"),
            planet(Destinations.JUPITER, 5, 66, 14, "jupiter"),
            moon(Destinations.EUROPA, Destinations.JUPITER, 13, 55, "europa"),
            moon(Destinations.GANYMEDE, Destinations.JUPITER, 13, 305, "ganymede"),
            moon(Destinations.CALLISTO, Destinations.JUPITER, 13, 185, "callisto"),
            planet(Destinations.CINDARA, 6, 184, 10, "cindara"),
            planet(Destinations.SATURN, 7, 224, 14, "saturn"),
            moon(Destinations.TITAN, Destinations.SATURN, 13, 145, "titan"),
            planet(Destinations.GLACIRA, 8, 28, 10, "glacira"),
            planet(Destinations.URANUS, 9, 138, 12, "uranus"),
            planet(Destinations.NYXARA, 10, 292, 10, "nyxara"),
            planet(Destinations.NEPTUNE, 11, 256, 12, "neptune"),
            planet(Destinations.PLUTO, 12, 46, 6, "pluto"));

    /** Centres by destination index ({x, y}, map-relative), computed once. */
    private static final int[][] CENTRES = centres();
    private static final int[][] RING_PIXELS = new int[RINGS][];
    private static final int[][] MOON_PIXELS = new int[CENTRES.length][];

    private SolarSystemLayout() {
    }

    private static Node planet(int index, int ring, int angle, int size, String icon) {
        return new Node(index, -1, ring, 0, angle, size, icon);
    }

    private static Node moon(int index, int parent, int orbit, int angle, String icon) {
        return new Node(index, parent, -1, orbit, angle, 6, icon);
    }

    public static List<Node> nodes() {
        return NODES;
    }

    @Nullable
    public static Node byIndex(int index) {
        for (Node node : NODES) {
            if (node.index() == index) {
                return node;
            }
        }
        return null;
    }

    /** Ring {@code k}'s horizontal radius. */
    public static double rx(int ring) {
        return 18.0 + 6.0 * ring;
    }

    /** Ring {@code k}'s vertical radius. */
    public static double ry(int ring) {
        return 0.84 * rx(ring);
    }

    private static int[][] centres() {
        int max = 0;
        for (Node node : NODES) {
            max = Math.max(max, node.index());
        }
        int[][] out = new int[max + 1][];
        for (Node node : NODES) {
            if (!node.moon()) {
                double a = Math.toRadians(node.angle());
                out[node.index()] = new int[] { CX + (int) Math.round(rx(node.ring()) * Math.cos(a)),
                        CY - (int) Math.round(ry(node.ring()) * Math.sin(a)) };
            }
        }
        for (Node node : NODES) {
            if (node.moon()) {
                int[] p = out[node.parent()];
                double a = Math.toRadians(node.angle());
                out[node.index()] = new int[] { p[0] + (int) Math.round(node.orbit() * Math.cos(a)),
                        p[1] - (int) Math.round(node.orbit() * Math.sin(a)) };
            }
        }
        return out;
    }

    /** The node's centre, map-relative {x, y}. */
    public static int[] position(Node node) {
        int[] c = CENTRES[node.index()];
        return new int[] { c[0], c[1] };
    }

    /** The planet ring a node sits on, or its parent's ring for a moon or the station. */
    public static int ringOf(Node node) {
        if (!node.moon()) {
            return node.ring();
        }
        Node parent = byIndex(node.parent());
        return parent == null ? -1 : parent.ring();
    }

    /**
     * The body under map-relative {@code (mx, my)}: the node whose centre is nearest, if it is within
     * {@code max(size / 2 + 3, 6)} px. Only inside the map; {@code -1} for none.
     */
    public static int hit(int mx, int my) {
        if (mx < 0 || my < 0 || mx >= MAP_W || my >= MAP_H) {
            return -1;
        }
        int found = -1;
        int best = Integer.MAX_VALUE;
        for (Node node : NODES) {
            int[] c = CENTRES[node.index()];
            int dx = mx - c[0];
            int dy = my - c[1];
            int dist = dx * dx + dy * dy;
            int reach = Math.max(node.size() / 2 + 3, 6);
            if (dist <= reach * reach && dist < best) {
                best = dist;
                found = node.index();
            }
        }
        return found;
    }

    /** Ring {@code k} as packed pixels {@code x0, y0, x1, y1, ...} (map-relative), built once and cached. */
    public static synchronized int[] ringPixels(int ring) {
        int[] cached = RING_PIXELS[ring];
        if (cached == null) {
            double rx = rx(ring);
            double ry = ry(ring);
            int n = (int) (8 * rx);
            Set<Long> seen = new LinkedHashSet<>();
            for (int i = 0; i < n; i++) {
                double a = 2.0 * Math.PI * i / n;
                seen.add(pack(CX + (int) Math.round(rx * Math.cos(a)), CY - (int) Math.round(ry * Math.sin(a))));
            }
            cached = unpack(seen);
            RING_PIXELS[ring] = cached;
        }
        return cached;
    }

    /** A moon's orbit round its parent, one pixel every 2 px of arc, packed like {@link #ringPixels}. */
    public static synchronized int[] moonOrbitPixels(Node moon) {
        int[] cached = MOON_PIXELS[moon.index()];
        if (cached == null) {
            int[] p = CENTRES[moon.parent()];
            int r = moon.orbit();
            int n = (int) Math.round(2.0 * Math.PI * r / 2.0);
            Set<Long> seen = new LinkedHashSet<>();
            for (int i = 0; i < n; i++) {
                double a = 2.0 * Math.PI * i / n;
                seen.add(pack(p[0] + (int) Math.round(r * Math.cos(a)), p[1] - (int) Math.round(r * Math.sin(a))));
            }
            cached = unpack(seen);
            MOON_PIXELS[moon.index()] = cached;
        }
        return cached;
    }

    private static long pack(int x, int y) {
        return ((long) x << 32) | (y & 0xFFFFFFFFL);
    }

    private static int[] unpack(Set<Long> points) {
        int[] out = new int[points.size() * 2];
        int i = 0;
        for (long p : points) {
            out[i++] = (int) (p >> 32);
            out[i++] = (int) p;
        }
        return out;
    }

    /**
     * The course line from body {@code from} to body {@code to}: one dot every 3 px of length, skipping dots
     * closer than {@code size / 2 + 3} to the start and {@code size / 2 + 4} to the end. Packed
     * {@code x, y, parity} triples (map-relative); parity alternates so the line can march.
     */
    public static int[] courseDots(int from, int to) {
        Node a = byIndex(from);
        Node b = byIndex(to);
        if (a == null || b == null || from == to) {
            return new int[0];
        }
        int[] p0 = CENTRES[from];
        int[] p1 = CENTRES[to];
        double d = Math.hypot(p1[0] - p0[0], p1[1] - p0[1]);
        int n = (int) Math.floor(d / 3.0);
        double skipStart = a.size() / 2.0 + 3.0;
        double skipEnd = b.size() / 2.0 + 4.0;
        List<int[]> dots = new ArrayList<>();
        for (int i = 0; i <= n; i++) {
            double t = i / (double) Math.max(1, n);
            int x = (int) Math.round(p0[0] + (p1[0] - p0[0]) * t);
            int y = (int) Math.round(p0[1] + (p1[1] - p0[1]) * t);
            if (Math.hypot(x - p0[0], y - p0[1]) < skipStart || Math.hypot(x - p1[0], y - p1[1]) < skipEnd) {
                continue;
            }
            dots.add(new int[] { x, y, i & 1 });
        }
        int[] out = new int[dots.size() * 3];
        for (int i = 0; i < dots.size(); i++) {
            System.arraycopy(dots.get(i), 0, out, i * 3, 3);
        }
        return out;
    }

    /**
     * Where the selected body's name tag goes ({x, y, w, h}, map-relative) for a tag {@code tagW} px wide: the first
     * of eight candidates (outward side, other side, below, above, the four diagonals) that lies at least 2 px inside
     * the map and covers no other body's footprint grown by 2 px; if none is clean, the inside one that covers the
     * fewest.
     */
    public static int[] tagRect(int selected, int tagW) {
        Node node = byIndex(selected);
        if (node == null) {
            return new int[] { 2, 2, tagW, TAG_H };
        }
        int[] c = CENTRES[selected];
        int x = c[0];
        int y = c[1];
        int r = node.size() / 2 + 3;
        int[] east = { x + r + 4, y - 5 };
        int[] west = { x - r - 4 - tagW, y - 5 };
        int[][] candidates = {
            x >= CX ? east : west,
            x >= CX ? west : east,
            { x - tagW / 2, y + r + 4 },
            { x - tagW / 2, y - r - 4 - TAG_H },
            { x + r + 2, y + r + 2 },
            { x + r + 2, y - r - 2 - TAG_H },
            { x - r - 2 - tagW, y + r + 2 },
            { x - r - 2 - tagW, y - r - 2 - TAG_H } };
        int[] best = candidates[0];
        int bestCost = Integer.MAX_VALUE;
        for (int[] cand : candidates) {
            int cost = tagCost(selected, cand[0], cand[1], tagW);
            if (cost < bestCost) {
                bestCost = cost;
                best = cand;
            }
        }
        return new int[] { best[0], best[1], tagW, TAG_H };
    }

    /** Bodies a tag at {@code (tx, ty)} covers; {@code 999} when it is not 2 px inside the map. */
    static int tagCost(int selected, int tx, int ty, int tagW) {
        if (tx < 2 || ty < 2 || tx + tagW > MAP_W - 2 || ty + TAG_H > MAP_H - 2) {
            return 999;
        }
        int n = covers(tx, ty, tagW, CX, CY, SUN_R + 2.0) ? 1 : 0;
        for (Node other : NODES) {
            if (other.index() == selected) {
                continue;
            }
            int[] c = CENTRES[other.index()];
            if (covers(tx, ty, tagW, c[0], c[1], other.size() / 2.0 + 2.0)) {
                n++;
            }
        }
        return n;
    }

    private static boolean covers(int tx, int ty, int tagW, int bx, int by, double rr) {
        return tx - rr < bx && bx < tx + tagW + rr && ty - rr < by && by < ty + TAG_H + rr;
    }

    /**
     * The next destination after {@code current} in map order, in direction {@code dir} (+1 or −1), that
     * {@code selectable} accepts; {@code -1} when there is none (no wrap). A current index not on the map starts from
     * the matching end.
     */
    public static int step(int current, int dir, IntPredicate selectable) {
        int at = -1;
        for (int i = 0; i < NODES.size(); i++) {
            if (NODES.get(i).index() == current) {
                at = i;
                break;
            }
        }
        int i = at < 0 ? (dir > 0 ? -1 : NODES.size()) : at;
        for (i += dir; i >= 0 && i < NODES.size(); i += dir) {
            int index = NODES.get(i).index();
            if (selectable.test(index)) {
                return index;
            }
        }
        return -1;
    }
}
