package cz.belohoubek.hadrobyte.game;

/** Extra counters for completed games. The original history owns the common totals. */
public final class ArcadeStats {
    private int maps;
    private long bonuses, sprints, discardedTime;
    private int highest;
    private long lastCounted;

    public void add(GameHistory.Entry e) {
        if (e.sessionId <= lastCounted) return;
        lastCounted = e.sessionId;
        highest = Math.max(highest, e.score);
        bonuses = plus(bonuses, e.bonuses());
        if (e.timedOut()) sprints = plus(sprints, 1);
        if (e.foods > 0) maps |= obstacleBit(e.mode);
    }

    static int obstacleBit(SnakeEngine.Mode mode) {
        switch (mode) {
            case ISLANDS: return 1;
            case GATES: return 2;
            case MAZE: return 4;
            default: return 0;
        }
    }

    int obstacleMask() { return maps; }
    int highest() { return highest; }

    private static long plus(long a, long b) {
        return b > Long.MAX_VALUE - a ? Long.MAX_VALUE : a + b;
    }

    public void abandon(long elapsed) { discardedTime = plus(discardedTime, Math.max(0, elapsed)); }
    public long totalTime(GameHistory history, long unfinished) {
        return plus(plus(history.totalKnownDurationMillis(), discardedTime), Math.max(0, unfinished));
    }
    public long bonuses() { return bonuses; }
    public long sprints() { return sprints; }

    public String serialize() {
        return "STATS1|" + lastCounted + "|" + maps + "|" + bonuses + "|" + sprints + "|" + highest + "|" + discardedTime;
    }
    public static ArcadeStats restore(String saved, GameHistory h) {
        ArcadeStats stats = new ArcadeStats();
        if (saved != null && saved.length() < 200) {
            String[] p = saved.split("\\|", -1);
            if (p.length == 7 && p[0].equals("STATS1")) {
                try {
                    stats.lastCounted = Long.parseLong(p[1]);
                    stats.maps = Integer.parseInt(p[2]);
                    stats.bonuses = Long.parseLong(p[3]);
                    stats.sprints = Long.parseLong(p[4]);
                    stats.highest = Integer.parseInt(p[5]);
                    stats.discardedTime = Long.parseLong(p[6]);
                    if (stats.lastCounted == h.lastCompletedSessionId() && stats.maps >= 0 && stats.maps < 8
                            && stats.bonuses >= 0 && stats.bonuses <= h.totalFoods() / 4
                            && stats.sprints >= 0 && stats.sprints <= h.totalGames()
                            && stats.highest >= 0 && stats.discardedTime >= 0) return stats;
                } catch (NumberFormatException ignored) { /* reconstruct from the retained results */ }
            }
        }
        stats = new ArcadeStats();
        java.util.List<GameHistory.Entry> entries = h.entries();
        for (int i = entries.size() - 1; i >= 0; i--) stats.add(entries.get(i));
        return stats;
    }
}
