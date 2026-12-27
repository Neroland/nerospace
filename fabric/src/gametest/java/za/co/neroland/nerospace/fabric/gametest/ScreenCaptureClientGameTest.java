package za.co.neroland.nerospace.fabric.gametest;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerospace.item.StationCharterItem;
import za.co.neroland.nerospace.menu.GroundStationMenu;
import za.co.neroland.nerospace.registry.ModBlocks;
import za.co.neroland.nerospace.registry.ModDimensions;
import za.co.neroland.nerospace.registry.ModItems;
import za.co.neroland.nerospace.rocket.StationRegistry;
import za.co.neroland.nerospace.satellite.SatelliteContent;
import za.co.neroland.nerospace.satellite.SatelliteRegistry;
import za.co.neroland.nerospace.satellite.SatelliteType;
import za.co.neroland.nerospace.satellite.SurveyStore;
import za.co.neroland.nerospace.world.station.ModuleKind;
import za.co.neroland.nerospace.world.station.StationModules;
import za.co.neroland.nerospace.world.station.shipyard.ShipyardContent;

/**
 * DEV ONLY: screenshots of the satellite and shipyard screens, of their gallery bay and of the three 2.24.0 station
 * modules, into {@code build/screen-capture/}. Run it with {@code ./gradlew :fabric:26.4.1:captureScreens}; it only acts
 * when that task sets {@code nerospace.gametest=screens}. The player is the gametest's placeholder dev account.
 */
public final class ScreenCaptureClientGameTest implements FabricClientGameTest {

    private static final String OVERWORLD = "minecraft:overworld";

