package dev.companion.dialog;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.companion.CompanionClient;
import dev.companion.config.CompanionConfig;
import dev.companion.tracking.PlayerContextTracker;
import dev.companion.tracking.SessionStats;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class DialogueManager {
    private static final Path PHRASES_FILE = CompanionConfig.getConfigDirectory().resolve("phrases.json");
    private static final Map<String, List<String>> PHRASES = new HashMap<>();
    private static long lastReactiveAtMillis;

    private DialogueManager() {
    }

    public static void load() {
        try {
            Files.createDirectories(CompanionConfig.getConfigDirectory());
            if (Files.notExists(PHRASES_FILE)) {
                try (InputStream input = DialogueManager.class.getResourceAsStream("/default_phrases.json")) {
                    if (input != null) {
                        Files.copy(input, PHRASES_FILE);
                    }
                }
            }
            if (Files.exists(PHRASES_FILE)) {
                readPhrases(JsonParser.parseString(Files.readString(PHRASES_FILE, StandardCharsets.UTF_8)).getAsJsonObject());
            }
        } catch (Exception exception) {
            CompanionClient.LOGGER.error("Could not load Companion phrases.", exception);
        }
    }

    private static void readPhrases(JsonObject root) {
        PHRASES.clear();
        for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
            if (!entry.getValue().isJsonArray()) {
                continue;
            }
            List<String> lines = new ArrayList<>();
            for (JsonElement element : entry.getValue().getAsJsonArray()) {
                if (element.isJsonPrimitive()) {
                    String line = element.getAsString().trim();
                    if (!line.isEmpty()) {
                        lines.add(line);
                    }
                }
            }
            if (!lines.isEmpty()) {
                PHRASES.put(entry.getKey(), lines);
            }
        }
    }

    public static boolean say(String category, boolean reactive) {
        if (!CompanionConfig.isEnabled()) {
            return false;
        }
        List<String> lines = PHRASES.get(category);
        if (lines == null || lines.isEmpty()) {
            return false;
        }

        long now = System.currentTimeMillis();
        if (reactive && now - lastReactiveAtMillis < CompanionConfig.getReactiveCooldownSeconds() * 1_000L) {
            return false;
        }
        if (!reactive && now - lastReactiveAtMillis < 20_000L) {
            return false;
        }

        String text = lines.get(ThreadLocalRandom.current().nextInt(lines.size()));
        show(text);
        if (reactive) {
            lastReactiveAtMillis = now;
        }
        return true;
    }

    public static void sayRandomForTest() {
        if (!CompanionConfig.isEnabled()) {
            showSystemMessage("Компаньон выключен. Используй /companion toggle.");
            return;
        }
        List<String> all = PHRASES.values().stream().flatMap(List::stream).toList();
        if (all.isEmpty()) {
            showSystemMessage("Файл phrases.json пуст или не загружен.");
            return;
        }
        show(all.get(ThreadLocalRandom.current().nextInt(all.size())));
        lastReactiveAtMillis = System.currentTimeMillis();
    }

    public static long getLastReactiveAtMillis() {
        return lastReactiveAtMillis;
    }

    public static void showSystemMessage(String message) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui == null) {
            return;
        }
        MutableComponent prefix = Component.literal("[Компаньон] ").withStyle(ChatFormatting.GOLD);
        Component content = Component.literal(message).withStyle(ChatFormatting.WHITE);
        client.gui.setOverlayMessage(prefix.append(content), false);
    }

    public static long getLastReactiveAtMillis() {
        return lastReactiveAtMillis;
    }

    private static void show(String message) {
        SessionStats stats = PlayerContextTracker.getStats();
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui == null) {
            return;
        }

        String resolved = applyPlaceholders(message, stats);
        MutableComponent prefix = Component.literal("[Компаньон] ").withStyle(ChatFormatting.GOLD);
        Component content = Component.literal(resolved).withStyle(ChatFormatting.AQUA);
        client.gui.setOverlayMessage(prefix.append(content), false);
    }

    private static String applyPlaceholders(String text, SessionStats stats) {
        return text
                .replace("{minutes}", Long.toString(stats.getSessionMinutes()))
                .replace("{deaths}", Integer.toString(stats.deaths))
                .replace("{diamonds}", Integer.toString(stats.diamondsMined))
                .replace("{ancient_debris}", Integer.toString(stats.ancientDebrisMined))
                .replace("{players}", Integer.toString(stats.onlinePlayers))
                .replace("{ping}", stats.ping < 0 ? "—" : Integer.toString(stats.ping))
                .replace("{server}", stats.serverName)
                .replace("{dimension}", stats.dimension)
                .replace("{hp}", String.format(java.util.Locale.ROOT, "%.1f", stats.health))
                .replace("{hunger}", Integer.toString(stats.hunger))
                .replace("{death_x}", stats.hasLastDeath ? Integer.toString(stats.lastDeathX) : "—")
                .replace("{death_y}", stats.hasLastDeath ? Integer.toString(stats.lastDeathY) : "—")
                .replace("{death_z}", stats.hasLastDeath ? Integer.toString(stats.lastDeathZ) : "—")
                .replace("{attacker}", stats.lastAttacker);
    }
}
