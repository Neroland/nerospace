package za.co.neroland.nerospace.rocket;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.ToIntFunction;

/**
 * What to pack for a trip: advice for the rocket console's "Bring" list, never a condition for a launch. Pure: the
 * screen passes what the trip is and how many of each thing the player carries.
 */
public final class PackingList {

    /** Fuel one Rocket Fuel Canister or Bucket holds, in millibuckets. */
    public static final int CONTAINER_MB = 1_000;
    /** The Hull Plating a Habitat Ring takes, the first module most stations grow. */
    public static final int HULL_PLATING = 64;

    /** One thing to bring, with the item ids that count as it (none: the screen decides, by tag or component). */
    public enum Kind {
        FUEL("nerospace:rocket_fuel_canister", "nerospace:rocket_fuel_bucket"),
        CHARTER("nerospace:station_charter"),
        OXYGEN("nerospace:oxygen_generator"),
        POWER("nerospace:solar_panel", "nerospace:solar_panel_t2", "nerospace:solar_panel_t3",
                "nerospace:passive_generator", "nerospace:combustion_generator"),
        SOLAR_WING("nerospace:solar_wing"),
        PIPES("nerospace:universal_pipe"),
        HULL("nerospace:hull_plating"),
        PICKAXE,
        FOOD,
        BED;

        private final Set<String> items;

        Kind(String... items) {
            this.items = Set.of(items);
        }

        public Set<String> items() {
            return this.items;
        }

        public String nameKey() {
            return "gui.nerospace.rocket.pack." + name().toLowerCase(java.util.Locale.ROOT);
        }

        /** Lang key of the sentence that says what the thing is for. */
        public String whyKey() {
            return nameKey() + ".why";
        }
    }

    /** One row: bring {@code count} of {@code kind}; a count of 0 is fuel the tank already holds for the way home. */
    public record Need(Kind kind, int count, boolean met) {
    }

    /** Where the rocket is going. */
    public enum Trip {
        /** Back to the Overworld: nothing to pack. */
        HOME,
        /** A station that already stands. */
        STATION,
        /** A new station, or the shared platform: a charter founds a station of your own. */
        NEW_STATION,
        /** A world with air to breathe. */
        WORLD,
        AIRLESS_WORLD
    }

    private PackingList() {
    }

    /**
     * How many canisters to bring for a flight back that costs the same: what the tank can't cover with the fuel it
     * has left on arrival.
     */
    public static int canistersHome(int fuel, int cost) {
        int missing = cost - Math.max(0, fuel - cost);
        return missing <= 0 ? 0 : (missing + CONTAINER_MB - 1) / CONTAINER_MB;
    }

    /** The list for {@code trip}; {@code carried} says how many of each kind the player has with them. */
    public static List<Need> of(Trip trip, int fuel, int cost, ToIntFunction<Kind> carried) {
        List<Need> out = new ArrayList<>();
        if (trip == Trip.HOME) {
            return out;
        }
        add(out, Kind.FUEL, canistersHome(fuel, Math.max(0, cost)), carried);
        switch (trip) {
            case NEW_STATION, STATION -> {
                if (trip == Trip.NEW_STATION) {
                    add(out, Kind.CHARTER, 1, carried);
                }
                add(out, Kind.SOLAR_WING, 1, carried);
                add(out, Kind.PIPES, 1, carried);
                add(out, Kind.HULL, HULL_PLATING, carried);
            }
            case AIRLESS_WORLD -> {
                add(out, Kind.OXYGEN, 1, carried);
                add(out, Kind.POWER, 1, carried);
                add(out, Kind.PIPES, 1, carried);
                add(out, Kind.PICKAXE, 1, carried);
            }
            default -> add(out, Kind.PICKAXE, 1, carried);
        }
        add(out, Kind.FOOD, 1, carried);
        add(out, Kind.BED, 1, carried);
        return List.copyOf(out);
    }

    private static void add(List<Need> out, Kind kind, int count, ToIntFunction<Kind> carried) {
        out.add(new Need(kind, count, count <= 0 || carried.applyAsInt(kind) >= count));
    }
}
