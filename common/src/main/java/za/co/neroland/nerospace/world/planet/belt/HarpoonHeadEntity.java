package za.co.neroland.nerospace.world.planet.belt;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.tether.TetherRules;
import za.co.neroland.nerospace.progression.StarGuideGrants;
import za.co.neroland.nerospace.registry.ModEntities;
import za.co.neroland.nerospace.registry.ModSounds;
import za.co.neroland.nerospace.suit.SuitModuleMath;
import za.co.neroland.nerospace.world.gravity.GravityManager;

/**
 * The head of a fired {@link RockHarpoonItem} and the line to whoever fired it. It flies straight; in a drifter it
 * holds and reels the rock in, in solid rock it stays put and pulls the player across, where gravity is weak enough.
 * The server decides all of it. It names its owner by entity id only and is never saved.
 */
public class HarpoonHeadEntity extends Entity {

    /** Blocks of line on the reel. */
    public static final double RANGE = 32.0D;
    private static final double FLIGHT_SPEED = 1.6D;
    /** How close a reeled drifter is brought, and how close the player is pulled to a rock. */
    private static final double KEEP = 3.0D;
    private static final double LAND = 2.0D;
    /** A pull that gets nowhere for this long lets go. */
    private static final int STUCK_TICKS = 100;

    private static final TetherRules.Spec ROCK_LINE = new TetherRules.Spec(KEEP, 40.0D, 0.04D, 0.45D);
    private static final TetherRules.Spec PLAYER_LINE = new TetherRules.Spec(LAND, 40.0D, 0.08D, 0.8D);

    private static final EntityDataAccessor<Integer> OWNER =
            SynchedEntityData.defineId(HarpoonHeadEntity.class, EntityDataSerializers.INT);

    private Vec3 flight = Vec3.ZERO;
    private boolean anchored;
    @Nullable
    private DrifterEntity caught;
    private int pulling;

    //? if <26.3 {
    /*private final InterpolationHandler interpolation = new InterpolationHandler(this);
    *///?}

    @SuppressWarnings("this-escape")
    public HarpoonHeadEntity(EntityType<? extends HarpoonHeadEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.noPhysics = true;
    }

