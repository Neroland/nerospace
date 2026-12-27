package za.co.neroland.nerospace.meteor;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import za.co.neroland.nerolandcore.data.SavedDataCompat;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.satellite.SatelliteTicker;
import za.co.neroland.nerospace.satellite.WatchRules;

/**
 * Per-{@link ServerLevel} driver + persistent state for natural meteor events (meteor-events design
 * §3). Holds the live impact sites and a cooldown, schedules a rare meteor near a random online
 * player when the cooldown elapses, advances each site (SCHEDULED → spawns the falling entity →
 * LANDED), and answers "nearest site" for the tracker.
 *
 * <p>Cross-loader port note: the first {@link SavedData} in the multiloader (vanilla
 * {@code SavedDataType} codec — only the sites + cooldown persist; everything reconverges from them on
 * load). The meteor pacing config keys are not yet ported, so they are inlined to the root's shipped
 * defaults; the config seam is a deferred incremental batch. {@link #nearestSite} is consumed by the
 * deferred tracker batch (item + sync payload + client HUD).</p>
 */
public final class MeteorEventManager extends SavedData {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "meteor_events");

    // 26.x NeoForm (pure vanilla) exposes only the 4-arg ctor (Identifier, Supplier, Codec,
    // DataFixTypes); the 3-arg form the standalone NeoForge mod uses is a loader convenience. New mod
    // data has no datafixer schema, so DataFixTypes is null (no fixes to apply).
    public static final SavedDataType<MeteorEventManager> TYPE =
            SavedDataCompat.type(ID, MeteorEventManager::new, codec());

    // --- Inlined from Config (root shipped defaults) until the config seam lands ---
    /** Whether meteors fall naturally near players. */
    private static final boolean NATURAL_SPAWN = true;
    /** Max simultaneous scheduled/falling meteors tracked per dimension. */
    private static final int MAX_ACTIVE_SITES = 4;
    /** Average seconds between natural impacts on an eligible dimension with players online (~2.5h). */
    private static final int AVG_INTERVAL_SECONDS = 9000;
    /** Minimum horizontal distance (blocks) from the anchor player a meteor targets. */
    private static final int MIN_DISTANCE = 200;
    /** Maximum horizontal distance (blocks) from the anchor player a meteor targets. */
    private static final int MAX_DISTANCE = 500;

    /** Ticks a landed site lingers so the tracker can still lead players to a fresh crater (5 min). */
    private static final int LANDED_EXPIRY_TICKS = 6000;
    /** Failsafe: drop a FALLING site if its entity never reports impact (e.g. unloaded). */
    private static final int FALLING_TIMEOUT_TICKS = 600;

    private final List<MeteorSite> sites;
    private int cooldown;
    /** The next impact's site is already picked (a watch satellite saw it early), so the cooldown's end adds none. */
    private boolean picked;

    public MeteorEventManager() {
        this(new ArrayList<>(), 0, false);
    }

    private MeteorEventManager(List<MeteorSite> sites, int cooldown, boolean picked) {
        this.sites = new ArrayList<>(sites);
        this.cooldown = cooldown;
        this.picked = picked;
    }

    private static Codec<MeteorEventManager> codec() {
        return RecordCodecBuilder.create(inst -> inst.group(
                MeteorSite.CODEC.listOf().fieldOf("sites").forGetter(m -> m.sites),
                Codec.INT.fieldOf("cooldown").forGetter(m -> m.cooldown),
                Codec.BOOL.optionalFieldOf("picked", false).forGetter(m -> m.picked)
        ).apply(inst, MeteorEventManager::new));
    }

    public static MeteorEventManager get(ServerLevel level) {
        return SavedDataRecovery.get(level, TYPE, MeteorEventManager::new, "nerospace:meteor_events");
    }

    // --- Tick driver --------------------------------------------------------

    /** One server tick on an eligible dimension (called from {@link MeteorEvents}). */
    public void tick(ServerLevel level) {
        boolean dirty = scheduleIfDue(level);
        dirty |= advanceSites(level);
        if (dirty) {
            setDirty();
        }
    }

    private boolean scheduleIfDue(ServerLevel level) {
        if (!NATURAL_SPAWN || level.players().isEmpty()) {
            return false;
        }
        if (this.cooldown > 0) {
            this.cooldown--;
            if (WatchRules.pickEarly(this.picked, this.cooldown, WatchRules.extraLead(
                    NerospaceConfig.watchWarningSeconds())) && SatelliteTicker.meteorLead(level) > 0) {
                // A watch satellite covers this world: pick the same meteor's site now. It still falls when it would have.
                this.picked = true;
                addSite(level, WatchRules.siteTimer(this.cooldown));
                return true;
            }
            return this.cooldown % 200 == 0; // persist roughly once every 10s of countdown
        }
        // Cooldown elapsed: schedule one meteor near a random online player (rarity is global per level).
        this.cooldown = nextInterval(level);
        if (this.picked) {
            this.picked = false;
            return true;
        }
        addSite(level, WatchRules.ORDINARY_WARNING_TICKS);
        return true;
    }

    /** Schedules one meteor near a random online player, unless the world already has its share. */
    private void addSite(ServerLevel level, int timer) {
        if (countByState(MeteorSite.SCHEDULED, MeteorSite.FALLING) >= MAX_ACTIVE_SITES) {
            return;
        }
        ServerPlayer anchor = level.players().get(level.getRandom().nextInt(level.players().size()));
        BlockPos target = pickTarget(level, anchor);
        if (target != null) {
            this.sites.add(new MeteorSite(target.asLong(), MeteorSite.SCHEDULED, timer));
            SatelliteTicker.meteorForeseen(level, target, timer);
        }
    }

    /** The next meteor to fall here: where, and in how many ticks. {@code null} when none is on its way. */
    @Nullable
    public Forecast nextImpact() {
        Forecast next = null;
        for (MeteorSite site : this.sites) {
            if (site.state == MeteorSite.SCHEDULED && (next == null || site.timer < next.ticks())) {
                next = new Forecast(site.blockPos(), site.timer);
            }
        }
        return next;
    }

    /** A meteor on its way. */
    public record Forecast(BlockPos pos, int ticks) {
    }

    private boolean advanceSites(ServerLevel level) {
        boolean dirty = false;
        boolean playersPresent = !level.players().isEmpty();
        Iterator<MeteorSite> it = this.sites.iterator();
        while (it.hasNext()) {
            MeteorSite site = it.next();
            switch (site.state) {
                case MeteorSite.SCHEDULED -> {
                    if (WatchRules.timerRuns(playersPresent, site.timer) && --site.timer <= 0) {
                        FallingMeteorEntity.spawn(level, site.blockPos(), level.getRandom().nextLong());
                        site.state = MeteorSite.FALLING;
                        site.timer = FALLING_TIMEOUT_TICKS;
                        dirty = true;
                    }
                }
                case MeteorSite.FALLING -> {
                    if (--site.timer <= 0) {
                        it.remove(); // failsafe: entity never impacted
                        dirty = true;
                    }
                }
                case MeteorSite.LANDED -> {
                    if (--site.timer <= 0) {
                        it.remove();
                        dirty = true;
                    }
                }
                default -> it.remove();
            }
        }
        return dirty;
    }

    /** Called by {@link FallingMeteorEntity} on impact: flip the matching site to LANDED (or add one). */
    public void onImpact(BlockPos pos) {
        for (MeteorSite site : this.sites) {
            if (site.state != MeteorSite.LANDED && site.blockPos().closerThan(pos, 8.0D)) {
                site.state = MeteorSite.LANDED;
                site.timer = LANDED_EXPIRY_TICKS;
                site.pos = pos.asLong();
                setDirty();
                return;
            }
        }
        // Creative-spawned (or unscheduled) meteor: add a transient landed site for the tracker.
        this.sites.add(new MeteorSite(pos.asLong(), MeteorSite.LANDED, LANDED_EXPIRY_TICKS));
        setDirty();
    }

    /** Nearest tracked site to {@code from} (any state), or {@code null} if none. For the tracker. */
    @Nullable
    public MeteorSite nearestSite(BlockPos from) {
        MeteorSite best = null;
        double bestSq = Double.MAX_VALUE;
        for (MeteorSite site : this.sites) {
            if (site.state == MeteorSite.SCHEDULED && !WatchRules.publicWarning(site.timer)) {
                continue; // only a watch satellite's owner knows about this one yet
            }
            double sq = site.blockPos().distSqr(from);
            if (sq < bestSq) {
                bestSq = sq;
                best = site;
            }
        }
        return best;
    }

    // --- Helpers ------------------------------------------------------------

    private int countByState(int... states) {
        int n = 0;
        for (MeteorSite site : this.sites) {
            for (int s : states) {
                if (site.state == s) {
                    n++;
                    break;
                }
            }
        }
        return n;
    }

    private static int nextInterval(ServerLevel level) {
        int avg = Math.max(1, AVG_INTERVAL_SECONDS) * 20;
        // Spread 0.66x .. 1.33x of the average so impacts feel irregular.
        return (int) (avg * 0.66D) + level.getRandom().nextInt(Math.max(1, (int) (avg * 0.67D)));
    }

    @Nullable
    private static BlockPos pickTarget(ServerLevel level, ServerPlayer anchor) {
        int min = Math.max(0, MIN_DISTANCE);
        int max = Math.max(min + 1, MAX_DISTANCE);
        double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
        double d = min + level.getRandom().nextDouble() * (max - min);
        int x = (int) Math.floor(anchor.getX() + Math.cos(angle) * d);
        int z = (int) Math.floor(anchor.getZ() + Math.sin(angle) * d);
        // getHeight loads/generates the target chunk — acceptable for a rare event.
        int surfaceAir = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        int groundY = surfaceAir - 1;
        if (groundY <= level.getMinY() + 1) {
            return null; // void / no terrain
        }
        return new BlockPos(x, groundY, z);
    }
}
