package za.co.neroland.nerospace.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerospace.machine.quarry.QuarryControllerBlockEntity;
import za.co.neroland.nerospace.machine.quarry.QuarryRegion;

/**
 * Draws the quarry's working machinery on top of the (solid, block-based) frame ring — a gantry crane
 * that rides the frame and a spinning drill head that tracks the dig column — as real textured geometry
 * via {@link RenderTypes#entityCutout(Identifier)} (depth-correct, cull-off).
 *
 * <p>Cross-loader port of the standalone mod's quarry renderer. The gantry + bit geometry is verbatim;
 * the only simplification is the head MOTION: it eases toward the current dig cell
 * ({@code region.columnPos(cursor, currentY)}, server-synced via the BE update tag) instead of replaying
 * the root's per-block mined-history time-lerp — so the head still glides down the pit with the dig
 * without the extra synced state. Uses the proven submission API + {@link ClientBlockEntityRenderers} seam. The
 * gantry and bit geometry live in {@link MiningHeadGeometry}, shared with the Tunnel Bore.</p>
 */
public class QuarryControllerRenderer
        implements BlockEntityRenderer<QuarryControllerBlockEntity, QuarryControllerRenderState> {

    /** Spike apex (local Y); the head is placed so this sits on the mined block's top face. */
    private static final float TIP_Y = MiningHeadGeometry.TIP_Y;

    @Override
    public QuarryControllerRenderState createRenderState() {
        return new QuarryControllerRenderState();
    }

    @Override
    public int getViewDistance() {
        // Slack allowed BEYOND the claim, which {@link #shouldRender} already measures via
        // getRenderBoundingBox — so this no longer has to be large enough to contain a max-size claim
        // measured from the controller block. Was 512, which combined with an unconditional shouldRender
        // to leave the renderer effectively unculled (the twin of Sentry MC-NEROSPACE-G).
        return 128;
    }

    @Override
    public boolean shouldRenderOffScreen() {
        // The gantry + drill render far from the controller block, so always render this BE (a "global"
        // block entity): otherwise the renderer is dropped whenever the controller's chunk section is
        // occlusion-culled (e.g. when the camera is down in the pit) and the gantry vanishes. This alone
        // is sufficient on Fabric and Forge (their BE render-state extraction does NOT frustum-cull); see
        // getRenderBoundingBox for the extra NeoForge-only step.
        return true;
    }

    /**
     * Widen the per-BE frustum-cull box to the whole working volume.
     *
     * <p>NeoForge (only) routes block-entity render-state extraction through a frustum-aware overload that
     * culls via {@code renderer.getRenderBoundingBox(be)} → {@code Frustum.isVisible(aabb)}, where the
     * default box is just the single controller block. So the gantry/drill — which draw across the whole
     * claim, often metres from the controller — get dropped the instant the controller leaves the view
     * frustum (look slightly away → the machine vanishes), independent of {@link #shouldRenderOffScreen()}
     * (that only governs section culling, not this frustum test). Returning a box that spans the claim and
     * the dig shaft keeps the assembly visible while any of it is on screen.</p>
     *
     * <p>Cross-loader: this is NeoForge's {@code IBlockEntityRendererExtension} method; vanilla's
     * {@code BlockEntityRenderer} has no such method, so on Fabric and Forge this is simply an unused
     * public method (their dispatchers never call it) — hence no {@code @Override} (it would not resolve
     * there). {@code AABB} is vanilla, so it compiles on all six cells.</p>
     */
    public AABB getRenderBoundingBox(QuarryControllerBlockEntity be) {
        QuarryRegion r = be.renderRegion();
        if (r == null) {
            // Unclaimed / nothing extra drawn — the controller block alone (matches the vanilla default).
            return new AABB(be.getBlockPos());
        }
        // Claim footprint padded by the gantry overhang (it sits ~1 block beyond the frame on X), up to
        // the frame plane and down past any world floor (refY - 512 clears even deep custom worlds). The
        // box only feeds a frustum visibility test, so a generous span just guarantees we never wrongly
        // cull — negligible for a singular machine.
        return new AABB(
                r.minX() - 1, r.refY() - 512, r.minZ() - 1,
                r.maxX() + 2, r.refY() + 3, r.maxZ() + 2);
    }

    /**
     * Distance cull, measured against the working volume rather than the controller block.
     *
     * <p>This used to return an unconditional {@code true}, which together with
     * {@link #shouldRenderOffScreen()} removed every cull the dispatcher has — so every quarry in every
     * loaded chunk re-submitted its gantry and drill into the shared per-RenderType {@code BufferBuilder}
     * each frame, with nothing bounding the total. The launch controller's identical override overflowed
     * that buffer's 16 777 215 vertex ceiling in production (Sentry {@code MC-NEROSPACE-G}); this is the
     * same defect, fixed the same way.</p>
     *
     * <p>Using {@link #getRenderBoundingBox} keeps the intent: the assembly draws across the whole claim
     * and stays visible from anywhere near it, including down in the pit.</p>
     */
    @Override
    public boolean shouldRender(QuarryControllerBlockEntity blockEntity, Vec3 cameraPos) {
        return getRenderBoundingBox(blockEntity).inflate(getViewDistance()).contains(cameraPos);
    }

    @Override
    public void extractRenderState(QuarryControllerBlockEntity be, QuarryControllerRenderState s,
            float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, s, partialTick, cameraPos, breakProgress);
        QuarryRegion r = be.renderRegion();
        QuarryControllerBlockEntity.State st = be.renderState();
        // No machinery when there is nothing to work on: unclaimed / IDLE, and DONE — the dig is finished
        // and the frame reclaimed, so a gantry + drill floating over the empty pit would be a ghost.
        if (r == null || st == QuarryControllerBlockEntity.State.IDLE
                || st == QuarryControllerBlockEntity.State.DONE || be.getLevel() == null) {
            s.active = false;
            return;
        }
        s.active = true;
        BlockPos p = be.getBlockPos();
        s.x0 = r.minX() - p.getX();
        s.x1 = r.maxX() + 1 - p.getX();
        s.z0 = r.minZ() - p.getZ();
        s.z1 = r.maxZ() + 1 - p.getZ();
        s.topY = r.refY() + 1 - p.getY();
        s.accent = be.tier().accentColor();
        s.mining = st == QuarryControllerBlockEntity.State.MINING;

        double cx = (r.minX() + r.maxX() + 1) / 2.0;
        double cz = (r.minZ() + r.maxZ() + 1) / 2.0;
        double tx;
        double ty;
        double tz;
        if (s.mining || st == QuarryControllerBlockEntity.State.PAUSED) {
            // Head target: the current dig cell. The spike apex sits on the cell's top face. PAUSED keeps
            // targeting the cell too — a quarry paused mid-dig (frame incomplete, out of power, buffers
            // full…) visually retains its drill exactly where it stopped instead of retracting to the
            // frame plane, so the player can see at a glance where the dig will resume.
            BlockPos cell = r.columnPos(be.renderCursor(), be.renderCurrentY());
            tx = cell.getX() + 0.5;
            ty = be.renderCurrentY() + 1.0 - TIP_Y;
            tz = cell.getZ() + 0.5;
        } else {
            // Building the frame / pre-first-block: hover at the region centre on the frame plane.
            tx = cx;
            ty = r.refY() + 0.5;
            tz = cz;
        }
        long tick = be.getLevel().getGameTime();
        if (!be.dispInit) {
            be.dispX = be.prevDispX = tx;
            be.dispY = be.prevDispY = ty;
            be.dispZ = be.prevDispZ = tz;
            be.dispInit = true;
            be.lastDispTick = tick;
        } else if (tick != be.lastDispTick) {
            // Ease ONCE per tick (FPS-independent), saving the previous-tick position so the render below
            // interpolates across the tick — smooth, jitter-free motion at any frame rate.
            be.lastDispTick = tick;
            be.prevDispX = be.dispX;
            be.prevDispY = be.dispY;
            be.prevDispZ = be.dispZ;
            be.dispX += (tx - be.dispX) * 0.4;
            be.dispY += (ty - be.dispY) * 0.4;
            be.dispZ += (tz - be.dispZ) * 0.4;
        }
        double rx = be.prevDispX + (be.dispX - be.prevDispX) * partialTick;
        double ry = be.prevDispY + (be.dispY - be.prevDispY) * partialTick;
        double rz = be.prevDispZ + (be.dispZ - be.prevDispZ) * partialTick;
        // The gantry/drill otherwise render exactly +1 block on the X axis relative to the frame; nudge
        // the whole assembly (bridge, carriage, shaft and spinning bit all key off hx) back by one.
        s.hx = rx - p.getX() - 1.0;
        s.hy = ry - p.getY();
        s.hz = rz - p.getZ();

        double now = tick + partialTick;
        s.headSpin = (float) ((now * MiningHeadGeometry.SPIN_PER_TICK) % 360.0); // fast spin reads as a working drill
    }

    @Override
    public void submit(QuarryControllerRenderState s, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState cameraState) {
        if (!s.active) {
            return;
        }
        // Gantry (purple): world-relative, at the base pose.
        collector.order(1).submitCustomGeometry(poseStack, RenderTypes.entityCutout(MiningHeadGeometry.GANTRY_TEX),
                (pose, c) -> MiningHeadGeometry.drawGantry(pose, c, s.topY, s.hx, s.hy, s.hz, s.z0, s.z1));
        // Drill head (red): spun around the vertical axis at the dig cell.
        poseStack.pushPose();
        poseStack.translate(s.hx, s.hy, s.hz);
        //? if >=26.3 {
        poseStack.rotate(Axis.YP.rotationDegrees(s.headSpin));
        //?} else {
        /*poseStack.mulPose(Axis.YP.rotationDegrees(s.headSpin));
        *///?}
        collector.order(1).submitCustomGeometry(poseStack, RenderTypes.entityCutout(MiningHeadGeometry.DRILL_TEX),
                (pose, c) -> MiningHeadGeometry.drawBit(pose, c));
        poseStack.popPose();
    }
}
