package dev.companion.render;

import dev.companion.config.CompanionConfig;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Client-side follower controller. The orbit is driven by actual player movement,
 * not camera yaw, and the follower uses a damped spring to avoid abrupt corrections.
 */
public final class CompanionFlightController {
    private static Vec3 position;
    private static Vec3 flightVelocity = Vec3.ZERO;
    private static float yaw;
    private static float age;
    private static float movementHeading;
    private static boolean movementHeadingInitialized;
    private static float orbitAngle;
    private static float orbitRadius;
    private static float targetOrbitRadius;
    private static float orbitHeight;
    private static float targetOrbitHeight;
    private static float orbitDrift;
    private static float bobPhase;
    private static long tickCounter;
    private static long nextTargetTick;
    private static String activeDimension;
    private static String interaction = "idle";
    private static long interactionStartedAt;
    private static long interactionEndsAt;
    private static boolean initialized;

    private CompanionFlightController() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(CompanionFlightController::tick);
    }

    private static void tick(Minecraft client) {
        if (!CompanionConfig.shouldShowCompanion() || client.player == null || client.level == null) {
            reset();
            return;
        }

        LocalPlayer player = client.player;
        tickCounter++;
        age += 1.0F;
        String dimension = client.level.dimension().toString();

        if (!initialized || position == null || !dimension.equals(activeDimension)) {
            activeDimension = dimension;
            updateMovementHeading(player, true);
            chooseOrbitPoint(true);
            position = desiredPosition(player);
            flightVelocity = Vec3.ZERO;
            lookAtPlayer(player);
            initialized = true;
            return;
        }

        updateMovementHeading(player, false);
        orbitAngle += orbitDrift;
        if (tickCounter >= nextTargetTick) {
            chooseOrbitPoint(false);
        }

        // Ease changes to the orbit instead of suddenly selecting a new position.
        orbitRadius = (float) lerp(orbitRadius, targetOrbitRadius, 0.012D);
        orbitHeight = (float) lerp(orbitHeight, targetOrbitHeight, 0.012D);

        Vec3 target = desiredPosition(player);
        Vec3 displacement = target.subtract(position);
        double distance = displacement.length();

        // Only snap after a dimension/respawn-sized discontinuity. Normal movement
        // is handled by a damped spring with a capped speed.
        if (distance > 14.0D) {
            position = target;
            flightVelocity = Vec3.ZERO;
        } else {
            double spring = distance > 4.0D ? 0.075D : 0.042D;
            flightVelocity = flightVelocity.scale(0.76D).add(displacement.scale(spring));
            double speed = flightVelocity.length();
            if (speed > 0.38D) {
                flightVelocity = flightVelocity.scale(0.38D / speed);
            }
            position = position.add(flightVelocity);
        }

        lookAtPlayer(player);
        if (tickCounter >= interactionEndsAt) {
            interaction = "idle";
        }
    }

    private static void updateMovementHeading(LocalPlayer player, boolean initial) {
        Vec3 motion = player.getDeltaMovement();
        double horizontalSpeed = Math.sqrt(motion.x * motion.x + motion.z * motion.z);

        // The view direction is deliberately not used. When stationary, keep the
        // last direction in which the player actually moved.
        if (horizontalSpeed > 0.055D) {
            float targetHeading = (float) Math.atan2(-motion.x, motion.z);
            if (!movementHeadingInitialized || initial) {
                movementHeading = targetHeading;
                movementHeadingInitialized = true;
            } else {
                float difference = wrapRadians(targetHeading - movementHeading);
                float response = (float) Math.max(0.045D, Math.min(0.18D, horizontalSpeed * 0.8D));
                movementHeading += difference * response;
            }
        } else if (!movementHeadingInitialized) {
            // A stable world-space default avoids inheriting the camera's yaw at spawn.
            movementHeading = 0.0F;
            movementHeadingInitialized = true;
        }
    }

    private static void chooseOrbitPoint(boolean initial) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        if (initial) {
            orbitAngle = (float) random.nextDouble(-Math.PI, Math.PI);
            orbitDrift = (float) random.nextDouble(-0.0018D, 0.0018D);
            bobPhase = (float) random.nextDouble(0.0D, Math.PI * 2.0D);
            orbitRadius = targetOrbitRadius = (float) random.nextDouble(0.95D, 1.35D);
            orbitHeight = targetOrbitHeight = (float) random.nextDouble(0.68D, 0.90D);
        } else {
            targetOrbitRadius = (float) random.nextDouble(0.90D, 1.45D);
            targetOrbitHeight = (float) random.nextDouble(0.62D, 0.95D);
            orbitDrift = (float) random.nextDouble(-0.0015D, 0.0015D);
        }
        nextTargetTick = tickCounter + random.nextLong(initial ? 220L : 280L, initial ? 360L : 520L);
    }

    private static Vec3 desiredPosition(LocalPlayer player) {
        double angle = movementHeading + orbitAngle;
        double offsetX = -Math.sin(angle) * orbitRadius;
        double offsetZ = Math.cos(angle) * orbitRadius;
        double bob = Math.sin(age * 0.075D + bobPhase) * 0.12D;
        double flutter = Math.sin(age * 0.035D + bobPhase) * 0.055D;
        return player.position().add(offsetX, orbitHeight + bob, offsetZ + flutter);
    }

    private static void lookAtPlayer(LocalPlayer player) {
        double lookX = player.getX() - position.x;
        double lookZ = player.getZ() + 0.35D - position.z;
        float lookYaw = (float) Math.toDegrees(Math.atan2(lookX, lookZ));
        yaw = rotLerp(yaw, lookYaw, 0.10F);
    }

    public static void triggerInteraction(String action) {
        interaction = action;
        interactionStartedAt = tickCounter;
        interactionEndsAt = tickCounter + 48L;
    }

    private static void reset() {
        initialized = false;
        position = null;
        flightVelocity = Vec3.ZERO;
        activeDimension = null;
        tickCounter = 0L;
        age = 0.0F;
        interaction = "idle";
        interactionStartedAt = 0L;
        interactionEndsAt = 0L;
        movementHeadingInitialized = false;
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

    private static float wrapRadians(float angle) {
        while (angle >= Math.PI) angle -= (float) (Math.PI * 2.0D);
        while (angle < -Math.PI) angle += (float) (Math.PI * 2.0D);
        return angle;
    }

    public static RenderState getRenderState() {
        if (!initialized || position == null || !CompanionConfig.shouldShowCompanion()) {
            return null;
        }
        float progress = interactionEndsAt <= interactionStartedAt ? 1.0F
                : (float) (tickCounter - interactionStartedAt) / (float) (interactionEndsAt - interactionStartedAt);
        progress = Math.max(0.0F, Math.min(1.0F, progress));
        return new RenderState(position, yaw, age, interaction, progress);
    }

    public record RenderState(Vec3 position, float yaw, float age, String interaction, float interactionProgress) {
    }
}
