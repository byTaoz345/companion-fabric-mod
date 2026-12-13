package dev.companion.render;

import dev.companion.config.CompanionConfig;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Smooth client-only Paimon movement.
 * Paimon wanders inside a small, continuous area around the player instead of
 * being locked to a fixed shoulder point. Tick positions are interpolated at
 * render time so the motion remains smooth above 20 FPS.
 */
public final class CompanionFlightController {
    private static final double TICK_NANOS = 50_000_000.0D;

    private static Vec3 position;
    private static Vec3 previousPosition;
    private static Vec3 flightVelocity = Vec3.ZERO;
    private static float yaw;
    private static float previousYaw;
    private static float age;
    private static float previousAge;
    private static float movementAmount;
    private static float previousMovementAmount;
    private static float movementHeading;
    private static boolean movementHeadingInitialized;
    private static float wanderPhase;
    private static float bobPhase;
    private static long tickCounter;
    private static long lastTickNanos;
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
        String dimension = client.level.dimension().toString();
        Vec3 playerMotion = player.getDeltaMovement();
        Vec3 horizontalMotion = new Vec3(playerMotion.x, 0.0D, playerMotion.z);
        double horizontalSpeed = horizontalMotion.length();

        if (!initialized || position == null || !dimension.equals(activeDimension)) {
            activeDimension = dimension;
            updateMovementHeading(horizontalMotion, true);
            movementAmount = clamp((float) (horizontalSpeed / 0.23D), 0.0F, 1.0F);
            age = 0.0F;
            wanderPhase = 0.0F;
            bobPhase = 1.3F;
            position = desiredPosition(player, playerMotion);
            previousPosition = position;
            flightVelocity = Vec3.ZERO;
            lookAtPlayer(player);
            previousYaw = yaw;
            previousAge = age;
            previousMovementAmount = movementAmount;
            lastTickNanos = System.nanoTime();
            initialized = true;
            return;
        }

        // Preserve the previous tick state for frame interpolation.
        previousPosition = position;
        previousYaw = yaw;
        previousAge = age;
        previousMovementAmount = movementAmount;

        tickCounter++;
        age += 1.0F;
        updateMovementHeading(horizontalMotion, false);

        float movementTarget = clamp((float) (horizontalSpeed / 0.23D), 0.0F, 1.0F);
        movementAmount = lerp(movementAmount, movementTarget, 0.16F);

        // A slow, deterministic drift keeps Paimon moving within the surrounding
        // area. No random point is selected, so the target never abruptly jumps.
        wanderPhase += 0.0032F + movementAmount * 0.0012F;
        Vec3 target = desiredPosition(player, playerMotion);
        Vec3 displacement = target.subtract(position);
        double distance = displacement.length();

        if (distance > 18.0D) {
            // A genuine teleport or dimension transition is the only snap case.
            position = target;
            previousPosition = target;
            flightVelocity = Vec3.ZERO;
        } else {
            // Damped spring: strong enough to keep up with sprinting, but with
            // no hard per-tick target snapping or oscillating random offsets.
            double stiffness = distance > 5.0D ? 0.20D : 0.125D;
            flightVelocity = flightVelocity.scale(0.70D).add(displacement.scale(stiffness));
            double maxSpeed = distance > 5.0D ? 1.05D : 0.78D;
            double speed = flightVelocity.length();
            if (speed > maxSpeed) {
                flightVelocity = flightVelocity.scale(maxSpeed / speed);
            }
            position = position.add(flightVelocity);
        }

