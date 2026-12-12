package za.co.neroland.nerospace.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerospace.NerospaceCommon;

/**
 * The mining machinery the quarry and the Tunnel Bore share, so both look the same: the gantry crane (bridge, end
 * trucks, carriage and support shaft) and the spinning drill head, as textured boxes for
 * {@code RenderTypes.entityCutout} (QUADS, cull off, depth-correct), full bright. Moved verbatim out of
 * {@link QuarryControllerRenderer}; {@link TunnelBoreRenderer} draws the same pieces turned on their side.
 */
final class MiningHeadGeometry {

    /** Purple strut texture for the moving gantry (bridge / trucks / carriage / shaft). */
    static final Identifier GANTRY_TEX =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/block/quarry_gantry.png");
    /** Red/steel strut texture for the drill head. */
    static final Identifier DRILL_TEX =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/block/quarry_drill.png");
    /** Full-bright light (the frame is emissive); per-face lighting still shades by normal. */
    static final int FULL_BRIGHT = 0x00F000F0;
    /** Top of the bit (chuck collar top, local Y) — the support shaft meets it here. */
    static final float BIT_TOP = 0.72F;
    /** Spike apex (local Y); the head is placed so this sits on the mined block's face. */
    static final float TIP_Y = -0.6F;
    /** Degrees the bit turns per tick: a fast spin reads as a working drill. */
    static final double SPIN_PER_TICK = 18.0;

    private MiningHeadGeometry() {
    }

    /**
     * The gantry crane that rides the frame: bridge + end trucks + carriage + support shaft. All in the caller's pose:
     * {@code topY} is the frame plane the gantry sits on, {@code (headX, headY, headZ)} the drill head's centre, and the
     * bridge spans {@code frameZ0..frameZ1} (the frame's edges) at the head's x.
     */
    static void drawGantry(PoseStack.Pose pose, VertexConsumer c, double topY, double headX, double headY,
            double headZ, double frameZ0, double frameZ1) {
        float ty = (float) topY;
        float hx = (float) headX;
        float hz = (float) headZ;
        float z0 = (float) frameZ0;
        float z1 = (float) frameZ1;
        // Bridge beam: spans Z at the head's X, sitting on the frame plane (moves in X with the dig).
        texBeam(c, pose, hx - 0.15F, ty, z0, hx + 0.15F, ty + 0.22F, z1);
        // End trucks: ride the two side rails of the frame.
        texBox(c, pose, hx - 0.22F, ty - 0.05F, z0, hx + 0.22F, ty + 0.28F, z0 + 0.35F);
        texBox(c, pose, hx - 0.22F, ty - 0.05F, z1 - 0.35F, hx + 0.22F, ty + 0.28F, z1);
        // Carriage: the moving drill mount that tracks the dig column.
        texBox(c, pose, hx - 0.26F, ty - 0.06F, hz - 0.26F, hx + 0.26F, ty + 0.30F, hz + 0.26F);
        // Support shaft from the carriage down to the top of the spinning bit.
        texBeam(c, pose, hx - 0.07F, (float) headY + BIT_TOP, hz - 0.07F, hx + 0.07F, ty, hz + 0.07F);
    }

    /** The drill head (local space, origin at the head centre, Y up, spike down): a detailed frame-textured bit. */
    static void drawBit(PoseStack.Pose pose, VertexConsumer c) {
        texBox(c, pose, -0.24F, 0.58F, -0.24F, 0.24F, BIT_TOP, 0.24F); // chuck collar
        texBox(c, pose, -0.12F, 0.22F, -0.12F, 0.12F, 0.58F, 0.12F);   // shaft
        texBox(c, pose, -0.22F, 0.05F, -0.22F, 0.22F, 0.22F, 0.22F);   // flared hub
        texBox(c, pose, 0.20F, 0.05F, -0.05F, 0.34F, 0.30F, 0.05F);    // flute +x
        texBox(c, pose, -0.34F, 0.05F, -0.05F, -0.20F, 0.30F, 0.05F);  // flute -x
        texBox(c, pose, -0.05F, 0.05F, 0.20F, 0.05F, 0.30F, 0.34F);    // flute +z
        texBox(c, pose, -0.05F, 0.05F, -0.34F, 0.05F, 0.30F, -0.20F);  // flute -z
        // tapering spike with a glowing tip
        float bw = 0.22F;
        spikeFace(c, pose, -bw, -bw, bw, -bw, 0, 0, -1); // north
        spikeFace(c, pose, bw, -bw, bw, bw, 1, 0, 0);    // east
        spikeFace(c, pose, bw, bw, -bw, bw, 0, 0, 1);    // south
        spikeFace(c, pose, -bw, bw, -bw, -bw, -1, 0, 0); // west
    }

