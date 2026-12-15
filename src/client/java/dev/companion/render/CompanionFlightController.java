package dev.companion.render;

import dev.companion.config.CompanionConfig;
import dev.companion.interaction.CompanionInteractionController;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Autonomous, client-only companion flight.
 *
 * The companion chooses world-space waypoints independently from the player's
 * yaw, camera direction and movement vector. The player position is only used
 * as a soft leash so the companion does not disappear from the scene.
 */
public final class CompanionFlightController {
    private static final double TICK_NANOS = 50_000_000.0D;
    private static final double MAX_FLIGHT_SPEED = 0.060D;
    private static final double FOLLOW_DISTANCE = 7.0D;

    private static Vec3 position;
    private static Vec3 previousPosition;
    private static Vec3 velocity = Vec3.ZERO;
    private static Vec3 waypoint;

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

    private static int waypointTicks;
    private static boolean recoveringToPlayer;
    private static float idlePhase;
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
        Vec3 playerPosition = player.position();

        if (!initialized || position == null || !dimension.equals(activeDimension)) {
            initialize(player, dimension);
            return;
        }

        previousPosition = position;
        previousBodyYaw = bodyYaw;
        previousHeadYaw = headYaw;
        previousHeadPitch = headPitch;
        previousAge = age;
        previousMovementAmount = movementAmount;

        age += 1.0F;
        idlePhase += 0.017F;

        double distanceToPlayer = position.distanceTo(playerPosition);
        waypointTicks--;

        // A new destination is selected in world coordinates. Neither player
        // yaw nor camera yaw nor the player's motion is used for its direction.
        if (distanceToPlayer > 18.0D) {
            // A true teleport/dimension discontinuity: rejoin near the player once.
            position = chooseWaypoint(playerPosition);
            previousPosition = position;
            waypoint = chooseWaypoint(playerPosition);
            waypointTicks = ThreadLocalRandom.current().nextInt(210, 361);
            velocity = Vec3.ZERO;
            recoveringToPlayer = false;
        } else {
            if (distanceToPlayer > FOLLOW_DISTANCE && !recoveringToPlayer) {
                // Choose one stable recovery destination; do not orbit or re-roll
                // the target while the companion is travelling back.
                waypoint = chooseWaypoint(playerPosition);
                waypointTicks = 240;
                recoveringToPlayer = true;
            }

            if (recoveringToPlayer && distanceToPlayer < 5.0D) {
                recoveringToPlayer = false;
            }

            if (waypoint == null
                    || waypointTicks <= 0
                    || position.distanceTo(waypoint) < 0.48D) {
                waypoint = chooseWaypoint(playerPosition);
                waypointTicks = ThreadLocalRandom.current().nextInt(210, 361);
            }
        }

        // A critically damped, speed-limited steering controller makes turns
        // gentle. It approaches a chosen point instead of chasing a moving orbit.
        Vec3 displacement = waypoint.subtract(position);
        double distanceToWaypoint = displacement.length();
        Vec3 desiredVelocity = Vec3.ZERO;
        if (distanceToWaypoint > 0.001D) {
            double desiredSpeed = Math.min(MAX_FLIGHT_SPEED, distanceToWaypoint * 0.040D);
            desiredVelocity = displacement.scale(desiredSpeed / distanceToWaypoint);
        }

        velocity = velocity.scale(0.93D).add(desiredVelocity.scale(0.07D));

        // Stop tiny residual oscillations when hovering near a destination.
        if (distanceToWaypoint < 0.16D && velocity.length() < 0.018D) {
            velocity = velocity.scale(0.72D);
        }

        double currentSpeed = velocity.length();
        if (currentSpeed > MAX_FLIGHT_SPEED) {
            velocity = velocity.scale(MAX_FLIGHT_SPEED / currentSpeed);
        }
        position = position.add(velocity);

        // The body follows its own travel direction. When almost stationary it
        // keeps its heading instead of snapping toward the player every tick.
        double horizontalSpeed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        if (horizontalSpeed > 0.0035D) {
            float travelYaw = (float) Math.toDegrees(Math.atan2(-velocity.x, velocity.z));
            bodyYaw = rotLerp(bodyYaw, travelYaw, 0.075F + movementAmount * 0.035F);
        }

        float movementTarget = clamp((float) (velocity.length() / MAX_FLIGHT_SPEED), 0.0F, 1.0F);
        movementAmount = lerp(movementAmount, movementTarget, 0.10F);

