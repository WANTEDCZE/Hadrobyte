package cz.belohoubek.hadrobyte.game;

import java.util.List;
import java.util.Random;

/** Durable-result and lifecycle-timing checks runnable without Android or JUnit. */
public final class HistoryTests {
    private static int cases;
    private static int assertions;

    public static void main(String[] args) {
        run("allocating or abandoning a game does not count a result", HistoryTests::allocation);
        run("only the last twenty results stay visible", HistoryTests::retention);
        run("completion is idempotent after eviction and restoration", HistoryTests::deduplication);
        run("filtering and immutable snapshots preserve results", HistoryTests::filtering);
        run("every result field survives a versioned round trip", HistoryTests::roundTrip);
        run("invalid histories leave the previous data intact", HistoryTests::invalidHistory);
        run("oversized history input is rejected before parsing", HistoryTests::historyBounds);
        run("session timing excludes countdowns, pauses and background", HistoryTests::timing);
        run("running snapshots restore paused without double counting", HistoryTests::timingRoundTrip);
        run("legacy partial time is never presented as a complete duration", HistoryTests::legacyTiming);
        run("timing metadata is bound to the exact engine save", HistoryTests::binding);
        run("corrupt timing metadata is rejected safely", HistoryTests::invalidTiming);
        run("large elapsed intervals cannot wrap into negative values", HistoryTests::overflow);
        run("engine, history and timing snapshots restore together", HistoryTests::integration);
        run("repeated mixed sessions preserve lifetime and visible statistics", HistoryTests::manySessions);
        System.out.println("PASS history: " + cases + " behavioral cases; " + assertions + " assertions.");
    }

