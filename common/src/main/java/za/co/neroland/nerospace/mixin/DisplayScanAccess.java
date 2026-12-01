package za.co.neroland.nerospace.mixin;

import com.mojang.math.Transformation;

import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Reaches {@link Display}'s private setters so the Survey Scanner can dress a client-only block display as an ore
 * highlight ({@code client.SuitScanHighlights}). Same names from 1.20 to 26.3. No behaviour is changed.
 */
@Mixin(Display.class)
public interface DisplayScanAccess {

    @Invoker("setTransformation")
    void nerospace$setTransformation(Transformation transformation);

    @Invoker("setBrightnessOverride")
    void nerospace$setBrightnessOverride(Brightness brightness);

    @Invoker("setViewRange")
    void nerospace$setViewRange(float range);

    @Invoker("setGlowColorOverride")
    void nerospace$setGlowColorOverride(int colour);
}
