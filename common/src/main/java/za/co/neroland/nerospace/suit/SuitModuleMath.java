package za.co.neroland.nerospace.suit;

import java.util.List;

/** Pure rules for the suit modules: what is switched on, what a module may draw, and how much it absorbs. */
public final class SuitModuleMath {

    /** Vanilla jump launch speed at jump strength 1 (blocks per tick). */
    public static final double BASE_JUMP = 0.42D;
    /** Vanilla gravity for a living entity (blocks per tick squared) at factor 1. */
    public static final double VANILLA_GRAVITY = 0.08D;
    /** Vanilla vertical drag per tick. */
    public static final double DRAG = 0.98D;
    /** Extra jump height the Leap Servos add, in blocks, at any gravity. */
    public static final double LEAP_EXTRA_BLOCKS = 1.5D;
    /** Below this gravity factor there is nothing to push against: no boost and no charge. */
    public static final double LEAP_MIN_GRAVITY = 0.05D;
    /** Stride Servos walk and sprint bonus, as a multiplier on base speed. */
    public static final double STRIDE_BONUS = 0.2D;
    /** Fall damage removed by each Shock Absorber. */
    public static final double SHOCK_PER_MODULE = 0.5D;
    /** Night vision below 200 ticks flickers on the client, so the visor keeps it above that. */
    public static final int VISOR_DURATION = 400;
    public static final int VISOR_REFRESH_BELOW = 300;
    public static final int GLIDE_DURATION = 40;
    public static final int GLIDE_REFRESH_BELOW = 20;
    /** Fall distance (blocks) before the Glide Fins open. */
    public static final double GLIDE_MIN_FALL = 1.0D;

    /** Result of an absorption: the damage taken off and the FE it costs. */
    public record Absorb(float absorbed, int cost) {
        public static final Absorb NONE = new Absorb(0.0F, 0);
    }

    /** Gravity factor below which Mag Boots grip and the Manoeuvring Thruster pushes. */
    public static final double LOW_GRAVITY = 0.5D;
    /** Blocks below the feet the Mag Boots still reach: a normal jump stays inside it. */
    public static final int MAG_REACH = 2;
    /** Manoeuvring Thruster speed, blocks a tick. */
    public static final double THRUST_SPEED = 0.25D;

    private SuitModuleMath() {
    }

    /** Modules with {@code id} in {@code loadout} that are installed and switched on. */
    public static int activeCount(SuitLoadout loadout, String id) {
        if (loadout == null || id == null) {
            return 0;
        }
        List<String> modules = loadout.modules();
        int n = 0;
        for (int i = 0; i < modules.size(); i++) {
            if (id.equals(modules.get(i)) && loadout.toggleOn(i)) {
                n++;
            }
        }
        return n;
    }

    public static boolean validPiece(int ordinal) {
        return ordinal >= 0 && ordinal < SuitPiece.values().length;
    }

    public static boolean validIndex(int index, int moduleCount) {
        return index >= 0 && index < moduleCount && index < 32;
    }

    /**
     * Energy a module may not draw below. A suit with a flight module keeps the fail-safe reserve for a
     * controlled descent; otherwise modules may run the battery flat.
     */
    public static int floor(boolean flightModule, int capacity, int reservePercent) {
        return flightModule ? SuitEnergyMath.reserve(capacity, reservePercent) : 0;
    }

    /** Whether {@code cost} can be drawn from {@code energy} without going under {@code floor}. */
    public static boolean canDraw(int energy, int cost, int floor) {
        return cost <= 0 || (long) energy - cost >= floor;
    }

    /**
     * Take up to {@code maxAbsorb} off {@code amount}, limited by what {@code available} FE pays for at
     * {@code costPerPoint} FE per damage point. A free cost (multiplier 0) absorbs the full allowance.
     */
    public static Absorb absorb(float amount, double maxAbsorb, int available, double costPerPoint) {
        if (amount <= 0.0F || maxAbsorb <= 0.0D) {
            return Absorb.NONE;
        }
        double wanted = Math.min(amount, maxAbsorb);
        if (costPerPoint <= 0.0D) {
            return new Absorb((float) wanted, 0);
        }
        if (available <= 0) {
            return Absorb.NONE;
        }
        double affordable = available / costPerPoint;
        double absorbed = Math.min(wanted, affordable);
        if (absorbed <= 0.0D) {
            return Absorb.NONE;
        }
        int cost = (int) Math.min(available, Math.ceil(absorbed * costPerPoint - 1.0E-9));
        return new Absorb((float) absorbed, Math.max(0, cost));
    }

