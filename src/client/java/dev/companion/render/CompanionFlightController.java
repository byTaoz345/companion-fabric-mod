package dev.companion.render;

import dev.companion.config.CompanionConfig;
import dev.companion.interaction.CompanionInteractionController;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

/** Smooth client-only flight with render-time interpolation and no camera-yaw dependency. */
public final class CompanionFlightController {
    private static final double TICK_NANOS = 50_000_000.0D;

    private static Vec3 position;
    private static Vec3 previousPosition;
    private static Vec3 velocity = Vec3.ZERO;
    private static float bodyYaw;
    private static float previousBodyYaw;
    private static float headYaw;
    private static float previousHeadYaw;
    private static float headPitch;
    private static float previousHeadPitch;
    private static float age;
    private static float previousAge;
    private static float movementAmount;
    private static float previousMovementAmount;
    private static float movementHeading;
    private static boolean movementHeadingInitialized;
    private static float wanderPhase;
    private static float bobPhase = 1.3F;
    private static long tickCounter;
    private static long lastTickNanos;
    private static String activeDimension;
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
        String dimension = client.level.dimension().toString();
        Vec3 playerMotion = player.getDeltaMovement();
        Vec3 horizontalMotion = new Vec3(playerMotion.x, 0.0D, playerMotion.z);
        double horizontalSpeed = horizontalMotion.length();

        if (!initialized || position == null || !dimension.equals(activeDimension)) {
            activeDimension = dimension;
            updateMovementHeading(horizontalMotion, true);
            movementAmount = clamp((float) (horizontalSpeed / 0.23D), 0.0F, 1.0F);
            age = 0.0F;
            wanderPhase = ThreadLocalRandom.current().nextFloat(0.0F, (float) (Math.PI * 2.0D));
            bobPhase = ThreadLocalRandom.current().nextFloat(0.4F, 5.8F);
            position = desiredPosition(player, playerMotion);
            previousPosition = position;
            velocity = Vec3.ZERO;
            bodyYaw = yawTowardPlayer(player);
            headYaw = 0.0F;
            headPitch = 0.0F;
            previousBodyYaw = bodyYaw;
            previousHeadYaw = headYaw;
            previousHeadPitch = headPitch;
            previousAge = age;
            previousMovementAmount = movementAmount;
            lastTickNanos = System.nanoTime();
            tickCounter = 0L;
            initialized = true;
            return;
        }

        // Save tick state for smooth frame interpolation.
        previousPosition = position;
        previousBodyYaw = bodyYaw;
        previousHeadYaw = headYaw;
        previousHeadPitch = headPitch;
        previousAge = age;
        previousMovementAmount = movementAmount;

        tickCounter++;
        age += 1.0F;
        updateMovementHeading(horizontalMotion, false);

        float movementTarget = clamp((float) (horizontalSpeed / 0.23D), 0.0F, 1.0F);
        movementAmount = lerp(movementAmount, movementTarget, 0.16F);

        // A deterministic, slowly changing orbit prevents abrupt random target jumps.
        wanderPhase += 0.0032F + movementAmount * 0.0012F;
        Vec3 target = desiredPosition(player, playerMotion);
        Vec3 displacement = target.subtract(position);
        double distance = displacement.length();

        if (distance > 18.0D) {
            // Only a teleport/dimension discontinuity is allowed to snap.
            position = target;
            previousPosition = target;
            velocity = Vec3.ZERO;
        } else {
            double stiffness = distance > 5.0D ? 0.105D : 0.072D;
            velocity = velocity.scale(0.82D).add(displacement.scale(stiffness));
            double maxSpeed = distance > 5.0D ? 0.56D : 0.38D;
            double currentSpeed = velocity.length();
            if (currentSpeed > maxSpeed) velocity = velocity.scale(maxSpeed / currentSpeed);
            position = position.add(velocity);
        }

        double horizontalVelocity = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        // Minecraft yaw is positive toward -X; the model itself faces local +Z.
        float targetBodyYaw = horizontalVelocity > 0.006D
                ? (float) Math.toDegrees(Math.atan2(-velocity.x, velocity.z))
                : yawTowardPlayer(player);
        bodyYaw = rotLerp(bodyYaw, targetBodyYaw, horizontalVelocity > 0.006D ? 0.18F : 0.045F);

        Vec3 toPlayer = player.getEyePosition().subtract(position).subtract(0.0D, 0.35D, 0.0D);
        double horizontalToPlayer = Math.max(0.0001D, Math.sqrt(toPlayer.x * toPlayer.x + toPlayer.z * toPlayer.z));
        float worldHeadYaw = (float) Math.toDegrees(Math.atan2(-toPlayer.x, toPlayer.z));
        // Root rotation is -bodyYaw, so head rotation is the remaining world-space delta.
        float localHeadYaw = (float) Math.toRadians(wrapDegrees(bodyYaw - worldHeadYaw));
        float localHeadPitch = (float) Math.atan2(-toPlayer.y, horizontalToPlayer);
        headYaw = lerp(headYaw, clamp(localHeadYaw, -1.15F, 1.15F), 0.14F);
        headPitch = lerp(headPitch, clamp(localHeadPitch, -0.58F, 0.62F), 0.10F);

