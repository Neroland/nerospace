package za.co.neroland.nerospace.suit;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerospace.block.PlacedFlagBlock;
import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.registry.ModTags;
import za.co.neroland.nerospace.world.gravity.GravityManager;

/**
 * Per-module effects on the wearer. Every module needs the full suit worn, its own piece unbreached and its bit
 * set in that piece's {@link SuitLoadout#toggles()}. Energy comes from the chest's live record
 * ({@link SuitFlight.Live}); a module that cannot pay switches off, nothing harmful happens. Breathing and hazard
 * shielding are not modules and never cost energy.
 */
public final class SuitModules {

    /** In-memory module state. Weakly keyed by the player object; holds no identifier. */
    private static final class State {
        boolean visor;
        boolean glide;
        boolean mag;
        int jumps = -1;
        long scanReadyAt;
    }

    private static final Map<ServerPlayer, State> STATE = new WeakHashMap<>();

    //? if >=1.21 {
    private static final Identifier STRIDE_ID = Identifier.fromNamespaceAndPath("nerospace", "suit_stride_servos");
    //?} else {
    /*private static final java.util.UUID STRIDE_ID = java.util.UUID.fromString("5b0f3c1e-2a47-4d1f-9c55-7e2d61a8b4f0");
    *///?}

    /** Set while the Fabric damage hook re-applies a reduced hit, so it is not absorbed twice. */
    private static boolean reapplying;

    private SuitModules() {
    }

    // --- Entry points called through SuitControl ------------------------------------------------------------

    /**
     * Switch the module at {@code index} of the worn piece {@code piece} (a {@link SuitPiece} ordinal) on or off.
     * Out-of-range values, a slot that does not hold that suit piece, and inert or unknown modules are ignored.
     */
    public static void toggle(ServerPlayer player, int piece, int index, boolean on) {
        if (player == null || !SuitModuleMath.validPiece(piece)) {
            return;
        }
        SuitPiece part = SuitPiece.values()[piece];
        ItemStack stack = player.getItemBySlot(slot(part));
        if (!(stack.getItem() instanceof SuitPieceItem item) || item.piece() != part) {
            return;
        }
        SuitLoadout loadout = SuitStacks.loadout(stack);
        if (!SuitModuleMath.validIndex(index, loadout.modules().size())) {
            return;
        }
        SuitSlotRules.Rule rule = SuitSlotRules.rule(loadout.modules().get(index), part);
        if (rule == null || rule.inert() || rule.kind() != SuitSlotKind.MODULE) {
            return;
        }
        if (loadout.toggleOn(index) == on) {
            return;
        }
        SuitStacks.setLoadout(stack, loadout.withToggle(index, on));
    }

    /**
     * Fire the helmet's Survey Scanner if it is fitted, switched on, charged and off cooldown (Suit Panel button or
     * the Survey Scanner key). When it cannot fire, the action bar says why ({@link SuitScannerRules#refusal}).
     */
    public static void pulse(ServerPlayer player) {
        if (player == null || player.isSpectator()) {
            return;
        }
        ItemStack helmetStack = player.getItemBySlot(EquipmentSlot.HEAD);
        SuitLoadout helmet = helmetStack.getItem() instanceof SuitPieceItem item && item.piece() == SuitPiece.HELMET
                ? SuitStacks.loadout(helmetStack) : null;
        boolean fitted = helmet != null && helmet.hasModule(SuitIds.SURVEY_SCANNER);
        State state = STATE.get(player);
        long now = player.level().getGameTime();
        long ticksLeft = state == null ? 0 : state.scanReadyAt - now;
        SuitFlight.Live live = SuitFlight.live(player);
        int cost = SuitEnergyMath.cost(SuitEnergyMath.SCANNER_PER_PULSE, NerospaceConfig.suitEnergyUseMultiplier());
        boolean canPay = live != null && live.seeded && SuitModuleMath.canDraw(live.energy, cost, floor(player));
        SuitScannerRules.Refusal refusal = SuitScannerRules.refusal(fitted, fitted && SuitView.fullSuit(player),
                fitted && SuitView.slot(helmetStack).breached(),
                SuitModuleMath.activeCount(helmet, SuitIds.SURVEY_SCANNER) > 0, ticksLeft, canPay);
        if (refusal != SuitScannerRules.Refusal.NONE) {
            player.sendOverlayMessage(refusal == SuitScannerRules.Refusal.COOLING_DOWN
                    ? Component.translatable(refusal.messageKey(), SuitScannerRules.secondsLeft(ticksLeft))
                    : Component.translatable(refusal.messageKey()));
            return;
        }
        if (state == null) {
            state = STATE.computeIfAbsent(player, key -> new State());
        }
        live.energy -= cost;
        state.scanReadyAt = now + SuitScannerRules.cooldown(NerospaceConfig.suitScannerCooldownTicks());
        int radius = SuitScannerRules.radius(NerospaceConfig.suitScannerRadius());
        ServerLevel level = player.level();
        Scan scan = scan(level, player.blockPosition(), radius);
        if (scan.count == 0) {
            player.sendOverlayMessage(Component.translatable("message.nerospace.suit.scan_none", radius));
            return;
        }
        sendMarks(player, level, scan.marks.nearestFirst());
        BlockPos at = player.blockPosition();
        int dx = scan.nearestPos.getX() - at.getX();
        int dy = scan.nearestPos.getY() - at.getY();
        int dz = scan.nearestPos.getZ() - at.getZ();
        int distance = (int) Math.round(Math.sqrt((double) dx * dx + (double) dy * dy + (double) dz * dz));
        Component bearing = Component.translatable("message.nerospace.suit.bearing."
                + SuitModuleMath.bearing(dx, dz));
        Component vertical = Component.translatable(dy > 1 ? "message.nerospace.suit.scan_above"
                : dy < -1 ? "message.nerospace.suit.scan_below" : "message.nerospace.suit.scan_level");
        player.sendOverlayMessage(Component.translatable("message.nerospace.suit.scan", scan.count, radius,
                scan.nearest.getBlock().getName(), distance, bearing, vertical));
    }

