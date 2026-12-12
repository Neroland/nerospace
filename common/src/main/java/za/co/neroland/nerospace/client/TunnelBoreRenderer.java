package za.co.neroland.nerospace.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.joml.Quaternionf;

import za.co.neroland.nerospace.machine.bore.BoreGeometry;
import za.co.neroland.nerospace.machine.bore.TunnelBoreBlock;
import za.co.neroland.nerospace.machine.bore.TunnelBoreBlockEntity;

/**
 * Draws the Tunnel Bore's working machinery the way the quarry draws its own: a gantry that rides the frame ring and a
 * spinning drill head that travels to the block being dug, with the quarry's geometry and textures
 * ({@link MiningHeadGeometry}) through {@link RenderTypes#entityCutout(Identifier)}. The housing is the block model.
 *
 * <p>The quarry's machinery works downwards from a horizontal frame; the bore's works forwards from the upright ring
 * round its tunnel mouth. So the renderer draws in a "bore space" that is the quarry's space turned on its side:
 * origin at the bore's centre, x to the right (as seen from behind the bore), y back towards the bore (the quarry's
 * up), z down. The ring's face towards the bore is the frame plane, the bridge spans the ring top to bottom and slides
 * sideways, the carriage follows the head and the shaft runs from the carriage along the tunnel to the head, whose
 * spike points down the tunnel at the near face of the block being dug.</p>
 *
 * <p>The head target is the synced slice and cell ({@link TunnelBoreBlockEntity#renderDepth},
 * {@link TunnelBoreBlockEntity#renderCursor}, from the block-entity update tag). The head eases toward it once per
 * game tick and is interpolated across the tick, as the quarry's is. While the ring is being built it hovers at the
 * centre of the tunnel mouth; once the tunnel is finished nothing is drawn.</p>
 */
