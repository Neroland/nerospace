package za.co.neroland.nerospace.fabric.gametest;

import java.nio.file.Path;
import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerospace.rocket.RocketEntity;

/**
 * DEV ONLY: captures the Nerospace gallery set, one 1920x1080 PNG per {@link Shot}, in a throwaway singleplayer world
 * (fixed seed, creative, cheats on). Run it with {@code ./gradlew :fabric:26.4.1:captureGallery}; it lives in the Fabric
 * 26.4.1 {@code gametest} source set, so none of it is in the release jar.
 *
 * <p>Each shot reuses the mod's own showcase tooling instead of searching terrain at runtime:
 * {@code /nerospace gallery sky <world> <state> here} sets the world's clock phase and weather to a named sky state and
 * moves the player to the mod's deterministic viewing spot on that world (its centre column; every shot arrives from
 * another world, so it is always the centre). Optional build commands then stage a small scene around
 * that spot, and the camera is pinned to the spot plus a fixed offset with a fixed yaw and pitch. With the fixed seed
 * the same world generates every run, so each run yields the same frames.
 *
 * <p>The player is the gametest's placeholder dev account; the HUD, hand and chat are hidden, no player names or
 * nametags are in frame, and nothing about the player is logged.
 */
public final class GalleryCaptureClientGameTest implements FabricClientGameTest {

    /** Ticks to let entities, block entities and the sky settle after the camera is pinned. */
    private static final int SETTLE_TICKS = 60;

    /**
     * Render distance for the frame itself. The gametest waits (which need every chunk in a full square) run at the
     * gametest default of 5; the distance is then raised for the vista and given {@link #VISTA_TICKS} to fill in.
     */
    private static final int RENDER_DISTANCE = 12;
    private static final int BASE_RENDER_DISTANCE = 5;
    private static final int VISTA_TICKS = 160;

    /**
     * One gallery frame.
     *
     * @param slug   file name part ({@code nerospace_gallery_<nn>_<slug>.png})
     * @param world  the world's lang id for {@code /nerospace gallery sky}, and its dimension is {@code nerospace:<world>}
     * @param state  the sky state (see the mod's {@code GallerySkyStates} table)
     * @param build  server commands run after arrival, executed at the player's feet ({@code ~} = the viewing spot)
     * @param offset camera offset from the viewing spot (feet position)
     * @param yaw    camera yaw (90 west, -90 east, 180 north, 0 south)
     * @param pitch  camera pitch (positive looks down)
     */
    record Shot(String slug, String world, String state, List<String> build, Vec3 offset,
            float yaw, float pitch) {
    }

