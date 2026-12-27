package za.co.neroland.nerospace.client.ui;

/**
 * Station Console geometry (panel-relative px at GUI scale 1, panel 240x200), free of renderer types so it is
 * unit-tested: header name and badge, the Overview module list on a 9 px pitch, the shared button row, one Build
 * row per module and the Docking pad cards. Rects are {@code {x, y, w, h}}.
 */
public final class ConsoleLayout {

    public static final int PANEL_W = 240;
    public static final int PANEL_H = 200;
    /** Page well (in the PNG). */
    public static final int[] PAGE_WELL = { 6, 36, 228, 158 };

    public static final int NAME_X = 58;
    public static final int NAME_MAX = 110;
    public static final int BADGE_RIGHT = 232;
    public static final int BADGE_MAX = 100;

    public static final int MODULE_HEADER_Y = 100;
    public static final int MODULE_ROW_Y = 110;
    public static final int MODULE_PITCH = 9;
    /** Module rows shown at once on the Overview; a longer list scrolls. */
    public static final int MODULE_ROWS = 7;
    /** Wide enough for the longest module name; the right column starts at {@link #OVERVIEW_RIGHT_X}. */
    public static final int OVERVIEW_NAME_X = 28;
    public static final int OVERVIEW_NAME_W = 85;
    public static final int OVERVIEW_RIGHT_X = 114;
    /** Scroll chevrons beside the module headers of the Overview and the Build tab: up, then down. */
    public static final int[] OVERVIEW_UP = { 92, 99, 10, 9 };
    public static final int[] OVERVIEW_DOWN = { 103, 99, 10, 9 };
    public static final int[] BUILD_UP = { 190, 39, 18, 10 };
    public static final int[] BUILD_DOWN = { 212, 39, 18, 10 };
    /** Rename / Abandon / Claim (Overview), Add member, Send visitors home. */
    public static final int BUTTON_ROW_Y = 180;

    public static final int BUILD_ROW_Y = 52;
    /** Bottom edge of the Build list, above the result line. */
    public static final int BUILD_END_Y = 182;
    /** Height of a Build row with only its name line, and the gap between rows. */
    public static final int BUILD_ROW_H = 16;
    public static final int BUILD_GAP = 2;
    /** A module's cost or need stands under its name, over the whole row, so it is never cut. */
    public static final int BUILD_DETAIL_DX = 16;
    public static final int BUILD_DETAIL_DY = 16;
    public static final int BUILD_DETAIL_W = 200;
    public static final int BUILD_DETAIL_PITCH = 10;
    public static final int BUILD_NAME_W = 86;
    /** Name width of a module that shows no state beside it. */
    public static final int BUILD_NAME_W_ALONE = 144;
    public static final int BUILD_STATE_DX = 104;
    public static final int BUILD_STATE_W = 58;
    public static final int BUILD_STATE_W_TOGGLE = 14;
    /** The core has no buttons: its state may run to the end of the row. */
    public static final int BUILD_STATE_W_CORE = 112;
    public static final int TOGGLE_BUTTON_DX = 120;
    public static final int TOGGLE_BUTTON_W = 42;
    /** Wide enough for the longest shipped label ("Costruisci", 50 px) without an ellipsis. */
    public static final int BUILD_BUTTON_DX = 164;
    public static final int BUILD_BUTTON_W = 54;
    public static final int BUILD_RESULT_Y = 184;

    public static final int DOCK_CARDS = 6;

    private ConsoleLayout() {
    }

    /** The furthest the Overview's module list of {@code modules} rows scrolls. */
    public static int maxModuleScroll(int modules) {
        return Math.max(0, modules - MODULE_ROWS);
    }

    /** Top y of the Overview's visible module row {@code row} (0 = the first one shown). */
    public static int moduleRowY(int row) {
        return MODULE_ROW_Y + MODULE_PITCH * row;
    }

    /** Height of a Build row with {@code details} lines under the module's name. */
    public static int buildRowHeight(int details) {
        return BUILD_ROW_H + (details <= 0 ? 0 : details * BUILD_DETAIL_PITCH + 1);
    }

    /** The Build rows shown from row {@code first} on: as many whole rows as fit, always at least one. */
    public static int[][] buildRows(int[] heights, int first) {
        int count = 0;
        int y = BUILD_ROW_Y;
        while (first + count < heights.length
                && (count == 0 || y + heights[first + count] <= BUILD_END_Y)) {
            y += heights[first + count] + BUILD_GAP;
            count++;
        }
        int[][] rows = new int[count][];
        y = BUILD_ROW_Y;
        for (int i = 0; i < count; i++) {
            rows[i] = new int[] { 10, y, 220, heights[first + i] };
            y += heights[first + i] + BUILD_GAP;
        }
        return rows;
    }

    /** The furthest the Build list scrolls: the first row from which all the rest fits. */
    public static int maxBuildScroll(int[] heights) {
        int first = 0;
        while (first < heights.length - 1 && first + buildRows(heights, first).length < heights.length) {
            first++;
        }
        return first;
    }

    /**
     * Breaks parts of the given widths over lines of at most {@code max} px, {@code gap} px apart within a line.
     *
     * @return the line of each part, counted from 0
     */
    public static int[] wrap(int[] widths, int gap, int max) {
        int[] lines = new int[widths.length];
        int line = 0;
        int x = 0;
        for (int i = 0; i < widths.length; i++) {
            if (x > 0 && x + gap + widths[i] > max) {
                line++;
                x = 0;
            }
            x += (x > 0 ? gap : 0) + widths[i];
            lines[i] = line;
        }
        return lines;
    }

    /** Docking compact pad card {@code i} (0..5): two rows of three. */
    public static int[] dockCard(int i) {
        return new int[] { 12 + 68 * (i % 3), 78 + 34 * (i / 3), 64, 32 };
    }
}
