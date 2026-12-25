package za.co.neroland.nerospace.suit;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerolandcore.radiation.Radiation;
import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.network.ModNetwork;
import za.co.neroland.nerospace.network.SuitStatusPayload;
import za.co.neroland.nerospace.world.gravity.GravityManager;
import za.co.neroland.nerospace.world.planet.belt.BeltSun;

/**
 * Sends the worn chest's live readings to its wearer for the HUD: at most every {@link #PERIOD} ticks (4 Hz) and
 * only when a value changed. Called once per player tick from {@link SuitTicker#tick}, after flight has run.
 *
 * <p><b>Privacy (POPIA/GDPR):</b> the last-sent snapshot is weakly keyed by the player object (cleared with it) and
 * stores no identifier. The payload carries item numbers only and goes to the wearer alone.</p>
 */
public final class SuitStatusSync {

    /** Ticks between sends: 5 ticks = 4 Hz. */
    public static final int PERIOD = 5;

    private static final Map<ServerPlayer, SuitStatusPayload> SENT = new WeakHashMap<>();

    private SuitStatusSync() {
    }

    public static void tick(ServerPlayer player) {
        if (player.tickCount % PERIOD != 0) {
            return;
        }
        SuitStatusPayload last = SENT.get(player);
        SuitStatusPayload next = read(player);
        if (next == null) {
            // Chest off: one clearing packet if the client was showing a readout, then forget the player.
            if (last != null) {
                SENT.remove(player);
                ModNetwork.sendToPlayer(player, SuitStatusPayload.NONE);
            }
            return;
        }
        if (!changed(last, next)) {
            return;
        }
        SENT.put(player, next);
        ModNetwork.sendToPlayer(player, next);
    }

    /** Whether {@code next} differs from what the client last got ({@code null} = nothing sent yet). */
    public static boolean changed(SuitStatusPayload last, SuitStatusPayload next) {
        return last == null || !last.equals(next);
    }

    private static SuitStatusPayload read(ServerPlayer player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof SuitPieceItem piece) || piece.piece() != SuitPiece.CHEST) {
            return null;
        }
        SuitLoadout loadout = SuitStacks.loadout(chest);
        int capacity = SuitEnergyMath.capacity(loadout.frameEnum(), loadout.moduleCount(SuitIds.POWER_CELL),
                NerospaceConfig.suitEnergyCapacityMultiplier());
        SuitFlight.Live live = SuitFlight.live(player);
        int energy;
        int rcs;
        int heat;
        int mode;
        if (live != null && live.seeded) {
            energy = live.energy;
            rcs = live.rcs;
            heat = live.heat;
            mode = live.mode.ordinal();
        } else {
            SuitCoreState core = SuitStacks.core(chest);
            energy = core.energy();
            rcs = core.rcs();
            heat = core.heat();
            mode = SuitFlightMath.Mode.GROUNDED.ordinal();
        }
        int flags = SuitStatusPayload.FLAG_SUIT;
        if (SuitView.slot(chest).breached()) {
            flags |= SuitStatusPayload.FLAG_BREACHED;
        }
        if (player.onGround()) {
            flags |= SuitStatusPayload.FLAG_GROUNDED;
        }
        ServerLevel level = player.level();
        int radiation = 0;
        if (SuitModuleMath.activeCount(SuitModules.active(player, SuitPiece.HELMET), SuitIds.RAD_GAUGE) > 0) {
            flags |= SuitStatusPayload.FLAG_GAUGE;
            // Through Core, so another mod's radiation shows on the same gauge.
            radiation = Radiation.levelAt(level, player.blockPosition());
            if (BeltSun.isBelt(level.dimension()) && BeltSun.shaded(level, player.blockPosition())) {
                flags |= SuitStatusPayload.FLAG_SHADED;
            }
        }
        if (SuitModules.magBooted(player)) {
            flags |= SuitStatusPayload.FLAG_MAG;
        }
        int gravity = gravityHundredths(GravityManager.factorAt(level, player.blockPosition()));
        return new SuitStatusPayload(Math.max(0, Math.min(energy, capacity)), capacity, rcs, heat, mode, flags,
                gravity, radiation);
    }

    /** Gravity factor as whole hundredths, clamped so a wild override cannot overflow the VarInt. */
    public static int gravityHundredths(double factor) {
        if (Double.isNaN(factor)) {
            return 100;
        }
        return (int) Math.round(Math.max(-100.0D, Math.min(100.0D, factor)) * 100.0D);
    }
}
