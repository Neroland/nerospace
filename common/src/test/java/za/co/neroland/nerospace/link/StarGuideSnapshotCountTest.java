package za.co.neroland.nerospace.link;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import net.minecraft.resources.Identifier;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.progression.StarGuide;

/** The companion's Star Guide counts: a completed hidden bonus step never counts toward a chapter. */
class StarGuideSnapshotCountTest {

    private static StarGuide.Step step(String id, boolean hidden) {
        return new StarGuide.Step(id, () -> null, Identifier.fromNamespaceAndPath("nerospace", "test/" + id), hidden);
    }

    @Test
    void chapterCompletionCountsOnlyRequiredSteps() {
        StarGuide.Chapter chapter = new StarGuide.Chapter("test",
                List.of(step("a", false), step("bonus", true), step("b", false)));
        int all = 0b111;
        assertEquals(2, NerospaceLinkSnapshots.requiredStepsComplete(chapter, all), "the hidden bonus is not counted");
        assertTrue(chapter.isComplete(all));
        assertEquals(1, NerospaceLinkSnapshots.requiredStepsComplete(chapter, 0b011), "a + bonus = one required step");
        assertEquals(0, NerospaceLinkSnapshots.requiredStepsComplete(chapter, 0b010));
    }

    /**
     * 2.4.0: Europa adds one chapter with five required steps (its hidden step does not count). 2.7.0: Titan adds
     * one more with five required steps.
     */
    @Test
    void totalsIncludeEuropa() {
        // 2.15: the Precursors chapter (index 27) exists but counts only when NeroRuins is loaded.
        // 2.27: Packing (index 29) adds three steps.
        assertEquals(30, StarGuide.CHAPTER_COUNT);
        assertEquals(144, StarGuide.totalSteps());
        assertEquals(144, StarGuide.totalSteps(0));
        assertEquals(152, StarGuide.totalSteps(1));
    }

    /**
     * The planets section iterates {@code NerospacePlanets.all()}, so Europa appears with no schema change: eight
     * entries (the station and seven worlds), Europa in its place.
     */
    @Test
    void planetsSectionPicksUpEuropa() {
        assertEquals(19, za.co.neroland.nerospace.api.NerospacePlanets.all().size());
        assertEquals(za.co.neroland.nerospace.api.NerospacePlanets.EUROPA,
                za.co.neroland.nerospace.api.NerospacePlanets.all().get(7));
        assertEquals(za.co.neroland.nerospace.api.NerospacePlanets.TITAN,
                za.co.neroland.nerospace.api.NerospacePlanets.all().get(8));
        assertEquals(6, NerospaceLinkModule.SCHEMA_VERSION);
    }
}
