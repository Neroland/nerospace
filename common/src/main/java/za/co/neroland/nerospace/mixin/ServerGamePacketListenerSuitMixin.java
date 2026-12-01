package za.co.neroland.nerospace.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;

import org.spongepowered.asm.mixin.Mixin;
//? if <1.21.11 {
/*import org.spongepowered.asm.mixin.Shadow;
*///?}
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import za.co.neroland.nerospace.suit.MovementAllowance;

/**
 * Keeps vanilla's two movement checks from fighting suit flight, and only while {@link MovementAllowance} holds a
 * grant for this connection's player. Without a grant both handlers return vanilla's own values, so unsuited
 * players are checked exactly as before.
 *
 * <ul>
 *   <li>Flying kick: the airborne counters are zeroed at the head of {@code tick()} while the grant is live, so
 *       the {@code multiplayer.disconnect.flying} branch (in {@code tick} before 1.21.10, {@code tickPlayer} from
 *       it) never sees more than one tick of hover. From 1.21.11 vanilla's public {@code resetFlyingTicks()} does
 *       this; earlier lines write the two fields directly (both present, same names, 1.20 to 1.21.10).</li>
 *   <li>"moved too quickly": the non-elytra threshold ({@code 100.0F}, squared blocks per packet) is raised to the
 *       suit's own speed cap squared, never lowered. It sits in {@code handleMovePlayer} up to 26.2 and in
 *       {@code handlePlayerPositionChange} on 26.3.</li>
 * </ul>
 * Both injectors are {@code require = 0}: a target that moves on some line leaves vanilla behaviour in place
 * rather than failing the game.
 */

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerSuitMixin {

    //? if <1.21.11 {
    /*@Shadow
    private int aboveGroundTickCount;

    @Shadow
    private int aboveGroundVehicleTickCount;
    *///?}

    @Inject(method = "tick()V", at = @At("HEAD"), require = 0, expect = 0)
    private void nerospace$suitFlightAirborne(CallbackInfo ci) {
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        if (!MovementAllowance.suppressFlyingKick(self.player)) {
            return;
        }
        //? if >=1.21.11 {
        self.resetFlyingTicks();
        //?} else {
        /*this.aboveGroundTickCount = 0;
        this.aboveGroundVehicleTickCount = 0;
        *///?}
    }

    //? if >=26.3 {
    /*@ModifyConstant(method = "handlePlayerPositionChange", constant = @Constant(floatValue = 100.0F), require = 0,
            expect = 0)
    *///?} else {
    @ModifyConstant(method = "handleMovePlayer", constant = @Constant(floatValue = 100.0F), require = 0, expect = 0)
    //?}
    private float nerospace$suitSpeedCap(float vanilla) {
        return MovementAllowance.tooQuicklyThreshold(((ServerGamePacketListenerImpl) (Object) this).player, vanilla);
    }
}
