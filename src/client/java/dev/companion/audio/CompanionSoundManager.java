package dev.companion.audio;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayDeque;
import java.util.Deque;

/** Short note-block chirps form a tiny retro/8-bit voice signature for Paimon's lines. */
public final class CompanionSoundManager {
    private record Note(float pitch, int delay) { }
    private static final Deque<Note> QUEUE = new ArrayDeque<>();
    private static long tick;
    private static long nextNoteTick;

    private CompanionSoundManager() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            tick++;
            if (!QUEUE.isEmpty() && tick >= nextNoteTick) {
                Note note = QUEUE.removeFirst();
                if (client.player != null) {
                    client.getSoundManager().play(SimpleSoundInstance.forUI(
                            SoundEvents.NOTE_BLOCK_BIT.value(), note.pitch()));
                }
                nextNoteTick = tick + Math.max(1, note.delay());
            }
        });
    }

    public static void playVoice(String category) {
        QUEUE.clear();
        float[] pattern = pattern(category == null ? "default" : category);
        for (float pitch : pattern) {
            QUEUE.addLast(new Note(pitch, 2));
        }
        nextNoteTick = tick;
    }

    public static void playUiClick() {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            client.getSoundManager().play(SimpleSoundInstance.forUI(
                    SoundEvents.NOTE_BLOCK_BIT.value(), 1.35F));
        }
    }

    private static float[] pattern(String category) {
        return switch (category) {
            case "pet", "hug", "interaction_pet" -> new float[]{1.12F, 1.34F, 1.58F, 1.42F};
            case "boop", "interaction_boop" -> new float[]{0.82F, 1.38F};
            case "hit", "damage" -> new float[]{0.62F, 0.48F, 0.72F};
            case "bored", "gui_close" -> new float[]{0.84F, 0.72F, 0.92F};
            case "wave", "gui_open", "interaction_wave" -> new float[]{1.0F, 1.22F, 1.48F};
            case "dance", "spin", "interaction_dance", "interaction_spin" -> new float[]{1.18F, 1.48F, 1.68F, 1.34F, 1.58F};
            default -> new float[]{0.92F, 1.14F, 1.32F};
        };
    }
}
