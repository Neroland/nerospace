package za.co.neroland.nerospace.world.planet.titan.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

import za.co.neroland.nerospace.client.GreenxertzMobModel;

/**
 * Methane Skimmer (11 bones): a flat oval body, a small head, a thin dorsal vane, and four long splayed legs ending in
 * wide pads that rest on the methane surface. The legs row in pairs (front-left with back-right). Texture 64x64. Skin
 * islands: body (0,0) 10x2x14, head (0,16) 6x2x4, vane (24,16) 8x4x1, legs (0,24) 1x12x1 (shared), pads (8,24) 3x1x3
 * (shared).
 */
public class MethaneSkimmerModel extends GreenxertzMobModel<LivingEntityRenderState> {

    private static final float SPLAY = 1.15F;

    @SuppressWarnings("this-escape") // idiomatic Minecraft constructor wiring
    public MethaneSkimmerModel(ModelPart root) {
        super(root);
        for (int i = 0; i < 4; i++) {
            boolean first = i == 0 || i == 3;
            swingLimb("leg_" + i, first ? 0F : Mth.PI, 0.35F);
        }
        ambient("vane", Direction.Axis.Z, 0.08F, 0F, 0.1F);
        ambient("head", Direction.Axis.Y, 0.05F, 0F, 0.1F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-5F, 18F, -7F, 10F, 2F, 14F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 16).addBox(-3F, 17.5F, -11F, 6F, 2F, 4F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("vane",
                CubeListBuilder.create().texOffs(24, 16).addBox(-4F, 14F, 0F, 8F, 4F, 1F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        float[] zs = {-4F, 4F};
        int i = 0;
        for (float z : zs) {
            for (int side = -1; side <= 1; side += 2) {
                PartDefinition leg = root.addOrReplaceChild("leg_" + i,
                        CubeListBuilder.create().texOffs(0, 24).addBox(-0.5F, 0F, -0.5F, 1F, 12F, 1F),
                        PartPose.offsetAndRotation(side * 5F, 19F, z, 0F, 0F, -side * SPLAY));
                leg.addOrReplaceChild("pad_" + i,
                        CubeListBuilder.create().texOffs(8, 24).addBox(-1.5F, 11.5F, -1.5F, 3F, 1F, 3F),
                        PartPose.ZERO);
                i++;
            }
        }
        return LayerDefinition.create(mesh, 64, 64);
    }
}
