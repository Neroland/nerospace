package za.co.neroland.nerospace.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.joml.Quaternionf;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.machine.bore.BoreDrill;
import za.co.neroland.nerospace.machine.bore.TunnelBoreBlock;
import za.co.neroland.nerospace.machine.bore.TunnelBoreBlockEntity;

/**
 * Draws the Tunnel Bore's drill head: the cutter stages, shaft, teeth and nose that stick out of the front face
 * (the housing is the block model), turned to the bore's facing and spinning about the shaft while it digs. Cube
 * tables, texture coordinates and the spin rules are the pure {@link BoreDrill}; the drawing follows
 * {@link QuarryControllerRenderer}'s drill (textured boxes through {@link RenderTypes#entityCutout(Identifier)}).
 *
 * <p>The spin lives on the block entity, client side only ({@link TunnelBoreBlockEntity#drillSpin}): it spins up
 * over 10 ticks when the {@code active} block state turns on and coasts to rest over 30 when it turns off. While
 * active the teeth and nose show their hot tiles at full brightness; everything else is lit by the block in
 * front of the bore, since the bore's own cell is inside a solid block and reads dark.</p>
 */
public class TunnelBoreRenderer
        implements BlockEntityRenderer<TunnelBoreBlockEntity, TunnelBoreRenderState> {

    private static final Identifier TEX_T1 =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/block/tunnel_bore_drill.png");
    private static final Identifier TEX_T2 =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/block/tunnel_bore_t2_drill.png");
    private static final Identifier TEX_T3 =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/block/tunnel_bore_t3_drill.png");
    /** Full-bright light for the hot teeth and nose while digging. */
    private static final int FULL_BRIGHT = 0x00F000F0;
    private static final float PIXEL = 1.0F / 16.0F;

    @Override
    public TunnelBoreRenderState createRenderState() {
        return new TunnelBoreRenderState();
    }

    /**
     * Widen the per-BE frustum-cull box to the drill head: the Mk III head reaches 15 px in front of the block and
     * sweeps 9.1 px about the shaft, past the block's own faces. The box is the block plus one block on every side
     * (in front, to each side, above and below). NeoForge (only) routes the per-BE frustum test through this
     * method; on Fabric and Forge it is an unused public method, hence no {@code @Override}. See
     * {@link QuarryControllerRenderer#getRenderBoundingBox}.
     */
    public AABB getRenderBoundingBox(TunnelBoreBlockEntity be) {
        BlockPos p = be.getBlockPos();
        return new AABB(
                p.getX() - 1, p.getY() - 1, p.getZ() - 1,
                p.getX() + 2, p.getY() + 2, p.getZ() + 2);
    }

    @Override
    public void extractRenderState(TunnelBoreBlockEntity be, TunnelBoreRenderState s,
            float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, s, partialTick, cameraPos, breakProgress);
        s.tier = be.tier().level();
        BlockState state = be.getBlockState();
        Direction facing = Direction.NORTH;
        boolean active = false;
        if (state.getBlock() instanceof TunnelBoreBlock) {
            facing = state.getValue(TunnelBoreBlock.FACING);
            active = state.getValue(TunnelBoreBlock.ACTIVE);
        }
        s.facingTurn = 180.0F - facing.toYRot();
        s.active = active;

        Level level = be.getLevel();
        if (level == null) {
            s.frontLight = FULL_BRIGHT;
            s.spin = be.drillSpin.angle(partialTick);
            return;
        }
        BlockPos front = be.getBlockPos().relative(facing);
        s.frontLight = BoreDrill.packLight(level.getBrightness(LightLayer.BLOCK, front),
                level.getBrightness(LightLayer.SKY, front));
        // Advance once per game tick (FPS-independent), then interpolate across the tick for a smooth turn.
        be.drillSpin.advanceTo(level.getGameTime(), active);
        s.spin = be.drillSpin.angle(partialTick);
    }

    @Override
    public void submit(TunnelBoreRenderState s, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState cameraState) {
        Identifier texture = texture(s.tier);
        float[][] cubes = BoreDrill.cubes(s.tier);
        // Two poses: the straight cubes, then the cubes turned 45 degrees about the shaft.
        for (int pass = 0; pass < 2; pass++) {
            boolean turned = pass == 1;
            poseStack.pushPose();
            poseStack.translate(0.5F, 0.5F, 0.5F);
            turn(poseStack, Axis.YP.rotationDegrees(s.facingTurn));
            turn(poseStack, Axis.ZP.rotationDegrees(turned ? s.spin + 45.0F : s.spin));
            poseStack.scale(PIXEL, PIXEL, PIXEL);
            poseStack.translate(-8.0F, -8.0F, -8.0F);
            collector.order(1).submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture),
                    (pose, c) -> drawCubes(s, cubes, turned, pose, c));
            poseStack.popPose();
        }
    }

    private static Identifier texture(int tier) {
        if (tier >= 3) {
            return TEX_T3;
        }
        return tier == 2 ? TEX_T2 : TEX_T1;
    }

    private static void turn(PoseStack poseStack, Quaternionf rotation) {
        //? if >=26.3 {
        poseStack.rotate(rotation);
        //?} else {
        /*poseStack.mulPose(rotation);
        *///?}
    }

    /** Every cube of one pose ({@code turned} = the 45-degree ones), in pixel space. */
    private static void drawCubes(TunnelBoreRenderState s, float[][] cubes, boolean turned,
            PoseStack.Pose pose, VertexConsumer c) {
        for (float[] cube : cubes) {
            if (BoreDrill.turned(cube) != turned) {
                continue;
            }
            boolean hot = s.active && BoreDrill.hasHotTiles(cube);
            int light = hot ? FULL_BRIGHT : s.frontLight;
            for (int face = 0; face < BoreDrill.FACES; face++) {
                float[] n = BoreDrill.normal(face);
                float[][] verts = BoreDrill.face(cube, face, hot);
                for (float[] v : verts) {
                    tv(c, pose, v[0], v[1], v[2], v[3] / BoreDrill.SHEET_W, v[4] / BoreDrill.SHEET_H,
                            n[0], n[1], n[2], light);
                }
            }
        }
    }

    // --- textured geometry (entityCutout = QUADS, depth-correct); same vertex chain as the quarry's ---------

    private static void tv(VertexConsumer c, PoseStack.Pose pose, float x, float y, float z,
            float u, float v, float nx, float ny, float nz, int light) {
        c.addVertex(pose, x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }
}