        // The head can notice the player, but turns gently and independently
        // from the body. Small idle glances keep the expression from freezing.
        Vec3 toPlayer = player.getEyePosition().subtract(position).subtract(0.0D, 0.28D, 0.0D);
        double horizontalToPlayer = Math.max(0.0001D, Math.sqrt(toPlayer.x * toPlayer.x + toPlayer.z * toPlayer.z));
        float worldHeadYaw = (float) Math.toDegrees(Math.atan2(-toPlayer.x, toPlayer.z));
        float localHeadYaw = (float) Math.toRadians(wrapDegrees(bodyYaw - worldHeadYaw));
        float localHeadPitch = (float) Math.atan2(-toPlayer.y, horizontalToPlayer);

        float glance = (float) Math.sin(age * 0.012F + idlePhase) * 0.10F;
        headYaw = lerp(headYaw,
                clamp(localHeadYaw, -0.72F, 0.72F) + glance, 0.055F);
        headPitch = lerp(headPitch,
                clamp(localHeadPitch, -0.32F, 0.36F)
                        + (float) Math.sin(age * 0.009F) * 0.025F,
                0.045F);

        lastTickNanos = System.nanoTime();
    }

    private static void initialize(LocalPlayer player, String dimension) {
        activeDimension = dimension;
        age = 0.0F;
        previousAge = 0.0F;
        idlePhase = ThreadLocalRandom.current().nextFloat(0.0F, (float) (Math.PI * 2.0D));

        position = chooseWaypoint(player.position());
        previousPosition = position;
        waypoint = chooseWaypoint(player.position());
        waypointTicks = ThreadLocalRandom.current().nextInt(90, 171);
        recoveringToPlayer = false;
        velocity = Vec3.ZERO;

        bodyYaw = facePlayerYaw(player, position);
        previousBodyYaw = bodyYaw;
        headYaw = 0.0F;
        previousHeadYaw = 0.0F;
        headPitch = 0.0F;
        previousHeadPitch = 0.0F;
        movementAmount = 0.0F;
        previousMovementAmount = 0.0F;
        lastTickNanos = System.nanoTime();
        initialized = true;
    }

    private static Vec3 chooseWaypoint(Vec3 playerPosition) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double angle = random.nextDouble(0.0D, Math.PI * 2.0D);
        // Uniform distribution over a disk rather than a fixed orbit radius.
        double radius = 0.9D + Math.sqrt(random.nextDouble()) * 2.0D;
        double height = 1.18D + random.nextDouble(-0.22D, 0.42D);

        return playerPosition.add(
                Math.cos(angle) * radius,
                height,
                Math.sin(angle) * radius
        );
    }

    private static float facePlayerYaw(LocalPlayer player, Vec3 from) {
        double dx = player.getX() - from.x;
        double dz = player.getZ() - from.z;
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    private static void reset() {
        initialized = false;
        position = null;
        previousPosition = null;
        waypoint = null;
        velocity = Vec3.ZERO;
        activeDimension = null;
        waypointTicks = 0;
        recoveringToPlayer = false;
        lastTickNanos = 0L;
        age = 0.0F;
        previousAge = 0.0F;
        movementAmount = 0.0F;
        previousMovementAmount = 0.0F;
        headYaw = 0.0F;
        previousHeadYaw = 0.0F;
        headPitch = 0.0F;
        previousHeadPitch = 0.0F;
        idlePhase = 0.0F;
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
        // A subtle world-space hover drift makes a pause look like floating,
        // not like a frozen entity. This is independent of player movement.
        renderPosition = renderPosition.add(
                Math.sin(age * 0.021D) * 0.012D,
                Math.sin(age * 0.047D) * 0.025D,
                Math.cos(age * 0.019D) * 0.012D
        );
        float renderYaw = rotLerp(previousBodyYaw, bodyYaw, alpha);
        float renderHeadYaw = lerp(previousHeadYaw, headYaw, alpha);
        float renderHeadPitch = lerp(previousHeadPitch, headPitch, alpha);
        float renderAge = lerp(previousAge, age, alpha);
        float renderMovement = lerp(previousMovementAmount, movementAmount, alpha);

        return new RenderState(
                renderPosition, renderYaw, renderAge, renderHeadYaw, renderHeadPitch,
                renderMovement, CompanionInteractionController.getAnimation(),
                CompanionInteractionController.getAnimationProgress(),
                CompanionInteractionController.isSpeaking()
        );
    }

    public record RenderState(Vec3 position, float yaw, float age,
                              float headYaw, float headPitch, float speed,
                              String animation, float interactionProgress, boolean speaking) { }
}
