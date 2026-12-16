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
        if (e.foods > 0) {
            switch (e.mode) {
                case ISLANDS: maps |= 1; break;
                case GATES: maps |= 2; break;
                case MAZE: maps |= 4; break;
                default: break;
            }
        }
    }

    private static long plus(long a, long b) {
        return b > Long.MAX_VALUE - a ? Long.MAX_VALUE : a + b;
    }

    public void abandon(long elapsed) { discardedTime = plus(discardedTime, Math.max(0, elapsed)); }
    public long totalTime(GameHistory history, long unfinished) {
        return plus(plus(history.totalKnownDurationMillis(), discardedTime), Math.max(0, unfinished));
    }
    public long bonuses() { return bonuses; }
    public long sprints() { return sprints; }

    /** Order matches the badge list in the profile screen. */
    public long[] progress(GameHistory history) {
        return new long[]{history.totalFoods(), bonuses, history.longestSnake(), history.totalGames(),
                highest, sprints, Integer.bitCount(maps), history.totalFoods()};
    }
    public static long target(int index) {
        return new long[]{1, 1, 15, 10, 500, 1, 3, 100}[index];
    }
    public int earned(GameHistory history) {
        int mask = 0;
        long[] values = progress(history);
        for (int i = 0; i < values.length; i++) if (values[i] >= target(i)) mask |= 1 << i;
        return mask;
    }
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
