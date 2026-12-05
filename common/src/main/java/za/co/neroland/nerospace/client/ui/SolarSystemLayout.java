package za.co.neroland.nerospace.client.ui;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerospace.rocket.Destinations;

/**
 * Schematic solar-system map for the rocket console. Positions are a log of a display distance, not real AU, so
 * Mercury and Pluto share one panel. Moons sit on a short orbit around their parent. The same function places a
 * body and hit-tests it, so a click lands on the disc the player sees. {@code time} is a slow drift (game ticks).
 */
public final class SolarSystemLayout {

    public static final int HIT = 8;

    public record Node(int index, @Nullable String parent, double distance, double angle, int color) {
    }

    private static final List<Node> NODES = List.of(
            node(Destinations.MERCURY, null, 0.39, 0.12, 0xFFE07030),
            node(Destinations.VENUS, null, 0.72, 0.38, 0xFFE8C040),
            node(Destinations.HOME, null, 1.0, 0.0, PlanetAccents.HOME),
            node(Destinations.LUNA, "home", 0.0, 0.20, 0xFFC9C9C2),
            node(Destinations.STATION, "home", 0.0, 0.62, 0xFF2EC4B6),
            node(Destinations.MARS, null, 1.52, 0.47, 0xFFD9A066),
            node(Destinations.GREENXERTZ, null, 1.9, 0.18, 0xFF3FBF6F),
            node(Destinations.JUPITER, null, 2.6, 0.55, 0xFFE09040),
            node(Destinations.EUROPA, "jupiter", 0.0, 0.10, 0xFFE4EEF2),
            node(Destinations.GANYMEDE, "jupiter", 0.0, 0.42, 0xFFC0C8D0),
            node(Destinations.CALLISTO, "jupiter", 0.0, 0.74, 0xFFA08060),
            node(Destinations.CINDARA, null, 3.2, 0.28, 0xFFFF6B35),
            node(Destinations.SATURN, null, 3.8, 0.72, 0xFFE8D090),
            node(Destinations.TITAN, "saturn", 0.0, 0.35, 0xFFD9964F),
            node(Destinations.GLACIRA, null, 4.4, 0.08, 0xFF6CC2EF),
            node(Destinations.URANUS, null, 5.0, 0.84, 0xFF40E0D0),
            node(Destinations.NYXARA, null, 5.5, 0.22, 0xFF9B5DE5),
            node(Destinations.NEPTUNE, null, 6.0, 0.63, 0xFF2060E0),
            node(Destinations.PLUTO, null, 6.6, 0.91, 0xFFC8D0E0));

    private SolarSystemLayout() {
    }

    private static Node node(int index, @Nullable String parent, double distance, double angle, int color) {
        return new Node(index, parent, distance, angle, color);
    }

    public static List<Node> nodes() {
        return NODES;
    }

    public static List<Node> moonsOf(int parentIndex) {
        String lang = langOf(parentIndex);
        List<Node> moons = new ArrayList<>();
        if (lang == null) {
            return moons;
        }
        for (Node node : NODES) {
            if (lang.equals(node.parent())) {
                moons.add(node);
            }
        }
        return moons;
    }

    /** Panel-relative centre of a node inside a square map whose top-left is {@code (ox, oy)}. */
    public static int[] position(Node node, int ox, int oy, int size, long time) {
        if (node.parent() != null) {
            Node parent = byIndex(indexOfLang(node.parent()));
            int[] base = parent == null
                    ? new int[] { ox + size / 2, oy + size / 2 }
                    : position(parent, ox, oy, size, time);
            double angle = node.angle() * Math.PI * 2.0 + time / 40.0;
            int radius = Math.max(9, size / 18);
            return new int[] {
                    base[0] + (int) Math.round(Math.cos(angle) * radius),
                    base[1] + (int) Math.round(Math.sin(angle) * radius * 0.72) };
        }
        double span = Math.log10(7.0);
        double radius = size * (0.10 + 0.38 * Math.log10(node.distance() + 0.35) / span);
        double angle = node.angle() * Math.PI * 2.0 + time / (180.0 * Math.max(0.4, node.distance()));
        int cx = ox + size / 2;
        int cy = oy + size / 2;
        return new int[] {
                cx + (int) Math.round(Math.cos(angle) * radius),
                cy + (int) Math.round(Math.sin(angle) * radius * 0.72) };
    }

    /** Destination index under {@code (mx, my)}, or {@code -1}. */
    public static int hit(int mx, int my, int ox, int oy, int size, long time) {
        int found = -1;
        int best = HIT * HIT + 1;
        for (Node node : NODES) {
            int[] at = position(node, ox, oy, size, time);
            int dx = mx - at[0];
            int dy = my - at[1];
            int dist = dx * dx + dy * dy;
            if (dist <= HIT * HIT && dist < best) {
                best = dist;
                found = node.index();
            }
        }
        return found;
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

    @Nullable
    private static String langOf(int index) {
        var key = Destinations.byIndex(index);
        if (key == null) {
            return null;
        }
        if (index == Destinations.HOME) {
            return "home";
        }
        var planet = za.co.neroland.nerospace.world.planet.Planets.get(key);
        return planet == null ? null : planet.langId();
    }

    private static int indexOfLang(String lang) {
        if ("home".equals(lang)) {
            return Destinations.HOME;
        }
        for (int i = 0; i < Destinations.all().size(); i++) {
            String id = langOf(i);
            if (lang.equals(id)) {
                return i;
            }
        }
        return -1;
    }
}
