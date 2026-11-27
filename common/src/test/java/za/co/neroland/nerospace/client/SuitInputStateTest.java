package za.co.neroland.nerospace.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.suit.SuitControl;

class SuitInputStateTest {

    @Test
    void doubleTapFiresOnTheSecondQuickPressOnly() {
        SuitInputState.DoubleTap tap = new SuitInputState.DoubleTap(7);
        assertFalse(tap.update(true, 1));
        assertFalse(tap.update(false, 2));
        assertTrue(tap.update(true, 5));
        assertFalse(tap.update(true, 6), "holding is not another tap");
        assertFalse(tap.update(false, 7));
        assertFalse(tap.update(true, 8), "a third press starts a new pair");
    }

    @Test
    void slowPressesAreNotADoubleTap() {
        SuitInputState.DoubleTap tap = new SuitInputState.DoubleTap(7);
        assertFalse(tap.update(true, 1));
        assertFalse(tap.update(false, 2));
        assertFalse(tap.update(true, 20));
        assertFalse(tap.update(false, 21));
        assertTrue(tap.update(true, 24));
    }

    @Test
    void sendsOnlyWhenTheMaskChanges() {
        SuitInputState state = new SuitInputState();
        assertEquals(SuitInputState.NO_SEND, state.sample(true, false, false, false, false));
        assertEquals(SuitControl.INPUT_SNEAK, state.sample(true, false, true, false, false));
        assertEquals(SuitInputState.NO_SEND, state.sample(true, false, true, false, false));
        assertEquals(SuitControl.INPUT_SNEAK | SuitControl.INPUT_BRAKE, state.sample(true, false, true, false, true));
        assertEquals(0, state.sample(true, false, false, false, false));
    }

    @Test
    void engageIsSetForExactlyOneSend() {
        SuitInputState state = new SuitInputState();
        assertEquals(SuitControl.INPUT_JUMP, state.sample(true, true, false, false, false));
        assertEquals(0, state.sample(true, false, false, false, false));
        int engaged = state.sample(true, true, false, false, false);
        assertEquals(SuitControl.INPUT_JUMP | SuitControl.INPUT_ENGAGE, engaged);
        assertEquals(SuitControl.INPUT_JUMP, state.sample(true, true, false, false, false));
        assertEquals(SuitInputState.NO_SEND, state.sample(true, true, false, false, false));
    }

    @Test
    void nothingIsSentWithoutAFlightModule() {
        SuitInputState state = new SuitInputState();
        assertEquals(SuitInputState.NO_SEND, state.sample(false, true, true, true, true));
        assertEquals(SuitControl.INPUT_JUMP, state.sample(true, true, false, false, false));
        assertEquals(SuitInputState.NO_SEND, state.sample(false, true, false, false, false));
        assertEquals(SuitControl.INPUT_JUMP, state.sample(true, true, false, false, false),
                "after a reset the held mask is sent again");
    }

    @Test
    void composeStaysInsideTheServerMask() {
        int all = SuitInputState.compose(true, true, true, true, true);
        assertEquals(SuitControl.INPUT_MASK, all);
    }
}
