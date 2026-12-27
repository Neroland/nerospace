package za.co.neroland.nerospace.fabric.gametest;

import java.util.List;
import java.util.function.Supplier;

import com.mojang.serialization.JsonOps;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import za.co.neroland.nerolandcore.freight.Freight;
import za.co.neroland.nerolandcore.freight.FreightConformance;
import za.co.neroland.nerolandcore.freight.FreightPlace;
import za.co.neroland.nerolandcore.freight.FreightState;
import za.co.neroland.nerolandcore.freight.FreightTicket;
import za.co.neroland.nerospace.registry.ModBlocks;
import za.co.neroland.nerospace.route.CargoFlights;
import za.co.neroland.nerospace.route.CargoPadBlockEntity;
import za.co.neroland.nerospace.route.CargoRocketEntity;
import za.co.neroland.nerospace.route.PadRecord;
import za.co.neroland.nerospace.route.RouteRegistry;
import za.co.neroland.nerospace.route.freight.CargoPadFreight;
import za.co.neroland.nerospace.route.freight.FreightStore;

/**
 * DEV ONLY: freight by Cargo Rocket with real pads, rockets and goods, and Core's FreightConformance over it. Run it with
 * {@code ./gradlew :fabric:26.4.1:testFreight}; it only acts when that task sets {@code nerospace.gametest=freight}.
 */
public final class FreightClientGameTest implements FabricClientGameTest {

    private static final int RADIUS = 6;

