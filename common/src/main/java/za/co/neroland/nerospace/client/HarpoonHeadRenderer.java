package za.co.neroland.nerospace.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.client.mesh.QuadMesh;
import za.co.neroland.nerolandcore.client.tether.TetherRenderer;
import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.world.planet.belt.HarpoonHeadEntity;

/** Draws the harpoon's head and Core's tether from its eyelet to the hand of whoever fired it. */
public class HarpoonHeadRenderer extends EntityRenderer<HarpoonHeadEntity, HarpoonHeadRenderState> {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/entity/harpoon_head.png");
    private static final int LINE_TINT = 0xFFE8A13C;

    private final HarpoonHeadModel model;

    public HarpoonHeadRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new HarpoonHeadModel(HarpoonHeadModel.createBodyLayer().bakeRoot());
    }

    @Override
    public HarpoonHeadRenderState createRenderState() {
        return new HarpoonHeadRenderState();
    }

    @Override
    public void extractRenderState(HarpoonHeadEntity head, HarpoonHeadRenderState state, float partialTick) {
        super.extractRenderState(head, state, partialTick);
        state.yaw = head.getYRot();
        state.pitch = head.getXRot();
        state.toHand = null;
        if (head.level().getEntity(head.ownerId()) instanceof Player owner) {
            Vec3 look = owner.getViewVector(partialTick);
            Vec3 side = new Vec3(-look.z, 0.0D, look.x).normalize();
            Vec3 hand = owner.getEyePosition(partialTick).add(look.scale(0.6D)).add(side.scale(0.35D))
                    .add(0.0D, -0.35D, 0.0D);
            state.toHand = hand.subtract(head.getPosition(partialTick).add(0.0D, head.getBbHeight() / 2.0D, 0.0D));
        }
    }

    @Override
    public void submit(HarpoonHeadRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState cameraState) {
        //? if >=1.21.9 {
        int light = state.lightCoords;
        //?} else {
        /*int light = this.light();
        *///?}
        poseStack.pushPose();
        poseStack.translate(0.0F, state.boundingBoxHeight / 2.0F, 0.0F);
        if (state.toHand != null) {
            QuadMesh line = TetherRenderer.line(state.toHand, state.toHand.length() * 1.02D, TetherRenderer.WIDTH);
            if (!line.isEmpty()) {
                collector.submitCustomGeometry(poseStack, TetherRenderer.renderType(),
                        (pose, consumer) -> TetherRenderer.draw(line, pose, consumer, LINE_TINT, light));
            }
        }
        //? if >=26.3 {
        poseStack.rotate(Axis.YP.rotationDegrees(state.yaw));
        poseStack.rotate(Axis.XP.rotationDegrees(-state.pitch));
        //?} else {
        /*poseStack.mulPose(Axis.YP.rotationDegrees(state.yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-state.pitch));
        *///?}
        RenderType renderType = this.model.renderType(TEXTURE);
        //? if >=26.3 {
        collector.order(0).submitModel(this.model, state, poseStack, renderType, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        //?} else {
        /*collector.order(0).submitModel(this.model, state, poseStack, renderType,
                light, OverlayTexture.NO_OVERLAY, -1, null, 0, null);
        *///?}
        poseStack.popPose();
        super.submit(state, poseStack, collector, cameraState);
    }
}
