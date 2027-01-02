package za.co.neroland.nerospace.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.rocket.RocketMenu;

/** The rocket console's rects: inside the panel, regions apart, shared edges equal, controls inside their wells. */
class RocketConsoleLayoutTest {

    private static final int[][] REGIONS = { RocketConsoleLayout.HEADER, RocketConsoleLayout.MAP,
        RocketConsoleLayout.CARD, RocketConsoleLayout.SYSTEMS, RocketConsoleLayout.INVENTORY,
        RocketConsoleLayout.LAUNCH };

    private static boolean inside(int[] inner, int[] outer) {
        return inner[0] >= outer[0] && inner[1] >= outer[1] && inner[0] + inner[2] <= outer[0] + outer[2]
                && inner[1] + inner[3] <= outer[1] + outer[3];
    }

    private static boolean intersects(int[] a, int[] b) {
        return a[0] < b[0] + b[2] && b[0] < a[0] + a[2] && a[1] < b[1] + b[3] && b[1] < a[1] + a[3];
    }

    @Test
    @DisplayName("every region lies inside the panel and no two regions intersect")
    void regions() {
        int[] panel = { 0, 0, RocketConsoleLayout.W, RocketConsoleLayout.BASE_H };
        assertTrue(inside(RocketConsoleLayout.HEADER_RULE, panel));
        for (int i = 0; i < REGIONS.length; i++) {
            assertTrue(inside(REGIONS[i], panel), "region " + i + " outside the panel");
            for (int j = i + 1; j < REGIONS.length; j++) {
                assertFalse(intersects(REGIONS[i], REGIONS[j]), "regions " + i + " and " + j + " intersect");
            }
        }
    }

    @Test
    @DisplayName("the map and card, and the three bottom wells, share their edges")
    void sharedEdges() {
        int[] map = RocketConsoleLayout.MAP;
        int[] card = RocketConsoleLayout.CARD;
        assertEquals(map[1], card[1]);
        assertEquals(map[1] + map[3], card[1] + card[3]);
        int[] sys = RocketConsoleLayout.SYSTEMS;
        int[] inv = RocketConsoleLayout.INVENTORY;
        int[] launch = RocketConsoleLayout.LAUNCH;
        assertEquals(sys[1], inv[1]);
        assertEquals(sys[1], launch[1]);
        assertEquals(sys[1] + sys[3], inv[1] + inv[3]);
        assertEquals(sys[1] + sys[3], launch[1] + launch[3]);
        assertEquals(map[0], sys[0]);
        assertEquals(card[0] + card[2], launch[0] + launch[2]);
        assertEquals(RocketConsoleLayout.W - (card[0] + card[2]), map[0]);
    }

    @Test
    @DisplayName("the card, systems and launch controls sit inside their wells")
    void controlsInsideWells() {
        int[] card = RocketConsoleLayout.CARD;
        for (int[] r : new int[][] { RocketConsoleLayout.TITLE_BAND, RocketConsoleLayout.CARD_ICON,
            RocketConsoleLayout.FACTS, RocketConsoleLayout.DIVIDER, RocketConsoleLayout.REQUIREMENTS,
            RocketConsoleLayout.NOTE, RocketConsoleLayout.LAND_BUTTON, RocketConsoleLayout.CYCLE_BUTTON }) {
            assertTrue(inside(r, card), "card rect at " + r[0] + "," + r[1]);
        }
        for (int i = 0; i < 3; i++) {
            assertTrue(inside(RocketConsoleLayout.factRow(i), card), "fact row " + i);
        }
        for (int i = 0; i < RocketConsoleLayout.REQ_ROWS; i++) {
            assertTrue(inside(RocketConsoleLayout.requirementRow(i), RocketConsoleLayout.REQUIREMENTS),
                    "requirement row " + i);
        }
        assertTrue(inside(RocketConsoleLayout.TAB_NEEDS, RocketConsoleLayout.REQUIREMENTS));
        assertTrue(inside(RocketConsoleLayout.TAB_BRING, RocketConsoleLayout.REQUIREMENTS));
        assertFalse(intersects(RocketConsoleLayout.TAB_NEEDS, RocketConsoleLayout.TAB_BRING));
        assertFalse(intersects(RocketConsoleLayout.TAB_BRING, RocketConsoleLayout.requirementRow(0)));
        assertFalse(intersects(RocketConsoleLayout.LAND_BUTTON,
                RocketConsoleLayout.requirementRow(RocketConsoleLayout.BRING_ROWS - 1)), "the last bring row");
        assertFalse(intersects(RocketConsoleLayout.LAND_BUTTON, RocketConsoleLayout.CYCLE_BUTTON));
        int[] sys = RocketConsoleLayout.SYSTEMS;
        for (int row = 0; row < 3; row++) {
            assertTrue(inside(RocketConsoleLayout.gaugeBar(row), sys), "gauge bar " + row);
            assertTrue(inside(RocketConsoleLayout.gaugeHover(row), sys), "gauge hover " + row);
        }
        assertTrue(inside(RocketConsoleLayout.FUEL_SLOT_RIM, sys));
        assertTrue(inside(RocketConsoleLayout.TRIP_HOVER, sys));
        assertFalse(intersects(RocketConsoleLayout.FUEL_SLOT_RIM, RocketConsoleLayout.TRIP_HOVER));
        int[] launch = RocketConsoleLayout.LAUNCH;
        for (int[] r : new int[][] { RocketConsoleLayout.STATUS_LIGHT, RocketConsoleLayout.LAUNCH_BUTTON,
            RocketConsoleLayout.SEAT_BUTTON }) {
            assertTrue(inside(r, launch), "launch rect at " + r[0] + "," + r[1]);
        }
        assertFalse(intersects(RocketConsoleLayout.LAUNCH_BUTTON, RocketConsoleLayout.SEAT_BUTTON));
        int[] map = RocketConsoleLayout.MAP;
        int[] picker = RocketConsoleLayout.PICKER;
        assertTrue(picker[0] >= map[0] && picker[0] + picker[2] <= map[0] + map[2] && picker[1] >= map[1]);
    }

    @Test
    @DisplayName("the menu's slots sit on the layout's grid")
    void slotsMatchMenu() {
        assertEquals(RocketConsoleLayout.INV_X, RocketMenu.INV_X);
        assertEquals(RocketConsoleLayout.INV_Y, RocketMenu.INV_Y);
        int[] inv = RocketConsoleLayout.INVENTORY;
        // Item origin one pixel inside the slot frames; three rows, a 4 px gap and the hotbar fill the well.
        assertEquals(inv[0] + 1, RocketConsoleLayout.INV_X);
        assertEquals(inv[1] + 1, RocketConsoleLayout.INV_Y);
        assertEquals(inv[1] + inv[3], RocketConsoleLayout.INV_Y + 3 * 18 + 4 + 16 + 1);
        assertEquals(inv[0] + inv[2], RocketConsoleLayout.INV_X + 8 * 18 + 16 + 1);
        int[] rim = RocketConsoleLayout.FUEL_SLOT_RIM;
        assertEquals(rim[0] + 2, RocketConsoleLayout.FUEL_SLOT_X);
        assertEquals(rim[1] + 2, RocketConsoleLayout.FUEL_SLOT_Y);
        assertEquals(RocketConsoleLayout.BASE_H + 2 * RocketConsoleLayout.ROW, RocketConsoleLayout.height(5));
    }
}
