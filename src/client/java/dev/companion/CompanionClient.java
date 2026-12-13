package dev.companion;

import dev.companion.command.CompanionCommands;
import dev.companion.config.CompanionConfig;
import dev.companion.dialog.DialogueManager;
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
        CompanionFlightController.register();
        CompanionRenderer.register();
        PlayerContextTracker.register();
        CompanionCommands.register();

        LOGGER.info("Companion client mod initialized.");
    }
}
