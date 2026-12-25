package za.co.neroland.nerospace.world.planet.belt;

/**
 * The waystation rock as pure arithmetic, relative to the Docking Ring's centre block at (0, 0, 0): a flattened rock
 * whose flat top is one below the ring, with a ridge on the sunward (east) side that shades the ring.
 */
final class WaystationShape {

    static final int RADIUS = 9;
    static final int DEPTH = 7;
    static final int RIDGE_HEIGHT = 7;
    /** Natural rock is cleared above the pad this far up, so a rocket has a clear way down. */
    static final int CLEAR_HEIGHT = 48;
    static final int CLEAR_RADIUS = 7;

    enum Cell {
        /** Not part of the rock. */
        NONE,
        ROCK,
        /** The loose top layer. */
        DUST,
        /** The laid floor under and around the ring. */
        FLOOR
    }

    private WaystationShape() {
    }

    static Cell at(int x, int y, int z) {
        if (y < 0) {
            // The body: an ellipsoid cut flat at the top, wobbled so it reads as a rock.
            double wobble = 0.09D * Math.sin(x * 1.7D + z * 0.9D) + 0.07D * Math.cos(z * 1.3D - y * 1.1D);
            double r = sq(x / (double) RADIUS) + sq(z / (double) RADIUS) + sq((y + 1) / (double) DEPTH);
            if (r + wobble > 1.0D) {
                return Cell.NONE;
            }
            if (y == -1 && Math.max(Math.abs(x), Math.abs(z)) <= 2) {
                return Cell.FLOOR;
            }
            return y == -1 ? Cell.DUST : Cell.ROCK;
        }
        // The ridge: a leaning wall five blocks east of the ring, tallest in the middle.
        int height = RIDGE_HEIGHT - (z * z) / 5 - Math.max(0, x - 6) * 2;
        return x >= 5 && x <= 7 && y < height ? Cell.ROCK : Cell.NONE;
    }

    private static double sq(double v) {
        return v * v;
    }
}
