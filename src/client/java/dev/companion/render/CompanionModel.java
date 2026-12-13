package dev.companion.render;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * A rebuilt, compact chibi model for Paimon.
 * The geometry is intentionally layered: face, hair cap, separate fringe locks,
 * tunic, skirt, sleeves, boots, cape and a simple celestial halo.
 */
public final class CompanionModel {
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;
    private final ModelPart leftLock;
    private final ModelPart rightLock;
    private final ModelPart cape;
    private final ModelPart halo;

    public CompanionModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot();

        // Head and hair. The front of the model faces negative Z.
        body.addOrReplaceChild("head",
                box(0, 0, -5.0F, -18.0F, -4.0F, 10.0F, 10.0F, 8.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("hair_cap",
                box(40, 0, -6.0F, -21.0F, -4.5F, 12.0F, 4.0F, 9.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("hair_back",
                box(84, 0, -5.5F, -16.0F, 3.0F, 11.0F, 10.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition fringePart = body.addOrReplaceChild("fringe",
                CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        add(fringePart, "bang_left", 0, 22, -4.8F, -17.0F, -5.2F, 4.0F, 6.0F, 2.0F);
        add(fringePart, "bang_middle", 18, 22, -2.0F, -18.0F, -5.3F, 4.0F, 7.0F, 2.0F);
        add(fringePart, "bang_right", 32, 22, 0.8F, -17.0F, -5.2F, 4.0F, 6.0F, 2.0F);

        body.addOrReplaceChild("left_lock",
                box(46, 22, -6.3F, -13.5F, -3.5F, 3.0F, 9.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("right_lock",
                box(60, 22, 3.3F, -13.5F, -3.5F, 3.0F, 9.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        // Upper body and the flared lower tunic.
        body.addOrReplaceChild("tunic",
                box(80, 22, -4.0F, -8.5F, -2.5F, 8.0F, 8.0F, 5.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("skirt",
                box(0, 44, -5.0F, -1.0F, -3.5F, 10.0F, 5.0F, 7.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("collar",
                box(60, 44, -3.5F, -9.5F, -3.0F, 7.0F, 2.0F, 5.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        // The cape sits behind the body and has its own pivot for a small, smooth sway.
        body.addOrReplaceChild("cape",
                box(36, 44, -5.0F, -1.0F, 0.1F, 10.0F, 12.0F, 1.0F),
                PartPose.offset(0.0F, -7.0F, 3.0F));

        // Arms are independent pivoted parts instead of static blocks attached to the torso.
        PartDefinition leftArmPart = body.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(86, 44).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 6.0F, 4.0F),
                PartPose.offset(-5.0F, -7.5F, 0.0F));
        leftArmPart.addOrReplaceChild("left_cuff",
                CubeListBuilder.create().texOffs(0, 88).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 1.0F, 4.0F),
                PartPose.offset(0.0F, 4.8F, 0.0F));

        PartDefinition rightArmPart = body.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(102, 44).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 6.0F, 4.0F),
                PartPose.offset(5.0F, -7.5F, 0.0F));
        rightArmPart.addOrReplaceChild("right_cuff",
                CubeListBuilder.create().texOffs(0, 88).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 1.0F, 4.0F),
                PartPose.offset(0.0F, 4.8F, 0.0F));

        // Short legs and chunky boots give the silhouette a readable chibi proportion.
        PartDefinition leftLegPart = body.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(0, 60).addBox(-1.0F, 0.0F, -1.5F, 2.0F, 5.0F, 3.0F),
                PartPose.offset(-2.4F, 3.0F, 0.0F));
        leftLegPart.addOrReplaceChild("left_boot",
                CubeListBuilder.create().texOffs(24, 60).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 4.0F, -0.2F));

        PartDefinition rightLegPart = body.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(12, 60).addBox(-1.0F, 0.0F, -1.5F, 2.0F, 5.0F, 3.0F),
                PartPose.offset(2.4F, 3.0F, 0.0F));
        rightLegPart.addOrReplaceChild("right_boot",
                CubeListBuilder.create().texOffs(40, 60).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 4.0F, -0.2F));

        // A compact rectangular halo with a small star above the hair.
        PartDefinition haloPart = body.addOrReplaceChild("halo",
                CubeListBuilder.create(), PartPose.offset(0.0F, -23.0F, 0.0F));
        add(haloPart, "halo_front", 64, 60, -3.0F, 0.0F, -5.0F, 6.0F, 1.0F, 1.0F);
        add(haloPart, "halo_back", 80, 60, -3.0F, 0.0F, 4.0F, 6.0F, 1.0F, 1.0F);
        add(haloPart, "halo_left", 52, 88, -5.0F, 0.0F, -4.0F, 1.0F, 1.0F, 8.0F);
        add(haloPart, "halo_right", 72, 88, 4.0F, 0.0F, -4.0F, 1.0F, 1.0F, 8.0F);
        add(haloPart, "halo_star_horizontal", 92, 88, -1.5F, -2.0F, -0.5F, 3.0F, 1.0F, 1.0F);
        add(haloPart, "halo_star_vertical", 92, 88, -0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F);

        this.root = LayerDefinition.create(mesh, 128, 128).bakeRoot();
        this.head = root.getChild("head");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
        this.leftLock = root.getChild("left_lock");
        this.rightLock = root.getChild("right_lock");
        this.cape = root.getChild("cape");
        this.halo = root.getChild("halo");
    }

    private static CubeListBuilder box(int u, int v,
                                       float x, float y, float z,
                                       float width, float height, float depth) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, width, height, depth);
    }

    private static void add(PartDefinition parent, String name, int u, int v,
                            float x, float y, float z,
                            float width, float height, float depth) {
        parent.addOrReplaceChild(name,
                box(u, v, x, y, z, width, height, depth),
                PartPose.offset(0.0F, 0.0F, 0.0F));
    }

    public void animate(float age, String interaction, float progress, float movementAmount) {
        float move = clamp(movementAmount, 0.0F, 1.0F);
        float breathe = (float) Math.sin(age * 0.075F);
        float hover = (float) Math.sin(age * 0.045F + 0.8F);
        float pulse = (float) Math.sin(Math.PI * clamp(progress, 0.0F, 1.0F));
        float gait = (float) Math.sin(age * 0.42F) * move;

        root.y = hover * 0.22F - move * 0.08F;
        root.xRot = 0.0F;
        root.yRot = 0.0F;
        root.zRot = (float) Math.sin(age * 0.035F) * 0.018F;

        head.xRot = (float) Math.sin(age * 0.05F) * 0.025F - move * 0.035F;
        head.yRot = (float) Math.sin(age * 0.025F) * 0.045F;
        leftArm.xRot = -0.12F - gait * 0.24F;
        rightArm.xRot = -0.12F + gait * 0.24F;
        leftArm.zRot = 0.08F;
        rightArm.zRot = -0.08F;
        leftLeg.xRot = gait * 0.18F;
        rightLeg.xRot = -gait * 0.18F;
        leftLock.zRot = 0.025F + breathe * 0.018F;
        rightLock.zRot = -0.025F - breathe * 0.018F;
        cape.xRot = 0.10F + move * 0.10F + (float) Math.sin(age * 0.07F) * 0.035F;
        cape.yRot = (float) Math.sin(age * 0.035F) * 0.025F;
        halo.y = -23.0F + hover * 0.10F;
        halo.zRot = (float) Math.sin(age * 0.03F) * 0.018F;

        switch (interaction) {
            case "pet" -> {
                rightArm.zRot -= 0.80F * pulse;
                rightArm.xRot -= 0.25F * pulse;
                head.xRot -= 0.08F * pulse;
            }
            case "boop" -> {
                head.xRot += 0.22F * pulse;
                root.y -= 0.16F * pulse;
            }
            case "wave" -> {
                rightArm.zRot -= 1.05F * pulse;
                rightArm.xRot -= 0.28F * pulse;
            }
            case "dance" -> {
                root.zRot += (float) Math.sin(age * 0.32F) * 0.14F * pulse;
                leftArm.zRot -= 0.32F * pulse;
                rightArm.zRot += 0.32F * pulse;
            }
            case "hug" -> {
                leftArm.zRot += 0.72F * pulse;
                rightArm.zRot -= 0.72F * pulse;
                leftArm.xRot -= 0.18F * pulse;
                rightArm.xRot -= 0.18F * pulse;
            }
            case "spin" -> root.yRot += (float) Math.sin(progress * Math.PI) * 1.4F;
            default -> {
            }
        }
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public ModelPart root() {
        return root;
    }
}
