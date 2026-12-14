package dev.companion.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.companion.CompanionClient;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

public final class CompanionRenderer {
    private static final Identifier TEXTURE = Identifier.parse("companion:textures/entity/paimon.png");
    private static final CompanionModel MODEL = new CompanionModel();

    private CompanionRenderer() { }

    public static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(CompanionRenderer::render);
        CompanionClient.LOGGER.info("Paimon imported model renderer registered.");
    }

    private static void render(LevelRenderContext context) {
        CompanionFlightController.RenderState state = CompanionFlightController.getRenderState();
        if (state == null) return;

        Vec3 cameraPosition = context.levelState().cameraRenderState.pos;
        Vec3 relative = state.position().subtract(cameraPosition);
        PoseStack poseStack = context.poseStack();
        poseStack.pushPose();
        poseStack.translate(relative.x, relative.y, relative.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.yaw()));
        // The imported Mimodel/Blockbench rig uses pixel coordinates (16 model units per block).
        // Convert pixels to Minecraft world units; larger values scatter the rig far beyond its pivot.
        poseStack.scale(0.0625F, 0.0625F, 0.0625F);

        MODEL.animate(state.age(), state.headYaw(), state.headPitch(), state.speed(),
                state.animation(), state.interactionProgress(), state.speaking());
        context.submitNodeCollector().submitModelPart(
                MODEL.root(), poseStack, RenderTypes.entityCutout(TEXTURE),
                LightCoordsUtil.FULL_BRIGHT, 0, null);
        poseStack.popPose();
    }
}
