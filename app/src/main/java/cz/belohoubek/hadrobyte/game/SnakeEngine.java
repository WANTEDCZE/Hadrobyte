package cz.belohoubek.hadrobyte.game;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Small, deterministic Snake rules engine with no Android dependencies.
 * Call it from one thread. The UI controls the clock and calls step() once
 * per getStepMillis(); rendering never advances the game.
 */
public final class SnakeEngine {
    public enum Direction {
        UP(0, -1), RIGHT(1, 0), DOWN(0, 1), LEFT(-1, 0);

        public final int dx;
        public final int dy;

        Direction(int dx, int dy) {
            this.dx = dx;
            this.dy = dy;
        }

        private boolean isOpposite(Direction other) {
            return dx == -other.dx && dy == -other.dy;
        }
    }

    public static final long SPRINT_MS = 60_000, BONUS_MS = 8_000;

    public enum Mode {
        WRAP, CLASSIC, SPRINT, ISLANDS, GATES, MAZE;

        public boolean wraps() { return this == WRAP || this == SPRINT; }
        public boolean arcade() { return this != WRAP && this != CLASSIC; }
        public boolean hasWalls() { return this == GATES || this == ISLANDS || this == MAZE; }

        /** Shared by collisions, spawning and the actual map miniature in the selector. */
        public boolean wall(int x, int y) {
            switch (this) {
                case ISLANDS:
                    return (x >= 4 && x <= 6 || x >= 17 && x <= 19)
                            && (y >= 4 && y <= 6 || y >= 17 && y <= 19);
                case GATES:
                    return (x == 6 || x == 17) && (y >= 3 && y <= 9 || y >= 14 && y <= 20)
                            || (y == 6 || y == 17) && x >= 9 && x <= 14;
                case MAZE:
                    return (y == 3 && x <= 17) || (y == 20 && x >= 6)
                            || (y == 8 && x >= 6) || (y == 15 && x <= 17)
                            || (x == 3 && y >= 7 && y <= 11) || (x == 20 && y >= 12 && y <= 16);
                default: return false;
            }
        }

        public int obstacles() {
            if (!hasWalls()) return 0;
            int count = 0;
            for (int y = 0; y < 24; y++) for (int x = 0; x < 24; x++) if (wall(x, y)) count++;
            return count;
        }

        public static Mode fromName(String value) {
            try { return value == null ? WRAP : valueOf(value); }
            catch (IllegalArgumentException ex) { return WRAP; }
        }
    }

    /** A bonus grows the body once but pays three times the normal score. */
    public static boolean validScore(Mode mode, int level, int foods, int score) {
        if (level < 1 || level > 9 || foods < 0 || foods > 16381 || score < 0) return false;
        int extra = score - foods * level * 10;
        return extra == 0 || (mode.arcade() && extra > 0 && extra % (20 * level) == 0
                && extra / (20 * level) <= foods / 4);
    }
    public enum State { READY, RUNNING, PAUSED, GAME_OVER, WON }
    public enum StepResult { NONE, MOVED, ATE, BONUS, CRASHED, TIME_UP, WON }

    /** Immutable board coordinate. (0, 0) is the upper-left cell. */
    public static final class Cell {
        public final int x;
        public final int y;

        public Cell(int x, int y) {
            this.x = x;
            this.y = y;
        }

