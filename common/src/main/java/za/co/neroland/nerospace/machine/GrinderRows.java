package za.co.neroland.nerospace.machine;

import java.util.List;

/**
 * The grinder's Europa, Titan and Asteroid Belt rows as plain ids (no Minecraft types, JUnit-tested). {@link GrinderRecipes} resolves them
 * after its older rows, so nothing that ground before grinds differently. Each row gives the block's or item's
 * smallest ordinary yield, so grinding never beats mining.
 */
public final class GrinderRows {

    /** One row: an input item id, an output item id and the output count. */
    public record Row(String input, String output, int count) {
    }

    /** Appended in 2.4.0; order is the display order. */
    public static final List<Row> EUROPA = List.of(
            new Row("nerolandcore:raw_vent_sulfide", "nerospace:sulfur", 2),
            new Row("nerospace:smoker_chimney", "nerolandcore:raw_vent_sulfide", 1),
            new Row("nerospace:deuterium_ice", "nerospace:deuterium_shard", 1),
            new Row("nerospace:oxidant_ice", "nerospace:oxidant_crystal", 1),
            new Row("nerolandcore:brine_salt_ore", "nerolandcore:brine_salt", 2),
            new Row("nerolandcore:vent_sulfide_ore", "nerolandcore:raw_vent_sulfide", 1));

    /**
     * Appended in 2.7.0: Titan. Tholin Sand grinds to Tholin Resin (the only source of resin besides the Methane
     * Skimmer and the Hazeborn), and Neroland Core's clathrate ore to its raw drop.
     */
    public static final List<Row> TITAN = List.of(
            new Row("nerospace:tholin_sand", "nerospace:tholin_resin", 1),
            new Row("nerolandcore:clathrate_ore", "nerolandcore:methane_clathrate", 1));

    /** Appended in 2.23.0: the Asteroid Belt's ice. Two shards, one more than a plain pick gets, for carrying the block home. */
    public static final List<Row> BELT = List.of(
            new Row("nerolandcore:volatile_ice", "nerolandcore:volatile_ice_shard", 2));

    private GrinderRows() {
    }

    /** The row for an input id, or null. Europa's rows first, then Titan's, then the belt's. */
    public static Row find(String inputId) {
        for (Row r : EUROPA) {
            if (r.input().equals(inputId)) {
                return r;
            }
        }
        for (Row r : TITAN) {
            if (r.input().equals(inputId)) {
                return r;
            }
        }
        for (Row r : BELT) {
            if (r.input().equals(inputId)) {
                return r;
            }
        }
        return null;
    }
}
