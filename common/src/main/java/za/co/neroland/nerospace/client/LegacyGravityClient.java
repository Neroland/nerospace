package za.co.neroland.nerospace.client;

//? if <1.20.5 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerospace.registry.ModDimensions;
import za.co.neroland.nerospace.world.gravity.GravityManager;
import za.co.neroland.nerospace.world.gravity.GravityScanRules;
*///?}

/**
 * The Asteroid Belt's pull on lines without the vanilla gravity attribute (before Minecraft 1.20.5). A player moves on
 * their own client there, so the server cannot make them float; this gives back the part of vanilla's fall that the
 * belt does not have. Mag Boots pull normally again. Does nothing on newer lines, where the attribute does the work.
 */
public final class LegacyGravityClient {

    private LegacyGravityClient() {
    }

    public static void tick() {
        //? if <1.20.5 {
        /*LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !ModDimensions.ASTEROID_BELT_LEVEL.equals(player.level().dimension())
                || ClientSuit.magBooted() || player.onGround() || player.isInWater() || player.isInLava()
                || player.isNoGravity() || player.getAbilities().flying || player.isFallFlying()
                || player.onClimbable() || player.isPassenger() || player.hasEffect(MobEffects.SLOW_FALLING)
                || player.hasEffect(MobEffects.LEVITATION)) {
            return;
        }
        Vec3 v = player.getDeltaMovement();
        double vy = GravityScanRules.correctedDy(v.y, 0.08D,
                GravityManager.defaultFactor(ModDimensions.ASTEROID_BELT_LEVEL));
        player.setDeltaMovement(v.x, vy, v.z);
        *///?}
    }
}
