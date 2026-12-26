package dev.ninerealms.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.world.entity.LivingEntity;

/** Hair, beard, glowing eyes, winged helm, pauldrons and a moving cape. UVs on a 64x64 layout. */
final class ThorModel extends HumanoidModel<LivingEntity> {
    private final ModelPart cape;

    private ThorModel(ModelPart root) {
        super(root);
        cape = root.getChild("body").getChild("cape");
    }

    private static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
    }

    static ThorModel create() {
        MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(0.6f), 0);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition head = root.getChild("head");
        head.addOrReplaceChild("hair_back", box(24, 32, -4.5f, -6f, 3.8f, 9, 11, 2), PartPose.ZERO);
        head.addOrReplaceChild("hair_left", box(48, 32, 4f, -5f, 0f, 1, 9, 4), PartPose.ZERO);
        head.addOrReplaceChild("hair_right", box(48, 32, -5f, -5f, 0f, 1, 9, 4), PartPose.ZERO);
        head.addOrReplaceChild("beard", box(32, 0, -3f, -2.6f, -4.7f, 6, 4, 1), PartPose.ZERO);
        head.addOrReplaceChild("eye_left", box(48, 0, 1f, -4f, -4.2f, 2, 1, 1), PartPose.ZERO);
        head.addOrReplaceChild("eye_right", box(48, 0, -3f, -4f, -4.2f, 2, 1, 1), PartPose.ZERO);
        head.addOrReplaceChild("wing_left", box(48, 48, 4.8f, -11f, -1f, 1, 6, 4), PartPose.ZERO);
        head.addOrReplaceChild("wing_right", box(48, 48, -5.8f, -11f, -1f, 1, 6, 4), PartPose.ZERO);
        root.getChild("body").addOrReplaceChild("cape", box(0, 32, -5f, 0f, 0f, 10, 19, 1),
                PartPose.offsetAndRotation(0f, 0f, 3f, 0.12f, 0f, 0f));
        root.getChild("left_arm").addOrReplaceChild("pauldron", box(0, 52, -0.8f, -3.4f, -2.5f, 5, 3, 5), PartPose.ZERO);
        root.getChild("right_arm").addOrReplaceChild("pauldron", box(0, 52, -4.2f, -3.4f, -2.5f, 5, 3, 5), PartPose.ZERO);
        PartDefinition body = root.getChild("body");
        body.addOrReplaceChild("plate", box(32, 8, -3.5f, 1f, -3.3f, 7, 5, 1), PartPose.ZERO);
        body.addOrReplaceChild("belt", CubeListBuilder.create().texOffs(23, 45)
                .addBox(-4f, 9.5f, -2f, 8, 2, 4, new CubeDeformation(0.9f)), PartPose.ZERO);
        root.getChild("left_arm").addOrReplaceChild("gauntlet", CubeListBuilder.create().texOffs(24, 54)
                .addBox(-1.5f, 4f, -2.5f, 5, 5, 5, new CubeDeformation(0.4f)), PartPose.ZERO);
        root.getChild("right_arm").addOrReplaceChild("gauntlet", CubeListBuilder.create().texOffs(24, 54)
                .addBox(-3.5f, 4f, -2.5f, 5, 5, 5, new CubeDeformation(0.4f)), PartPose.ZERO);
        return new ThorModel(LayerDefinition.create(mesh, 64, 64).bakeRoot());
    }

    void animate(LivingEntity wearer) {
        float speed = (float) Math.min(1.0, wearer.getDeltaMovement().horizontalDistance() * 3.5);
        float wave = (float) Math.sin(wearer.tickCount * 0.25f) * (0.03f + 0.08f * speed);
        cape.xRot = 0.12f + 0.95f * speed + wave;
    }
}
