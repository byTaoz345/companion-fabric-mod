package dev.companion.render;

import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;

public final class CompanionModel {
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart cape;

    public CompanionModel() {
        ModelData modelData = new ModelData();
        ModelPartData rootPart = modelData.getRoot();

        rootPart.addChild("head",
                ModelPartBuilder.create().uv(0, 0).cuboid(-4.0F, -16.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                ModelTransform.NONE);

        rootPart.addChild("body",
                ModelPartBuilder.create().uv(32, 0).cuboid(-4.0F, -8.0F, -2.0F, 8.0F, 9.0F, 4.0F),
                ModelTransform.NONE);

        rootPart.addChild("cape",
                ModelPartBuilder.create().uv(0, 32).cuboid(-5.0F, -8.0F, 2.0F, 10.0F, 12.0F, 1.0F),
                ModelTransform.NONE);

        rootPart.addChild("left_arm",
                ModelPartBuilder.create().uv(24, 32).cuboid(-6.0F, -7.0F, -2.0F, 2.0F, 8.0F, 3.0F),
                ModelTransform.NONE);

        rootPart.addChild("right_arm",
                ModelPartBuilder.create().uv(34, 32).cuboid(4.0F, -7.0F, -2.0F, 2.0F, 8.0F, 3.0F),
                ModelTransform.NONE);

        rootPart.addChild("left_leg",
                ModelPartBuilder.create().uv(44, 32).cuboid(-3.0F, 1.0F, -1.0F, 3.0F, 6.0F, 3.0F),
                ModelTransform.NONE);

        rootPart.addChild("right_leg",
                ModelPartBuilder.create().uv(52, 32).cuboid(0.0F, 1.0F, -1.0F, 3.0F, 6.0F, 3.0F),
                ModelTransform.NONE);

        rootPart.addChild("crown_band",
                ModelPartBuilder.create().uv(0, 48).cuboid(-5.0F, -17.0F, -5.0F, 10.0F, 2.0F, 10.0F),
                ModelTransform.NONE);
        rootPart.addChild("crown_left_point",
                ModelPartBuilder.create().uv(40, 48).cuboid(-4.0F, -20.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                ModelTransform.NONE);
        rootPart.addChild("crown_middle_point",
                ModelPartBuilder.create().uv(48, 48).cuboid(-1.0F, -21.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                ModelTransform.NONE);
        rootPart.addChild("crown_right_point",
                ModelPartBuilder.create().uv(56, 48).cuboid(2.0F, -20.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                ModelTransform.NONE);

        this.root = rootPart.createPart(64, 64);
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