        lastTickNanos = System.nanoTime();
    }

    private static void updateMovementHeading(Vec3 motion, boolean initial) {
        double speed = motion.length();
        if (speed < 0.025D) {
            if (!movementHeadingInitialized) {
                movementHeading = 0.0F;
                movementHeadingInitialized = true;
            }
            return;
        }
        float target = (float) Math.atan2(-motion.x, motion.z);
        if (!movementHeadingInitialized || initial) {
            movementHeading = target;
            movementHeadingInitialized = true;
            return;
        }
        float difference = wrapRadians(target - movementHeading);
        movementHeading += difference * (speed > 0.20D ? 0.22F : 0.15F);
    }

    private static Vec3 desiredPosition(LocalPlayer player, Vec3 playerMotion) {
        Vec3 lead = new Vec3(playerMotion.x, playerMotion.y * 0.75D, playerMotion.z).scale(2.1D);
        Vec3 areaCenter = player.position().add(lead);

        double orbit = movementHeading + Math.PI * 0.5D
                + Math.sin(age * 0.0045D + wanderPhase) * 0.72D + wanderPhase;
        double radius = 1.28D + Math.sin(age * 0.0055D + bobPhase) * 0.25D
                + Math.sin(wanderPhase * 0.55D) * 0.14D;
        double offsetX = -Math.sin(orbit) * radius;
        double offsetZ = Math.cos(orbit) * radius;
        double bob = Math.sin(age * 0.050D + bobPhase) * 0.13D;
        double flutter = Math.sin(age * 0.12D + bobPhase) * 0.045D;
        double altitude = 1.32D + Math.sin(age * 0.0027D + bobPhase) * 0.10D;
        return areaCenter.add(offsetX + flutter, altitude + bob, offsetZ);
    }

    private static float yawTowardPlayer(LocalPlayer player) {
        if (position == null) return player.getYRot();
        double dx = player.getX() - position.x;
        double dz = player.getZ() + 0.35D - position.z;
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    private static void reset() {
        initialized = false;
        position = null;
        previousPosition = null;
        velocity = Vec3.ZERO;
        activeDimension = null;
        tickCounter = 0L;
        lastTickNanos = 0L;
        age = 0.0F;
        previousAge = 0.0F;
        movementAmount = 0.0F;
        previousMovementAmount = 0.0F;
        headYaw = 0.0F;
        previousHeadYaw = 0.0F;
        headPitch = 0.0F;
        previousHeadPitch = 0.0F;
        movementHeadingInitialized = false;
        wanderPhase = 0.0F;
    }

    private static float lerp(float start, float end, float amount) {
        return start + (end - start) * amount;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float wrapDegrees(float value) {
        float result = value % 360.0F;
        if (result >= 180.0F) result -= 360.0F;
        if (result < -180.0F) result += 360.0F;
        return result;
    }

    private static float wrapRadians(float angle) {
        while (angle >= Math.PI) angle -= (float) (Math.PI * 2.0D);
        while (angle < -Math.PI) angle += (float) (Math.PI * 2.0D);
        return angle;
    }

    private static float rotLerp(float start, float end, float amount) {
        return start + wrapDegrees(end - start) * amount;
    }

    public static RenderState getRenderState() {
        if (!initialized || position == null || previousPosition == null || !CompanionConfig.shouldShowCompanion()) {
            return null;
        }

        double elapsed = lastTickNanos == 0L ? 1.0D : (System.nanoTime() - lastTickNanos) / TICK_NANOS;
        float alpha = clamp((float) elapsed, 0.0F, 1.0F);
        Vec3 renderPosition = previousPosition.scale(1.0D - alpha).add(position.scale(alpha));
        float renderYaw = rotLerp(previousBodyYaw, bodyYaw, alpha);
        float renderHeadYaw = lerp(previousHeadYaw, headYaw, alpha);
        float renderHeadPitch = lerp(previousHeadPitch, headPitch, alpha);
        float renderAge = lerp(previousAge, age, alpha);
        float renderMovement = lerp(previousMovementAmount, movementAmount, alpha);
        return new RenderState(renderPosition, renderYaw, renderAge, renderHeadYaw, renderHeadPitch,
                renderMovement, CompanionInteractionController.getAnimation(),
                CompanionInteractionController.getAnimationProgress(),
                CompanionInteractionController.isSpeaking());
    }

    public record RenderState(Vec3 position, float yaw, float age,
                              float headYaw, float headPitch, float speed,
                              String animation, float interactionProgress, boolean speaking) { }
}
