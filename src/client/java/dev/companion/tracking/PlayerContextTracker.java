package dev.companion.tracking;

import dev.companion.CompanionClient;
import dev.companion.config.CompanionConfig;
import dev.companion.dialog.DialogueManager;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class PlayerContextTracker {
    private static final SessionStats STATS = new SessionStats();
    private static boolean initialized;
    private static float previousHealth;
    private static int previousHunger;
    private static boolean previousNight;
    private static boolean previousRain;
    private static boolean previousThunder;
    private static boolean previousSprinting;
    private static boolean previousSwimming;
    private static boolean previousGliding;
    private static boolean previousCrouching;
    private static boolean previousEating;
    private static boolean previousOnGround;
    private static String previousDimension;
    private static long lastServerSampleAt;
    private static long lastPeriodicAt = System.currentTimeMillis();

    private PlayerContextTracker() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(PlayerContextTracker::tick);
        ClientPlayerBlockBreakEvents.AFTER.register(PlayerContextTracker::onBlockBroken);
    }

    private static void tick(Minecraft client) {
        if (!CompanionConfig.isEnabled()) {
            initialized = false;
            return;
        }
        LocalPlayer player = client.player;
        if (player == null || client.level == null) {
            initialized = false;
            return;
        }

        long now = System.currentTimeMillis();
        float health = player.getHealth();
        int hunger = player.getFoodData().getFoodLevel();
        boolean night = isNight(client.level.getDefaultClockTime());
        boolean rain = client.level.isRaining();
        boolean thunder = client.level.isThundering();
        boolean sprinting = player.isSprinting();
        boolean swimming = player.isInWater();
        boolean gliding = player.isFallFlying();
        boolean crouching = player.isCrouching();
        boolean eating = player.isUsingItem() && player.getUseItem().isEdible();
        boolean onGround = player.onGround();
        String dimension = dimensionName(client.level);

        STATS.health = health;
        STATS.hunger = hunger;
        STATS.night = night;
        STATS.raining = rain;
        STATS.thundering = thunder;
        STATS.dimension = dimension;

        if (!initialized) {
            previousHealth = health;
            previousHunger = hunger;
            previousNight = night;
            previousRain = rain;
            previousThunder = thunder;
            previousSprinting = sprinting;
            previousSwimming = swimming;
            previousGliding = gliding;
            previousCrouching = crouching;
            previousEating = eating;
            previousOnGround = onGround;
            previousDimension = dimension;
            initialized = true;
            lastPeriodicAt = now;
            sampleServer(client, player, now);
            return;
        }

        if (previousHealth > 0.0F && health <= 0.0F) {
            STATS.deaths++;
            BlockPos deathPos = player.blockPosition();
            STATS.lastDeathX = deathPos.getX();
            STATS.lastDeathY = deathPos.getY();
            STATS.lastDeathZ = deathPos.getZ();
            STATS.hasLastDeath = true;
            DialogueManager.say("death", true);
        } else if (health > 0.0F && health <= 6.0F && previousHealth > 6.0F) {
            DialogueManager.say("low_hp", true);
        }

        if (hunger <= 6 && previousHunger > 6) DialogueManager.say("low_hunger", true);
        if (night && !previousNight) DialogueManager.say("night", true);
        if (dimension != null && previousDimension != null && !dimension.equals(previousDimension)) {
            DialogueManager.say("dimension", true);
        }
        if ((rain && !previousRain) || (thunder && !previousThunder)) DialogueManager.say("rain", true);

        // Contextual reactions to the player's actual movement and current activity.
        if (!onGround && previousOnGround && player.getDeltaMovement().y > 0.20D) {
            DialogueManager.say("jump", true);
        }
        if (sprinting && !previousSprinting) DialogueManager.say("sprint", true);
        if (swimming && !previousSwimming) DialogueManager.say("swim", true);
        if (gliding && !previousGliding) DialogueManager.say("elytra", true);
        if (crouching && !previousCrouching) DialogueManager.say("sneak", true);
        if (eating && !previousEating) DialogueManager.say("eat", true);

        if (health < previousHealth - 0.01F && health > 0.0F) handleDamage(player);

        previousHealth = health;
        previousHunger = hunger;
        previousNight = night;
        previousRain = rain;
        previousThunder = thunder;
        previousSprinting = sprinting;
        previousSwimming = swimming;
        previousGliding = gliding;
        previousCrouching = crouching;
        previousEating = eating;
        previousOnGround = onGround;
        previousDimension = dimension;

        if (now - lastServerSampleAt >= 2_000L) sampleServer(client, player, now);

        if (now - lastPeriodicAt >= CompanionConfig.getPeriodicIntervalSeconds() * 1_000L
                && now - DialogueManager.getLastReactiveAtMillis() >= 20_000L) {
            lastPeriodicAt = now;
            if (STATS.onlinePlayers > 1 && Math.random() < 0.55D) {
                DialogueManager.say("server_stats", false);
            } else if (Math.random() < 0.5D) {
                DialogueManager.say("facts", false);
            } else {
                DialogueManager.say("server_stats", false);
            }
        }
    }

    private static void handleDamage(LocalPlayer player) {
        STATS.damageEvents++;
        DamageSource source = player.getLastDamageSource();
        Entity attacker = source == null ? null : source.getEntity();
        if (attacker != null) {
            STATS.lastAttacker = attacker.getName().getString();
            if (attacker instanceof Player) STATS.lastAttacker = "гравець " + STATS.lastAttacker;
        } else if (source != null) {
            STATS.lastAttacker = source.type().msgId();
        } else {
            STATS.lastAttacker = "невідоме джерело";
        }
        DialogueManager.say("damage", true);
    }

    private static void onBlockBroken(net.minecraft.client.multiplayer.ClientLevel level,
                                      LocalPlayer player,
                                      BlockPos pos,
                                      BlockState state) {
        if (!CompanionConfig.isEnabled() || Minecraft.getInstance().player != player) return;

        STATS.blocksMined++;
        if (STATS.blocksMined % 24 == 0) DialogueManager.say("mining", true);

        if (state.is(Blocks.DIAMOND_ORE) || state.is(Blocks.DEEPSLATE_DIAMOND_ORE)) {
            STATS.diamondsMined++;
            DialogueManager.say("valuable_ore", true);
        } else if (state.is(Blocks.ANCIENT_DEBRIS)) {
            STATS.ancientDebrisMined++;
            DialogueManager.say("valuable_ore", true);
        }
    }

    private static void sampleServer(Minecraft client, LocalPlayer player, long now) {
        lastServerSampleAt = now;
        ClientPacketListener connection = client.getConnection();
        if (connection != null) {
            STATS.onlinePlayers = connection.getOnlinePlayers().size();
            PlayerInfo self = connection.getPlayerInfo(player.getUUID());
            STATS.ping = self == null ? -1 : self.getLatency();
        } else {
            STATS.onlinePlayers = client.hasSingleplayerServer() ? 1 : 0;
            STATS.ping = client.hasSingleplayerServer() ? 0 : -1;
        }

        if (client.getCurrentServer() != null) {
            STATS.serverName = client.getCurrentServer().name;
        } else if (client.hasSingleplayerServer()) {
            STATS.serverName = "Одиночний світ";
        } else {
            STATS.serverName = "Не підключено";
        }
    }

    private static boolean isNight(long dayTime) {
        long time = Math.floorMod(dayTime, 24_000L);
        return time >= 13_000L && time < 23_000L;
    }

    private static String dimensionName(Level level) {
        if (level.dimension().equals(Level.OVERWORLD)) return "Верхній світ";
        if (level.dimension().equals(Level.NETHER)) return "Незер";
        if (level.dimension().equals(Level.END)) return "Енд";
        return level.dimension().toString();
    }

    public static SessionStats getStats() {
        return STATS;
    }
}
