package dev.companion.render;

import dev.companion.config.CompanionConfig;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class CompanionFlightController {
    private static Vec3 position;
    private static float yaw;
    private static float age;
    private static boolean initialized;

    private CompanionFlightController() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(CompanionFlightController::tick);
    }

    private static void tick(Minecraft client) {
        if (!CompanionConfig.shouldShowCompanion() || client.player == null || client.level == null) {
            initialized = false;
            position = null;
            return;
        }

        LocalPlayer player = client.player;
        age += 1.0F;

        double yawRadians = Math.toRadians(player.getYRot());
        Vec3 forward = new Vec3(-Math.sin(yawRadians), 0.0, Math.cos(yawRadians));
        Vec3 right = new Vec3(Math.cos(yawRadians), 0.0, Math.sin(yawRadians));

        Vec3 target = player.position()
                .add(forward.scale(-0.82))
                .add(right.scale(0.62))
                .add(0.0, 1.42 + Math.sin(age * 0.11) * 0.12, 0.0);

        if (!initialized || position == null || position.distanceToSqr(target) > 100.0) {
            position = target;
            yaw = player.getYRot();
            initialized = true;
            return;
        }

        position = new Vec3(
                lerp(position.x, target.x, 0.18),
                lerp(position.y, target.y, 0.18),
                lerp(position.z, target.z, 0.18)
        );
        yaw = rotLerp(yaw, player.getYRot(), 0.16F);
    }

    private static double lerp(double start, double end, double amount) {
        return start + (end - start) * amount;
    }

    private static float rotLerp(float start, float end, float amount) {
        float difference = (end - start) % 360.0F;
        if (difference >= 180.0F) {
            difference -= 360.0F;
        }
        if (difference < -180.0F) {
            difference += 360.0F;
        }
        return start + difference * amount;
    }

    public static RenderState getRenderState() {
        if (!initialized || position == null || !CompanionConfig.shouldShowCompanion()) {
            return null;
        }
        return new RenderState(position, yaw, age);
    }

    public record RenderState(Vec3 position, float yaw, float age) {
    }
}
