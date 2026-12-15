package cz.belohoubek.hadrobyte;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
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
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Random;
import java.util.Locale;

import cz.belohoubek.hadrobyte.game.SnakeEngine;
import cz.belohoubek.hadrobyte.game.StepClock;

/** Native Android game. Game state and every timer are owned by the UI thread. */
public final class MainActivity extends Activity implements GameBoardView.Controls {
    private static final int PAPER = Color.rgb(232, 237, 224);
    private static final int MUTED = Color.rgb(147, 161, 168);
    private static final int ACCENT = Color.rgb(189, 218, 134);
    private static final String SESSION = "session_v1";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final StepClock stepClock = new StepClock();
    private SnakeEngine engine;
    private SharedPreferences prefs;
    private GameBoardView board;
    private RetroLayout layout;
    private Button actionButton, centerButton, soundButton;
    private TextView footer;
    private SoundEffects soundEffects;
    private AlertDialog activeDialog;
    private boolean czech, sound, haptics;
    private boolean responsiveTurns;
    private boolean keepingScreenOn;
    private int soundVolume;
    private int cachedBest;
    private boolean foreground;
    private boolean newRecord;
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
            if (!stepClock.isDue(now)) { scheduleTick(); return; }
            SnakeEngine.StepResult result = engine.step();
            stepClock.stepCompleted(now, engine.getStepMillis());
            if (result == SnakeEngine.StepResult.ATE || result == SnakeEngine.StepResult.WON) {
                if (result == SnakeEngine.StepResult.ATE) playSound(SoundEffects.Cue.EAT);
                haptic(board, HapticFeedbackConstants.CLOCK_TICK);
                updateBest();
                saveSession();
            }
            if (result == SnakeEngine.StepResult.CRASHED) {
                playSound(SoundEffects.Cue.GAME_OVER);
                haptic(board, HapticFeedbackConstants.LONG_PRESS);
                saveSession();
            }
            if (result == SnakeEngine.StepResult.WON) {
                playSound(SoundEffects.Cue.WIN);
            }
            refresh();
            if (engine.getState() == SnakeEngine.State.RUNNING) {
                if (responsiveTurns && engine.getPendingTurnCount() > 0) {
                    stepClock.requestEarlyStep(SystemClock.uptimeMillis());
                }
                scheduleTick();
            } else stepClock.stop();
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
        soundVolume = Math.max(0, Math.min(100, prefs.getInt("sound_volume", 70)));
        nextLevel = Math.max(1, Math.min(9, prefs.getInt("level", 3)));
        nextMode = "CLASSIC".equals(prefs.getString("mode", "WRAP"))
                ? SnakeEngine.Mode.CLASSIC : SnakeEngine.Mode.WRAP;
        engine = new SnakeEngine(24, 24, new Random());
        String saved = state == null ? prefs.getString(SESSION, "") : state.getString(SESSION, "");
        if (saved.isEmpty() || !engine.restore(saved)) engine.reset(nextMode, nextLevel);
        cachedBest = readBest();
        startBest = currentBest();
        newRecord = state != null && state.getBoolean("newRecord", false);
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
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::handleBack);
        }
    }

    private String tr(String cs, String en) { return czech ? cs : en; }
    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private void buildInterface() {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(3), 0, dp(3), 0);
        LinearLayout wordmark = new LinearLayout(this);
        wordmark.setOrientation(LinearLayout.VERTICAL);
        TextView title = label("HADROBYTE", 22, PAPER, true);
        title.setLetterSpacing(.08f);
        title.setMaxLines(1);
        title.setAutoSizeTextTypeUniformWithConfiguration(14, 22, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        wordmark.addView(title);
        TextView edition = label("P I X E L   A R C A D E", 9, MUTED, true);
        edition.setPadding(0, dp(2), 0, 0);
        wordmark.addView(edition);
        header.addView(wordmark, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        soundButton = button("", false);
        soundButton.setId(R.id.sound_button);
        soundButton.setTextSize(10);
        soundButton.setOnClickListener(v -> {
            sound = !sound;
            prefs.edit().putBoolean("sound", sound).apply();
            soundEffects.setEnabled(sound);
            if (sound) playSound(SoundEffects.Cue.EAT);
            refresh();
        });
        header.addView(soundButton, new LinearLayout.LayoutParams(dp(88), dp(48)));

        board = new GameBoardView(this, engine, this);
        board.setId(R.id.game_board);
        Button menuButton = button(tr("NABÍDKA", "MENU"), false);
        menuButton.setId(R.id.menu_button);
        menuButton.setOnClickListener(v -> showMenu());
        actionButton = button("START", true);
        actionButton.setId(R.id.action_button);
        actionButton.setOnClickListener(v -> primaryAction());

        DirectionPad pad = new DirectionPad(this);
        Button up = directionButton("▲", "2", tr("Nahoru", "Up"), SnakeEngine.Direction.UP, R.id.up_button);
        Button down = directionButton("▼", "8", tr("Dolů", "Down"), SnakeEngine.Direction.DOWN, R.id.down_button);
        Button left = directionButton("◀", "4", tr("Doleva", "Left"), SnakeEngine.Direction.LEFT, R.id.left_button);
        Button right = directionButton("▶", "6", tr("Doprava", "Right"), SnakeEngine.Direction.RIGHT, R.id.right_button);
        centerButton = button("▶", false);
        centerButton.setId(R.id.center_button);
        centerButton.setTextSize(19);
        centerButton.setOnClickListener(v -> primaryAction());
        pad.addView(up); pad.addView(left); pad.addView(centerButton); pad.addView(right); pad.addView(down);

        footer = label(tr("TLAČÍTKA  /  TAH PRSTEM", "BUTTONS  /  SWIPE TO TURN"), 9, MUTED, true);
        footer.setGravity(Gravity.CENTER);
        footer.setLetterSpacing(.12f);
        footer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        layout = new RetroLayout(this, header, board, menuButton, actionButton, pad, footer);
        layout.setOnApplyWindowInsetsListener((view, insets) -> {
            Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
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
        });
        refresh();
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
        button.setTextColor(primary ? Color.rgb(29, 47, 28) : PAPER);
        button.setTextSize(12);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setLetterSpacing(.06f);
        button.setPadding(dp(5), 0, dp(5), 0);
        button.setMinWidth(0); button.setMinimumWidth(0);
        button.setMinHeight(0); button.setMinimumHeight(0);
        button.setStateListAnimator(null);
        button.setSoundEffectsEnabled(false);
        button.setElevation(dp(2));
        button.setGravity(Gravity.CENTER);
        button.setAutoSizeTextTypeUniformWithConfiguration(9, 14, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        int[] colors = primary ? new int[]{Color.rgb(203, 226, 158), Color.rgb(169, 197, 115)}
                : new int[]{Color.rgb(47, 62, 76), Color.rgb(33, 46, 58)};
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors);
        background.setCornerRadius(dp(15));
        background.setStroke(dp(1), primary ? Color.rgb(215, 234, 178) : Color.rgb(68, 84, 95));
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE); mask.setCornerRadius(dp(15));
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
        setTextIfChanged(centerButton, playing ? "Ⅱ" : "▶");
        if (!TextUtils.equals(centerButton.getContentDescription(), action)) centerButton.setContentDescription(action);
        setTextIfChanged(soundButton, sound ? tr("ZVUK ZAP", "SOUND ON") : tr("ZVUK VYP", "SOUND OFF"));
        String soundDescription = sound ? tr("Vypnout zvuk", "Turn sound off") : tr("Zapnout zvuk", "Turn sound on");
        if (!TextUtils.equals(soundButton.getContentDescription(), soundDescription)) soundButton.setContentDescription(soundDescription);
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
            handler.postAtTime(tick, stepClock.nextStepAt());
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
        boolean accepted = engine.queueDirection(direction);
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
        engine.reset(nextMode, nextLevel);
        cachedBest = readBest();
        startBest = currentBest();
        newRecord = false;
        saveSession();
        refresh();
    }

    private String bestKey(SnakeEngine.Mode mode, int level) { return "best_" + mode.name() + "_" + level; }
    private int readBest() { return prefs.getInt(bestKey(engine.getMode(), engine.getLevel()), 0); }
    private int currentBest() { return cachedBest; }

    private void updateBest() {
        if (engine.getScore() > currentBest()) {
            cachedBest = engine.getScore();
            prefs.edit().putInt(bestKey(engine.getMode(), engine.getLevel()), engine.getScore()).apply();
        }
        if (engine.getScore() > startBest && engine.getScore() > 0) newRecord = true;
    }

    private void saveSession() {
        if (engine != null && prefs != null) prefs.edit().putString(SESSION, engine.serialize()).apply();
    }

    private void playSound(SoundEffects.Cue cue) {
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
        String[] items = {first, tr("Nová hra", "New game"), tr("Nastavení", "Settings"),
                tr("Rekordy", "High scores"), tr("Jak hrát", "How to play"),
                tr("O hře a licence", "About & licenses"), tr("Ukončit", "Exit")};
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("HADROBYTE")
                .setItems(items, (d, index) -> {
                    activeDialog = null;
                    if (index == 0) primaryAction();
                    if (index == 1) confirmNewGame();
                    if (index == 2) showSettings();
                    if (index == 3) showRecords();
                    if (index == 4) showHelp();
                    if (index == 5) showAbout();
                    if (index == 6) finish();
                }).setNegativeButton(tr("Zavřít", "Close"), null).create();
        showDialog(dialog);
    }

    private void confirmNewGame() {
        if (engine.getState() != SnakeEngine.State.PAUSED) {
            resetGame(); beginCountdown(); return;
        }
        showDialog(new AlertDialog.Builder(this).setTitle(tr("Začít novou hru?", "Start a new game?"))
                .setMessage(tr("Rozehraná hra se nahradí. Uložené rekordy zůstanou.",
                        "This replaces your current game. Your saved high scores stay."))
                .setNegativeButton(tr("Zpět", "Back"), null)
                .setPositiveButton(tr("Nová hra", "New game"), (d, which) -> {
                    activeDialog = null; resetGame(); beginCountdown();
                }).create());
    }

    private void showSettings() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(8), dp(24), dp(12));
        TextView modeLabel = label(tr("REŽIM NOVÉ HRY", "NEW GAME MODE"), 11, MUTED, true);
        content.addView(modeLabel);
        Button modeButton = button(modeTitle(nextMode), false);
        LinearLayout.LayoutParams row = new LinearLayout.LayoutParams(-1, dp(52));
        row.topMargin = dp(8); row.bottomMargin = dp(14);
        content.addView(modeButton, row);
        modeButton.setOnClickListener(v -> {
            nextMode = nextMode == SnakeEngine.Mode.WRAP ? SnakeEngine.Mode.CLASSIC : SnakeEngine.Mode.WRAP;
            modeButton.setText(modeTitle(nextMode));
            saveSettings();
            applySettingsToReadyGame();
        });
        TextView speedLabel = label(tr("POČÁTEČNÍ RYCHLOST: ", "STARTING SPEED: ") + nextLevel + " / 9", 12, PAPER, true);
        content.addView(speedLabel);
        SeekBar speed = new SeekBar(this);
        speed.setId(R.id.speed_slider);
        speed.setMax(8); speed.setProgress(nextLevel - 1);
        speed.setContentDescription(tr("Počáteční rychlost", "Starting speed"));
        content.addView(speed, new LinearLayout.LayoutParams(-1, dp(48)));
        speed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (!fromUser) return;
                nextLevel = progress + 1;
                speedLabel.setText(String.format(Locale.ROOT,
                        tr("POČÁTEČNÍ RYCHLOST: %d / 9", "STARTING SPEED: %d / 9"), nextLevel));
                saveSettings(); applySettingsToReadyGame();
            }
            public void onStartTrackingTouch(SeekBar bar) { }
            public void onStopTrackingTouch(SeekBar bar) { }
        });
        TextView speedHelp = label(tr("1 = pohoda · 9 = rychlé prsty", "1 = easy pace · 9 = quick fingers"), 11, MUTED, false);
        speedHelp.setPadding(0, 0, 0, dp(12)); content.addView(speedHelp);

        Switch responseSwitch = new Switch(this);
        responseSwitch.setId(R.id.responsive_switch);
        responseSwitch.setText(tr("Rychlá odezva zatáčení", "Responsive turns"));
        responseSwitch.setTextColor(PAPER); responseSwitch.setChecked(responsiveTurns);
        content.addView(responseSwitch, new LinearLayout.LayoutParams(-1, dp(50)));
        responseSwitch.setOnCheckedChangeListener((button, checked) -> {
            responsiveTurns = checked; saveSettings();
        });
        TextView responseHelp = label(tr(
                "Zapnuto: platná zatáčka může uspíšit další krok. Mezi kroky zůstává nejméně 50 ms. Vypnuto: pravidelné klasické tempo.",
                "On: a legal turn may advance the next move. Moves stay at least 50 ms apart. Off: regular classic timing."),
                12, MUTED, false);
        responseHelp.setPadding(0, 0, 0, dp(12)); content.addView(responseHelp);

        Switch soundSwitch = new Switch(this);
        soundSwitch.setId(R.id.sound_switch);
        soundSwitch.setText(tr("Retro zvuky", "Retro sounds"));
        soundSwitch.setTextColor(PAPER); soundSwitch.setChecked(sound);
        content.addView(soundSwitch, new LinearLayout.LayoutParams(-1, dp(50)));
        soundSwitch.setOnCheckedChangeListener((button, checked) -> {
            sound = checked; saveSettings();
            soundEffects.setEnabled(sound);
            if (sound) playSound(SoundEffects.Cue.EAT);
            refresh();
        });
        TextView volumeLabel = label(String.format(Locale.ROOT,
                tr("HLASITOST ZVUKŮ: %d %%", "EFFECT VOLUME: %d %%"), soundVolume), 11, MUTED, true);
        content.addView(volumeLabel);
        SeekBar volume = new SeekBar(this);
        volume.setId(R.id.sound_volume_slider);
        volume.setMax(100); volume.setProgress(soundVolume);
        volume.setContentDescription(tr("Hlasitost zvuků hry", "Game sound volume"));
        content.addView(volume, new LinearLayout.LayoutParams(-1, dp(48)));
        volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (!fromUser) return;
                soundVolume = progress;
                volumeLabel.setText(String.format(Locale.ROOT,
                        tr("HLASITOST ZVUKŮ: %d %%", "EFFECT VOLUME: %d %%"), soundVolume));
                soundEffects.setVolume(soundVolume / 100f); saveSettings();
            }
            public void onStartTrackingTouch(SeekBar bar) { }
            public void onStopTrackingTouch(SeekBar bar) { playSound(SoundEffects.Cue.EAT); }
        });
        Switch hapticSwitch = new Switch(this);
        hapticSwitch.setId(R.id.haptic_switch);
        hapticSwitch.setText(tr("Hmatová odezva", "Haptic feedback"));
        hapticSwitch.setTextColor(PAPER); hapticSwitch.setChecked(haptics);
        content.addView(hapticSwitch, new LinearLayout.LayoutParams(-1, dp(50)));
        hapticSwitch.setOnCheckedChangeListener((button, checked) -> { haptics = checked; saveSettings(); });

        Button language = button(czech ? "Jazyk: Čeština  /  EN" : "Language: English  /  CZ", false);
        language.setId(R.id.language_button);
        content.addView(language, new LinearLayout.LayoutParams(-1, dp(50)));
        language.setOnClickListener(v -> {
            czech = !czech; saveSettings();
            if (activeDialog != null) activeDialog.dismiss();
            activeDialog = null;
            buildInterface(); showSettings();
        });
        TextView note = label(tr("Režim a rychlost se mění pro novou hru. Rozehraná hra si ponechá své nastavení.",
                "Mode and speed apply to a new game. An active game keeps its own settings."), 12, MUTED, false);
        note.setPadding(0, dp(14), 0, 0); content.addView(note);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false); scroll.addView(content);
        showDialog(new AlertDialog.Builder(this).setTitle(tr("Nastavení", "Settings"))
                .setView(scroll).setPositiveButton(tr("Hotovo", "Done"), null).create());
    }

    private void saveSettings() {
        prefs.edit().putString("language", czech ? "cs" : "en").putBoolean("sound", sound)
                .putBoolean("haptics", haptics).putBoolean("responsive_turns", responsiveTurns)
                .putInt("sound_volume", soundVolume).putInt("level", nextLevel).putString("mode", nextMode.name()).apply();
    }

    private void applySettingsToReadyGame() {
        if (engine.getState() == SnakeEngine.State.READY) resetGame();
    }

    private String modeTitle(SnakeEngine.Mode mode) {
        return mode == SnakeEngine.Mode.WRAP ? tr("Průchozí okraje", "Open edges") : tr("Pevné okraje", "Solid walls");
    }

    private void showRecords() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(6), dp(24), dp(16));
        TextView intro = label(tr("Rekordy se ukládají zvlášť pro každý režim a rychlost.",
                "Best scores are saved separately for each mode and speed."), 13, MUTED, false);
        content.addView(intro);
        for (SnakeEngine.Mode mode : new SnakeEngine.Mode[]{SnakeEngine.Mode.WRAP, SnakeEngine.Mode.CLASSIC}) {
            TextView heading = label(modeTitle(mode), 16, ACCENT, true);
            heading.setPadding(0, dp(18), 0, dp(8)); content.addView(heading);
            for (int level = 1; level <= 9; level++) {
                LinearLayout row = new LinearLayout(this);
                TextView speed = label(tr("Rychlost ", "Speed ") + level, 14, PAPER, false);
                row.addView(speed, new LinearLayout.LayoutParams(0, dp(28), 1));
                int record = prefs.getInt(bestKey(mode, level), 0);
                TextView score = label(Integer.toString(record), 14, PAPER, true);
                score.setGravity(Gravity.END);
                row.addView(score, new LinearLayout.LayoutParams(dp(84), dp(28)));
                content.addView(row);
            }
        }
        ScrollView scroll = new ScrollView(this); scroll.addView(content);
        showDialog(new AlertDialog.Builder(this).setTitle(tr("Rekordy", "High scores"))
                .setView(scroll).setPositiveButton(tr("Zavřít", "Close"), null).create());
    }

    private void showHelp() {
        String body = tr(
                "Sbírej potravu a prodlužuj hada. Za každé sousto dostaneš 10 × počáteční rychlost bodů. Po každých pěti soustech se hra mírně zrychlí.\n\n"
                + "Ovládání: směrová tlačítka reagují už na stisk. Po displeji můžeš táhnout a měnit směr bez zvednutí prstu. Na klávesnici fungují šipky, WASD i 2/4/6/8. Mezerník nebo 5 přepíná pauzu. Otočit se přímo zpět není možné.\n\n"
                + "Rychlá odezva zatáčení uspíší přijaté změny směru, s odstupem alespoň 50 ms mezi kroky. V nastavení ji můžeš vypnout pro klasické pravidelné tempo. Hra si pamatuje nejvýše dvě následující zatáčky.\n\n"
                + "Průchozí okraje: had vyjede na protější straně. Pevné okraje: náraz do stěny končí hru. Náraz do vlastního těla končí hru v obou režimech.\n\n"
                + "Po přepnutí do jiné aplikace se hra pozastaví. Rozehranou hru i rekordy ukládáme do tohoto zařízení. Zvuky používají hlasitost médií.\n\n"
                + "HADROBYTE · Android 11+\nSamostatná hra inspirovaná klasickými mobilními hady. Bez reklam, účtu a internetového připojení.",
                "Eat food and grow your snake. Each bite earns 10 × starting speed points. Every five bites make the game a little faster.\n\n"
                + "Controls: direction buttons react on touch-down. Swipe and change direction without lifting your finger. Keyboard: arrows, WASD or 2/4/6/8. Space or 5 pauses/resumes. You cannot turn directly backwards.\n\n"
                + "Responsive turns advance accepted direction changes, keeping at least 50 ms between moves. Turn this off in settings for classic regular timing. The game buffers at most two next turns.\n\n"
                + "Open edges: cross to the opposite side. Solid walls: hitting an edge ends the game. Hitting your own body ends the game in both modes.\n\n"
                + "Switching apps pauses the game. Your game and best scores stay on this device. Sounds follow media volume.\n\n"
                + "HADROBYTE · Android 11+\nAn independent game inspired by classic mobile Snake. No ads, account or internet required.");
        showDialog(new AlertDialog.Builder(this).setTitle(tr("Jak hrát", "How to play"))
                .setMessage(body).setPositiveButton(tr("Rozumím", "Got it"), null).create());
    }

    private void showAbout() {
        String version = "1.1.0";
        try { version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (android.content.pm.PackageManager.NameNotFoundException ignored) { }
        String message = "HADROBYTE " + version + " · Android 11+\n\n"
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
        dialog.setOnDismissListener(d -> { if (activeDialog == dialog) activeDialog = null; });
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(roundBackground());
    }

    private GradientDrawable roundBackground() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(Color.rgb(28, 40, 51));
        drawable.setCornerRadius(dp(22));
        drawable.setStroke(dp(1), Color.rgb(64, 81, 92));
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
        outState.putBoolean("newRecord", newRecord);
        super.onSaveInstanceState(outState);
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus && engine != null && (engine.getState() == SnakeEngine.State.RUNNING || countdown > 0)) pauseGame(false);
    }

    @Override public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        pauseGame(false);
        layout.requestApplyInsets();
        layout.requestLayout();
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
