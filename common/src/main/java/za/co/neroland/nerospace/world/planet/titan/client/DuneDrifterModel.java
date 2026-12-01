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
 * Dune Drifter (5 bones): a round puffball, a wide flat kite membrane above it that catches the thick air, and three
 * trailing tendrils that sway out of step. The whole body bobs slowly. Texture 64x64. Skin islands: puff (0,0)
 * 10x10x10, kite (0,20) 14x1x14, tendrils (0,36) 1x8x1 (shared).
 */
public class DuneDrifterModel extends GreenxertzMobModel<LivingEntityRenderState> {

    @SuppressWarnings("this-escape") // idiomatic Minecraft constructor wiring
    public DuneDrifterModel(ModelPart root) {
        super(root);
        breathing(0.08F, 0.5F);
        ambient("kite", Direction.Axis.Z, 0.04F, 0F, 0.12F);
        for (int i = 0; i < 3; i++) {
            ambient("tendril_" + i, Direction.Axis.X, 0.1F, i * 2.1F, 0.3F);
        }
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        super.setupAnim(state);
        root().y += Mth.sin(state.ageInTicks * 0.05F) * 1.2F;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("puff",
                CubeListBuilder.create().texOffs(0, 0).addBox(-5F, 6F, -5F, 10F, 10F, 10F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("kite",
                CubeListBuilder.create().texOffs(0, 20).addBox(-7F, 4F, -7F, 14F, 1F, 14F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        float[][] base = {{-3F, -2F}, {3F, -2F}, {0F, 3F}};
        for (int i = 0; i < base.length; i++) {
            root.addOrReplaceChild("tendril_" + i,
                    CubeListBuilder.create().texOffs(0, 36).addBox(-0.5F, 0F, -0.5F, 1F, 8F, 1F),
                    PartPose.offset(base[i][0], 16F, base[i][1]));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }
}