public class TunnelBoreRenderer
        implements BlockEntityRenderer<TunnelBoreBlockEntity, TunnelBoreRenderState> {

    /** Spike apex (local Y); the head is placed so this sits on the near face of the block being dug. */
    private static final float TIP_Y = MiningHeadGeometry.TIP_Y;

    @Override
    public TunnelBoreRenderState createRenderState() {
        return new TunnelBoreRenderState();
    }

    @Override
    public int getViewDistance() {
        // Slack beyond the tunnel box, which shouldRender measures through getRenderBoundingBox.
        return 64;
    }

    @Override
    public boolean shouldRenderOffScreen() {
        // The head works up to 128 blocks from the bore, so keep drawing when the bore's own section is culled (the
        // camera down the tunnel), as the quarry does. See getRenderBoundingBox for the NeoForge frustum step.
        return true;
    }

    /**
     * Widen the per-BE frustum-cull box to the whole tunnel this tier can dig, plus the ring and the gantry. NeoForge
     * (only) routes the per-BE frustum test through this method; on Fabric and Forge it is an unused public method,
     * hence no {@code @Override}. See {@link QuarryControllerRenderer#getRenderBoundingBox}. The tier's own longest
     * tunnel is used, not the server setting (which the client may not know), so the box is never too short.
     */
    public AABB getRenderBoundingBox(TunnelBoreBlockEntity be) {
        BlockPos p = be.getBlockPos();
        Direction facing = facing(be.getBlockState());
        int level = be.tier().level();
        int size = BoreGeometry.faceSize(level);
        int reach = BoreGeometry.tierMaxLength(level) + 1;
        int side = size / 2 + 2;
        int fx = facing.getStepX();
        int fz = facing.getStepZ();
        int sideX = Math.abs(fz) * side;
        int sideZ = Math.abs(fx) * side;
        return new AABB(
                p.getX() + Math.min(0, fx * reach) - sideX, p.getY() - 2, p.getZ() + Math.min(0, fz * reach) - sideZ,
                p.getX() + Math.max(0, fx * reach) + sideX + 1, p.getY() + size + 2,
                p.getZ() + Math.max(0, fz * reach) + sideZ + 1);
    }

    /**
     * Distance cull against the tunnel box rather than the bore block, as the quarry does (never an unconditional
     * {@code true}: with {@link #shouldRenderOffScreen()} that would leave the renderer unculled).
     */
    @Override
    public boolean shouldRender(TunnelBoreBlockEntity blockEntity, Vec3 cameraPos) {
        return getRenderBoundingBox(blockEntity).inflate(getViewDistance()).contains(cameraPos);
    }

    @Override
    public void extractRenderState(TunnelBoreBlockEntity be, TunnelBoreRenderState s,
            float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, s, partialTick, cameraPos, breakProgress);
        TunnelBoreBlockEntity.Status status = be.status();
        if (status == TunnelBoreBlockEntity.Status.FINISHED || be.getLevel() == null) {
            // The tunnel is done and the ring reclaimed: a gantry and head left in it would be a ghost.
            s.active = false;
            return;
        }
        s.active = true;
        BlockState blockState = be.getBlockState();
        Direction facing = facing(blockState);
        s.facingTurn = 180.0F - facing.toYRot();

        int level = be.tier().level();
        int size = BoreGeometry.faceSize(level);
        // The frame plane: the ring stands in slice 1, so its face towards the bore is half a block in front of the
        // bore's centre. The ring runs from the row under the floor to the row over the roof.
        s.topY = -0.5;
        s.z0 = -(size + 0.5);
        s.z1 = 1.5;

        double tx;
        double ty;
        double tz;
        if (be.renderFrameBuilt() || status == TunnelBoreBlockEntity.Status.FRAME_INCOMPLETE) {
            // Head target: the block being dug (or, paused, where the dig will resume). The spike apex sits on the
            // block's near face.
            int cells = BoreGeometry.cellsPerSlice(level);
            int depth = be.renderDepth();
            int cursor = be.renderCursor();
            if (cursor >= cells) {
                depth++;
                cursor = 0;
            }
            depth = Math.max(1, Math.min(BoreGeometry.tierMaxLength(level), depth));
            tx = BoreGeometry.lateral(size, cursor);
            ty = -depth + 0.5 - TIP_Y;
            tz = -BoreGeometry.rise(size, cursor);
        } else {
            // Building the ring (or waiting for casing): hover at the centre of the tunnel mouth, in the ring plane.
            tx = 0.0;
            ty = -1.0;
            tz = -(size - 1) / 2.0;
        }
        long tick = be.getLevel().getGameTime();
        if (!be.dispInit) {
            be.dispX = be.prevDispX = tx;
            be.dispY = be.prevDispY = ty;
            be.dispZ = be.prevDispZ = tz;
            be.dispInit = true;
            be.lastDispTick = tick;
        } else if (tick != be.lastDispTick) {
            // Ease ONCE per tick (FPS-independent), keeping the previous tick's position so the frame interpolates
            // across the tick: the quarry's motion, unchanged.
            be.lastDispTick = tick;
            be.prevDispX = be.dispX;
            be.prevDispY = be.dispY;
            be.prevDispZ = be.dispZ;
            be.dispX += (tx - be.dispX) * 0.4;
            be.dispY += (ty - be.dispY) * 0.4;
            be.dispZ += (tz - be.dispZ) * 0.4;
        }
        s.hx = be.prevDispX + (be.dispX - be.prevDispX) * partialTick;
        s.hy = be.prevDispY + (be.dispY - be.prevDispY) * partialTick;
        s.hz = be.prevDispZ + (be.dispZ - be.prevDispZ) * partialTick;

        // The bit spins while the bore digs (the block's active state) and stands still while it waits.
        boolean digging = blockState.getBlock() instanceof TunnelBoreBlock && blockState.getValue(TunnelBoreBlock.ACTIVE);
        double now = tick + partialTick;
        s.headSpin = digging ? (float) ((now * MiningHeadGeometry.SPIN_PER_TICK) % 360.0) : 0.0F;
    }

    @Override
    public void submit(TunnelBoreRenderState s, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState cameraState) {
        if (!s.active) {
            return;
        }
        poseStack.pushPose();
        // Into bore space: the bore's centre, turned to its facing, then the quarry's up tipped back along the tunnel.
        poseStack.translate(0.5F, 0.5F, 0.5F);
        turn(poseStack, Axis.YP.rotationDegrees(s.facingTurn));
        turn(poseStack, Axis.XP.rotationDegrees(90.0F));
        // Gantry: rides the ring plane.
        collector.order(1).submitCustomGeometry(poseStack, RenderTypes.entityCutout(MiningHeadGeometry.GANTRY_TEX),
                (pose, c) -> MiningHeadGeometry.drawGantry(pose, c, s.topY, s.hx, s.hy, s.hz, s.z0, s.z1));
        // Drill head: spun about the tunnel axis at the block being dug.
        poseStack.pushPose();
        poseStack.translate(s.hx, s.hy, s.hz);
        turn(poseStack, Axis.YP.rotationDegrees(s.headSpin));
        collector.order(1).submitCustomGeometry(poseStack, RenderTypes.entityCutout(MiningHeadGeometry.DRILL_TEX),
                (pose, c) -> MiningHeadGeometry.drawBit(pose, c));
        poseStack.popPose();
        poseStack.popPose();
    }

    private static Direction facing(BlockState state) {
        return state.getBlock() instanceof TunnelBoreBlock ? state.getValue(TunnelBoreBlock.FACING) : Direction.NORTH;
    }

    private static void turn(PoseStack poseStack, Quaternionf rotation) {
        //? if >=26.3 {
        poseStack.rotate(rotation);
        //?} else {
        /*poseStack.mulPose(rotation);
        *///?}
    }
}
