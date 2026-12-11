package za.co.neroland.nerospace.fluid;

// 26.4 has one fluid per liquid; there the common fluid.NerospaceLiquidFluid replaces this class.
//? if <26.4 {
/*import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;


/^*
 * Fabric implementation of Titan's {@code methane} as a vanilla {@link FlowingFluid} subclass, built like
 * {@link RocketFuelFluid}. Low viscosity: it flows fast and far like water (tick delay 5, drop-off 1), never
 * makes new sources, and freezes nothing. The bucket and block resolve lazily through {@code TitanContent}.
 ^/
public abstract class MethaneFluid extends FlowingFluid {

    @Override
    public Fluid getFlowing() {
        return ModFluids.METHANE_FLOWING.get();
    }

    @Override
    public Fluid getSource() {
        return ModFluids.METHANE.get();
    }

    @Override
    public Item getBucket() {
        return za.co.neroland.nerospace.world.planet.titan.TitanContent.METHANE_BUCKET.get();
    }

    @Override
    public boolean isSame(Fluid fluid) {
        return fluid == ModFluids.METHANE.get() || fluid == ModFluids.METHANE_FLOWING.get();
    }

    //? if >=1.21.2 {
    @Override
    protected boolean canConvertToSource(ServerLevel level) {
    //?} else {
    /^@Override
    protected boolean canConvertToSource(net.minecraft.world.level.Level level) {
    ^///?}
        return false;
    }

    @Override
    protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
    }

    @Override
    protected int getSlopeFindDistance(LevelReader level) {
        return 4;
    }

    @Override
    protected int getDropOff(LevelReader level) {
        return 1;
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return 5;
    }

    @Override
    protected float getExplosionResistance() {
        return 100.0F;
    }

    @Override
    public boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid fluid, Direction direction) {
        return direction == Direction.DOWN && !isSame(fluid);
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
        return za.co.neroland.nerospace.world.planet.titan.TitanContent.LIQUID_METHANE.get().defaultBlockState()
                .setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }

    public static final class Source extends MethaneFluid {
        @Override
        public int getAmount(FluidState state) {
            return 8;
        }

        @Override
        public boolean isSource(FluidState state) {
            return true;
        }
    }

    public static final class Flowing extends MethaneFluid {
        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public int getAmount(FluidState state) {
            return state.getValue(LEVEL);
        }

        @Override
        public boolean isSource(FluidState state) {
            return false;
        }
    }
}
*///?}
