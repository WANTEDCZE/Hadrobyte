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

    public enum Mode { CLASSIC, WRAP }
    public enum State { READY, RUNNING, PAUSED, GAME_OVER, WON }
    public enum StepResult { NONE, MOVED, ATE, CRASHED, WON }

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
        this.mode = mode;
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
    public StepResult step() {
        if (state != State.RUNNING) return StepResult.NONE;
        if (!turns.isEmpty()) direction = turns.removeFirst();

        Cell head = snake.get(0);
        int nextX = head.x + direction.dx;
        int nextY = head.y + direction.dy;
        if (mode == Mode.WRAP) {
            nextX = (nextX + columns) % columns;
            nextY = (nextY + rows) % rows;
        } else if (!inBounds(nextX, nextY)) {
            return crash();
        }

        Cell next = new Cell(nextX, nextY);
        boolean grows = next.equals(food);
        // The current tail vacates its cell on a non-growing move.
        int collisionLength = snake.size() - (grows ? 0 : 1);
        for (int i = 0; i < collisionLength; i++) {
            if (next.equals(snake.get(i))) return crash();
        }

        if (!grows) snake.remove(snake.size() - 1);
        snake.add(0, next);
        if (!grows) return StepResult.MOVED;

        foodsEaten++;
        score += level * 10;
        if (snake.size() == columns * rows) {
            food = null;
            state = State.WON;
            turns.clear();
            return StepResult.WON;
        }
        placeFood();
        return StepResult.ATE;
    }

    private StepResult crash() {
        state = State.GAME_OVER;
        turns.clear();
        // Leave the last valid board visible for the game-over screen.
        return StepResult.CRASHED;
    }

    /** Uniformly choose an empty cell; never retry random occupied positions. */
    private void placeFood() {
        int free = columns * rows - snake.size();
        if (free == 0) {
            food = null;
            return;
        }
        boolean[] occupied = new boolean[columns * rows];
        for (Cell cell : snake) occupied[cell.y * columns + cell.x] = true;
        int selected = random.nextInt(free);
        for (int index = 0; index < occupied.length; index++) {
            if (!occupied[index] && selected-- == 0) {
                food = new Cell(index % columns, index / columns);
                return;
            }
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
        out.append(SAVE_VERSION).append('|').append(columns).append('|').append(rows)
                .append('|').append(mode.name()).append('|').append(state.name())
                .append('|').append(level).append('|').append(score).append('|').append(foodsEaten)
                .append('|').append(direction.name()).append('|').append(food == null ? "-" : food)
                .append('|');
        for (int i = 0; i < snake.size(); i++) {
            if (i > 0) out.append(';');
            out.append(snake.get(i));
        }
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
            if (fields.length != 11 || !SAVE_VERSION.equals(fields[0])) return false;
            if (number(fields[1]) != columns || number(fields[2]) != rows) return false;
            Mode savedMode = Mode.valueOf(fields[3]);
            State savedState = State.valueOf(fields[4]);
            int savedLevel = number(fields[5]);
            int savedScore = number(fields[6]);
            int savedFoods = number(fields[7]);
            Direction savedDirection = Direction.valueOf(fields[8]);
            if (savedLevel < 1 || savedLevel > 9) return false;

            String[] cells = fields[10].split(";", -1);
            if (cells.length < INITIAL_LENGTH || cells.length > columns * rows) return false;
            if (savedFoods != cells.length - INITIAL_LENGTH || savedScore != savedFoods * savedLevel * 10) {
                return false;
            }
            List<Cell> restored = new ArrayList<Cell>(cells.length);
            Set<Cell> occupied = new HashSet<Cell>();
            for (String encoded : cells) {
                Cell cell = parseCell(encoded);
                if (!occupied.add(cell)) return false;
                if (!restored.isEmpty() && !adjacent(restored.get(restored.size() - 1), cell, savedMode)) {
                    return false;
                }
                restored.add(cell);
            }

            Cell savedFood = "-".equals(fields[9]) ? null : parseCell(fields[9]);
            boolean boardFull = restored.size() == columns * rows;
            if ((savedState == State.WON) != boardFull) return false;
            if (boardFull ? savedFood != null : savedFood == null) return false;
            if (savedFood != null && occupied.contains(savedFood)) return false;
            if (savedState == State.READY && savedFoods != 0) return false;
            // After a fatal turn the body still shows its last valid position,
            // so its head can legitimately face a different direction.
            if (savedState != State.GAME_OVER && !facesAwayFromNeck(restored, savedDirection, savedMode)) {
                return false;
            }

            // Commit only after every field and geometric invariant is valid.
            mode = savedMode;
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
        if (checkedMode == Mode.WRAP) {
            dx = Math.min(dx, columns - dx);
            dy = Math.min(dy, rows - dy);
        }
        return dx + dy == 1;
    }

    private boolean facesAwayFromNeck(List<Cell> body, Direction facing, Mode checkedMode) {
        Cell neck = body.get(1);
        int x = neck.x + facing.dx;
        int y = neck.y + facing.dy;
        if (checkedMode == Mode.WRAP) {
            x = (x + columns) % columns;
            y = (y + rows) % rows;
        }
        return body.get(0).x == x && body.get(0).y == y;
    }
}
