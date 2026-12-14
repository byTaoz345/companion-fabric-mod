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
            registerRoot(dispatcher, "companion");
        });
    }

    private static void registerRoot(CommandDispatcher<FabricClientCommandSource> dispatcher, String rootName) {
        dispatcher.register(ClientCommands.literal(rootName)
                .executes(context -> {
                    CompanionInteractionController.showMenu();
                    return 1;
                })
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
                .then(ClientCommands.literal("menu").executes(context -> {
                    CompanionInteractionController.showMenu();
                    return 1;
                }))
                .then(ClientCommands.literal("pet").executes(context -> {
                    CompanionInteractionController.perform("PET", "pet", 64);
                    return 1;
                }))
                .then(ClientCommands.literal("boop").executes(context -> {
                    CompanionInteractionController.perform("BOOP", "boop", 40);
                    return 1;
                }))
                .then(ClientCommands.literal("hug").executes(context -> {
                    CompanionInteractionController.perform("HUG", "hug", 76);
                    return 1;
                }))
                .then(ClientCommands.literal("wave").executes(context -> {
                    CompanionInteractionController.perform("WAVE", "wave", 90);
                    return 1;
                }))
                .then(ClientCommands.literal("dance").executes(context -> {
                    CompanionInteractionController.perform("DANCE", "dance", 145);
                    return 1;
                }))
                .then(ClientCommands.literal("spin").executes(context -> {
                    CompanionInteractionController.perform("SPIN", "spin", 105);
                    return 1;
                }))
                .then(ClientCommands.literal("poke").executes(context -> {
                    CompanionInteractionController.perform("BOOP", "boop", 40);
                    return 1;
                }))
                .then(ClientCommands.literal("cheer").executes(context -> {
                    CompanionInteractionController.perform("CHEER", "wave", 100);
                    return 1;
                }))
                .then(ClientCommands.literal("yawn").executes(context -> {
                    CompanionInteractionController.perform("YAWN", "yawn", 105);
                    return 1;
                }))
                .then(ClientCommands.literal("curious").executes(context -> {
                    CompanionInteractionController.perform("CURIOUS", "curious", 100);
                    return 1;
                })));
    }
}
