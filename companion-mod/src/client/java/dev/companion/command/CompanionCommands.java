package dev.companion.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.companion.config.CompanionConfig;
import dev.companion.dialog.DialogueManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

public final class CompanionCommands {
    private CompanionCommands() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            registerRoot(dispatcher, "companion");
            registerRoot(dispatcher, "paimon");
        });
    }

    private static void registerRoot(CommandDispatcher<FabricClientCommandSource> dispatcher, String rootName) {
        dispatcher.register(ClientCommands.literal(rootName)
                .then(ClientCommands.literal("toggle").executes(context -> {
                    boolean next = !CompanionConfig.isEnabled();
                    CompanionConfig.setEnabled(next);
                    if (next) {
                        DialogueManager.showSystemMessage("Компаньон включён.");
                    } else {
                        DialogueManager.showSystemMessage("Компаньон выключен.");
                    }
                    return 1;
                }))
                .then(ClientCommands.literal("say").executes(context -> {
                    DialogueManager.sayRandomForTest();
                    return 1;
                })));
    }
}
