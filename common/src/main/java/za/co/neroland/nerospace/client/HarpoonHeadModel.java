package za.co.neroland.nerospace.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerospace.NerospaceCommon;

/**
 * The Rock Harpoon's flying head: a steel shaft with a point and four swept-back barbs, flying point first along +z,
 * and the eyelet the line is tied to at the back (z -6). About 13 px long, centred on the shaft.
 *
 * <p>The boxes and their texture offsets mirror {@code HARPOON_HEAD} in {@code tools/gen_belt_art.py}, which paints
 * {@code textures/entity/harpoon_head.png} (32x32): change the two together. Baked directly from
 * {@code createBodyLayer().bakeRoot()} by the renderer, so no model-layer registry is required.
 */
public class HarpoonHeadModel extends EntityModel<EntityRenderState> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "harpoon_head"), "main");

    /** Where the line leaves the head, in model pixels: the middle of the eyelet. */
    public static final float EYELET_Z = -5.0F;

    public HarpoonHeadModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("shaft",
                CubeListBuilder.create().texOffs(0, 0).addBox(-1F, -1F, -3F, 2F, 2F, 6F),
                PartPose.ZERO);
        root.addOrReplaceChild("point",
                CubeListBuilder.create().texOffs(17, 0).addBox(-1F, -1F, 3F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 0F, rad(0F), rad(0F), rad(45F)));
        root.addOrReplaceChild("tip",
                CubeListBuilder.create().texOffs(26, 0).addBox(-0.5F, -0.5F, 5F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 0F, rad(0F), rad(0F), rad(45F)));
        root.addOrReplaceChild("barb_left",
                CubeListBuilder.create().texOffs(0, 9).addBox(0F, -0.5F, -4F, 1F, 1F, 4F),
                PartPose.offsetAndRotation(1F, 0F, 4F, rad(0F), rad(28F), rad(0F)));
        root.addOrReplaceChild("barb_right",
                CubeListBuilder.create().texOffs(11, 9).addBox(-1F, -0.5F, -4F, 1F, 1F, 4F),
                PartPose.offsetAndRotation(-1F, 0F, 4F, rad(0F), rad(-28F), rad(0F)));
        root.addOrReplaceChild("barb_up",
                CubeListBuilder.create().texOffs(22, 9).addBox(-0.5F, -1F, -4F, 1F, 1F, 4F),
                PartPose.offsetAndRotation(0F, -1F, 4F, rad(28F), rad(0F), rad(0F)));
        root.addOrReplaceChild("barb_down",
                CubeListBuilder.create().texOffs(0, 15).addBox(-0.5F, 0F, -4F, 1F, 1F, 4F),
                PartPose.offsetAndRotation(0F, 1F, 4F, rad(-28F), rad(0F), rad(0F)));
        root.addOrReplaceChild("eye_top",
                CubeListBuilder.create().texOffs(11, 15).addBox(-0.5F, -2F, -6F, 1F, 1F, 3F),
                PartPose.ZERO);
        root.addOrReplaceChild("eye_bottom",
                CubeListBuilder.create().texOffs(20, 15).addBox(-0.5F, 1F, -6F, 1F, 1F, 3F),
                PartPose.ZERO);
        root.addOrReplaceChild("eye_back",
                CubeListBuilder.create().texOffs(0, 21).addBox(-0.5F, -1F, -6F, 1F, 2F, 1F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 32, 32);
    }

    private static float rad(float degrees) {
        return degrees * ((float) Math.PI / 180.0F);
    }
}
