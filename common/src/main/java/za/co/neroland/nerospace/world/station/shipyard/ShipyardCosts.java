package za.co.neroland.nerospace.world.station.shipyard;

import java.util.List;

/**
 * What a Shipyard Fabricator builds and what each build takes, before the discount. Pure Java: items are registry
 * paths of this mod (or full ids of another), and a part that a tag also names accepts anything in that tag. Every row holds the ground
 * recipe's own ingredients (a block of ingots counted as nine), so with the discount a build is never dearer than
 * the crafting grid; {@code ShipyardCostsTest} holds the table to the recipe files.
 */
public final class ShipyardCosts {

    private static final Part CANISTER = new Part("", "rocket_fuel_canister", 1);

    /** One ingredient. {@code tag} is a full item tag id, or empty for exactly {@code item}. */
    public record Part(String tag, String item, int count) {
    }

    /** Everything the yard builds, in the screen's order. An item that is not registered is not offered. */
    public enum Product {
        ROCKET_TIER_1("rocket_tier_1", 600, nerosteel(14), CANISTER),
        ROCKET_TIER_2("rocket_tier_2", 900, one("rocket_tier_1"), nerosteel(15), CANISTER),
        ROCKET_TIER_3("rocket_tier_3", 1200, one("rocket_tier_2"), nerosteel(13), new Part("", "station_wall", 2),
                CANISTER),
        ROCKET_TIER_4("rocket_tier_4", 1500, one("rocket_tier_3"), nerosteel(13),
                new Part("c:gems/cindrite", "cindrite", 2), CANISTER),
        CARGO_ROCKET("cargo_rocket", 1200, one("rocket_tier_2"), nerosteel(6), one("cargo_hull"), CANISTER),
        SURVEY_SATELLITE("survey_satellite", 600, one("satellite_frame"), one("survey_scanner"),
                one("minecraft:spyglass")),
        RELAY_SATELLITE("relay_satellite", 600, one("satellite_frame"), one("minecraft:lightning_rod"),
                new Part("", "minecraft:copper_block", 2), one("minecraft:ender_pearl")),
        WATCH_SATELLITE("watch_satellite", 600, one("satellite_frame"), one("meteor_tracker"),
                one("minecraft:clock"));

        private final String item;
        private final int ticks;
        private final List<Part> parts;

        Product(String item, int ticks, Part... parts) {
            this.item = item;
            this.ticks = ticks;
            this.parts = List.of(parts);
        }

        /** Registry path of what is built. */
        public String item() {
            return this.item;
        }

        /** Build time in ticks at normal machine speed. */
        public int ticks() {
            return this.ticks;
        }

        /** The ground recipe's ingredients. */
        public List<Part> parts() {
            return this.parts;
        }
    }

    private ShipyardCosts() {
    }

    /** How many of a part a build takes at {@code discountPercent}: rounded up, and always at least one. */
    public static int needed(Part part, int discountPercent) {
        int discount = Math.max(0, Math.min(100, discountPercent));
        return Math.max(1, (part.count() * (100 - discount) + 99) / 100);
    }

    /** Whether {@code have[i]} covers every part of {@code product}. */
    public static boolean covers(Product product, int[] have, int discountPercent) {
        for (int i = 0; i < product.parts().size(); i++) {
            if (have[i] < needed(product.parts().get(i), discountPercent)) {
                return false;
            }
        }
        return true;
    }

    /** The next offered product after {@code from} in direction {@code step}; {@code from} when there is no other. */
    public static int step(int from, int step, boolean[] offered) {
        int n = offered.length;
        for (int k = 1; k < n; k++) {
            int i = Math.floorMod(from + step * k, n);
            if (offered[i]) {
                return i;
            }
        }
        return from;
    }

    private static Part nerosteel(int ingots) {
        return new Part("c:ingots/nerosteel", "nerosteel_ingot", ingots);
    }

    private static Part one(String item) {
        return new Part("", item, 1);
    }
}
