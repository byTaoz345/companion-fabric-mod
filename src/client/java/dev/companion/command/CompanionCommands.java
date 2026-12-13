package dev.companion.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.companion.config.CompanionConfig;
import dev.companion.dialog.DialogueManager;
import dev.companion.interaction.PaimonInteractionManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

public final class CompanionCommands {
    private CompanionCommands() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            registerRoot(dispatcher, "paimon");
            // Keep the old root as a compatibility alias.
            registerRoot(dispatcher, "companion");
        });
    }

    private static void registerRoot(CommandDispatcher<FabricClientCommandSource> dispatcher, String rootName) {
        dispatcher.register(ClientCommands.literal(rootName)
                .executes(context -> {\n                    PaimonInteractionManager.showMenu();\n                    return 1;\n                })
                .then(ClientCommands.literal("toggle").executes(context -> {
                    boolean next = !CompanionConfig.isEnabled();
                    CompanionConfig.setEnabled(next);
                    DialogueManager.showSystemMessage(next ? "Паймон вернулась!" : "Паймон отдыхает.");
                    return 1;
                }))
                .then(ClientCommands.literal("say").executes(context -> {
                    DialogueManager.sayRandomForTest();
                    return 1;
                }))
                .then(ClientCommands.literal("menu").executes(context -> {
                    PaimonInteractionManager.showMenu();
                    return 1;
                }))
                .then(ClientCommands.literal("help").executes(context -> {
                    PaimonInteractionManager.showMenu();
                    return 1;
                }))
                .then(ClientCommands.literal("pet").executes(context -> {
                    PaimonInteractionManager.perform("pet");
                    return 1;
                }))
                .then(ClientCommands.literal("boop").executes(context -> {
                    PaimonInteractionManager.perform("boop");
                    return 1;
                }))
                .then(ClientCommands.literal("wave").executes(context -> {
                    PaimonInteractionManager.perform("wave");
                    return 1;
                }))
                .then(ClientCommands.literal("dance").executes(context -> {
                    PaimonInteractionManager.perform("dance");
                    return 1;
                }))
                .then(ClientCommands.literal("hug").executes(context -> {
                    PaimonInteractionManager.perform("hug");
                    return 1;
                }))
                .then(ClientCommands.literal("spin").executes(context -> {
                    PaimonInteractionManager.perform("spin");
                    return 1;
                })));
    }
}
