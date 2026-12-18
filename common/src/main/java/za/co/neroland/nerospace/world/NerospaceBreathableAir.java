package za.co.neroland.nerospace.world;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.oxygen.BreathableAir;
import za.co.neroland.nerolandcore.oxygen.BreathableAirProvider;

import za.co.neroland.nerospace.api.NerospaceOxygen;

/**
 * Nerospace's answer to Neroland Core's breathable-air contract (Core 1.36.0): other mods ask
 * {@link BreathableAir} whether the air on a Nerospace world is breathable, and their oxygen machines (NeroColonies'
 * Colony Oxygen Generator, say) supply air through it, without naming Nerospace.
 *
 * <ul>
 *   <li>{@link #airless}: the planet's airless trait ({@link OxygenManager#isAirless}); any dimension that is not a
 *       Nerospace planet has air.</li>
 *   <li>{@link #pressureAt}: full pressure off an airless world. On one, full pressure where the player rules say the
 *       air is breathable (terraformed ground, a full oxygen field cell, a terraform overlay, a launch pad, pod or
 *       dock nearby, enough contributed oxygen), else the higher of the oxygen field's concentration and the
 *       contributed pressure. Contributions whose source id is in the ignored namespace are left out of both.</li>
 *   <li>{@link #supply} and {@link #withdraw}: an external contribution through {@link NerospaceOxygen}, with the
 *       same bounds and the same expiry.</li>
 * </ul>
 *
 * <p>Never loads a chunk: an unloaded position on an airless world reads 0. Nothing here is player-keyed; a supply's
 * source id names a machine.</p>
 */
public final class NerospaceBreathableAir implements BreathableAirProvider {

    public static final NerospaceBreathableAir INSTANCE = new NerospaceBreathableAir();

    private NerospaceBreathableAir() {
    }

    /** Registers Nerospace with Core's breathable-air facade. Called once from common init. */
    public static void register() {
        BreathableAir.register(INSTANCE);
    }

    @Override
    public boolean airless(ServerLevel level) {
        return OxygenManager.isAirless(level.dimension());
    }

    @Override
    public int pressureAt(ServerLevel level, BlockPos pos, @Nullable String ignoredNamespace) {
        if (!OxygenManager.isAirless(level.dimension())) {
            return BreathableAir.MAX_PRESSURE;
        }
        if (!level.hasChunkAt(pos)) {
            return 0;
        }
        if (OxygenManager.isBreathable(level, pos, ignoredNamespace)) {
            return BreathableAir.MAX_PRESSURE;
        }
        return Math.max(OxygenFieldManager.get(level).concentrationAt(pos),
                OxygenManager.contributionPressure(level, pos, ignoredNamespace));
    }

    @Override
    public boolean supply(ServerLevel level, Identifier source, BlockPos centre, int radius, int strength,
            long durationTicks) {
        // contribute answers "did the stored value change"; an identical refresh is still held.
        boolean changed = NerospaceOxygen.contribute(level, source, centre, radius, strength, durationTicks);
        return changed || level.hasChunkAt(centre);
    }

    @Override
    public boolean withdraw(ServerLevel level, Identifier source) {
        return NerospaceOxygen.remove(level, source);
    }
}
