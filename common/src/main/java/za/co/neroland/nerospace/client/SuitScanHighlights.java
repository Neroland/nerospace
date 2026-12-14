package za.co.neroland.nerospace.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.state.BlockState;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.math.Transformation;

import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.mixin.BlockDisplayScanAccess;
import za.co.neroland.nerospace.mixin.DisplayScanAccess;
import za.co.neroland.nerospace.mixin.EntityScanAccess;
import za.co.neroland.nerospace.network.SuitScanPayload;
import za.co.neroland.nerospace.suit.SuitScanMarks;

/**
 * Client side of the Survey Scanner: shows the ores one pulse marked for {@link SuitScanMarks#MARK_TICKS}.
 *
 * <p><b>Outline</b> (client setting {@code suit.scanner.outline}, on by default): each marked ore gets a client-only
 * glowing block display, a full-bright copy of the ore 2% larger than the block, with its glow colour set to the
 * ore's colour. Vanilla's entity-outline pass draws glowing entities through terrain, so the coloured outline shows
 * through walls on every Minecraft line Nerospace supports (display entities exist since 1.19.4), without any
 * per-version render hook. The entities exist only in the local client level: the server never hears of them,
 * nothing collides with them and they are never saved. In the last {@link SuitScanMarks#FADE_TICKS} they blink out.
 * A mark is dropped as soon as its block changes (mined), and all are dropped at the end of the window, on a level
 * change and on leaving the world. <b>Sparks</b> (setting off): glowing particles at each ore every
 * {@link SuitScanMarks#REDRAW_TICKS}, spawned as always-visible particles.</p>
 *
 * <p>Privacy: positions arrive only for the wearer's own pulse and live in memory here; nothing is logged.
 * Client-only: load from client code only.</p>
 */
public final class SuitScanHighlights {

    /** Client-only entity ids, counted down from far below anything the server hands out. */
    private static final int FIRST_ID = -1_314_000_000;
    private static int nextId = FIRST_ID;
    /** Entity shared-flag index for "glowing". */
    private static final int GLOWING_FLAG = 6;

    private record Mark(BlockPos pos, BlockState state, int colour, Display.BlockDisplay display) {
    }

    private static final List<Mark> MARKS = new ArrayList<>();
    private static ClientLevel markLevel;
    private static long age = -1;
    /** {@code null} until checked; {@code FALSE} once a display came without the accessor mixins. */
    private static Boolean accessors;

    private SuitScanHighlights() {
    }

    /** Called from {@link SuitClient#tick()} every client tick. */
    static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        SuitScanPayload incoming = ClientScanMarks.take();
        if (level == null || mc.player == null) {
            clear();
            return;
        }
        if (markLevel != null && markLevel != level) {
            clear();
        }
        if (incoming != null) {
            clear();
            start(level, incoming);
        }
        if (MARKS.isEmpty()) {
            return;
        }
        age++;
        if (!SuitScanMarks.liveAge(age)) {
            clear();
            return;
        }
        boolean shown = SuitScanMarks.outlineShown(age);
        boolean sparks = SuitScanMarks.redraw(0, age);
        for (int i = MARKS.size() - 1; i >= 0; i--) {
            Mark mark = MARKS.get(i);
            if (level.getBlockState(mark.pos) != mark.state) {
                remove(mark);
                MARKS.remove(i);
                continue;
            }
            if (mark.display != null) {
                glow(mark.display, shown);
            } else if (sparks) {
                level.addAlwaysVisibleParticle(ParticleTypes.GLOW, true, mark.pos.getX() + 0.5D,
                        mark.pos.getY() + 0.5D, mark.pos.getZ() + 0.5D, 0.0D, 0.02D, 0.0D);
                level.addAlwaysVisibleParticle(ParticleTypes.GLOW, true, mark.pos.getX() + 0.5D,
                        mark.pos.getY() + 0.9D, mark.pos.getZ() + 0.5D, 0.0D, 0.02D, 0.0D);
            }
        }
    }

    /** Drop every mark and its display (leaving a world, a new pulse, a level change). */
    static void clear() {
        for (Mark mark : MARKS) {
            remove(mark);
        }
        MARKS.clear();
        markLevel = null;
        age = -1;
        ClientScanMarks.clear();
    }

    private static void start(ClientLevel level, SuitScanPayload payload) {
        boolean outline = NerospaceConfig.suitScannerOutline();
        int n = Math.min(payload.size(), SuitScanMarks.MAX_MARKS);
        for (int i = 0; i < n; i++) {
            BlockPos pos = BlockPos.of(payload.positions()[i]);
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            int colour = payload.colours()[i];
            MARKS.add(new Mark(pos, state, colour, outline ? spawn(level, pos, state, colour) : null));
        }
        markLevel = level;
        age = 0;
    }

    private static Display.BlockDisplay spawn(ClientLevel level, BlockPos pos, BlockState state, int colour) {
        if (!accessorsApplied()) {
            // The accessor mixins did not apply (a loader that did not load Nerospace's mixin config): show sparks
            // instead of crashing the client tick.
            return null;
        }
        //? if >=26.2 {
        Display.BlockDisplay display = new Display.BlockDisplay(net.minecraft.world.entity.EntityTypes.BLOCK_DISPLAY,
                level);
        //?} else {
        /*Display.BlockDisplay display = new Display.BlockDisplay(net.minecraft.world.entity.EntityType.BLOCK_DISPLAY,
                level);
        *///?}
        if (nextId > FIRST_ID || nextId < FIRST_ID - 1_000_000) {
            nextId = FIRST_ID;
        }
        display.setId(nextId--);
        // The setters are private in vanilla on every line; the invokers reach them (mixin.*ScanAccess).
        if (!(display instanceof BlockDisplayScanAccess blockAccess) || !(display instanceof DisplayScanAccess access)
                || !(display instanceof EntityScanAccess)) {
            accessors = Boolean.FALSE;
            return null;
        }
        blockAccess.nerospace$setBlockState(state);
        access.nerospace$setGlowColorOverride(colour);
        access.nerospace$setBrightnessOverride(Brightness.FULL_BRIGHT);
        access.nerospace$setViewRange(4.0F);
        access.nerospace$setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.02F),
                new Quaternionf()));
        display.setPos(pos.getX() - 0.01D, pos.getY() - 0.01D, pos.getZ() - 0.01D);
        display.setOldPosAndRot();
        glow(display, true);
        //? if >=1.20.2 {
        level.addEntity(display);
        //?} else {
        /*level.putNonPlayerEntity(display.getId(), display);
        *///?}
        return display;
    }

    /** Glowing on a client-only entity: {@code setGlowingTag} would only re-copy the (absent) server flag. */
    private static void glow(Display.BlockDisplay display, boolean on) {
        display.setGlowingTag(on);
        if (display instanceof EntityScanAccess access) {
            access.nerospace$setSharedFlag(GLOWING_FLAG, on);
        }
    }

    /**
     * Whether the {@code mixin.*ScanAccess} accessors were applied. Unknown until the first display is made; once a
     * display lacks them the outline is skipped for the rest of the session and the sparks are shown instead.
     */
    private static boolean accessorsApplied() {
        return accessors == null || accessors;
    }

    private static void remove(Mark mark) {
        if (mark.display != null && !mark.display.isRemoved()) {
            mark.display.discard();
        }
    }
}
