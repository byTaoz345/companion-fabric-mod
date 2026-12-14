package dev.companion.tracking;

public final class SessionStats {
    public final long sessionStartedAtMillis = System.currentTimeMillis();

    public int deaths;
    public int diamondsMined;
    public int ancientDebrisMined;
    public int damageEvents;
    public int blocksMined;

    public int lastDeathX;
    public int lastDeathY;
    public int lastDeathZ;
    public boolean hasLastDeath;

    public float health = 20.0F;
    public int hunger = 20;
    public String dimension = "Верхний мир";
    public boolean night;
    public boolean raining;
    public boolean thundering;

    public int ping = -1;
    public int onlinePlayers;
    public String serverName = "Не подключено";
    public String lastAttacker = "неизвестно";

    public long getSessionMinutes() {
        return Math.max(0L, (System.currentTimeMillis() - sessionStartedAtMillis) / 60_000L);
    }
}
