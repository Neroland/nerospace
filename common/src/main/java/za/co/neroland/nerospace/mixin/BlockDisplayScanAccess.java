package za.co.neroland.nerospace.mixin;

import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Reaches {@link Display.BlockDisplay}'s private block-state setter for the Survey Scanner's ore highlight
 * ({@code client.SuitScanHighlights}). Same name from 1.20 to 26.3. No behaviour is changed.
 */
@Mixin(Display.BlockDisplay.class)
public interface BlockDisplayScanAccess {

    @Invoker("setBlockState")
    void nerospace$setBlockState(BlockState state);
}
