package za.co.neroland.nerospace.fabric.gametest;

import java.nio.file.Path;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerospace.fluid.ModFluids;
import za.co.neroland.nerospace.machine.FuelTankBlockEntity;
import za.co.neroland.nerospace.menu.LaunchControllerMenu;
import za.co.neroland.nerospace.menu.MenuOpener;
import za.co.neroland.nerospace.registry.ModBlocks;
import za.co.neroland.nerospace.registry.ModDimensions;
import za.co.neroland.nerospace.rocket.Destinations;
import za.co.neroland.nerospace.rocket.LaunchControllerBlock;
import za.co.neroland.nerospace.rocket.LaunchControllerBlockEntity;
import za.co.neroland.nerospace.rocket.LaunchPadMultiblock;
import za.co.neroland.nerospace.rocket.RocketEntity;
import za.co.neroland.nerospace.rocket.RocketLaunchPadBlock;
import za.co.neroland.nerospace.rocket.RocketTier;

/**
 * DEV ONLY: a Launch Controller grows a pad from 3x3 over 5x5 to the 7x7 Grand Launch Complex under a parked Tier 4
 * rocket, and the fuelling speed is measured at each step; then the rocket console's two lists are photographed. Run it
 * with {@code ./gradlew :fabric:26.4.1:testLaunchPads}; it only acts when that task sets
 * {@code nerospace.gametest=pads}. Pictures go to {@code build/screen-capture/}.
 */
public final class LaunchPadClientGameTest implements FabricClientGameTest {

