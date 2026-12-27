package za.co.neroland.nerospace.map;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import za.co.neroland.nerolandcore.map.MapBody;
import za.co.neroland.nerolandcore.map.MapLabel;
import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.registry.ModDimensions;

/**
 * Nerospace's system chart (Star Chart), pure (2.12.0): which body each world is, what it circles and in which
 * slot. The table follows the skies the mod draws: the Overworld, Luna, Mars, Europa (under Jupiter) and Titan
 * (under Saturn) share the Sun; the orbital station level circles the Earth; Greenxertz has its twin suns, Cindara
 * its red giant, Glacira its pale sun and Nyxara its own sun. The suns have no dimension.
 *
 * <p>Every body here is public world data, the same for every viewer (the planet names the Star Guide and the
 * link module's planets section already show everyone). Only {@code visited} is the viewer's own, read from the
 * visit record the mod already keeps per player. A world whose dimension is not on this server is left out, and so
 * is a body without a dimension once nothing under it is left.</p>
 */
public final class StarChart {

    public static final Identifier SOL = id("sol");
    public static final Identifier EARTH = id("earth");
    /** The orbital station level: the stations themselves are added per viewer, on this body. */
    public static final Identifier ORBIT = id("orbit");

    /**
     * One row of the table.
     *
     * @param id        body id
     * @param kind      what it is
     * @param dimension the world it stands for, or {@code null}
     * @param parent    the body it circles, or {@code null} for a star
     * @param orbit     slot around the parent, innermost first
     * @param size      relative drawn size
     */
    public record Row(Identifier id, MapBody.Kind kind, @Nullable ResourceKey<Level> dimension,
            @Nullable Identifier parent, int orbit, int size) {
    }

    /** The whole table, parents before children. */
    public static final List<Row> ROWS = List.of(
            star("sol", 14),
            new Row(id("mercury"), MapBody.Kind.PLANET, ModDimensions.MERCURY_LEVEL, SOL, 1, 3),
            new Row(id("venus"), MapBody.Kind.PLANET, ModDimensions.VENUS_LEVEL, SOL, 2, 5),
            new Row(EARTH, MapBody.Kind.PLANET, ModDimensions.OVERWORLD, SOL, 3, 6),
            new Row(ORBIT, MapBody.Kind.OTHER, ModDimensions.STATION_LEVEL, EARTH, 0, 1),
            new Row(id("luna"), MapBody.Kind.MOON, ModDimensions.LUNA_LEVEL, EARTH, 1, 2),
            new Row(id("mars"), MapBody.Kind.PLANET, ModDimensions.MARS_LEVEL, SOL, 4, 4),
            new Row(id("asteroid_belt"), MapBody.Kind.OTHER, ModDimensions.ASTEROID_BELT_LEVEL, SOL, 5, 3),
            new Row(id("jupiter"), MapBody.Kind.PLANET, ModDimensions.JUPITER_LEVEL, SOL, 6, 12),
            new Row(id("europa"), MapBody.Kind.MOON, ModDimensions.EUROPA_LEVEL, id("jupiter"), 2, 2),
            new Row(id("ganymede"), MapBody.Kind.MOON, ModDimensions.GANYMEDE_LEVEL, id("jupiter"), 3, 3),
            new Row(id("callisto"), MapBody.Kind.MOON, ModDimensions.CALLISTO_LEVEL, id("jupiter"), 4, 3),
            new Row(id("saturn"), MapBody.Kind.PLANET, ModDimensions.SATURN_LEVEL, SOL, 7, 10),
            new Row(id("titan"), MapBody.Kind.MOON, ModDimensions.TITAN_LEVEL, id("saturn"), 6, 3),
            new Row(id("uranus"), MapBody.Kind.PLANET, ModDimensions.URANUS_LEVEL, SOL, 8, 8),
            new Row(id("neptune"), MapBody.Kind.PLANET, ModDimensions.NEPTUNE_LEVEL, SOL, 9, 8),
            new Row(id("pluto"), MapBody.Kind.PLANET, ModDimensions.PLUTO_LEVEL, SOL, 10, 2),
            star("xertz_suns", 12),
            new Row(id("greenxertz"), MapBody.Kind.PLANET, ModDimensions.GREENXERTZ_LEVEL, id("xertz_suns"), 1, 6),
            star("red_giant", 16),
            new Row(id("cindara"), MapBody.Kind.PLANET, ModDimensions.CINDARA_LEVEL, id("red_giant"), 1, 6),
            star("glacira_sun", 10),
            new Row(id("glacira"), MapBody.Kind.PLANET, ModDimensions.GLACIRA_LEVEL, id("glacira_sun"), 1, 5),
            star("nyxara_sun", 12),
            new Row(id("nyxara"), MapBody.Kind.PLANET, ModDimensions.NYXARA_LEVEL, id("nyxara_sun"), 0, 5));

