package za.co.neroland.nerospace.machine.bore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The Tunnel Bore's drill head: spin easing, light packing and the cube faces against the design. Plain JVM. */
class BoreDrillTest {

    private static final float EPS = 1.0e-4F;
    private static final String[] FACE_NAMES = {"north", "south", "east", "west", "up", "down"};
    private static final String[] MATERIALS = {"cutter", "shaft", "tooth", "nose"};

    @Test
    @DisplayName("spins up to 18 degrees a tick over 10 ticks and coasts to rest over 30")
    void spinEasing() {
        BoreDrill.Spin spin = new BoreDrill.Spin();
        for (int i = 0; i < 9; i++) {
            spin.step(true);
        }
        assertTrue(spin.speed() < BoreDrill.FULL_SPEED, "not yet at full speed after 9 ticks");
        spin.step(true);
        assertEquals(BoreDrill.FULL_SPEED, spin.speed(), EPS);
        spin.step(true);
        assertEquals(BoreDrill.FULL_SPEED, spin.speed(), EPS, "never past full speed");
        for (int i = 0; i < 29; i++) {
            spin.step(false);
        }
        assertTrue(spin.speed() > 0.0F, "still coasting after 29 ticks");
        spin.step(false);
        assertEquals(0.0F, spin.speed(), EPS);
        spin.step(false);
        assertEquals(0.0F, spin.speed(), EPS, "never backwards");
    }

    @Test
    @DisplayName("the angle interpolates between ticks and never jumps across the 360 seam")
    void angleInterpolation() {
        BoreDrill.Spin spin = new BoreDrill.Spin();
        for (int i = 0; i < 200; i++) {
            spin.step(true);
            float a0 = spin.angle(0.0F);
            float a1 = spin.angle(1.0F);
            assertEquals(spin.speed(), a1 - a0, EPS, "one tick turns by the speed");
            assertTrue(a1 < 360.0F && a1 >= 0.0F, "the angle stays wrapped");
            float mid = spin.angle(0.5F);
            assertTrue(mid >= a0 && mid <= a1);
        }
    }

    @Test
    @DisplayName("advanceTo steps once per game tick, catches up a bounded number of ticks, and starts without a jump")
    void advanceTo() {
        BoreDrill.Spin spin = new BoreDrill.Spin();
        spin.advanceTo(1000L, true);
        assertEquals(0.0F, spin.speed(), EPS, "the first sight only records the tick");
        spin.advanceTo(1001L, true);
        assertEquals(BoreDrill.SPIN_UP_PER_TICK, spin.speed(), EPS);
        spin.advanceTo(1001L, true);
        assertEquals(BoreDrill.SPIN_UP_PER_TICK, spin.speed(), EPS, "a second frame in the same tick does nothing");
        spin.advanceTo(100_000L, true);
        assertEquals(BoreDrill.FULL_SPEED, spin.speed(), EPS);
        spin.advanceTo(10L, false);
        assertEquals(BoreDrill.FULL_SPEED, spin.speed(), EPS, "a clock going back restarts without stepping");
    }

    @Test
    @DisplayName("light packs block light into bits 4..7 and sky light into bits 20..23")
    void light() {
        assertEquals(0x00F000F0, BoreDrill.packLight(15, 15));
        assertEquals(0, BoreDrill.packLight(0, 0));
        assertEquals(7 << 4 | 3 << 20, BoreDrill.packLight(7, 3));
        assertEquals(0x00F000F0, BoreDrill.packLight(99, 99), "clamped");
    }

    @Test
    @DisplayName("only teeth and noses have hot tiles; the hot copy is 4 px right of the cold one")
    void hotTiles() {
        for (int tier = 1; tier <= 3; tier++) {
            for (float[] cube : BoreDrill.cubes(tier)) {
                int m = BoreDrill.material(cube);
                assertEquals(m == BoreDrill.TOOTH || m == BoreDrill.NOSE, BoreDrill.hasHotTiles(cube));
                if (m == BoreDrill.NOSE) {
                    for (int f = 0; f < BoreDrill.FACES; f++) {
                        assertEquals(BoreDrill.face(cube, f, false)[0][3] + BoreDrill.HOT_SHIFT_U,
                                BoreDrill.face(cube, f, true)[0][3], EPS);
                    }
                }
                if (m == BoreDrill.TOOTH) {
                    assertEquals(BoreDrill.face(cube, BoreDrill.SOUTH, false)[0][3],
                            BoreDrill.face(cube, BoreDrill.SOUTH, true)[0][3], EPS, "the back tile has no hot copy");
                }
            }
        }
        assertFalse(BoreDrill.turned(BoreDrill.cubes(1)[0]), "the shaft is straight");
    }

