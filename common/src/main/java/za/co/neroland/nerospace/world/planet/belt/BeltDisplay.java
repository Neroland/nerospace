package za.co.neroland.nerospace.world.planet.belt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.ore.CoreOres;

/**
 * The Asteroid Belt as an exhibit: what {@code /nerospace gallery} and Nerospace's plot in the Nero Mods Demo world put
 * on show. Everything is posed: the drifters hang still and the Drift Catcher has no power.
 */
public final class BeltDisplay {

    private BeltDisplay() {
    }

    /** A lump of asteroid, five blocks across, with one of each belt ore showing. {@code centre} is its middle. */
    public static void lump(ServerLevel level, BlockPos centre) {
        BlockState rock = BeltContent.ASTEROID_ROCK.get().defaultBlockState();
        BlockState dust = BeltContent.ASTEROID_REGOLITH.get().defaultBlockState();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int far = dx * dx + dz * dz + 2 * dy * dy;
                    if (far <= 6) {
                        level.setBlockAndUpdate(centre.offset(dx, dy, dz), dy == 1 ? dust : rock);
                    }
                }
            }
        }
        for (int face = -2; face <= 2; face += 4) {
            level.setBlockAndUpdate(centre.offset(0, 0, face), CoreOres.FERRONICKEL_ORE.get().defaultBlockState());
            level.setBlockAndUpdate(centre.offset(1, 0, face), CoreOres.IRIDIUM_ORE.get().defaultBlockState());
            level.setBlockAndUpdate(centre.offset(-1, 0, face), CoreOres.VOLATILE_ICE.get().defaultBlockState());
        }
        level.setBlockAndUpdate(centre.offset(-1, -1, 1), BeltContent.CHONDRITE.get().defaultBlockState());
    }

    /** The three drifters in a row to the east of {@code first}: rock, iridium and ice. */
    public static void drifters(ServerLevel level, Vec3 first, double step) {
        DrifterRules.Kind[] kinds = DrifterRules.Kind.values();
        for (int i = 0; i < kinds.length; i++) {
            DrifterEntity.pose(level, first.add(i * step, i == 1 ? 0.6D : 0.0D, 0.0D), i, kinds[i]);
        }
    }

    /** An idle Drift Catcher facing south. */
    public static void catcher(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, DerelictContent.DRIFT_CATCHER.get().defaultBlockState()
                .setValue(DriftCatcherBlock.FACING, Direction.SOUTH));
    }

    /** A storm shelter: a roof of Shield Panels on four posts, three blocks square. {@code corner} is its north-west foot. */
    public static void shelter(ServerLevel level, BlockPos corner) {
        BlockState panel = BeltContent.SHIELD_PANEL.get().defaultBlockState();
        BlockState post = BeltContent.ASTEROID_BRICKS.get().defaultBlockState();
        for (int dx = 0; dx <= 2; dx++) {
            for (int dz = 0; dz <= 2; dz++) {
                level.setBlockAndUpdate(corner.offset(dx, 2, dz), panel);
                if (dx != 1 && dz != 1) {
                    level.setBlockAndUpdate(corner.offset(dx, 0, dz), post);
                    level.setBlockAndUpdate(corner.offset(dx, 1, dz), post);
                }
            }
        }
    }

    /** A wrecked shuttle, bow to the east, its lockers left out. {@code deck} is the middle of its deck. */
    public static void shuttle(ServerLevel level, BlockPos deck) {
        DerelictShipFeature.pose(level, deck);
    }
}
