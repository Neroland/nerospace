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
 * A drifting belt rock. Three shapes share one 128x128 sheet ({@code textures/entity/drifter.png}, and the
 * {@code drifter_iridium} and {@code drifter_ice} sheets laid out the same way): {@link #SHAPE_LUMP},
 * {@link #SHAPE_SHARD} and {@link #SHAPE_TWIN}. Each is a handful of tilted boxes centred on the origin, 20 to 26
 * px across, so the renderer can tumble it about its middle inside the 1.5-block hitbox.
 *
 * <p>The boxes and their texture offsets mirror {@code DRIFTER_SHAPES} in {@code tools/gen_belt_art.py}, which paints
 * the sheets: change the two together. Baked directly from {@code createBodyLayer(shape).bakeRoot()} by the renderer,
 * so no model-layer registry is required.
 */
public class DrifterModel extends EntityModel<EntityRenderState> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "drifter"), "main");

    public static final int SHAPE_LUMP = 0;
    public static final int SHAPE_SHARD = 1;
    public static final int SHAPE_TWIN = 2;
    public static final int SHAPES = 3;

    private static final int SHEET = 128;

    public DrifterModel(ModelPart root) {
        super(root);
    }

    /** The mesh of one shape; any other number gives the lump. */
    public static LayerDefinition createBodyLayer(int shape) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        switch (shape) {
            case SHAPE_SHARD -> shard(root);
            case SHAPE_TWIN -> twin(root);
            default -> lump(root);
        }
        return LayerDefinition.create(mesh, SHEET, SHEET);
    }

    /** A rounded lump of seven blocks. */
    private static void lump(PartDefinition root) {
        root.addOrReplaceChild("core",
                CubeListBuilder.create().texOffs(0, 0).addBox(-6F, -5F, -6F, 12F, 10F, 12F),
                PartPose.ZERO);
        root.addOrReplaceChild("shoulder",
                CubeListBuilder.create().texOffs(49, 0).addBox(-4F, -4F, -4F, 8F, 8F, 8F),
                PartPose.offsetAndRotation(5F, -3F, 2F, rad(22F), rad(34F), rad(12F)));
        root.addOrReplaceChild("flank",
                CubeListBuilder.create().texOffs(82, 0).addBox(-4F, -3F, -5F, 7F, 6F, 9F),
                PartPose.offsetAndRotation(-6F, 3F, -2F, rad(-18F), rad(16F), rad(28F)));
        root.addOrReplaceChild("foot",
                CubeListBuilder.create().texOffs(0, 23).addBox(-3F, -3F, -3F, 6F, 7F, 6F),
                PartPose.offsetAndRotation(1F, 6F, 4F, rad(28F), rad(-24F), rad(0F)));
        root.addOrReplaceChild("crown",
                CubeListBuilder.create().texOffs(25, 23).addBox(-5F, -2F, -4F, 9F, 5F, 7F),
                PartPose.offsetAndRotation(-2F, -7F, 1F, rad(12F), rad(44F), rad(-16F)));
        root.addOrReplaceChild("nose",
                CubeListBuilder.create().texOffs(58, 23).addBox(-3F, -3F, -3F, 5F, 5F, 5F),
                PartPose.offsetAndRotation(3F, 2F, -8F, rad(34F), rad(12F), rad(22F)));
        root.addOrReplaceChild("chip",
                CubeListBuilder.create().texOffs(79, 23).addBox(-2F, -2F, -2F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(-8F, -3F, 6F, rad(40F), rad(30F), rad(10F)));
    }

    /** A long shard, about 26 px from tip to tail. */
    private static void shard(PartDefinition root) {
        root.addOrReplaceChild("spine",
                CubeListBuilder.create().texOffs(0, 37).addBox(-8F, -4F, -4F, 16F, 7F, 8F),
                PartPose.offsetAndRotation(0F, 0F, 0F, rad(0F), rad(0F), rad(8F)));
        root.addOrReplaceChild("tip",
                CubeListBuilder.create().texOffs(49, 37).addBox(-4F, -3F, -3F, 9F, 5F, 6F),
                PartPose.offsetAndRotation(10F, -2F, 0F, rad(10F), rad(-14F), rad(20F)));
        root.addOrReplaceChild("tail",
                CubeListBuilder.create().texOffs(80, 37).addBox(-4F, -2F, -3F, 8F, 4F, 5F),
                PartPose.offsetAndRotation(-10F, 2F, 1F, rad(-8F), rad(18F), rad(-14F)));
        root.addOrReplaceChild("ridge",
                CubeListBuilder.create().texOffs(0, 53).addBox(-5F, -2F, -2F, 10F, 3F, 4F),
                PartPose.offsetAndRotation(1F, -5F, -1F, rad(14F), rad(6F), rad(12F)));
        root.addOrReplaceChild("keel",
                CubeListBuilder.create().texOffs(29, 53).addBox(-3F, -2F, -2F, 7F, 4F, 5F),
                PartPose.offsetAndRotation(-3F, 4F, 1F, rad(-20F), rad(-10F), rad(4F)));
        root.addOrReplaceChild("fin",
                CubeListBuilder.create().texOffs(54, 53).addBox(-2F, -3F, -1F, 5F, 6F, 3F),
                PartPose.offsetAndRotation(4F, 1F, 4F, rad(16F), rad(30F), rad(-24F)));
        root.addOrReplaceChild("splinter",
                CubeListBuilder.create().texOffs(71, 53).addBox(-2F, -2F, -2F, 4F, 3F, 3F),
                PartPose.offsetAndRotation(-5F, -2F, -4F, rad(30F), rad(40F), rad(18F)));
    }

    /** Two rocks joined at a dark crack. */
    private static void twin(PartDefinition root) {
        root.addOrReplaceChild("left",
                CubeListBuilder.create().texOffs(0, 63).addBox(-5F, -5F, -5F, 10F, 10F, 10F),
                PartPose.offsetAndRotation(-6F, 0F, 0F, rad(12F), rad(18F), rad(6F)));
        root.addOrReplaceChild("right",
                CubeListBuilder.create().texOffs(41, 63).addBox(-4F, -5F, -4F, 9F, 9F, 9F),
                PartPose.offsetAndRotation(6F, 1F, 0F, rad(-16F), rad(-12F), rad(10F)));
        root.addOrReplaceChild("neck",
                CubeListBuilder.create().texOffs(78, 63).addBox(-2F, -2F, -2F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(0F, 1F, 0F, rad(0F), rad(40F), rad(30F)));
        root.addOrReplaceChild("left_cap",
                CubeListBuilder.create().texOffs(95, 63).addBox(-3F, -2F, -3F, 6F, 5F, 6F),
                PartPose.offsetAndRotation(-8F, -5F, 2F, rad(24F), rad(30F), rad(-18F)));
        root.addOrReplaceChild("left_heel",
                CubeListBuilder.create().texOffs(0, 84).addBox(-2F, -3F, -3F, 5F, 6F, 5F),
                PartPose.offsetAndRotation(-9F, 4F, -3F, rad(-22F), rad(14F), rad(26F)));
        root.addOrReplaceChild("right_brow",
                CubeListBuilder.create().texOffs(21, 84).addBox(-3F, -2F, -3F, 6F, 4F, 6F),
                PartPose.offsetAndRotation(8F, -4F, -2F, rad(18F), rad(-32F), rad(14F)));
        root.addOrReplaceChild("right_spur",
                CubeListBuilder.create().texOffs(46, 84).addBox(-2F, -2F, -3F, 5F, 4F, 6F),
                PartPose.offsetAndRotation(9F, 4F, 3F, rad(-28F), rad(20F), rad(-12F)));
        root.addOrReplaceChild("crumb",
                CubeListBuilder.create().texOffs(69, 84).addBox(-1F, -1F, -1F, 3F, 3F, 3F),
                PartPose.offsetAndRotation(0F, -5F, 3F, rad(35F), rad(20F), rad(45F)));
    }

    private static float rad(float degrees) {
        return degrees * ((float) Math.PI / 180.0F);
    }
}