    @Test
    @DisplayName("every cube, vertex and texture coordinate matches docs/design/tunnel-bore-drill.json")
    void matchesDesign() throws Exception {
        Path json = find("docs/design/tunnel-bore-drill.json");
        Assumptions.assumeTrue(json != null, "design JSON not found");
        JsonObject root = JsonParser.parseString(Files.readString(json)).getAsJsonObject();
        JsonArray tiers = root.getAsJsonArray("tiers");
        assertEquals(3, tiers.size());
        for (int t = 0; t < 3; t++) {
            JsonArray cubes = tiers.get(t).getAsJsonObject().getAsJsonArray("cubes");
            float[][] table = BoreDrill.cubes(t + 1);
            assertEquals(cubes.size(), table.length, "tier " + (t + 1) + " cube count");
            for (int i = 0; i < table.length; i++) {
                JsonObject cube = cubes.get(i).getAsJsonObject();
                String where = "tier " + (t + 1) + " " + cube.get("name").getAsString();
                float[] row = table[i];
                JsonArray from = cube.getAsJsonArray("from");
                JsonArray to = cube.getAsJsonArray("to");
                for (int k = 0; k < 3; k++) {
                    assertEquals(from.get(k).getAsFloat(), row[k], EPS, where + " from");
                    assertEquals(to.get(k).getAsFloat(), row[3 + k], EPS, where + " to");
                }
                assertEquals(cube.get("rz").getAsFloat(), row[6], EPS, where + " rz");
                assertEquals(cube.get("material").getAsString(), MATERIALS[BoreDrill.material(row)], where);
                JsonObject faces = cube.getAsJsonObject("faces");
                for (int f = 0; f < BoreDrill.FACES; f++) {
                    JsonObject face = faces.getAsJsonObject(FACE_NAMES[f]);
                    JsonArray verts = face.getAsJsonArray("verts");
                    JsonArray uvs = face.getAsJsonArray("uv");
                    float[][] mine = BoreDrill.face(row, f, false);
                    for (int v = 0; v < 4; v++) {
                        String at = where + " " + FACE_NAMES[f] + " vertex " + v;
                        JsonArray p = verts.get(v).getAsJsonArray();
                        JsonArray uv = uvs.get(v).getAsJsonArray();
                        for (int k = 0; k < 3; k++) {
                            assertEquals(p.get(k).getAsFloat(), mine[v][k], EPS, at);
                        }
                        assertEquals(uv.get(0).getAsFloat(), mine[v][3], EPS, at + " u");
                        assertEquals(uv.get(1).getAsFloat(), mine[v][4], EPS, at + " v");
                    }
                }
            }
        }
        JsonObject spin = root.getAsJsonObject("spin");
        assertEquals(spin.get("degrees_per_tick").getAsFloat(), BoreDrill.FULL_SPEED, EPS);
        assertEquals(BoreDrill.FULL_SPEED, BoreDrill.SPIN_UP_PER_TICK * spin.get("spin_up_ticks").getAsInt(), EPS);
        assertEquals(BoreDrill.FULL_SPEED, BoreDrill.SPIN_DOWN_PER_TICK * spin.get("spin_down_ticks").getAsInt(), EPS);
        JsonElement shift = root.getAsJsonObject("sheet").get("hot_shift_u");
        assertEquals(shift.getAsFloat(), BoreDrill.HOT_SHIFT_U, EPS);
    }

    private static Path find(String rel) {
        for (Path p = Path.of(System.getProperty("user.dir")).toAbsolutePath(); p != null; p = p.getParent()) {
            Path c = p.resolve(rel);
            if (Files.isRegularFile(c)) {
                return c;
            }
        }
        return null;
    }
}
