package za.co.neroland.nerospace.client;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;

/**
 * Render state for the Tunnel Bore's gantry and mining head, filled in {@link TunnelBoreRenderer#extractRenderState}
 * from the server-synced dig state. Coordinates are in the renderer's bore space: origin at the bore's centre, x to
 * the right, y back (away from the tunnel), z down (see {@link TunnelBoreRenderer}).
 */
public class TunnelBoreRenderState extends BlockEntityRenderState {

    /** Whether anything is drawn (false once the tunnel is finished). */
    public boolean active;
    /** The turn about Y for the facing, in degrees ({@code 180 - facing.toYRot()}: north 0). */
    public float facingTurn;
    /** The frame plane the gantry rides (the ring's face towards the bore). */
    public double topY;
    /** The ring's outer edges across the tunnel (the bridge spans them). */
    public double z0;
    public double z1;
    /** Smoothed mining-head centre. */
    public double hx;
    public double hy;
    public double hz;
    /** Drill-bit spin (degrees). */
    public float headSpin;
}
