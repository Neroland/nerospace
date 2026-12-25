package za.co.neroland.nerospace.client;

import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Render state for a drifter: its shape, what it is made of and how far it has tumbled. */
public class DrifterRenderState extends EntityRenderState {

    public int shape;
    public int kind;
    public float yaw;
    public float pitch;
}
