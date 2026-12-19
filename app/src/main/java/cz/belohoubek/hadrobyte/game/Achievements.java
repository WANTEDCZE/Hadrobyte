package cz.belohoubek.hadrobyte.game;

import java.util.List;
import static cz.belohoubek.hadrobyte.game.SnakeEngine.Mode;

/** A separate, resettable local collection. Never retain individual moves or times of unlock. */
public final class Achievements {
    // The order defines the MEDALS1 save slots and four groups of eight.
    public enum Badge {
        BITE(1, "První sousto", "First bite", "Sněz první sousto.", "Eat your first bite."),
        TEN(10, "Malý hladovec", "Peckish", "Sněz 10 soust v jedné hře.", "Eat 10 bites in one game."),
        GEM(1, "Lovec diamantů", "Diamond hunter", "Seber první diamant.", "Collect your first diamond."),
        HUNDRED(100, "První stovka", "First hundred", "Získej 100 bodů v jedné hře.", "Score 100 points in one game."),
        SIX(6, "Všemi světy", "World tour", "Dohraj hru v každém ze šesti režimů.", "Finish a game in all six modes."),
        GAMES(10, "Desáté kolo", "Round ten", "Dokonči 10 her.", "Finish 10 games."),
        TAIL(15, "Dlouhán", "Long tail", "Dosáhni délky 15 políček.", "Grow to 15 cells."),
        SPRINT(1, "Do poslední sekundy", "To the last second", "Vydrž celý minutový Sprint.", "Survive a full 60-second Sprint."),

        FIFTY(50, "Padesátník", "Fifty strong", "Dosáhni délky 50 políček.", "Grow to 50 cells."),
        FIVE_HUNDRED(500, "Pětistovka", "High roller", "Získej 500 bodů v jedné hře.", "Score 500 points in one game."),
        WRAPS(20, "Bez hranic", "No borders", "Přejeď 20× přes okraj v jedné hře.", "Cross an edge 20 times in one game."),
        FIVE_GEMS(5, "Sběratel", "Collector", "Seber 5 diamantů v jedné hře.", "Collect 5 diamonds in one game."),
        HUNGRY(100, "Velký hlad", "Big appetite", "Sněz celkem 100 soust.", "Eat 100 bites in total."),
        ENDURANCE(180, "Vytrvalec", "Endurance", "Vydrž 3 minuty v jedné hře.", "Survive 3 minutes in one game."),
        MAZE(20, "Bludiště", "Pathfinder", "Sněz 20 soust v jednom Labyrintu.", "Eat 20 bites in a single Maze game."),
        FAST(500, "Rychlík", "Speedster", "Začni na rychlosti 7 a získej 500 bodů.", "Start at speed 7 and score 500 points."),

        THOUSAND(1000, "Tisícovka", "Four digits", "Získej 1 000 bodů v jedné hře.", "Score 1,000 points in one game."),
        ANACONDA(100, "Anakonda", "Anaconda", "Dosáhni délky 100 políček.", "Grow to 100 cells."),
        TEN_GEMS(10, "Diamantový král", "Diamond king", "Seber 10 diamantů v jedné hře.", "Collect 10 diamonds in one game."),
        VETERAN(100, "Veterán", "Veteran", "Dokonči 100 her.", "Finish 100 games."),
        MAZE_MASTER(1500, "Mistr labyrintu", "Maze master", "Získej 1 500 bodů v jednom Labyrintu.", "Score 1,500 in one Maze game."),
        CLUTCH(1, "Na poslední chvíli", "Just in time", "Seber diamant v poslední sekundě před zmizením.", "Grab a diamond in its final second."),
        UNSTOPPABLE(90, "Nezastavitelný", "Unstoppable", "Začni na rychlosti 9 a vydrž 90 sekund.", "Start at speed 9 and survive 90 seconds."),
        EXPLORER(3, "Průzkumník", "Explorer", "Sněz sousto na každé ze tří map s překážkami.", "Eat on each of the three obstacle maps."),

