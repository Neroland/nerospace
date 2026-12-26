package za.co.neroland.nerospace.world.planet.belt;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerospace.registry.ModDimensions;
import za.co.neroland.nerospace.registry.ModTags;
import za.co.neroland.nerospace.rocket.DockingRingBlock;
import za.co.neroland.nerospace.suit.SuitDurability;
import za.co.neroland.nerospace.suit.SuitLoadout;
import za.co.neroland.nerospace.suit.SuitPieceItem;
import za.co.neroland.nerospace.suit.SuitStacks;

/**
 * The belt's arrival rock and the way back to it. The rock is built once, on the first arrival: a natural-looking rock
 * with a Docking Ring on a laid floor and a ridge that keeps the ring in shadow. After that only a missing ring is
 * replaced, so whatever players build here stays. A player who falls out of the belt is set down beside the ring with
 * a damaged suit instead of being lost.
 */
public final class BeltWaystation {

    /** The Docking Ring's centre block. */
    public static final BlockPos CENTRE = new BlockPos(0, 96, 0);
    /** How far below the world a falling player is caught (vanilla's void starts to hurt at 64). */
    static final int CATCH_DEPTH = 8;
    /** Share of each suit piece's durability a fall out of the belt costs, in percent. */
    static final int FALL_WEAR_PERCENT = 25;
    private static final int CHECK_TICKS = 5;

    private BeltWaystation() {
    }

    /** Builds the waystation if it does not stand yet and keeps its ring in place. Loads its nine chunks. */
    public static void ensure(ServerLevel level) {
        int reach = WaystationShape.RADIUS;
        for (int cx = (CENTRE.getX() - reach) >> 4; cx <= (CENTRE.getX() + reach) >> 4; cx++) {
            for (int cz = (CENTRE.getZ() - reach) >> 4; cz <= (CENTRE.getZ() + reach) >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
        if (!level.getBlockState(CENTRE.below()).is(BeltContent.ASTEROID_BRICKS.get())
                && !(level.getBlockState(CENTRE).getBlock() instanceof DockingRingBlock)) {
            build(level);
        }
        DockingRingBlock.placeRing(level, CENTRE, Direction.WEST, "Belt Waystation");
    }

    private static void build(ServerLevel level) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockState air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        int clear = WaystationShape.CLEAR_RADIUS;
        for (int dy = WaystationShape.CLEAR_HEIGHT; dy >= 0; dy--) {
            for (int dx = -clear; dx <= clear; dx++) {
                for (int dz = -clear; dz <= clear; dz++) {
                    cursor.setWithOffset(CENTRE, dx, dy, dz);
                    if (dx * dx + dz * dz <= clear * clear && natural(level.getBlockState(cursor))) {
                        level.setBlock(cursor, air, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        for (int dy = -WaystationShape.DEPTH - 1; dy <= WaystationShape.RIDGE_HEIGHT; dy++) {
            for (int dx = -WaystationShape.RADIUS; dx <= WaystationShape.RADIUS; dx++) {
                for (int dz = -WaystationShape.RADIUS; dz <= WaystationShape.RADIUS; dz++) {
                    BlockState state = switch (WaystationShape.at(dx, dy, dz)) {
                        case NONE -> null;
                        case ROCK -> BeltContent.ASTEROID_ROCK.get().defaultBlockState();
                        case DUST -> BeltContent.ASTEROID_REGOLITH.get().defaultBlockState();
                        case FLOOR -> BeltContent.ASTEROID_BRICKS.get().defaultBlockState();
                    };
                    cursor.setWithOffset(CENTRE, dx, dy, dz);
                    BlockState current = level.getBlockState(cursor);
                    if (state != null && (current.isAir() || natural(current))) {
                        level.setBlock(cursor, state, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    /** Ground the belt itself generated (never something a player placed on it, apart from the same rock). */
    private static boolean natural(BlockState state) {
        return state.is(ModTags.Blocks.BELT_ROCK);
    }

    /** Where a traveller stands: on the laid floor, beside the ring, in the ridge's shadow. */
    public static BlockPos standing() {
        return CENTRE.offset(-1, 1, 2);
    }

    /** Sets a player down at the waystation. */
    public static void bring(ServerLevel belt, ServerPlayer player) {
        ensure(belt);
        BlockPos at = clearSpot(belt);
        player.setDeltaMovement(0.0D, 0.0D, 0.0D);
        player.fallDistance = 0;
        player.teleportTo(belt, at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, Set.of(), player.getYRot(),
                player.getXRot(), true);
    }

    /** The standing spot, moved up while something is built on it. */
    private static BlockPos clearSpot(ServerLevel belt) {
        BlockPos.MutableBlockPos spot = standing().mutable();
        for (int i = 0; i < 16; i++) {
            if (belt.getBlockState(spot).getCollisionShape(belt, spot).isEmpty()
                    && belt.getBlockState(spot.above()).getCollisionShape(belt, spot.above()).isEmpty()) {
                break;
            }
            spot.move(Direction.UP);
        }
        return spot.immutable();
    }

    /** Catches players who fell out of the belt. Called every server tick. */
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % CHECK_TICKS != 0) {
            return;
        }
        ServerLevel belt = server.getLevel(ModDimensions.ASTEROID_BELT_LEVEL);
        if (belt == null || belt.players().isEmpty()) {
            return;
        }
        int floor = belt.getMinY() - CATCH_DEPTH;
        for (ServerPlayer player : java.util.List.copyOf(belt.players())) {
            if (player.getY() >= floor || player.isSpectator() || !player.isAlive()) {
                continue;
            }
            player.stopRiding();
            bring(belt, player);
            boolean worn = !player.getAbilities().instabuild && wearSuit(player);
            player.sendOverlayMessage(Component.translatable(worn ? "message.nerospace.belt.rescued_suit"
                    : "message.nerospace.belt.rescued"));
        }
    }

    /** The hard stop costs every worn suit piece a share of its durability; a worn-out piece breaches. */
    private static boolean wearSuit(ServerPlayer player) {
        boolean any = false;
        for (EquipmentSlot slot : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET }) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof SuitPieceItem item)) {
                continue;
            }
            SuitLoadout loadout = SuitStacks.loadout(stack);
            int max = SuitDurability.max(item.piece(), loadout.frameEnum());
            stack.setDamageValue(SuitDurability.clamp(stack.getDamageValue() + max * FALL_WEAR_PERCENT / 100, max));
            any = true;
        }
        return any;
    }
}
