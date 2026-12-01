package za.co.neroland.nerospace.client;

import za.co.neroland.nerospace.suit.SuitControl;

/**
 * Pure client-side input sampler for suit flight: folds the held keys into a {@link SuitControl} bitmask, detects a
 * double-tapped jump (the Flight Harness engage gesture) and reports a mask only when it changed. The ENGAGE bit is
 * set for exactly one send. No game types, so it is unit-tested.
 */
public final class SuitInputState {

    /** Two jump presses at most this many ticks apart are a double tap. */
    public static final int DOUBLE_TAP_TICKS = 7;
    /** Nothing to send this tick. */
    public static final int NO_SEND = -1;

    private final DoubleTap jumpTap = new DoubleTap(DOUBLE_TAP_TICKS);
    private int lastSent;
    private int tick;

    /**
     * Sample one client tick.
     *
     * @param eligible a suit chest with a Jump-Jet or Flight Harness is worn
     * @return the mask to send, or {@link #NO_SEND}
     */
    public int sample(boolean eligible, boolean jump, boolean sneak, boolean sprint, boolean brake) {
        this.tick++;
        if (!eligible) {
            reset();
            return NO_SEND;
        }
        boolean engage = this.jumpTap.update(jump, this.tick);
        int mask = compose(jump, sneak, sprint, brake, engage);
        if (mask == this.lastSent) {
            return NO_SEND;
        }
        this.lastSent = mask;
        return mask;
    }

    /** Forget held state (suit off, world left). The next eligible sample sends any non-zero mask. */
    public void reset() {
        this.lastSent = 0;
        this.jumpTap.reset();
    }

    public static int compose(boolean jump, boolean sneak, boolean sprint, boolean brake, boolean engage) {
        int mask = 0;
        if (jump) {
            mask |= SuitControl.INPUT_JUMP;
        }
        if (sneak) {
            mask |= SuitControl.INPUT_SNEAK;
        }
        if (sprint) {
            mask |= SuitControl.INPUT_SPRINT;
        }
        if (brake) {
            mask |= SuitControl.INPUT_BRAKE;
        }
        if (engage) {
            mask |= SuitControl.INPUT_ENGAGE;
        }
        return mask & SuitControl.INPUT_MASK;
    }

    /** Rising-edge double-tap detector over a monotonic tick. */
    public static final class DoubleTap {

        private final int window;
        private boolean wasDown;
        private int lastPress;
        private boolean armed;

        public DoubleTap(int window) {
            this.window = window;
        }

        /** @return true on the press that completes a double tap (a third quick press starts a new pair) */
        public boolean update(boolean down, int tick) {
            boolean fire = false;
            if (down && !this.wasDown) {
                if (this.armed && tick - this.lastPress <= this.window) {
                    fire = true;
                    this.armed = false;
                } else {
                    this.armed = true;
                    this.lastPress = tick;
                }
            }
            this.wasDown = down;
            return fire;
        }

        public void reset() {
            this.wasDown = false;
            this.armed = false;
        }
    }
}