        LEGEND(150, "Hadí legenda", "Snake legend", "Dosáhni délky 150 políček.", "Grow to 150 cells."),
        TOP_SPEED(3000, "Absolutní rychlost", "Top speed", "Začni na rychlosti 9 a získej 3 000 bodů.", "Start at speed 9 and score 3,000 points."),
        GEM_RUSH(100, "Diamantová horečka", "Diamond rush", "Seber celkem 100 diamantů.", "Collect 100 diamonds in total."),
        FEAST(1000, "Nenasytný", "Insatiable", "Sněz celkem 1 000 soust.", "Eat 1,000 bites in total."),
        MARATHON(600, "Maratonec", "Marathon", "Vydrž 10 minut v jedné hře.", "Survive 10 minutes in one game."),
        ALL_MAPS(6, "Vládce map", "Map champion", "Získej v každém režimu alespoň 500 bodů v jedné hře.", "Score 500 points in one game in each mode."),
        PERFECT(1, "Dokonalá hra", "Perfect game", "Zaplň celou plochu v režimu Průchozí okraje nebo Pevné okraje.", "Fill the board in Open edges or Solid walls."),
        MASTER(31, "Hadrobyte Master", "Hadrobyte Master", "Získej všech 31 ostatních úspěchů.", "Unlock all 31 other achievements.");

        public final int target;
        private final String cs, en, goalCs, goalEn;
        Badge(int target, String cs, String en, String goalCs, String goalEn) {
            this.target = target;
            this.cs = cs; this.en = en;
            this.goalCs = goalCs; this.goalEn = goalEn;
        }
        public String title(boolean czech) { return czech ? cs : en; }
        public String goal(boolean czech) { return czech ? goalCs : goalEn; }
        public int tier() { return ordinal() / 8; }
        public int bit() { return 1 << ordinal(); }
        public boolean seconds() { return this == ENDURANCE || this == UNSTOPPABLE || this == MARATHON; }
    }

    private static final Badge[] ORDER = Badge.values();
    private final int[] values = new int[Badge.MASTER.ordinal()];
    private long lastRound;

    private static int limit(Badge b) {
        if (b == Badge.EXPLORER) return 7;
        if (b == Badge.SIX || b == Badge.ALL_MAPS) return 63;
        return b.target;
    }

    private void best(Badge b, long value) {
        int i = b.ordinal();
        values[i] = Math.max(values[i], (int) Math.min(value, b.target));
    }

    public int value(Badge b) {
        if (b == Badge.MASTER) return Integer.bitCount(earned() & Integer.MAX_VALUE);
        int n = values[b.ordinal()];
        return b == Badge.SIX || b == Badge.ALL_MAPS || b == Badge.EXPLORER ? Integer.bitCount(n) : n;
    }

    public int earned() {
        int mask = 0;
        for (Badge b : ORDER) {
            if (b != Badge.MASTER && value(b) >= b.target) mask |= b.bit();
        }
        return mask == Integer.MAX_VALUE ? mask | Badge.MASTER.bit() : mask;
    }

    private void totals(long games, long food, long gems, long length, long score, boolean sprint) {
        best(Badge.GAMES, games);
        best(Badge.VETERAN, games);
        best(Badge.BITE, food);
        best(Badge.HUNGRY, food);
        best(Badge.FEAST, food);
        best(Badge.GEM, gems);
        best(Badge.GEM_RUSH, gems);
        best(Badge.TAIL, length);
        best(Badge.FIFTY, length);
        best(Badge.ANACONDA, length);
        best(Badge.LEGEND, length);
        best(Badge.TEN, length - 3);
        best(Badge.HUNDRED, score);
        best(Badge.FIVE_HUNDRED, score);
        best(Badge.THOUSAND, score);
        if (sprint) best(Badge.SPRINT, 1);
    }

