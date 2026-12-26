package za.co.neroland.nerospace.command;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.fluid.ModFluids;
import za.co.neroland.nerospace.satellite.GroundStationBlock;
import za.co.neroland.nerospace.satellite.GroundStationBlockEntity;
import za.co.neroland.nerospace.satellite.MissionDisplayBlock;
import za.co.neroland.nerospace.satellite.RelayDishBlock;
import za.co.neroland.nerospace.satellite.SatelliteContent;
import za.co.neroland.nerospace.world.station.StationContent;
import za.co.neroland.nerospace.world.station.shipyard.DepotRules;
import za.co.neroland.nerospace.world.station.shipyard.FuelDepotTankBlockEntity;
import za.co.neroland.nerospace.world.station.shipyard.ShipyardContent;
import za.co.neroland.nerospace.world.station.shipyard.ShipyardFabricatorBlock;

/**
 * The satellite and shipyard pieces shared by the gallery and the Nero Mods Demo exhibit, seen from the north. Placed
 * without a player, so the dishes belong to nobody and no satellite or dish is registered.
 */
public final class GroundControlDisplay {

    /** Width of {@link #control}, and its depth from the wall to the front of the Ground Station. */
    public static final int CONTROL_WIDTH = 5;
    public static final int CONTROL_DEPTH = 4;

    private GroundControlDisplay() {
    }

    /**
     * Mission displays and the four satellite items on a wall, with a Ground Station and both dishes in front.
     * {@code wall} is the lowest west block of the wall; the rest stands to its north.
     */
    public static void control(ServerLevel level, BlockPos wall) {
        Direction front = Direction.NORTH;
        BlockState plating = StationContent.HULL_PLATING.get().defaultBlockState();
        BlockState display = SatelliteContent.MISSION_DISPLAY.get().defaultBlockState()
                .setValue(MissionDisplayBlock.FACING, front);
        List<ItemLike> items = List.of(SatelliteContent.SATELLITE_FRAME.get(), SatelliteContent.SURVEY_SATELLITE.get(),
                SatelliteContent.RELAY_SATELLITE.get(), SatelliteContent.WATCH_SATELLITE.get());
        int middle = CONTROL_WIDTH / 2;
        int next = 0;
        for (int dx = 0; dx < CONTROL_WIDTH; dx++) {
            for (int dy = 0; dy < 3; dy++) {
                level.setBlockAndUpdate(wall.offset(dx, dy, 0), plating);
            }
            BlockPos face = wall.offset(dx, 1, 0).relative(front);
            level.setBlockAndUpdate(face.above(), display);
            if (dx == middle) {
                level.setBlockAndUpdate(face, display);
                continue;
            }
            GlowItemFrame frame = new GlowItemFrame(level, face, front);
            frame.setItem(new ItemStack(items.get(next++)));
            NerospaceCommands.makeInvulnerable(frame);
            level.addFreshEntity(frame);
        }
        BlockPos desk = wall.offset(middle, 0, 0).relative(front, CONTROL_DEPTH - 1);
        level.setBlockAndUpdate(desk, SatelliteContent.GROUND_STATION.get().defaultBlockState()
                .setValue(GroundStationBlock.FACING, front));
        if (level.getBlockEntity(desk) instanceof GroundStationBlockEntity station) {
            station.setItem(0, new ItemStack(SatelliteContent.SURVEY_SATELLITE.get()));
        }
        level.setBlockAndUpdate(desk.west(middle), SatelliteContent.RELAY_UPLINK.get().defaultBlockState()
                .setValue(RelayDishBlock.FACING, front));
        level.setBlockAndUpdate(desk.east(middle), SatelliteContent.RELAY_RECEIVER.get().defaultBlockState()
                .setValue(RelayDishBlock.FACING, front));
    }

    /** A Shipyard Fabricator at {@code pos} facing north. */
    public static void fabricator(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, ShipyardContent.SHIPYARD_FABRICATOR.get().defaultBlockState()
                .setValue(ShipyardFabricatorBlock.FACING, Direction.NORTH));
    }

    /** One Fuel Depot Tank with {@code quarters} quarters of its fuel, which its own tick then shows. */
    public static void tank(ServerLevel level, BlockPos pos, int quarters) {
        level.setBlockAndUpdate(pos, ShipyardContent.FUEL_DEPOT_TANK.get().defaultBlockState());
        if (level.getBlockEntity(pos) instanceof FuelDepotTankBlockEntity tank) {
            tank.getTank().fill(ModFluids.ROCKET_FUEL.get(),
                    (long) NerospaceConfig.fuelDepotCapacityMb() * quarters / DepotRules.LEVELS, false);
        }
    }
}
