package za.co.neroland.nerospace.progression;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerolandcore.progression.ProgressionGates;

import za.co.neroland.nerospace.progression.StarGuide.Chapter;
import za.co.neroland.nerospace.progression.StarGuide.Step;

/**
 * Server-side progression queries: completion is read straight from the player's advancements — the
 * guide never keeps its own completion state. Unresolvable advancement ids (a step whose advancement
 * is missing from the datapack) count as incomplete. A gate-backed step (the Precursors chapter, shown only with
 * NeroRuins) reads a Neroland Core record gate by id instead.
 *
 * <p>Cross-loader port: pure vanilla (advancement manager); identical to the standalone mod.</p>
 */
public final class StarGuideProgress {

    private StarGuideProgress() {
    }

    /** Whether {@code step} is complete for {@code player}. */
    public static boolean isComplete(ServerPlayer player, Step step) {
        Identifier gate = step.gate();
        if (gate != null) {
            // A Core record gate (the Precursors chapter: NeroRuins' trail gates, read by id, never opened here).
            return ProgressionGates.isOpen(player, gate);
        }
        Identifier advancement = step.advancement();
        if (advancement == null) {
            return false;
        }
        ServerAdvancementManager manager = player.level().getServer().getAdvancements();
        AdvancementHolder holder = manager.get(advancement);
        return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
    }

    /** Per-chapter completion bitmask (bit i = step i complete). */
    public static int chapterMask(ServerPlayer player, int chapterIndex) {
        if (!StarGuide.isAvailable(chapterIndex, StarGuide.availableMask())) {
            return 0; // a mod-gated chapter whose mod is absent is not read at all
        }
        Chapter chapter = StarGuide.CHAPTERS.get(chapterIndex);
        int mask = 0;
        for (int i = 0; i < chapter.steps().size(); i++) {
            if (isComplete(player, chapter.steps().get(i))) {
                mask |= 1 << i;
            }
        }
        return mask;
    }

    /**
     * The icon of the player's FIRST incomplete step in chapter order — the pedestal hologram's
     * "you are here" marker. EMPTY once everything is complete (the hologram falls back to the book).
     */
    public static ItemStack nextStepIcon(ServerPlayer player) {
        int available = StarGuide.availableMask();
        for (int c = 0; c < StarGuide.CHAPTER_COUNT; c++) {
            if (!StarGuide.isAvailable(c, available)) {
                continue;
            }
            for (Step step : StarGuide.CHAPTERS.get(c).steps()) {
                if (!step.hidden() && !isComplete(player, step)) {
                    return step.iconStack();
                }
            }
        }
        return ItemStack.EMPTY;
    }
}
