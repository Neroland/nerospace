package za.co.neroland.nerospace.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerospace.registry.ModDimensions;
import za.co.neroland.nerospace.suit.SuitFlightMath;
import za.co.neroland.nerospace.world.planet.titan.ThickAtmosphereRules;
import za.co.neroland.nerospace.world.planet.titan.TitanNumbers;

/**
 * Client side of Titan's thick air: caps the local player's fall speed at the terminal velocity (the player moves on
 * the client, so this is what makes the fall look and feel slow). Skipped while the Pathfinder Suit reports a flight
 * mode other than grounded, so the suit stays authoritative. The server caps the fall distance separately.
 */
public final class ThickAtmosphereClient {

    private ThickAtmosphereClient() {
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !ModDimensions.TITAN_LEVEL.equals(player.level().dimension())) {
            return;
        }
        boolean suitMoving = ClientSuit.active()
                && ClientSuit.status().mode() != SuitFlightMath.Mode.GROUNDED.ordinal();
        boolean inFluid = player.isInWater() || player.isInLava()
                || !player.level().getFluidState(player.blockPosition()).isEmpty();
        if (!ThickAtmosphereRules.applies(player.onGround(), inFluid, player.isNoGravity(),
                player.getAbilities().flying, player.isFallFlying(), player.onClimbable(), suitMoving)) {
            return;
        }
        Vec3 v = player.getDeltaMovement();
        double vy = ThickAtmosphereRules.cappedVy(v.y, TitanNumbers.TERMINAL_VELOCITY);
        if (vy != v.y) {
            player.setDeltaMovement(v.x, vy, v.z);
        }
    }
}
