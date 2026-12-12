package za.co.neroland.nerospace.client;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;

/**
 * Render state for the Tunnel Bore's drill head, filled in {@link TunnelBoreRenderer#extractRenderState} from the
 * block state (tier, facing, {@code active}) and the block entity's client-only spin.
 */
public class TunnelBoreRenderState extends BlockEntityRenderState {

    /** Tier level 1..3 (picks the cube table and the texture sheet). */
    public int tier = 1;
    /** The turn about Y for the facing, in degrees ({@code 180 - facing.toYRot()}: north 0). */
    public float facingTurn;
    /** The spin angle to draw this frame, in degrees. */
    public float spin;
    /** Whether the bore is digging: the teeth and nose use their hot tiles, full bright. */
    public boolean active;
    /** Packed light of the block in front of the bore (the bore's own cell reads dark). */
    public int frontLight;
}
