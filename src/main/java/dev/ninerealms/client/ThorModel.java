package dev.ninerealms.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.world.entity.LivingEntity;

/** Armor model with long hair, helm wings and a red cape. Texture is 64x64. */
final class ThorModel extends HumanoidModel<LivingEntity> {
    private ThorModel(ModelPart root) { super(root); }

    static ThorModel create() {
        MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(0.8f), 0);
        PartDefinition head = mesh.getRoot().getChild("head");
        head.addOrReplaceChild("hair_back", CubeListBuilder.create().texOffs(24, 32)
                .addBox(-4.5f, -6f, 4f, 9, 11, 2), PartPose.ZERO);
        head.addOrReplaceChild("hair_left", CubeListBuilder.create().texOffs(48, 32)
                .addBox(4f, -5f, 0f, 1, 9, 4), PartPose.ZERO);
        head.addOrReplaceChild("hair_right", CubeListBuilder.create().texOffs(48, 32)
                .addBox(-5f, -5f, 0f, 1, 9, 4), PartPose.ZERO);
        head.addOrReplaceChild("wing_left", CubeListBuilder.create().texOffs(48, 48)
                .addBox(4.8f, -11f, -1f, 1, 6, 4), PartPose.ZERO);
        head.addOrReplaceChild("wing_right", CubeListBuilder.create().texOffs(48, 48)
                .addBox(-5.8f, -11f, -1f, 1, 6, 4), PartPose.ZERO);
        mesh.getRoot().getChild("body").addOrReplaceChild("cape", CubeListBuilder.create().texOffs(0, 32)
                .addBox(-5f, 0f, 0f, 10, 18, 1), PartPose.offsetAndRotation(0f, 0f, 3.2f, 0.12f, 0f, 0f));
        return new ThorModel(LayerDefinition.create(mesh, 64, 64).bakeRoot());
    }
}