    private BlockPos here = BlockPos.ZERO;
    private BlockPos there = BlockPos.ZERO;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!"freight".equals(System.getProperty("nerospace.gametest"))) {
            return; // the captures share this source set
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server -> {
                BlockPos start = server.getPlayerList().getPlayers().get(0).blockPosition().above(4);
                this.here = start.offset(8, 0, 0);
                this.there = start.offset(-8, 0, 16);
                buildPad(server.overworld(), this.here);
                buildPad(server.overworld(), this.there);
            });
            context.waitTicks(40); // the pads register themselves on their first tick
            world.getServer().runOnServer(server -> {
                standRocket(server.overworld(), this.here);
            });
            context.waitTicks(5);
            world.getServer().runOnServer(this::conformance);
            world.getServer().runOnServer(this::playersAndRestarts);
            System.out.println("[nerospace-freight] all checks passed");
        }
    }

    private void conformance(MinecraftServer server) {
        new FreightConformance(provider(), server, place(server, this.here), place(server, this.there),
                place(server, this.here.offset(500, 0, 0)), goods()).verify(number -> {
                    for (int i = 0; i < 40 && provider().status(server, number).state() != FreightState.ARRIVED; i++) {
                        pass(server, 1_200);
                    }
                });
        check(FreightStore.get(server).hold().isEmpty(), "goods left behind");
        pass(server, 24_000);
        check(rocketAt(server, this.here) != null, "the rocket did not come home");
        check(rocketAt(server, this.there) == null, "a rocket was left at the far pad");
    }

    private void playersAndRestarts(MinecraftServer server) {
        RouteRegistry registry = RouteRegistry.get(server);
        FreightPlace from = place(server, this.here);
        FreightPlace to = place(server, this.there);
        CargoPadBlockEntity pad = pad(server, this.here);

        // A player's cargo in the hold has the rocket first; freight goes once it is gone.
        FreightTicket ticket = ship(server, from, to);
        pad.setItem(0, new ItemStack(Items.DIRT, 3));
        pass(server, 20);
        check(state(server, ticket) == FreightState.WAITING, "freight took a rocket with a player's cargo waiting");
        check(Freight.quotes(server, from, to).isEmpty(), "a quote for a pad in use");
        check(pad.getItem(0).getCount() == 3, "the player's cargo was touched");
        pad.setItem(0, ItemStack.EMPTY);
        pass(server, 20);
        check(state(server, ticket) == FreightState.MOVING, "freight did not leave a free pad");

        // What is saved while the rocket flies reads back whole, and once.
        var ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
        var saved = FreightStore.codec().encodeStart(ops, FreightStore.get(server)).getOrThrow();
        check(same(FreightStore.codec().parse(ops, saved).getOrThrow().hold().get(ticket.number()).goods()),
                "a restart changed the goods");
        // A stack of a removed mod costs that stack alone.
        var stacks = saved.getAsJsonObject().getAsJsonObject("hold").getAsJsonArray("shipments").get(0)
                .getAsJsonObject().getAsJsonArray("goods");
        stacks.get(0).getAsJsonObject().addProperty("id", "goneaway:thing");
        check(FreightStore.codec().parse(ops, saved).getOrThrow().hold().get(ticket.number()).goods().size() == 1,
                "one lost item cost the whole hold");

        // The far pad goes while the rocket is in the air: the goods come back.
        PadRecord far = pad(server, this.there).record();
        server.overworld().removeBlock(this.there, false);
        check(registry.pad(far.id()) == null, "the pad is still registered");
        pass(server, 24_000);
        check(state(server, ticket) == FreightState.RETURNED, "goods for a lost pad are " + state(server, ticket));
        check(same(Freight.collect(server, ticket)), "the returned goods changed");
        check(Freight.collect(server, ticket).isEmpty(), "handed out twice");
        check(rocketAt(server, this.here) != null, "the rocket did not come home from the lost pad");
        check(rocketAt(server, this.here).getFuel() > 0, "it came home dry");
    }

    /** Lets game time pass and runs the flight driver for a second. */
    private static void pass(MinecraftServer server, int ticks) {
        server.getWorldData().overworldData().setGameTime(server.overworld().getGameTime() + ticks);
        for (int i = 0; i < 20; i++) {
            CargoFlights.tick(server);
        }
    }

    private static FreightTicket ship(MinecraftServer server, FreightPlace from, FreightPlace to) {
        return Freight.ship(server, CargoPadFreight.ID, from, to, goods().get())
                .orElseThrow(() -> new AssertionError("nothing took the goods"));
    }

    private static FreightState state(MinecraftServer server, FreightTicket ticket) {
        return Freight.status(server, ticket).state();
    }

    private static CargoPadFreight provider() {
        return CargoPadFreight.instance();
    }

    private static Supplier<List<ItemStack>> goods() {
        return () -> {
            ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
            pick.setDamageValue(7);
            return List.of(new ItemStack(Items.BREAD, 64), pick);
        };
    }

    private static boolean same(List<ItemStack> got) {
        List<ItemStack> want = goods().get();
        return got.size() == want.size() && ItemStack.matches(want.get(0), got.get(0))
                && ItemStack.matches(want.get(1), got.get(1));
    }

    private static FreightPlace place(MinecraftServer server, BlockPos centre) {
        return new FreightPlace(server.overworld().dimension(), centre, RADIUS);
    }

    private static CargoPadBlockEntity pad(MinecraftServer server, BlockPos pos) {
        return (CargoPadBlockEntity) server.overworld().getBlockEntity(pos);
    }

    private static CargoRocketEntity rocketAt(MinecraftServer server, BlockPos pos) {
        return pad(server, pos).dockedRocket();
    }

    private static void buildPad(ServerLevel level, BlockPos centre) {
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-1, 0, -1), centre.offset(1, 0, 1))) {
            level.setBlockAndUpdate(pos.immutable(), (pos.equals(centre) ? ModBlocks.CARGO_PAD
                    : ModBlocks.ROCKET_LAUNCH_PAD).get().defaultBlockState());
        }
    }

    private static void standRocket(ServerLevel level, BlockPos pad) {
        CargoRocketEntity rocket = CargoRocketEntity.standOn(level, pad);
        rocket.addFuel(CargoRocketEntity.FUEL_CAPACITY);
        level.addFreshEntity(rocket);
    }

    private static void check(boolean ok, String problem) {
        if (!ok) {
            throw new AssertionError(problem);
        }
    }
}
