package za.co.neroland.nerospace.fabric.gametest;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;

import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.nerolandcore.registry.ModBlocks;
import za.co.neroland.nerospace.platform.EnergyLookup;
import za.co.neroland.nerospace.suit.SuitDockBlockEntity;
import za.co.neroland.nerospace.suit.SuitFabricatorBlockEntity;
import za.co.neroland.nerospace.world.station.StationContent;

/**
 * DEV ONLY: a Creative Battery next to the Suit Fabricator and the Suit Dock fills them, on every side and through a
 * Universal Pipe, and a Solar Wing's energy can be found by what stands beside it. Run it with
 * {@code ./gradlew :fabric:26.4.1:testEnergy}; it only acts when that task sets {@code nerospace.gametest=energy}.
 */
public final class EnergyClientGameTest implements FabricClientGameTest {

    private final List<BlockPos> charged = new ArrayList<>();
    private BlockPos wing = BlockPos.ZERO;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!"energy".equals(System.getProperty("nerospace.gametest"))) {
            return; // the captures share this source set
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server -> {
                ServerLevel level = server.overworld();
                BlockPos start = server.getPlayerList().getPlayers().get(0).blockPosition().above(4);
                Block fabricator = za.co.neroland.nerospace.registry.ModBlocks.SUIT_FABRICATOR.get();
                Block dock = za.co.neroland.nerospace.registry.ModBlocks.SUIT_DOCK.get();
                int row = 0;
                for (Block block : List.of(fabricator, dock)) {
                    for (Direction side : Direction.values()) {
                        BlockPos pos = start.offset(4 * side.ordinal() - 10, 0, 6 + row);
                        place(level, pos, block);
                        place(level, pos.relative(side), ModBlocks.CREATIVE_BATTERY.get());
                        this.charged.add(pos);
                    }
                    BlockPos piped = start.offset(-10, 0, -6 - row);
                    place(level, piped, block);
                    place(level, piped.east(), za.co.neroland.nerospace.registry.ModBlocks.UNIVERSAL_PIPE.get());
                    place(level, piped.east(2), za.co.neroland.nerospace.registry.ModBlocks.UNIVERSAL_PIPE.get());
                    place(level, piped.east(3), ModBlocks.CREATIVE_BATTERY.get());
                    this.charged.add(piped);
                    row += 4;
                }
                this.wing = start.offset(8, 0, -6);
                place(level, this.wing, StationContent.SOLAR_WING.get());
            });
            context.waitTicks(60);
            world.getServer().runOnServer(server -> {
                List<String> problems = new ArrayList<>();
                for (int i = 0; i < this.charged.size(); i++) {
                    var be = server.overworld().getBlockEntity(this.charged.get(i));
                    long energy = be instanceof SuitFabricatorBlockEntity f ? f.energy().getAmount()
                            : ((SuitDockBlockEntity) be).energy().getAmount();
                    String name = be.getClass().getSimpleName() + (i % 7 == 6 ? " through a pipe"
                            : " with a battery " + Direction.values()[i % 7]);
                    System.out.println("[nerospace-energy] " + name + ": " + energy);
                    if (energy <= 0) {
                        problems.add(name + " got no energy");
                    }
                }
                NeroEnergyStorage store = EnergyLookup.INSTANCE.find(server.overworld(), this.wing, null);
                if (store == null) {
                    problems.add("a Solar Wing's energy cannot be found");
                }
                if (!problems.isEmpty()) {
                    throw new AssertionError(String.join("; ", problems));
                }
            });
            System.out.println("[nerospace-energy] all checks passed");
        }
    }

    private static void place(ServerLevel level, BlockPos pos, Block block) {
        level.setBlockAndUpdate(pos, block.defaultBlockState());
    }
}
