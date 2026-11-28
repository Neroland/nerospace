package za.co.neroland.nerospace.world.planet.titan;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerospace.world.planet.HazardOrderRules.SuitClass;

/**
 * Pure rules for liquid methane (no Minecraft types, JUnit-tested). Swimming in it is frigid cold exposure: the freeze
 * meter climbs as in powder snow unless the swimmer is a native creature or a player in a full Cryo or Adaptive Weave
 * suit. Vanilla takes {@link #VANILLA_THAW} off the meter every tick the entity is not in powder snow, so the methane
 * adds that back plus {@link #FREEZE_PER_TICK}.
 */
public final class MethaneRules {

    /** Net freeze ticks gained per tick in methane (powder snow gains 1). */
    public static final int FREEZE_PER_TICK = 1;
    /** What vanilla removes per tick outside powder snow. */
    public static final int VANILLA_THAW = 2;

    private MethaneRules() {
    }

    /**
     * Whether methane chills this entity.
     *
     * @param player      the entity is a player
     * @param suit        the player's worn suit class (ignored for non-players; null reads as no suit)
     * @param nativeFauna the entity is native to a Nerospace planet
     */
    public static boolean chills(boolean player, @Nullable SuitClass suit, boolean nativeFauna) {
        if (nativeFauna) {
            return false;
        }
        if (!player) {
            return true;
        }
        return suit != SuitClass.CRYO && suit != SuitClass.ADAPTIVE;
    }

    /**
     * The freeze meter after one tick in methane. Capped at {@code required + VANILLA_THAW}, so it still reads fully
     * frozen after vanilla's thaw step whichever order the two run in.
     */
    public static int frozenTicksAfter(int current, int required) {
        int cap = Math.max(0, required) + VANILLA_THAW;
        return Math.min(cap, Math.max(0, current) + FREEZE_PER_TICK + VANILLA_THAW);
    }
}
