package cz.belohoubek.hadrobyte.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Local results, newest first, with no Android dependencies. Call on one thread.
 *
 * A session receives an increasing ID when it is created. Allocating an ID does
 * not count a finished game. The completed high-water mark prevents a repeated
 * completion from being counted again, including after its row leaves the last
 * twenty results. Games in this single-player app complete in ID order.
 */
public final class GameHistory {
    public static final int LIMIT = 20;
    private static final String VERSION = "HISTORY1";
    private static final int MAX_SAVE_LENGTH = 16384;
    private static final int MAX_LENGTH = 128 * 128;
    private final ArrayList<Entry> entries = new ArrayList<Entry>(LIMIT);
    private long issuedId;
    private long completedId;
    private long totalGames;
    private long totalFoods;
    private int longestSnake;
    private long knownDurationGames;
    private long totalKnownDurationMillis;

    /** One immutable completed game. A false durationKnown marks a partial time. */
    public static final class Entry {
        public final long sessionId;
        public final long finishedAtMillis;
        public final SnakeEngine.Mode mode;
        public final int level;
        public final int score;
        public final int foods;
        public final int length;
        public final long activeDurationMillis;
        public final int priorBest;
        public final boolean won;
        public final boolean responsiveTurns;
        public final boolean durationKnown;

        public Entry(long sessionId, long finishedAtMillis, SnakeEngine.Mode mode,
                     int level, int score, int foods, int length, long activeDurationMillis,
                     int priorBest, boolean won, boolean responsiveTurns, boolean durationKnown) {
            if (sessionId <= 0 || finishedAtMillis < 0 || mode == null
                    || level < 1 || level > 9 || foods < 0 || foods > MAX_LENGTH - 3
                    || length != foods + 3 || !SnakeEngine.validScore(mode, level, foods, score)
                    || activeDurationMillis < 0 || priorBest < 0) {
                throw new IllegalArgumentException("Invalid completed game.");
            }
            this.sessionId = sessionId;
            this.finishedAtMillis = finishedAtMillis;
            this.mode = mode;
            this.level = level;
            this.score = score;
            this.foods = foods;
            this.length = length;
            this.activeDurationMillis = activeDurationMillis;
            this.priorBest = priorBest;
            this.won = won;
            this.responsiveTurns = responsiveTurns;
            this.durationKnown = durationKnown;
        }

        public int bonuses() { return (score / (level * 10) - foods) / 2; }
        public boolean timedOut() { return mode == SnakeEngine.Mode.SPRINT && activeDurationMillis >= SnakeEngine.SPRINT_MS; }
        public boolean isNewRecord() { return score > priorBest; }
    }

    /** Persist the returned ID together with the new session and this history. */
    public long allocateSessionId() {
        if (issuedId == Long.MAX_VALUE) throw new IllegalStateException("Session ID space exhausted.");
        return ++issuedId;
    }

    /**
     * Add once. Older IDs belong to a previously completed or abandoned session
     * and cannot be inserted after a newer game has completed.
     */
    public boolean add(Entry entry) {
        if (entry == null || entry.sessionId <= completedId) return false;
        issuedId = Math.max(issuedId, entry.sessionId);
        completedId = entry.sessionId;
        totalGames = saturatedAdd(totalGames, 1);
        totalFoods = saturatedAdd(totalFoods, entry.foods);
        longestSnake = Math.max(longestSnake, entry.length);
        if (entry.durationKnown) {
            knownDurationGames = saturatedAdd(knownDurationGames, 1);
            totalKnownDurationMillis = saturatedAdd(totalKnownDurationMillis, entry.activeDurationMillis);
        }
        entries.add(0, entry);
        if (entries.size() > LIMIT) entries.remove(entries.size() - 1);
        return true;
    }

    /** An immutable snapshot; future additions do not alter a displayed list. */
    public List<Entry> entries() {
        return Collections.unmodifiableList(new ArrayList<Entry>(entries));
    }

    /** Null mode and level 0 mean all modes and all starting speeds. */
    public List<Entry> filter(SnakeEngine.Mode mode, int level) {
        if (level < 0 || level > 9) throw new IllegalArgumentException("Level must be 0..9.");
        ArrayList<Entry> selected = new ArrayList<Entry>();
        for (Entry entry : entries) {
            if ((mode == null || entry.mode == mode) && (level == 0 || entry.level == level)) {
                selected.add(entry);
            }
        }
        return Collections.unmodifiableList(selected);
    }

    public Entry find(long sessionId) {
        for (Entry entry : entries) if (entry.sessionId == sessionId) return entry;
        return null;
    }

    public int size() { return entries.size(); }
    public long totalGames() { return totalGames; }
    public long totalFoods() { return totalFoods; }
    public int longestSnake() { return longestSnake; }
    public long knownDurationGames() { return knownDurationGames; }
    public long totalKnownDurationMillis() { return totalKnownDurationMillis; }
    public long lastAllocatedSessionId() { return issuedId; }
    public long lastCompletedSessionId() { return completedId; }

