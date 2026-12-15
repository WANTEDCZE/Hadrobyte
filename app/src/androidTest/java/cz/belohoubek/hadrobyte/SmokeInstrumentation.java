package cz.belohoubek.hadrobyte;

import android.accessibilityservice.AccessibilityService;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.Switch;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import cz.belohoubek.hadrobyte.game.SnakeEngine;

/**
 * Dependency-free device smoke test. Run only on a disposable emulator/test
 * device: this runner clears Hadrobyte's own preferences before launching.
 * No JUnit, AndroidX, network access or changes to other applications are used.
 *
 * adb shell am instrument -w \
 *   cz.belohoubek.hadrobyte.test/cz.belohoubek.hadrobyte.SmokeInstrumentation
 *
 * A success result is emitted only after every assertion and the final ready
 * state have passed. A failure includes its stack trace and RESULT_CANCELED.
 */
public final class SmokeInstrumentation extends Instrumentation {
    private static final long UI_TIMEOUT = 15000;
    private static final int[] CONTROL_IDS = {R.id.menu_button, R.id.action_button, R.id.center_button, R.id.sound_button, R.id.up_button, R.id.down_button, R.id.left_button, R.id.right_button};

    private MainActivity activity;
    private int assertions;
    private int cases;
    private final StringBuilder report = new StringBuilder();

    private interface Probe<T> { T get() throws Exception; }
    private interface Action { void run() throws Exception; }

