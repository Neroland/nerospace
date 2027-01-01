package za.co.neroland.nerospace.progression;

import java.util.List;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerolandcore.deed.Deeds;
import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.world.planet.Planets;

/**
 * What Nerospace tells Neroland Core's deeds each time a player does it, so that another mod (NeroTrophies' Trophy
 * Seasons) can count it. Nothing is stored here and no player is logged. The ids are a public contract: never rename one.
 */
public final class SpaceDeeds {

    /** Was aboard a rocket that left for its destination. Cargo and demo rockets carry nobody, so they never count. */
    public static final Identifier ROCKET_LAUNCHED = id("rocket_launched");
    /** Was aboard a rocket that touched down on a planet or moon (a space station is not one). */
    public static final Identifier PLANET_LANDED = id("planet_landed");
    /** Sent up or refuelled a satellite from a Ground Station. */
    public static final Identifier SATELLITE_LAUNCHED = id("satellite_launched");

    public static final List<Identifier> ALL = List.of(ROCKET_LAUNCHED, PLANET_LANDED, SATELLITE_LAUNCHED);

    private SpaceDeeds() {
    }

    /** Everyone in {@code crew} left for another place together. */
    public static void launched(List<ServerPlayer> crew) {
        crew.forEach(player -> Deeds.report(player, ROCKET_LAUNCHED));
    }

    /** {@code player} got out of a rocket that has just touched down. */
    public static void landed(ServerPlayer player) {
        if (Planets.get(player.level().dimension()) != null) {
            Deeds.report(player, PLANET_LANDED);
        }
    }

    /** {@code player} sent a satellite, or fuel for one, into space. */
    public static void satelliteLaunched(ServerPlayer player) {
        Deeds.report(player, SATELLITE_LAUNCHED);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, path);
    }
}
