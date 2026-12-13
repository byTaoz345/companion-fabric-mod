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
    private final ModelPart leftLock;
    private final ModelPart rightLock;
    private final ModelPart cape;
    private final ModelPart halo;

    public CompanionModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition rootPart = mesh.getRoot();

        rootPart.addOrReplaceChild("head",
                cube(0, 0, -4.0F, -15.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        rootPart.addOrReplaceChild("hair_cap",
                cube(32, 0, -5.0F, -18.0F, -4.5F, 10.0F, 3.0F, 9.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        rootPart.addOrReplaceChild("hair_back",
                cube(76, 0, -4.5F, -15.0F, 3.0F, 9.0F, 8.0F, 2.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        rootPart.addOrReplaceChild("bang_left",
                cube(0, 20, -4.2F, -16.0F, -5.0F, 4.0F, 3.0F, 2.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        rootPart.addOrReplaceChild("bang_middle",
                cube(16, 20, -1.5F, -17.0F, -5.1F, 3.0F, 4.0F, 2.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        rootPart.addOrReplaceChild("bang_right",
                cube(30, 20, 1.0F, -16.0F, -5.0F, 3.0F, 3.0F, 2.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        rootPart.addOrReplaceChild("left_lock",
                cube(44, 20, -5.0F, -12.0F, -3.2F, 2.0F, 7.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        rootPart.addOrReplaceChild("right_lock",
                cube(60, 20, 3.0F, -12.0F, -3.2F, 2.0F, 7.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        rootPart.addOrReplaceChild("dress_body",
                cube(0, 40, -3.5F, -7.0F, -2.5F, 7.0F, 8.0F, 5.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        rootPart.addOrReplaceChild("dress_hem",
                cube(0, 64, -4.5F, 0.0F, -3.0F, 9.0F, 4.0F, 6.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        rootPart.addOrReplaceChild("star_cape",
                cube(32, 32, -5.0F, -8.0F, 2.1F, 10.0F, 11.0F, 1.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        rootPart.addOrReplaceChild("left_sleeve",
                cube(64, 32, -6.0F, -6.0F, -2.3F, 2.0F, 6.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        rootPart.addOrReplaceChild("right_sleeve",
                cube(80, 32, 4.0F, -6.0F, -2.3F, 2.0F, 6.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        rootPart.addOrReplaceChild("left_boot",
                cube(40, 64, -2.8F, 3.0F, -2.2F, 2.0F, 4.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        rootPart.addOrReplaceChild("right_boot",
                cube(52, 64, 0.8F, 3.0F, -2.2F, 2.0F, 4.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition haloPart = rootPart.addOrReplaceChild("halo",
                CubeListBuilder.create(), PartPose.offset(0.0F, -22.0F, 0.0F));
        add(haloPart, "halo_front", 68, 64, -1.0F, 0.0F, -5.2F, 2.0F, 1.0F, 1.0F);
        add(haloPart, "halo_back", 76, 64, -1.0F, 0.0F, 4.2F, 2.0F, 1.0F, 1.0F);
        add(haloPart, "halo_left", 84, 64, -5.0F, 0.0F, -1.0F, 1.0F, 1.0F, 2.0F);
        add(haloPart, "halo_right", 92, 64, 4.0F, 0.0F, -1.0F, 1.0F, 1.0F, 2.0F);
        add(haloPart, "halo_front_left", 100, 64, -4.0F, 0.0F, -4.0F, 1.0F, 1.0F, 1.0F);
        add(haloPart, "halo_front_right", 108, 64, 3.0F, 0.0F, -4.0F, 1.0F, 1.0F, 1.0F);
        add(haloPart, "halo_back_left", 116, 64, -4.0F, 0.0F, 3.0F, 1.0F, 1.0F, 1.0F);
        add(haloPart, "halo_back_right", 124, 64, 3.0F, 0.0F, 3.0F, 1.0F, 1.0F, 1.0F);
        add(haloPart, "halo_star", 68, 72, -1.0F, -1.8F, -0.6F, 2.0F, 2.0F, 1.0F);
        add(haloPart, "halo_star_tail", 76, 72, -0.5F, -2.8F, -0.5F, 1.0F, 1.0F, 1.0F);

        this.root = LayerDefinition.create(mesh, 128, 128).bakeRoot();
        this.head = root.getChild("head");
        this.leftArm = root.getChild("left_sleeve");
        this.rightArm = root.getChild("right_sleeve");
        this.leftLock = root.getChild("left_lock");
        this.rightLock = root.getChild("right_lock");
        this.cape = root.getChild("star_cape");
        this.halo = root.getChild("halo");
    }

    private static CubeListBuilder cube(int u, int v,
                                       float x, float y, float z,
                                       float width, float height, float depth) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, width, height, depth);
    }

    private static void add(PartDefinition parent, String name, int u, int v,
                            float x, float y, float z,
                            float width, float height, float depth) {
        parent.addOrReplaceChild(name,
                cube(u, v, x, y, z, width, height, depth),
                PartPose.offset(0.0F, 0.0F, 0.0F));
    }

    public void animate(float age, String interaction, float progress) {
        float breathe = (float) Math.sin(age * 0.085F);
        float flutter = (float) Math.sin(age * 0.16F);
        float pulse = (float) Math.sin(Math.PI * Math.max(0.0F, Math.min(1.0F, progress)));

        root.y = breathe * 0.32F;
        root.zRot = (float) Math.sin(age * 0.045F) * 0.025F;
        root.xRot = 0.0F;

        head.yRot = (float) Math.sin(age * 0.035F) * 0.09F;
        head.xRot = (float) Math.sin(age * 0.055F) * 0.035F;
        leftArm.xRot = flutter * 0.14F - 0.16F;
        rightArm.xRot = -flutter * 0.14F - 0.16F;
        leftArm.zRot = 0.08F + flutter * 0.025F;
        rightArm.zRot = -0.08F - flutter * 0.025F;
        leftLock.zRot = 0.035F + flutter * 0.025F;
        rightLock.zRot = -0.035F - flutter * 0.025F;
        cape.xRot = 0.12F + (float) Math.sin(age * 0.11F) * 0.07F;
        cape.yRot = (float) Math.sin(age * 0.07F) * 0.045F;
        halo.y = -22.0F + (float) Math.sin(age * 0.095F + 0.8F) * 0.16F;
        halo.zRot = (float) Math.sin(age * 0.04F) * 0.045F;

        switch (interaction) {
            case "pet" -> {
                rightArm.zRot -= 0.95F * pulse;
                rightArm.xRot -= 0.35F * pulse;
                head.xRot -= 0.10F * pulse;
            }
            case "boop" -> {
                head.xRot += 0.34F * pulse;
                root.y -= 0.28F * pulse;
                halo.y -= 0.18F * pulse;
            }
            case "wave" -> {
                rightArm.zRot -= 1.25F * pulse;
                rightArm.xRot -= 0.35F * pulse;
            }
            case "dance" -> {
                root.zRot += (float) Math.sin(age * 0.42F) * 0.22F * pulse;
                root.y -= Math.abs((float) Math.sin(age * 0.42F)) * 0.45F * pulse;
                leftArm.zRot -= 0.45F * pulse;
                rightArm.zRot += 0.45F * pulse;
                head.yRot += (float) Math.sin(age * 0.42F) * 0.2F * pulse;
            }
            case "hug" -> {
                leftArm.zRot += 0.95F * pulse;
                rightArm.zRot -= 0.95F * pulse;
                leftArm.xRot -= 0.28F * pulse;
                rightArm.xRot -= 0.28F * pulse;
            }
            case "spin" -> root.yRot += (float) Math.sin(progress * Math.PI) * 1.7F;
            default -> {
            }
        }
    }

    public ModelPart root() {
        return root;
    }
}