    /**
     * The gallery, in CurseForge order. Retune poses here. Poses were picked from a sweep of candidate frames
     * (four headings, low and high) at each viewing spot with the fixed seed.
     */
    static final List<Shot> SHOTS = List.of(
            // 1. Orbit hero: a Tier 2 rocket on its 3x3 pad on the orbital station, looking east into the sunrise.
            new Shot("orbit_rocket", "station", "sunrise", List.of(
                    "fill ~-3 ~-1 ~-4 ~12 ~-1 ~4 nerospace:station_floor",
                    "fill ~5 ~ ~-1 ~7 ~ ~1 nerospace:rocket_launch_pad",
                    "setblock ~4 ~ ~2 nerospace:launch_gantry",
                    "setblock ~9 ~ ~-2 nerospace:fuel_tank",
                    "kill @e[type=nerospace:rocket,distance=..32]",
                    "summon nerospace:rocket ~6 ~0.1875 ~ {Tier:1}"),
                    new Vec3(-4, 1.0, -3.5), -70.0F, -8.0F),
            // 2. Luna: Earthrise in the east over the grey regolith.
            new Shot("luna_earthrise", "luna", "earthrise", List.of(), Vec3.ZERO, -90.0F, -4.0F),
            // 3. Mars: the orange plains at noon.
            new Shot("mars_plains", "mars", "noon", List.of(), new Vec3(0, 2.0, 0), 90.0F, 6.0F),
            // 4. Greenxertz: green hazy terrain at noon, looking west (the centre column is on a coast).
            new Shot("greenxertz_noon", "greenxertz", "noon", List.of(), new Vec3(0, 2.0, 0), 90.0F, 4.0F),
            // 5. Cindara at the eclipse phase: dark basalt and ore against the glowing eastern horizon.
            new Shot("cindara_eclipse", "cindara", "eclipse", List.of(), new Vec3(0, 2.0, 0), -90.0F, 4.0F),
            // 6. Glacira at the aurora phase (night): the ice sheet, looking south.
            new Shot("glacira_aurora", "glacira", "aurora", List.of(), new Vec3(0, 2.0, 0), 0.0F, 4.0F),
            // 7. Nyxara: the crystal terminator band, looking west to the low sun.
            new Shot("nyxara_band", "nyxara", "band", List.of(), new Vec3(0, 2.0, 0), 90.0F, 4.0F),
            // 8. A compact machine line on a Mars outpost deck (replaces the flat showcase floor). Built at the same
            // viewing spot as shot 3, after it, south of the spot (shot 3 looks west).
            new Shot("mars_outpost", "mars", "noon", List.of(
                    "fill ~-4 ~-1 ~2 ~6 ~-1 ~7 nerospace:station_floor",
                    "fill ~-4 ~ ~2 ~6 ~5 ~7 minecraft:air",
                    "setblock ~-3 ~ ~5 nerospace:combustion_generator",
                    "setblock ~-2 ~ ~5 nerospace:universal_pipe",
                    "setblock ~-1 ~ ~5 nerospace:nerosium_grinder",
                    "setblock ~0 ~ ~5 nerospace:universal_pipe",
                    "setblock ~1 ~ ~5 nerospace:fuel_refinery",
                    "setblock ~2 ~ ~5 nerospace:universal_pipe",
                    "setblock ~3 ~ ~5 nerospace:fuel_tank",
                    "setblock ~5 ~ ~5 nerospace:oxygen_generator",
                    "setblock ~-4 ~ ~7 nerospace:alien_lamp",
                    "setblock ~6 ~ ~7 nerospace:alien_lamp",
                    "fill ~-3 ~ ~7 ~4 ~ ~7 nerospace:solar_panel"),
                    new Vec3(0.5, 0.8, 1.5), 0.0F, 12.0F),
            // 9. Europa (2.4.0) at the eclipse phase: the ice plains under Jupiter, looking east. Pose not yet swept.
            new Shot("europa_eclipse", "europa", "eclipse", List.of(), new Vec3(0, 2.0, 0), -90.0F, 4.0F),
            // 10. (2.7.0) The Pathfinder Suit: Mk I to Mk IV on armour stands on a Luna deck, facing the camera, with
            // the Suit Fabricator and Suit Dock, Earthrise behind them in the east. Pose not yet swept.
            new Shot("pathfinder_suit", "luna", "earthrise", List.of(
                    "fill ~2 ~-1 ~-5 ~10 ~-1 ~5 nerospace:station_floor",
                    "fill ~2 ~ ~-5 ~10 ~5 ~5 minecraft:air",
                    "kill @e[type=minecraft:armor_stand,distance=..32]",
                    "setblock ~5 ~ ~-5 nerospace:suit_fabricator",
                    "setblock ~5 ~ ~5 nerospace:suit_dock",
                    suitStand("~6 ~ ~-3", 0, ""),
                    suitStand("~6 ~ ~-1", 1, "nerospace:thermal_weave"),
                    suitStand("~6 ~ ~1", 2, "nerospace:cryo_weave"),
                    suitStand("~6 ~ ~3", 3, "nerospace:adaptive_weave")),
                    new Vec3(0, 1.2, 0), -90.0F, 6.0F),
            // 11. (2.7.0) Titan: a methane lake under the orange haze, Saturn through it in the south-south-west. The
            // lake is laid at the viewing spot (see titanLake) so the frame does not depend on the seed putting a sea at
            // the centre column. Pose not yet swept.
            new Shot("titan_methane_sea", "titan", "methane_sea", titanLake(), new Vec3(0, 1.6, 0), 20.0F, -6.0F),
            // 12. (2.23.0) The Asteroid Belt: the waystation and its Docking Ring from above, among the drifting rocks.
            new Shot("asteroid_belt", "asteroid_belt", "noon", List.of(), new Vec3(-11.0, 9.0, -13.0), -52.6F, 25.0F));

