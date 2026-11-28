package za.co.neroland.nerospace.world.planet.titan.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

import za.co.neroland.nerospace.world.OxygenManager;
import za.co.neroland.nerospace.world.planet.PlanetHazards;
import za.co.neroland.nerospace.world.planet.titan.MethaneRules;

/**
 * Liquid methane, the world block of the {@code nerospace:methane} fluid. Dark, glassy and about 94 K: an entity whose
 * feet are in it freezes like in powder snow ({@link MethaneRules}), unless it is a native creature or a player in a
 * full Cryo or Adaptive Weave suit. It puts out fire and never burns. Constant work per entity per tick, no scan.
 */
public class MethaneLiquidBlock extends LiquidBlock {

    public MethaneLiquidBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
            InsideBlockEffectApplier effects, boolean isPrecise) {
        if (!level.isClientSide() && pos.equals(entity.blockPosition()) && entity instanceof LivingEntity living) {
            boolean player = living instanceof ServerPlayer;
            if (MethaneRules.chills(player, player ? OxygenManager.suitClass((ServerPlayer) living) : null,
                    PlanetHazards.isNative(living))) {
                living.setTicksFrozen(MethaneRules.frozenTicksAfter(living.getTicksFrozen(),
                        living.getTicksRequiredToFreeze()));
            }
            if (living.isOnFire()) {
                living.clearFire();
            }
        }
        super.entityInside(state, level, pos, entity, effects, isPrecise);
    }
}