    /** The gallery's origin, on the ground of the flat test world. */
    private BlockPos origin = BlockPos.ZERO;
    private BlockPos station = BlockPos.ZERO;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!"screens".equals(System.getProperty("nerospace.gametest"))) {
            return; // the gallery and demo captures share this source set
        }
        try (TestSingleplayerContext world = context.worldBuilder()
                .adjustSettings(settings -> {
                    settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
                    settings.setAllowCommands(true);
                })
                .create()) {
            world.getConnection().waitForChunksRender();
            context.getInput().resizeWindow(1920, 1080); // so the screens are laid out for the size they are shot in
            context.runOnClient(mc -> {
                mc.options.bobView().set(false);
                mc.options.guiScale().set(4);
                if (!mc.gui.hud.isHidden()) {
                    mc.gui.hud.toggle();
                }
            });
            world.getServer().runCommand("time set 6000");
            world.getServer().runCommand("weather clear");
            gallery(context, world);
            groundStation(context, world);
            stationModules(context, world);
        }
    }

    private void gallery(ClientGameTestContext context, TestSingleplayerContext world) {
        this.origin = context.computeOnClient(mc -> mc.player.blockPosition());
        command(context, "nerospace gallery");
        context.waitTicks(200);
        double x = this.origin.getX();
        double y = this.origin.getY();
        double z = this.origin.getZ();
        view(context, "gallery_ground_control_bay", new Vec3(x + 0.5, y + 6, z + 14), new Vec3(x + 0.5, y + 1.5, z + 28));
        view(context, "gallery_ground_control", new Vec3(x - 7, y + 3.6, z + 22.5), new Vec3(x - 5.7, y + 2.6, z + 27));
        view(context, "gallery_shipyard", new Vec3(x + 4, y + 2.8, z + 21), new Vec3(x + 3.5, y + 0.8, z + 26));
        view(context, "gallery_items", new Vec3(x - 5.5, y + 3.4, z + 25.6), new Vec3(x - 5.5, y + 3, z + 29));
        view(context, "gallery_uplink", new Vec3(x - 9, y + 2, z + 23.5), new Vec3(x - 7.5, y + 0.6, z + 26));
        view(context, "gallery_receiver", new Vec3(x - 2.5, y + 2, z + 23.5), new Vec3(x - 3.5, y + 0.6, z + 26));
    }

    private void groundStation(ClientGameTestContext context, TestSingleplayerContext world) {
        BlockPos near = this.origin;
        this.station = world.getServer().computeOnServer(server -> find(server.overworld(), near, 48,
                SatelliteContent.GROUND_STATION.get()));
        BlockPos at = this.station;
        command(context, "tp @s " + at.getX() + " " + at.getY() + " " + (at.getZ() - 2) + " 0 10");
        context.waitTicks(20);
        open(context, world, at);
        shot(context, "screen_ground_station_empty");
        world.getServer().runOnServer(server -> orbit(server, at));
        open(context, world, at);
        shot(context, "screen_ground_station_list");
        String[] names = {"survey", "relay", "watch"};
        for (int i = 0; i < names.length; i++) {
            int button = GroundStationMenu.BUTTON_ROW + i;
            context.runOnClient(mc -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,
                    button));
            context.waitTicks(30);
            shot(context, "screen_ground_station_" + names[i]);
        }
        close(context);
        view(context, "gallery_receiver_after", new Vec3(at.getX() + 3.5, at.getY() + 1.6, at.getZ() - 2),
                new Vec3(at.getX() + 2.5, at.getY() + 0.6, at.getZ() + 0.5));
    }

    /** One satellite of every type over the Overworld, dishes and a survey with something to show. */
    private static void orbit(MinecraftServer server, BlockPos at) {
        ServerPlayer player = player(server);
        SatelliteRegistry registry = SatelliteRegistry.get(server);
        long now = server.overworld().getGameTime();
        int cx = at.getX() >> 4;
        int cz = at.getZ() >> 4;
        for (SatelliteType type : SatelliteType.values()) {
            registry.add(type, OVERWORLD, player.getUUID(), now, now + 24_000L * (3 + type.ordinal() * 2), cx, cz);
        }
        registry.claimDish(OVERWORLD, at.west(2), player.getUUID(), true);
        registry.claimDish(OVERWORLD, at.east(2), player.getUUID(), false);
        SurveyStore store = SurveyStore.get(server);
        java.util.Random random = new java.util.Random(4);
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                if (dx * dx + dz * dz < 150) {
                    store.record(OVERWORLD, cx + dx, cz + dz,
                            (int) (60 + 60 * Math.sin(dx * 0.5) * Math.cos(dz * 0.4)) + random.nextInt(30));
                }
            }
        }
    }

    private void stationModules(ClientGameTestContext context, TestSingleplayerContext world) {
        BlockPos centre = world.getServer().computeOnServer(server -> {
            ServerPlayer player = player(server);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STATION_CHARTER.get()));
            StationCharterItem.foundFromUi(player, "Haven");
            java.util.List<StationRegistry.StationEntry> all = StationRegistry.get(server).all();
            return all.get(all.size() - 1).center();
        });
        command(context, "execute in nerospace:station run tp @s " + centre.getX() + " " + (centre.getY() + 1) + " "
                + centre.getZ());
        context.waitFor(mc -> mc.level != null && mc.player != null && mc.gui.screen() == null
                && "nerospace:station".equals(mc.level.dimension().identifier().toString()), 600);
        context.waitTicks(100);
        BlockPos core = world.getServer().computeOnServer(server -> find(
                server.getLevel(ModDimensions.STATION_LEVEL), centre, 24, ModBlocks.STATION_CORE.get()));
        world.getServer().runCommand("gamemode survival @a");
        world.getServer().runCommand("give @a nerospace:hull_plating 64");
        world.getServer().runCommand("give @a nerospace:station_floor 40");
        world.getServer().runCommand("effect give @a minecraft:resistance infinite 4 true");
        console(context, world, core, "screen_station_console_build_survival");
        world.getServer().runCommand("gamemode creative @a");
        console(context, world, core, "screen_station_console_build");
        context.getInput().setCursorPos(960, 600);
        for (int i = 0; i < 6; i++) {
            context.getInput().scroll(-1);
            context.waitTick();
        }
        context.getInput().setCursorPos(4, 4);
        context.waitTicks(10);
        shot(context, "screen_station_console_build_scrolled");
        close(context);

        world.getServer().runOnServer(server -> {
            ServerLevel level = server.getLevel(ModDimensions.STATION_LEVEL);
            StationRegistry registry = StationRegistry.get(server);
            for (ModuleKind kind : new ModuleKind[] {ModuleKind.SHIPYARD, ModuleKind.CONTROL_ROOM,
                    ModuleKind.FUEL_DEPOT}) {
                StationRegistry.StationEntry entry = registry.entryAt(ModDimensions.STATION_LEVEL, centre);
                System.out.println("[nerospace-screens] " + kind + ": "
                        + StationModules.build(level, registry, entry, kind, 0, null));
            }
            BlockPos tank = find(level, centre, 40, ShipyardContent.FUEL_DEPOT_TANK.get());
            BlockPos fabricator = find(level, centre, 40, ShipyardContent.SHIPYARD_FABRICATOR.get());
            BlockPos control = find(level, centre, 40, SatelliteContent.GROUND_STATION.get());
            System.out.println("[nerospace-screens] centre " + centre + " tank " + tank + " fabricator " + fabricator
                    + " control " + control);
            if (level.getBlockEntity(tank)
                    instanceof za.co.neroland.nerospace.world.station.shipyard.FuelDepotTankBlockEntity be) {
                be.getTank().fill(za.co.neroland.nerospace.fluid.ModFluids.ROCKET_FUEL.get(),
                        be.getTank().getCapacity() * 3 / 4, false);
            }
        });
        context.waitTicks(60);
        console(context, world, core, "screen_station_console_build_built");
        close(context);
        BlockPos tank = locate(world, centre, ShipyardContent.FUEL_DEPOT_TANK.get());
        BlockPos fabricator = locate(world, centre, ShipyardContent.SHIPYARD_FABRICATOR.get());
        BlockPos control = locate(world, centre, SatelliteContent.GROUND_STATION.get());
        near(context, tank);
        open(context, world, tank);
        shot(context, "screen_fuel_depot");
        close(context);
        near(context, fabricator);
        open(context, world, fabricator);
        shot(context, "screen_shipyard_fabricator");
        for (int i = 0; i < 6; i++) { // the next six blueprints
            context.runOnClient(mc -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, 1));
            context.waitTicks(10);
            shot(context, "screen_shipyard_fabricator_" + (i + 1));
        }
        close(context);
        Vec3 c = Vec3.atCenterOf(centre);
        view(context, "station_modules_east", c.add(23, 13, 3), c.add(5, 2, 1));
        view(context, "station_modules_northeast", c.add(24, 14, -22), c.add(4, 0, 1));
        view(context, "station_modules_southeast", c.add(24, 14, 24), c.add(4, 0, 1));
        around(context, "station_shipyard", fabricator, 9);
        around(context, "station_fuel_depot", tank, 8);
        Vec3 g = Vec3.atCenterOf(control);
        view(context, "station_control_room_a", g.add(0, 1, 3), g.add(0, 0.6, 0));
        view(context, "station_control_room_b", g.add(-2, 1.2, 2.4), g.add(1, 0.6, -1));
    }

    private static void around(ClientGameTestContext context, String name, BlockPos pos, double far) {
        Vec3 p = Vec3.atCenterOf(pos);
        view(context, name + "_a", p.add(far, 5, far), p);
        view(context, name + "_b", p.add(-far, 5, -far), p);
    }

    private static BlockPos locate(TestSingleplayerContext world, BlockPos centre, Block block) {
        return world.getServer().computeOnServer(server -> find(server.getLevel(ModDimensions.STATION_LEVEL), centre,
                40, block));
    }

    private void console(ClientGameTestContext context, TestSingleplayerContext world, BlockPos core, String name) {
        near(context, core);
        open(context, world, core);
        shot(context, name.replace("_build", "_overview"));
        // The Build tab is the last of the four: three steps right from Overview.
        context.runOnClient(mc -> {
            for (var child : mc.gui.screen().children()) {
                if (child instanceof net.minecraft.client.gui.components.AbstractWidget w
                        && w.getMessage().getString().equals(net.minecraft.network.chat.Component.translatable(
                                "gui.nerospace.station_console.tab.build").getString())
                        && w instanceof net.minecraft.client.gui.components.AbstractButton b) {
                    b.onPress(new net.minecraft.client.input.KeyEvent(257, 0, 0, false));
                    return;
                }
            }
            System.out.println("[nerospace-screens] no Build tab found");
        });
        context.waitTicks(10);
        shot(context, name);
    }

    private static void near(ClientGameTestContext context, BlockPos pos) {
        command(context, "tp @s " + pos.getX() + ".5 " + (pos.getY() + 1) + " " + pos.getZ() + ".5");
        context.waitTicks(20);
    }

    /** Opens the block's own menu on the server, as using it does. */
    private static void open(ClientGameTestContext context, TestSingleplayerContext world, BlockPos pos) {
        close(context);
        world.getServer().runOnServer(server -> {
            ServerPlayer player = player(server);
            ServerLevel level = (ServerLevel) player.level();
            if (level.getBlockEntity(pos) instanceof MenuProvider provider) {
                za.co.neroland.nerospace.menu.MenuOpener.openOrConsume(player, provider);
            } else {
                level.getBlockState(pos).useWithoutItem(level, player, new net.minecraft.world.phys.BlockHitResult(
                        Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
            }
        });
        context.waitFor(mc -> mc.gui.screen() instanceof AbstractContainerScreen<?>, 200);
        context.getInput().setCursorPos(4, 4); // off every slot and button
        context.waitTicks(30);
    }

    private static void close(ClientGameTestContext context) {
        context.runOnClient(mc -> {
            if (mc.gui.screen() != null) {
                mc.gui.screen().onClose();
            }
        });
        context.waitTicks(5);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static BlockPos find(ServerLevel level, BlockPos centre, int radius, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-radius, -8, -radius),
                centre.offset(radius, 10, radius))) {
            if (level.getBlockState(pos).is(block)) {
                return pos.immutable();
            }
        }
        throw new AssertionError(block + " not found");
    }

    private static void command(ClientGameTestContext context, String command) {
        context.runOnClient(mc -> mc.player.connection.sendCommand(command));
        context.waitTicks(5);
    }

    private static void view(ClientGameTestContext context, String name, Vec3 cam, Vec3 target) {
        Vec3 d = target.subtract(cam);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        // The camera is the eye; the player is placed by the feet.
        Vec3 feet = cam.subtract(0, 1.62, 0);
        for (int i = 0; i < 50; i++) {
            context.runOnClient(mc -> pin(mc, feet, yaw, pitch));
            context.waitTick();
        }
        shot(context, name);
    }

    private static void pin(Minecraft mc, Vec3 feet, float yaw, float pitch) {
        LocalPlayer player = mc.player;
        if (player != null) {
            player.getAbilities().flying = true;
            player.noPhysics = true;
            player.snapTo(feet.x, feet.y, feet.z, yaw, pitch);
            player.setDeltaMovement(Vec3.ZERO);
        }
    }

    private static void shot(ClientGameTestContext context, String name) {
        Path written = context.takeScreenshot(TestScreenshotOptions.of(name)
                .disableCounterPrefix()
                .withDestinationDir(outputDir()));
        System.out.println("[nerospace-screens] wrote " + written.getFileName());
    }

    private static Path outputDir() {
        String prop = System.getProperty("nerospace.demo.outDir");
        return prop != null && !prop.isBlank() ? Path.of(prop)
                : FabricLoader.getInstance().getGameDir().resolve("screenshots").resolve("screens");
    }
}
