package za.co.neroland.nerospace.suit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.suit.SuitScannerRules.Refusal;

/** The Survey Scanner key's refusals, the outline window and the ore colours. */
class SuitScannerKeyTest {

    @Test
    void refusalsInOrder() {
        assertEquals(Refusal.NO_SCANNER, SuitScannerRules.refusal(false, true, false, true, 0, true));
        assertEquals(Refusal.INCOMPLETE_SUIT, SuitScannerRules.refusal(true, false, true, false, 50, false));
        assertEquals(Refusal.BREACHED, SuitScannerRules.refusal(true, true, true, false, 50, false));
        assertEquals(Refusal.SWITCHED_OFF, SuitScannerRules.refusal(true, true, false, false, 50, false));
        assertEquals(Refusal.COOLING_DOWN, SuitScannerRules.refusal(true, true, false, true, 1, false));
        assertEquals(Refusal.NO_POWER, SuitScannerRules.refusal(true, true, false, true, 0, false));
        assertEquals(Refusal.NONE, SuitScannerRules.refusal(true, true, false, true, -5, true));
    }

    @Test
    void everyRefusalNamesALangKey() {
        assertNull(Refusal.NONE.messageKey());
        for (Refusal r : Refusal.values()) {
            if (r != Refusal.NONE) {
                assertTrue(r.messageKey().startsWith("message.nerospace.suit.scan_"), r.name());
            }
        }
        assertEquals("message.nerospace.suit.scan_cooldown", Refusal.COOLING_DOWN.messageKey());
        assertEquals("message.nerospace.suit.scan_power", Refusal.NO_POWER.messageKey());
    }

    @Test
    void cooldownSecondsRoundUp() {
        assertEquals(0, SuitScannerRules.secondsLeft(0));
        assertEquals(0, SuitScannerRules.secondsLeft(-3));
        assertEquals(1, SuitScannerRules.secondsLeft(1));
        assertEquals(1, SuitScannerRules.secondsLeft(20));
        assertEquals(2, SuitScannerRules.secondsLeft(21));
        assertEquals(5, SuitScannerRules.secondsLeft(100));
    }

    @Test
    void outlinesHoldThenBlinkOutThenExpire() {
        assertTrue(SuitScanMarks.liveAge(0));
        assertTrue(SuitScanMarks.liveAge(SuitScanMarks.MARK_TICKS - 1));
        assertFalse(SuitScanMarks.liveAge(SuitScanMarks.MARK_TICKS));
        assertFalse(SuitScanMarks.liveAge(-1));
        for (int age = 0; age <= SuitScanMarks.MARK_TICKS - SuitScanMarks.FADE_TICKS; age++) {
            assertTrue(SuitScanMarks.outlineShown(age), "steady at " + age);
        }
        int on = 0;
        int off = 0;
        for (int age = SuitScanMarks.MARK_TICKS - SuitScanMarks.FADE_TICKS + 1; age < SuitScanMarks.MARK_TICKS; age++) {
            if (SuitScanMarks.outlineShown(age)) {
                on++;
            } else {
                off++;
            }
        }
        assertTrue(on > 0 && off > 0, "blinks in the fade window");
        assertFalse(SuitScanMarks.outlineShown(SuitScanMarks.MARK_TICKS));
        assertFalse(SuitScanMarks.outlineShown(-1));
    }

    @Test
    void oreColours() {
        assertEquals(0x4AEDD9, SuitScanColours.of("deepslate_diamond_ore", 0x707070));
        assertEquals(0xFCEE4B, SuitScanColours.of("nether_gold_ore", 0x700200));
        assertEquals(0xB04DFF, SuitScanColours.of("nerosium_ore", 0x707070));
        // Unknown family: a coloured map colour is used, a grey one falls back to the scanner cyan.
        assertEquals(0x00AA33, SuitScanColours.of("mystery_ore", 0x00AA33));
        assertEquals(SuitScanColours.DEFAULT, SuitScanColours.of("mystery_ore", 0x707070));
        assertEquals(SuitScanColours.DEFAULT, SuitScanColours.of(null, 0));
    }
}
