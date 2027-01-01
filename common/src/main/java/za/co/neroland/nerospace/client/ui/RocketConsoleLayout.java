package za.co.neroland.nerospace.client.ui;

/**
 * Rocket console geometry (panel-relative GUI px, panel {@value #W} x {@value #BASE_H} with three main-inventory
 * rows), free of renderer types so it is unit-tested ({@code RocketConsoleLayoutTest}). Rects are
 * {@code {x, y, w, h}}. Three rows on one grid: the header; the solar-system map and the destination card, which
 * share top and bottom edges; the systems well, the inventory and the launch well, which share theirs.
 */
public final class RocketConsoleLayout {

    public static final int W = 352;
    /** Panel height with the vanilla three main-inventory rows; it grows {@value #ROW} px per extra row. */
    public static final int BASE_H = 282;
    public static final int ROW = 18;

    // --- Regions (section 2) ---------------------------------------------------------------------------------
    public static final int[] HEADER = { 0, 0, 352, 16 };
    /** The 1 px accent rule under the header. */
    public static final int[] HEADER_RULE = { 0, 16, 352, 1 };
    public static final int[] MAP = { 8, 21, 196, 170 };
    public static final int[] CARD = { 210, 21, 134, 170 };
    public static final int[] SYSTEMS = { 8, 198, 81, 76 };
    /** The slot frames of the 3 x 9 grid and the hotbar (vanilla rows). */
    public static final int[] INVENTORY = { 95, 198, 162, 76 };
    public static final int[] LAUNCH = { 263, 198, 81, 76 };
    /** Item origin of the player inventory (RocketMenu.INV_X / INV_Y). */
    public static final int INV_X = 96;
    public static final int INV_Y = 199;

    // --- Header (section 4) ----------------------------------------------------------------------------------
    public static final int GLYPH_X = 9;
    public static final int TEXT_Y = 4;
    public static final int TITLE_X = 20;
    public static final int TITLE_MAX = 150;
    /** The crew line is right-aligned to this x and keeps 12 px clear of the title. */
    public static final int CREW_RIGHT = 343;
    public static final int CREW_GAP = 12;
    public static final int[] CREW_HOVER = { 180, 0, 164, 16 };

    // --- Map labels (section 5.3, panel-relative) ------------------------------------------------------------
    public static final int MAP_TITLE_X = 12;
    public static final int MAP_TITLE_Y = 25;
    public static final int MAP_TITLE_MAX = 76;
    public static final int COUNTER_RIGHT = 200;
    public static final int COUNTER_Y = 180;
    public static final int COUNTER_MAX = 92;
    /** The dock / pad picker opens over the map: x, y, width and rows. */
    public static final int[] PICKER = { 21, 33, 170, 9 };

    // --- Destination card (section 6) ------------------------------------------------------------------------
    public static final int[] TITLE_BAND = { 210, 21, 134, 24 };
    public static final int[] CARD_ICON = { 214, 25, 16, 16 };
    public static final int NAME_X = 234;
    public static final int NAME_Y = 24;
    public static final int SUB_Y = 34;
    public static final int NAME_MAX_DIAL = 91;
    public static final int NAME_MAX = 105;
    public static final int SUB_MAX_DIAL = 92;
    public static final int SUB_MAX = 106;
    /** The clock dial: radius and centre. */
    public static final int DIAL_R = 5;
    public static final int DIAL_CX = 334;
    public static final int DIAL_CY = 30;
    /** Card content edges. */
    public static final int CARD_LEFT = 214;
    public static final int CARD_RIGHT = 340;
    public static final int FACT_Y = 49;
    public static final int FACT_PITCH = 10;
    public static final int FACT_LABEL_MAX = 50;
    public static final int FACT_VALUE_MAX = 70;
    public static final int[] FACTS = { 214, 49, 126, 29 };
    public static final int[] DIVIDER = { 214, 80, 126, 1 };
    /** The two tabs over the list: what the trip needs, and what to bring along. */
    public static final int[] TAB_NEEDS = { 214, 82, 62, 11 };
    public static final int[] TAB_BRING = { 278, 82, 62, 11 };
    public static final int REQ_ROW_Y = 95;
    public static final int REQ_PITCH = 10;
    public static final int REQ_ROWS = 5;
    /** The bring list has no note under it, so it runs down to the landing buttons. */
    public static final int BRING_ROWS = 7;
    public static final int REQ_TEXT_X = 225;
    public static final int REQ_TEXT_MAX = 115;
    public static final int[] REQUIREMENTS = { 214, 82, 126, 63 };
    public static final int[] NOTE = { 214, 151, 126, 18 };
    public static final int[] LAND_BUTTON = { 214, 173, 110, 14 };
    public static final int[] CYCLE_BUTTON = { 326, 173, 14, 14 };