    /** Share of fall damage the Shock Absorbers remove: 50 % each, 100 % with two. */
    public static double shockFraction(int modules) {
        return Math.max(0.0D, Math.min(1.0D, SHOCK_PER_MODULE * modules));
    }

    /** FE per damage point the Shock Absorbers charge (the cost is per heart, two points). */
    public static double shockCostPerPoint(double useMultiplier) {
        return Math.max(0.0D, SuitEnergyMath.SHOCK_PER_HEART * useMultiplier / 2.0D);
    }

    public static double shieldCostPerPoint(double useMultiplier) {
        return Math.max(0.0D, SuitEnergyMath.SHIELD_PER_POINT * useMultiplier);
    }

    /**
     * The Kinetic Shield takes hits from something moving: a mob or player, a projectile or a blast. It never
     * touches fall damage (the Shock Absorbers own that), anything that bypasses invulnerability, or the
     * environment (suffocation, heat, cold, radiation), so breathing and hazard shielding are never affected.
     */
    public static boolean shieldApplies(boolean directEntity, boolean projectile, boolean explosion, boolean fall,
            boolean bypassesInvulnerability) {
        if (fall || bypassesInvulnerability) {
            return false;
        }
        return directEntity || projectile || explosion;
    }

    /** Apex height (blocks) of a jump launched at {@code v} under vanilla physics at {@code gravity}. */
    public static double apex(double v, double gravity) {
        double g = VANILLA_GRAVITY * gravity;
        if (g <= 0.0D) {
            return Double.POSITIVE_INFINITY;
        }
        double y = 0.0D;
        double vy = v;
        for (int i = 0; i < 4000 && vy > 0.0D; i++) {
            y += vy;
            vy = (vy - g) * DRAG;
        }
        return y;
    }

    /**
     * Extra launch speed the Leap Servos add so a jump rises {@link #LEAP_EXTRA_BLOCKS} higher than the plain
     * jump at this gravity. In low gravity the plain jump is already high, so the boost shrinks with it instead
     * of multiplying it. Zero below {@link #LEAP_MIN_GRAVITY}.
     */
    public static double leapBoost(double gravity) {
        if (!(gravity >= LEAP_MIN_GRAVITY)) {
            return 0.0D;
        }
        double target = apex(BASE_JUMP, gravity) + LEAP_EXTRA_BLOCKS;
        double lo = BASE_JUMP;
        double hi = BASE_JUMP + 2.0D;
        for (int i = 0; i < 40; i++) {
            double mid = (lo + hi) / 2.0D;
            if (apex(mid, gravity) < target) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return Math.max(0.0D, hi - BASE_JUMP);
    }

    /** Whether a refreshed effect is needed: absent, or below the refresh mark. */
    public static boolean needsRefresh(boolean present, int remaining, int refreshBelow) {
        return !present || remaining < refreshBelow;
    }

    /** Compass octant from the player to a point: 0 north (-Z), 1 north-east, 2 east (+X) ... 7 north-west. */
    public static int bearing(int dx, int dz) {
        if (dx == 0 && dz == 0) {
            return 0;
        }
        double angle = Math.toDegrees(Math.atan2(dx, -dz));
        if (angle < 0) {
            angle += 360.0D;
        }
        return (int) Math.round(angle / 45.0D) % 8;
    }

    /** Toggle mask after removing the module at {@code index}: higher bits move down one place. */
    public static int removeToggleBit(int toggles, int index) {
        if (index < 0 || index >= 32) {
            return toggles;
        }
        int low = index == 0 ? 0 : toggles & ((1 << index) - 1);
        int high = index >= 31 ? 0 : (toggles >>> (index + 1)) << index;
        return low | high;
    }

    /** A weak pull, but still a pull: zero-gravity and Gravity Shard ground are left alone. */
    public static boolean lowGravity(double factor) {
        return factor > 0.0D && factor < LOW_GRAVITY;
    }

    /**
     * The thruster's velocity for the held keys: up, down and along the look, combined and brought to
     * {@link #THRUST_SPEED}. {@code null} when they cancel out.
     */
    public static double[] thrust(double lookX, double lookY, double lookZ, boolean up, boolean down,
            boolean forward) {
        double x = forward ? lookX : 0.0D;
        double y = (forward ? lookY : 0.0D) + (up ? 1.0D : 0.0D) - (down ? 1.0D : 0.0D);
        double z = forward ? lookZ : 0.0D;
        double length = Math.sqrt(x * x + y * y + z * z);
        if (length < 1.0E-3D) {
            return null;
        }
        double k = THRUST_SPEED / length;
        return new double[] {x * k, y * k, z * k};
    }
}