    private static void run(String name, Runnable test) {
        test.run();
        cases++;
        System.out.println("  PASS " + name);
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) throw new AssertionError(message);
    }

    private static GameHistory.Entry entry(long id, SnakeEngine.Mode mode, int level,
                                           int foods, long elapsed, boolean known) {
        return new GameHistory.Entry(id, 1800000000000L + id, mode, level, foods * level * 10,
                foods, foods + 3, elapsed, 0, false, true, known);
    }

    private static void same(GameHistory.Entry first, GameHistory.Entry second) {
        check(first != null && second != null, "Both results exist");
        check(first.sessionId == second.sessionId && first.finishedAtMillis == second.finishedAtMillis,
                "Identity and timestamp preserved");
        check(first.mode == second.mode && first.level == second.level && first.score == second.score,
                "Rules and score preserved");
        check(first.foods == second.foods && first.length == second.length
                && first.activeDurationMillis == second.activeDurationMillis, "Measurements preserved");
        check(first.priorBest == second.priorBest && first.won == second.won
                && first.responsiveTurns == second.responsiveTurns && first.durationKnown == second.durationKnown,
                "Result qualifiers preserved");
    }

    private static void allocation() {
        GameHistory history = new GameHistory();
        check(history.allocateSessionId() == 1 && history.allocateSessionId() == 2, "IDs are increasing");
        check(history.totalGames() == 0 && history.entries().isEmpty(), "Starting games adds no completed result");
        check(history.lastAllocatedSessionId() == 2 && history.lastCompletedSessionId() == 0,
                "Allocated and completed IDs are separate");
        check(history.add(entry(2, SnakeEngine.Mode.WRAP, 3, 5, 12000, true)), "Second game completes");
        check(history.totalGames() == 1 && history.totalFoods() == 5 && history.longestSnake() == 8,
                "Only a completed game contributes statistics");
        check(!history.add(entry(1, SnakeEngine.Mode.WRAP, 3, 0, 100, true)), "An abandoned old game stays abandoned");
        check(!history.add(null), "Missing result is harmless");
        check(history.allocateSessionId() == 3 && history.totalGames() == 1, "A new start leaves total unchanged");
        GameHistory reloaded = new GameHistory();
        check(reloaded.restore(history.serialize()) && reloaded.allocateSessionId() == 4,
                "Even allocated but unfinished IDs survive a restart");
        GameHistory empty = new GameHistory();
        empty.allocateSessionId();
        check(new GameHistory().restore(empty.serialize()), "A saved unfinished first game is valid");
    }

    private static void retention() {
        GameHistory history = new GameHistory();
        long foodTotal = 0;
        for (int i = 1; i <= 35; i++) {
            int foods = i % 8;
            foodTotal += foods;
            long id = history.allocateSessionId();
            check(history.add(entry(id, SnakeEngine.Mode.WRAP, 1, foods, i * 1000L, true)), "Fresh result accepted");
            check(history.size() == Math.min(i, 20), "Storage is bounded at twenty rows");
        }
        check(history.entries().get(0).sessionId == 35 && history.entries().get(19).sessionId == 16,
                "Newest-first order and correct eviction");
        check(history.find(1) == null && history.find(35) != null, "Lookup covers only visible history");
        check(history.totalGames() == 35 && history.totalFoods() == foodTotal && history.longestSnake() == 10,
                "Lifetime aggregates survive row eviction");
        check(history.knownDurationGames() == 35 && history.totalKnownDurationMillis() == 630000,
                "All known active times are aggregated");
    }

    private static void deduplication() {
        GameHistory history = new GameHistory();
        for (int i = 1; i <= 30; i++) history.add(entry(history.allocateSessionId(), SnakeEngine.Mode.CLASSIC, 2, 1, 2000, true));
        String saved = history.serialize();
        check(!history.add(entry(30, SnakeEngine.Mode.CLASSIC, 2, 1, 2000, true)), "Current finished session is not counted twice");
        check(!history.add(entry(1, SnakeEngine.Mode.CLASSIC, 2, 1, 2000, true)), "Evicted session is not counted again");
        check(saved.equals(history.serialize()), "Duplicate callbacks change neither counters nor history");
        GameHistory restored = new GameHistory();
        check(restored.restore(saved), "Existing history restores");
        check(!restored.add(entry(1, SnakeEngine.Mode.CLASSIC, 2, 1, 2000, true)), "Evicted duplicate remains blocked after restart");
        check(restored.allocateSessionId() == 31, "Next game has a fresh identity");
        check(restored.add(entry(31, SnakeEngine.Mode.WRAP, 1, 0, 500, true)) && restored.totalGames() == 31,
                "A genuinely new finished game still counts");
    }

    private static void filtering() {
        GameHistory history = new GameHistory();
        history.add(entry(1, SnakeEngine.Mode.CLASSIC, 3, 1, 1000, true));
        history.add(entry(2, SnakeEngine.Mode.WRAP, 3, 2, 1000, true));
        history.add(entry(3, SnakeEngine.Mode.WRAP, 7, 3, 1000, true));
        check(history.filter(null, 0).size() == 3, "All modes and starting speeds");
        check(history.filter(SnakeEngine.Mode.WRAP, 0).size() == 2, "Filter by mode");
        check(history.filter(null, 3).size() == 2, "Filter by starting speed");
        check(history.filter(SnakeEngine.Mode.WRAP, 3).get(0).sessionId == 2, "Combined filter");
        check(history.filter(SnakeEngine.Mode.CLASSIC, 9).isEmpty(), "No match gives an empty list");
        List<GameHistory.Entry> snapshot = history.entries();
        history.add(entry(4, SnakeEngine.Mode.WRAP, 3, 0, 500, false));
        check(snapshot.size() == 3 && snapshot.get(0).sessionId == 3, "A displayed snapshot is stable");
        boolean immutable = false;
        try { snapshot.clear(); } catch (UnsupportedOperationException expected) { immutable = true; }
        check(immutable, "Callers cannot modify stored results");
        boolean rejected = false;
        try { history.filter(null, 10); } catch (IllegalArgumentException expected) { rejected = true; }
        check(rejected, "Invalid starting-speed filter is explicit");
    }

    private static void roundTrip() {
        GameHistory history = new GameHistory();
        GameHistory.Entry first = new GameHistory.Entry(3, 1900000000000L, SnakeEngine.Mode.CLASSIC,
                7, 350, 5, 8, 76543, 210, true, false, true);
        GameHistory.Entry second = new GameHistory.Entry(8, 1800000000000L, SnakeEngine.Mode.WRAP,
                9, 0, 0, 3, 0, 900, false, true, false);
        history.add(first); history.add(second); history.allocateSessionId();
        GameHistory restored = new GameHistory();
        check(restored.restore(history.serialize()), "All fields accepted on restore");
        same(first, restored.find(3)); same(second, restored.find(8));
        check(restored.entries().get(0).sessionId == 8, "Changing wall time does not reorder completed games");
        check(first.isNewRecord() && !second.isNewRecord(), "Record means strictly exceeding the prior best");
        check(history.serialize().equals(restored.serialize()), "Canonical round trip preserves all statistics");
        check(restored.knownDurationGames() == 1 && restored.totalKnownDurationMillis() == 76543,
                "Unknown duration does not enter complete-duration totals");
        check(restored.allocateSessionId() == 10, "Outstanding allocations are preserved");
    }

    private static void invalidHistory() {
        GameHistory history = new GameHistory();
        history.add(entry(1, SnakeEngine.Mode.WRAP, 3, 2, 1000, true));
        String before = history.serialize();
        String[] invalid = {
                null, "", "HISTORY2|0|0|0|0|0|0|0", "SNAKE1|24|24", "HISTORY1|0|0|0|0|0|0|0|extra",
                before.replace("HISTORY1|1|1|1|2|5|1|1000", "HISTORY1|0|1|1|2|5|1|1000"),
                before.replace("HISTORY1|1|1|1|2|5|1|1000", "HISTORY1|1|1|2|2|5|1|1000"),
                before.replace("|WRAP|3|60|2|5|1000|0|0|1|1", "|WRAP|3|61|2|5|1000|0|0|1|1"),
                before.replace("|WRAP|3|60|2|5|1000|0|0|1|1", "|WRAP|3|60|2|6|1000|0|0|1|1"),
                before.replace("|WRAP|", "|UNKNOWN|"),
                before.replace("|WRAP|3|", "|WRAP|10|"),
                before.replace("|1000|0|0|1|1", "|-1|0|0|1|1"),
                before.substring(0, before.length() - 1) + "2",
                before + "\n" + before.substring(before.indexOf('\n') + 1),
                before.replace("|2|5|1|1000\n", "|1|5|1|1000\n"),
                before.replace("|2|5|1|1000\n", "|2|5|0|0\n"),
                "HISTORY1|9223372036854775808|0|0|0|0|0|0",
                "HISTORY1|-1|0|0|0|0|0|0", "HISTORY1|1|0|0|1|0|0|0"
        };
        for (String saved : invalid) {
            check(!history.restore(saved), "Invalid history rejected");
            check(before.equals(history.serialize()), "Rejected input does not partially replace current history");
        }
        boolean badEntry = false;
        try { new GameHistory.Entry(0, 0, SnakeEngine.Mode.WRAP, 3, 0, 0, 3, 0, 0, false, true, true); }
        catch (IllegalArgumentException expected) { badEntry = true; }
        check(badEntry, "Invalid result identity rejected at construction");
    }

    private static void historyBounds() {
        GameHistory history = new GameHistory();
        StringBuilder huge = new StringBuilder();
        for (int i = 0; i < 20000; i++) huge.append('9');
        check(!history.restore(huge.toString()), "Overlong input does not enter parsing");
        StringBuilder rows = new StringBuilder("HISTORY1|50|50|50|0|3|0|0");
        for (int i = 50; i >= 30; i--) rows.append('\n').append(i).append("|0|WRAP|1|0|0|3|0|0|0|0|0");
        check(!history.restore(rows.toString()), "More than twenty result rows rejected");
        for (int i = 1; i <= 20; i++) history.add(entry(i, SnakeEngine.Mode.WRAP, 9, 16381, Long.MAX_VALUE, true));
        String maximum = history.serialize();
        check(maximum.length() < 16384 && new GameHistory().restore(maximum), "Largest valid rows still fit the bounded format");
    }

    private static void timing() {
        SessionStats session = new SessionStats(1, 90, true);
        check(session.elapsedMillis(6000) == 0 && !session.isRunning(), "Countdown time is initially excluded");
        session.start(6000);
        session.start(6500);
        check(session.elapsedMillis(7000) == 1000, "Duplicate start does not lose elapsed time");
        session.pause(7500);
        session.pause(9000);
        check(session.elapsedMillis(100000) == 1500 && !session.isRunning(), "Pause and background time are excluded");
        session.start(100000);
        session.pause(100250);
        check(session.elapsedMillis(200000) == 1750, "Active intervals accumulate exactly once");
        check(session.getSessionId() == 1 && session.getPriorBest() == 90 && session.isDurationKnown(), "Session identity remains stable");
        session.start(300000);
        session.pause(299000);
        check(session.elapsedMillis(300000) == 1750, "An out-of-order clock sample cannot subtract or invent time");
    }

    private static void timingRoundTrip() {
        SessionStats original = new SessionStats(7, 120, true);
        original.start(1000);
        String saved = original.serialize(2500);
        check(original.isRunning() && original.elapsedMillis(3000) == 2000, "Saving does not restart or stop the active interval");
        SessionStats restored = SessionStats.restore(saved);
        check(restored != null && !restored.isRunning() && restored.elapsedMillis(500000) == 1500,
                "Restored session counts no time while application was absent");
        restored.start(100); // A restarted device has a fresh monotonic clock.
        restored.pause(600);
        check(restored.elapsedMillis(900) == 2000, "Resume works after monotonic-clock reset without wall-time subtraction");
        original.pause(3000);
        check(original.elapsedMillis(5000) == 2000, "Snapshot followed by pause does not double count");
    }

    private static void legacyTiming() {
        SessionStats old = new SessionStats(4, 240, false);
        old.start(1000); old.pause(3500);
        SessionStats restored = SessionStats.restore(old.serialize(4000));
        check(restored != null && !restored.isDurationKnown() && restored.elapsedMillis(9000) == 2500,
                "Only the measured part of an old game is retained, flagged as partial");
        GameHistory history = new GameHistory();
        history.add(entry(4, SnakeEngine.Mode.CLASSIC, 2, 4, restored.elapsedMillis(9000), restored.isDurationKnown()));
        check(history.totalGames() == 1 && history.knownDurationGames() == 0 && history.totalKnownDurationMillis() == 0,
                "Legacy result counts as a game without inventing a full play duration");
        GameHistory copy = new GameHistory();
        check(copy.restore(history.serialize()) && !copy.find(4).durationKnown, "Partial-time flag survives a restart");
    }

    private static void binding() {
        SnakeEngine engine = new SnakeEngine(24, 24, new Random(12));
        engine.start();
        SessionStats stats = new SessionStats(2, 0, true);
        String savedEngine = engine.serialize();
        check(!stats.matches(savedEngine), "Unbound timing cannot be attached to a random game");
        stats.bindTo(savedEngine);
        check(stats.matches(savedEngine) && !stats.matches(savedEngine + " "), "Exact engine snapshot matches");
        SessionStats copy = SessionStats.restore(stats.serialize(0));
        check(copy != null && copy.matches(savedEngine), "Binding survives metadata persistence");
        SnakeEngine restoredEngine = new SnakeEngine(24, 24, new Random(12));
        check(restoredEngine.restore(savedEngine), "Engine snapshot restores");
        check(restoredEngine.getState() == SnakeEngine.State.PAUSED
                && !copy.matches(restoredEngine.serialize()), "Binding must be checked against raw save before RUNNING becomes PAUSED");
        engine.step();
        check(!copy.matches(engine.serialize()), "A different position cannot reuse stale timing metadata");
        stats.bindTo(engine.serialize());
        check(stats.matches(engine.serialize()), "Latest checkpoint replaces the old binding");
        check(!stats.matches(null) && !stats.matches(""), "Missing saved state never matches");
    }

    private static void invalidTiming() {
        String[] invalid = {
                null, "", "SESSIONSTATS2|1|0|1|0|-", "SESSIONSTATS1|0|0|1|0|-",
                "SESSIONSTATS1|1|-1|1|0|-", "SESSIONSTATS1|1|0|2|0|-",
                "SESSIONSTATS1|1|0|1|-1|-", "SESSIONSTATS1|1|0|1|9223372036854775808|-",
                "SESSIONSTATS1|1|0|1|0|not-a-fingerprint", "SESSIONSTATS1|1|0|1|0|-|extra"
        };
        for (String saved : invalid) check(SessionStats.restore(saved) == null, "Malformed timing safely rejected");
        StringBuilder large = new StringBuilder();
        for (int i = 0; i < 300; i++) large.append('1');
        check(SessionStats.restore(large.toString()) == null, "Overlong metadata rejected");
        SessionStats session = new SessionStats(1, 0, true);
        boolean rejected = false;
        try { session.start(-1); } catch (IllegalArgumentException expected) { rejected = true; }
        check(rejected && !session.isRunning(), "Invalid clock cannot start timing");
    }

    private static void overflow() {
        SessionStats stats = new SessionStats(1, 0, true);
        stats.start(0); stats.pause(Long.MAX_VALUE - 10);
        stats.start(0); stats.pause(100);
        check(stats.elapsedMillis(0) == Long.MAX_VALUE, "Timing saturates instead of wrapping negative");
        SessionStats restored = SessionStats.restore(stats.serialize(0));
        check(restored != null && restored.elapsedMillis(1) == Long.MAX_VALUE, "Maximum elapsed time survives persistence");
        GameHistory history = new GameHistory();
        history.add(entry(1, SnakeEngine.Mode.WRAP, 1, 0, Long.MAX_VALUE, true));
        history.add(entry(2, SnakeEngine.Mode.WRAP, 1, 0, 1000, true));
        check(history.totalKnownDurationMillis() == Long.MAX_VALUE, "Lifetime timing also saturates safely");
        check(new GameHistory().restore(history.serialize()), "Saturated aggregates remain a valid save");
    }

    private static void integration() {
        GameHistory history = new GameHistory();
        SnakeEngine game = new SnakeEngine(24, 24, new Random(3310));
        game.reset(SnakeEngine.Mode.CLASSIC, 3);
        SessionStats stats = new SessionStats(history.allocateSessionId(), 120, true);
        game.start(); stats.start(1800);
        long clock = 1800;
        while (game.getState() == SnakeEngine.State.RUNNING) { clock += game.getStepMillis(); game.step(); }
        stats.pause(clock);
        GameHistory.Entry result = new GameHistory.Entry(stats.getSessionId(), 1800000000000L,
                game.getMode(), game.getLevel(), game.getScore(), game.getFoodsEaten(), game.getSnake().size(),
                stats.elapsedMillis(clock), stats.getPriorBest(), false, true, stats.isDurationKnown());
        check(history.add(result), "Actual finished engine state creates a valid history row");
        String savedGame = game.serialize();
        stats.bindTo(savedGame);
        SessionStats reloadedStats = SessionStats.restore(stats.serialize(clock));
        GameHistory reloadedHistory = new GameHistory();
        check(reloadedStats != null && reloadedStats.matches(savedGame) && reloadedHistory.restore(history.serialize()),
                "Coherent engine, timing and history snapshot restores");
        same(result, reloadedHistory.find(reloadedStats.getSessionId()));
        check(!reloadedHistory.add(result) && reloadedHistory.totalGames() == 1,
                "Reopening a finished game does not count it a second time");
    }

    private static void manySessions() {
        GameHistory history = new GameHistory();
        Random random = new Random(1200);
        long expectedGames = 0, expectedFoods = 0, expectedKnownGames = 0, expectedKnownMillis = 0;
        int longest = 0;
        for (int i = 1; i <= 1000; i++) {
            long id = history.allocateSessionId();
            check(id == i, "Session identity remains monotonic over restarts");
            if (random.nextInt(4) != 0) {
                int foods = random.nextInt(574);
                int level = 1 + random.nextInt(9);
                long elapsed = random.nextInt(300000);
                boolean known = random.nextBoolean();
                GameHistory.Entry result = entry(id, random.nextBoolean() ? SnakeEngine.Mode.WRAP : SnakeEngine.Mode.CLASSIC,
                        level, foods, elapsed, known);
                check(history.add(result) && !history.add(result), "Exactly one completion per session");
                expectedGames++; expectedFoods += foods; longest = Math.max(longest, foods + 3);
                if (known) { expectedKnownGames++; expectedKnownMillis += elapsed; }
            }
            if (i % 7 == 0) {
                GameHistory copy = new GameHistory();
                check(copy.restore(history.serialize()), "Periodic process restart preserves history");
                history = copy;
            }
            check(history.size() == Math.min(20, expectedGames) && history.totalGames() == expectedGames,
                    "Visible and lifetime counts remain consistent");
        }
        check(history.totalFoods() == expectedFoods && history.longestSnake() == longest, "Lifetime food and length statistics are exact");
        check(history.knownDurationGames() == expectedKnownGames && history.totalKnownDurationMillis() == expectedKnownMillis,
                "Partial timings are excluded from lifetime full-duration totals");
    }
}