    /** Called once, only after the history has accepted a completed round. */
    public int finish(GameHistory.Entry e, int crossings, boolean lateDiamond) {
        if (e.sessionId <= lastRound) return 0;
        int previous = earned();
        lastRound = e.sessionId;
        totals(value(Badge.VETERAN) + 1, value(Badge.FEAST) + e.foods,
                value(Badge.GEM_RUSH) + e.bonuses(), e.length, e.score, e.timedOut());
        int mode = 1 << e.mode.ordinal();
        values[Badge.SIX.ordinal()] |= mode;
        if (e.score >= 500) values[Badge.ALL_MAPS.ordinal()] |= mode;
        if (e.foods > 0) values[Badge.EXPLORER.ordinal()] |= ArcadeStats.obstacleBit(e.mode);
        if (e.mode.wraps()) best(Badge.WRAPS, crossings);
        if (lateDiamond && e.bonuses() > 0) best(Badge.CLUTCH, 1);
        best(Badge.FIVE_GEMS, e.bonuses());
        best(Badge.TEN_GEMS, e.bonuses());
        if (e.mode == Mode.MAZE) {
            best(Badge.MAZE, e.foods);
            best(Badge.MAZE_MASTER, e.score);
        }
        if (e.level == 7) best(Badge.FAST, e.score);
        if (e.level == 9) best(Badge.TOP_SPEED, e.score);
        if (e.durationKnown) {
            long seconds = e.activeDurationMillis / 1000;
            best(Badge.ENDURANCE, seconds);
            best(Badge.MARATHON, seconds);
            if (e.level == 9) best(Badge.UNSTOPPABLE, seconds);
        }
        if (e.won && !e.mode.arcade()) best(Badge.PERFECT, 1);
        return earned() & ~previous;
    }

    public static Achievements cleared(GameHistory history) {
        Achievements result = new Achievements();
        result.lastRound = history.lastCompletedSessionId();
        return result;
    }

    public String serialize() {
        StringBuilder saved = new StringBuilder("MEDALS1|").append(lastRound);
        for (int n : values) saved.append('|').append(n);
        return saved.toString();
    }

    /** Only an absent key identifies an upgrade. Never replay a user's history after reset. */
    public static Achievements restore(String saved, GameHistory h, ArcadeStats stats) {
        if (saved == null) {
            Achievements a = new Achievements();
            List<GameHistory.Entry> rows = h.entries();
            for (int i = rows.size() - 1; i >= 0; --i) a.finish(rows.get(i), 0, false);
            a.totals(h.totalGames(), h.totalFoods(), stats.bonuses(), h.longestSnake(),
                    stats.highest(), stats.sprints() > 0);
            a.values[Badge.EXPLORER.ordinal()] |= stats.obstacleMask();
            for (Mode m : Mode.values()) {
                if ((stats.obstacleMask() & ArcadeStats.obstacleBit(m)) != 0)
                    a.values[Badge.SIX.ordinal()] |= 1 << m.ordinal();
            }
            if (stats.sprints() > 0) a.values[Badge.SIX.ordinal()] |= 1 << Mode.SPRINT.ordinal();
            if (h.longestSnake() == 24 * 24) a.best(Badge.PERFECT, 1);
            return a;
        }
        Achievements result = cleared(h);
        if (saved.length() > 384) return result;
        String[] parts = saved.split("\\|", -1);
        if (parts.length != result.values.length + 2 || !"MEDALS1".equals(parts[0])) return result;
        try {
            if (Long.parseLong(parts[1]) != result.lastRound) return result;
            for (int i = 0; i < result.values.length; ++i) {
                int n = Integer.parseInt(parts[i + 2]);
                if (n < 0 || n > limit(ORDER[i])) return cleared(h);
                result.values[i] = n;
            }
        } catch (NumberFormatException badData) { return cleared(h); }
        return result;
    }
}