    private static final int CENTRE = 6;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!"pads".equals(System.getProperty("nerospace.gametest"))) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder()
                .adjustSettings(settings -> {
                    settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
                    settings.setAllowCommands(true);
                })
                .create()) {
            world.getConnection().waitForChunksRender();
            context.getInput().resizeWindow(1920, 1080);
            context.runOnClient(mc -> {
                mc.options.bobView().set(false);
                mc.options.guiScale().set(3);
                if (!mc.gui.hud.isHidden()) {
                    mc.gui.hud.toggle();
                }
            });
            world.getServer().runCommand("time set 6000");
            world.getServer().runCommand("weather clear");
            BlockPos origin = context.computeOnClient(mc -> mc.player.blockPosition());
            pads(context, world, origin.offset(0, 0, 4));
            console(context, world, origin.offset(-14, 0, 4));
            gallery(context);
        }
    }

    private static void pads(ClientGameTestContext context, TestSingleplayerContext world, BlockPos at) {
        BlockPos centre = at.south(CENTRE);
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            level.setBlockAndUpdate(at, ModBlocks.LAUNCH_CONTROLLER.get().defaultBlockState()
                    .setValue(LaunchControllerBlock.FACING, Direction.SOUTH));
            LaunchControllerBlock.assemble(level, at, Direction.SOUTH);
        });
        build(world, at, 2);
        world.getServer().runOnServer(server -> {
            RocketEntity rocket = new RocketEntity(server.overworld(), centre.getX() + 0.5D,
                    centre.getY() + RocketLaunchPadBlock.SURFACE_HEIGHT, centre.getZ() + 0.5D, RocketTier.TIER_4);
            server.overworld().addFreshEntity(rocket);
        });
        check(world, centre, 2, 9, false);
        rate(context, world, centre, 2, 160);
        build(world, at, 4);
        check(world, centre, 4, 25, false);
        rate(context, world, centre, 3, 480);
        hubRate(context, world, at, centre, 80);

        // The console with the 7x7 picked, before and after it is built.
        open(context, world, server -> MenuOpener.openOrConsume(player(server), controller(server, at)));
        context.runOnClient(mc -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,
                LaunchControllerMenu.BUTTON_GRAND));
        context.waitTicks(5);
        world.getServer().runOnServer(server -> {
            fill(controller(server, at));
            expect(controller(server, at).getTargetTier() == LaunchControllerBlockEntity.GRAND, "the 7x7 is picked");
        });
        context.waitTicks(10);
        shot(context, "screen_launch_controller_7x7");
        close(context);
        build(world, at, LaunchControllerBlockEntity.GRAND);
        check(world, centre, 4, 49, true);
        rate(context, world, centre, 4, 960);
        hubRate(context, world, at, centre, 160);
        open(context, world, server -> MenuOpener.openOrConsume(player(server), controller(server, at)));
        shot(context, "screen_launch_controller_7x7_built");
        close(context);
        world.getServer().runOnServer(server -> {
            BlockPos gantry = centre.south(4);
            expect(server.overworld().getBlockState(gantry).is(ModBlocks.LAUNCH_GANTRY.get()), "gantry on the far side");
            expect(!server.overworld().getBlockState(centre.south(3)).is(ModBlocks.LAUNCH_GANTRY.get()),
                    "the 5x5's gantry made room for a pad");
        });
        world.getServer().runCommand("kill @e[type=minecraft:item]");
        view(context, "grand_launch_complex", Vec3.atCenterOf(centre).add(-9, 7, -9),
                Vec3.atCenterOf(centre).add(0, 1.5, 0));

        // Without its gantry the 7x7 is a plain 3x3 to a rocket, and a lone pad row never counts.
        world.getServer().runOnServer(server -> server.overworld().removeBlock(centre.south(4), false));
        check(world, centre, 2, 49, false);
    }

    /** The gallery's 7x7, far enough away from the pads above. */
    private static void gallery(ClientGameTestContext context) {
        context.runOnClient(mc -> mc.player.connection.sendCommand("tp @s ~200 ~ ~200"));
        context.waitTicks(60);
        BlockPos origin = context.computeOnClient(mc -> mc.player.blockPosition());
        context.runOnClient(mc -> mc.player.connection.sendCommand("nerospace gallery"));
        context.waitTicks(100);
        Vec3 pad = Vec3.atCenterOf(origin.offset(24, 1, -48));
        view(context, "gallery_grand_pad", pad.add(4, 9, 17), pad.add(-3, 2, 0));
    }

    private static void build(TestSingleplayerContext world, BlockPos at, int tier) {
        world.getServer().runOnServer(server -> {
            LaunchControllerBlockEntity controller = controller(server, at);
            fill(controller);
            controller.setTargetTier(tier);
            controller.build(player(server));
        });
    }

    private static void fill(LaunchControllerBlockEntity controller) {
        controller.getInputs().setItem(0, new ItemStack(ModBlocks.ROCKET_LAUNCH_PAD.get(), 64));
        controller.getInputs().setItem(1, new ItemStack(ModBlocks.STATION_WALL.get(), 64));
        controller.getInputs().setItem(2, new ItemStack(ModBlocks.LAUNCH_GANTRY.get(), 4));
    }

    private static void check(TestSingleplayerContext world, BlockPos centre, int tier, int size, boolean grand) {
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            Set<BlockPos> pads = LaunchPadMultiblock.connectedPads(level, centre);
            expect(pads.size() == size, size + " pads, found " + pads.size());
            expect(LaunchPadMultiblock.padTier(level, pads) == tier, "pad tier " + tier);
            expect(LaunchPadMultiblock.padTierContaining(level, pads, centre) == tier, "tier " + tier + " at the centre");
            expect(LaunchPadMultiblock.isGrandComplex(level, pads) == grand, "grand = " + grand);
            RocketEntity rocket = LaunchPadMultiblock.rocketAbove(level, pads);
            expect(rocket != null && rocket.isOnValidPad() == (tier >= 4), "a Tier 4 rocket may launch: " + (tier >= 4));
        });
    }

    /** Puts a full Fuel Tank against the pad for a few ticks and compares what reaches the rocket with {@code perTick}. */
    private static void rate(ClientGameTestContext context, TestSingleplayerContext world, BlockPos centre, int out,
            int perTick) {
        BlockPos tank = centre.west(out);
        long start = world.getServer().computeOnServer(server -> {
            empty(server, centre);
            server.overworld().setBlockAndUpdate(tank, ModBlocks.FUEL_TANK.get().defaultBlockState());
            ((FuelTankBlockEntity) server.overworld().getBlockEntity(tank)).getTank().fill(ModFluids.ROCKET_FUEL.get(),
                    FuelTankBlockEntity.CAPACITY, false);
            return server.overworld().getGameTime();
        });
        context.waitTicks(12);
        measure(world, centre, start, perTick, "Fuel Tank");
        world.getServer().runOnServer(server -> server.overworld().removeBlock(tank, false));
    }

    private static void hubRate(ClientGameTestContext context, TestSingleplayerContext world, BlockPos at,
            BlockPos centre, int perTick) {
        context.waitTicks(21); // the controller looks at its pad once a second
        long start = world.getServer().computeOnServer(server -> {
            empty(server, centre);
            controller(server, at).getTank().fill(ModFluids.ROCKET_FUEL.get(), 16_000, false);
            return server.overworld().getGameTime();
        });
        context.waitTicks(12);
        measure(world, centre, start, perTick, "Launch Controller");
        world.getServer().runOnServer(server -> controller(server, at).getTank().drain(16_000, false));
    }

    private static void empty(MinecraftServer server, BlockPos centre) {
        RocketEntity rocket = LaunchPadMultiblock.dockedRocket(server.overworld(), centre);
        rocket.drainFuelRaw(rocket.getFuel());
    }

    private static void measure(TestSingleplayerContext world, BlockPos centre, long start, int perTick, String what) {
        world.getServer().runOnServer(server -> {
            int fuel = LaunchPadMultiblock.dockedRocket(server.overworld(), centre).getFuel();
            long ticks = server.overworld().getGameTime() - start;
            System.out.println("[nerospace-pads] " + what + ": " + fuel + " mB in " + ticks + " ticks, expected " + perTick
                    + " a tick");
            expect(fuel > 0 && fuel % perTick == 0 && Math.abs(fuel / perTick - ticks) <= 1, what + " at " + perTick);
        });
    }

    /** A Tier 1 rocket's console: both lists for a new station and for Luna. */
    private static void console(ClientGameTestContext context, TestSingleplayerContext world, BlockPos pad) {
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            level.setBlockAndUpdate(pad, ModBlocks.ROCKET_LAUNCH_PAD.get().defaultBlockState());
            RocketEntity rocket = new RocketEntity(level, pad.getX() + 0.5D,
                    pad.getY() + RocketLaunchPadBlock.SURFACE_HEIGHT, pad.getZ() + 0.5D, RocketTier.TIER_1);
            rocket.addFuel(RocketTier.TIER_1.fuelCapacity());
            rocket.addOxygen(RocketTier.TIER_1.oxygenCapacity());
            level.addFreshEntity(rocket);
        });
        for (String item : new String[] {"nerospace:rocket_fuel_canister 2", "minecraft:bread 16",
            "nerospace:universal_pipe 32", "nerospace:hull_plating 24", "minecraft:iron_pickaxe"}) {
            world.getServer().runCommand("give @a " + item);
        }
        context.runOnClient(mc -> mc.player.connection.sendCommand("tp @s " + (pad.getX() + 3) + " " + pad.getY() + " "
                + pad.getZ()));
        context.waitTicks(20);
        open(context, world, server -> {
            RocketEntity rocket = LaunchPadMultiblock.dockedRocket(server.overworld(), pad);
            rocket.prepareConsoleFor(player(server));
            MenuOpener.openOrConsume(player(server), rocket);
        });
        pick(context, Destinations.STATION);
        shot(context, "screen_rocket_needs");
        press(context, "gui.nerospace.rocket.tab.bring");
        shot(context, "screen_rocket_bring_station");
        context.getInput().setCursorPos(960 + 3 * (225 - 176) + 40, 540 + 3 * (115 + 4 - 141));
        context.waitTicks(20);
        shot(context, "screen_rocket_bring_hover");
        context.getInput().setCursorPos(4, 4);
        pick(context, Destinations.indexOf(ModDimensions.LUNA_LEVEL));
        shot(context, "screen_rocket_bring_luna");
        press(context, "gui.nerospace.rocket.tab.needs");
        shot(context, "screen_rocket_needs_luna");
        close(context);
    }

    private static void pick(ClientGameTestContext context, int destination) {
        context.runOnClient(mc -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,
                za.co.neroland.nerospace.rocket.RocketMenu.SELECT_DEST_BASE + destination));
        context.waitTicks(20);
    }

    /** Presses the button whose label starts with the translated {@code key}. */
    private static void press(ClientGameTestContext context, String key) {
        context.runOnClient(mc -> {
            String label = net.minecraft.network.chat.Component.translatable(key).getString();
            for (var child : mc.gui.screen().children()) {
                if (child instanceof AbstractButton b && b.getMessage().getString().startsWith(label)) {
                    b.onPress(new net.minecraft.client.input.KeyEvent(257, 0, 0, false));
                    return;
                }
            }
            throw new AssertionError("no button " + label);
        });
        context.waitTicks(5);
    }

    private static void open(ClientGameTestContext context, TestSingleplayerContext world,
            java.util.function.Consumer<MinecraftServer> opener) {
        world.getServer().runOnServer(opener::accept);
        context.waitFor(mc -> mc.gui.screen() instanceof AbstractContainerScreen<?>, 200);
        context.getInput().setCursorPos(4, 4);
        context.waitTicks(20);
    }

    private static void close(ClientGameTestContext context) {
        context.runOnClient(mc -> mc.gui.screen().onClose());
        context.waitTicks(5);
    }

    private static LaunchControllerBlockEntity controller(MinecraftServer server, BlockPos at) {
        return (LaunchControllerBlockEntity) server.overworld().getBlockEntity(at);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void expect(boolean ok, String what) {
        if (!ok) {
            throw new AssertionError("launch pads: " + what);
        }
    }

    private static void view(ClientGameTestContext context, String name, Vec3 cam, Vec3 target) {
        Vec3 d = target.subtract(cam);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        for (int i = 0; i < 30; i++) {
            context.runOnClient(mc -> {
                mc.player.getAbilities().flying = true;
                mc.player.noPhysics = true;
                mc.player.snapTo(cam.x, cam.y - 1.62, cam.z, yaw, pitch);
                mc.player.setDeltaMovement(Vec3.ZERO);
            });
            context.waitTick();
        }
        shot(context, name);
    }

    private static void shot(ClientGameTestContext context, String name) {
        String prop = System.getProperty("nerospace.demo.outDir");
        Path dir = prop != null && !prop.isBlank() ? Path.of(prop)
                : FabricLoader.getInstance().getGameDir().resolve("screenshots").resolve("pads");
        context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(dir));
    }
}