    /** Lake extent along the view (z, south) and the west and east edges of the staged ground (x). */
    private static final int LAKE_NEAR = 3;
    private static final int LAKE_FAR = 44;
    private static final int GROUND_WEST = -46;
    private static final int GROUND_EAST = 16;

    /**
     * A natural-looking methane lake on Titan, staged at the viewing spot (feet at {@code ~}, ground top at
     * {@code ~-1}) in Titan's own worldgen palette, as the {@code titan_methane_lake} feature and the shore surface
     * rules lay it: liquid methane edged with methane frost, tholin sand beaches beyond, Titan ice crust, a few
     * cryolava boulders. The shoreline is a deterministic wobble (sums of sines), so every run builds the same lake.
     * The lake bends south-south-west along the camera's yaw and is closed at both ends, so no methane can flow out.
     */
    static List<String> titanLake() {
        List<String> cmds = new java.util.ArrayList<>();
        // Flat Titan ice crust under the whole stage, then clear the air above it (two fills, each under the limit).
        cmds.add(fill(GROUND_WEST, -4, 0, GROUND_EAST, -1, LAKE_FAR + 2, "nerospace:titan_ice"));
        int mid = (GROUND_WEST + GROUND_EAST) / 2;
        cmds.add(fill(GROUND_WEST, 0, 0, mid, 12, LAKE_FAR + 2, "minecraft:air"));
        cmds.add(fill(mid + 1, 0, 0, GROUND_EAST, 12, LAKE_FAR + 2, "minecraft:air"));
        for (int z = LAKE_NEAR; z <= LAKE_FAR; z++) {
            double centre = -0.36 * z + 1.8 * Math.sin(z * 0.29);
            double width = 6.0 + 0.3 * z + 2.4 * Math.sin(z * 0.53) + 1.3 * Math.sin(z * 1.37 + 1.0);
            width = Math.min(width, Math.min(3.0 * (z - LAKE_NEAR + 1), 3.0 * (LAKE_FAR - z + 1)));
            int west = (int) Math.floor(centre - width + 0.9 * Math.sin(z * 2.1));
            int east = (int) Math.floor(centre + width + 0.9 * Math.sin(z * 1.7 + 2.0));
            west = Math.max(west, GROUND_WEST + 6);
            east = Math.min(east, GROUND_EAST - 6);
            if (east - west < 1) {
                continue;
            }
            // Frost rim one or two blocks wide (wider on alternating stretches), then a tholin beach of 0-4 blocks.
            int frostWest = 1 + (int) Math.round(0.5 + 0.5 * Math.sin(z * 0.8));
            int frostEast = 1 + (int) Math.round(0.5 + 0.5 * Math.sin(z * 0.6 + 1.5));
            int sandWest = (int) Math.round(2.0 + 2.0 * Math.sin(z * 0.41 + 0.7));
            int sandEast = (int) Math.round(2.0 + 2.0 * Math.sin(z * 0.37 + 2.4));
            if (sandWest > 0) {
                cmds.add(fill(west - frostWest - sandWest, -1, z, west - frostWest - 1, -1, z, "nerospace:tholin_sand"));
            }
            if (sandEast > 0) {
                cmds.add(fill(east + frostEast + 1, -1, z, east + frostEast + sandEast, -1, z, "nerospace:tholin_sand"));
            }
            cmds.add(fill(west - frostWest, -1, z, west - 1, -1, z, "nerospace:methane_frost"));
            cmds.add(fill(east + 1, -1, z, east + frostEast, -1, z, "nerospace:methane_frost"));
            cmds.add(fill(west, -2, z, east, -1, z, "nerospace:liquid_methane"));
            if (east - west >= 6) {
                cmds.add(fill(west + 2, -3, z, east - 2, -3, z, "nerospace:liquid_methane")); // deeper middle
            }
        }
        // The near shore the camera stands on: frost and sand, a low tholin dune and a few cryolava boulders.
        cmds.add(fill(-3, -1, 0, 3, -1, LAKE_NEAR - 1, "nerospace:methane_frost"));
        cmds.add(fill(-9, -1, 0, -4, -1, 2, "nerospace:tholin_sand"));
        cmds.add(fill(-8, 0, 1, -5, 0, 1, "nerospace:tholin_sand"));
        cmds.add("setblock ~4 ~ ~2 nerospace:cryolava_rock");
        cmds.add("setblock ~5 ~ ~3 nerospace:cryolava_rock");
        cmds.add("setblock ~5 ~1 ~3 nerospace:cryolava_rock");
        cmds.add("setblock ~-21 ~ ~24 nerospace:cryolava_rock");
        cmds.add("setblock ~-22 ~ ~25 nerospace:cryolava_rock");
        cmds.add("setblock ~6 ~ ~30 nerospace:tholin_sandstone");
        cmds.add("setblock ~7 ~ ~31 nerospace:cryolava_rock");
        return List.copyOf(cmds);
    }

