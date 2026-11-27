package za.co.neroland.nerospace.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;

import za.co.neroland.nerospace.config.NerospaceConfig;

/**
 * Jet plumes under suited players. Client particles only: nothing touches blocks, and the density is the
 * client's own {@code particles.jet.perPlayerPerTick}. Players farther than 48 blocks get no plume.
 */
public final class SuitPlumes {

    private static final double RANGE_SQ = 48.0D * 48.0D;
    private static final RandomSource RANDOM = RandomSource.create();

    private SuitPlumes() {
    }

    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || !NerospaceConfig.particlesEnabled()) {
            return;
        }
        double rate = NerospaceConfig.particlesJetPerPlayerPerTick();
        if (rate <= 0.0D) {
            return;
        }
        for (Player player : level.players()) {
            if (player.isSpectator() || player.distanceToSqr(mc.player) > RANGE_SQ) {
                continue;
            }
            boolean thrusting;
            boolean boost = false;
            if (player == mc.player) {
                int mode = ClientSuit.status().mode();
                thrusting = SuitPlumeRules.localThrusting(mode);
                boost = mode == 3;
            } else {
                thrusting = SuitPlumeRules.otherThrusting(SuitClient.flightFitted(player), player.onGround(),
                        player.isInWater(), player.isPassenger(), player.getY() - player.yo);
            }
            if (!thrusting) {
                continue;
            }
            int n = SuitPlumeRules.count(rate, boost, RANDOM.nextDouble());
            double yaw = Math.toRadians(player.getYRot());
            // Behind the shoulders: the back of the chest pack.
            double bx = player.getX() + Math.sin(yaw) * 0.3D;
            double bz = player.getZ() - Math.cos(yaw) * 0.3D;
            double by = player.getY() + 0.9D;
            for (int i = 0; i < n; i++) {
                double side = (RANDOM.nextBoolean() ? 1 : -1) * 0.15D;
                double px = bx + Math.cos(yaw) * side;
                double pz = bz + Math.sin(yaw) * side;
                level.addParticle(i % 3 == 2 ? ParticleTypes.SMOKE : ParticleTypes.FLAME, px, by, pz,
                        (RANDOM.nextDouble() - 0.5D) * 0.02D, -0.12D - RANDOM.nextDouble() * 0.05D,
                        (RANDOM.nextDouble() - 0.5D) * 0.02D);
            }
        }
    }
}
