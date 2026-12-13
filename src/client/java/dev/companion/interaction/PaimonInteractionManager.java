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
            DialogueManager.showSystemMessage("Сначала позови Паймон командой /paimon toggle.");
            return;
        }

        String animation;
        String phrase;
        String fallback;
        float[] notes;
        switch (action) {
            case "pet" -> {
                animation = "pet";
                phrase = "interaction_pet";
                fallback = "Хи-хи! Паймон нравится, когда её гладят!";
                notes = new float[]{1.05F, 1.32F, 1.52F};
            }
            case "boop" -> {
                animation = "boop";
                phrase = "interaction_boop";
                fallback = "Буп! Эй, это был нос Паймон!";
                notes = new float[]{0.82F, 1.38F};
            }
            case "wave" -> {
                animation = "wave";
                phrase = "interaction_wave";
                fallback = "Приве-е-ет! Паймон здесь!";
                notes = new float[]{1.22F, 1.48F, 1.30F};
            }
            case "dance" -> {
                animation = "dance";
                phrase = "interaction_dance";
                fallback = "Танцевальная пауза! Раз, два, три!";
                notes = new float[]{1.00F, 1.25F, 1.50F, 1.25F};
            }
            case "hug" -> {
                animation = "hug";
                phrase = "interaction_hug";
                fallback = "Обнимашки! Паймон отправляет тебе маленькие объятия!";
                notes = new float[]{1.10F, 1.38F, 1.62F};
            }
            case "spin" -> {
                animation = "spin";
                phrase = "interaction_spin";
                fallback = "Крутится-крутится! Та-дам!";
                notes = new float[]{1.45F, 1.20F, 1.55F};
            }
            default -> {
                DialogueManager.showSystemMessage("Паймон не знает такого действия. Используй /paimon menu.");
                return;
            }
        }

        CompanionFlightController.triggerInteraction(animation);
        DialogueManager.sayForced(phrase, fallback);
        playCue(notes);
    }

    public static void showMenu() {
        DialogueManager.showSystemMessage("Команды Паймон: /paimon pet — погладить; /paimon boop — буп; "
                + "/paimon wave — помахать; /paimon dance — танцевать; /paimon hug — обнять; /paimon spin — вращение.");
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