    private StarChart() {
    }

    /**
     * The chart's bodies for one viewer.
     *
     * @param available whether a dimension exists on this server (the Overworld always does)
     * @param visited   the dimension ids the viewer has been to (the Overworld counts as visited for everyone)
     */
    public static List<MapBody> bodies(Predicate<ResourceKey<Level>> available, Set<Identifier> visited) {
        Map<Identifier, Row> kept = new LinkedHashMap<>();
        for (Row row : ROWS) {
            if (row.dimension() == null || ModDimensions.OVERWORLD.equals(row.dimension())
                    || available.test(row.dimension())) {
                kept.put(row.id(), row);
            } else if (hasMoons(row)) {
                kept.put(row.id(), new Row(row.id(), row.kind(), null, row.parent(), row.orbit(), row.size()));
            }
        }
        // Drop a body without a dimension (a sun, a gas giant) once nothing with a dimension is left under it.
        boolean changed = true;
        while (changed) {
            changed = false;
            Set<Identifier> parents = new HashSet<>();
            for (Row row : kept.values()) {
                if (row.parent() != null) {
                    parents.add(row.parent());
                }
            }
            for (Row row : List.copyOf(kept.values())) {
                if (row.dimension() == null && !parents.contains(row.id())) {
                    kept.remove(row.id());
                    changed = true;
                }
            }
        }
        List<MapBody> out = new ArrayList<>(kept.size());
        for (Row row : kept.values()) {
            out.add(new MapBody(row.id(), row.dimension(), row.parent(), row.orbit(), row.size(), row.kind(),
                    icon(row.kind()), label(row.id()), isVisited(row, visited)));
        }
        return out;
    }

    /** Whether another body circles this one: such a body stays on the chart, as scenery, without its own world. */
    private static boolean hasMoons(Row row) {
        for (Row other : ROWS) {
            if (row.id().equals(other.parent())) {
                return true;
            }
        }
        return false;
    }

    /** The body standing for {@code dimension}, if the chart has one. */
    public static Optional<Identifier> bodyFor(@Nullable ResourceKey<Level> dimension) {
        if (dimension == null) {
            return Optional.empty();
        }
        for (Row row : ROWS) {
            if (dimension.equals(row.dimension())) {
                return Optional.of(row.id());
            }
        }
        return Optional.empty();
    }

    /** The icon for a kind of body. */
    public static Identifier icon(MapBody.Kind kind) {
        return switch (kind) {
            case STAR -> id("star");
            case PLANET -> id("planet");
            case MOON -> id("moon");
            case STATION -> id("station");
            case OTHER -> id("orbit");
        };
    }

    private static boolean isVisited(Row row, Set<Identifier> visited) {
        ResourceKey<Level> dimension = row.dimension();
        if (dimension == null) {
            return false;
        }
        return ModDimensions.OVERWORLD.equals(dimension) || visited.contains(dimension.identifier());
    }

    private static MapLabel label(Identifier body) {
        return MapLabel.translatable("map.body.nerospace." + body.getPath());
    }

    private static Row star(String path, int size) {
        return new Row(id(path), MapBody.Kind.STAR, null, null, 0, size);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, path);
    }
}
