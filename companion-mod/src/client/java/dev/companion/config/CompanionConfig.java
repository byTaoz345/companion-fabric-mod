package dev.companion.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.companion.CompanionClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class CompanionConfig {
    private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir().resolve("companion");
    private static final Path CONFIG_FILE = CONFIG_DIR.resolve("config.json");

    private static boolean enabled = true;
    private static boolean showCompanion = true;
    private static int periodicIntervalSeconds = 240;
    private static int reactiveCooldownSeconds = 12;

    private CompanionConfig() {
    }

    public static void load() {
        try {
            Files.createDirectories(CONFIG_DIR);
            if (Files.notExists(CONFIG_FILE)) {
                try (InputStream input = CompanionConfig.class.getResourceAsStream("/default_config.json")) {
                    if (input != null) {
                        Files.copy(input, CONFIG_FILE);
                    } else {
                        Files.writeString(CONFIG_FILE,
                                "{\n  \"enabled\": true,\n  \"periodicIntervalSeconds\": 240,\n  \"reactiveCooldownSeconds\": 12,\n  \"showCompanion\": true\n}\n",
                                StandardCharsets.UTF_8);
                    }
                }
            }

            JsonObject json = JsonParser.parseString(Files.readString(CONFIG_FILE, StandardCharsets.UTF_8)).getAsJsonObject();
            enabled = getBoolean(json, "enabled", true);
            showCompanion = getBoolean(json, "showCompanion", true);
            periodicIntervalSeconds = clamp(getInt(json, "periodicIntervalSeconds", 240), 180, 300);
            reactiveCooldownSeconds = clamp(getInt(json, "reactiveCooldownSeconds", 12), 5, 60);
            save();
        } catch (Exception exception) {
            CompanionClient.LOGGER.error("Could not load Companion config; using defaults.", exception);
        }
    }

    public static void save() {
        JsonObject json = new JsonObject();
        json.addProperty("enabled", enabled);
        json.addProperty("periodicIntervalSeconds", periodicIntervalSeconds);
        json.addProperty("reactiveCooldownSeconds", reactiveCooldownSeconds);
        json.addProperty("showCompanion", showCompanion);
        try {
            Files.createDirectories(CONFIG_DIR);
            Files.writeString(CONFIG_FILE, json.toString() + System.lineSeparator(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            CompanionClient.LOGGER.error("Could not save Companion config.", exception);
        }
    }

    public static Path getConfigDirectory() {
        return CONFIG_DIR;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        save();
    }

    public static boolean shouldShowCompanion() {
        return enabled && showCompanion;
    }

    public static int getPeriodicIntervalSeconds() {
        return periodicIntervalSeconds;
    }

    public static int getReactiveCooldownSeconds() {
        return reactiveCooldownSeconds;
    }

    private static boolean getBoolean(JsonObject json, String key, boolean fallback) {
        return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsBoolean() : fallback;
    }

    private static int getInt(JsonObject json, String key, int fallback) {
        return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsInt() : fallback;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