    // --- Systems well (section 7) ----------------------------------------------------------------------------
    /** Text y of the fuel, oxygen and power rows. */
    public static final int[] GAUGE_TEXT_Y = { 201, 217, 233 };
    public static final int GAUGE_X = 12;
    public static final int GAUGE_W = 73;
    public static final int GAUGE_H = 4;
    /** The bar sits this far below its row's text. */
    public static final int GAUGE_BAR_DY = 10;
    public static final int GAUGE_LABEL_X = 22;
    public static final int GAUGE_LABEL_MAX = 35;
    public static final int GAUGE_PCT_RIGHT = 85;
    public static final int FUEL_SLOT_X = 13;
    public static final int FUEL_SLOT_Y = 253;
    /** The fuel slot's rim (FUEL), 2 px round the item. */
    public static final int[] FUEL_SLOT_RIM = { 11, 251, 20, 20 };
    public static final int TRIP_X = 35;
    public static final int TRIP_LABEL_Y = 253;
    public static final int TRIP_VALUE_Y = 262;
    public static final int TRIP_MAX = 50;
    public static final int[] TRIP_HOVER = { 33, 251, 54, 20 };

    // --- Launch well (section 8) -----------------------------------------------------------------------------
    public static final int[] STATUS_LIGHT = { 267, 207, 4, 4 };
    public static final int STATUS_X = 275;
    public static final int STATUS_W = 65;
    public static final int STATUS_Y_TWO = 202;
    public static final int STATUS_Y_ONE = 206;
    public static final int[] LAUNCH_BUTTON = { 267, 224, 73, 22 };
    public static final int[] SEAT_BUTTON = { 267, 250, 73, 18 };

    private RocketConsoleLayout() {
    }

    /** Panel height for {@code mainRows} main-inventory rows (3 in vanilla). */
    public static int height(int mainRows) {
        return BASE_H + (mainRows - 3) * ROW;
    }

    /** The bar rect of gauge row {@code row} (0 fuel, 1 oxygen, 2 power). */
    public static int[] gaugeBar(int row) {
        return new int[] { GAUGE_X, GAUGE_TEXT_Y[row] + GAUGE_BAR_DY, GAUGE_W, GAUGE_H };
    }

    /** The hover rect of gauge row {@code row}: its text and its bar. */
    public static int[] gaugeHover(int row) {
        return new int[] { GAUGE_X, GAUGE_TEXT_Y[row], GAUGE_W, 14 };
    }

    /** Fact row {@code i} (0 gravity, 1 hazard, 2 storms). */
    public static int[] factRow(int i) {
        return new int[] { CARD_LEFT, FACT_Y + FACT_PITCH * i, CARD_RIGHT - CARD_LEFT, 9 };
    }

    /** Requirement row {@code i} (0..4), or row {@code i} of the bring list (0..6). */
    public static int[] requirementRow(int i) {
        return new int[] { CARD_LEFT, REQ_ROW_Y + REQ_PITCH * i, CARD_RIGHT - CARD_LEFT, REQ_PITCH };
    }

    /** Whether panel-relative {@code (x, y)} is inside {@code rect}. */
    public static boolean inside(int[] rect, double x, double y) {
        return x >= rect[0] && y >= rect[1] && x < rect[0] + rect[2] && y < rect[1] + rect[3];
    }
}