    private static String fill(int x0, int y0, int z0, int x1, int y1, int z1, String block) {
        return "fill ~" + x0 + " ~" + y0 + " ~" + z0 + " ~" + x1 + " ~" + y1 + " ~" + z1 + " " + block;
    }

    /** A display armour stand at {@code pos} wearing a full Pathfinder Suit of one frame, facing west. */
    static String suitStand(String pos, int frame, String weave) {
        String asset = "nerospace:suit_mk" + (frame + 1);
        String loadout = "\"nerospace:suit_loadout\":{frame:" + frame
                + (weave.isEmpty() ? "" : ",weave:\"" + weave + "\"") + "}";
        StringBuilder equipment = new StringBuilder();
        String[][] pieces = {{"head", "suit_helmet"}, {"chest", "suit_chestplate"}, {"legs", "suit_leggings"},
                {"feet", "suit_boots"}};
        for (String[] piece : pieces) {
            if (equipment.length() > 0) {
                equipment.append(',');
            }
            equipment.append(piece[0]).append(":{id:\"nerospace:").append(piece[1]).append("\",count:1,components:{")
                    .append(loadout).append(",\"minecraft:equippable\":{slot:\"").append(piece[0])
                    .append("\",asset_id:\"").append(asset).append("\"}}}");
        }
        return "summon minecraft:armor_stand " + pos + " {Invulnerable:1b,NoGravity:1b,Rotation:[90f,0f],equipment:{"
                + equipment + "}}";
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (System.getProperty("nerospace.gametest") != null) {
            return; // a captureDemo or captureScreens run: only that task's own test acts
        }
        // Creative + cheats: /nerospace gallery is player-only, so its commands are sent by the client player.
        try (TestSingleplayerContext world = context.worldBuilder()
                .adjustSettings(settings -> {
                    settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
                    settings.setAllowCommands(true);
                })
                .create()) {
            world.getConnection().waitForChunksRender();
            context.runOnClient(mc -> {
                mc.options.bobView().set(false);
                if (!mc.gui.hud.isHidden()) {
                    mc.gui.hud.toggle(); // hides the HUD, hand and chat
                }
            });
            world.getServer().runCommand("weather clear");

            Path out = outputDir();
            int index = 1;
            for (Shot shot : SHOTS) {
                capture(context, world, shot, index++, out);
            }
        }
    }

