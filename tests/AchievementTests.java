package cz.belohoubek.hadrobyte.game;

import java.util.Random;
import static cz.belohoubek.hadrobyte.game.SnakeEngine.Mode;
import static cz.belohoubek.hadrobyte.game.Achievements.Badge;
import static cz.belohoubek.hadrobyte.game.Achievements.Badge.*;

/** Device-independent boundary, migration and save-format checks. */
public final class AchievementTests {
    private static int checks;
    private static void check(boolean ok, String reason) {
        checks++;
        if (!ok) throw new AssertionError(reason);
    }
    private final GameHistory history = new GameHistory();
    private final ArcadeStats stats = new ArcadeStats();
    private Achievements medals = new Achievements();

    private int finish(Mode mode, int level, int bites, int gems, int ms, int wraps, boolean late) {
        GameHistory.Entry e = new GameHistory.Entry(history.allocateSessionId(), 1, mode, level,
                level * 10 * (bites + gems * 2), bites, bites + 3, ms, 0, bites == 573, true, true);
        check(history.add(e), "History rejected the next game");
        stats.add(e);
        int before = medals.earned();
        int earned = medals.finish(e, wraps, late);
        check((before | earned) == medals.earned() && (before & earned) == 0, "Incorrect announcement");
        String saved = medals.serialize();
        check(medals.finish(e, wraps, late) == 0 && saved.equals(medals.serialize()), "Duplicate on resume");
        medals = Achievements.restore(saved, history, stats);
        check(saved.equals(medals.serialize()), "Progress round trip");
        return earned;
    }

    private void collection() {
        check(Badge.values().length == 32, "Badge count");
        for (Badge b : Badge.values()) {
            check(!b.title(true).isEmpty() && !b.title(false).isEmpty() && !b.goal(true).isEmpty()
                    && !b.goal(false).isEmpty() && b.target > 0, "Both languages for " + b);
        }
        check(finish(Mode.WRAP, 1, 0, 0, 500, 0, false) == 0, "Zero score awards");
        check(finish(Mode.WRAP, 1, 1, 0, 179999, 19, false) == BITE.bit(), "First bite");
        check(medals.value(ENDURANCE) == 179 && medals.value(WRAPS) == 19, "Early thresholds");
        int earned = finish(Mode.WRAP, 7, 10, 0, 180000, 20, false);
        check((earned & FAST.bit()) != 0 && (earned & WRAPS.bit()) != 0 && (earned & ENDURANCE.bit()) != 0, "Exact thresholds");
        finish(Mode.CLASSIC, 9, 573, 0, 600000, 0, false);
        finish(Mode.SPRINT, 3, 20, 5, 60000, 0, true);
        finish(Mode.GATES, 5, 10, 1, 40000, 0, false);
        finish(Mode.ISLANDS, 5, 10, 1, 40000, 0, false);
        for (int i = 0; i < 10; i++) finish(Mode.MAZE, 5, 40, 10, 120000, 0, false);
        for (int i = 18; i < 100; i++) finish(Mode.WRAP, 1, 1, 0, 6000, 0, false);
        check(medals.value(VETERAN) == 99 && medals.value(MASTER) == 30, "Master unlocked early");
        check(finish(Mode.WRAP, 1, 0, 0, 1000, 0, false) == (VETERAN.bit() | MASTER.bit()), "Simultaneous sign-bit award");
        check(medals.earned() == -1, "All 32 earned");
        for (Badge b : Badge.values()) check(medals.value(b) == b.target, "Progress not capped for " + b);
        String previous = history.serialize();
        Achievements migrated = Achievements.restore(null, history, stats);
        check(migrated.value(WRAPS) == 0 && migrated.value(CLUTCH) == 0, "Invented prior play");
        check(migrated.value(PERFECT) == 1 && migrated.value(GEM_RUSH) == 100, "Lifetime totals lost");
        check(Achievements.restore(medals.serialize() + "|0", history, stats).earned() == 0, "Unexpected saved fields");
        check(Achievements.restore("MEDALS1|oops", history, stats).earned() == 0, "Malformed collection");
        medals = Achievements.cleared(history);
        medals = Achievements.restore(medals.serialize(), history, stats);
        check(medals.earned() == 0 && previous.equals(history.serialize()), "Reset changed history");
        check(medals.finish(history.entries().get(0), 0, false) == 0, "Replayed pre-reset game");
        check(finish(Mode.WRAP, 1, 1, 0, 5000, 0, false) == BITE.bit(), "Old progress returned");
        check(medals.value(FEAST) == 1 && medals.value(VETERAN) == 1, "Reset must start at zero");
        GameHistory.Entry legacy = new GameHistory.Entry(102, 0, Mode.CLASSIC, 9, 0, 0, 3, 700000, 0, false, false, false);
        check(medals.finish(legacy, 0, false) == 0 && medals.value(UNSTOPPABLE) == 0, "Unknown time");
    }

    private static void moves() {
        SnakeEngine game = new SnakeEngine(24, 24, new Random(12));
        String raw = "SNAKE1|24|24|WRAP|PAUSED|3|0|0|RIGHT|2,2|23,12;22,12;21,12";
        check(game.restore(raw), "Wrap fixture");
        game.resume();
        for (int i = 0; i < 505; i++) game.step(i * 100L);
        check(game.crossings() == 20 && !game.lateDiamond(), "Wrap cap");
        int flags = game.roundFlags();
        check(game.restore(game.serialize()) && game.crossings() == 0, "Round defaults");
        game.restoreRoundFlags(flags);
        check(game.crossings() == 20, "Round restored");
        game.reset(Mode.CLASSIC, 1);
        game.restoreRoundFlags(20);
        check(game.roundFlags() == 0, "Invalid carryover");
        String diamond = "ARCADE1|24|24|ISLANDS|PAUSED|3|90|3|RIGHT|15,12|12,12;11,12;10,12;9,12;8,12;7,12|500|13,12|2100";
        for (int t : new int[]{1099, 1100, 2099, 2100}) {
            check(game.restore(diamond), "Diamond fixture");
            game.resume();
            game.step(t);
            check(game.lateDiamond() == (t >= 1100 && t < 2100), "Last second at " + t);
        }
    }

    public static void main(String[] args) {
        new AchievementTests().collection();
        moves();
        System.out.println("Achievement tests passed: " + checks + " checks");
    }
}