        lookAtPlayer(player);
        if (tickCounter >= interactionEndsAt) {
            interaction = "idle";
        }
        lastTickNanos = System.nanoTime();
    }

    private static void updateMovementHeading(Vec3 horizontalMotion, boolean initial) {
        double speed = horizontalMotion.length();
        if (speed < 0.025D) {
            if (!movementHeadingInitialized) {
                movementHeading = 0.0F;
                movementHeadingInitialized = true;
            }
            return;
        }

        float targetHeading = (float) Math.atan2(-horizontalMotion.x, horizontalMotion.z);
        if (!movementHeadingInitialized || initial) {
            movementHeading = targetHeading;
            movementHeadingInitialized = true;
            return;
        }

        float difference = wrapRadians(targetHeading - movementHeading);
        // Smoothly turn the local movement frame; camera yaw is never consulted.
        float response = speed > 0.20D ? 0.22F : 0.15F;
        movementHeading += difference * response;
    }

    private static Vec3 desiredPosition(LocalPlayer player, Vec3 playerMotion) {
        // Predict just a little into the player's movement so Paimon does not trail
        // behind during a sprint. The goal still stays inside a compact local area.
        Vec3 lead = new Vec3(playerMotion.x, playerMotion.y * 0.75D, playerMotion.z).scale(2.1D);
        Vec3 areaCenter = player.position().add(lead);

        double orbit = movementHeading + Math.PI * 0.5D
                + Math.sin(age * 0.0045D + wanderPhase) * 0.58D
                + wanderPhase;
        double radius = 1.15D + Math.sin(age * 0.006D + bobPhase) * 0.16D;
        double offsetX = -Math.sin(orbit) * radius;
        double offsetZ = Math.cos(orbit) * radius;
        double bob = Math.sin(age * 0.055D + bobPhase) * 0.09D;

        return areaCenter.add(offsetX, 1.25D + bob, offsetZ);
    }

    private static void lookAtPlayer(LocalPlayer player) {
        double dx = player.getX() - position.x;
        double dz = player.getZ() + 0.35D - position.z;
        float targetYaw = (float) Math.toDegrees(Math.atan2(dx, dz));
        yaw = rotLerp(yaw, targetYaw, 0.12F);
    }

    public static void triggerInteraction(String action) {
        interaction = action;
        interactionStartedAt = tickCounter;
        interactionEndsAt = tickCounter + 48L;
    }

    private static void reset() {
        initialized = false;
        position = null;
        previousPosition = null;
        flightVelocity = Vec3.ZERO;
        activeDimension = null;
        tickCounter = 0L;
        lastTickNanos = 0L;
        age = 0.0F;
        previousAge = 0.0F;
        movementAmount = 0.0F;
        previousMovementAmount = 0.0F;
        interaction = "idle";
        interactionStartedAt = 0L;
        interactionEndsAt = 0L;
        movementHeadingInitialized = false;
        wanderPhase = 0.0F;
    }

    private static float lerp(float start, float end, float amount) {
        return start + (end - start) * amount;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float wrapRadians(float angle) {
        while (angle >= Math.PI) angle -= (float) (Math.PI * 2.0D);
        while (angle < -Math.PI) angle += (float) (Math.PI * 2.0D);
        return angle;
    }

    private static float rotLerp(float start, float end, float amount) {
        float difference = (end - start) % 360.0F;
        if (difference >= 180.0F) difference -= 360.0F;
        if (difference < -180.0F) difference += 360.0F;
        return start + difference * amount;
    }

    public static RenderState getRenderState() {
        if (!initialized || position == null || previousPosition == null || !CompanionConfig.shouldShowCompanion()) {
            return null;
        }

        double elapsed = lastTickNanos == 0L ? 1.0D
                : (System.nanoTime() - lastTickNanos) / TICK_NANOS;
        float alpha = clamp((float) elapsed, 0.0F, 1.0F);

        Vec3 renderPosition = previousPosition.scale(1.0D - alpha).add(position.scale(alpha));
        float renderYaw = rotLerp(previousYaw, yaw, alpha);
        float renderAge = lerp(previousAge, age, alpha);
        float renderMovement = lerp(previousMovementAmount, movementAmount, alpha);
        float progress = interactionEndsAt <= interactionStartedAt ? 1.0F
                : (float) (tickCounter - interactionStartedAt + alpha)
                / (float) (interactionEndsAt - interactionStartedAt);
        progress = clamp(progress, 0.0F, 1.0F);

        return new RenderState(renderPosition, renderYaw, renderAge, interaction, progress, renderMovement);
    }

    public record RenderState(Vec3 position, float yaw, float age,
                              String interaction, float interactionProgress, float movementAmount) {
    }
}
