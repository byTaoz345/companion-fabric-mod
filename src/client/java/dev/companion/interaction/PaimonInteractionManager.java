package dev.companion.interaction;

import dev.companion.config.CompanionConfig;
import dev.companion.dialog.DialogueManager;
import dev.companion.render.CompanionFlightController;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

public final class PaimonInteractionManager {
    private static final float[] EMPTY = new float[0];
    private static float[] cue = EMPTY;
    private static int cueIndex;
    private static long nextCueTick;

    private PaimonInteractionManager() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(PaimonInteractionManager::tick);
    }

    public static void perform(String action) {
        if (!CompanionConfig.isEnabled()) {
            DialogueManager.showSystemMessage("Спочатку поклич Паймон командою /paimon toggle.");
            return;
        }

        String animation;
        String phrase;
        float[] notes;
        switch (action) {
            case "pet" -> {
                animation = "pet";
                phrase = "interaction_pet";
                notes = new float[]{1.05F, 1.32F, 1.52F};
            }
            case "boop" -> {
                animation = "boop";
                phrase = "interaction_boop";
                notes = new float[]{0.82F, 1.38F};
            }
            case "wave" -> {
                animation = "wave";
                phrase = "interaction_wave";
                notes = new float[]{1.22F, 1.48F, 1.30F};
            }
            case "dance" -> {
                animation = "dance";
                phrase = "interaction_dance";
                notes = new float[]{1.00F, 1.25F, 1.50F, 1.25F};
            }
            case "hug" -> {
                animation = "hug";
                phrase = "interaction_hug";
                notes = new float[]{1.10F, 1.38F, 1.62F};
            }
            case "spin" -> {
                animation = "spin";
                phrase = "interaction_spin";
                notes = new float[]{1.45F, 1.20F, 1.55F};
            }
            default -> {
                DialogueManager.showSystemMessage("Не знаю такої дії. Використай /paimon menu.");
                return;
            }
        }

        CompanionFlightController.triggerInteraction(animation);
        DialogueManager.sayForced(phrase);
        playCue(notes);
    }

    public static void showMenu() {
        DialogueManager.showSystemMessage("Меню Паймон: /paimon pet | boop | wave | dance | hug | spin. "
                + "Команда /paimon help показує підказку.");
        playCue(new float[]{1.15F, 1.42F, 1.62F});
    }

    public static void playPhraseVoiceCue() {
        // A short, original chiptune-like three-note signature accompanies each line.
        playCue(new float[]{1.10F, 1.32F, 1.48F});
    }

    private static void playCue(float[] notes) {
        cue = notes;
        cueIndex = 0;
        Minecraft client = Minecraft.getInstance();
        nextCueTick = client.level == null ? 0L : client.level.getGameTime();
    }

    private static void tick(Minecraft client) {
        if (cueIndex >= cue.length || client.level == null) {
            return;
        }
        long now = client.level.getGameTime();
        if (now < nextCueTick) {
            return;
        }

        float pitch = cue[cueIndex++];
        client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, pitch));
        nextCueTick = now + 3L;
        if (cueIndex >= cue.length) {
            cue = EMPTY;
            cueIndex = 0;
        }
    }
}