        @Override public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Cell)) return false;
            Cell cell = (Cell) other;
            return x == cell.x && y == cell.y;
        }

        @Override public int hashCode() {
            return 31 * x + y;
        }

        @Override public String toString() {
            return x + "," + y;
        }
    }

    private static final String SAVE_VERSION = "SNAKE1";
    private static final int INITIAL_LENGTH = 3;
    private static final int[] STEP_MILLIS = {300, 270, 240, 215, 190, 165, 140, 115, 90};

    private final int columns;
    private final int rows;
    private final Random random;
    private final ArrayList<Cell> snake = new ArrayList<Cell>();
    private final List<Cell> readOnlySnake = Collections.unmodifiableList(snake);
    private final Deque<Direction> turns = new ArrayDeque<Direction>(2);

    private Mode mode;
    private State state;
    private Direction direction;
    private Cell food;
    private int level;
    private int score;
    private int foodsEaten;
    private Cell bonus;
    private long elapsed, bonusUntil;
    private int capacity;

    public SnakeEngine(int columns, int rows, Random random) {
        if (columns < 4 || rows < 4 || columns > 128 || rows > 128) {
            throw new IllegalArgumentException("Board dimensions must be 4..128 cells.");
        }
        if (random == null) throw new NullPointerException("random");
        this.columns = columns;
        this.rows = rows;
        this.random = random;
        reset(Mode.CLASSIC, 5);
    }

    /** Prepare a new game without starting its clock. */
    public void reset(Mode mode, int level) {
        if (mode == null) throw new NullPointerException("mode");
        if (level < 1 || level > 9) throw new IllegalArgumentException("Level must be 1..9.");
        if (mode.arcade() && (columns != 24 || rows != 24)) throw new IllegalArgumentException("Arcade requires 24x24");
        bonus = null;
        elapsed = bonusUntil = 0;
        capacity = columns * rows - mode.obstacles();
        this.mode = mode;
        roundFlags = 0;
        this.level = level;
        state = State.READY;
        direction = Direction.RIGHT;
        score = 0;
        foodsEaten = 0;
        turns.clear();
        snake.clear();
        int x = columns / 2;
        int y = rows / 2;
        for (int i = 0; i < INITIAL_LENGTH; i++) snake.add(new Cell(x - i, y));
        placeFood();
    }

    public void start() {
        if (state == State.READY) state = State.RUNNING;
    }

    /** Buffered gestures are discarded so resume cannot cause a surprise turn. */
    public void pause() {
        if (state == State.RUNNING) {
            state = State.PAUSED;
            turns.clear();
        }
    }

    public void resume() {
        if (state == State.PAUSED) state = State.RUNNING;
    }

    /**
     * Buffer up to two distinct, legal turns. Checking against the last queued
     * direction makes a quick UP, LEFT gesture work without permitting an
     * immediate reversal. Input is accepted while ready or running only.
     */
    public boolean queueDirection(Direction next) {
        if (next == null || (state != State.READY && state != State.RUNNING)) return false;
        Direction previous = turns.isEmpty() ? direction : turns.peekLast();
        if (next == previous || next.isOpposite(previous) || turns.size() == 2) return false;
        turns.addLast(next);
        return true;
    }

    /** Advance by exactly one cell, returning the event for audio and haptics. */
    public StepResult step() { return step(elapsed); }

    /** Active milliseconds since the end of the first countdown, excluding pauses. */
    public StepResult advanceTime(long playMillis) {
        if (!mode.arcade() || state != State.RUNNING) return StepResult.NONE;
        elapsed = Math.max(elapsed, playMillis);
        if (bonus != null && elapsed >= bonusUntil) clearBonus();
        if (mode == Mode.SPRINT && elapsed >= SPRINT_MS) {
            elapsed = SPRINT_MS;
            state = State.GAME_OVER;
            turns.clear();
            clearBonus();
            return StepResult.TIME_UP;
        }
        return StepResult.NONE;
    }

    // Separate from the stable board format. The activity binds these to a session.
    private static final int LATE = 32;
    private int roundFlags;
    public int roundFlags() { return roundFlags; }
    public int crossings() { return roundFlags & (LATE - 1); }
    public boolean lateDiamond() { return (roundFlags & LATE) != 0; }
    public void restoreRoundFlags(int flags) {
        int count = flags & (LATE - 1);
        if (flags < 0 || flags >= 2 * LATE || count > 20 || (count > 0 && !mode.wraps())
                || ((flags & LATE) != 0 && getBonuses() == 0)) return;
        roundFlags = flags;
    }

    private void clearBonus() { bonus = null; bonusUntil = 0; }
    public Cell getBonus() { return bonus; }
    public int getBonuses() { return (score / (10 * level) - foodsEaten) / 2; }
    public long bonusLeft() { return Math.max(0, bonusUntil - elapsed); }
    public long sprintLeft() { return Math.max(0, SPRINT_MS - elapsed); }
    public long activeMillis() { return elapsed; }
    public boolean timeUp() { return mode == Mode.SPRINT && elapsed == SPRINT_MS; }

    public StepResult step(long playMillis) {
        if (advanceTime(playMillis) == StepResult.TIME_UP) return StepResult.TIME_UP;
        if (state != State.RUNNING) return StepResult.NONE;
        if (!turns.isEmpty()) direction = turns.removeFirst();

        Cell head = snake.get(0);
        int nextX = head.x + direction.dx;
        int nextY = head.y + direction.dy;
        if (mode.wraps()) {
            nextX = (nextX + columns) % columns;
            nextY = (nextY + rows) % rows;
        } else if (!inBounds(nextX, nextY)) {
            return crash();
        }

        Cell next = new Cell(nextX, nextY);
        if (mode.wall(nextX, nextY)) return crash();
        boolean special = next.equals(bonus);
        boolean grows = next.equals(food) || special;
        // The current tail vacates its cell on a non-growing move.
        int collisionLength = snake.size() - (grows ? 0 : 1);
        for (int i = 0; i < collisionLength; i++) {
            if (next.equals(snake.get(i))) return crash();
        }

        if (mode.wraps() && crossings() < 20 &&
                (Math.abs(head.x - nextX) > 1 || Math.abs(head.y - nextY) > 1)) roundFlags++;
        if (!grows) snake.remove(snake.size() - 1);
        snake.add(0, next);
        if (!grows) return StepResult.MOVED;

        foodsEaten++;
        score += level * (special ? 30 : 10);
        if (special) {
            if (bonusLeft() <= 1000) roundFlags |= LATE;
            clearBonus();
            return StepResult.BONUS;
        }
        if (snake.size() == capacity) {
            food = null;
            state = State.WON;
            turns.clear();
            return StepResult.WON;
        }
        if (capacity - snake.size() <= 1) clearBonus();
        placeFood();
        if (mode.arcade() && (foodsEaten - getBonuses()) % 3 == 0 && capacity - snake.size() > 1) {
            bonus = randomFree(food);
            bonusUntil = elapsed + BONUS_MS;
        }
        return StepResult.ATE;
    }

    private StepResult crash() {
        clearBonus();
        state = State.GAME_OVER;
        turns.clear();
        // Leave the last valid board visible for the game-over screen.
        return StepResult.CRASHED;
    }

    /** Uniformly choose an empty cell; never retry random occupied positions. */
    private void placeFood() { food = randomFree(bonus); }

    private Cell randomFree(Cell excluded) {
        int free = capacity - snake.size() - (excluded == null ? 0 : 1);
        if (free <= 0) return null;
        boolean[] occupied = new boolean[columns * rows];
        for (Cell cell : snake) occupied[cell.y * columns + cell.x] = true;
        if (excluded != null) occupied[excluded.y * columns + excluded.x] = true;
        int selected = random.nextInt(free);
        for (int index = 0; index < occupied.length; index++) {
            if (!occupied[index] && !mode.wall(index % columns, index / columns) && selected-- == 0)
                return new Cell(index % columns, index / columns);
        }
        throw new IllegalStateException("No empty food cell.");
    }

    /** A live, read-only view, ordered from the head to the tail. */
    public List<Cell> getSnake() { return readOnlySnake; }
    public Cell getFood() { return food; }
    public int getScore() { return score; }
    public int getFoodsEaten() { return foodsEaten; }
    public int getLevel() { return level; }
    public State getState() { return state; }
    public Mode getMode() { return mode; }
    public Direction getDirection() { return direction; }
    /** Number of accepted turns waiting for separate future moves (always 0..2). */
    public int getPendingTurnCount() { return turns.size(); }
    public int getColumns() { return columns; }
    public int getRows() { return rows; }

    /** Gentle acceleration every five foods, with a fixed playable lower bound. */
    public int getStepMillis() {
        return Math.max(65, STEP_MILLIS[level - 1] - (foodsEaten / 5) * 5);
    }

    /**
     * Versioned, locale-independent text. No platform serializer is required.
     * Pending button presses are deliberately not persisted. Fields are:
     * version|columns|rows|mode|state|level|score|foods|direction|food|body.
     * Cells are x,y; the head-first body uses semicolons between cells.
     */
    public String serialize() {
        StringBuilder out = new StringBuilder(128 + snake.size() * 8);
        out.append(mode.arcade() ? "ARCADE1" : SAVE_VERSION).append('|').append(columns).append('|').append(rows)
                .append('|').append(mode.name()).append('|').append(state.name())
                .append('|').append(level).append('|').append(score).append('|').append(foodsEaten)
                .append('|').append(direction.name()).append('|').append(food == null ? "-" : food)
                .append('|');
        for (int i = 0; i < snake.size(); i++) {
            if (i > 0) out.append(';');
            out.append(snake.get(i));
        }
        if (mode.arcade()) out.append('|').append(elapsed).append('|')
                .append(bonus == null ? "-" : bonus).append('|').append(bonusUntil);
        return out.toString();
    }

    /**
     * Atomically restore a validated save for this board. A running save is
     * restored PAUSED, so time spent outside the app never kills the player.
     * Invalid, truncated, future-version or mismatched saves leave this engine
     * completely unchanged and return false.
     */
    public boolean restore(String saved) {
        if (saved == null || saved.length() > 256 + columns * rows * 12) return false;
        try {
            String[] fields = saved.split("\\|", -1);
            boolean arcade = "ARCADE1".equals(fields[0]);
            if (arcade ? fields.length != 14 || columns != 24 || rows != 24
                    : fields.length != 11 || !SAVE_VERSION.equals(fields[0])) return false;
            if (number(fields[1]) != columns || number(fields[2]) != rows) return false;
            Mode savedMode = Mode.valueOf(fields[3]);
            if (savedMode.arcade() != arcade) return false;
            int savedCapacity = columns * rows - savedMode.obstacles();
            State savedState = State.valueOf(fields[4]);
            int savedLevel = number(fields[5]);
            int savedScore = number(fields[6]);
            int savedFoods = number(fields[7]);
            Direction savedDirection = Direction.valueOf(fields[8]);
            if (savedLevel < 1 || savedLevel > 9) return false;

            String[] cells = fields[10].split(";", -1);
            if (cells.length < INITIAL_LENGTH || cells.length > savedCapacity) return false;
            if (savedFoods != cells.length - INITIAL_LENGTH || !validScore(savedMode, savedLevel, savedFoods, savedScore)) {
                return false;
            }
            List<Cell> restored = new ArrayList<Cell>(cells.length);
            Set<Cell> occupied = new HashSet<Cell>();
            for (String encoded : cells) {
                Cell cell = parseCell(encoded);
                if (savedMode.wall(cell.x, cell.y) || !occupied.add(cell)) return false;
                if (!restored.isEmpty() && !adjacent(restored.get(restored.size() - 1), cell, savedMode)) {
                    return false;
                }
                restored.add(cell);
            }

            Cell savedFood = "-".equals(fields[9]) ? null : parseCell(fields[9]);
            boolean boardFull = restored.size() == savedCapacity;
            if ((savedState == State.WON) != boardFull) return false;
            if (boardFull ? savedFood != null : savedFood == null) return false;
            if (savedFood != null && (occupied.contains(savedFood) || savedMode.wall(savedFood.x, savedFood.y))) return false;
            if (savedState == State.READY && savedFoods != 0) return false;
            // After a fatal turn the body still shows its last valid position,
            // so its head can legitimately face a different direction.
            if (savedState != State.GAME_OVER && !facesAwayFromNeck(restored, savedDirection, savedMode)) {
                return false;
            }

            long active = arcade ? Long.parseLong(fields[11]) : 0;
            long deadline = arcade ? Long.parseLong(fields[13]) : 0;
            Cell extra = arcade && !"-".equals(fields[12]) ? parseCell(fields[12]) : null;
            if (active < 0 || active > Long.MAX_VALUE - BONUS_MS || deadline < 0
                    || savedState == State.READY && active != 0) return false;
            if (savedMode == Mode.SPRINT && (active > SPRINT_MS
                    || active == SPRINT_MS && savedState != State.GAME_OVER)) return false;
            if (extra == null ? deadline != 0 : deadline <= active || deadline - active > BONUS_MS
                    || savedFoods - (savedScore / (savedLevel * 10) - savedFoods) / 2 < 3
                    || occupied.contains(extra) || extra.equals(savedFood) || savedMode.wall(extra.x, extra.y)
                    || savedState == State.GAME_OVER || savedState == State.WON) return false;

            // Commit only after every field and geometric invariant is valid.
            mode = savedMode;
            roundFlags = 0;
            bonus = extra;
            capacity = savedCapacity;
            elapsed = active;
            bonusUntil = deadline;
            state = savedState == State.RUNNING ? State.PAUSED : savedState;
            level = savedLevel;
            score = savedScore;
            foodsEaten = savedFoods;
            direction = savedDirection;
            food = savedFood;
            snake.clear();
            snake.addAll(restored);
            turns.clear();
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static int number(String value) {
        if (value.length() == 0 || value.length() > 10) throw new IllegalArgumentException("Invalid integer.");
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) < '0' || value.charAt(i) > '9') throw new IllegalArgumentException("Invalid integer.");
        }
        return Integer.parseInt(value);
    }

    private Cell parseCell(String value) {
        String[] parts = value.split(",", -1);
        if (parts.length != 2) throw new IllegalArgumentException("Invalid cell.");
        int x = number(parts[0]);
        int y = number(parts[1]);
        if (!inBounds(x, y)) throw new IllegalArgumentException("Cell outside board.");
        return new Cell(x, y);
    }

    private boolean inBounds(int x, int y) {
        return x >= 0 && x < columns && y >= 0 && y < rows;
    }

    private boolean adjacent(Cell a, Cell b, Mode checkedMode) {
        int dx = Math.abs(a.x - b.x);
        int dy = Math.abs(a.y - b.y);
        if (checkedMode.wraps()) {
            dx = Math.min(dx, columns - dx);
            dy = Math.min(dy, rows - dy);
        }
        return dx + dy == 1;
    }

    private boolean facesAwayFromNeck(List<Cell> body, Direction facing, Mode checkedMode) {
        Cell neck = body.get(1);
        int x = neck.x + facing.dx;
        int y = neck.y + facing.dy;
        if (checkedMode.wraps()) {
            x = (x + columns) % columns;
            y = (y + rows) % rows;
        }
        return body.get(0).x == x && body.get(0).y == y;
    }
}