    /**
     * Bounded, versioned ASCII format. The header preserves aggregate statistics
     * and both ID counters even when old visible rows have been discarded.
     */
    public String serialize() {
        StringBuilder out = new StringBuilder(160 + entries.size() * 128);
        out.append(VERSION).append('|').append(issuedId).append('|').append(completedId)
                .append('|').append(totalGames).append('|').append(totalFoods)
                .append('|').append(longestSnake).append('|').append(knownDurationGames)
                .append('|').append(totalKnownDurationMillis);
        for (Entry e : entries) {
            out.append('\n').append(e.sessionId).append('|').append(e.finishedAtMillis)
                    .append('|').append(e.mode.name()).append('|').append(e.level)
                    .append('|').append(e.score).append('|').append(e.foods)
                    .append('|').append(e.length).append('|').append(e.activeDurationMillis)
                    .append('|').append(e.priorBest).append('|').append(e.won ? 1 : 0)
                    .append('|').append(e.responsiveTurns ? 1 : 0)
                    .append('|').append(e.durationKnown ? 1 : 0);
        }
        return out.toString();
    }

    /** Reject unknown/corrupt formats atomically, retaining this object's data. */
    public boolean restore(String saved) {
        if (saved == null || saved.isEmpty() || saved.length() > MAX_SAVE_LENGTH) return false;
        String[] lines = saved.split("\n", -1);
        if (lines.length > LIMIT + 1) return false;
        String[] header = lines[0].split("\\|", -1);
        if (header.length != 8 || !VERSION.equals(header[0])) return false;
        try {
            long nextIssued = nonnegativeLong(header[1]);
            long nextCompleted = nonnegativeLong(header[2]);
            long nextTotal = nonnegativeLong(header[3]);
            long nextFoods = nonnegativeLong(header[4]);
            int nextLongest = Integer.parseInt(header[5]);
            long nextKnownGames = nonnegativeLong(header[6]);
            long nextKnownMillis = nonnegativeLong(header[7]);
            if (nextCompleted > nextIssued || nextTotal > nextCompleted
                    || nextKnownGames > nextTotal || nextLongest < 0 || nextLongest > MAX_LENGTH
                    || lines.length - 1 != (int) Math.min(LIMIT, nextTotal)
                    || (nextKnownGames == 0 && nextKnownMillis != 0)) return false;
            if (nextTotal == 0 && (nextCompleted != 0 || nextFoods != 0 || nextLongest != 0)) return false;

            ArrayList<Entry> parsed = new ArrayList<Entry>(LIMIT);
            long lastId = 0;
            long retainedFoods = 0;
            long retainedKnownGames = 0;
            long retainedKnownMillis = 0;
            int retainedLongest = 0;
            for (int i = 1; i < lines.length; i++) {
                String[] row = lines[i].split("\\|", -1);
                if (row.length != 12) return false;
                Entry entry = new Entry(Long.parseLong(row[0]), Long.parseLong(row[1]),
                        SnakeEngine.Mode.valueOf(row[2]), Integer.parseInt(row[3]),
                        Integer.parseInt(row[4]), Integer.parseInt(row[5]), Integer.parseInt(row[6]),
                        Long.parseLong(row[7]), Integer.parseInt(row[8]), flag(row[9]),
                        flag(row[10]), flag(row[11]));
                if (i == 1 ? entry.sessionId != nextCompleted : entry.sessionId >= lastId) return false;
                lastId = entry.sessionId;
                parsed.add(entry);
                retainedFoods = saturatedAdd(retainedFoods, entry.foods);
                retainedLongest = Math.max(retainedLongest, entry.length);
                if (entry.durationKnown) {
                    retainedKnownGames++;
                    retainedKnownMillis = saturatedAdd(retainedKnownMillis, entry.activeDurationMillis);
                }
            }
            if (nextFoods < retainedFoods || nextLongest < retainedLongest
                    || nextKnownGames < retainedKnownGames || nextKnownMillis < retainedKnownMillis) return false;
            // Before the first eviction, retained rows account for all totals.
            if (nextTotal <= LIMIT && (nextFoods != retainedFoods || nextLongest != retainedLongest
                    || nextKnownGames != retainedKnownGames || nextKnownMillis != retainedKnownMillis)) return false;
            entries.clear();
            entries.addAll(parsed);
            issuedId = nextIssued;
            completedId = nextCompleted;
            totalGames = nextTotal;
            totalFoods = nextFoods;
            longestSnake = nextLongest;
            knownDurationGames = nextKnownGames;
            totalKnownDurationMillis = nextKnownMillis;
            return true;
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    private static long nonnegativeLong(String value) {
        long parsed = Long.parseLong(value);
        if (parsed < 0) throw new IllegalArgumentException("Negative persisted statistic.");
        return parsed;
    }

    private static boolean flag(String value) {
        if ("1".equals(value)) return true;
        if ("0".equals(value)) return false;
        throw new IllegalArgumentException("Invalid boolean flag.");
    }

    private static long saturatedAdd(long first, long second) {
        return first > Long.MAX_VALUE - second ? Long.MAX_VALUE : first + second;
    }
}
