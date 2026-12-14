package dev.companion.interaction;

import dev.companion.audio.CompanionSoundManager;
import dev.companion.config.CompanionConfig;
import dev.companion.dialog.DialogueManager;
import dev.companion.render.CompanionFlightController;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

/** Local entity-like interactions. No server entity or custom packet is created. */
public final class CompanionInteractionController {
    private static String animation = "IDLE";
    private static long animationUntil;
    private static long ticks;
    private static long nextAutonomousTick;
    private static long lastHitTick = -100L;
    private static Object lastScreen;

    private CompanionInteractionController() { }

    public static void register() {
        ClientPreAttackCallback.EVENT.register(CompanionInteractionController::onAttack);
        UseBlockCallback.EVENT.register(CompanionInteractionController::onUseBlock);
        UseItemCallback.EVENT.register(CompanionInteractionController::onUseItem);
        ClientTickEvents.END_CLIENT_TICK.register(CompanionInteractionController::tick);
    }

    private static boolean onAttack(Minecraft client, LocalPlayer player, int clickCount) {
        Vec3 occluder = client.hitResult instanceof BlockHitResult blockHit ? blockHit.getLocation() : null;
        if (!CompanionConfig.shouldShowCompanion() || !isLookingAtCompanion(player, occluder)) return false;
        if (ticks - lastHitTick > 8L) {
            lastHitTick = ticks;
            perform("HURT", "hit", 42);
        }
        return true;
    }

    private static InteractionResult onUseBlock(net.minecraft.world.entity.player.Player player,
                                                  net.minecraft.world.level.Level level,
                                                  net.minecraft.world.InteractionHand hand,
                                                  BlockHitResult hit) {
        Minecraft client = Minecraft.getInstance();
        if (player != client.player || !CompanionConfig.shouldShowCompanion()) return InteractionResult.PASS;
        if (isLookingAtCompanion(client.player, hit.getLocation())) {
            perform("PET", "pet", 58);
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    private static InteractionResult onUseItem(net.minecraft.world.entity.player.Player player,
                                                 net.minecraft.world.level.Level level,
                                                 net.minecraft.world.InteractionHand hand) {
        Minecraft client = Minecraft.getInstance();
        if (player != client.player || !CompanionConfig.shouldShowCompanion()) return InteractionResult.PASS;
        Vec3 occluder = client.hitResult instanceof BlockHitResult blockHit ? blockHit.getLocation() : null;
        if (isLookingAtCompanion(client.player, occluder)) {
            perform("PET", "pet", 58);
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    private static boolean isLookingAtCompanion(LocalPlayer player, Vec3 occluder) {
        if (player == null) return false;
        CompanionFlightController.RenderState state = CompanionFlightController.getRenderState();
        if (state == null) return false;

        Vec3 eye = player.getEyePosition();
        Vec3 view = player.getViewVector(1.0F).normalize();
        Vec3 center = state.position().add(0.0D, 0.98D, 0.0D);
        Vec3 toCenter = center.subtract(eye);
        double along = toCenter.dot(view);
        if (along < 0.0D || along > 5.2D) return false;
        if (occluder != null && along > eye.distanceTo(occluder) + 0.02D) return false;
        Vec3 closest = eye.add(view.scale(along));
        return closest.distanceToSqr(center) <= 0.88D * 0.88D;
    }

    public static void perform(String animationName, String phraseCategory, int durationTicks) {
        animation = animationName;
        animationUntil = ticks + durationTicks;
        if (phraseCategory != null && !phraseCategory.isBlank()) DialogueManager.sayNow(phraseCategory);
        else CompanionSoundManager.playUiClick();
    }

    private static void tick(Minecraft client) {
        ticks++;
        if (!CompanionConfig.shouldShowCompanion() || client.player == null || client.level == null) {
            lastScreen = client.screen;
            return;
        }

        Object currentScreen = client.screen;
        if (currentScreen != lastScreen) {
            if (currentScreen != null) {
                CompanionSoundManager.playUiClick();
                DialogueManager.say("gui_open", false);
            } else if (lastScreen != null) {
                CompanionSoundManager.playUiClick();
                DialogueManager.say("gui_close", false);
            }
            lastScreen = currentScreen;
        }

        if (nextAutonomousTick == 0L) {
            nextAutonomousTick = ticks + ThreadLocalRandom.current().nextLong(2_200L, 3_900L);
        }
        if (ticks >= nextAutonomousTick && client.screen == null && ticks >= animationUntil) {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            switch (random.nextInt(4)) {
                case 0 -> perform("BORED", "bored", 105);
                case 1 -> perform("WAVE", "wave", 82);
                case 2 -> perform("DANCE", "dance", 135);
                default -> perform("SPIN", "spin", 95);
            }
            nextAutonomousTick = ticks + random.nextLong(2_200L, 3_900L);
        }
    }

    public static String getAnimation() {
        return ticks <= animationUntil ? animation : "IDLE";
    }
}