    /**
     * The Spore Filter is the one module that works without the rest of the suit: an unbreached Pathfinder helmet
     * carrying it, switched on, keeps the spore bloom out. (A lone helmet already stops bursts and moss; the bloom
     * otherwise needs a full suit.) It costs no energy.
     */
    public static boolean sporeFiltered(Player player) {
        ItemStack stack = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!(stack.getItem() instanceof SuitPieceItem item) || item.piece() != SuitPiece.HELMET
                || SuitView.slot(stack).breached()) {
            return false;
        }
        return SuitModuleMath.activeCount(SuitStacks.loadout(stack), SuitIds.SPORE_FILTER) > 0;
    }

    // --- Per tick ---------------------------------------------------------------------------------------------

    /** Applies the helmet, leg and boot module effects. Called from {@link SuitTicker#tick}. */
    public static void tick(ServerPlayer player) {
        SuitFlight.Live live = SuitFlight.live(player);
        State state = STATE.get(player);
        boolean full = live != null && live.seeded && SuitView.fullSuit(player) && !player.isSpectator();
        if (!full && state == null) {
            removeStride(player);
            return;
        }
        if (state == null) {
            state = STATE.computeIfAbsent(player, key -> new State());
        }
        SuitLoadout helmet = full ? active(player, SuitPiece.HELMET) : null;
        SuitLoadout legs = full ? active(player, SuitPiece.LEGS) : null;
        SuitLoadout boots = full ? active(player, SuitPiece.BOOTS) : null;
        double use = NerospaceConfig.suitEnergyUseMultiplier();
        int floor = full ? floor(player) : 0;

        // Night Visor: steady night vision, 1 FE a tick.
        boolean visor = full && SuitModuleMath.activeCount(helmet, SuitIds.NIGHT_VISOR) > 0
                && draw(live, SuitEnergyMath.cost(SuitEnergyMath.NIGHT_VISOR_PER_TICK, use), floor);
        applyVisor(player, state, visor);

        // Stride Servos: +20 % speed while charged, 4 FE a tick while sprinting.
        boolean stride = full && SuitModuleMath.activeCount(legs, SuitIds.STRIDE_SERVOS) > 0
                && (player.isSprinting()
                        ? draw(live, SuitEnergyMath.cost(SuitEnergyMath.STRIDE_PER_TICK, use), floor)
                        : live.energy > floor);
        applyStride(player, stride);

        // Leap Servos: a vanilla jump the server just saw (the jump statistic moved) gets a gravity-scaled push.
        int jumps = player.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP));
        boolean jumped = state.jumps >= 0 && jumps > state.jumps;
        state.jumps = jumps;
        if (jumped && full && live.mode == SuitFlightMath.Mode.GROUNDED
                && SuitModuleMath.activeCount(legs, SuitIds.LEAP_SERVOS) > 0) {
            ServerLevel level = player.level();
            double boost = SuitModuleMath.leapBoost(GravityManager.factorAt(level, player.blockPosition()));
            if (boost > 0.0D && draw(live, SuitEnergyMath.cost(SuitEnergyMath.LEAP_PER_JUMP, use), floor)) {
                Vec3 motion = player.getDeltaMovement();
                player.setDeltaMovement(motion.x, Math.max(motion.y, SuitModuleMath.BASE_JUMP) + boost, motion.z);
                player.connection.send(new ClientboundSetEntityMotionPacket(player));
            }
        }

        // Glide Fins: slow fall once a real fall starts; hold sneak to drop. No energy cost.
        boolean glide = full && SuitModuleMath.activeCount(boots, SuitIds.GLIDE_FINS) > 0
                && live.mode == SuitFlightMath.Mode.GROUNDED && !player.onGround() && !player.isInWater()
                && !player.isShiftKeyDown() && !player.getAbilities().flying
                && player.fallDistance > SuitModuleMath.GLIDE_MIN_FALL;
        applyGlide(player, state, glide);

        // Mag Boots: full weight in low gravity while there is something solid underfoot, 2 FE a tick.
        boolean mag = full && SuitModuleMath.activeCount(boots, SuitIds.MAG_BOOTS) > 0
                && live.mode == SuitFlightMath.Mode.GROUNDED && !player.getAbilities().flying && magGrip(player)
                && draw(live, SuitEnergyMath.cost(SuitEnergyMath.MAG_BOOTS_PER_TICK, use), floor);
        if (mag != state.mag) {
            state.mag = mag;
            GravityManager.refresh(player);
        }

        if (!full && !state.visor && !state.glide && !state.mag && state.scanReadyAt <= player.level().getGameTime()) {
            STATE.remove(player);
        }
    }

    /** Whether {@code living} is a player whose Mag Boots grip right now (they stand in normal gravity). */
    public static boolean magBooted(LivingEntity living) {
        if (!(living instanceof ServerPlayer player)) {
            return false;
        }
        State state = STATE.get(player);
        return state != null && state.mag;
    }

    /** Low gravity here and a solid surface within {@link SuitModuleMath#MAG_REACH} blocks below the feet. */
    private static boolean magGrip(ServerPlayer player) {
        ServerLevel level = player.level();
        BlockPos feet = player.blockPosition();
        if (!SuitModuleMath.lowGravity(GravityManager.factorAt(level, feet))) {
            return false;
        }
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int down = 0; down <= SuitModuleMath.MAG_REACH; down++) {
            cursor.set(feet.getX(), feet.getY() - down, feet.getZ());
            if (!level.hasChunkAt(cursor)) {
                return false;
            }
            if (!level.getBlockState(cursor).getCollisionShape(level, cursor).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** Logout: drop the in-memory state. Transient effects and modifiers are not saved by the game. */
    public static void forget(ServerPlayer player) {
        STATE.remove(player);
    }

    // --- Damage -----------------------------------------------------------------------------------------------

    /**
     * Kinetic Shield (chest) and Shock Absorbers (boots). Called by each loader's incoming-damage hook with the
     * damage before armour. Returns the damage left; draws the FE it absorbed from the live battery.
     */
    public static float adjustDamage(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayer player) || amount <= 0.0F || source == null || reapplying) {
            return amount;
        }
        // Inside the hurt cooldown vanilla only applies the excess over the last hit; leave it alone.
        if (player.hurtTime > 0 || player.isSpectator() || player.getAbilities().invulnerable) {
            return amount;
        }
        SuitFlight.Live live = SuitFlight.live(player);
        if (live == null || !live.seeded || !SuitView.fullSuit(player)) {
            return amount;
        }
        double use = NerospaceConfig.suitEnergyUseMultiplier();
        int floor = floor(player);
        int available = Math.max(0, live.energy - floor);
        boolean fall = source.is(DamageTypes.FALL);
        SuitModuleMath.Absorb absorb = SuitModuleMath.Absorb.NONE;
        if (fall) {
            int modules = SuitModuleMath.activeCount(active(player, SuitPiece.BOOTS), SuitIds.SHOCK_ABSORBERS);
            if (modules > 0) {
                absorb = SuitModuleMath.absorb(amount, amount * SuitModuleMath.shockFraction(modules), available,
                        SuitModuleMath.shockCostPerPoint(use));
            }
        } else if (SuitModuleMath.shieldApplies(source.getDirectEntity() != null,
                source.is(DamageTypeTags.IS_PROJECTILE), source.is(DamageTypeTags.IS_EXPLOSION), false,
                source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
                && !SuitView.slot(player.getItemBySlot(EquipmentSlot.CHEST)).breached()
                && SuitModuleMath.activeCount(active(player, SuitPiece.CHEST), SuitIds.KINETIC_SHIELD) > 0) {
            absorb = SuitModuleMath.absorb(amount, NerospaceConfig.suitKineticShieldCap(), available,
                    SuitModuleMath.shieldCostPerPoint(use));
        }
        if (absorb.absorbed() <= 0.0F) {
            return amount;
        }
        live.energy = Math.max(0, live.energy - absorb.cost());
        return Math.max(0.0F, amount - absorb.absorbed());
    }

    /**
     * Fabric's damage hook can only allow or veto a hit. A partly absorbed hit is vetoed and re-applied at the
     * reduced amount, once (the re-applied hit passes straight through this hook).
     *
     * @return whether the original hit may proceed
     */
    public static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
        if (reapplying || !(entity instanceof ServerPlayer player)) {
            return true;
        }
        float next = adjustDamage(entity, source, amount);
        if (next >= amount) {
            return true;
        }
        if (next > 0.0F) {
            ServerLevel level = player.level();
            reapplying = true;
            try {
                player.hurtServer(level, source, next);
            } finally {
                reapplying = false;
            }
        }
        return false;
    }

    // --- Helpers ----------------------------------------------------------------------------------------------

    /** The worn piece's loadout when the full suit is worn and that piece is a matching, unbreached suit piece. */
    static SuitLoadout active(ServerPlayer player, SuitPiece piece) {
        ItemStack stack = player.getItemBySlot(slot(piece));
        if (!(stack.getItem() instanceof SuitPieceItem item) || item.piece() != piece) {
            return null;
        }
        if (SuitView.slot(stack).breached() || !SuitView.fullSuit(player)) {
            return null;
        }
        return SuitStacks.loadout(stack);
    }

    static EquipmentSlot slot(SuitPiece piece) {
        return switch (piece) {
            case HELMET -> EquipmentSlot.HEAD;
            case CHEST -> EquipmentSlot.CHEST;
            case LEGS -> EquipmentSlot.LEGS;
            case BOOTS -> EquipmentSlot.FEET;
        };
    }

    /** Energy modules leave in the battery: the flight reserve when a flight module is fitted, otherwise none. */
    private static int floor(ServerPlayer player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        SuitLoadout loadout = SuitStacks.loadout(chest);
        boolean flight = loadout.hasModule(SuitIds.FLIGHT_HARNESS) || loadout.hasModule(SuitIds.JUMP_JET);
        return SuitModuleMath.floor(flight, SuitFlight.capacity(chest), NerospaceConfig.suitFlightReservePercent());
    }

    private static boolean draw(SuitFlight.Live live, int cost, int floor) {
        if (live == null || !SuitModuleMath.canDraw(live.energy, cost, floor)) {
            return false;
        }
        live.energy = Math.max(0, live.energy - Math.max(0, cost));
        return true;
    }

    private static void applyVisor(ServerPlayer player, State state, boolean on) {
        MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
        if (on) {
            if (SuitModuleMath.needsRefresh(current != null, current == null ? 0 : current.getDuration(),
                    SuitModuleMath.VISOR_REFRESH_BELOW)) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, SuitModuleMath.VISOR_DURATION, 0,
                        true, false, true));
            }
            state.visor = true;
        } else if (state.visor) {
            if (ours(current, SuitModuleMath.VISOR_DURATION)) {
                player.removeEffect(MobEffects.NIGHT_VISION);
            }
            state.visor = false;
        }
    }

    private static void applyGlide(ServerPlayer player, State state, boolean on) {
        MobEffectInstance current = player.getEffect(MobEffects.SLOW_FALLING);
        if (on) {
            if (SuitModuleMath.needsRefresh(current != null, current == null ? 0 : current.getDuration(),
                    SuitModuleMath.GLIDE_REFRESH_BELOW)) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SuitModuleMath.GLIDE_DURATION, 0,
                        true, false, true));
            }
            state.glide = true;
        } else if (state.glide) {
            if (ours(current, SuitModuleMath.GLIDE_DURATION)) {
                player.removeEffect(MobEffects.SLOW_FALLING);
            }
            state.glide = false;
        }
    }

    /** An effect instance this class applied: ambient, hidden particles, level I, no longer than ours. */
    private static boolean ours(MobEffectInstance effect, int maxDuration) {
        return effect != null && effect.isAmbient() && !effect.isVisible() && effect.getAmplifier() == 0
                && effect.getDuration() <= maxDuration;
    }

    private static void applyStride(ServerPlayer player, boolean on) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        boolean has = speed.getModifier(STRIDE_ID) != null;
        if (on == has) {
            return;
        }
        if (!on) {
            speed.removeModifier(STRIDE_ID);
            return;
        }
        //? if >=1.21 {
        speed.addTransientModifier(new AttributeModifier(STRIDE_ID, SuitModuleMath.STRIDE_BONUS,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        //?} else if >=1.20.5 {
        /*speed.addTransientModifier(new AttributeModifier(STRIDE_ID, "nerospace:suit_stride_servos",
                SuitModuleMath.STRIDE_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        *///?} else {
        /*speed.addTransientModifier(new AttributeModifier(STRIDE_ID, "nerospace:suit_stride_servos",
                SuitModuleMath.STRIDE_BONUS, AttributeModifier.Operation.MULTIPLY_BASE));
        *///?}
    }

    private static void removeStride(ServerPlayer player) {
        applyStride(player, false);
    }

    // --- Survey Scanner ---------------------------------------------------------------------------------------

    private static final class Scan {
        final SuitScanMarks marks = new SuitScanMarks(SuitScanMarks.MAX_MARKS);
        int count;
        BlockState nearest;
        BlockPos nearestPos;
        long nearestDistance = Long.MAX_VALUE;
    }

    /**
     * Ore-tagged blocks within {@code radius}, read only from loaded chunks and only from block states: no block
     * entity, container, entity or player is read. {@link SuitScannerRules#visible} drops anything with a block
     * entity and anything carrying Nerospace's player-placed flag. Vanilla keeps no placement record for other
     * blocks, so an unflagged ore state is taken as generated.
     */
    private static Scan scan(ServerLevel level, BlockPos centre, int radius) {
        Scan scan = new Scan();
        long r2 = (long) radius * radius;
        int minSection = level.getMinSectionY();
        for (int cx = (centre.getX() - radius) >> 4; cx <= (centre.getX() + radius) >> 4; cx++) {
            for (int cz = (centre.getZ() - radius) >> 4; cz <= (centre.getZ() + radius) >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    LevelChunkSection section = sections[i];
                    int baseY = (minSection + i) << 4;
                    if (section == null || section.hasOnlyAir() || baseY + 15 < centre.getY() - radius
                            || baseY > centre.getY() + radius || !section.maybeHas(SuitModules::oreState)) {
                        continue;
                    }
                    scanSection(scan, section, cx << 4, baseY, cz << 4, centre, r2);
                }
            }
        }
        return scan;
    }

    private static void scanSection(Scan scan, LevelChunkSection section, int baseX, int baseY, int baseZ,
            BlockPos centre, long r2) {
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    BlockState state = section.getBlockState(x, y, z);
                    if (!oreState(state)) {
                        continue;
                    }
                    boolean placed = PlacedFlagBlock.playerPlaced(state);
                    if (!SuitScannerRules.visible(true, !placed, state.hasBlockEntity(), placed)) {
                        continue;
                    }
                    long dx = baseX + x - centre.getX();
                    long dy = baseY + y - centre.getY();
                    long dz = baseZ + z - centre.getZ();
                    long d2 = dx * dx + dy * dy + dz * dz;
                    if (d2 > r2) {
                        continue;
                    }
                    scan.count++;
                    scan.marks.offer(BlockPos.asLong(baseX + x, baseY + y, baseZ + z), d2);
                    if (d2 < scan.nearestDistance) {
                        scan.nearestDistance = d2;
                        scan.nearest = state;
                        scan.nearestPos = new BlockPos(baseX + x, baseY + y, baseZ + z);
                    }
                }
            }
        }
    }

    /**
     * Sends the marked ores to the wearer only, in one payload: positions (nearest first, at most
     * {@link SuitScanMarks#MAX_MARKS}) and a colour per ore. The client outlines them for the marking window;
     * the server keeps nothing and logs nothing.
     */
    private static void sendMarks(ServerPlayer player, ServerLevel level, java.util.List<Long> marks) {
        java.util.List<Integer> colours = new java.util.ArrayList<>(marks.size());
        for (long packed : marks) {
            BlockPos pos = BlockPos.of(packed);
            BlockState state = level.getBlockState(pos);
            colours.add(SuitScanColours.of(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(
                    state.getBlock()).getPath(), state.getMapColor(level, pos).col));
        }
        za.co.neroland.nerospace.network.ModNetwork.sendToPlayer(player,
                za.co.neroland.nerospace.network.SuitScanPayload.of(marks, colours));
    }

    private static boolean oreState(BlockState state) {
        return state.is(ModTags.Blocks.ORES);
    }
}
