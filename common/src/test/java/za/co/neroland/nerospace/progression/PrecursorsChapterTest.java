package za.co.neroland.nerospace.progression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.compat.neroruins.NeroRuinsCompat;

/**
 * The Precursors chapter (2.15): mod-gated on NeroRuins, appended after every unconditional chapter, one gate-backed
 * step per trail world in trail order and then the finale. Pure: no registry, no platform service.
 */
class PrecursorsChapterTest {

    private static final int PRECURSORS = 27;

    @Test
    @DisplayName("Precursors is chapter 27, requires NeroRuins, and every chapter before it is unconditional")
    void appendedAndModGated() {
        StarGuide.Chapter chapter = StarGuide.CHAPTERS.get(PRECURSORS);
        assertEquals("precursors", chapter.id());
        assertEquals("neroruins", chapter.requiresMod());
        for (int i = 0; i < PRECURSORS; i++) {
            assertNull(StarGuide.CHAPTERS.get(i).requiresMod(), StarGuide.CHAPTERS.get(i).id());
            assertEquals(-1, StarGuide.conditionalBit(i));
        }
        assertEquals(0, StarGuide.conditionalBit(PRECURSORS));
    }

    @Test
    @DisplayName("steps read neroruins:trail/<world> in trail order, then neroruins:trail/complete; no advancement")
    void stepsReadTrailGates() {
        List<String> gates = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (StarGuide.Step step : StarGuide.CHAPTERS.get(PRECURSORS).steps()) {
            assertNotNull(step.gate(), step.id());
            assertNull(step.advancement(), step.id());
            assertFalse(step.hidden(), step.id());
            gates.add(step.gate().toString());
            ids.add(step.id());
        }
        assertEquals(List.of("neroruins:trail/luna", "neroruins:trail/mars", "neroruins:trail/cindara",
                "neroruins:trail/nyxara", "neroruins:trail/europa", "neroruins:trail/titan", "neroruins:trail/pluto",
                "neroruins:trail/complete"), gates);
        assertEquals(List.of("precursors_luna", "precursors_mars", "precursors_cindara", "precursors_nyxara",
                "precursors_europa", "precursors_titan", "precursors_pluto", "precursors_complete"), ids);
        assertEquals(8, Integer.bitCount(StarGuide.CHAPTERS.get(PRECURSORS).requiredMask()));
    }

    @Test
    @DisplayName("without NeroRuins the chapter is hidden; with it, it is shown in its place")
    void visibility() {
        assertEquals(0, StarGuide.availabilityMask(mod -> false));
        assertEquals(1, StarGuide.availabilityMask("neroruins"::equals));
        assertEquals(0, StarGuide.availabilityMask("neroeconomy"::equals));

        assertFalse(StarGuide.isAvailable(PRECURSORS, 0));
        assertTrue(StarGuide.isAvailable(PRECURSORS, 1));
        for (int i = 0; i < PRECURSORS; i++) {
            assertTrue(StarGuide.isAvailable(i, 0), "unconditional chapter " + i);
        }

        List<Integer> hidden = StarGuide.visibleChapters(0);
        assertEquals(StarGuide.CHAPTER_COUNT - 1, hidden.size());
        assertFalse(hidden.contains(PRECURSORS));
        List<Integer> shown = StarGuide.visibleChapters(1);
        assertEquals(StarGuide.CHAPTER_COUNT, shown.size());
        assertEquals(PRECURSORS, shown.get(PRECURSORS));
    }

    @Test
    @DisplayName("entry state follows the open gates: each step lights on its own; the chapter completes with all eight")
    void entryStateFromGates() {
        StarGuide.Chapter chapter = StarGuide.CHAPTERS.get(PRECURSORS);
        assertFalse(chapter.isComplete(0));
        int luna = 1;
        assertFalse(chapter.isComplete(luna));
        int allWorlds = (1 << 7) - 1;
        assertFalse(chapter.isComplete(allWorlds), "the finale is required too");
        assertTrue(chapter.isComplete(allWorlds | 1 << 7));
        for (int i = 0; i < chapter.steps().size(); i++) {
            assertTrue(chapter.isShown(i, 0), "no hidden trail step");
        }
    }

    @Test
    @DisplayName("the trail table fits the bitmask limits; the availability mask fits a 15-bit data slot")
    void limits() {
        int conditional = 0;
        for (StarGuide.Chapter chapter : StarGuide.CHAPTERS) {
            if (chapter.requiresMod() != null) {
                conditional++;
            }
        }
        assertTrue(conditional <= 15, "the availability mask is synced as a short");
        assertTrue(StarGuide.CHAPTERS.get(PRECURSORS).steps().size() <= 16);
        assertEquals(List.of("luna", "mars", "cindara", "nyxara", "europa", "titan", "pluto"),
                StarGuide.PRECURSOR_TRAIL);
    }

    @Test
    @DisplayName("the Ancient Ruin adds a Starlog Shard only with NeroRuins, the config on and the item registered")
    void shardRule() {
        assertTrue(NeroRuinsCompat.shardWanted(true, true, true));
        assertFalse(NeroRuinsCompat.shardWanted(false, true, true));
        assertFalse(NeroRuinsCompat.shardWanted(true, false, true));
        assertFalse(NeroRuinsCompat.shardWanted(true, true, false));
        assertEquals("neroruins:starlog_shard", NeroRuinsCompat.STARLOG_SHARD.toString());
    }
}
