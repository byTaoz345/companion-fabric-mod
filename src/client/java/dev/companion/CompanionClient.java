package dev.companion;

import dev.companion.audio.CompanionSoundManager;
import dev.companion.command.CompanionCommands;
import dev.companion.config.CompanionConfig;
import dev.companion.dialog.DialogueManager;
import dev.companion.interaction.CompanionInteractionController;
import dev.companion.render.CompanionFlightController;
import dev.companion.render.CompanionRenderer;
import dev.companion.tracking.PlayerContextTracker;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CompanionClient implements ClientModInitializer {
    public static final String MOD_ID = "companion";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        CompanionConfig.load();
        DialogueManager.load();
        CompanionSoundManager.register();
        CompanionFlightController.register();
        CompanionRenderer.register();
        CompanionInteractionController.register();
        PlayerContextTracker.register();
        CompanionCommands.register();
        LOGGER.info("Paimon client companion initialized.");
    }
}
