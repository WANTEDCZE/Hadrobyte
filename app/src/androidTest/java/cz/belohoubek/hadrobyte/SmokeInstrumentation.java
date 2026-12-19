package cz.belohoubek.hadrobyte;

import android.accessibilityservice.AccessibilityService;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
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
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Switch;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import cz.belohoubek.hadrobyte.game.SnakeEngine;
import cz.belohoubek.hadrobyte.game.GameHistory;
import cz.belohoubek.hadrobyte.game.Achievements;
import cz.belohoubek.hadrobyte.game.SessionStats;
import cz.belohoubek.hadrobyte.game.StepClock;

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
    private static final int[] CONTROL_IDS = {R.id.menu_button, R.id.choose_game, R.id.action_button, R.id.sound_button, R.id.records_button, R.id.settings_button, R.id.up_button, R.id.down_button, R.id.left_button, R.id.right_button};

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
        mapShortcutChecks();
        padChecks();
        gestureRegressionChecks();
        await("all original audio samples preloaded", () -> sounds() != null && sounds().isReady());
        ui(() -> {
            check(sounds().getLoadedSampleCount() == SoundEffects.Cue.values().length,
                    "Not all sound assets decoded successfully");
            check(sounds().getFailedSampleCount() == 0, "A sound resource failed to load");
            check(field("sound", Boolean.class) && sounds().isEnabled(), "New installation should enable retro sounds");
            GlyphButton speaker = (GlyphButton) activity.findViewById(R.id.sound_button);
            check(speaker.getText().length() == 0 && speaker.getGlyphResource() == R.drawable.ic_gui_volume_on,
                    "Speaker should be an icon-only toggle with an enabled glyph");
            click(R.id.sound_button);
            check(speaker.getGlyphResource() == R.drawable.ic_gui_volume_off && "Vypnuto".contentEquals(speaker.getStateDescription()),
                    "Muted icon and accessible state did not update");
            check(!field("sound", Boolean.class) && !sounds().isEnabled()
                            && !preferences.getBoolean("sound", true),
                    "Mute did not update audio and the persisted preference");
            click(R.id.sound_button);
            check(speaker.getGlyphResource() == R.drawable.ic_gui_volume_on && "Zapnuto".contentEquals(speaker.getStateDescription()),
                    "Enabled icon and accessible state did not update");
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
            check(countdown() == 0 && game().getState() == SnakeEngine.State.RUNNING && stats().isRunning(),
                    "RESUME must be playable immediately, without a second countdown");
            click(R.id.left_button);
            check(game().getDirection() == SnakeEngine.Direction.UP, "Queued turn moved the snake before a tick");
            check(game().getSnake().get(0).equals(head), "A stale step moved the head before the first turn");
            check(field("stepClock", StepClock.class).isDue(SystemClock.uptimeMillis()), "First turn must be due now");
            return head;
        });
        await("first LEFT input after resume", () -> countdown() == 0
                && game().getState() == SnakeEngine.State.RUNNING
                && game().getDirection() == SnakeEngine.Direction.LEFT);
        ui(() -> check(game().getSnake().get(0).y == beforeResume.y,
                "Resume lost the queued LEFT input and advanced along the old heading"));
        pass("RESUME accepts LEFT immediately without a new countdown");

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
        ActivityManager manager = getTargetContext().getSystemService(ActivityManager.class);
        check(manager.getAppTasks().size() == 1, "HOME must keep the game in Recents");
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

        final SnakeEngine.Cell beforeHomeTurn = onUi(() -> {
            SnakeEngine.Cell head = game().getSnake().get(0);
            View primary = activity.findViewById(R.id.action_button);
            View down = activity.findViewById(R.id.down_button);
            touchKey(primary, MotionEvent.ACTION_DOWN);
            check(game().getState() == SnakeEngine.State.RUNNING && countdown()==0 && stats().isRunning(),
                    "Top play button delayed resume after HOME");
            padTouch((View)down.getParent(), MotionEvent.ACTION_DOWN,.5f,.83f);
            check(game().getPendingTurnCount()==1 && field("stepClock", StepClock.class).isDue(SystemClock.uptimeMillis()),
                    "First DOWN after HOME was lost or delayed");
            padTouch((View)down.getParent(), MotionEvent.ACTION_UP,.5f,.83f);
            touchKey(primary, MotionEvent.ACTION_UP);
            return head;
        });
        await("first step after HOME", () -> game().getDirection() == SnakeEngine.Direction.DOWN);
        final String resumedSave = onUi(() -> {
            click(R.id.action_button);
            check(game().getState()==SnakeEngine.State.PAUSED && game().getSnake().get(0).x==beforeHomeTurn.x,
                    "The first step after HOME continued along the previous heading");
            return game().serialize();
        });
        pass("HOME → resume on touch-down → first DOWN is scheduled immediately and turns without drifting");
        MainActivity exiting = activity;
        SoundEffects previousAudio = onUi(this::sounds);
        openMenuItem(9, "Ukončit");
        await("Exit to destroy the game screen", exiting::isDestroyed);
        // Check before relaunch, since FLAG_ACTIVITY_CLEAR_TASK could mask a stale card.
        await("Exit to remove Hadrobyte from Recents", () -> manager.getAppTasks().isEmpty());
        check(previousAudio.isReleased(), "Exit did not release the sound player");
        launchActivity();
        ui(() -> {
            check(game().getState() == SnakeEngine.State.PAUSED && countdown() == 0,
                    "Exit must not auto-resume the game on relaunch");
            check(resumedSave.equals(game().serialize()), "Exit lost the paused board");
        });
        pass("Menu Exit removes the task and releases audio, then relaunch restores the paused board");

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
        await("Czech settings dialog", () -> dialogView(R.id.language_button) != null
                && dialogView(R.id.language_button).isLaidOut());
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
            Button language = (Button) dialogView(R.id.language_button);
            check(language != null, "Czech language toggle is missing");
            language.requestRectangleOnScreen(new Rect(0, 0, language.getWidth(), language.getHeight()), true);
        });
        await("language toggle scrolled into view", () -> fullyVisible(dialogView(R.id.language_button)));
        ui(() -> check(dialogView(R.id.language_button).performClick(), "Language toggle did not handle click"));
        await("English settings rebuilt", () -> !field("czech", Boolean.class)
                && "en".equals(preferences.getString("language", ""))
                && dialogView(R.id.language_button) instanceof Button
                && ((Button) dialogView(R.id.language_button)).getText().toString().startsWith("English")
                && dialog().getButton(AlertDialog.BUTTON_POSITIVE) != null
                && "Done".contentEquals(dialog().getButton(AlertDialog.BUTTON_POSITIVE).getText()));
        ui(() -> {
            check("MENU".contentEquals(activity.findViewById(R.id.menu_button).getContentDescription()), "Main menu label did not switch to English");
            check("RESUME".contentEquals(activity.findViewById(R.id.action_button).getContentDescription()), "Primary label did not switch to English");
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

        settingsAndThemeChecks();
        newGuiChecks();
        configurableLayoutChecks();
        activeTimeChecks();
        resultAndHistoryChecks();
        menuRouteChecks();
        legacySessionChecks();
        arcadeChecks();
        fullscreenChecks();
        collectionChecks();
    }

    private void collectionChecks() throws Exception {
        String saved = onUi(() -> history().serialize());
        String current = onUi(() -> game().serialize());
        String stats = onUi(() -> field("arcadeStats", cz.belohoubek.hadrobyte.game.ArcadeStats.class).serialize());
        int before = onUi(() -> field("medals", Achievements.class).earned());
        check(before != 0, "No medals to reset");
        openMenuItem(5, "Stats & achievements");
        tapDialog(R.id.medal_locked);
        ui(() -> activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
        await("landscape collection", () -> orientationReady(Configuration.ORIENTATION_LANDSCAPE)
                && fullyVisible(dialogView(R.id.medal_locked)) && dialogView(R.id.medal_locked).isSelected());
        tapDialog(R.id.medal_stats);
        tapDialog(R.id.medal_reset);
        await("reset prompt", () -> dialogText().contains("Reset achievements?"));
        ui(() -> dialog().getButton(AlertDialog.BUTTON_NEGATIVE).performClick());
        await("cancelled reset", () -> dialogView(R.id.medal_panel)!=null);
        ui(() -> {
            check(field("medals", Achievements.class).earned() == before, "Cancel erased medals");
            activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        });
        await("portrait collection", () -> orientationReady(Configuration.ORIENTATION_PORTRAIT)
                && fullyVisible(dialogView(R.id.medal_stats)));
        tapDialog(R.id.medal_stats);
        tapDialog(R.id.medal_reset);
        await("second prompt", () -> dialogText().contains("Reset achievements?"));
        ui(() -> dialog().getButton(AlertDialog.BUTTON_POSITIVE).performClick());
        await("empty collection", () -> dialogView(R.id.badge_summary)!=null && dialogText().contains("0 / 32"));
        tapDialog(R.id.medal_earned);
        ui(() -> check(dialogText().contains("Eat your first bite and finish a game."), "Earned empty state"));
        tapDialog(R.id.medal_close);
        await("collection closed", () -> dialog()==null && activity.hasWindowFocus());
        restartActivity();
        ui(() -> {
            check(field("medals", Achievements.class).earned()==0, "Reset undone on relaunch");
            check(history().serialize().equals(saved) && game().serialize().equals(current), "History or game changed");
            check(field("arcadeStats", cz.belohoubek.hadrobyte.game.ArcadeStats.class).serialize().equals(stats), "Statistics changed");
            check(preferences().getInt("best_SPRINT_3", 0)==180, "Sprint best changed");
        });
        pass("collection rotates, reset requires confirmation, preserves scores, stats, history and game across relaunch");
    }

    private void checkResultPanel() throws Exception {
        ViewGroup panel = (ViewGroup) dialogView(R.id.result_panel);
        check(fullyVisible(panel), "Result panel extends outside the window");
        for (android.view.ViewParent parent = panel.getParent(); parent != null; parent = parent.getParent())
            check(!(parent instanceof ScrollView), "Result was placed inside a scrolling window");
        List<Rect> bounds = new ArrayList<>();
        int target = Math.round(activity.getResources().getDisplayMetrics().density * 48);
        for (int i = 0; i < panel.getChildCount(); i++) {
            View child = panel.getChildAt(i);
            check(!(child instanceof ScrollView) && fullyVisible(child), "Clipped result field " + i);
            Rect r = new Rect(child.getLeft(), child.getTop(), child.getRight(), child.getBottom());
            if (child.isClickable()) check(r.width() >= target - 1 && r.height() >= target - 1, "Result hit area too small");
            for (Rect other : bounds) check(!Rect.intersects(r, other), "Overlapping result fields");
            bounds.add(r);
        }
        for (int id : new int[]{R.id.result_score, R.id.result_close, R.id.result_history, R.id.result_records,
                R.id.result_modes, R.id.result_play_again})
            check(fullyVisible(dialogView(id)), "Missing result action or score " + id);
        report.append("  Result panel ").append(panel.getWidth()).append("×").append(panel.getHeight()).append("px\n");
    }

    private void closeResults() throws Exception {
        await("full result card", () -> fullyVisible(dialogView(R.id.result_play_again)));
        ui(this::checkResultPanel);
        tapDialog(R.id.result_close);
        await("results dismissed", () -> dialog()==null && activity.hasWindowFocus());
    }

    private void padTouch(View pad, int action, float x, float y) {
        long time = SystemClock.uptimeMillis();
        MotionEvent e = MotionEvent.obtain(time,time,action,pad.getWidth()*x,pad.getHeight()*y,0);
        e.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        try { check(pad.dispatchTouchEvent(e), "Direction surface lost the touch"); }
        finally { e.recycle(); }
    }

    private void mapShortcutChecks() throws Exception {
        Rect target = onUi(() -> {
            GlyphButton map = activity.findViewById(R.id.choose_game);
            check(map.getGlyphResource() == R.drawable.ic_gui_home, "Wrong map icon");
            check("Výběr mapy".contentEquals(map.getContentDescription()), "Missing Czech map label");
            check(map.getContentDescription().equals(map.getTooltipText()), "Missing map tooltip");
            Rect bounds = new Rect();
            check(map.getGlobalVisibleRect(bounds), "Missing map button");
            return bounds;
        });
        long down = SystemClock.uptimeMillis();
        pointer(MotionEvent.ACTION_DOWN, down, target.centerX(), target.centerY());
        pointer(MotionEvent.ACTION_UP, down, target.centerX(), target.centerY());
        await("map icon opened the picker", () -> dialogView(R.id.map_wrap) != null);
        closeNegativeDialog();
        ui(() -> check(game().getState() == SnakeEngine.State.READY && game().getMode() == SnakeEngine.Mode.WRAP,
                "Closing the picker changed the initial game"));
        pass("map icon opens the picker by touch and cancel leaves the initial game ready");
    }

    private void padChecks() throws Exception {
        ui(() -> {
            RetroLayout root = field("layout", RetroLayout.class);
            View pad = root.pad;
            check(((android.view.ViewGroup)pad).getChildCount()==4, "Pad must contain only four directions");
            check(activity.findViewById(R.id.action_button).getParent()==root.header
                    && activity.findViewById(R.id.menu_button).getParent()==root.header, "System actions belong in toolbar");
            String before = game().serialize();
            padTouch(pad,MotionEvent.ACTION_DOWN,.5f,.5f);
            padTouch(pad,MotionEvent.ACTION_UP,.5f,.5f);
            check(game().serialize().equals(before) && countdown()==0 && dialog()==null, "Thumb rest triggered an action");
            padTouch(pad,MotionEvent.ACTION_DOWN,.5f,.15f);
            check(countdown()==3 && game().getPendingTurnCount()==1,"First press must steer immediately");
            padTouch(pad,MotionEvent.ACTION_MOVE,.5f,.5f);
            padTouch(pad,MotionEvent.ACTION_MOVE,.16f,.5f);
            padTouch(pad,MotionEvent.ACTION_UP,.16f,.5f);
            check(game().getPendingTurnCount()==2 && countdown()==3 && dialog()==null, "Slide must not pause or open a menu");
            game().step();
            check(game().getDirection()==SnakeEngine.Direction.UP,"First corner lost");
            game().step();
            check(game().getDirection()==SnakeEngine.Direction.LEFT,"Second corner lost");
            invoke("pauseGame");
            padTouch(pad,MotionEvent.ACTION_DOWN,.5f,.5f);
            padTouch(pad,MotionEvent.ACTION_UP,.5f,.5f);
            check(game().getState()==SnakeEngine.State.PAUSED, "Neutral center resumed the game");
            prepareFreshGame(SnakeEngine.Mode.WRAP,3);
        });
        pass("Neutral thumb rest, isolated toolbar, one-finger UP → center → LEFT with two distinct steps");
    }

    private void touchKey(View key, int action) {
        long time = SystemClock.uptimeMillis();
        MotionEvent e = MotionEvent.obtain(time,time,action,key.getWidth()/2f,key.getHeight()/2f,0);
        try { check(key.dispatchTouchEvent(e), "Button did not handle touch"); }
        finally { e.recycle(); }
    }

    private void navigationChecks() throws Exception {
        ui(() -> {
            int nav = WindowInsets.Type.navigationBars();
            int gestures = WindowInsets.Type.mandatorySystemGestures();
            Insets bottom = Insets.of(0,0,0,112);
            WindowInsets hidden = new WindowInsets.Builder().setInsetsIgnoringVisibility(nav, bottom)
                    .setVisible(nav,false).build();
            WindowInsets visible = new WindowInsets.Builder(hidden).setInsets(nav,bottom).setVisible(nav,true).build();
            check(MainActivity.controlInsets(hidden).bottom==112 && MainActivity.controlInsets(visible).bottom==112,
                    "Transient three-button navigation changes the safe area");
            WindowInsets side = new WindowInsets.Builder().setInsetsIgnoringVisibility(nav,Insets.of(0,0,96,0)).build();
            check(MainActivity.controlInsets(side).right==96, "Side navigation area lost after rotation");
            WindowInsets gesture = new WindowInsets.Builder().setInsetsIgnoringVisibility(gestures,Insets.of(0,0,0,44)).build();
            check(MainActivity.controlInsets(gesture).bottom==44, "Mandatory gesture region ignored");
            WindowInsets vendor = new WindowInsets.Builder().setInsetsIgnoringVisibility(nav,Insets.of(0,0,0,44))
                    .setInsets(nav,bottom).setVisible(nav,true).build();
            check(MainActivity.controlInsets(vendor).bottom==112, "Visible OEM bar was larger than the stable inset");
        });
        pass("Three-button navigation, transient bars, side navigation and mandatory gestures reserve safe space");
    }

    private void fullscreenChecks() throws Exception {
        navigationChecks();
        ui(() -> {
            setField("raisedControls", false); setField("controlSize", 1); setField("controlHand", 0);
            setField("gestureOnly", false); invoke("applyControlSettings");
            prepareFreshGame(SnakeEngine.Mode.MAZE, 1);
        });
        await("regular maze", () -> orientationReady(Configuration.ORIENTATION_PORTRAIT));
        int normal = onUi(() -> activity.findViewById(R.id.game_board).getWidth());
        ui(() -> click(R.id.settings_button));
        tapDialog(R.id.fullscreen_switch);
        closePositiveDialog();
        await("immersive maze", () -> orientationReady(Configuration.ORIENTATION_PORTRAIT)
                && !activity.getWindow().getDecorView().getRootWindowInsets().isVisible(WindowInsets.Type.statusBars())
                && !activity.getWindow().getDecorView().getRootWindowInsets().isVisible(WindowInsets.Type.navigationBars()));
        int width = onUi(() -> {
            assertLayout("fullscreen maze");
            int w = activity.findViewById(R.id.game_board).getWidth();
            check(w >= normal, "Enabling fullscreen shrank the maze");
            View decor = activity.getWindow().getDecorView();
            int safeBottom = decor.getRootWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars()).bottom;
            View down = activity.findViewById(R.id.down_button);
            int[] p = new int[2]; down.getLocationInWindow(p);
            check(p[1] + down.getHeight() <= decor.getHeight() - safeBottom, "Down button overlaps hidden navigation area");
            report.append("  DOWN bottom ").append(p[1]+down.getHeight()).append("px, navigation starts at ")
                    .append(decor.getHeight()-safeBottom).append("px\n");
            report.append("  Maze width ").append(normal).append(" → ").append(w).append("px\n");
            click(R.id.action_button);
            check(countdown() > 0, "Fullscreen countdown missing");
            return w;
        });
        waitForIdleSync();
        ui(() -> check(activity.findViewById(R.id.game_board).getWidth() == width, "Countdown resized the board"));
        await("running maze", () -> stats().isRunning() && countdown()==0);
        ui(() -> {
            check(activity.findViewById(R.id.game_board).getWidth() == width, "Starting play shrank the maze");
            click(R.id.action_button);
        });
        restartActivity();
        await("immersive on reopening", () -> activity.findViewById(R.id.game_board).getWidth() == width);
        ui(() -> {
            check(game().getMode()==SnakeEngine.Mode.MAZE && game().getState()==SnakeEngine.State.PAUSED,
                    "Closing and reopening lost the maze");
            activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        });
        await("immersive landscape", () -> orientationReady(Configuration.ORIENTATION_LANDSCAPE));
        ui(() -> assertLayout("fullscreen landscape"));
        ui(() -> activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
        await("immersive portrait", () -> orientationReady(Configuration.ORIENTATION_PORTRAIT)
                && activity.findViewById(R.id.game_board).getWidth() == width);
        pass("fullscreen Maze does not shrink at countdown, during play, on relaunch or rotation");

        ui(() -> {
            setField("newBadges", -1);
            Method show = MainActivity.class.getDeclaredMethod("showResult", GameHistory.Entry.class);
            show.setAccessible(true);
            show.invoke(activity, new GameHistory.Entry(30, 0, SnakeEngine.Mode.MAZE, 4, 560, 12, 15, 45200, 360, false, true, true));
        });
        await("multiple awards", () -> fullyVisible(dialogView(R.id.result_awards)));
        ui(() -> {
            checkResultPanel();
            int y = dialogView(R.id.result_play_again).getTop();
            for (int i = 1; i <= 32; i++) {
                check(dialogText().contains(i + "/32"), "Missing award " + i);
                TextView award = (TextView) dialogView(R.id.result_awards);
                check(award.getCompoundDrawablesRelative()[0] != null, "Medal icon missing");
                check(award.getText().toString().contains(Achievements.Badge.values()[i - 1].title(false)), "Wrong medal name");
                award.performClick();
                check(dialogView(R.id.result_play_again).getTop() == y, "Award displaced the replay button");
            }
            activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        });
        await("landscape results", () -> orientationReady(Configuration.ORIENTATION_LANDSCAPE)
                && fullyVisible(dialogView(R.id.result_panel)) && !dialogView(R.id.result_panel).isLayoutRequested()
                && dialogView(R.id.result_panel).getWidth() > dialogView(R.id.result_panel).getHeight());
        ui(this::checkResultPanel);
        tapDialog(R.id.result_modes);
        await("maps from result", () -> dialogView(R.id.map_maze) != null);
        closeNegativeDialog();
        ui(() -> activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
        await("portrait restored", () -> orientationReady(Configuration.ORIENTATION_PORTRAIT));
        pass("non-scrolling results keep all controls visible with multiple awards and rotation");
    }

    private void arcadeChecks() throws Exception {
        String paused = onUi(() -> game().serialize());
        openMenuItem(1, "New game & maps");
        for (int id : new int[]{R.id.map_sprint,R.id.map_islands,R.id.map_gates,R.id.map_maze}) {
            tapDialog(id);
            ui(() -> check(dialogView(id).isSelected(), "Mode selection did not change"));
        }
        closeNegativeDialog();
        ui(() -> check(game().serialize().equals(paused),"Cancelling the picker lost the saved game"));
        pass("map picker selects each arcade map and cancel preserves the paused game");
        ui(() -> {
            check("Choose a map".contentEquals(activity.findViewById(R.id.choose_game).getContentDescription()),
                    "Missing English map label");
            click(R.id.choose_game);
        });
        tapDialog(R.id.map_sprint);
        ui(() -> dialog().getButton(AlertDialog.BUTTON_POSITIVE).performClick());
        await("replace confirmation", () -> dialog()!=null && dialogText().contains("replaces your current game"));
        ui(() -> dialog().getButton(AlertDialog.BUTTON_POSITIVE).performClick());
        await("Sprint started", () -> dialog()==null && game().getMode()==SnakeEngine.Mode.SPRINT && countdown()==0 && stats().isRunning());
        ui(() -> {
            click(R.id.action_button);
            check(game().sprintLeft()>0 && game().sprintLeft()<60000,"Sprint clock is not active");
        });
        String sprint = onUi(() -> game().serialize());
        restartActivity();
        ui(() -> check(game().serialize().equals(sprint) && !stats().isRunning(),"Sprint advanced while paused"));
        pass("header starts Sprint after confirmation and preserves the exact paused timer on relaunch");

        ui(() -> {
            prepareFreshGame(SnakeEngine.Mode.SPRINT,3);
            String timed="ARCADE1|24|24|SPRINT|PAUSED|3|90|3|RIGHT|17,12|12,12;11,12;10,12;9,12;8,12;7,12|59000|13,12|65000";
            check(game().restore(timed),"Timed fixture invalid");
            stats().start(0);
            stats().pause(59000);
            invoke("saveSession");
            click(R.id.action_button);
        });
        await("Sprint time up", () -> dialogView(R.id.result_score)!=null);
        ui(() -> {
            GameHistory.Entry timed=history().entries().get(0);
            check(timed.timedOut() && timed.activeDurationMillis==60000,"Sprint did not end at 60 seconds");
            check(timed.score==180 && timed.bonuses()==1,"Diamond points are incorrect");
            check(preferences().getInt("best_SPRINT_3",0)==180,"Sprint high score not stored");
            check(preferences().getInt("best_CLASSIC_4",0)==80,"Sprint overwrote original score");
            int total = Integer.bitCount(field("newBadges", Integer.class));
            boolean diamond = false;
            for (int i = 0; i < total; i++) {
                diamond |= dialogText().contains("Diamond hunter");
                if (total > 1) dialogView(R.id.result_awards).performClick();
            }
            check(diamond, "Diamond award not displayed");
        });
        closeResults();
        pass("live Sprint collects a triple-score diamond, times out and awards a badge without touching classic records");
        openMenuItem(5, "Stats & achievements");
        await("badges", () -> dialogView(R.id.badge_summary)!=null);
        ui(() -> {
            String shown = textTree(dialogView(R.id.medal_list));
            for (Achievements.Badge b : Achievements.Badge.values())
                check(shown.contains(b.title(false)), "Missing badge " + b);
            check(shown.contains("NEW"), "New medals have no marker");
        });
        tapDialog(R.id.medal_earned);
        ui(() -> {
            String shown = textTree(dialogView(R.id.medal_list));
            check(shown.contains("To the last second") && !shown.contains("Hadrobyte Master"), "Earned filter");
        });
        tapDialog(R.id.medal_locked);
        ui(() -> {
            String shown = textTree(dialogView(R.id.medal_list));
            check(!shown.contains("To the last second") && shown.contains("Hadrobyte Master"), "Locked filter");
        });
        tapDialog(R.id.medal_all);
        tapDialog(R.id.medal_stats);
        await("statistics tab", () -> fullyVisible(dialogView(R.id.total_play_time)));
        tapDialog(R.id.medal_close);
        await("collection closed", () -> dialog()==null && activity.hasWindowFocus());
        pass("32 named badges, first-view markers and all three filters reflect the live Sprint");
        openMenuItem(6, "Backup & restore");
        await("file actions", () -> dialogView(R.id.backup_save)!=null && dialogView(R.id.backup_read)!=null);
        closeNegativeDialog();
        pass("statistics, achievement progress and backup actions reachable via menu");
        ui(() -> click(R.id.settings_button));
        tapDialog(R.id.snake_style);
        tapDialog(R.id.board_style);
        closePositiveDialog();
        restartActivity();
        ui(() -> {
            check(field("skin",Integer.class)==1 && field("pattern",Integer.class)==1,"Custom look did not persist");
            check(history().entries().get(0).bonuses()==1,"Bonus lost after relaunch");
            check(field("arcadeStats",cz.belohoubek.hadrobyte.game.ArcadeStats.class).sprints()==1,"Sprint counted twice or lost");
        });
        pass("board and snake skins, bonus history and cumulative stats survive relaunch");
    }



    /** New preferences must reach the actual views, survive reopening, and leave the game untouched. */
    private void settingsAndThemeChecks() throws Exception {
        final SharedPreferences preferences = preferences();
        final String originalGame = onUi(() -> game().serialize());
        openMenuItem(2, "Settings");
        await("new control settings", () -> dialogView(R.id.sensitivity_button) != null);
        for (int expected : new int[]{2, 0, 1, 2}) {
            tapDialog(R.id.sensitivity_button);
            ui(() -> {
                check(field("swipeSensitivity", Integer.class) == expected, "Sensitivity button did not cycle its setting");
                check(preferences.getInt("swipe_sensitivity", -1) == expected, "Sensitivity was not persisted");
                check(((GameBoardView) activity.findViewById(R.id.game_board)).getSwipeSensitivity() == expected,
                        "Sensitivity did not reach the live game board");
            });
        }
        ui(() -> {
            GestureFixture low = new GestureFixture();
            low.view.setSwipeSensitivity(0);
            low.simple(MotionEvent.ACTION_DOWN, 120, 120);
            low.simple(MotionEvent.ACTION_UP, 120, 104);
            check(low.accepted.isEmpty(), "Low sensitivity accepted a short 16dp stroke");
            GestureFixture medium = new GestureFixture();
            medium.view.setSwipeSensitivity(1);
            medium.simple(MotionEvent.ACTION_DOWN, 120, 120);
            medium.simple(MotionEvent.ACTION_UP, 120, 104);
            check(medium.accepted.size() == 1 && medium.accepted.get(0) == SnakeEngine.Direction.UP,
                    "Medium sensitivity did not accept a deliberate 16dp stroke");
            GestureFixture high = new GestureFixture();
            high.view.setSwipeSensitivity(2);
            high.simple(MotionEvent.ACTION_DOWN, 120, 120);
            high.simple(MotionEvent.ACTION_UP, 120, 112);
            check(high.accepted.size() == 1 && high.accepted.get(0) == SnakeEngine.Direction.UP,
                    "High sensitivity did not accept an 8dp stroke");
        });
        pass("three sensitivity settings reach the real board and distinguish short native strokes");

        tapDialog(R.id.control_size_button); // Standard -> large.
        tapDialog(R.id.control_hand_button); // Center -> left.
        tapDialog(R.id.raised_controls_switch);
        ui(() -> {
            check(field("controlSize", Integer.class) == 2 && preferences.getInt("control_size", -1) == 2,
                    "Large control size was not applied and persisted");
            check(field("controlHand", Integer.class) == 1 && preferences.getInt("control_hand", -1) == 1,
                    "Left-hand controls were not applied and persisted");
            check(field("raisedControls", Boolean.class) && preferences.getBoolean("raised_controls", false),
                    "Raised controls were not applied and persisted");
        });

        for (GameTheme expected : GameTheme.values()) {
            if (expected != GameTheme.CLASSIC) {
                revealDialogView(R.id.theme_button);
                final int oldScroll = onUi(() -> ((ScrollView) dialogView(R.id.settings_scroll)).getScrollY());
                tapDialog(R.id.theme_button);
                await("theme dialog rebuilt with previous scroll", () -> field("theme", GameTheme.class) == expected
                        && dialogView(R.id.control_preview) != null && dialogView(R.id.control_preview).isLaidOut()
                        && Math.abs(((ScrollView) dialogView(R.id.settings_scroll)).getScrollY() - oldScroll) <= 2);
            }
            ui(() -> {
                check(field("theme", GameTheme.class) == expected, "Wrong selected theme");
                check(expected.id.equals(preferences.getString("theme", "classic")), "Theme preference mismatch");
                RetroLayout layout = field("layout", RetroLayout.class);
                check(layout.getBackground() instanceof ColorDrawable
                                && ((ColorDrawable) layout.getBackground()).getColor() == expected.background,
                        "Theme did not repaint the main background");
                check(objectField(activity.findViewById(R.id.game_board), "theme", GameTheme.class) == expected,
                        "Theme did not reach the LCD board");
                ControlPreviewView preview = (ControlPreviewView) dialogView(R.id.control_preview);
                check(objectField(preview, "theme", GameTheme.class) == expected, "Preview uses a different palette");
                String historyBefore = history().serialize();
                long sessionBefore = stats().getSessionId();
                check(preview.turn(SnakeEngine.Direction.UP), "Practice UP was rejected");
                check(preview.turn(SnakeEngine.Direction.LEFT), "Practice LEFT was rejected");
                check(originalGame.equals(game().serialize()), "Practice altered the real game");
                check(historyBefore.equals(history().serialize()) && sessionBefore == stats().getSessionId(),
                        "Practice altered the results or session identity");
                check(game().getState() == SnakeEngine.State.PAUSED, "Practice resumed the real game");
            });
        }
        pass("all four themes update the main views and isolated preview; theme changes retain settings scroll");

        revealDialogView(R.id.control_preview);
        final String beforeGesture = onUi(() -> game().serialize());
        ui(() -> {
            ControlPreviewView preview = (ControlPreviewView) dialogView(R.id.control_preview);
            preview.reset();
            SnakeEngine demo = objectField(preview, "engine", SnakeEngine.class);
            SnakeEngine.Cell before = demo.getSnake().get(0);
            float density = activity.getResources().getDisplayMetrics().density;
            long time = SystemClock.uptimeMillis();
            MotionEvent down = MotionEvent.obtain(time, time, MotionEvent.ACTION_DOWN, 100 * density, 140 * density, 0);
            MotionEvent up = MotionEvent.obtain(time, time + 20, MotionEvent.ACTION_UP, 100 * density, 80 * density, 0);
            try {
                check(preview.onTouchEvent(down) && preview.onTouchEvent(up), "Preview rejected native swipe input");
            } finally { down.recycle(); up.recycle(); }
            check(demo.getDirection() == SnakeEngine.Direction.UP && !before.equals(demo.getSnake().get(0)),
                    "Preview swipe did not move its demo snake");
            check(beforeGesture.equals(game().serialize()), "Preview swipe leaked into the real game");
        });
        revealDialogView(R.id.preview_pad);
        ui(() -> {
            ControlPreviewView preview = (ControlPreviewView) dialogView(R.id.control_preview);
            preview.reset();
            SnakeEngine demo = objectField(preview, "engine", SnakeEngine.class);
            View pad = dialogView(R.id.preview_pad);
            padTouch(pad, MotionEvent.ACTION_DOWN, .5f, .18f);
            padTouch(pad, MotionEvent.ACTION_MOVE, .18f, .5f);
            padTouch(pad, MotionEvent.ACTION_UP, .18f, .5f);
            check(demo.getDirection()==SnakeEngine.Direction.LEFT, "Practice pad did not turn twice");
            check(beforeGesture.equals(game().serialize()), "Practice pad moved the real snake");
        });
        pass("Practice uses the same sliding pad without altering the real game");
        pass("native DOWN→UP gesture moves only the isolated control preview");

        tapDialog(R.id.turn_sound_switch); // Mute TURN only.
        long beforeMuted = audioTurnTime();
        ui(() -> {
            check(!field("turnSounds", Boolean.class) && !preferences.getBoolean("turn_sounds", true),
                    "Per-turn mute did not persist");
            check(field("sound", Boolean.class) && sounds().isEnabled(), "Per-turn mute disabled all audio");
            invokeCue(SoundEffects.Cue.TURN);
        });
        check(audioTurnTime() == beforeMuted, "Muted TURN was submitted to the audio player");
        tapDialog(R.id.turn_sound_switch);
        SystemClock.sleep(40); // Outside the UI thread and beyond TURN's retrigger interval.
        ui(() -> invokeCue(SoundEffects.Cue.TURN));
        awaitAudioTurnAfter(beforeMuted);
        tapDialog(R.id.turn_sound_switch); // Leave the selected preference muted for relaunch.
        pass("per-turn sound mute suppresses TURN while global sound remains enabled; unmute reaches audio thread");

        closePositiveDialog();
        restartActivity();
        ui(() -> {
            check(field("theme", GameTheme.class) == GameTheme.ICE, "Theme did not survive relaunch");
            check(field("controlSize", Integer.class) == 2 && field("controlHand", Integer.class) == 1
                            && field("raisedControls", Boolean.class), "Control layout did not survive relaunch");
            check(field("swipeSensitivity", Integer.class) == 2
                            && ((GameBoardView) activity.findViewById(R.id.game_board)).getSwipeSensitivity() == 2,
                    "Sensitivity did not survive relaunch");
            check(!field("turnSounds", Boolean.class) && field("sound", Boolean.class),
                    "Independent audio preferences did not survive relaunch");
            check(originalGame.equals(game().serialize()), "Settings/relaunch changed the paused session");
            check(!field("czech", Boolean.class), "Language did not survive relaunch");
            assertLayout("saved ice, large, left, raised portrait");
        });
        await("audio samples after relaunch", () -> sounds().isReady());
        pass("control, theme, audio and language preferences survive a real Activity relaunch");
    }

    /** New appearance controls must not change the saved snake or disable the primary action. */
    private void newGuiChecks() throws Exception {
        final String savedGame = onUi(() -> game().serialize());
        ui(() -> click(R.id.settings_button));
        await("direct settings icon opens controls", () -> dialogView(R.id.gesture_only_switch) instanceof Switch);
        tapDialog(R.id.gesture_only_switch);
        tapDialog(R.id.grid_switch);
        ui(() -> {
            check(field("gestureOnly", Boolean.class) && preferences().getBoolean("gesture_only", false), "Swipe-only mode was not saved");
            check(!field("gridVisible", Boolean.class) && !((GameBoardView) activity.findViewById(R.id.game_board)).isGridVisible(), "Grid toggle did not reach board");
            check(field("layout", RetroLayout.class).pad.getVisibility() == View.GONE, "Direction pad is still shown");
            check(savedGame.equals(game().serialize()), "Appearance settings changed the session");
        });
        closePositiveDialog();
        restartActivity();
        await("saved swipe layout", () -> field("layout", RetroLayout.class).pad.getVisibility() == View.GONE && fullyVisible(activity.findViewById(R.id.action_button)));
        ui(() -> {
            check(!((GameBoardView) activity.findViewById(R.id.game_board)).isGridVisible(), "Grid preference was lost");
            check(savedGame.equals(game().serialize()), "Appearance relaunch changed the session");
            assertLayout("swipe-only portrait");
        });
        ui(() -> activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
        await("swipe-only landscape", () -> orientationReady(Configuration.ORIENTATION_LANDSCAPE));
        ui(() -> assertLayout("swipe-only landscape"));
        ui(() -> activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
        await("swipe-only portrait restored", () -> orientationReady(Configuration.ORIENTATION_PORTRAIT));
        ui(() -> click(R.id.settings_button));
        await("settings reopened", () -> dialogView(R.id.gesture_only_switch) instanceof Switch);
        tapDialog(R.id.gesture_only_switch);
        tapDialog(R.id.grid_switch);
        tapDialog(R.id.fullscreen_switch);
        ui(() -> check(field("fullScreen", Boolean.class) && preferences().getBoolean("full_screen", false), "Fullscreen was not saved"));
        closePositiveDialog();
        await("fullscreen bars hidden", () -> {
            WindowInsets insets = activity.getWindow().getDecorView().getRootWindowInsets();
            return insets != null && !insets.isVisible(WindowInsets.Type.statusBars()) && !insets.isVisible(WindowInsets.Type.navigationBars());
        });
        ui(() -> click(R.id.settings_button));
        await("fullscreen settings reopened", () -> dialogView(R.id.fullscreen_switch) instanceof Switch);
        tapDialog(R.id.fullscreen_switch);
        closePositiveDialog();
        await("normal controls restored", () -> field("layout", RetroLayout.class).pad.getVisibility() == View.VISIBLE && fullyVisible(activity.findViewById(R.id.up_button)));
        ui(() -> {
            check(savedGame.equals(game().serialize()), "Display toggles changed the saved game");
            click(R.id.records_button);
        });
        await("direct high scores icon opens dialog", () -> dialog() != null);
        closePositiveDialog();
        pass("icon shortcuts, persisted swipe-only/grid settings, rotation and fullscreen toggle");
    }

    /** Test geometry properties on the actual device after each layout, for every setting combination. */
    private void configurableLayoutChecks() throws Exception {
        final String savedGame = onUi(() -> game().serialize());
        for (int orientation : new int[]{Configuration.ORIENTATION_PORTRAIT, Configuration.ORIENTATION_LANDSCAPE}) {
            ui(() -> activity.setRequestedOrientation(orientation == Configuration.ORIENTATION_PORTRAIT
                    ? ActivityInfo.SCREEN_ORIENTATION_PORTRAIT : ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
            await("configurable control orientation", () -> orientationReady(orientation));
            for (int size = 0; size < 3; size++) {
                for (int hand = 0; hand < 3; hand++) {
                    final int selectedSize = size, selectedHand = hand;
                    int normalY = 0;
                    for (boolean raised : new boolean[]{false, true}) {
                        ui(() -> {
                            setField("controlSize", selectedSize);
                            setField("controlHand", selectedHand);
                            setField("raisedControls", raised);
                            invoke("applyControlSettings");
                        });
                        await("configured control layout", () -> orientationReady(orientation)
                                && !field("layout", RetroLayout.class).isLayoutRequested());
                        final int referenceY = normalY;
                        int y = onUi(() -> {
                            String description = (orientation == Configuration.ORIENTATION_PORTRAIT ? "portrait" : "landscape")
                                    + " size=" + selectedSize + " hand=" + selectedHand + " raised=" + raised;
                            assertLayout(description);
                            RetroLayout layout = field("layout", RetroLayout.class);
                            int[] padLocation = new int[2]; layout.pad.getLocationOnScreen(padLocation);
                            if (raised) check(padLocation[1] <= referenceY + 1, "Raised controls moved downward");
                            if (selectedHand != 0) {
                                int[] boardLocation = new int[2]; layout.board.getLocationOnScreen(boardLocation);
                                float padCenter = padLocation[0] + layout.pad.getWidth() / 2f;
                                float boardCenter = boardLocation[0] + layout.board.getWidth() / 2f;
                                check(selectedHand == 1 ? padCenter < boardCenter : padCenter > boardCenter,
                                        "Hand preference placed controls on the wrong side");
                            }
                            check(savedGame.equals(game().serialize()), "Control layout changed the saved game");
                            return padLocation[1];
                        });
                        if (!raised) normalY = y;
                    }
                }
            }
            pass((orientation == Configuration.ORIENTATION_PORTRAIT ? "portrait" : "landscape")
                    + ": all sizes, hand positions and raised options retain visible non-overlapping ≥48dp controls");
        }
        ui(() -> {
            activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
            setField("controlSize", 2); setField("controlHand", 1); setField("raisedControls", true);
            invoke("applyControlSettings");
        });
        await("portrait after layout matrix", () -> orientationReady(Configuration.ORIENTATION_PORTRAIT));
    }

    private void activeTimeChecks() throws Exception {
        ui(() -> {
            prepareFreshGame(SnakeEngine.Mode.WRAP, 1);
            check(stats().isDurationKnown() && stats().elapsedMillis(SystemClock.uptimeMillis()) == 0,
                    "A fresh game's duration must start at zero");
            click(R.id.action_button);
        });
        SystemClock.sleep(350);
        ui(() -> check(countdown() > 0 && !stats().isRunning()
                        && stats().elapsedMillis(SystemClock.uptimeMillis()) == 0,
                "Initial countdown was included in play time"));
        await("timed game started after countdown", () -> countdown() == 0 && stats().isRunning());
        SystemClock.sleep(220);
        long elapsed = onUi(() -> {
            click(R.id.action_button);
            check(game().getState() == SnakeEngine.State.PAUSED && !stats().isRunning(), "Pause did not stop active-time tracking");
            long value = stats().elapsedMillis(SystemClock.uptimeMillis());
            check(value >= 150, "Running gameplay did not accumulate time");
            return value;
        });
        SystemClock.sleep(300);
        ui(() -> {
            check(stats().elapsedMillis(SystemClock.uptimeMillis()) == elapsed, "Paused time was counted");
            click(R.id.action_button);
        });
        SystemClock.sleep(150);
        long resumedElapsed = onUi(() -> {
            check(countdown() == 0 && stats().isRunning(), "Continued game did not start tracking active time");
            click(R.id.action_button);
            long nowElapsed = stats().elapsedMillis(SystemClock.uptimeMillis());
            check(nowElapsed >= elapsed + 100, "Active time after resume was not counted");
            return nowElapsed;
        });
        long session = onUi(() -> stats().getSessionId());
        restartActivity();
        ui(() -> {
            check(stats().getSessionId() == session && stats().elapsedMillis(SystemClock.uptimeMillis()) == resumedElapsed,
                    "Relaunch lost or extended the recorded active time");
            check(!stats().isRunning() && game().getState() == SnakeEngine.State.PAUSED,
                    "Relaunch resumed the timer or game without player input");
        });
        pass("active duration counts running play only; pause, initial countdown and relaunch are excluded");
    }

    private void resultAndHistoryChecks() throws Exception {
        ui(() -> check(history().totalGames() == 0, "Unfinished test sessions were counted as completed games"));
        final long firstSession = onUi(() -> {
            preferences().edit().putInt("best_CLASSIC_4", 40).apply();
            prepareFreshGame(SnakeEngine.Mode.CLASSIC, 4);
            check(game().restore("SNAKE1|24|24|CLASSIC|PAUSED|4|40|1|RIGHT|23,12|22,12;21,12;20,12;19,12"),
                    "Could not prepare food-then-wall position");
            invoke("saveSession"); invoke("refresh");
            // Future settings intentionally differ; result replay must use the finished game's rules.
            setField("nextMode", SnakeEngine.Mode.WRAP); setField("nextLevel", 9); invoke("saveSettings");
            long id = stats().getSessionId();
            click(R.id.action_button);
            return id;
        });
        await("food then crash opens result", () -> game().getState() == SnakeEngine.State.GAME_OVER
                && dialogView(R.id.result_score) != null && dialogView(R.id.result_score).isLaidOut());
        ui(() -> {
            check(history().totalGames() == 1 && history().size() == 1, "Completion was not counted exactly once");
            GameHistory.Entry entry = history().find(firstSession);
            check(entry != null && entry.score == 80 && entry.foods == 2 && entry.length == 5,
                    "Result did not capture score, food and length from the finished game");
            check(entry.mode == SnakeEngine.Mode.CLASSIC && entry.level == 4 && !entry.won,
                    "Result lost the finished game's rules or outcome");
            check(entry.priorBest == 40 && entry.isNewRecord() && preferences().getInt("best_CLASSIC_4", 0) == 80,
                    "New personal best did not retain the old record and update the best score");
            check(entry.durationKnown && entry.activeDurationMillis == stats().elapsedMillis(SystemClock.uptimeMillis())
                            && !stats().isRunning(), "Finished duration did not stop with the game");
            checkResultPanel();
            check("80".contentEquals(((TextView) dialogView(R.id.result_score)).getText()), "Result score is not rendered");
            check(dialogText().contains("NEW PERSONAL BEST") && dialogText().contains("Previous best: 40"),
                    "Result screen omitted its record comparison");
            invoke("maybeShowResult"); invoke("saveSession"); invoke("maybeShowResult");
            check(history().totalGames() == 1, "Result presentation or saving counted completion again");
        });
        pass("real gameplay completion records one result, stops time, updates the best and displays the result summary");

        tapDialog(R.id.result_play_again);
        await("same-rules replay countdown", () -> dialog() == null && countdown() > 0);
        ui(() -> {
            check(game().getMode() == SnakeEngine.Mode.CLASSIC && game().getLevel() == 4,
                    "PLAY AGAIN used future settings instead of the completed game's rules");
            check(stats().getSessionId() != firstSession && game().getScore() == 0,
                    "PLAY AGAIN did not create a fresh session");
            check(history().totalGames() == 1 && history().totalFoods() == 2,
                    "Replay altered the completed-game count or accumulated food");
            check(history().size() == 1 && history().find(firstSession) != null,
                    "Replay removed or duplicated the previous result");
            click(R.id.action_button);
        });
        pass("result PLAY AGAIN starts a new session with the same mode and speed without counting an unfinished replay");

        completeFixture(SnakeEngine.Mode.WRAP, 2,
                "SNAKE1|24|24|WRAP|PAUSED|2|80|4|RIGHT|0,0|5,5;4,5;4,4;5,4;6,4;6,5;7,5", 80);
        closeResults();
        completeFixture(SnakeEngine.Mode.CLASSIC, 5,
                "SNAKE1|24|24|CLASSIC|PAUSED|5|0|0|RIGHT|0,0|23,12;22,12;21,12", 0);
        closeResults();
        final String completed = onUi(() -> {
            check(history().totalGames() == 3 && history().size() == 3, "Three completed games must produce three results");
            check(history().totalFoods() == 6 && history().longestSnake() == 7,
                    "Aggregate food and length statistics are incorrect");
            return history().serialize();
        });
        restartActivity();
        ui(() -> {
            invoke("maybeShowResult");
            check(completed.equals(history().serialize()), "Activity relaunch altered completed games or totals");
            check(dialog() == null, "A previously presented result was opened again on relaunch");
        });
        pass("finished results and aggregate counts survive relaunch without duplicate completion or repeated result popup");

        openMenuItem(4, "Game history");
        await("history cards", () -> dialogView(R.id.history_entries) instanceof LinearLayout);
        ui(() -> {
            check(historyCardCount() == 3, "History did not render all three recent games");
            check(dialogView(R.id.history_chart) instanceof HistoryChartView && dialogView(R.id.history_chart).getVisibility() == View.VISIBLE, "History graph missing");
            check(((TextView) dialogView(R.id.history_total)).getText().toString().contains("3"), "History total is missing");
        });
        tapDialog(R.id.history_mode_filter); // All -> WRAP.
        ui(() -> check(historyCardCount() == 1 && historyText().contains("Open edges") && historyText().contains("Speed 2"),
                "Mode filter did not select the wrap result"));
        tapDialog(R.id.history_speed_filter); // All -> 1.
        ui(() -> check(historyCardCount() == 0 && dialogView(R.id.history_chart).getVisibility() == View.GONE && historyText().contains("No results match"),
                "Empty combined filter does not show the no-results state"));
        tapDialog(R.id.history_speed_filter); // 1 -> 2.
        ui(() -> check(historyCardCount() == 1 && historyText().contains("Speed 2"), "Speed 2 result was not selected"));
        tapDialog(R.id.history_mode_filter); // WRAP -> CLASSIC.
        ui(() -> check(historyCardCount() == 0, "Combined mode and speed filters leaked a result from another mode"));
        tapDialog(R.id.history_speed_filter); // 2 -> 3.
        tapDialog(R.id.history_speed_filter); // 3 -> 4.
        ui(() -> check(historyCardCount() == 1 && historyText().contains("Speed 4") && historyText().contains("80 points"),
                "Classic speed 4 filter did not show the expected finished game"));
        tapDialog(R.id.history_speed_filter); // 4 -> 5.
        ui(() -> check(historyCardCount() == 1 && historyText().contains("Speed 5") && historyText().contains("0 points"),
                "Classic speed 5 filter did not show the expected finished game"));
        for (int i = 0; i < 5; i++) tapDialog(R.id.history_speed_filter); // 5 -> all.
        ui(() -> check(historyCardCount() == 2, "All-speed Classic filter did not retain both games"));
        for (int i=0;i<5;i++) tapDialog(R.id.history_mode_filter); // CLASSIC through arcade back to all.
        ui(() -> check(historyCardCount() == 3, "Clearing both filters did not restore all recent games"));
        closePositiveDialog();
        pass("history mode/speed filters render the expected cards and a distinct empty state, then restore all results");
    }

    private void menuRouteChecks() throws Exception {
        openMenuItem(7, "How to play");
        await("help route", () -> dialog() != null && dialogText().contains("Eat food and grow your snake"));
        closePositiveDialog();
        openMenuItem(8, "About & licenses");
        String version = getTargetContext().getPackageManager()
                .getPackageInfo(getTargetContext().getPackageName(), 0).versionName;
        await("about route", () -> dialog() != null && dialogText().contains("HADROBYTE " + version)
                && dialogText().contains("Martin Bělohoubek") && dialogText().contains("MIT License"));
        closePositiveDialog();
        ui(() -> click(R.id.menu_button));
        await("complete menu", () -> dialog() != null && dialog().getListView() != null);
        ui(() -> {
            ListView list = dialog().getListView();
            check(list.getAdapter().getCount() == 10, "Menu item count is incorrect");
            check("Game history".equals(String.valueOf(list.getAdapter().getItem(4)))
                            && "How to play".equals(String.valueOf(list.getAdapter().getItem(7)))
                            && "About & licenses".equals(String.valueOf(list.getAdapter().getItem(8)))
                            && "Exit".equals(String.valueOf(list.getAdapter().getItem(9))),
                    "History insertion displaced a menu route incorrectly");
        });
        closeNegativeDialog();
        pass("history/help/about/exit menu positions remain correct and help/about open their intended content");
    }

    private void legacySessionChecks() throws Exception {
        String historyBefore = onUi(() -> history().serialize());
        finishActivity();
        SharedPreferences preferences = preferences();
        String legacy = "SNAKE1|24|24|CLASSIC|PAUSED|4|40|1|RIGHT|23,12|22,12;21,12;20,12;19,12";
        check(preferences.edit().putString("session_v1", legacy).remove("session_stats_v1").commit(),
                "Could not prepare a legacy un-timed saved game");
        launchActivity();
        ui(() -> {
            check(legacy.equals(game().serialize()) && game().getState() == SnakeEngine.State.PAUSED,
                    "Legacy game state was not preserved");
            check(!stats().isDurationKnown() && !stats().isRunning(), "Missing legacy timing was invented as a measured duration");
            check(history().totalGames() == 3 && history().size() == 3 && history().totalFoods() == 6,
                    "Legacy-session recovery discarded existing results");
            check(preferences.getInt("best_CLASSIC_4", 0) == 80, "Legacy-session recovery replaced a higher existing record");
            String historyAfter = history().serialize();
            check(historyBefore.substring(historyBefore.indexOf('\n') + 1)
                            .equals(historyAfter.substring(historyAfter.indexOf('\n') + 1)),
                    "Legacy-session recovery changed a completed result");
            check(dialog() == null, "Legacy paused game unexpectedly opened a result");
        });
        pass("older saved games without timing metadata resume paused, retain scores/history and mark duration as unknown");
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
        ui(() -> {
            GestureFixture f = new GestureFixture();
            f.simple(MotionEvent.ACTION_DOWN, 120, 120);
            f.view.cancelGesture();
            f.simple(MotionEvent.ACTION_UP, 120, 40);
            check(f.clicks==0 && f.accepted.isEmpty(), "An interrupted gesture leaked across HOME");
            f.simple(MotionEvent.ACTION_DOWN, 120, 120);
            f.simple(MotionEvent.ACTION_UP, 120, 40);
            check(f.accepted.size()==1 && f.accepted.get(0)==SnakeEngine.Direction.UP, "Fresh swipe after HOME was lost");
        });
        pass("Interrupted swipes cannot resume a paused game or swallow the next swipe");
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

    private SharedPreferences preferences() {
        return getTargetContext().getSharedPreferences("snake_retro", Context.MODE_PRIVATE);
    }

    private GameHistory history() throws Exception { return field("history", GameHistory.class); }
    private SessionStats stats() throws Exception { return field("sessionStats", SessionStats.class); }

    private static <T> T objectField(Object instance, String name, Class<T> type) throws Exception {
        Field member = instance.getClass().getDeclaredField(name);
        member.setAccessible(true);
        return type.cast(member.get(instance));
    }

    private View dialogView(int id) throws Exception {
        AlertDialog current = dialog();
        return current != null && current.isShowing() ? current.findViewById(id) : null;
    }

    private String dialogText() throws Exception {
        AlertDialog current = dialog();
        return current == null || current.getWindow() == null ? "" : textTree(current.getWindow().getDecorView());
    }

    private String textTree(View root) {
        StringBuilder text = new StringBuilder();
        appendText(root, text);
        return text.toString();
    }

    private void appendText(View view, StringBuilder text) {
        if (view instanceof TextView) text.append(((TextView) view).getText()).append('\n');
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) appendText(group.getChildAt(i), text);
        }
    }

    private String historyText() throws Exception { return textTree(dialogView(R.id.history_entries)); }

    private int historyCardCount() throws Exception {
        LinearLayout entries = (LinearLayout) dialogView(R.id.history_entries);
        int count = 0;
        for (int i = 0; i < entries.getChildCount(); i++) if (entries.getChildAt(i) instanceof LinearLayout) count++;
        return count;
    }

    private void revealDialogView(int id) throws Exception {
        await("dialog control laid out " + id, () -> dialogView(id) != null && dialogView(id).isLaidOut());
        ui(() -> {
            View view = dialogView(id);
            view.requestRectangleOnScreen(new Rect(0, 0, view.getWidth(), view.getHeight()), true);
        });
        await("dialog control visible " + id, () -> fullyVisible(dialogView(id)));
    }

    private void tapDialog(int id) throws Exception {
        revealDialogView(id);
        ui(() -> {
            View view = dialogView(id);
            check(view != null && view.isEnabled() && view.isClickable(), "Dialog control is not interactive: " + id);
            boolean handled = view.performClick();
            // Switches report OnClickListener handling separately from checked-state listeners.
            if (!(view instanceof Switch)) check(handled, "Dialog control did not handle click: " + id);
        });
    }

    private void openMenuItem(int index, String expected) throws Exception {
        ui(() -> {
            check(dialog() == null, "Cannot open menu over another dialog");
            click(R.id.menu_button);
        });
        await("menu list for " + expected, () -> dialog() != null && dialog().getListView() != null);
        ui(() -> {
            ListView list = dialog().getListView();
            check(index < list.getAdapter().getCount()
                            && expected.equals(String.valueOf(list.getAdapter().getItem(index))),
                    "Menu item " + index + " does not lead to " + expected);
            list.setSelection(index);
        });
        await("visible menu item " + expected, () -> {
            ListView list = dialog().getListView();
            View row = list.getChildAt(index - list.getFirstVisiblePosition());
            return row != null && fullyVisible(row);
        });
        ui(() -> {
            ListView list = dialog().getListView();
            View row = list.getChildAt(index - list.getFirstVisiblePosition());
            check(list.performItemClick(row, index, list.getAdapter().getItemId(index)), "Menu route did not handle click");
        });
    }

    private void closePositiveDialog() throws Exception { closeDialogButton(AlertDialog.BUTTON_POSITIVE); }
    private void closeNegativeDialog() throws Exception { closeDialogButton(AlertDialog.BUTTON_NEGATIVE); }

    private void closeDialogButton(int which) throws Exception {
        ui(() -> {
            AlertDialog current = dialog();
            check(current != null && current.getButton(which) != null && current.getButton(which).performClick(),
                    "Dialog close action is missing");
        });
        await("dialog closed", () -> dialog() == null && activity.hasWindowFocus());
    }

    private void finishActivity() throws Exception {
        MainActivity previous = activity;
        ui(() -> {
            if (dialog() != null) dialog().dismiss();
            previous.finish();
        });
        await("old Activity destroyed", previous::isDestroyed);
    }

    private void launchActivity() throws Exception {
        Intent launch = new Intent(getTargetContext(), MainActivity.class)
                .setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        Activity launched = startActivitySync(launch);
        check(launched instanceof MainActivity, "Relaunch did not return MainActivity");
        activity = (MainActivity) launched;
        ui(() -> activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
        await("relaunched focused portrait", () -> activity.hasWindowFocus() && foreground()
                && orientationReady(Configuration.ORIENTATION_PORTRAIT));
    }

    private void restartActivity() throws Exception { finishActivity(); launchActivity(); }

    /** Test fixtures use the real reset/save paths; only a reproducible engine position is injected. */
    private void prepareFreshGame(SnakeEngine.Mode mode, int level) throws Exception {
        check(dialog() == null, "Fresh fixture must not run under a dialog");
        invoke("pauseGame");
        setField("nextMode", mode); setField("nextLevel", level);
        invoke("saveSettings"); invoke("resetGame");
    }

    private void completeFixture(SnakeEngine.Mode mode, int level, String saved, int existingBest) throws Exception {
        long session = onUi(() -> {
            preferences().edit().putInt("best_" + mode.name() + "_" + level, existingBest).apply();
            prepareFreshGame(mode, level);
            check(game().restore(saved), "Completed-game test position is invalid");
            invoke("saveSession"); invoke("refresh");
            long id = stats().getSessionId();
            click(R.id.action_button);
            return id;
        });
        await("fixture completion and result", () -> game().getState() == SnakeEngine.State.GAME_OVER
                && dialogView(R.id.result_score) != null);
        ui(() -> check(history().find(session) != null, "Finished fixture was not inserted into history"));
    }

    private void invokeCue(SoundEffects.Cue cue) throws Exception {
        Method method = MainActivity.class.getDeclaredMethod("playSound", SoundEffects.Cue.class);
        method.setAccessible(true);
        method.invoke(activity, cue);
    }

    /** Read audio-owned diagnostics on its Handler; never block or inspect those fields on the UI thread. */
    private long audioTurnTime() throws Exception {
        SoundEffects player = onUi(this::sounds);
        Handler audio = objectField(player, "audio", Handler.class);
        long[] time = new long[1];
        Throwable[] failure = new Throwable[1];
        CountDownLatch completed = new CountDownLatch(1);
        check(audio.post(() -> {
            try { time[0] = objectField(player, "lastTurnAt", Long.class); }
            catch (Throwable error) { failure[0] = error; }
            finally { completed.countDown(); }
        }), "Audio diagnostic task was rejected");
        check(completed.await(UI_TIMEOUT, TimeUnit.MILLISECONDS), "Audio diagnostic task timed out");
        if (failure[0] != null) throw new AssertionError(failure[0]);
        return time[0];
    }

    private void awaitAudioTurnAfter(long previous) throws Exception {
        long deadline = SystemClock.uptimeMillis() + UI_TIMEOUT;
        while (SystemClock.uptimeMillis() < deadline) {
            if (audioTurnTime() > previous) return;
            SystemClock.sleep(40);
        }
        throw new AssertionError("Enabled TURN never reached the ready audio player");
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
        Insets insets = decor.getRootWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        int[] origin = new int[2];
        decor.getLocationOnScreen(origin);
        Rect safe = new Rect(origin[0] + insets.left, origin[1] + insets.top,
                origin[0] + decor.getWidth() - insets.right, origin[1] + decor.getHeight() - insets.bottom);
        check(safe.width() > 0 && safe.height() > 0, description + ": empty usable window");
        View board = activity.findViewById(R.id.game_board);
        Rect boardBounds = assertVisibleWithin(board, safe, description + " board");
        int minimum = Math.round(48 * activity.getResources().getDisplayMetrics().density);
        List<Rect> previous = new ArrayList<Rect>();
        LinearLayout brand = activity.findViewById(R.id.game_brand);
        check(!brand.isClickable(), "The logo should not open the picker");
        if (safe.width() >= minimum * 5) {
            check(fullyVisible(brand), "Missing brand");
            String[] lines = {"HADROBYTE", "Pixel arcade"};
            for (int line = 0; line < lines.length; line++) {
                TextView text = (TextView) brand.getChildAt(line);
                check(lines[line].contentEquals(text.getText()), "Wrong brand text");
                check(fullyVisible(text) && text.getLineCount() == 1
                        && text.getLayout().getLineEnd(0) == lines[line].length()
                        && text.getLayout().getLineWidth(0) <= text.getWidth() + 1,
                        description + ": clipped " + lines[line]);
            }
        }
        for (int id : CONTROL_IDS) {
            View control = activity.findViewById(id);
            RetroLayout root = (RetroLayout) board.getParent();
            if (root.pad.getVisibility() == View.GONE && (id == R.id.up_button || id == R.id.down_button || id == R.id.left_button || id == R.id.right_button)) continue;
            if (id == R.id.menu_button || id == R.id.choose_game || id == R.id.action_button) {
                check(control.getParent()==root.header, "System action outside toolbar");
                check(((Button) control).getText().length()==0, "Toolbar isn’t icon only");
                if (root.pad.getVisibility()==View.VISIBLE) {
                    int[] xy=new int[2]; root.pad.getLocationOnScreen(xy);
                    int[] bar=new int[2]; control.getLocationOnScreen(bar);
                    check(bar[1]+control.getHeight()+minimum/3 <= xy[1],"Action too close to the pad");
                }
            }
            if (id == R.id.records_button || id == R.id.settings_button || id == R.id.sound_button) {
                if (control.getVisibility() == View.GONE) {
                    int slots = id == R.id.records_button ? 6 : id == R.id.settings_button ? 5 : 4;
                    int space = Math.round(58 * activity.getResources().getDisplayMetrics().density);
                    check(root.header.getWidth() < minimum * slots + space, "Unexpected hidden shortcut");
                    continue;
                }
            }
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
            setField("skin",0); setField("pattern",0);
            setField("arcadeStats",new cz.belohoubek.hadrobyte.game.ArcadeStats());
            setField("medals",new Achievements());
            setField("freshBadges",0);
            setField("czech", true);
            setField("sound", true);
            setField("haptics", true);
            setField("responsiveTurns", true); setField("turnSounds", true);
            setField("raisedControls", false); setField("swipeSensitivity", 1);
            setField("gestureOnly", false); setField("fullScreen", false); setField("gridVisible", true);
            setField("controlSize", 1); setField("controlHand", 0); setField("theme", GameTheme.CLASSIC);
            setField("soundVolume", 70); setField("resultShownSession", 0L);
            check(history().restore(new GameHistory().serialize()), "Could not reset disposable test history");
            sounds().setEnabled(true); sounds().setVolume(.70f);
            setField("nextLevel", 3);
            setField("nextMode", SnakeEngine.Mode.WRAP);
            invoke("saveSettings");
            invoke("resetGame");
            invoke("buildInterface");
        });
        await("final ready layout", () -> orientationReady(Configuration.ORIENTATION_PORTRAIT)
                && game().getState() == SnakeEngine.State.READY && countdown() == 0);
        ui(() -> {
            check(field("czech", Boolean.class) && game().getMode() == SnakeEngine.Mode.WRAP
                    && game().getLevel() == 3 && game().getScore() == 0, "Final screenshot defaults are incorrect");
            check("NABÍDKA".contentEquals(activity.findViewById(R.id.menu_button).getContentDescription()), "Final screenshot is not Czech");
            check("START".contentEquals(activity.findViewById(R.id.action_button).getContentDescription()), "Final screenshot is not ready to start");
            check(fullyVisible(activity.findViewById(R.id.game_board)), "Final screenshot board is not fully visible");
        });
    }
}