    private static void capture(ClientGameTestContext context, TestSingleplayerContext world, Shot shot, int index,
            Path out) {
        String dimension = "nerospace:" + shot.world();
        String sky = "nerospace gallery sky " + shot.world() + " " + shot.state() + " here";
        context.runOnClient(mc -> mc.player.connection.sendCommand(sky));
        world.getConnection().waitForServerboundPackets();
        waitForDimension(context, dimension);
        context.waitTicks(10);
        for (String cmd : shot.build()) {
            world.getServer().runCommand("execute as @a at @s run " + cmd);
        }
        context.waitTicks(5);

        Vec3 feet = context.computeOnClient(mc -> mc.player.position());
        Vec3 cam = feet.add(shot.offset());
        context.runOnClient(mc -> pin(mc, cam, shot.yaw(), shot.pitch()));
        waitForChunks(world);
        for (int i = 0; i < SETTLE_TICKS; i++) {
            context.waitTick();
            context.runOnClient(mc -> pin(mc, cam, shot.yaw(), shot.pitch()));
        }
        waitForChunks(world);
        context.runOnClient(mc -> mc.options.renderDistance().set(RENDER_DISTANCE));
        for (int i = 0; i < VISTA_TICKS; i++) {
            context.waitTick();
            context.runOnClient(mc -> pin(mc, cam, shot.yaw(), shot.pitch()));
        }
        if (shot.slug().contains("rocket")) {
            context.runOnClient(GalleryCaptureClientGameTest::reportRocketOutline);
        }

        String name = String.format("nerospace_gallery_%02d_%s", index, shot.slug());
        Path written = context.takeScreenshot(TestScreenshotOptions.of(name)
                .disableCounterPrefix()
                .withSize(1920, 1080)
                .withDestinationDir(out));
        System.out.println("[nerospace-gallery] wrote " + written.getFileName());
        context.runOnClient(mc -> mc.options.renderDistance().set(BASE_RENDER_DISTANCE));
    }

    /** Waits for the chunks around the camera to render; a timeout is logged and the frame is taken anyway. */
    private static void waitForChunks(TestSingleplayerContext world) {
        try {
            world.getConnection().waitForChunksRender(400); // 20 s
        } catch (AssertionError e) {
            System.out.println("[nerospace-gallery] chunks did not finish rendering in time; capturing anyway");
        }
    }

    /** Waits (max 30 s) until the client is in {@code dimension} with no loading screen open. */
    private static void waitForDimension(ClientGameTestContext context, String dimension) {
        context.waitFor(mc -> mc.level != null && mc.player != null
                && dimension.equals(mc.level.dimension().identifier().toString()), 600);
        context.waitForScreen(null);
    }

    /** Holds the camera (the player) still at {@code cam}, flying so gravity cannot move it. */
    private static void pin(Minecraft mc, Vec3 cam, float yaw, float pitch) {
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        player.getAbilities().flying = true;
        player.snapTo(cam.x, cam.y, cam.z, yaw, pitch);
        player.setDeltaMovement(Vec3.ZERO);
    }

    /** Diagnostic only (no player data): is the rocket drawn with the vanilla glowing outline? */
    private static void reportRocketOutline(Minecraft mc) {
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof RocketEntity) {
                System.out.println("[nerospace-gallery] rocket outline check: glowingTag=" + e.hasGlowingTag()
                        + " currentlyGlowing=" + e.isCurrentlyGlowing()
                        + " appearsGlowing=" + mc.shouldEntityAppearGlowing(e));
            }
        }
    }

    private static Path outputDir() {
        String prop = System.getProperty("nerospace.gallery.outDir");
        if (prop != null && !prop.isBlank()) {
            return Path.of(prop);
        }
        return FabricLoader.getInstance().getGameDir().resolve("screenshots").resolve("gallery");
    }
}
