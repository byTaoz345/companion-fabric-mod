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
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - state.yaw()));
        // Mimodel coordinates are authored in pixels. At 0.052 scale the imported rig
        // is approximately two blocks tall and noticeably larger than the former model.
        poseStack.scale(0.052F, -0.052F, 0.052F);

        MODEL.animate(state.age(), state.headYaw(), state.headPitch(), state.speed(), state.animation(), state.interactionProgress());
        context.submitNodeCollector().submitModelPart(
                MODEL.root(), poseStack, RenderTypes.entityCutout(TEXTURE),
                LightCoordsUtil.FULL_BRIGHT, 0, null);
        poseStack.popPose();
    }
}
