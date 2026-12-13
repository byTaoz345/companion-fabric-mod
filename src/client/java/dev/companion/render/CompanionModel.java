package dev.companion.render;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class CompanionModel {
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart cape;

    public CompanionModel() {
        MeshDefinition modelData = new MeshDefinition();
        PartDefinition rootPart = modelData.getRoot();

        rootPart.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -16.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        rootPart.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -8.0F, -2.0F, 8.0F, 9.0F, 4.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        rootPart.addOrReplaceChild("cape",
                CubeListBuilder.create().texOffs(0, 32).addBox(-5.0F, -8.0F, 2.0F, 10.0F, 12.0F, 1.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        rootPart.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(24, 32).addBox(-6.0F, -7.0F, -2.0F, 2.0F, 8.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        rootPart.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(34, 32).addBox(4.0F, -7.0F, -2.0F, 2.0F, 8.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        rootPart.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(44, 32).addBox(-3.0F, 1.0F, -1.0F, 3.0F, 6.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        rootPart.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(52, 32).addBox(0.0F, 1.0F, -1.0F, 3.0F, 6.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        rootPart.addOrReplaceChild("crown_band",
                CubeListBuilder.create().texOffs(0, 48).addBox(-5.0F, -17.0F, -5.0F, 10.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        rootPart.addOrReplaceChild("crown_left_point",
                CubeListBuilder.create().texOffs(40, 48).addBox(-4.0F, -20.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        rootPart.addOrReplaceChild("crown_middle_point",
                CubeListBuilder.create().texOffs(48, 48).addBox(-1.0F, -21.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        rootPart.addOrReplaceChild("crown_right_point",
                CubeListBuilder.create().texOffs(56, 48).addBox(2.0F, -20.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        this.root = LayerDefinition.create(modelData, 64, 64).bakeRoot();
        this.head = root.getChild("head");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
        this.cape = root.getChild("cape");
    }

    public void animate(float age) {
        float wave = (float) Math.sin(age * 0.12F);
        head.yRot = (float) Math.sin(age * 0.035F) * 0.08F;
        leftArm.xRot = wave * 0.18F - 0.12F;
        rightArm.xRot = -wave * 0.18F - 0.12F;
        leftArm.zRot = 0.08F;
        rightArm.zRot = -0.08F;
        cape.xRot = 0.08F + (float) Math.sin(age * 0.09F) * 0.04F;
    }

    public ModelPart root() {
        return root;
    }
}
