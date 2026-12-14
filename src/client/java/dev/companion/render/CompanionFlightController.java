package dev.companion.render;

import dev.companion.config.CompanionConfig;
import dev.companion.interaction.CompanionInteractionController;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

/** Smooth world-space orbit. Player camera yaw is deliberately not used for placement. */
public final class CompanionFlightController {
    private static Vec3 position;
    private static Vec3 velocity = Vec3.ZERO;
    private static float bodyYaw;
    private static float headYaw;
    private static float headPitch;
    private static float age;
    private static float orbitAngle;
    private static float orbitRadius;
    private static float orbitHeight;
    private static float orbitDrift;
    private static float bobPhase;
    private static float speed;
    private static long ticks;
    private static long nextTargetTick;
    private static String dimension;
    private static boolean initialized;

    private CompanionFlightController() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(CompanionFlightController::tick);
    }

    private static void tick(Minecraft client) {
        if (!CompanionConfig.shouldShowCompanion() || client.player == null || client.level == null) {
            reset();
            return;
        }

        LocalPlayer player = client.player;
        ticks++;
        age += 1.0F;
        String currentDimension = client.level.dimension().toString();

        if (!initialized || position == null || !currentDimension.equals(dimension)) {
            dimension = currentDimension;
            chooseOrbitPoint();
            position = desiredPosition(player);
            velocity = Vec3.ZERO;
            bodyYaw = player.getYRot();
            initialized = true;
            return;
        }

        orbitAngle += orbitDrift;
        double playerDistance = Math.sqrt(position.distanceToSqr(player.position()));
        if (ticks >= nextTargetTick || playerDistance > 6.5D) {
            chooseOrbitPoint();
        }

        Vec3 target = desiredPosition(player);
        Vec3 offset = target.subtract(position);
        double distance = offset.length();
        if (distance > 9.0D) {
            position = target;
            velocity = Vec3.ZERO;
        } else {
            // A damped spring is much smoother than re-lerping toward a moving target each frame.
            double stiffness = distance > 3.5D ? 0.034D : 0.022D;
            Vec3 acceleration = offset.scale(stiffness).subtract(velocity.scale(0.24D));
            velocity = velocity.add(acceleration);
            double maxSpeed = distance > 3.5D ? 0.24D : 0.15D;
            double velocityLength = velocity.length();
            if (velocityLength > maxSpeed) velocity = velocity.scale(maxSpeed / velocityLength);
            position = position.add(velocity);
        }

        speed = (float) velocity.length();
        double horizontalSpeed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        Vec3 toPlayer = player.getEyePosition().subtract(position);
        double toPlayerHorizontal = Math.max(0.0001D, Math.sqrt(toPlayer.x * toPlayer.x + toPlayer.z * toPlayer.z));

        float movementYaw = horizontalSpeed > 0.006D
                ? (float) Math.toDegrees(Math.atan2(velocity.x, velocity.z))
                : (float) Math.toDegrees(Math.atan2(player.getX() - position.x, player.getZ() - position.z));
        bodyYaw = rotLerp(bodyYaw, movementYaw, horizontalSpeed > 0.006D ? 0.16F : 0.045F);

        float playerYaw = (float) Math.toDegrees(Math.atan2(toPlayer.x, toPlayer.z));
        float relativeHeadYaw = wrapDegrees(playerYaw - bodyYaw);
        headYaw = lerp(headYaw, clamp(relativeHeadYaw * 0.017453292F, -1.15F, 1.15F), 0.14F);
        float desiredPitch = (float) Math.atan2(-toPlayer.y, toPlayerHorizontal);
        headPitch = lerp(headPitch, clamp(desiredPitch, -0.58F, 0.62F), 0.10F);
    }

    private static void chooseOrbitPoint() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        // This angle exists in world space; moving the player's camera never rotates the orbit.
        orbitAngle = (float) random.nextDouble(-Math.PI, Math.PI);
        orbitDrift = (float) random.nextDouble(-0.006D, 0.006D);
        bobPhase = (float) random.nextDouble(0.0D, Math.PI * 2.0D);
        orbitRadius = (float) random.nextDouble(1.35D, 2.7D);
        orbitHeight = (float) random.nextDouble(0.55D, 0.95D);
        if (random.nextDouble() < 0.16D) {
            orbitRadius = (float) random.nextDouble(0.95D, 1.45D);
            orbitHeight = (float) random.nextDouble(0.78D, 1.10D);
        }
        nextTargetTick = ticks + random.nextLong(75L, 145L);
    }

    private static Vec3 desiredPosition(LocalPlayer player) {
        double x = Math.cos(orbitAngle) * orbitRadius;
        double z = Math.sin(orbitAngle) * orbitRadius;
        double bob = Math.sin(age * 0.085D + bobPhase) * 0.14D;
        double flutter = Math.sin(age * 0.17D + bobPhase) * 0.045D;

        Vec3 target = player.position().add(x + flutter, orbitHeight + bob, z);
        Vec3 travel = player.getDeltaMovement();
        double horizontalTravel = Math.sqrt(travel.x * travel.x + travel.z * travel.z);
        if (horizontalTravel > 0.015D) {
            target = target.add(travel.x / horizontalTravel * 0.45D, 0.0D,
                    travel.z / horizontalTravel * 0.45D);
        }
        return target;
    }

    private static void reset() {
        initialized = false;
        position = null;
        velocity = Vec3.ZERO;
        dimension = null;
        ticks = 0L;
        age = 0.0F;
        speed = 0.0F;
        headYaw = 0.0F;
        headPitch = 0.0F;
    }

    private static float lerp(float start, float end, float amount) {
        return start + (end - start) * amount;
    }

    private static float wrapDegrees(float value) {
        float result = value % 360.0F;
        if (result >= 180.0F) result -= 360.0F;
        if (result < -180.0F) result += 360.0F;
        return result;
    }

    private static float rotLerp(float start, float end, float amount) {
        return start + wrapDegrees(end - start) * amount;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public static RenderState getRenderState() {
        if (!initialized || position == null || !CompanionConfig.shouldShowCompanion()) return null;
        return new RenderState(position, bodyYaw, age, headYaw, headPitch, speed,
                CompanionInteractionController.getAnimation());
    }

    public record RenderState(Vec3 position, float yaw, float age,
                              float headYaw, float headPitch, float speed, String animation) { }
}
