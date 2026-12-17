package cz.belohoubek.hadrobyte.game;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

import cz.belohoubek.hadrobyte.game.SnakeEngine.Cell;
import cz.belohoubek.hadrobyte.game.SnakeEngine.Direction;
import cz.belohoubek.hadrobyte.game.SnakeEngine.Mode;
import cz.belohoubek.hadrobyte.game.SnakeEngine.State;
import cz.belohoubek.hadrobyte.game.SnakeEngine.StepResult;

/** Deterministic behavioral checks runnable with a JDK, without Android or JUnit. */
public final class EngineTests {
    private static int cases;
    private static int assertions;

    public static void main(String[] args) {
        run("new game and state transitions", EngineTests::states);
        run("reset clears a previous game", EngineTests::reset);
        run("moving does not grow the snake", EngineTests::movement);
        run("food grows the snake and awards points", EngineTests::food);
        run("wall collision stops the game", EngineTests::wall);
        run("wrap mode crosses every board edge", EngineTests::wrap);
        run("self collision stops the game", EngineTests::selfCollision);
        run("the vacating tail is a legal destination", EngineTests::tail);
        run("quick turns and reversal rejection", EngineTests::turnBuffer);
        run("filling the board wins without a food-spawn loop", EngineTests::fullBoard);
        run("save and resume pause the game", EngineTests::roundTrip);
        run("corrupt saves are rejected atomically", EngineTests::corruptSaves);
        run("difficulty and gradual acceleration", EngineTests::speed);
        run("food placement is uniform over the available indices", EngineTests::foodPlacement);
        run("randomized play preserves board invariants", EngineTests::randomized);
        run("public collections and arguments are safe", EngineTests::publicContract);
        run("step deadlines do not accumulate frame-work drift", EngineTests::clockCadence);
        run("late frames never cause burst catch-up", EngineTests::clockOverrun);
        run("responsive turns respect spacing and real snake moves", EngineTests::responsiveClock);
        run("pause and restart discard stale clock deadlines", EngineTests::clockRestart);
        run("four pad sectors and a neutral center", EngineTests::padSectors);
        run("alternating thumbs, cancellation and ownership", EngineTests::padOwnership);
        run("pad double turns in 54 mode and speed combinations", EngineTests::padGameplay);
        run("terminal swipe samples and continuous corners", EngineTests::swipeSamples);
        run("pointer re-anchoring and cancellation prevent phantom turns", EngineTests::swipeLifecycle);
        run("a rejected swipe can retry after the turn queue drains", EngineTests::swipeQueueRetry);
        System.out.println("PASS: " + cases + " behavioral cases; " + assertions + " assertions.");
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

    private static SnakeEngine engine(int width, int height) {
        return new SnakeEngine(width, height, new Random(3310));
    }

    private static SnakeEngine fixture(int width, int height, Mode mode, int level,
                                       Direction direction, String food, String body) {
        SnakeEngine game = engine(width, height);
        int eaten = body.split(";").length - 3;
        String saved = "SNAKE1|" + width + "|" + height + "|" + mode + "|PAUSED|"
                + level + "|" + (eaten * level * 10) + "|" + eaten + "|" + direction
                + "|" + food + "|" + body;
        check(game.restore(saved), "Test fixture must be a valid position: " + saved);
        game.resume();
        return game;
    }

    private static void states() {
        SnakeEngine game = engine(24, 24);
        check(game.getState() == State.READY, "Ready before first start");
        check(game.getSnake().size() == 3 && game.getScore() == 0, "Initial body and score");
        String before = game.serialize();
        check(game.step() == StepResult.NONE && before.equals(game.serialize()), "Ready cannot advance");
        game.resume();
        check(game.getState() == State.READY, "Resume must not start a new game");
        game.start();
        check(game.getState() == State.RUNNING, "Start begins game");
        game.pause();
        before = game.serialize();
        check(game.step() == StepResult.NONE && before.equals(game.serialize()), "Paused cannot advance");
        check(!game.queueDirection(Direction.UP), "Paused input is ignored");
        game.start();
        check(game.getState() == State.PAUSED, "Start must not bypass pause");
        game.resume();
        check(game.getState() == State.RUNNING, "Explicit resume works");
    }

    private static void reset() {
        SnakeEngine game = fixture(6, 6, Mode.CLASSIC, 4, Direction.RIGHT,
                "3,2", "2,2;1,2;0,2");
        game.step();
        game.queueDirection(Direction.UP);
        game.reset(Mode.WRAP, 9);
        check(game.getState() == State.READY && game.getMode() == Mode.WRAP, "New mode and ready state");
        check(game.getLevel() == 9 && game.getScore() == 0 && game.getFoodsEaten() == 0, "Reset statistics");
        check(game.getSnake().size() == 3 && game.getDirection() == Direction.RIGHT, "Reset body and heading");
        game.start();
        game.step();
        check(game.getDirection() == Direction.RIGHT, "Reset discarded the old pending turn");
    }

    private static void movement() {
        SnakeEngine game = fixture(6, 6, Mode.CLASSIC, 1, Direction.RIGHT,
                "0,0", "3,3;2,3;1,3");
        check(game.step() == StepResult.MOVED, "Ordinary move result");
        check(game.getSnake().get(0).equals(new Cell(4, 3)), "Head moved exactly one cell");
        check(game.getSnake().get(2).equals(new Cell(2, 3)), "Tail advanced");
        check(game.getSnake().size() == 3 && game.getScore() == 0, "No growth or score without food");
    }

    private static void food() {
        SnakeEngine game = fixture(6, 6, Mode.CLASSIC, 4, Direction.RIGHT,
                "3,2", "2,2;1,2;0,2");
        check(game.step() == StepResult.ATE, "Eating reported");
        check(game.getScore() == 40 && game.getFoodsEaten() == 1, "Score uses selected difficulty");
        check(game.getSnake().size() == 4 && game.getSnake().get(3).equals(new Cell(0, 2)), "Eating retains tail");
        check(game.getFood() != null && !game.getSnake().contains(game.getFood()), "Next food occupies empty cell");
    }

    private static void wall() {
        SnakeEngine game = fixture(4, 4, Mode.CLASSIC, 2, Direction.RIGHT,
                "0,0", "3,1;2,1;1,1");
        List<Cell> body = new ArrayList<Cell>(game.getSnake());
        check(game.step() == StepResult.CRASHED, "Wall is fatal in classic mode");
        check(game.getState() == State.GAME_OVER && game.getSnake().equals(body), "Keep last valid board visible");
        check(game.step() == StepResult.NONE && !game.queueDirection(Direction.UP), "Finished games stay stopped");
        game.start();
        game.resume();
        check(game.getState() == State.GAME_OVER, "Only reset can restart a finished game");
    }

    private static void wrap() {
        SnakeEngine right = fixture(4, 4, Mode.WRAP, 1, Direction.RIGHT,
                "0,0", "3,1;2,1;1,1");
        check(right.step() == StepResult.MOVED && right.getSnake().get(0).equals(new Cell(0, 1)), "Right edge wraps");
        SnakeEngine left = fixture(4, 4, Mode.WRAP, 1, Direction.LEFT,
                "0,0", "0,1;1,1;2,1");
        check(left.step() == StepResult.MOVED && left.getSnake().get(0).equals(new Cell(3, 1)), "Left edge wraps");
        SnakeEngine up = fixture(4, 4, Mode.WRAP, 1, Direction.UP,
                "0,0", "1,0;1,1;1,2");
        check(up.step() == StepResult.MOVED && up.getSnake().get(0).equals(new Cell(1, 3)), "Top edge wraps");
        SnakeEngine down = fixture(4, 4, Mode.WRAP, 1, Direction.DOWN,
                "0,0", "1,3;1,2;1,1");
        check(down.step() == StepResult.MOVED && down.getSnake().get(0).equals(new Cell(1, 0)), "Bottom edge wraps");
        SnakeEngine restored = engine(4, 4);
        check(restored.restore(right.serialize()), "A body spanning an edge is a valid wrap save");
        check(!restored.restore(right.serialize().replace("|WRAP|", "|CLASSIC|")), "Same disconnected body is invalid in classic mode");
    }

    private static void selfCollision() {
        SnakeEngine game = fixture(4, 4, Mode.CLASSIC, 1, Direction.UP,
                "0,3", "2,1;2,2;1,2;1,1;1,0;2,0;3,0;3,1");
        check(game.queueDirection(Direction.LEFT), "Legal turn toward occupied body");
        check(game.step() == StepResult.CRASHED && game.getState() == State.GAME_OVER, "Body collision is fatal");
        SnakeEngine restored = engine(4, 4);
        check(restored.restore(game.serialize()) && restored.getState() == State.GAME_OVER, "Fatal turning position is restorable");
    }

    private static void tail() {
        SnakeEngine game = fixture(4, 4, Mode.CLASSIC, 1, Direction.UP,
                "0,0", "1,1;1,2;2,2;2,1");
        game.queueDirection(Direction.RIGHT);
        check(game.step() == StepResult.MOVED, "Entering vacating tail must not count as collision");
        check(game.getSnake().get(0).equals(new Cell(2, 1)), "Head moved into old tail position");
        check(game.getSnake().size() == 4 && new HashSet<Cell>(game.getSnake()).size() == 4, "No duplicate segments");
    }

    private static void turnBuffer() {
        SnakeEngine game = fixture(6, 6, Mode.CLASSIC, 1, Direction.RIGHT,
                "0,0", "3,3;2,3;1,3");
        check(!game.queueDirection(Direction.LEFT), "Cannot reverse current heading");
        check(!game.queueDirection(Direction.RIGHT), "Same heading consumes no buffer slot");
        check(game.queueDirection(Direction.UP), "First queued turn");
        check(!game.queueDirection(Direction.DOWN), "Cannot reverse last queued turn");
        check(game.queueDirection(Direction.LEFT), "Second queued turn");
        check(!game.queueDirection(Direction.DOWN), "Buffer limited to two turns");
        game.step();
        check(game.getDirection() == Direction.UP && game.getSnake().get(0).equals(new Cell(3, 2)), "First turn occurs on first tick");
        game.step();
        check(game.getDirection() == Direction.LEFT && game.getSnake().get(0).equals(new Cell(2, 2)), "Second turn occurs on second tick");
        game.queueDirection(Direction.UP);
        game.pause();
        game.resume();
        game.step();
        check(game.getDirection() == Direction.LEFT, "Pause discards stale input");
    }

    private static void fullBoard() {
        SnakeEngine game = fixture(4, 4, Mode.CLASSIC, 1, Direction.LEFT, "0,0",
                "1,0;2,0;3,0;3,1;2,1;1,1;0,1;0,2;1,2;2,2;3,2;3,3;2,3;1,3;0,3");
        check(game.step() == StepResult.WON, "Last food completes the board");
        check(game.getState() == State.WON && game.getSnake().size() == 16 && game.getFood() == null, "Full board has no food");
        check(game.getFoodsEaten() == 13 && game.getScore() == 130, "Final food still awards points");
        check(game.step() == StepResult.NONE, "Winning stops the game");
        SnakeEngine restored = engine(4, 4);
        check(restored.restore(game.serialize()) && restored.getState() == State.WON, "Victory can be restored");
    }

    private static void roundTrip() {
        SnakeEngine game = fixture(6, 6, Mode.CLASSIC, 3, Direction.RIGHT,
                "3,2", "2,2;1,2;0,2");
        game.step();
        game.queueDirection(Direction.UP);
        SnakeEngine restored = engine(6, 6);
        check(restored.restore(game.serialize()), "Running save accepted");
        check(restored.getState() == State.PAUSED, "Running save restored paused");
        check(restored.getSnake().equals(game.getSnake()) && restored.getFood().equals(game.getFood()), "Board preserved");
        check(restored.getScore() == game.getScore() && restored.getLevel() == game.getLevel(), "Statistics preserved");
        restored.resume();
        restored.step();
        check(restored.getDirection() == Direction.RIGHT, "Pending button press intentionally not persisted");
        game.reset(Mode.WRAP, 1);
        check(restored.restore(game.serialize()) && restored.getState() == State.READY, "Ready state preserved");
    }

    private static void corruptSaves() {
        SnakeEngine game = fixture(6, 6, Mode.CLASSIC, 2, Direction.RIGHT,
                "0,0", "3,3;2,3;1,3");
        String valid = game.serialize();
        String[] invalid = {
                null, "", "SNAKE2" + valid.substring(6), valid + "|extra",
                valid.replace("|6|6|", "|5|6|"),
                valid.replace("|CLASSIC|", "|UNKNOWN|"),
                valid.replace("|RUNNING|", "|UNKNOWN|"),
                valid.replace("|RUNNING|2|", "|RUNNING|0|"),
                valid.replace("|RUNNING|2|", "|RUNNING|10|"),
                valid.replace("|RUNNING|2|", "|RUNNING|-2|"),
                valid.replace("|2|0|0|RIGHT|", "|2|20|0|RIGHT|"),
                valid.replace("|2|0|0|RIGHT|", "|2|20|1|RIGHT|"),
                valid.replace("|RIGHT|", "|LEFT|"),
                valid.replace("|RIGHT|", "|UNKNOWN|"),
                valid.replace("|0,0|", "|3,3|"),
                valid.replace("|0,0|", "|6,0|"),
                valid.replace("|0,0|", "|-|"),
                valid.replace("|0,0|", "|0|"),
                valid.replace("|RUNNING|", "|WON|"),
                valid.replace("3,3;2,3;1,3", "3,3;2,3;3,3"),
                valid.replace("3,3;2,3;1,3", "3,3;0,3;1,3"),
                valid.replace("3,3;2,3;1,3", "6,3;2,3;1,3"),
                valid.replace("3,3;2,3;1,3", "3,3;2,3"),
                valid.replace("3,3;2,3;1,3", "3,3;2,3;1,3;"),
                valid.replace("|2|0|0|RIGHT|", "|2147483648|0|0|RIGHT|")
        };
        for (String corrupted : invalid) {
            check(!game.restore(corrupted), "Corrupt save rejected: " + corrupted);
            check(valid.equals(game.serialize()), "Rejected restore must be atomic");
        }
        StringBuilder oversized = new StringBuilder();
        for (int i = 0; i < 2048; i++) oversized.append('x');
        check(!game.restore(oversized.toString()), "Oversized input rejected before allocation");
        check(valid.equals(game.serialize()), "Oversized restore changes nothing");
    }

    private static void speed() {
        SnakeEngine game = engine(6, 6);
        int previous = Integer.MAX_VALUE;
        for (int level = 1; level <= 9; level++) {
            game.reset(Mode.CLASSIC, level);
            check(game.getStepMillis() < previous, "Every higher level starts faster");
            previous = game.getStepMillis();
        }
        StringBuilder body = new StringBuilder();
        int count = 0;
        for (int y = 0; y < 5; y++) {
            for (int offset = 0; offset < 6 && count < 28; offset++) {
                if (count > 0) body.append(';');
                body.append(y % 2 == 0 ? offset : 5 - offset).append(',').append(y);
                count++;
            }
        }
        SnakeEngine slow = fixture(6, 6, Mode.CLASSIC, 1, Direction.LEFT, "0,5", body.toString());
        SnakeEngine fast = fixture(6, 6, Mode.CLASSIC, 9, Direction.LEFT, "0,5", body.toString());
        check(slow.getStepMillis() == 275, "Gradual speed increase after 25 foods");
        check(fast.getStepMillis() == 65, "Acceleration has a playable floor");
    }

    private static void foodPlacement() {
        // Force each empty-cell index once. This checks coverage and avoids a
        // statistical test whose result could vary by chance.
        final HashSet<Cell> positions = new HashSet<Cell>();
        for (int index = 0; index < 13; index++) {
            final int choice = index;
            SnakeEngine game = new SnakeEngine(4, 4, new Random() {
                @Override public int nextInt(int bound) {
                    check(bound == 13, "Food chooser receives exact number of free cells");
                    return choice;
                }
            });
            check(!game.getSnake().contains(game.getFood()), "Food never overlaps initial body");
            positions.add(game.getFood());
        }
        check(positions.size() == 13, "Every free cell can be selected exactly once");
    }

    private static void randomized() {
        Random input = new Random(7353310);
        Direction[] directions = Direction.values();
        for (int run = 0; run < 80; run++) {
            SnakeEngine game = new SnakeEngine(10, 10, new Random(run));
            game.reset(run % 2 == 0 ? Mode.WRAP : Mode.CLASSIC, 1 + run % 9);
            game.start();
            for (int step = 0; step < 160 && game.getState() == State.RUNNING; step++) {
                if (input.nextBoolean()) game.queueDirection(directions[input.nextInt(4)]);
                game.step();
                List<Cell> body = game.getSnake();
                check(new HashSet<Cell>(body).size() == body.size(), "Body has unique cells");
                for (Cell cell : body) {
                    check(cell.x >= 0 && cell.x < 10 && cell.y >= 0 && cell.y < 10, "Body stays on board");
                }
                check(body.size() == 3 + game.getFoodsEaten(), "Growth equals food count");
                check(game.getScore() == game.getFoodsEaten() * game.getLevel() * 10, "Score remains consistent");
                check(game.getFood() == null || !body.contains(game.getFood()), "Food remains outside body");
                SnakeEngine restored = engine(10, 10);
                check(restored.restore(game.serialize()), "Every reached position is safely serializable");
                check(restored.getSnake().equals(body), "Restoring preserves actual gameplay body");
            }
        }
    }

    private static void publicContract() {
        SnakeEngine game = engine(4, 4);
        boolean immutable = false;
        try {
            game.getSnake().clear();
        } catch (UnsupportedOperationException expected) {
            immutable = true;
        }
        check(immutable && game.getSnake().size() == 3, "External callers cannot mutate body");
        check(!game.queueDirection(null), "Null input safely ignored");
        boolean rejected = false;
        try {
            new SnakeEngine(3, 4, new Random());
        } catch (IllegalArgumentException expected) {
            rejected = true;
        }
        check(rejected, "Impossible small initial boards rejected");
        rejected = false;
        String before = game.serialize();
        try {
            game.reset(Mode.WRAP, 10);
        } catch (IllegalArgumentException expected) {
            rejected = true;
        }
        check(rejected && before.equals(game.serialize()), "Invalid reset is atomic");
    }

    private static void clockCadence() {
        StepClock clock = new StepClock();
        clock.start(1000, 240);
        for (int step = 1; step <= 200; step++) {
            long expected = 1000L + step * 240;
            check(clock.nextStepAt() == expected, "Seven milliseconds of work cannot accumulate as drift");
            check(!clock.isDue(expected - 1) && clock.isDue(expected + 7), "Only a due callback may advance");
            clock.stepCompleted(expected + 7, 240);
        }
        clock.start(0, 240);
        clock.stepCompleted(240, 235);
        check(clock.nextStepAt() == 475, "Food acceleration applies to the next interval");
    }

    private static void clockOverrun() {
        StepClock clock = new StepClock();
        clock.start(1000, 240);
        check(clock.isDue(4000), "A late callback still owes exactly one current move");
        clock.stepCompleted(4000, 240);
        check(clock.nextStepAt() == 4240 && !clock.isDue(4000), "Missed beats are discarded, not replayed");
        check(!clock.isDue(4239), "No second move can sneak into the missed-frame gap");
        clock.start(0, 100);
        clock.stepCompleted(160, 100);
        check(clock.nextStepAt() == 260, "A 40 ms compressed interval is rescheduled safely");
        clock.start(0, 100);
        check(!clock.requestEarlyStep(150) && clock.nextStepAt() == 100, "Input does not postpone an overdue step");
    }

    private static void responsiveClock() {
        SnakeEngine game = fixture(8, 8, Mode.WRAP, 3, Direction.RIGHT,
                "0,0", "3,3;2,3;1,3");
        StepClock clock = new StepClock();
        clock.start(1000, game.getStepMillis());
        check(game.queueDirection(Direction.UP) && game.queueDirection(Direction.LEFT), "A pair of corners is buffered");
        check(game.getPendingTurnCount() == 2, "The queue remains bounded");
        for (int i = 0; i < 50; i++) {
            check(!game.queueDirection(Direction.DOWN), "Input spam cannot append a third corner");
        }
        check(clock.requestEarlyStep(1010) && clock.nextStepAt() == 1050, "First responsive turn respects minimum spacing");
        check(!clock.requestEarlyStep(1020) && clock.nextStepAt() == 1050, "Repeated input cannot postpone the first turn");
        check(!clock.isDue(1049), "No unchecked immediate move");
        game.step(); clock.stepCompleted(1050, game.getStepMillis());
        check(game.getSnake().get(0).equals(new Cell(3, 2)) && game.getDirection() == Direction.UP,
                "First corner moves a real grid cell before the second direction can apply");
        check(clock.requestEarlyStep(1050) && clock.nextStepAt() == 1100, "Second buffered turn waits another 50 ms");
        game.step(); clock.stepCompleted(1100, game.getStepMillis());
        check(game.getSnake().get(0).equals(new Cell(2, 2)) && game.getPendingTurnCount() == 0,
                "Second corner consumes a separate step, never a reversal at the same position");
        check(!game.queueDirection(Direction.RIGHT), "Responsive mode cannot bypass reversal protection");
        check(clock.nextStepAt() == 1340, "After corners, the chosen level supplies regular movement speed");
        clock.start(2000, 240);
        check(clock.nextStepAt() == 2240, "Classic timing stays unchanged without early-step requests");
    }

    private static void clockRestart() {
        StepClock clock = new StepClock();
        clock.start(100, 90);
        clock.requestEarlyStep(101);
        clock.stop();
        check(!clock.isRunning() && !clock.isDue(10000), "Background time cannot advance a stopped game");
        check(!clock.requestEarlyStep(10000), "Paused input cannot restart the timer");
        clock.resume(20000, 90);
        check(clock.nextStepAt() == 20090 && !clock.isDue(20000), "Resume begins with a fresh deadline");
        boolean rejected = false;
        try { clock.stepCompleted(20000, 90); }
        catch (IllegalStateException expected) { rejected = true; }
        check(rejected, "An accidental early callback cannot consume a move");
        check(clock.requestEarlyStep(20000) && clock.isDue(20000), "First turn after HOME waits for no synthetic step");
        clock.stepCompleted(20000, 90);
        clock.stop(); clock.resume(20005, 90);
        check(clock.requestEarlyStep(20006) && clock.nextStepAt() == 20050,
                "Very short pause must not bypass minimum spacing between two real steps");
        clock.stop(); clock.resume(38000, 240);
        check(!clock.isDue(38239) && clock.isDue(38240), "Classic resume receives one full interval, never catch-up steps");
        for (int i = 0; i < 50; i++) {
            long t = 50000 + 1000L * i;
            clock.stop(); clock.resume(t, 240);
            check(clock.requestEarlyStep(t) && clock.nextStepAt() == t, "Consecutive resumes stay responsive");
            clock.stepCompleted(t, 240);
            check(clock.nextStepAt() == t + 240, "One input restarts normal cadence");
        }
    }

    private static void padSectors() {
        PadTracker pad = new PadTracker();
        check(pad.begin(1,0,0)==null,"Center is neutral");
        check(pad.sample(1,.1f,-.1f)==null,"Jitter on thumb rest");
        check(pad.sample(1,.02f,-.23f)==Direction.UP,"Small initial slide");
        for (int n=0;n<100;n++) {
            check(pad.sample(1,.4f+n%3*.02f,-.4f)==null,"Wobble at seam generated a turn");
            check(pad.held()==Direction.UP,"Unstable sector");
        }
        check(pad.sample(1,.6f,-.38f)==Direction.RIGHT,"Deliberate slide across the seam");
        check(pad.sample(1,0,0)==null && pad.held()==null,"Center should clear highlight");
        check(pad.sample(1,0,.7f)==Direction.DOWN,"Down after crossing center");
        check(pad.sample(1,0,1.3f)==null && pad.held()==null,"Leaving pad clears it");
        check(pad.begin(9,.5f,-.5f)==null,"Exactly diagonal contact shouldn't guess");
        check(pad.sample(9,.43f,-.56f)==Direction.UP,"Disambiguated diagonal");
        for (int angle=0; angle<360; angle++) {
            double t = Math.toRadians(angle);
            Direction expected = Direction.values()[((angle+45)/90)%4];
            for (float r : new float[]{.35f,.7f,.95f}) {
                float x=(float)Math.sin(t)*r,y=-(float)Math.cos(t)*r;
                Direction d=pad.begin(2,x,y);
                check(d==(Math.abs(Math.abs(x)-Math.abs(y))<.035f ? null : expected),"Wrong sector");
                check(pad.sample(2,x,y)==null, "Stationary thumb repeated a turn");
            }
        }
    }

    private static void padOwnership() {
        PadTracker pad = new PadTracker();
        check(pad.begin(15,-.7f,0)==Direction.LEFT, "First thumb");
        check(pad.begin(23,0,.63f)==Direction.DOWN, "Second thumb takes control");
        check(pad.sample(15,0,-.8f)==null, "Older finger steered");
        pad.end(15);
        check(pad.held()==Direction.DOWN, "Unrelated release cleared highlight");
        pad.end(23);
        check(pad.sample(15,0,-.8f)==null, "An old finger took over");
        check(pad.begin(7,.5f,0)==Direction.RIGHT, "Fresh finger failed");
        pad.cancel();
        check(pad.sample(7,0,-.8f)==null && pad.held()==null, "Tap leaked past pause");
        check(pad.begin(2,Float.NaN,0)==null, "Invalid touch was accepted");
    }

    private static void padGameplay() {
        PadTracker pad = new PadTracker();
        for (Mode mode : Mode.values()) for (int level=1;level<=9;level++) {
            SnakeEngine engine = new SnakeEngine(24,24,new Random(44));
            engine.reset(mode,level); engine.start();
            check(!engine.queueDirection(pad.begin(0,-.7f,0)), "Reverse must not enter the queue");
            check(engine.queueDirection(pad.sample(0,0,-.7f)), "Up missed");
            check(engine.queueDirection(pad.sample(0,-.7f,0)), "Left missed");
            check(!engine.queueDirection(pad.sample(0,0,.7f)), "Third queued turn");
            engine.step();check(engine.getDirection()==Direction.UP,"First queued turn");
            engine.step();check(engine.getDirection()==Direction.LEFT,"Second queued turn");
            pad.end(0);
            engine.pause();
            check(!engine.queueDirection(pad.begin(0,0,.7f)), "Paused game moved");
            pad.cancel();
        }
    }

    private static void swipeSamples() {
        SwipeTracker swipe = new SwipeTracker(12);
        swipe.begin(100, 100);
        check(swipe.sample(100, 66) == Direction.UP, "A final UP coordinate alone recognizes a quick flick");
        check(swipe.sample(101, 30) == null, "An accepted straight stroke does not flood the game queue");
        check(swipe.sample(70, 30) == Direction.LEFT, "A continuous second corner needs no finger lift");
        check(swipe.sample(70, 60) == Direction.DOWN, "Historical samples can represent another corner");
        swipe.begin(100,100);
        check(swipe.sample(100,80)==Direction.UP,"Start vertical stroke");
        check(swipe.sample(114,67)==null,"Diagonal noise should not add a turn");
        check(swipe.sample(129,66)==Direction.RIGHT,"Intentional corner should turn");
        swipe.begin(0, 0);
        check(swipe.sample(4, 3) == null && swipe.sample(10, -2) == null, "Small touch jitter is not steering");
        check(swipe.sample(12, 0) == Direction.RIGHT, "Small movements accumulate to the actual threshold");
    }

    private static void swipeLifecycle() {
        SwipeTracker swipe = new SwipeTracker(12);
        check(swipe.sample(100, 100) == null, "Samples without DOWN are inert");
        swipe.begin(10, 10);
        swipe.sample(10, 40);
        swipe.end();
        check(swipe.sample(100, 100) == null, "CANCEL or UP ends tracking");
        swipe.begin(800, 700);
        check(swipe.sample(803, 700) == null, "A transferred pointer starts at its own position");
        check(swipe.sample(800, 680) == Direction.UP, "The remaining pointer can continue steering");
        check(swipe.sample(Float.NaN, 0) == null, "Invalid coordinates cannot corrupt the anchor");
    }

    private static void swipeQueueRetry() {
        SnakeEngine game = fixture(8, 8, Mode.WRAP, 1, Direction.RIGHT,
                "0,0", "3,3;2,3;1,3");
        game.queueDirection(Direction.UP); game.queueDirection(Direction.LEFT);
        SwipeTracker swipe = new SwipeTracker(12);
        swipe.begin(100, 100);
        Direction attempt = swipe.sample(100, 125);
        check(attempt == Direction.DOWN && !game.queueDirection(attempt), "A full queue rejects this stroke for now");
        swipe.retryLastDirection();
        game.step();
        attempt = swipe.sample(100, 150);
        check(attempt == Direction.DOWN && game.queueDirection(attempt),
                "Continuing the same finger movement retries after a slot becomes available");
        check(game.getPendingTurnCount() == 2, "Retry neither overflows nor clears earlier corners");
        game.step();
        check(game.getDirection() == Direction.LEFT, "The earlier accepted corner keeps its place");
        game.step();
        check(game.getDirection() == Direction.DOWN, "Retried stroke eventually executes in order");
    }
}
