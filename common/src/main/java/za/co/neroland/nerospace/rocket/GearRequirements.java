package za.co.neroland.nerospace.rocket;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.nerospace.api.Hazard;
import za.co.neroland.nerospace.api.TemperatureBand;
import za.co.neroland.nerospace.suit.SuitIds;
import za.co.neroland.nerospace.world.planet.HazardOrderRules;
import za.co.neroland.nerospace.world.planet.PlanetDefinition;

/**
 * What a destination asks of the rocket and the suit, and whether a worn loadout already meets each line.
 * Pure: the screen passes the rocket tier and a snapshot of the suit. Acid and pressure are linings, not a new
 * {@link Hazard}, so an older client of the public hazard enum still reads heat, cold and radiation only.
 */
public final class GearRequirements {

    public enum Kind {
        TIER, OXYGEN, THERMAL, CRYO, TIER2, RAD, ACID, PRESSURE
    }

    public record Need(Kind kind, String moduleId, int tier, boolean met) {
    }

    /** Suit facts the screen can read off the client player. */
    public record Worn(HazardOrderRules.SuitClass suit, boolean rad, boolean acid, boolean pressure) {
        public static final Worn NONE = new Worn(HazardOrderRules.SuitClass.NONE, false, false, false);

        public boolean adaptive() {
            return this.suit == HazardOrderRules.SuitClass.ADAPTIVE;
        }
    }

    private GearRequirements() {
    }

    public static boolean acidWorld(String langId) {
        return "venus".equals(langId);
    }

    public static boolean pressureWorld(String langId) {
        return "jupiter".equals(langId) || "saturn".equals(langId) || "uranus".equals(langId)
                || "neptune".equals(langId);
    }

    public static List<Need> forPlanet(PlanetDefinition planet, int rocketTier, Worn worn) {
        List<Need> needs = new ArrayList<>();
        if (planet == null) {
            return needs;
        }
        int tier = planet.unlockTier();
        needs.add(new Need(Kind.TIER, null, tier, rocketTier >= tier));
        if (planet.traits().airless()) {
            needs.add(new Need(Kind.OXYGEN, SuitIds.LIFE_SUPPORT_TANK, 0,
                    worn.suit() != HazardOrderRules.SuitClass.NONE));
        }
        Hazard hazard = planet.traits().hazard();
        boolean frigid = planet.traits().temperatureBand() == TemperatureBand.FRIGID;
        if (hazard == Hazard.HEAT) {
            needs.add(new Need(Kind.THERMAL, SuitIds.THERMAL_WEAVE, 0,
                    worn.suit() == HazardOrderRules.SuitClass.THERMAL || worn.adaptive()));
        }
        if (hazard == Hazard.COLD && frigid) {
            needs.add(new Need(Kind.CRYO, SuitIds.CRYO_WEAVE, 0,
                    worn.suit() == HazardOrderRules.SuitClass.CRYO || worn.adaptive()));
        } else if (hazard == Hazard.COLD) {
            needs.add(new Need(Kind.TIER2, SuitIds.PLATING_MK2, 0, tier2(worn)));
        }
        if (hazard == Hazard.RADIATION || planet.traits().radiation() >= 2) {
            needs.add(new Need(Kind.RAD, SuitIds.RAD_LINING, 0, worn.rad() || worn.adaptive()));
        }
        if (acidWorld(planet.langId())) {
            needs.add(new Need(Kind.ACID, SuitIds.ACID_LINING, 0, worn.acid() || worn.adaptive()));
        }
        if (pressureWorld(planet.langId())) {
            needs.add(new Need(Kind.PRESSURE, SuitIds.PRESSURE_LINING, 0, worn.pressure() || worn.adaptive()));
        }
        return List.copyOf(needs);
    }

    private static boolean tier2(Worn worn) {
        return worn.suit() == HazardOrderRules.SuitClass.T2 || worn.suit() == HazardOrderRules.SuitClass.THERMAL
                || worn.suit() == HazardOrderRules.SuitClass.CRYO || worn.adaptive();
    }

    /** Lang key for a need that is not the rocket tier. */
    public static String langKey(Kind kind) {
        return switch (kind) {
            case TIER -> "gui.nerospace.rocket.gear.tier";
            case OXYGEN -> "gui.nerospace.rocket.gear.oxygen";
            case THERMAL -> "item.nerospace.thermal_weave";
            case CRYO -> "item.nerospace.cryo_weave";
            case TIER2 -> "gui.nerospace.rocket.gear.tier2";
            case RAD -> "item.nerospace.rad_lining";
            case ACID -> "item.nerospace.acid_lining";
            case PRESSURE -> "item.nerospace.pressure_lining";
        };
    }
}
