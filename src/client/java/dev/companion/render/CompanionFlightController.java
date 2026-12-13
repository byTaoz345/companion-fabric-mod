package dev.companion.render;

import dev.companion.config.CompanionConfig;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

public final class CompanionFlightController {
    private static Vec3 position;
    private static float yaw;
    private static float age;
    private static float orbitAngle;
    private static float orbitRadius;
    private static float orbitHeight;
    private static float orbitDrift;
    private static float bobPhase;
    private static long tickCounter;
    private static long nextTargetTick;
    private static String activeDimension;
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
            chooseOrbitPoint(false);
            position = desiredPosition(player);
            yaw = player.getYRot();
            initialized = true;
            return;
        }

        orbitAngle += orbitDrift;
        double distanceFromPlayer = Math.sqrt(position.distanceToSqr(player.position()));
        if (tickCounter >= nextTargetTick || distanceFromPlayer > 6.5D) {
            chooseOrbitPoint(false);
        }

        Vec3 target = desiredPosition(player);
        double distanceToTarget = Math.sqrt(position.distanceToSqr(target));
        double smoothing = distanceToTarget > 2.4D ? 0.17D : 0.105D;
        if (distanceToTarget > 5.0D) {
            smoothing = 0.22D;
        }

        position = new Vec3(
                lerp(position.x, target.x, smoothing),
                lerp(position.y, target.y, smoothing),
                lerp(position.z, target.z, smoothing)
        );

        double lookX = player.getX() - position.x;
        double lookZ = player.getZ() - position.z;
        float lookYaw = (float) Math.toDegrees(Math.atan2(lookX, lookZ));
        yaw = rotLerp(yaw, lookYaw, 0.13F);
    }

    private static void chooseOrbitPoint(boolean initial) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        orbitAngle = (float) random.nextDouble(-Math.PI, Math.PI);
        orbitDrift = (float) random.nextDouble(-0.0045D, 0.0045D);
        bobPhase = (float) random.nextDouble(0.0D, Math.PI * 2.0D);

        if (random.nextDouble() < 0.18D) {
            orbitRadius = (float) random.nextDouble(1.0D, 1.55D);
            orbitHeight = (float) random.nextDouble(1.85D, 2.45D);
        } else {
            orbitRadius = (float) random.nextDouble(1.45D, 2.8D);
            orbitHeight = (float) random.nextDouble(1.2D, 2.25D);
        }

        nextTargetTick = tickCounter + random.nextLong(62L, 128L);
    }

    private static Vec3 desiredPosition(LocalPlayer player) {
        double playerYaw = Math.toRadians(player.getYRot());
        double angle = playerYaw + orbitAngle;
        double offsetX = -Math.sin(angle) * orbitRadius;
        double offsetZ = Math.cos(angle) * orbitRadius;
        double bob = Math.sin(age * 0.105D + bobPhase) * 0.16D;
        double flutter = Math.sin(age * 0.047D + bobPhase) * 0.08D;

        return player.position().add(offsetX, orbitHeight + bob, offsetZ + flutter);
    }

    private static void reset() {
        initialized = false;
        position = null;
        activeDimension = null;
        tickCounter = 0L;
        age = 0.0F;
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
