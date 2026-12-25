package za.co.neroland.nerospace.client;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.Vec3;

/** Render state for the harpoon's head: where it points and where the hand holding its line is. */
public class HarpoonHeadRenderState extends EntityRenderState {

    public float yaw;
    public float pitch;
    /** From the middle of the head to the hand, or {@code null} while the owner is out of sight. */
    public Vec3 toHand;
}
