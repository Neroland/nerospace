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

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.world.planet.belt.DrifterEntity;

/** Draws a drifter in one of its three shapes and three materials, tumbling slowly, each at its own pace. */
public class DrifterRenderer extends EntityRenderer<DrifterEntity, DrifterRenderState> {

    private static final Identifier[] TEXTURES = {texture("drifter"), texture("drifter_iridium"), texture("drifter_ice")};

    private final DrifterModel[] models = new DrifterModel[DrifterModel.SHAPES];

    public DrifterRenderer(EntityRendererProvider.Context context) {
        super(context);
        for (int shape = 0; shape < this.models.length; shape++) {
            this.models[shape] = new DrifterModel(DrifterModel.createBodyLayer(shape).bakeRoot());
        }
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/entity/" + name + ".png");
    }

    @Override
    public DrifterRenderState createRenderState() {
        return new DrifterRenderState();
    }

    @Override
    public void extractRenderState(DrifterEntity rock, DrifterRenderState state, float partialTick) {
        super.extractRenderState(rock, state, partialTick);
        state.shape = Math.floorMod(rock.shape(), this.models.length);
        state.kind = rock.kind().ordinal();
        // Each rock has its own pace and starting angle, taken from its id.
        int own = rock.getId() * 31;
        float ticks = rock.still() ? 0.0F : rock.tickCount + partialTick;
        state.yaw = Math.floorMod(own, 360) + ticks * (0.4F + Math.floorMod(own, 7) * 0.1F);
        state.pitch = Math.floorMod(own * 7, 360) + ticks * (0.3F + Math.floorMod(own, 5) * 0.1F);
    }

    @Override
    public void submit(DrifterRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState cameraState) {
        //? if >=1.21.9 {
        int light = state.lightCoords;
        //?} else {
        /*int light = this.light();
        *///?}
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.8F, 0.0F); // the middle of its box
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        //? if >=26.3 {
        poseStack.rotate(Axis.YP.rotationDegrees(state.yaw));
        poseStack.rotate(Axis.XP.rotationDegrees(state.pitch));
        //?} else {
        /*poseStack.mulPose(Axis.YP.rotationDegrees(state.yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(state.pitch));
        *///?}
        DrifterModel model = this.models[state.shape];
        RenderType renderType = model.renderType(TEXTURES[state.kind]);
        //? if >=26.3 {
        collector.order(0).submitModel(model, state, poseStack, renderType, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        //?} else {
        /*collector.order(0).submitModel(model, state, poseStack, renderType,
                light, OverlayTexture.NO_OVERLAY, -1, null, 0, null);
        *///?}
        poseStack.popPose();
        super.submit(state, poseStack, collector, cameraState);
    }
}