    public static void fire(ServerLevel level, ServerPlayer owner) {
        HarpoonHeadEntity head = new HarpoonHeadEntity(ModEntities.HARPOON_HEAD.get(), level);
        head.entityData.set(OWNER, owner.getId());
        Vec3 look = owner.getLookAngle();
        head.flight = look.scale(FLIGHT_SPEED);
        head.face(look);
        Vec3 from = owner.getEyePosition().add(look.scale(0.6D));
        head.setPos(from.x, from.y - head.getBbHeight() / 2.0D, from.z);
        level.addFreshEntity(head);
        level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.CROSSBOW_SHOOT,
                SoundSource.PLAYERS, 1.0F, 0.7F);
    }

    /** The head {@code owner} has out in this level, or {@code null}. */
    @Nullable
    public static HarpoonHeadEntity of(ServerLevel level, ServerPlayer owner) {
        List<HarpoonHeadEntity> heads = level.getEntitiesOfClass(HarpoonHeadEntity.class,
                owner.getBoundingBox().inflate(RANGE * 2.0D), head -> head.ownerId() == owner.getId());
        return heads.isEmpty() ? null : heads.get(0);
    }

    @Override
    //? if >=1.20.5 {
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
    }
    //?} else {
    /*protected void defineSynchedData() {
        this.entityData.define(OWNER, -1);
    }
    *///?}

    //? if >=26.3 {
    @Override
    protected InterpolationHandler createInterpolationHandler() {
        return net.minecraft.world.entity.LinearInterpolationHandler.create(this);
    }
    //?} else {
    /*@Override
    public InterpolationHandler getInterpolation() {
        return this.interpolation;
    }
    *///?}
    //? if <1.21.5 {
    /*@Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        this.interpolation.interpolateTo(x, y, z, yRot, xRot, steps);
    }
    *///?}

    public int ownerId() {
        return this.entityData.get(OWNER);
    }

    private void face(Vec3 look) {
        setYRot((float) (Mth.atan2(look.x, look.z) * Mth.RAD_TO_DEG));
        setXRot((float) (Mth.atan2(look.y, look.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    private Vec3 centre() {
        return position().add(0.0D, getBbHeight() / 2.0D, 0.0D);
    }

    private void placeCentre(Vec3 centre) {
        setPos(centre.x, centre.y - getBbHeight() / 2.0D, centre.z);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            //? if <26.3 {
            /*if (this.interpolation.hasActiveInterpolation()) {
                this.interpolation.interpolate();
            }
            *///?}
            return;
        }
        if (!(server.getEntity(ownerId()) instanceof ServerPlayer owner) || !owner.isAlive() || owner.isSpectator()
                || !RockHarpoonItem.holds(owner)) {
            discard();
            return;
        }
        if (this.caught != null) {
            reelRock(server, owner, this.caught);
        } else if (this.anchored) {
            pullOwner(server, owner);
        } else {
            fly(server, owner);
        }
    }

    private void fly(ServerLevel server, ServerPlayer owner) {
        Vec3 from = centre();
        Vec3 to = from.add(this.flight);
        if (from.distanceTo(owner.getEyePosition()) > RANGE) {
            discard(); // out of line; it comes back
            return;
        }
        BlockPos next = BlockPos.containing(to);
        if (!server.hasChunk(next.getX() >> 4, next.getZ() >> 4)) {
            discard();
            return;
        }
        BlockHitResult wall = server.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, owner));
        Vec3 end = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation();
        DrifterEntity hit = null;
        double best = Double.MAX_VALUE;
        for (DrifterEntity rock : server.getEntitiesOfClass(DrifterEntity.class,
                getBoundingBox().expandTowards(this.flight).inflate(1.0D), rock -> !rock.still())) {
            Vec3 at = rock.getBoundingBox().inflate(0.3D).clip(from, end).orElse(
                    rock.getBoundingBox().inflate(0.3D).contains(from) ? from : null);
            if (at != null && at.distanceToSqr(from) < best) {
                best = at.distanceToSqr(from);
                hit = rock;
            }
        }
        if (hit != null) {
            this.caught = hit;
            server.playSound(null, getX(), getY(), getZ(), ModSounds.ROCK_HARPOON_LATCH.get(), SoundSource.PLAYERS, 1.0F, 0.8F);
            StarGuideGrants.grant(owner, "worlds/asteroid_belt/harpoon");
            return;
        }
        placeCentre(end);
        if (wall.getType() != HitResult.Type.MISS) {
            if (!SuitModuleMath.lowGravity(GravityManager.factorAt(server, owner.blockPosition()))) {
                discard(); // too heavy to be pulled here
                return;
            }
            this.anchored = true;
            server.playSound(null, getX(), getY(), getZ(), ModSounds.ROCK_HARPOON_LATCH.get(), SoundSource.PLAYERS, 1.0F, 0.8F);
        }
    }

    private void reelRock(ServerLevel server, ServerPlayer owner, DrifterEntity rock) {
        if (rock.isRemoved()) {
            discard();
            return;
        }
        Vec3 at = rock.centre();
        Vec3 hand = owner.getEyePosition();
        placeCentre(at);
        if (TetherRules.snapped(at, hand, ROCK_LINE)) {
            snap(server, owner);
            return;
        }
        // Held at arm's length once it is in, so that it can be mined there.
        rock.reel(TetherRules.arrived(at, hand, KEEP) ? Vec3.ZERO
                : TetherRules.reel(at, rock.drift().scale(0.8D), hand, ROCK_LINE));
    }

    private void pullOwner(ServerLevel server, ServerPlayer owner) {
        Vec3 anchor = centre();
        Vec3 body = owner.getBoundingBox().getCenter();
        BlockPos at = BlockPos.containing(anchor);
        if (TetherRules.snapped(body, anchor, PLAYER_LINE)) {
            snap(server, owner);
            return;
        }
        if (TetherRules.arrived(body, anchor, LAND) || ++this.pulling > STUCK_TICKS || owner.isShiftKeyDown()
                || server.noCollision(new net.minecraft.world.phys.AABB(at).inflate(0.6D))) {
            discard(); // there, stuck, let go, or the rock it sat in is gone
            return;
        }
        owner.setDeltaMovement(TetherRules.reel(body, owner.getDeltaMovement(), anchor, PLAYER_LINE));
        owner.fallDistance = 0;
        owner.connection.send(new ClientboundSetEntityMotionPacket(owner));
    }

    private void snap(ServerLevel server, ServerPlayer owner) {
        owner.sendOverlayMessage(Component.translatable("message.nerospace.harpoon.snapped"));
        server.playSound(null, owner.getX(), owner.getY(), owner.getZ(), ModSounds.ROCK_HARPOON_RELEASE.get(),
                SoundSource.PLAYERS, 1.0F, 1.2F);
        discard();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    //? if >=1.21.2 {
    @Override
    public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
    //?} else {
    /*@Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
    *///?}
        return false;
    }

    //? if >=1.21.6 {
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
    //?} else {
    /*@Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
    }
    *///?}
}