    /** One tapering spike face: two base corners (at y=0.05) up to the apex, base white, tip glowing. */
    private static void spikeFace(VertexConsumer c, PoseStack.Pose pose,
            float ax, float az, float bx, float bz, float nx, float ny, float nz) {
        tv(c, pose, ax, 0.05F, az, 0.0F, 0.0F, nx, ny, nz, 255, 255, 255);
        tv(c, pose, bx, 0.05F, bz, 1.0F, 0.0F, nx, ny, nz, 255, 255, 255);
        tv(c, pose, 0.0F, TIP_Y, 0.0F, 0.5F, 1.0F, nx, ny, nz, 255, 176, 230);
        tv(c, pose, 0.0F, TIP_Y, 0.0F, 0.5F, 1.0F, nx, ny, nz, 255, 176, 230);
    }

    // --- textured geometry helpers (entityCutout = QUADS, cull off, depth-correct) -------------

    private static void tv(VertexConsumer c, PoseStack.Pose pose, float x, float y, float z,
            float u, float v, float nx, float ny, float nz, int r, int g, int b) {
        c.addVertex(pose, x, y, z)
                .setColor(r, g, b, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(FULL_BRIGHT)
                .setNormal(pose, nx, ny, nz);
    }

    /** A textured quad (4 corners, one normal, UV from (0,0) to (uMax,vMax)), drawn white. */
    private static void quad(VertexConsumer c, PoseStack.Pose pose,
            float ax, float ay, float az, float bx, float by, float bz,
            float cx, float cy, float cz, float dx, float dy, float dz,
            float nx, float ny, float nz, float uMax, float vMax) {
        tv(c, pose, ax, ay, az, 0.0F, 0.0F, nx, ny, nz, 255, 255, 255);
        tv(c, pose, bx, by, bz, uMax, 0.0F, nx, ny, nz, 255, 255, 255);
        tv(c, pose, cx, cy, cz, uMax, vMax, nx, ny, nz, 255, 255, 255);
        tv(c, pose, dx, dy, dz, 0.0F, vMax, nx, ny, nz, 255, 255, 255);
    }

    /** A textured box; UVs map 1 texture tile per block (dims are assumed &le; ~1, so no wrap needed). */
    private static void texBox(VertexConsumer c, PoseStack.Pose pose,
            float x0, float y0, float z0, float x1, float y1, float z1) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float dz = z1 - z0;
        quad(c, pose, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, dx, dz); // down
        quad(c, pose, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0, dx, dz);  // up
        quad(c, pose, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, 0, 0, -1, dx, dy); // north
        quad(c, pose, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, dx, dy);  // south
        quad(c, pose, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, dz, dy); // west
        quad(c, pose, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, 1, 0, 0, dz, dy);  // east
    }

    /** A textured beam: subdivides the longest axis into &le;1-block segments so the texture tiles. */
    private static void texBeam(VertexConsumer c, PoseStack.Pose pose,
            float x0, float y0, float z0, float x1, float y1, float z1) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float dz = z1 - z0;
        if (dx >= dy && dx >= dz) {
            for (float x = x0; x < x1 - 1.0e-4F; x += 1.0F) {
                texBox(c, pose, x, y0, z0, Math.min(x + 1.0F, x1), y1, z1);
            }
        } else if (dz >= dx && dz >= dy) {
            for (float z = z0; z < z1 - 1.0e-4F; z += 1.0F) {
                texBox(c, pose, x0, y0, z, x1, y1, Math.min(z + 1.0F, z1));
            }
        } else {
            for (float y = y0; y < y1 - 1.0e-4F; y += 1.0F) {
                texBox(c, pose, x0, y, z0, x1, Math.min(y + 1.0F, y1), z1);
            }
        }
    }
}