    @Override public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        start();
    }

    @Override public void onStart() {
        super.onStart();
        Bundle result = new Bundle();
        try {
            runChecks();
            restoreReadyDefaults();
            result.putBoolean("passed", true);
            result.putBoolean("screenshot_ready", true);
            result.putInt("cases", cases);
            result.putInt("assertions", assertions);
            result.putString("device", Build.MODEL + "; Android API " + Build.VERSION.SDK_INT);
            result.putString("stream", "\nPASS: Hadrobyte Android smoke test\n" + report
                    + "Passed " + cases + " cases; " + assertions + " assertions.\n"
                    + "Saved screenshot state: Czech, open edges, speed 3, READY.\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable failure) {
            result.putBoolean("passed", false);
            result.putBoolean("screenshot_ready", false);
            result.putInt("cases_completed", cases);
            result.putInt("assertions", assertions);
            result.putString("stream", "\nFAIL: Hadrobyte Android smoke test\n" + report
                    + Log.getStackTraceString(failure));
            result.putString("failure", Log.getStackTraceString(failure));
            finish(Activity.RESULT_CANCELED, result);
        }
    }

    private void runChecks() throws Exception {
        SharedPreferences preferences = getTargetContext().getSharedPreferences("snake_retro", Context.MODE_PRIVATE);
        check(preferences.edit().clear().commit(), "Could not clear disposable test preferences");
        Intent launch = new Intent(getTargetContext(), MainActivity.class)
                .setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        Activity launched = startActivitySync(launch);
        check(launched instanceof MainActivity, "MainActivity did not launch");
        activity = (MainActivity) launched;
        ui(() -> activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
        await("focused, laid-out activity", () -> activity.hasWindowFocus() && foreground()
                && orientationReady(Configuration.ORIENTATION_PORTRAIT));
        ui(() -> {
            check(game().getState() == SnakeEngine.State.READY, "Fresh launch must be READY");
            check(game().getMode() == SnakeEngine.Mode.WRAP && game().getLevel() == 3, "Fresh defaults must be WRAP / level 3");
            check(field("czech", Boolean.class), "Fresh language must be Czech");
            check(activity.findViewById(R.id.game_board) instanceof GameBoardView, "Native game board is missing");
            assertLayout("initial portrait");
        });
        pass("fresh native launch, Czech defaults, visible safe controls");
        gestureRegressionChecks();
        await("all original audio samples preloaded", () -> sounds() != null && sounds().isReady());
        ui(() -> {
            check(sounds().getLoadedSampleCount() == SoundEffects.Cue.values().length,
                    "Not all sound assets decoded successfully");
            check(sounds().getFailedSampleCount() == 0, "A sound resource failed to load");
            check(field("sound", Boolean.class) && sounds().isEnabled(), "New installation should enable retro sounds");
            click(R.id.sound_button);
            check(!field("sound", Boolean.class) && !sounds().isEnabled()
                            && !preferences.getBoolean("sound", true),
                    "Mute did not update audio and the persisted preference");
            click(R.id.sound_button);
            check(field("sound", Boolean.class) && sounds().isEnabled()
                            && preferences.getBoolean("sound", false),
                    "Unmute did not update audio and the persisted preference");
        });
        pass("original sound samples preload; mute/unmute updates the player and saved preference");

        ui(() -> {
            click(R.id.action_button);
            check(countdown() == 3, "START must begin the three-count countdown");
            check(game().getState() == SnakeEngine.State.RUNNING, "Countdown must accept queued turns");
        });
        await("initial countdown completion", () -> countdown() == 0 && game().getState() == SnakeEngine.State.RUNNING);
        pass("START countdown completes and the game runs");

        ui(() -> {
            check(game().getDirection() == SnakeEngine.Direction.RIGHT, "Initial heading must be RIGHT");
            click(R.id.up_button);
        });
        await("UP button applied on a game tick", () -> countdown() == 0
                && game().getState() == SnakeEngine.State.RUNNING
                && game().getDirection() == SnakeEngine.Direction.UP);
        pass("UP direction button changes the moving snake's heading");

        String paused = onUi(() -> {
            click(R.id.action_button);
            check(game().getState() == SnakeEngine.State.PAUSED && countdown() == 0, "PAUSE must stop the clock");
            return game().serialize();
        });
        SystemClock.sleep(900); // Several normal game ticks, on the instrumentation thread.
        ui(() -> {
            check(paused.equals(game().serialize()), "Paused game changed while waiting");
            click(R.id.left_button);
            check(paused.equals(game().serialize()), "Direction input changed the paused game");
        });
        pass("PAUSE freezes the board and ignores movement input");

        final SnakeEngine.Cell beforeResume = onUi(() -> {
            SnakeEngine.Cell head = game().getSnake().get(0);
            click(R.id.action_button);
            check(countdown() == 3 && game().getState() == SnakeEngine.State.RUNNING, "RESUME must enter its countdown");
            click(R.id.left_button);
            check(game().getDirection() == SnakeEngine.Direction.UP, "Queued turn moved the snake before a tick");
            check(game().getSnake().get(0).equals(head), "Snake moved immediately during resume countdown");
            return head;
        });
        await("LEFT input buffered during resume countdown", () -> countdown() == 0
                && game().getState() == SnakeEngine.State.RUNNING
                && game().getDirection() == SnakeEngine.Direction.LEFT);
        ui(() -> check(game().getSnake().get(0).y == beforeResume.y,
                "Resume lost the queued LEFT input and advanced along the old heading"));
        pass("RESUME countdown retains a buffered LEFT turn");

        float[] swipe = onUi(() -> {
            check(game().getState() == SnakeEngine.State.RUNNING
                    && game().getDirection() == SnakeEngine.Direction.LEFT, "Swipe test must start while moving LEFT");
            View board = activity.findViewById(R.id.game_board);
            check(fullyVisible(board), "Board must be fully visible for injected swipe");
            int[] location = new int[2];
            board.getLocationOnScreen(location);
            float density = activity.getResources().getDisplayMetrics().density;
            float distance = Math.min(80 * density, board.getHeight() * .25f);
            check(distance >= 24 * density, "Board is too short for a meaningful swipe");
            return new float[]{location[0] + board.getWidth() * .5f,
                    location[1] + board.getHeight() * .5f, distance};
        });
        long touchDown = SystemClock.uptimeMillis();
        pointer(MotionEvent.ACTION_DOWN, touchDown, swipe[0], swipe[1]);
        SystemClock.sleep(60);
        pointer(MotionEvent.ACTION_MOVE, touchDown, swipe[0], swipe[1] + swipe[2]);
        SystemClock.sleep(60);
        pointer(MotionEvent.ACTION_UP, touchDown, swipe[0], swipe[1] + swipe[2]);
        await("real downward swipe applied", () -> countdown() == 0
                && game().getState() == SnakeEngine.State.RUNNING
                && game().getDirection() == SnakeEngine.Direction.DOWN);
        pass("injected touchscreen down/move/up swipe turns the moving snake DOWN");

        long shortDown = SystemClock.uptimeMillis();
        pointer(MotionEvent.ACTION_DOWN, shortDown, swipe[0], swipe[1]);
        pointer(MotionEvent.ACTION_UP, shortDown, swipe[0] + swipe[2], swipe[1]);
        await("terminal-only fast swipe applied", () -> countdown() == 0
                && game().getState() == SnakeEngine.State.RUNNING
                && game().getDirection() == SnakeEngine.Direction.RIGHT);
        pass("injected DOWN→UP without MOVE steers RIGHT instead of losing the swipe");

        check(getUiAutomation().performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME), "Android HOME action was rejected");
        await("automatic background pause", () -> !foreground()
                && game().getState() == SnakeEngine.State.PAUSED && countdown() == 0);
        ui(() -> check(!sounds().isForeground(), "Audio remained in foreground after HOME"));
        final String backgroundSave = onUi(() -> game().serialize());
        SystemClock.sleep(600);
        ui(() -> check(backgroundSave.equals(game().serialize()), "Background game kept moving"));
        Intent reopen = new Intent(getTargetContext(), MainActivity.class)
                .setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        getTargetContext().startActivity(reopen);
        await("return from HOME", () -> foreground() && activity.hasWindowFocus());
        ui(() -> {
            check(game().getState() == SnakeEngine.State.PAUSED && countdown() == 0, "Returning from HOME must stay paused");
            check(backgroundSave.equals(game().serialize()), "Returning from HOME changed the saved board");
            check(sounds().isForeground(), "Audio did not resume its foreground lifecycle");
        });
        pass("Android HOME pauses automatically; reopening preserves the paused game");

        ui(() -> click(R.id.menu_button));
        await("menu list", () -> dialog() != null && dialog().isShowing()
                && dialog().getListView() != null && dialog().getListView().getChildCount() >= 3);
        ui(() -> {
            ListView list = dialog().getListView();
            check(list.getAdapter().getCount() >= 3, "Menu is missing Settings");
            check("Nastavení".equals(String.valueOf(list.getAdapter().getItem(2))), "Settings is not menu item 2");
            View row = list.getChildAt(2 - list.getFirstVisiblePosition());
            check(row != null && row.isShown(), "Settings menu row is not visible");
            check(list.performItemClick(row, 2, list.getAdapter().getItemId(2)), "Settings menu item did not handle click");
        });
        await("Czech settings dialog", () -> findDialogButton("Jazyk:") != null
                && findDialogButton("Jazyk:").isLaidOut());
        ui(() -> {
            Switch responsive = dialog().findViewById(R.id.responsive_switch);
            check(responsive != null && responsive.isChecked(), "Responsive input should default ON");
            // CompoundButton toggles through OnCheckedChangeListener; its return value
            // reports an OnClickListener, which this switch intentionally does not need.
            responsive.performClick();
            check(!responsive.isChecked() && !field("responsiveTurns", Boolean.class),
                    "Classic timing setting was not applied");
            check(!preferences.getBoolean("responsive_turns", true),
                    "Classic timing setting was not persisted");
            responsive.performClick();
            check(responsive.isChecked() && field("responsiveTurns", Boolean.class),
                    "Responsive timing setting was not restored");
            check(preferences.getBoolean("responsive_turns", false),
                    "Responsive timing setting was not persisted");
            check(dialog().findViewById(R.id.sound_volume_slider) != null, "Sound volume control is missing");
        });
        pass("Settings exposes responsive/classic timing and the new sound volume control");
        ui(() -> {
            Button language = findDialogButton("Jazyk:");
            check(language != null, "Czech language toggle is missing");
            language.requestRectangleOnScreen(new Rect(0, 0, language.getWidth(), language.getHeight()), true);
        });
        await("language toggle scrolled into view", () -> fullyVisible(findDialogButton("Jazyk:")));
        ui(() -> check(findDialogButton("Jazyk:").performClick(), "Language toggle did not handle click"));
        await("English settings rebuilt", () -> !field("czech", Boolean.class)
                && "en".equals(preferences.getString("language", ""))
                && findDialogButton("Language: English") != null
                && dialog().getButton(AlertDialog.BUTTON_POSITIVE) != null
                && "Done".contentEquals(dialog().getButton(AlertDialog.BUTTON_POSITIVE).getText()));
        ui(() -> {
            check("MENU".contentEquals(((Button) activity.findViewById(R.id.menu_button)).getText()), "Main menu label did not switch to English");
            check("RESUME".contentEquals(((Button) activity.findViewById(R.id.action_button)).getText()), "Primary label did not switch to English");
            check(dialog().getButton(AlertDialog.BUTTON_POSITIVE).performClick(), "Done button did not close settings");
        });
        await("settings dismissed", () -> dialog() == null && activity.hasWindowFocus());
        ui(() -> check(game().getState() == SnakeEngine.State.PAUSED, "Changing language resumed the game"));
        pass("MENU → Settings → language toggle updates English UI and saved preference");

        ui(() -> {
            View menu = activity.findViewById(R.id.menu_button);
            menu.setFocusableInTouchMode(true);
            check(menu.requestFocus() && menu.hasFocus(), "Could not focus MENU for keyboard regression check");
        });
        sendKeyDownUpSync(KeyEvent.KEYCODE_SPACE);
        await("Space resumes while MENU has focus", () -> game().getState() == SnakeEngine.State.RUNNING);
        ui(() -> check(dialog() == null, "Focused MENU intercepted Space and opened a dialog"));
        sendKeyDownUpSync(KeyEvent.KEYCODE_SPACE);
        await("Space pauses while MENU has focus", () -> game().getState() == SnakeEngine.State.PAUSED && countdown() == 0);
        ui(() -> check(dialog() == null, "Focused MENU intercepted the second Space press"));
        pass("Space pauses/resumes globally even while MENU has keyboard focus");

        final String beforeRotation = onUi(() -> game().serialize());
        ui(() -> activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
        await("landscape configuration and layout", () -> orientationReady(Configuration.ORIENTATION_LANDSCAPE));
        ui(() -> {
            check(game().getState() == SnakeEngine.State.PAUSED && countdown() == 0, "Landscape rotation must remain paused");
            check(beforeRotation.equals(game().serialize()), "Landscape rotation changed the game");
            assertLayout("landscape");
        });
        pass("landscape preserves the paused game and safe ≥48dp controls");

        ui(() -> activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
        await("portrait configuration and layout", () -> orientationReady(Configuration.ORIENTATION_PORTRAIT));
        ui(() -> {
            check(game().getState() == SnakeEngine.State.PAUSED && countdown() == 0, "Portrait rotation must remain paused");
            check(beforeRotation.equals(game().serialize()), "Portrait rotation changed the game");
            assertLayout("final portrait");
        });
        pass("portrait preserves the paused game and safe ≥48dp controls");
    }

    /** Regressions for Android event batching and multitouch, using real MotionEvent objects. */
    private void gestureRegressionChecks() throws Exception {
        ui(() -> {
            GestureFixture f = new GestureFixture();
            f.simple(MotionEvent.ACTION_DOWN, 120, 120);
            f.simple(MotionEvent.ACTION_UP, 120, 40);
            check(f.accepted.size() == 1 && f.accepted.get(0) == SnakeEngine.Direction.UP,
                    "Short DOWN→UP swipe was discarded");
            check(f.clicks == 0, "Short swipe was mistaken for a board click");
        });
        pass("gesture regression: final UP coordinates are processed without a MOVE event");

        ui(() -> {
            GestureFixture f = new GestureFixture();
            f.simple(MotionEvent.ACTION_DOWN, 120, 160);
            MotionEvent batch = MotionEvent.obtain(f.time, f.time + 25, MotionEvent.ACTION_MOVE,
                    120 * f.density, 80 * f.density, 0);
            batch.addBatch(f.time + 30, 40 * f.density, 80 * f.density, 1, 1, 0);
            check(batch.getHistorySize() == 1, "Test motion was not batched");
            f.send(batch);
            f.simple(MotionEvent.ACTION_UP, 40, 80);
            check(f.accepted.size() == 2 && f.accepted.get(0) == SnakeEngine.Direction.UP
                            && f.accepted.get(1) == SnakeEngine.Direction.LEFT,
                    "Batched UP→LEFT corner lost a direction");
            f.engine.start();
            f.engine.step();
            check(f.engine.getDirection() == SnakeEngine.Direction.UP, "First queued corner was skipped");
            f.engine.step();
            check(f.engine.getDirection() == SnakeEngine.Direction.LEFT, "Second queued corner was skipped");
            check(f.clicks == 0, "Continuous corner was mistaken for a tap");
        });
        pass("gesture regression: historical MOVE samples retain both turns of a continuous corner");

        ui(() -> {
            GestureFixture f = new GestureFixture();
            f.simple(MotionEvent.ACTION_DOWN, 160, 160);
            f.simple(MotionEvent.ACTION_MOVE, 160, 80); // UP queued.
            f.simple(MotionEvent.ACTION_MOVE, 80, 80);  // LEFT queued; queue is full.
            f.simple(MotionEvent.ACTION_MOVE, 80, 160); // DOWN cannot be accepted yet.
            check(f.accepted.size() == 2, "Full queue unexpectedly accepted a third turn");
            f.engine.start();
            f.engine.step(); // Drain UP. LEFT remains, so DOWN is now a valid next corner.
            f.simple(MotionEvent.ACTION_MOVE, 80, 240); // Continue the very same DOWN stroke.
            check(f.accepted.size() == 3 && f.accepted.get(2) == SnakeEngine.Direction.DOWN,
                    "A rejected stroke stayed suppressed after the input queue drained");
            f.engine.step();
            check(f.engine.getDirection() == SnakeEngine.Direction.LEFT, "Buffered LEFT was replaced");
            f.engine.step();
            check(f.engine.getDirection() == SnakeEngine.Direction.DOWN, "Continued DOWN stroke was lost");
            f.simple(MotionEvent.ACTION_UP, 80, 240);
            check(f.clicks == 0, "Rejected/continued stroke was mistaken for a tap");
        });
        pass("gesture regression: a rejected full-queue turn can be accepted while the same stroke continues");

        ui(() -> {
            GestureFixture f = new GestureFixture();
            f.multi(MotionEvent.ACTION_DOWN, new int[]{5}, new float[]{120, 120});
            f.multi(MotionEvent.ACTION_POINTER_DOWN | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                    new int[]{5, 9}, new float[]{120, 120, 160, 140});
            f.multi(MotionEvent.ACTION_POINTER_UP,
                    new int[]{5, 9}, new float[]{120, 120, 160, 140});
            f.multi(MotionEvent.ACTION_MOVE, new int[]{9}, new float[]{160, 60});
            f.multi(MotionEvent.ACTION_UP, new int[]{9}, new float[]{160, 60});
            check(f.accepted.size() == 1 && f.accepted.get(0) == SnakeEngine.Direction.UP,
                    "Lifting the first finger abandoned the remaining pointer or caused a jump");
            check(f.clicks == 0, "Multitouch gesture produced an accidental click");
        });
        pass("gesture regression: active pointer transfers safely to the remaining finger");

        ui(() -> {
            GestureFixture f = new GestureFixture();
            f.simple(MotionEvent.ACTION_DOWN, 100, 100);
            f.simple(MotionEvent.ACTION_MOVE, 101, 100);
            f.simple(MotionEvent.ACTION_CANCEL, 101, 100);
            check(f.accepted.isEmpty() && f.clicks == 0, "Cancelled gesture changed the game");
            GestureFixture tap = new GestureFixture();
            tap.simple(MotionEvent.ACTION_DOWN, 100, 100);
            tap.simple(MotionEvent.ACTION_UP, 101, 101);
            check(tap.accepted.isEmpty() && tap.clicks == 1, "A small real tap no longer invokes the primary action");
        });
        pass("gesture regression: cancellation is inert and a small tap remains accessible");
    }

    private final class GestureFixture implements GameBoardView.Controls {
        final SnakeEngine engine = new SnakeEngine(24, 24, new Random(7));
        final List<SnakeEngine.Direction> accepted = new ArrayList<>();
        final GameBoardView view = new GameBoardView(activity, engine, this);
        final float density = activity.getResources().getDisplayMetrics().density;
        final long time = SystemClock.uptimeMillis();
        int clicks;
        int sequence;

        GestureFixture() {
            // A parent is required for the native touch interception contract.
            FrameLayout parent = new FrameLayout(activity);
            parent.addView(view);
            view.layout(0, 0, Math.round(300 * density), Math.round(300 * density));
        }

        @Override public boolean direction(SnakeEngine.Direction direction) {
            boolean queued = engine.queueDirection(direction);
            if (queued) accepted.add(direction);
            return queued;
        }
        @Override public void primaryAction() { clicks++; }

        void simple(int action, float x, float y) {
            send(MotionEvent.obtain(time, time + (++sequence) * 20L, action,
                    x * density, y * density, 0));
        }

        void multi(int action, int[] ids, float[] xy) {
            MotionEvent.PointerProperties[] properties = new MotionEvent.PointerProperties[ids.length];
            MotionEvent.PointerCoords[] coordinates = new MotionEvent.PointerCoords[ids.length];
            for (int i = 0; i < ids.length; i++) {
                properties[i] = new MotionEvent.PointerProperties();
                properties[i].id = ids[i];
                properties[i].toolType = MotionEvent.TOOL_TYPE_FINGER;
                coordinates[i] = new MotionEvent.PointerCoords();
                coordinates[i].x = xy[i * 2] * density;
                coordinates[i].y = xy[i * 2 + 1] * density;
                coordinates[i].pressure = 1;
                coordinates[i].size = 1;
            }
            send(MotionEvent.obtain(time, time + (++sequence) * 20L, action, ids.length,
                    properties, coordinates, 0, 0, 1, 1, 0, 0,
                    InputDevice.SOURCE_TOUCHSCREEN, 0));
        }

        void send(MotionEvent event) {
            event.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            try { check(view.onTouchEvent(event), "Game board rejected a native touch event"); }
            finally { event.recycle(); }
        }
    }

    /** Read each UI-owned value on the main thread; never block that thread. */
    private <T> T onUi(Probe<T> probe) throws Exception {
        final Object[] value = new Object[1];
        final Throwable[] error = new Throwable[1];
        runOnMainSync(() -> {
            try { value[0] = probe.get(); }
            catch (Throwable failure) { error[0] = failure; }
        });
        if (error[0] instanceof Error) throw (Error) error[0];
        if (error[0] instanceof Exception) throw (Exception) error[0];
        if (error[0] != null) throw new AssertionError(error[0]);
        @SuppressWarnings("unchecked") T result = (T) value[0];
        return result;
    }

    private void ui(Action action) throws Exception {
        onUi(() -> { action.run(); return null; });
    }

    private void await(String description, Probe<Boolean> condition) throws Exception {
        long deadline = SystemClock.uptimeMillis() + UI_TIMEOUT;
        while (SystemClock.uptimeMillis() < deadline) {
            if (onUi(condition)) return;
            SystemClock.sleep(40);
        }
        throw new AssertionError("Timed out waiting for " + description + " after " + UI_TIMEOUT + " ms");
    }

    private void check(boolean condition, String message) {
        assertions++;
        if (!condition) throw new AssertionError(message);
    }

    private void pass(String description) {
        cases++;
        report.append("PASS ").append(description).append('\n');
        Bundle progress = new Bundle();
        progress.putString("stream", "PASS " + description + "\n");
        sendStatus(1, progress);
    }

    /** Inject through Android's input dispatcher, rather than calling a view handler. */
    private void pointer(int action, long downTime, float x, float y) {
        MotionEvent event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0);
        event.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        try { sendPointerSync(event); }
        finally { event.recycle(); }
    }

    /** Call only on the main thread. */
    private void click(int id) {
        View view = activity.findViewById(id);
        check(view instanceof Button && view.isShown() && view.isEnabled(), "Button " + id + " is unavailable");
        check(view.performClick(), "Button " + id + " did not handle click");
    }

    private SnakeEngine game() throws Exception { return field("engine", SnakeEngine.class); }
    private SoundEffects sounds() throws Exception { return field("soundEffects", SoundEffects.class); }
    private int countdown() throws Exception { return field("countdown", Integer.class); }
    private boolean foreground() throws Exception { return field("foreground", Boolean.class); }
    private AlertDialog dialog() throws Exception { return field("activeDialog", AlertDialog.class); }

    private <T> T field(String name, Class<T> type) throws Exception {
        Field field = MainActivity.class.getDeclaredField(name);
        field.setAccessible(true);
        return type.cast(field.get(activity));
    }

    private void setField(String name, Object value) throws Exception {
        Field field = MainActivity.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(activity, value);
    }

    private void invoke(String name) throws Exception {
        Method method = MainActivity.class.getDeclaredMethod(name);
        method.setAccessible(true);
        try {
            method.invoke(activity);
        } catch (InvocationTargetException wrapped) {
            Throwable cause = wrapped.getCause();
            if (cause instanceof Error) throw (Error) cause;
            if (cause instanceof Exception) throw (Exception) cause;
            throw wrapped;
        }
    }

    private boolean orientationReady(int orientation) {
        View decor = activity.getWindow().getDecorView();
        View board = activity.findViewById(R.id.game_board);
        return activity.getResources().getConfiguration().orientation == orientation
                && ((orientation == Configuration.ORIENTATION_LANDSCAPE) == (decor.getWidth() > decor.getHeight()))
                && !decor.isLayoutRequested() && board != null && !board.isLayoutRequested()
                && board.getWidth() > 0 && decor.getRootWindowInsets() != null;
    }

    private Button findDialogButton(String prefix) throws Exception {
        AlertDialog current = dialog();
        if (current == null || !current.isShowing() || current.getWindow() == null) return null;
        return findButton(current.getWindow().getDecorView(), prefix);
    }

    private Button findButton(View view, String prefix) {
        if (view instanceof Button && ((Button) view).getText().toString().startsWith(prefix)) return (Button) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                Button match = findButton(group.getChildAt(i), prefix);
                if (match != null) return match;
            }
        }
        return null;
    }

    private boolean fullyVisible(View view) {
        if (view == null || !view.isShown() || view.getWidth() <= 0 || view.getHeight() <= 0) return false;
        Rect visible = new Rect();
        return view.getGlobalVisibleRect(visible) && visible.width() >= view.getWidth() - 1
                && visible.height() >= view.getHeight() - 1;
    }

    /** Check actual laid-out, unclipped hit areas, not just requested dimensions. */
    private void assertLayout(String description) {
        View decor = activity.getWindow().getDecorView();
        check(decor.getRootWindowInsets() != null, description + ": window insets unavailable");
        Insets insets = decor.getRootWindowInsets().getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        int[] origin = new int[2];
        decor.getLocationOnScreen(origin);
        Rect safe = new Rect(origin[0] + insets.left, origin[1] + insets.top,
                origin[0] + decor.getWidth() - insets.right, origin[1] + decor.getHeight() - insets.bottom);
        check(safe.width() > 0 && safe.height() > 0, description + ": empty usable window");
        View board = activity.findViewById(R.id.game_board);
        Rect boardBounds = assertVisibleWithin(board, safe, description + " board");
        int minimum = Math.round(48 * activity.getResources().getDisplayMetrics().density);
        List<Rect> previous = new ArrayList<Rect>();
        for (int id : CONTROL_IDS) {
            View control = activity.findViewById(id);
            Rect bounds = assertVisibleWithin(control, safe, description + " button " + id);
            check(control.isEnabled() && control.isClickable(), description + ": button " + id + " is not interactive");
            check(bounds.width() >= minimum - 1 && bounds.height() >= minimum - 1,
                    description + ": button " + id + " is below 48dp (" + bounds.width() + "×" + bounds.height() + "px)");
            check(!Rect.intersects(boardBounds, bounds), description + ": button " + id + " overlaps game board");
            for (Rect other : previous) check(!Rect.intersects(bounds, other), description + ": control hit areas overlap");
            previous.add(bounds);
        }
        report.append("  ").append(description).append(": ").append(decor.getWidth()).append('×')
                .append(decor.getHeight()).append("px; board ").append(boardBounds.width()).append('×')
                .append(boardBounds.height()).append("px; minimum control ").append(minimum).append("px\n");
    }

    private Rect assertVisibleWithin(View view, Rect safe, String description) {
        check(fullyVisible(view), description + " is missing, hidden or clipped");
        int[] position = new int[2];
        view.getLocationOnScreen(position);
        Rect bounds = new Rect(position[0], position[1], position[0] + view.getWidth(), position[1] + view.getHeight());
        check(bounds.left >= safe.left - 1 && bounds.top >= safe.top - 1
                        && bounds.right <= safe.right + 1 && bounds.bottom <= safe.bottom + 1,
                description + " extends under system bars or outside the screen: " + bounds + " / " + safe);
        return bounds;
    }

    /** Only reached after every behavioral test has passed. */
    private void restoreReadyDefaults() throws Exception {
        ui(() -> {
            check(dialog() == null, "Unexpected dialog before final screenshot reset");
            if (!field("sound", Boolean.class)) click(R.id.sound_button);
            SharedPreferences preferences = getTargetContext().getSharedPreferences("snake_retro", Context.MODE_PRIVATE);
            check(preferences.edit().clear().putString("language", "cs").putString("mode", "WRAP")
                    .putInt("level", 3).putBoolean("sound", true).putBoolean("haptics", true).commit(),
                    "Could not persist final defaults");
            setField("czech", true);
            setField("sound", true);
            setField("haptics", true);
            setField("nextLevel", 3);
            setField("nextMode", SnakeEngine.Mode.WRAP);
            invoke("resetGame");
            invoke("buildInterface");
        });
        await("final ready layout", () -> orientationReady(Configuration.ORIENTATION_PORTRAIT)
                && game().getState() == SnakeEngine.State.READY && countdown() == 0);
        ui(() -> {
            check(field("czech", Boolean.class) && game().getMode() == SnakeEngine.Mode.WRAP
                    && game().getLevel() == 3 && game().getScore() == 0, "Final screenshot defaults are incorrect");
            check("NABÍDKA".contentEquals(((Button) activity.findViewById(R.id.menu_button)).getText()), "Final screenshot is not Czech");
            check("START".contentEquals(((Button) activity.findViewById(R.id.action_button)).getText()), "Final screenshot is not ready to start");
            check(fullyVisible(activity.findViewById(R.id.game_board)), "Final screenshot board is not fully visible");
        });
    }
}
