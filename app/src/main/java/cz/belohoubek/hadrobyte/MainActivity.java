package cz.belohoubek.hadrobyte;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import java.util.Map;
import android.widget.Toast;
import cz.belohoubek.hadrobyte.game.ArcadeStats;
import cz.belohoubek.hadrobyte.game.Backup;
import cz.belohoubek.hadrobyte.game.SnakeEngine.Mode;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.Trace;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Random;
import java.util.Locale;
import java.util.Date;
import java.util.List;
import java.text.DateFormat;

import cz.belohoubek.hadrobyte.game.SnakeEngine;
import cz.belohoubek.hadrobyte.game.StepClock;
import cz.belohoubek.hadrobyte.game.GameHistory;
import cz.belohoubek.hadrobyte.game.SessionStats;

/** Native Android game. Game state and every timer are owned by the UI thread. */
public final class MainActivity extends Activity implements GameBoardView.Controls {
    private static final String SESSION = "session_v1";
    private static final String SESSION_STATS = "session_stats_v1";
    private static final String HISTORY = "history_v1";
    private static final String RESULT_SHOWN = "result_shown_session";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final StepClock stepClock = new StepClock();
    private SnakeEngine engine;
    private SharedPreferences prefs;
    private GameBoardView board;
    private RetroLayout layout;
    private Button actionButton;
    private GlyphButton centerButton, soundButton;
    private int actionGlyph;
    private TextView footer;
    private SoundEffects soundEffects;
    private AlertDialog activeDialog;
    private boolean czech, sound, haptics;
    private boolean responsiveTurns;
    private boolean turnSounds, raisedControls;
    private boolean gestureOnly, fullScreen, gridVisible;
    private int swipeSensitivity, controlSize, controlHand;
    private GameTheme theme = GameTheme.CLASSIC;
    private final GameHistory history = new GameHistory();
    private SessionStats sessionStats;
    private long resultShownSession;
    private boolean keepingScreenOn;
    private int soundVolume;
    private int cachedBest;
    private boolean foreground;
    private boolean newRecord;
    private ArcadeStats arcadeStats;
    private int skin, pattern, newBadges;
    private int nextLevel;
    private SnakeEngine.Mode nextMode;
    private int countdown;
    private int startBest;
    private long countdownDeadline;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!foreground || countdown != 0 || engine.getState() != SnakeEngine.State.RUNNING) return;
            long now = SystemClock.uptimeMillis();
            if (!stepClock.isRunning()) return;
            long playMillis = sessionStats.elapsedMillis(now);
            boolean due = stepClock.isDue(now);
            if (!due && engine.advanceTime(playMillis) != SnakeEngine.StepResult.TIME_UP) {
                refresh();
                scheduleTick();
                return;
            }
            SnakeEngine.StepResult result;
            Trace.beginSection("Hadrobyte.step");
            try { result = due ? engine.step(playMillis) : SnakeEngine.StepResult.TIME_UP; }
            finally { Trace.endSection(); }
            if (due) stepClock.stepCompleted(now, engine.getStepMillis());
            boolean bonus = result == SnakeEngine.StepResult.BONUS;
            if (bonus || result == SnakeEngine.StepResult.ATE || result == SnakeEngine.StepResult.WON) {
                if (bonus) playSound(SoundEffects.Cue.BONUS);
                if (result == SnakeEngine.StepResult.ATE) playSound(SoundEffects.Cue.EAT);
                haptic(board, HapticFeedbackConstants.CLOCK_TICK);
                updateBest();
            }
            boolean finished = result == SnakeEngine.StepResult.TIME_UP || result == SnakeEngine.StepResult.CRASHED || result == SnakeEngine.StepResult.WON;
            if (finished) {
                sessionStats.pause(now);
                recordFinishedGame(now);
                playSound(newRecord ? SoundEffects.Cue.RECORD
                        : result == SnakeEngine.StepResult.WON || engine.timeUp() ? SoundEffects.Cue.WIN : SoundEffects.Cue.GAME_OVER);
                haptic(board, HapticFeedbackConstants.LONG_PRESS);
            }
            if (finished || bonus || result == SnakeEngine.StepResult.ATE) saveSession();
            refresh();
            if (engine.getState() == SnakeEngine.State.RUNNING) {
                if (responsiveTurns && engine.getPendingTurnCount() > 0) {
                    stepClock.requestEarlyStep(SystemClock.uptimeMillis());
                }
                scheduleTick();
            } else {
                stepClock.stop();
                if (finished) handler.post(MainActivity.this::maybeShowResult);
            }
        }
    };

    private final Runnable countdownTick = new Runnable() {
        @Override public void run() {
            if (!foreground || countdown <= 0) return;
            countdown--;
            if (countdown > 0) {
                playSound(SoundEffects.Cue.COUNTDOWN);
                refresh();
                countdownDeadline = Math.max(countdownDeadline + 600, SystemClock.uptimeMillis() + 300);
                handler.postAtTime(this, countdownDeadline);
            } else {
                if (engine.getState() == SnakeEngine.State.READY) engine.start();
                else engine.resume();
                playSound(SoundEffects.Cue.START);
                long now = SystemClock.uptimeMillis();
                sessionStats.start(now);
                stepClock.start(now, engine.getStepMillis());
                if (responsiveTurns && engine.getPendingTurnCount() > 0) stepClock.requestEarlyStep(now);
                refresh();
                scheduleTick();
            }
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("snake_retro", Context.MODE_PRIVATE);
        czech = !"en".equals(prefs.getString("language", "cs"));
        sound = prefs.getBoolean("sound", true);
        haptics = prefs.getBoolean("haptics", true);
        responsiveTurns = prefs.getBoolean("responsive_turns", true);
        turnSounds = prefs.getBoolean("turn_sounds", true);
        raisedControls = prefs.getBoolean("raised_controls", false);
        gestureOnly = prefs.getBoolean("gesture_only", false);
        fullScreen = prefs.getBoolean("full_screen", false);
        gridVisible = prefs.getBoolean("lcd_grid", true);
        swipeSensitivity = clampChoice(prefs.getInt("swipe_sensitivity", 1), 2);
        controlSize = clampChoice(prefs.getInt("control_size", 1), 2);
        controlHand = clampChoice(prefs.getInt("control_hand", 0), 2);
        theme = GameTheme.fromId(prefs.getString("theme", "classic"));
        resultShownSession = prefs.getLong(RESULT_SHOWN, 0);
        soundVolume = Math.max(0, Math.min(100, prefs.getInt("sound_volume", 70)));
        nextLevel = Math.max(1, Math.min(9, prefs.getInt("level", 3)));
        nextMode = Mode.fromName(prefs.getString("mode", "WRAP"));
        skin = clampChoice(prefs.getInt("skin",0),2);
        pattern = clampChoice(prefs.getInt("pattern",0),2);
        engine = new SnakeEngine(24, 24, new Random());
        // The atomic preferences snapshot can be newer than Android's saved Bundle.
        String saved = prefs.getString(SESSION, "");
        String metadata = prefs.getString(SESSION_STATS, "");
        boolean restored = !saved.isEmpty() && engine.restore(saved);
        if (!restored && state != null) {
            saved = state.getString(SESSION, "");
            metadata = state.getString(SESSION_STATS, "");
            restored = !saved.isEmpty() && engine.restore(saved);
        }
        if (!restored) engine.reset(nextMode, nextLevel);
        cachedBest = readBest();
        boolean historyRestored = history.restore(prefs.getString(HISTORY, ""));
        if (!historyRestored) resultShownSession = 0;
        arcadeStats = ArcadeStats.restore(prefs.getString("arcade_stats", ""), history);
        sessionStats = SessionStats.restore(metadata);
        boolean activeSave = engine.getState() == SnakeEngine.State.READY || engine.getState() == SnakeEngine.State.PAUSED;
        boolean metadataMatchesHistory = sessionStats != null
                && sessionStats.getSessionId() <= history.lastAllocatedSessionId()
                && (!activeSave || sessionStats.getSessionId() > history.lastCompletedSessionId());
        if (!restored || !historyRestored || !metadataMatchesHistory || !sessionStats.matches(saved)) {
            sessionStats = new SessionStats(history.allocateSessionId(), currentBest(),
                    engine.getState() == SnakeEngine.State.READY || engine.getMode().arcade());
            if (engine.getMode().arcade() && engine.activeMillis() > 0) {
                sessionStats.start(0);
                sessionStats.pause(engine.activeMillis());
            }
        }
        startBest = sessionStats.getPriorBest();
        newRecord = engine.getScore() > startBest && engine.getScore() > 0;
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        soundEffects = new SoundEffects(this, sound, soundVolume / 100f);

        // API 30 is the minimum: use platform insets for system bars and camera cutouts.
        getWindow().setDecorFitsSystemWindows(false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarContrastEnforced(false);
        WindowManager.LayoutParams attributes = getWindow().getAttributes();
        attributes.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        getWindow().setAttributes(attributes);
        buildInterface();
        saveSession();
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::handleBack);
        }
    }

    private String tr(String cs, String en) { return czech ? cs : en; }
    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private static int clampChoice(int value, int maximum) { return Math.max(0, Math.min(maximum, value)); }

    private void buildInterface() {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(3), 0, dp(3), 0);
        LinearLayout wordmark = new LinearLayout(this);
        wordmark.setOrientation(LinearLayout.VERTICAL);
        TextView title = label("HADROBYTE", 22, theme.paper, true);
        title.setLetterSpacing(.065f);
        title.setMaxLines(1);
        title.setAutoSizeTextTypeUniformWithConfiguration(11, 22, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        wordmark.addView(title);
        TextView edition = label(tr("VÝBĚR HRY  ▾", "CHOOSE GAME  ▾"), 9, theme.muted, true);
        edition.setPadding(0, dp(2), 0, 0);
        edition.setMaxLines(1);
        edition.setAutoSizeTextTypeUniformWithConfiguration(7, 9, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        wordmark.addView(edition);
        wordmark.setClickable(true);
        wordmark.setFocusable(true);
        wordmark.setId(R.id.choose_game);
        wordmark.setGravity(Gravity.CENTER_VERTICAL);
        wordmark.setOnClickListener(v -> { pauseGame(); showModes(); });
        header.addView(wordmark, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1));
        soundButton = glyphButton(R.drawable.ic_gui_volume_on, tr("Vypnout zvuk", "Turn sound off"));
        soundButton.setId(R.id.sound_button);
        soundButton.setOnClickListener(v -> {
            sound = !sound;
            prefs.edit().putBoolean("sound", sound).apply();
            soundEffects.setEnabled(sound);
            if (sound) playSound(SoundEffects.Cue.EAT);
            refresh();
        });
        addHeaderButton(header, soundButton);
        GlyphButton records = glyphButton(R.drawable.ic_gui_trophy, tr("Rekordy", "High scores"));
        records.setId(R.id.records_button);
        records.setOnClickListener(v -> { pauseGame(); showRecords(); });
        addHeaderButton(header, records);
        GlyphButton settings = glyphButton(R.drawable.ic_gui_settings, tr("Nastavení", "Settings"));
        settings.setId(R.id.settings_button);
        settings.setOnClickListener(v -> { pauseGame(); showSettings(); });
        addHeaderButton(header, settings);

        board = new GameBoardView(this, engine, this);
        board.setId(R.id.game_board);
        board.setTheme(theme);
        board.setSwipeSensitivity(swipeSensitivity);
        board.setGridVisible(gridVisible);
        Button menuButton = button(tr("NABÍDKA", "MENU"), false);
        menuButton.setId(R.id.menu_button);
        addButtonGlyph(menuButton, R.drawable.ic_gui_menu, theme.paper);
        menuButton.setOnClickListener(v -> showMenu());
        actionButton = button("START", true);
        actionButton.setId(R.id.action_button);
        actionGlyph = 0;
        actionButton.setOnClickListener(v -> primaryAction());

        DirectionPad pad = new DirectionPad(this);
        Button up = directionButton("▲", "2", tr("Nahoru", "Up"), SnakeEngine.Direction.UP, R.id.up_button);
        Button down = directionButton("▼", "8", tr("Dolů", "Down"), SnakeEngine.Direction.DOWN, R.id.down_button);
        Button left = directionButton("◀", "4", tr("Doleva", "Left"), SnakeEngine.Direction.LEFT, R.id.left_button);
        Button right = directionButton("▶", "6", tr("Doprava", "Right"), SnakeEngine.Direction.RIGHT, R.id.right_button);
        centerButton = glyphButton(R.drawable.ic_gui_play, "START");
        centerButton.setId(R.id.center_button);
        centerButton.setOnClickListener(v -> primaryAction());
        pad.addView(up); pad.addView(left); pad.addView(centerButton); pad.addView(right); pad.addView(down);

        footer = label(gestureOnly ? tr("TAHEM PRSTU", "SWIPE TO TURN") : tr("TLAČÍTKA  /  TAH PRSTEM", "BUTTONS  /  SWIPE TO TURN"), 9, theme.muted, true);
        footer.setGravity(Gravity.CENTER);
        footer.setLetterSpacing(.12f);
        footer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        layout = new RetroLayout(this, header, board, menuButton, actionButton, pad, footer);
        layout.configure(theme, controlSize, controlHand, raisedControls);
        layout.setGestureOnly(gestureOnly);
        layout.setFullScreen(fullScreen);
        layout.setOnApplyWindowInsetsListener((view, insets) -> {
            // Temporary system bars (swipes, dialogs and focus transitions) overlay
            // the game. A cutout or multi-window caption is always reserved.
            int chrome = fullScreen ? WindowInsets.Type.captionBar() : WindowInsets.Type.systemBars();
            Insets bars = insets.getInsetsIgnoringVisibility(chrome | WindowInsets.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        setContentView(layout);
        layout.requestApplyInsets();
        // Android 11's PhoneWindow requires its decor to exist before asking
        // for the insets controller. Wait until setContentView has attached it.
        layout.post(() -> {
            if (isFinishing() || isDestroyed()) return;
            WindowInsetsController controller = getWindow().getDecorView().getWindowInsetsController();
            if (controller != null) controller.setSystemBarsAppearance(0,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
            applySystemBars();
        });
        refresh();
    }

    private GlyphButton glyphButton(int icon, String description) {
        GlyphButton button = new GlyphButton(this);
        styleButton(button, false);
        button.setText("");
        button.setGlyph(icon, theme.paper);
        button.setContentDescription(description);
        return button;
    }

    private void addHeaderButton(LinearLayout header, GlyphButton button) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(48), dp(48));
        lp.leftMargin = dp(4);
        header.addView(button, lp);
    }

    private void addButtonGlyph(Button button, int resource, int tint) {
        Drawable drawable = getDrawable(resource);
        if (drawable == null) return;
        drawable = drawable.mutate(); drawable.setTint(tint);
        int size = dp(18); drawable.setBounds(0, 0, size, size);
        button.setCompoundDrawablePadding(dp(5));
        button.setCompoundDrawablesRelative(drawable, null, null, null);
    }

    private void applySystemBars() {
        if (isFinishing() || isDestroyed() || !hasWindowFocus() || activeDialog != null) return;
        WindowInsetsController controller = getWindow().getDecorView().getWindowInsetsController();
        if (controller == null) return;
        controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        if (fullScreen) controller.hide(WindowInsets.Type.systemBars());
        else controller.show(WindowInsets.Type.systemBars());
    }

    private Button directionButton(String arrow, String number, String description,
                                   SnakeEngine.Direction direction, int id) {
        Button button = new ImmediateButton(this);
        styleButton(button, false);
        button.setText(String.format(Locale.ROOT, "%s%n%s", arrow, number));
        button.setTextSize(14);
        button.setLineSpacing(-dp(3), 1f);
        button.setId(id);
        button.setContentDescription(description + " · " + number);
        button.setOnClickListener(v -> direction(direction));
        return button;
    }

    private Button button(String text, boolean primary) {
        Button button = new Button(this);
        styleButton(button, primary);
        button.setText(text);
        return button;
    }

    private void styleButton(Button button, boolean primary) {
        button.setAllCaps(false);
        button.setTextColor(primary ? theme.primaryText : theme.paper);
        button.setTextSize(12);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setLetterSpacing(.06f);
        button.setPadding(dp(5), 0, dp(5), 0);
        button.setMinWidth(0); button.setMinimumWidth(0);
        button.setMinHeight(0); button.setMinimumHeight(0);
        button.setStateListAnimator(null);
        button.setSoundEffectsEnabled(false);
        button.setElevation(dp(1));
        button.setGravity(Gravity.CENTER);
        button.setAutoSizeTextTypeUniformWithConfiguration(9, 14, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        int[] colors = primary ? new int[]{theme.primaryTop, theme.primaryBottom}
                : new int[]{theme.buttonTop, theme.buttonBottom};
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors);
        background.setCornerRadius(dp(12));
        background.setStroke(dp(1), primary ? theme.accent : theme.buttonStroke);
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE); mask.setCornerRadius(dp(12));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(Color.argb(45, 255, 255, 255)),
                background, mask));
        // Haptics are explicit so the in-game setting applies consistently.
        button.setHapticFeedbackEnabled(true);
    }

    private TextView label(String text, float size, int color, boolean bold) {
        TextView label = new TextView(this);
        label.setText(text); label.setTextSize(size); label.setTextColor(color);
        label.setFontFeatureSettings("tnum");
        label.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        label.setIncludeFontPadding(false);
        return label;
    }

    private void refresh() {
        if (board == null) return;
        SnakeEngine.State state = engine.getState();
        boolean playing = state == SnakeEngine.State.RUNNING || countdown > 0;
        String action = playing ? tr("PAUZA", "PAUSE")
                : state == SnakeEngine.State.PAUSED ? tr("POKRAČOVAT", "RESUME")
                : state == SnakeEngine.State.READY ? "START" : tr("HRÁT ZNOVU", "PLAY AGAIN");
        setTextIfChanged(actionButton, action);
        int glyph = playing ? R.drawable.ic_gui_pause
                : state == SnakeEngine.State.GAME_OVER || state == SnakeEngine.State.WON ? R.drawable.ic_gui_restart : R.drawable.ic_gui_play;
        centerButton.setGlyph(glyph, theme.paper);
        if (actionGlyph != glyph) { actionGlyph = glyph; addButtonGlyph(actionButton, glyph, theme.primaryText); }
        if (!TextUtils.equals(centerButton.getContentDescription(), action)) centerButton.setContentDescription(action);
        soundButton.setGlyph(sound ? R.drawable.ic_gui_volume_on : R.drawable.ic_gui_volume_off, sound ? theme.accent : theme.muted);
        String soundState = sound ? tr("Zapnuto", "On") : tr("Vypnuto", "Off");
        if (!TextUtils.equals(soundButton.getStateDescription(), soundState)) soundButton.setStateDescription(soundState);
        String soundDescription = sound ? tr("Vypnout zvuk", "Turn sound off") : tr("Zapnout zvuk", "Turn sound on");
        if (!TextUtils.equals(soundButton.getContentDescription(), soundDescription)) soundButton.setContentDescription(soundDescription);
        board.setLook(skin, pattern, modeTitle(engine.getMode()));
        board.update(czech, currentBest(), countdown, newRecord);
        boolean keepAwake = playing && foreground;
        if (keepingScreenOn != keepAwake) {
            keepingScreenOn = keepAwake;
            if (keepAwake) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    private void setTextIfChanged(TextView view, String text) {
        if (!TextUtils.equals(view.getText(), text)) view.setText(text);
    }

    private void scheduleTick() {
        handler.removeCallbacks(tick);
        if (foreground && countdown == 0 && stepClock.isRunning()
                && engine.getState() == SnakeEngine.State.RUNNING) {
            long deadline = stepClock.nextStepAt();
            if (engine.getMode() == Mode.SPRINT || engine.getBonus() != null) {
                long now = SystemClock.uptimeMillis();
                long elapsed = sessionStats.elapsedMillis(now);
                if (engine.getMode() == Mode.SPRINT)
                    deadline = Math.min(deadline, now + Math.max(0, SnakeEngine.SPRINT_MS - elapsed));
                if (engine.getBonus() != null)
                    deadline = Math.min(deadline, now + Math.max(0, engine.activeMillis() + engine.bonusLeft() - elapsed));
            }
            handler.postAtTime(tick, deadline);
        }
    }

    @Override public void primaryAction() {
        if (!foreground || activeDialog != null) return;
        haptic(actionButton, HapticFeedbackConstants.KEYBOARD_TAP);
        if (engine.getState() == SnakeEngine.State.RUNNING || countdown > 0) {
            pauseGame();
        } else {
            if (engine.getState() == SnakeEngine.State.GAME_OVER || engine.getState() == SnakeEngine.State.WON) {
                resetGame();
            }
            beginCountdown();
        }
    }

    @Override public boolean direction(SnakeEngine.Direction direction) {
        if (!foreground || activeDialog != null) return false;
        if (engine.getState() == SnakeEngine.State.GAME_OVER || engine.getState() == SnakeEngine.State.WON) return false;
        if (engine.getState() == SnakeEngine.State.PAUSED && countdown == 0) return false;
        boolean accepted;
        Trace.beginSection("Hadrobyte.direction");
        try { accepted = engine.queueDirection(direction); }
        finally { Trace.endSection(); }
        if (accepted) {
            haptic(board, HapticFeedbackConstants.KEYBOARD_TAP);
            playSound(SoundEffects.Cue.TURN);
            if (countdown == 0 && responsiveTurns
                    && stepClock.requestEarlyStep(SystemClock.uptimeMillis())) scheduleTick();
        }
        if (engine.getState() == SnakeEngine.State.READY && countdown == 0) beginCountdown();
        return accepted;
    }

    private void beginCountdown() {
        handler.removeCallbacks(tick);
        handler.removeCallbacks(countdownTick);
        stepClock.stop();
        // Accept turns during the countdown, including a resume from PAUSED.
        // No movement is scheduled until the countdown reaches zero.
        if (engine.getState() == SnakeEngine.State.READY) engine.start();
        else engine.resume();
        countdown = 3;
        playSound(SoundEffects.Cue.COUNTDOWN);
        refresh();
        countdownDeadline = SystemClock.uptimeMillis() + 600;
        handler.postAtTime(countdownTick, countdownDeadline);
    }

    private void pauseGame() { pauseGame(true); }

    private void pauseGame(boolean audible) {
        boolean wasPlaying = engine.getState() == SnakeEngine.State.RUNNING || countdown > 0;
        long now = SystemClock.uptimeMillis();
        if (sessionStats != null) {
            sessionStats.pause(now);
            if (engine.advanceTime(sessionStats.elapsedMillis(now)) == SnakeEngine.StepResult.TIME_UP) {
                recordFinishedGame(now);
                handler.post(this::maybeShowResult);
            }
        }
        handler.removeCallbacks(tick);
        handler.removeCallbacks(countdownTick);
        stepClock.stop();
        countdown = 0;
        engine.pause();
        if (audible && wasPlaying) playSound(SoundEffects.Cue.PAUSE);
        saveSession();
        refresh();
    }

    private void resetGame() {
        handler.removeCallbacks(tick);
        handler.removeCallbacks(countdownTick);
        stepClock.stop();
        countdown = 0;
        if (engine.getState() == SnakeEngine.State.PAUSED)
            arcadeStats.abandon(sessionStats.elapsedMillis(SystemClock.uptimeMillis()));
        newBadges = 0;
        engine.reset(nextMode, nextLevel);
        cachedBest = readBest();
        startBest = currentBest();
        sessionStats = new SessionStats(history.allocateSessionId(), startBest, true);
        newRecord = false;
        saveSession();
        refresh();
    }

    private String bestKey(SnakeEngine.Mode mode, int level) { return "best_" + mode.name() + "_" + level; }
    private int readBest() { return Math.max(0, prefs.getInt(bestKey(engine.getMode(), engine.getLevel()), 0)); }
    private int currentBest() { return cachedBest; }

    private void updateBest() {
        if (engine.getScore() > currentBest()) {
            cachedBest = engine.getScore();
            prefs.edit().putInt(bestKey(engine.getMode(), engine.getLevel()), engine.getScore()).apply();
        }
        if (engine.getScore() > startBest && engine.getScore() > 0) newRecord = true;
    }

    private void saveSession() {
        if (engine == null || prefs == null || sessionStats == null) return;
        String engineSave = engine.serialize();
        sessionStats.bindTo(engineSave);
        prefs.edit().putString("arcade_stats",arcadeStats.serialize()).putString(SESSION, engineSave)
                .putString(SESSION_STATS, sessionStats.serialize(SystemClock.uptimeMillis()))
                .putString(HISTORY, history.serialize()).putLong(RESULT_SHOWN, resultShownSession).apply();
    }

    private void playSound(SoundEffects.Cue cue) {
        if (cue == SoundEffects.Cue.TURN && !turnSounds) return;
        if (soundEffects != null) soundEffects.play(cue);
    }

    private void haptic(View view, int kind) {
        if (haptics && view != null) view.performHapticFeedback(kind);
    }

    private void showMenu() {
        pauseGame();
        String first = engine.getState() == SnakeEngine.State.READY ? tr("Začít hrát", "Start playing")
                : engine.getState() == SnakeEngine.State.PAUSED ? tr("Pokračovat ve hře", "Resume game")
                : tr("Hrát znovu", "Play again");
        String[] items = {first, tr("Nová hra a mapy", "New game & maps"), tr("Nastavení", "Settings"),
                tr("Rekordy", "High scores"), tr("Historie her", "Game history"),
                tr("Statistiky a úspěchy", "Stats & achievements"), tr("Záloha a obnova", "Backup & restore"),
                tr("Jak hrát", "How to play"),
                tr("O hře a licence", "About & licenses"), tr("Ukončit", "Exit")};
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("HADROBYTE")
                .setItems(items, (d, index) -> {
                    activeDialog = null;
                    if (index == 0) primaryAction();
                    if (index == 1) showModes();
                    if (index == 2) showSettings();
                    if (index == 3) showRecords();
                    if (index == 4) showHistory();
                    if (index == 5) showStats();
                    if (index == 6) showBackup();
                    if (index == 7) showHelp();
                    if (index == 8) showAbout();
                    // Only explicit Exit removes the game from Recents. Home keeps it paused.
                    if (index == 9) finishAndRemoveTask();
                }).setNegativeButton(tr("Zavřít", "Close"), null).create();
        showDialog(dialog);
    }

    private void launchMode(Mode choice, int level) {
        nextMode = choice;
        nextLevel = level;
        saveSettings();
        resetGame();
        beginCountdown();
    }

    private void confirmNewGame(Mode choice, int level) {
        if (engine.getState() != SnakeEngine.State.PAUSED) {
            launchMode(choice,level); return;
        }
        showDialog(new AlertDialog.Builder(this).setTitle(tr("Začít novou hru?", "Start a new game?"))
                .setMessage(tr("Rozehraná hra se nahradí. Uložené rekordy zůstanou.",
                        "This replaces your current game. Your saved high scores stay."))
                .setNegativeButton(tr("Zpět", "Back"), null)
                .setPositiveButton(tr("Nová hra", "New game"), (d, which) -> {
                    activeDialog = null; launchMode(choice, level);
                }).create());
    }

    private void showSettings() { showSettings(0); }

    private void showSettings(int scrollPosition) {
        LinearLayout content = dialogColumn();
        ScrollView scroll = new ScrollView(this);
        scroll.setId(R.id.settings_scroll);
        scroll.setFillViewport(false);
        scroll.addView(content);

        // Quick navigation jumps within the same scroll view; existing controls keep their IDs.
        LinearLayout jumpRow1 = new LinearLayout(this), jumpRow2 = new LinearLayout(this), jumpRow3 = new LinearLayout(this);
        content.addView(jumpRow1); content.addView(jumpRow2); content.addView(jumpRow3);
        Button jumpControl = jumpButton(jumpRow1, tr("Ovládání", "Controls"));
        Button jumpLook = jumpButton(jumpRow1, tr("Vzhled", "Appearance"));
        Button jumpAudio = jumpButton(jumpRow2, tr("Zvuk", "Sound"));
        Button jumpGame = jumpButton(jumpRow2, tr("Hra", "Game"));
        Button jumpLanguage = jumpButton(jumpRow3, tr("Jazyk", "Language"));
        Button jumpAbout = jumpButton(jumpRow3, tr("O hře", "About"));
        jumpAbout.setOnClickListener(v -> showAbout());
        TextView controlsHeading = section(content, tr("OVLÁDÁNÍ", "CONTROLS"));
        jumpControl.setOnClickListener(v -> scroll.smoothScrollTo(0, controlsHeading.getTop()));
        addSwitch(content, R.id.responsive_switch, tr("Rychlá odezva zatáčení", "Responsive turns"), responsiveTurns,
                (button, checked) -> { responsiveTurns = checked; saveSettings(); });
        paragraph(content, tr("Zapnuto: zatáčky mohou uspíšit další krok. Vypnuto: klasické pravidelné tempo.",
                "On: turns can advance the next move. Off: classic regular timing."));
        Button sensitivity = settingButton(content, sensitivityTitle(), R.id.sensitivity_button);
        Button size = settingButton(content, controlSizeTitle(), R.id.control_size_button);
        Button hand = settingButton(content, controlHandTitle(), R.id.control_hand_button);
        addSwitch(content, R.id.raised_controls_switch, tr("Ovladač výš", "Raise controls"), raisedControls,
                (button, checked) -> { raisedControls = checked; saveSettings(); applyControlSettings(); });

        addSwitch(content, R.id.gesture_only_switch, tr("Jen gesta (skrýt směrová tlačítka)", "Swipe only (hide direction pad)"), gestureOnly,
                (button, checked) -> { gestureOnly = checked; saveSettings(); applyControlSettings(); });
        TextView lookHeading = section(content, tr("VZHLED A NÁHLED OVLÁDÁNÍ", "APPEARANCE & CONTROL PREVIEW"));
        jumpLook.setOnClickListener(v -> scroll.smoothScrollTo(0, lookHeading.getTop()));
        Button themeButton = settingButton(content, themeTitle(), R.id.theme_button);
        Button snakeStyle = settingButton(content, skinTitle(), R.id.snake_style);
        Button boardStyle = settingButton(content, patternTitle(), R.id.board_style);
        snakeStyle.setOnClickListener(v -> {
            skin = (skin + 1) % 3; snakeStyle.setText(skinTitle()); saveSettings(); updateLookPreview();
        });
        boardStyle.setOnClickListener(v -> {
            pattern = (pattern + 1) % 3; boardStyle.setText(patternTitle()); saveSettings(); updateLookPreview();
        });
        addSwitch(content, R.id.fullscreen_switch, tr("Celá obrazovka", "Full screen"), fullScreen,
                (button, checked) -> {
                    fullScreen = checked;
                    layout.setFullScreen(checked);
                    saveSettings();
                });
        addSwitch(content, R.id.grid_switch, tr("LCD mřížka", "LCD grid"), gridVisible,
                (button, checked) -> { gridVisible = checked; saveSettings(); applyControlSettings(); updateLookPreview(); });
        ControlPreviewView preview = new ControlPreviewView(this);
        preview.setId(R.id.control_preview);
        preview.setCzech(czech);
        preview.setTheme(theme);
        preview.setLook(skin,pattern,gridVisible);
        preview.setSwipeSensitivity(swipeSensitivity);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(-1, dp(226));
        previewParams.topMargin = dp(8);
        previewParams.bottomMargin = dp(8);
        content.addView(preview, previewParams);
        LinearLayout previewButtons = new LinearLayout(this);
        SnakeEngine.Direction[] directions = {SnakeEngine.Direction.LEFT, SnakeEngine.Direction.UP,
                SnakeEngine.Direction.DOWN, SnakeEngine.Direction.RIGHT};
        String[] arrows = {"◀", "▲", "▼", "▶"};
        String[] names = {tr("Doleva", "Left"), tr("Nahoru", "Up"), tr("Dolů", "Down"), tr("Doprava", "Right")};
        for (int i = 0; i < directions.length; i++) {
            final SnakeEngine.Direction direction = directions[i];
            Button trial = new ImmediateButton(this);
            styleButton(trial, false);
            trial.setText(arrows[i]);
            trial.setContentDescription(tr("Vyzkoušet: ", "Try: ") + names[i]);
            trial.setOnClickListener(v -> { preview.turn(direction); haptic(trial, HapticFeedbackConstants.KEYBOARD_TAP); });
            LinearLayout.LayoutParams trialParams = new LinearLayout.LayoutParams(0, dp(50), 1);
            if (i > 0) trialParams.leftMargin = dp(6);
            previewButtons.addView(trial, trialParams);
        }
        content.addView(previewButtons);
        paragraph(content, tr("Táhni po náhledu nebo vyzkoušej šipky. Rozehraná hra zůstává pozastavená.",
                "Swipe on the preview or try the arrows. Your saved game stays paused."));
        sensitivity.setOnClickListener(v -> {
            swipeSensitivity = (swipeSensitivity + 1) % 3;
            sensitivity.setText(sensitivityTitle());
            preview.setSwipeSensitivity(swipeSensitivity);
            saveSettings(); applyControlSettings();
        });
        size.setOnClickListener(v -> {
            controlSize = (controlSize + 1) % 3;
            size.setText(controlSizeTitle()); saveSettings(); applyControlSettings();
        });
        hand.setOnClickListener(v -> {
            controlHand = (controlHand + 1) % 3;
            hand.setText(controlHandTitle()); saveSettings(); applyControlSettings();
        });
        themeButton.setOnClickListener(v -> {
            int position = scroll.getScrollY();
            theme = GameTheme.values()[(theme.ordinal() + 1) % GameTheme.values().length];
            saveSettings();
            if (activeDialog != null) activeDialog.dismiss();
            activeDialog = null;
            buildInterface(); showSettings(position);
        });

        TextView audioHeading = section(content, tr("ZVUK A HMATOVÁ ODEZVA", "SOUND & HAPTICS"));
        jumpAudio.setOnClickListener(v -> scroll.smoothScrollTo(0, audioHeading.getTop()));
        addSwitch(content, R.id.sound_switch, tr("Retro zvuky", "Retro sounds"), sound, (button, checked) -> {
            sound = checked; saveSettings(); soundEffects.setEnabled(sound);
            if (sound) playSound(SoundEffects.Cue.EAT);
            refresh();
        });
        addSwitch(content, R.id.turn_sound_switch, tr("Zvuk při zatáčení", "Turn sound"), turnSounds,
                (button, checked) -> { turnSounds = checked; saveSettings(); });
        TextView volumeLabel = label(volumeTitle(), 12, theme.paper, true);
        volumeLabel.setPadding(0, dp(10), 0, 0);
        content.addView(volumeLabel);
        SeekBar volume = new SeekBar(this);
        volume.setId(R.id.sound_volume_slider);
        volume.setMax(100); volume.setProgress(soundVolume);
        volume.setContentDescription(tr("Hlasitost zvuků hry", "Game sound volume"));
        tintSlider(volume);
        content.addView(volume, new LinearLayout.LayoutParams(-1, dp(48)));
        volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (!fromUser) return;
                soundVolume = progress; volumeLabel.setText(volumeTitle());
                soundEffects.setVolume(soundVolume / 100f); saveSettings();
            }
            public void onStartTrackingTouch(SeekBar bar) { }
            public void onStopTrackingTouch(SeekBar bar) { playSound(SoundEffects.Cue.EAT); }
        });
        addSwitch(content, R.id.haptic_switch, tr("Hmatová odezva", "Haptic feedback"), haptics,
                (button, checked) -> { haptics = checked; saveSettings(); });

        TextView gameHeading = section(content, tr("NOVÁ HRA", "NEW GAME"));
        jumpGame.setOnClickListener(v -> scroll.smoothScrollTo(0, gameHeading.getTop()));
        Button modeButton = settingButton(content, modeTitle(nextMode), R.id.mode_button);
        modeButton.setOnClickListener(v -> {
            nextMode = Mode.values()[(nextMode.ordinal()+1) % Mode.values().length];
            modeButton.setText(modeTitle(nextMode));
            saveSettings(); applySettingsToReadyGame();
        });
        TextView speedLabel = label(speedTitle(), 12, theme.paper, true);
        speedLabel.setPadding(0, dp(10), 0, 0);
        content.addView(speedLabel);
        SeekBar speed = new SeekBar(this);
        speed.setId(R.id.speed_slider);
        speed.setMax(8); speed.setProgress(nextLevel - 1);
        speed.setContentDescription(tr("Počáteční rychlost", "Starting speed"));
        tintSlider(speed);
        content.addView(speed, new LinearLayout.LayoutParams(-1, dp(48)));
        speed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (!fromUser) return;
                nextLevel = progress + 1; speedLabel.setText(speedTitle());
                saveSettings(); applySettingsToReadyGame();
            }
            public void onStartTrackingTouch(SeekBar bar) { }
            public void onStopTrackingTouch(SeekBar bar) { }
        });
        paragraph(content, tr("1 = pohoda · 9 = rychlé prsty. Režim a rychlost se použijí pro novou hru.",
                "1 = easy pace · 9 = quick fingers. Mode and speed apply to the next game."));

        TextView languageHeading = section(content, tr("JAZYK", "LANGUAGE"));
        jumpLanguage.setOnClickListener(v -> scroll.smoothScrollTo(0, languageHeading.getTop()));
        Button language = settingButton(content, czech ? "Čeština  /  EN" : "English  /  CZ", R.id.language_button);
        language.setOnClickListener(v -> {
            int position = scroll.getScrollY();
            czech = !czech; saveSettings();
            if (activeDialog != null) activeDialog.dismiss();
            activeDialog = null;
            buildInterface(); showSettings(position);
        });
        showDialog(new AlertDialog.Builder(this).setTitle(tr("Nastavení", "Settings"))
                .setView(scroll).setPositiveButton(tr("Hotovo", "Done"), null).create());
        scroll.post(() -> scroll.scrollTo(0, scrollPosition));
    }

    private LinearLayout dialogColumn() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(22), dp(6), dp(22), dp(18));
        return content;
    }

    private Button jumpButton(LinearLayout row, String title) {
        Button button = button(title, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(48), 1);
        lp.setMargins(dp(3), dp(3), dp(3), dp(3)); row.addView(button, lp);
        return button;
    }

    private TextView section(LinearLayout content, String text) {
        TextView heading = label(text, 11, theme.accent, true);
        heading.setLetterSpacing(.08f);
        heading.setPadding(0, dp(18), 0, dp(8));
        content.addView(heading);
        return heading;
    }

    private void paragraph(LinearLayout content, String text) {
        TextView textView = label(text, 12, theme.muted, false);
        textView.setLineSpacing(dp(2), 1f);
        textView.setPadding(0, dp(8), 0, dp(10));
        content.addView(textView);
    }

    private Button settingButton(LinearLayout content, String title, int id) {
        Button view = button(title, false);
        view.setId(id);
        view.setMinHeight(dp(52));
        LinearLayout.LayoutParams parameters = new LinearLayout.LayoutParams(-1, -2);
        parameters.topMargin = dp(6);
        content.addView(view, parameters);
        return view;
    }

    private Switch addSwitch(LinearLayout content, int id, String title, boolean checked,
                             CompoundButton.OnCheckedChangeListener listener) {
        Switch control = new Switch(this);
        control.setId(id); control.setText(title); control.setTextColor(theme.paper);
        control.setTextSize(14); control.setChecked(checked); control.setMinHeight(dp(52));
        control.setPadding(0, dp(8), 0, dp(8));
        control.setThumbTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{theme.accent, theme.muted}));
        control.setTrackTintList(ColorStateList.valueOf(theme.buttonStroke));
        content.addView(control, new LinearLayout.LayoutParams(-1, -2));
        control.setOnCheckedChangeListener(listener);
        return control;
    }

    private void tintSlider(SeekBar slider) {
        slider.setProgressTintList(ColorStateList.valueOf(theme.accent));
        slider.setThumbTintList(ColorStateList.valueOf(theme.accent));
    }

    private void applyControlSettings() {
        if (board != null) { board.setSwipeSensitivity(swipeSensitivity); board.setGridVisible(gridVisible); }
        if (layout != null) { layout.configure(theme, controlSize, controlHand, raisedControls); layout.setGestureOnly(gestureOnly); }
        if (footer != null) footer.setText(gestureOnly ? tr("TAHEM PRSTU", "SWIPE TO TURN") : tr("TLAČÍTKA  /  TAH PRSTEM", "BUTTONS  /  SWIPE TO TURN"));
    }

    private String sensitivityTitle() {
        String[] names = czech ? new String[]{"Nízká", "Střední", "Vysoká"} : new String[]{"Low", "Medium", "High"};
        return tr("Citlivost tahu: ", "Swipe sensitivity: ") + names[swipeSensitivity];
    }

    private String controlSizeTitle() {
        String[] names = czech ? new String[]{"Menší", "Standardní", "Větší"} : new String[]{"Small", "Standard", "Large"};
        return tr("Velikost tlačítek: ", "Button size: ") + names[controlSize];
    }

    private String controlHandTitle() {
        String[] names = czech ? new String[]{"Uprostřed", "Levá ruka", "Pravá ruka"} : new String[]{"Centered", "Left hand", "Right hand"};
        return tr("Poloha: ", "Position: ") + names[controlHand];
    }

    private String themeTitle() {
        String title = theme == GameTheme.AMBER ? tr("Jantarový displej", "Amber display")
                : theme == GameTheme.DARK ? tr("Tmavý kontrastní", "Dark contrast")
                : theme == GameTheme.ICE ? tr("Ledově modrý", "Ice blue") : tr("Zelený LCD", "Green LCD");
        return tr("Motiv: ", "Theme: ") + title;
    }

    private String speedTitle() {
        return String.format(Locale.ROOT, tr("POČÁTEČNÍ RYCHLOST: %d / 9", "STARTING SPEED: %d / 9"), nextLevel);
    }

    private String volumeTitle() {
        return String.format(Locale.ROOT, tr("HLASITOST: %d %%", "VOLUME: %d %%"), soundVolume);
    }

    private void saveSettings() {
        prefs.edit().putInt("skin", skin).putInt("pattern", pattern).putString("language", czech ? "cs" : "en").putBoolean("sound", sound)
                .putBoolean("haptics", haptics).putBoolean("responsive_turns", responsiveTurns)
                .putBoolean("turn_sounds", turnSounds).putBoolean("raised_controls", raisedControls)
                .putBoolean("gesture_only", gestureOnly).putBoolean("full_screen", fullScreen).putBoolean("lcd_grid", gridVisible)
                .putInt("swipe_sensitivity", swipeSensitivity).putInt("control_size", controlSize)
                .putInt("control_hand", controlHand).putString("theme", theme.id)
                .putInt("sound_volume", soundVolume).putInt("level", nextLevel).putString("mode", nextMode.name()).apply();
    }

    private void applySettingsToReadyGame() {
        if (engine.getState() == SnakeEngine.State.READY) resetGame();
    }

    private String modeTitle(SnakeEngine.Mode mode) {
        switch (mode) {
            case WRAP: return tr("Průchozí okraje","Open edges");
            case CLASSIC: return tr("Pevné okraje","Solid walls");
            case SPRINT: return "Sprint · 60 s";
            case ISLANDS: return tr("Ostrovy","Islands");
            case GATES: return tr("Brány","Gates");
            case MAZE: return tr("Labyrint","Maze");
            default: throw new AssertionError(mode);
        }
    }

    private void updateLookPreview() {
        if (activeDialog != null) {
            ControlPreviewView preview = activeDialog.findViewById(R.id.control_preview);
            if (preview != null) preview.setLook(skin,pattern,gridVisible);
        }
        refresh();
    }

    private String skinTitle() {
        String[] names = czech ? new String[]{"Pixel", "Kuličky", "Kroužky"} : new String[]{"Pixel", "Beads", "Rings"};
        return tr("Had · ", "Snake · ") + names[skin];
    }

    private String patternTitle() {
        String[] names = czech ? new String[]{"Klasika", "Tečky", "Šachovnice"} : new String[]{"Classic", "Dots", "Checkerboard"};
        return tr("Plocha · ", "Board · ") + names[pattern];
    }

    private void showModes() {
        LinearLayout content = dialogColumn();
        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);
        Mode[] modes = Mode.values();
        int[] ids = {R.id.map_wrap, R.id.map_classic, R.id.map_sprint,
                R.id.map_islands, R.id.map_gates, R.id.map_maze};
        Mode[] choice = {nextMode};
        ModeCard[] cards = new ModeCard[modes.length];
        SeekBar speed = new SeekBar(this);
        speed.setId(R.id.map_speed);
        speed.setMax(8); speed.setProgress(nextLevel - 1); tintSlider(speed);
        TextView summary = label("",13,theme.accent,true);
        summary.setPadding(0,dp(9),0,dp(3));
        summary.setGravity(Gravity.CENTER);
        TextView rules = label("",12,theme.muted,false);
        rules.setPadding(dp(4),dp(6),dp(4),dp(8));
        rules.setMinLines(3);
        rules.setGravity(Gravity.CENTER);
        Runnable update = () -> {
            int level = speed.getProgress() + 1;
            for (int i=0;i<cards.length;i++) {
                cards[i].setSelected(choice[0] == modes[i]);
                cards[i].invalidate();
            }
            String text;
            switch(choice[0]) {
                case WRAP: text = tr("Projeď okrajem a vyjeď na druhé straně.", "Cross an edge to appear on the opposite side."); break;
                case CLASSIC: text = tr("Vyhni se okrajům a vlastnímu ocasu.", "Avoid the edges and your own tail."); break;
                case SPRINT: text = tr("Za 60 sekund získej co nejvíc bodů. Okraje jsou průchozí.", "Score as much as possible in 60 seconds. Open edges."); break;
                default: text = tr("Pozor na zdi a pevné okraje.", "Avoid obstacles and solid edges.");
            }
            if (choice[0].arcade()) text += tr(" Po 3 soustech máš 8 s na diamant za 3× body.",
                    " Every 3 bites, catch a 3× diamond within 8 s.");
            rules.setText(text);
            summary.setText(String.format(Locale.ROOT, tr("Rychlost %d/9    ·    Rekord %d", "Speed %d/9    ·    Best %d"),
                    level, prefs.getInt(bestKey(choice[0],level),0)));
        };
        LinearLayout row = null;
        for (int i = 0; i < modes.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                content.addView(row,new LinearLayout.LayoutParams(-1,-2));
            }
            Mode mode = modes[i];
            ModeCard card = new ModeCard(this, mode, theme, modeTitle(mode));
            cards[i] = card;
            card.setId(ids[i]);
            card.setOnClickListener(v -> { choice[0] = mode; update.run(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,dp(94),1);
            lp.setMargins(dp(3),dp(3),dp(3),dp(3));
            row.addView(card,lp);
        }
        content.addView(summary);
        speed.setContentDescription(tr("Počáteční rychlost","Starting speed"));
        content.addView(speed,new LinearLayout.LayoutParams(-1, dp(48)));
        content.addView(rules);
        speed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar,int progress, boolean user) { update.run(); }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        update.run();
        showDialog(new AlertDialog.Builder(this).setTitle(tr("Nová hra a mapy","New game & maps"))
                .setView(scroll).setNegativeButton(tr("Zpět","Back"),null)
                .setPositiveButton(tr("Hrát","Play"),(d,which) -> {
                    activeDialog = null;
                    confirmNewGame(choice[0], speed.getProgress()+1);
                }).create());
    }

    private String badgeName(int index) {
        String[] titles = czech ? new String[]{"První sousto", "Lovec diamantů", "Dlouhán", "Desáté kolo",
                "Pětistovka", "Do poslední sekundy", "Průzkumník", "Velký hlad"}
                : new String[]{"First bite", "Diamond hunter", "Long tail", "Round ten",
                "High roller", "To the last second", "Explorer", "Big appetite"};
        return titles[index];
    }

    private void showStats() {
        LinearLayout content = dialogColumn();
        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);
        long open = engine.getState() == SnakeEngine.State.PAUSED ? sessionStats.elapsedMillis(SystemClock.uptimeMillis()) : 0;
        TextView play = label(formatDuration(arcadeStats.totalTime(history,open)),32,theme.accent,true);
        play.setId(R.id.total_play_time);
        section(content,tr("CELKOVÝ ČAS HRY","TOTAL PLAY TIME"));
        content.addView(play);
        paragraph(content,tr("Bez pauz a odpočtů. U starších her se započítává jen známý čas.",
                "Excludes pauses and countdowns. Older games count only where time was recorded."));
        addStatRow(content,tr("DOHRÁNO","FINISHED"), Long.toString(history.totalGames()),
                tr("NEJDELŠÍ HAD","LONGEST SNAKE"), Integer.toString(history.longestSnake()));
        addStatRow(content,tr("SOUSTA","BITES"), Long.toString(history.totalFoods()),
                tr("DIAMANTY","DIAMONDS"), Long.toString(arcadeStats.bonuses()));
        addStatRow(content,tr("PRŮMĚRNÝ ČAS","AVG. TIME"),history.knownDurationGames() == 0 ? "—"
                : formatDuration(history.totalKnownDurationMillis()/history.knownDurationGames()),
                tr("CELÉ SPRINTY","FULL SPRINTS"),Long.toString(arcadeStats.sprints()));
        long[] counts = arcadeStats.progress(history);
        int earned = arcadeStats.earned(history);
        TextView status=section(content,tr("ÚSPĚCHY   ","ACHIEVEMENTS   ")+Integer.bitCount(earned)+" / "+counts.length);
        status.setId(R.id.badge_summary);
        paragraph(content,tr("Úspěchy se připíšou po dohrání partie.", "Achievements unlock at the end of each game."));
        String[] goals = czech ? new String[]{"Sněz první sousto.", "Získej diamant.", "Dosáhni délky 15.",
                "Dokonči 10 her.", "Získej 500 bodů v jedné hře.", "Vydrž celý minutový Sprint.",
                "Sněz sousto na každé ze tří map s překážkami.", "Sněz celkem 100 soust."}
                : new String[]{"Eat your first bite.", "Collect a diamond.", "Reach a length of 15.",
                "Finish 10 games.", "Score 500 points in one game.", "Survive a full 60-second Sprint.",
                "Eat on each of the three obstacle maps.", "Eat 100 bites in total."};
        for (int i=0;i<counts.length;i++) {
            boolean done=(earned & 1<<i)!=0;
            long target=ArcadeStats.target(i);
            String suffix = done ? "" : "    "+ counts[i] + "/" + target;
            TextView title=label((done?"★  ":"☆  ")+badgeName(i)+suffix,15,done?theme.accent:theme.paper,true);
            title.setPadding(0,dp(9),0,0);
            content.addView(title);
            paragraph(content,goals[i]);
            android.widget.ProgressBar bar=new android.widget.ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
            bar.setMax((int)target); bar.setProgress((int)Math.min(counts[i],target));
            bar.setProgressTintList(ColorStateList.valueOf(theme.accent));
            bar.setProgressBackgroundTintList(ColorStateList.valueOf(theme.buttonStroke));
            content.addView(bar,new LinearLayout.LayoutParams(-1,dp(6)));
        }
        showDialog(new AlertDialog.Builder(this).setTitle(tr("Statistiky a úspěchy","Stats & achievements"))
                .setView(scroll).setPositiveButton(tr("Zavřít","Close"), null).create());
    }

    private static final int EXPORT_BACKUP = 1301, IMPORT_BACKUP = 1302;
    private void showBackup() {
        LinearLayout content = dialogColumn();
        paragraph(content, tr("Záloha zahrnuje nastavení a rekordy pro všech šest režimů. Rozehraná partie, historie, statistiky a úspěchy zůstanou v telefonu.",
                "Back up settings and high scores for all six modes. Saved games, history, stats and achievements stay on this device."));
        settingButton(content,tr("Uložit zálohu","Export backup"), R.id.backup_save)
                .setOnClickListener(v -> pickBackup(true));
        settingButton(content,tr("Obnovit ze souboru","Import backup"), R.id.backup_read)
                .setOnClickListener(v -> pickBackup(false));
        ScrollView scroll = new ScrollView(this); scroll.addView(content);
        showDialog(new AlertDialog.Builder(this).setTitle(tr("Záloha a obnova","Backup & restore"))
                .setView(scroll).setNegativeButton(tr("Zavřít","Close"),null).create());
    }

    private void pickBackup(boolean save) {
        Intent request = new Intent(save ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType(save ? "text/plain" : "*/*");
        if (save) request.putExtra(Intent.EXTRA_TITLE,"Hadrobyte-backup.txt");
        try { startActivityForResult(request,save ? EXPORT_BACKUP : IMPORT_BACKUP); }
        catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this,tr("Správce souborů není dostupný.","File picker unavailable."),Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if ((requestCode != IMPORT_BACKUP && requestCode != EXPORT_BACKUP) || resultCode != RESULT_OK
                || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (!"content".equals(uri.getScheme())) { backupError(); return; }
        boolean save = requestCode == EXPORT_BACKUP;
        if (save) saveSettings();
        byte[] snapshot = save ? Backup.encode(prefs.getAll()) : null;
        android.content.ContentResolver resolver = getApplicationContext().getContentResolver();
        new Thread(() -> {
            try {
                if (save) {
                    try (java.io.OutputStream stream=resolver.openOutputStream(uri,"wt")) {
                        if (stream==null) throw new java.io.IOException();
                        stream.write(snapshot);
                    }
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) Toast.makeText(this,tr("Záloha uložena.","Backup saved."),Toast.LENGTH_LONG).show();
                    });
                } else {
                    Map<String,Object> values;
                    try (java.io.InputStream stream=resolver.openInputStream(uri)) { values=Backup.read(stream); }
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) confirmImport(values);
                    });
                }
            } catch (java.io.IOException | RuntimeException error) { runOnUiThread(this::backupError); }
        },"Hadrobyte-backup").start();
    }

    private void backupError() {
        if (!isFinishing() && !isDestroyed()) Toast.makeText(this,tr("Soubor nelze zpracovat. Zkontroluj zálohu a přístup k souboru.",
                "Check the backup file and file access."),Toast.LENGTH_LONG).show();
    }

    private void confirmImport(Map<String,Object> values) {
        pauseGame(false);
        int filled = 0;
        for (String key : values.keySet()) if (key.startsWith("best_") && (Integer)values.get(key)>0) filled++;
        String prompt = tr("Počet uložených rekordů: ","Nonzero scores: ") + filled + "\n\n"
                + tr("Nahradit nastavení a všechny rekordy včetně vyšších? Rozehraná partie a historie zůstanou zachované.",
                "Replace your settings and all scores, including higher ones? Your current game and history will stay intact.");
        showDialog(new AlertDialog.Builder(this).setTitle(tr("Obnovit zálohu?","Restore backup?"))
                .setMessage(prompt).setNegativeButton(tr("Zrušit","Cancel"),null)
                .setPositiveButton(tr("Obnovit","Restore"), (d,which) -> {
                    SharedPreferences.Editor editor=prefs.edit();
                    for (Map.Entry<String,Object> field : values.entrySet()) {
                        Object value = field.getValue();
                        if (value instanceof Boolean) editor.putBoolean(field.getKey(),(Boolean)value);
                        else if (value instanceof Integer) editor.putInt(field.getKey(),(Integer)value);
                        else editor.putString(field.getKey(),(String)value);
                    }
                    editor.apply();
                    if (engine.getState()==SnakeEngine.State.READY) {
                        nextMode=Mode.fromName((String)values.get("mode"));
                        nextLevel=(Integer)values.get("level");
                        resetGame();
                    }
                    Toast.makeText(this,tr("Záloha obnovena.","Backup restored."),Toast.LENGTH_SHORT).show();
                    recreate();
                }).create());
    }

    private void showRecords() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(6), dp(24), dp(16));
        TextView intro = label(tr("Rekordy se ukládají zvlášť pro každý režim a rychlost.",
                "Best scores are saved separately for each mode and speed."), 13, theme.muted, false);
        content.addView(intro);
        for (SnakeEngine.Mode mode : Mode.values()) {
            TextView heading = label(modeTitle(mode), 16, theme.accent, true);
            heading.setPadding(0, dp(18), 0, dp(8)); content.addView(heading);
            for (int level = 1; level <= 9; level++) {
                LinearLayout row = new LinearLayout(this);
                TextView speed = label(tr("Rychlost ", "Speed ") + level, 14, theme.paper, false);
                row.addView(speed, new LinearLayout.LayoutParams(0, dp(28), 1));
                int record = prefs.getInt(bestKey(mode, level), 0);
                TextView score = label(Integer.toString(record), 14, theme.paper, true);
                score.setGravity(Gravity.END);
                row.addView(score, new LinearLayout.LayoutParams(dp(84), dp(28)));
                content.addView(row);
            }
        }
        ScrollView scroll = new ScrollView(this); scroll.addView(content);
        showDialog(new AlertDialog.Builder(this).setTitle(tr("Rekordy", "High scores"))
                .setView(scroll).setPositiveButton(tr("Zavřít", "Close"), null).create());
    }

    private void recordFinishedGame(long now) {
        int earned = arcadeStats.earned(history);
        GameHistory.Entry result = new GameHistory.Entry(sessionStats.getSessionId(), System.currentTimeMillis(),
                engine.getMode(), engine.getLevel(), engine.getScore(), engine.getFoodsEaten(),
                engine.getSnake().size(), engine.timeUp() ? SnakeEngine.SPRINT_MS : sessionStats.elapsedMillis(now), sessionStats.getPriorBest(),
                engine.getState() == SnakeEngine.State.WON, responsiveTurns, sessionStats.isDurationKnown());
        if (history.add(result)) {
            arcadeStats.add(result);
            newBadges = arcadeStats.earned(history) & ~earned;
        }
    }

    private void maybeShowResult() {
        if (!foreground || activeDialog != null || isFinishing() || isDestroyed() || sessionStats == null) return;
        if (engine.getState() != SnakeEngine.State.GAME_OVER && engine.getState() != SnakeEngine.State.WON) return;
        GameHistory.Entry entry = history.find(sessionStats.getSessionId());
        if (entry == null || resultShownSession == entry.sessionId) return;
        resultShownSession = entry.sessionId;
        saveSession();
        showResult(entry);
    }

    private void fitResultText(TextView view, int maxSp) {
        view.setMaxLines(1);
        view.setIncludeFontPadding(false);
        int limit = Math.round(android.util.TypedValue.applyDimension(
                android.util.TypedValue.COMPLEX_UNIT_SP, maxSp, getResources().getDisplayMetrics()));
        view.setAutoSizeTextTypeUniformWithConfiguration(dp(8), Math.max(dp(9), limit), 1,
                android.util.TypedValue.COMPLEX_UNIT_PX);
    }

    private TextView resultLabel(String text, int size, int color, boolean bold) {
        TextView view = label(text, size, color, bold);
        view.setGravity(Gravity.CENTER);
        fitResultText(view, size);
        return view;
    }

    private View resultStat(String title, String value) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable tile = new GradientDrawable();
        tile.setColor(theme.buttonBottom);
        tile.setCornerRadius(dp(10));
        cell.setBackground(tile);
        cell.setPadding(dp(3), dp(3), dp(3), dp(3));
        cell.addView(resultLabel(title, 11, theme.muted, true), new LinearLayout.LayoutParams(-1, 0, 2));
        cell.addView(resultLabel(value, 21, theme.paper, true), new LinearLayout.LayoutParams(-1, 0, 3));
        return cell;
    }

    private Button resultShortcut(String text, int icon, int id, View.OnClickListener action) {
        Button view = button(text, false);
        view.setId(id);
        view.setLetterSpacing(0);
        view.setPadding(dp(3), dp(6), dp(3), dp(4));
        fitResultText(view, 13);
        Drawable glyph = getDrawable(icon);
        if (glyph != null) {
            glyph = glyph.mutate();
            glyph.setTint(theme.accent);
            glyph.setBounds(0, 0, dp(19), dp(19));
            view.setCompoundDrawablesRelative(null, glyph, null, null);
            view.setCompoundDrawablePadding(dp(2));
        }
        view.setOnClickListener(action);
        return view;
    }

    private Button resultAwards() {
        if (newBadges == 0) return null;
        java.util.ArrayList<String> names = new java.util.ArrayList<>();
        for (int i = 0; i < 8; i++) if ((newBadges & (1 << i)) != 0) names.add(badgeName(i));
        Button awards = button("", false);
        awards.setId(R.id.result_awards);
        awards.setTextColor(theme.accent);
        awards.setLetterSpacing(0);
        fitResultText(awards, 14);
        // Keep all newly earned badges accessible in a single fixed-height slot.
        int[] index = {0};
        Runnable update = () -> {
            String name = names.get(index[0]);
            String counter = names.size() > 1 ? "    " + (index[0] + 1) + "/" + names.size() + "  ›" : "";
            awards.setText(String.format(Locale.ROOT, "★  %s%s", name, counter));
            awards.setContentDescription(tr("Nový úspěch: ", "Achievement unlocked: ") + name
                    + (names.size() > 1 ? tr(". Klepnutím zobrazíš další.", ". Tap for the next one.") : ""));
        };
        update.run();
        if (names.size() > 1) {
            awards.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            awards.setOnClickListener(v -> { index[0] = (index[0] + 1) % names.size(); update.run(); });
        } else {
            awards.setClickable(false);
            awards.setFocusable(false);
        }
        return awards;
    }

    private void showResult(GameHistory.Entry entry) {
        String outcome = entry.isNewRecord() ? tr("NOVÝ OSOBNÍ REKORD", "NEW PERSONAL BEST")
                : entry.timedOut() ? tr("ČAS VYPRŠEL", "TIME UP")
                : entry.won ? tr("VÍTĚZSTVÍ!", "YOU WON!") : tr("VÝSLEDEK HRY", "GAME RESULT");
        TextView heading = resultLabel(outcome, 15, theme.accent, true);
        heading.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        heading.setLetterSpacing(.05f);
        heading.setPadding(dp(4), 0, 0, 0);
        heading.setAccessibilityHeading(true);
        GlyphButton close = glyphButton(R.drawable.ic_gui_close, tr("Zavřít", "Close"));
        close.setId(R.id.result_close);
        close.setBackground(new RippleDrawable(ColorStateList.valueOf(theme.buttonStroke), null, roundBackground()));
        close.setOnClickListener(v -> { if (activeDialog != null) activeDialog.dismiss(); });
        TextView score = resultLabel(Integer.toString(entry.score), 60,
                entry.isNewRecord() ? theme.accent : theme.paper, true);
        score.setId(R.id.result_score);
        score.setContentDescription(tr("Skóre: ", "Score: ") + entry.score);
        if (entry.isNewRecord()) {
            score.setAlpha(.65f);
            score.animate().alpha(1f).setDuration(240).start();
        }
        String detail = modeTitle(entry.mode);
        if (entry.mode.arcade()) detail += tr("   ·   Diamanty ", "   ·   Diamonds ") + entry.bonuses();
        if (entry.isNewRecord() && (entry.timedOut() || entry.won))
            detail += entry.won ? tr("   ·   Vítězství!", "   ·   You won!") : tr("   ·   Čas vypršel", "   ·   Time up");
        String comparison;
        if (entry.isNewRecord()) comparison = tr("Předchozí rekord: ", "Previous best: ") + entry.priorBest
                + "   ·   +" + (entry.score - entry.priorBest);
        else if (entry.score == entry.priorBest && entry.score > 0) comparison = tr("Osobní rekord vyrovnán.", "Personal best matched.");
        else comparison = tr("Rekord: ", "Best: ") + entry.priorBest
                + (entry.priorBest > entry.score ? tr("  ·  Chybí ", "  ·  To match: ") + (entry.priorBest - entry.score) : "");
        View[] stats = {
                resultStat(tr("SOUSTA", "BITES"), Integer.toString(entry.foods)),
                resultStat(tr("DÉLKA", "LENGTH"), Integer.toString(entry.length)),
                resultStat(tr("ČAS HRY", "TIME"), entry.durationKnown ? formatDuration(entry.activeDurationMillis) : "—"),
                resultStat(tr("RYCHLOST", "SPEED"), entry.level + " / 9")
        };
        if (!entry.durationKnown) stats[2].setContentDescription(tr("Čas starší hry není k dispozici.", "Play time unavailable for this older game."));
        Button again = button(tr("HRÁT ZNOVU", "PLAY AGAIN"), true);
        again.setId(R.id.result_play_again);
        again.setPadding(dp(14), 0, dp(14), 0);
        addButtonGlyph(again, R.drawable.ic_gui_restart, theme.primaryText);
        again.setOnClickListener(v -> {
            if (activeDialog != null) activeDialog.dismiss();
            activeDialog = null;
            nextMode = entry.mode; nextLevel = entry.level;
            saveSettings(); resetGame(); beginCountdown();
        });
        ResultPanel panel = new ResultPanel(this, heading, close, score,
                resultLabel(detail, 15, theme.paper, true), resultLabel(comparison, 14, theme.muted, false),
                resultAwards(), stats, again,
                resultShortcut(tr("Historie", "History"), R.drawable.ic_gui_history, R.id.result_history, v -> showHistory()),
                resultShortcut(tr("Rekordy", "High scores"), R.drawable.ic_gui_trophy, R.id.result_records, v -> showRecords()),
                resultShortcut(tr("Mapy", "Maps"), R.drawable.ic_gui_home, R.id.result_modes, v -> showModes()));
        panel.setId(R.id.result_panel);
        showDialog(new AlertDialog.Builder(this).setView(panel).create());
        resizeResult();
    }

    private void resizeResult() {
        if (activeDialog == null || activeDialog.findViewById(R.id.result_panel) == null
                || activeDialog.getWindow() == null) return;
        android.view.WindowMetrics metrics = getWindowManager().getCurrentWindowMetrics();
        Insets safe = metrics.getWindowInsets().getInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        int w = metrics.getBounds().width() - safe.left - safe.right;
        int h = metrics.getBounds().height() - safe.top - safe.bottom;
        int width = Math.min(w - dp(20), dp(w >= dp(420) && h < dp(500) ? 616 : 394));
        int height = Math.min(h - dp(12), dp(width >= dp(400) ? 310 : 464));
        android.view.Window window = activeDialog.getWindow();
        window.setLayout(Math.max(1, width), Math.max(1, height));
        // The result is a separate window. Keep transient bars from covering
        // the game controls behind it when the activity gives up focus.
        WindowInsetsController controller = window.getInsetsController();
        if (fullScreen && controller != null) {
            controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            controller.hide(WindowInsets.Type.systemBars());
        }
    }

    private void addStatRow(LinearLayout content, String firstTitle, String firstValue, String secondTitle, String secondValue) {
        LinearLayout row = new LinearLayout(this);
        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(0, -1, 1);
        LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(0, -1, 1);
        right.leftMargin = dp(8);
        row.addView(statCard(firstTitle, firstValue), left);
        row.addView(statCard(secondTitle, secondValue), right);
        LinearLayout.LayoutParams parameters = new LinearLayout.LayoutParams(-1, -2);
        parameters.topMargin = dp(8); content.addView(row, parameters);
    }

    private LinearLayout statCard(String title, String value) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setMinimumHeight(dp(76));
        GradientDrawable background = new GradientDrawable();
        background.setColor(theme.buttonBottom); background.setCornerRadius(dp(12));
        card.setBackground(background);
        TextView heading = label(title, 10, theme.muted, true);
        heading.setPadding(0, 0, 0, dp(5)); card.addView(heading);
        card.addView(label(value, 23, theme.paper, true));
        return card;
    }

    private void showHistory() {
        LinearLayout content = dialogColumn();
        TextView total = label(tr("Dokončených her: ", "Games completed: ") + history.totalGames(), 18, theme.paper, true);
        total.setId(R.id.history_total); total.setPadding(0, dp(8), 0, 0); content.addView(total);
        paragraph(content, tr("Snědených soust: ", "Food eaten: ") + history.totalFoods()
                + "   ·   " + tr("Nejdelší had: ", "Longest snake: ") + history.longestSnake());
        paragraph(content, tr("Posledních 20 výsledků. Rekordy najdeš samostatně v nabídce.",
                "Your latest 20 results. All-time high scores are available in the menu."));
        final int[] filters = {0, 0};
        Button modeFilter = settingButton(content, tr("Režim: Všechny", "Mode: All"), R.id.history_mode_filter);
        Button speedFilter = settingButton(content, tr("Rychlost: Všechny", "Speed: All"), R.id.history_speed_filter);
        paragraph(content, tr("Vývoj skóre · od nejstarší hry k nejnovější", "Score trend · oldest to newest"));
        HistoryChartView chart = new HistoryChartView(this, theme);
        chart.setId(R.id.history_chart);
        content.addView(chart, new LinearLayout.LayoutParams(-1, dp(108)));
        LinearLayout entries = new LinearLayout(this);
        entries.setId(R.id.history_entries); entries.setOrientation(LinearLayout.VERTICAL);
        content.addView(entries);
        Runnable render = () -> {
            SnakeEngine.Mode mode = filters[0] == 0 ? null : Mode.values()[filters[0]-1];
            modeFilter.setText(String.format(Locale.ROOT, tr("Režim: %s", "Mode: %s"), mode == null ? tr("Všechny", "All") : modeTitle(mode)));
            speedFilter.setText(String.format(Locale.ROOT, tr("Rychlost: %s", "Speed: %s"), filters[1] == 0 ? tr("Všechny", "All") : Integer.toString(filters[1])));
            List<GameHistory.Entry> filtered = history.filter(mode, filters[1]);
            chart.setEntries(filtered);
            renderHistory(entries, filtered);
        };
        modeFilter.setOnClickListener(v -> { filters[0] = (filters[0] + 1) % (Mode.values().length + 1); render.run(); });
        speedFilter.setOnClickListener(v -> { filters[1] = (filters[1] + 1) % 10; render.run(); });
        render.run();
        ScrollView scroll = new ScrollView(this); scroll.addView(content);
        showDialog(new AlertDialog.Builder(this).setTitle(tr("Historie her", "Game history"))
                .setView(scroll).setPositiveButton(tr("Zavřít", "Close"), null).create());
    }

    private void renderHistory(LinearLayout destination, List<GameHistory.Entry> entries) {
        destination.removeAllViews();
        if (entries.isEmpty()) {
            paragraph(destination, history.size() == 0
                    ? tr("Zatím žádné dokončené hry. První výsledek se objeví po dohrání partie.",
                         "No completed games yet. Finish a game to see your first result.")
                    : tr("Pro toto nastavení zatím nemáš žádný výsledek.", "No results match these filters yet."));
            return;
        }
        DateFormat dates = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT,
                czech ? Locale.forLanguageTag("cs-CZ") : Locale.ENGLISH);
        for (GameHistory.Entry entry : entries) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL); card.setPadding(dp(14), dp(12), dp(14), dp(12));
            GradientDrawable background = new GradientDrawable();
            background.setColor(theme.buttonBottom); background.setCornerRadius(dp(12)); card.setBackground(background);
            TextView headline = label(Integer.toString(entry.score) + tr(" bodů", " points")
                    + (entry.isNewRecord() ? tr("  ·  REKORD", "  ·  BEST") : ""), 19,
                    entry.isNewRecord() ? theme.accent : theme.paper, true);
            card.addView(headline);
            TextView rules = label(modeTitle(entry.mode) + "  ·  " + tr("Rychlost ", "Speed ") + entry.level, 12, theme.paper, false);
            rules.setPadding(0, dp(5), 0, dp(5)); card.addView(rules);
            TextView details = label(tr("Sousta ", "Food ") + entry.foods + "   ·   " + tr("Délka ", "Length ") + entry.length
                    + "   ·   " + (entry.durationKnown ? formatDuration(entry.activeDurationMillis) : "—"), 12, theme.muted, false);
            card.addView(details);
            TextView date = label(dates.format(new Date(entry.finishedAtMillis))
                    + (entry.won ? tr("  ·  VÍTĚZSTVÍ", "  ·  WIN") : ""), 11, theme.muted, false);
            date.setPadding(0, dp(6), 0, 0); card.addView(date);
            LinearLayout.LayoutParams parameters = new LinearLayout.LayoutParams(-1, -2);
            parameters.topMargin = dp(10); destination.addView(card, parameters);
        }
    }

    private static String formatDuration(long durationMillis) {
        long seconds = Math.max(0, durationMillis / 1000);
        if (seconds >= 3600) return String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, (seconds / 60) % 60, seconds % 60);
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    private void showHelp() {
        String body = tr(
                "Sbírej potravu a prodlužuj hada. Za každé sousto dostaneš 10 × počáteční rychlost bodů. Po každých pěti soustech se hra mírně zrychlí.\n\n"
                + "Ovládání: směrová tlačítka reagují už na stisk. Po displeji můžeš táhnout a měnit směr bez zvednutí prstu. Na klávesnici fungují šipky, WASD i 2/4/6/8. Mezerník nebo 5 přepíná pauzu. Otočit se přímo zpět není možné.\n\n"
                + "Ikona reproduktoru zapíná a vypíná zvuk. V nastavení můžeš skrýt ovladač, zapnout celou obrazovku a upravit citlivost tahů, velikost a polohu tlačítek. Ovládání si vyzkoušej v náhledu. Rychlá odezva dovoluje dřívější zatáčení; po vypnutí se had pohybuje v klasickém pravidelném tempu.\n\n"
                + "Průchozí okraje: had vyjede na protější straně. Pevné okraje: náraz do stěny končí hru. Náraz do vlastního těla končí hru v obou režimech.\n\n"
                + "Po přepnutí do jiné aplikace se hra pozastaví. Výsledek dokončené partie najdeš v historii posledních 20 her. Čas partie nezahrnuje pauzu ani odpočet. Rozehraná hra, historie a rekordy zůstávají v telefonu. Zvuky používají hlasitost médií.\n\n"
                + "HADROBYTE · Android 11+\nSamostatná hra inspirovaná klasickými mobilními hady. Bez reklam, účtu a internetového připojení.",
                "Eat food and grow your snake. Each bite earns 10 × starting speed points. Every five bites make the game a little faster.\n\n"
                + "Controls: direction buttons react on touch-down. Swipe and change direction without lifting your finger. Keyboard: arrows, WASD or 2/4/6/8. Space or 5 pauses/resumes. You cannot turn directly backwards.\n\n"
                + "Use the speaker icon to mute or unmute. In settings, hide the direction pad, enable full screen, adjust swipe sensitivity, button size and position, then try the control preview. Responsive turns allow earlier direction changes; turn this off for classic regular timing.\n\n"
                + "Open edges: cross to the opposite side. Solid walls: hitting an edge ends the game. Hitting your own body ends the game in both modes.\n\n"
                + "Switching apps pauses the game. Completed results appear in your latest 20 games. Play time excludes pauses and countdowns. Your saved game, history and records stay on this device. Sounds follow media volume.\n\n"
                + "HADROBYTE · Android 11+\nAn independent game inspired by classic mobile Snake. No ads, account or internet required.");
        body += tr("\n\nARKÁDA\nV nabídce Nová hra a mapy vyber Ostrovy, Brány nebo Labyrint. Vyhni se překážkám i okrajům. Ve Sprintu máš 60 sekund a průchozí okraje. Po každých třech běžných soustech se na 8 sekund objeví diamant za trojnásobek bodů. Pauza a odpočet nezkracují čas. Úspěchy získáš po dohrání partie.",
                "\n\nARCADE\nChoose Islands, Gates or Maze under New game & maps. Avoid the obstacles and edges. Sprint gives you 60 seconds with open edges. Every three regular bites spawn a triple-score diamond for 8 seconds. Pauses and countdowns freeze both timers. Achievements unlock when the game ends.");
        showDialog(new AlertDialog.Builder(this).setTitle(tr("Jak hrát", "How to play"))
                .setMessage(body).setPositiveButton(tr("Rozumím", "Got it"), null).create());
    }

    private void showAbout() {
        String version = "1.3.1";
        try { version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (android.content.pm.PackageManager.NameNotFoundException ignored) { }
        String message = "HADROBYTE " + version + " · Android 11+\n\n"
                + "Martin Bělohoubek\n"
                + tr("Vyvinuto s pomocí AI při programování a tvorbě grafiky.\n\n",
                     "Developed with AI assistance for programming and artwork.\n\n")
                + tr("Kód a původní syntetické zvuky: licence MIT. Grafické podklady a původ souborů jsou popsány v repozitáři.\n\n",
                "Code and original synthesized sounds: MIT license. Artwork and file provenance are documented in the repository.\n\n")
                + tr("Nástroje pro sestavení: Gradle a Android Gradle Plugin (Apache 2.0). Hra používá systémové Android API; neobsahuje reklamní ani analytické SDK.\n\n",
                "Build tools: Gradle and Android Gradle Plugin (Apache 2.0). The game uses platform Android APIs; no advertising or analytics SDK is included.\n\n")
                + "MIT License\nCopyright (c) 2026 Martin Bělohoubek\n\n"
                + "Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \"Software\"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:\n\n"
                + "The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.\n\n"
                + "THE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.";
        showDialog(new AlertDialog.Builder(this).setTitle(tr("O hře a licence", "About & licenses"))
                .setMessage(message).setPositiveButton(tr("Zavřít", "Close"), null).create());
    }

    private void showDialog(AlertDialog dialog) {
        if (activeDialog != null && activeDialog.isShowing()) activeDialog.dismiss();
        activeDialog = dialog;
        dialog.setOnDismissListener(d -> { if (activeDialog == dialog) { activeDialog = null; if (layout != null) layout.post(this::applySystemBars); } });
        dialog.show();
        for (int which : new int[]{AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL}) {
            Button action = dialog.getButton(which);
            if (action != null) action.setTextColor(theme.accent);
        }
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(roundBackground());
    }

    private GradientDrawable roundBackground() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(theme.background);
        drawable.setCornerRadius(dp(22));
        drawable.setStroke(dp(1), theme.buttonStroke);
        return drawable;
    }

    private void handleBack() {
        if (activeDialog != null) { activeDialog.dismiss(); return; }
        if (engine.getState() == SnakeEngine.State.RUNNING || countdown > 0) pauseGame();
        else showMenu();
    }

    @Override public void onBackPressed() { handleBack(); }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (activeDialog != null) return super.dispatchKeyEvent(event);
        int keyCode = event.getKeyCode();
        SnakeEngine.Direction direction = null;
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP: case KeyEvent.KEYCODE_W:
            case KeyEvent.KEYCODE_2: case KeyEvent.KEYCODE_NUMPAD_2: direction = SnakeEngine.Direction.UP; break;
            case KeyEvent.KEYCODE_DPAD_DOWN: case KeyEvent.KEYCODE_S:
            case KeyEvent.KEYCODE_8: case KeyEvent.KEYCODE_NUMPAD_8: direction = SnakeEngine.Direction.DOWN; break;
            case KeyEvent.KEYCODE_DPAD_LEFT: case KeyEvent.KEYCODE_A:
            case KeyEvent.KEYCODE_4: case KeyEvent.KEYCODE_NUMPAD_4: direction = SnakeEngine.Direction.LEFT; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: case KeyEvent.KEYCODE_D:
            case KeyEvent.KEYCODE_6: case KeyEvent.KEYCODE_NUMPAD_6: direction = SnakeEngine.Direction.RIGHT; break;
            case KeyEvent.KEYCODE_SPACE: case KeyEvent.KEYCODE_5:
            case KeyEvent.KEYCODE_NUMPAD_5: case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_DPAD_CENTER:
                if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) primaryAction();
                return true;
            default: return super.dispatchKeyEvent(event);
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) direction(direction);
        return true;
    }

    @Override protected void onResume() {
        super.onResume(); foreground = true;
        if (soundEffects != null) soundEffects.setForeground(true);
        refresh();
        if (layout != null) layout.post(this::applySystemBars);
        handler.post(this::maybeShowResult);
    }

    @Override protected void onPause() {
        foreground = false;
        if (soundEffects != null) soundEffects.setForeground(false);
        pauseGame(false);
        super.onPause();
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        pauseGame(false);
        outState.putString(SESSION, engine.serialize());
        outState.putString(SESSION_STATS, sessionStats.serialize(SystemClock.uptimeMillis()));
        outState.putBoolean("newRecord", newRecord);
        super.onSaveInstanceState(outState);
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && layout != null) applySystemBars();
        if (!hasFocus && engine != null && (engine.getState() == SnakeEngine.State.RUNNING || countdown > 0)) pauseGame(false);
    }

    @Override public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        pauseGame(false);
        layout.requestApplyInsets();
        layout.requestLayout();
        layout.post(this::resizeResult);
        layout.post(this::applySystemBars);
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (activeDialog != null) { activeDialog.dismiss(); activeDialog = null; }
        stepClock.stop();
        if (soundEffects != null) soundEffects.close();
        super.onDestroy();
    }

    /** Direction keys fire on touch-down, but keep a real Button accessibility action. */
    private static final class ImmediateButton extends Button {
        ImmediateButton(Context context) { super(context); }
        @Override public boolean onTouchEvent(MotionEvent event) {
            if (!isEnabled()) return false;
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                setPressed(true); performClick(); return true;
            }
            if (event.getActionMasked() == MotionEvent.ACTION_UP || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                setPressed(false); return true;
            }
            return true;
        }
        @Override public boolean performClick() { return super.performClick(); }
    }

    private static final class DirectionPad extends ViewGroup {
        private final int gap;
        DirectionPad(Context context) {
            super(context);
            gap = Math.round(5 * getResources().getDisplayMetrics().density);
            setClipChildren(false); setClipToPadding(false);
        }
        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            int width = MeasureSpec.getSize(widthSpec), height = MeasureSpec.getSize(heightSpec);
            setMeasuredDimension(width, height);
            int size = Math.max(1, (Math.min(width, height) - 2 * gap) / 3);
            for (int i = 0; i < getChildCount(); i++) getChildAt(i).measure(
                    MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY));
        }
        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int size = getChildAt(0).getMeasuredWidth();
            int step = size + gap;
            int[][] positions = {{1,0},{0,1},{1,1},{2,1},{1,2}};
            for (int i = 0; i < getChildCount(); i++) {
                int x = positions[i][0] * step, y = positions[i][1] * step;
                getChildAt(i).layout(x, y, x + size, y + size);
            }
        }
    }
}
