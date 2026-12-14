package dev.companion.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.companion.config.CompanionConfig;
import dev.companion.dialog.DialogueManager;
import dev.companion.interaction.CompanionInteractionController;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

public final class CompanionCommands {
    private CompanionCommands() { }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            registerRoot(dispatcher, "paimon");
            // Keep the former command root as a backward-compatible alias.
            registerRoot(dispatcher, "companion");
        });
    }

    private static void registerRoot(CommandDispatcher<FabricClientCommandSource> dispatcher, String rootName) {
        dispatcher.register(ClientCommands.literal(rootName)
                .then(ClientCommands.literal("toggle").executes(context -> {
                    boolean next = !CompanionConfig.isEnabled();
                    CompanionConfig.setEnabled(next);
                    DialogueManager.showSystemMessage(next ? "Паймон вернулась!" : "Паймон отправилась отдыхать.");
                    return 1;
                }))
                .then(ClientCommands.literal("say").executes(context -> {
                    DialogueManager.sayRandomForTest();
                    return 1;
                }))
                .then(ClientCommands.literal("pet").executes(context -> {
                    CompanionInteractionController.perform("PET", "pet", 58);
                    return 1;
                }))
                .then(ClientCommands.literal("hug").executes(context -> {
                    CompanionInteractionController.perform("HUG", "hug", 72);
                    return 1;
                }))
                .then(ClientCommands.literal("wave").executes(context -> {
                    CompanionInteractionController.perform("WAVE", "wave", 82);
                    return 1;
                }))
                .then(ClientCommands.literal("dance").executes(context -> {
                    CompanionInteractionController.perform("DANCE", "dance", 135);
                    return 1;
                }))
                .then(ClientCommands.literal("spin").executes(context -> {
                    CompanionInteractionController.perform("SPIN", "spin", 95);
                    return 1;
                })));
    }
}
