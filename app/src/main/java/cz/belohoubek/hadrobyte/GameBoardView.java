package cz.belohoubek.hadrobyte;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Trace;
import android.view.MotionEvent;
import android.view.View;

import java.util.List;
import java.util.Locale;

import cz.belohoubek.hadrobyte.game.SnakeEngine;
import cz.belohoubek.hadrobyte.game.SwipeTracker;

/** The LCD is a native Canvas; no WebView, assets, network, or frame-loop thread. */
@SuppressLint("ViewConstructor") // Created programmatically with an engine and controller, never inflated.
public final class GameBoardView extends View {
    public interface Controls {
        boolean direction(SnakeEngine.Direction direction);
        void primaryAction();
    }

    private static final Typeface MONO = Typeface.create("monospace", Typeface.NORMAL);
    private static final Typeface MONO_BOLD = Typeface.create("monospace", Typeface.BOLD);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final SnakeEngine engine;
    private final Controls controls;
    private final float density;
    private SwipeTracker swipe;
    private int swipeSensitivity = 1;
    private GameTheme theme = GameTheme.CLASSIC;
    private boolean czech = true;
    private int best;
    private int countdown;
    private int pointerId = -1;
    private boolean gestureTurned;
    private boolean newRecord;
    private boolean gridVisible = true;
    private LinearGradient screenGradient;
    private int accessibilityScore = -1;
    private boolean accessibilityCzech;
    private int drawnScore = -1, drawnBest = -1;
    private String scoreText = "0000", bestText = "0000";

    public GameBoardView(Context context, SnakeEngine engine, Controls controls) {
        super(context);
        this.engine = engine;
        this.controls = controls;
        density = getResources().getDisplayMetrics().density;
        swipe = new SwipeTracker(12 * density);
        setFocusable(true);
        setClickable(true);
        setSoundEffectsEnabled(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        updateAccessibility();
    }

    public void setTheme(GameTheme theme) {
        GameTheme next = theme == null ? GameTheme.CLASSIC : theme;
        if (this.theme == next) return;
        this.theme = next;
        updateGradient();
        invalidate();
    }

    /** Low/normal/high sensitivity: a smaller stroke is enough at a higher setting. */
    public void setSwipeSensitivity(int sensitivity) {
        int next = Math.max(0, Math.min(2, sensitivity));
        if (swipeSensitivity == next) return;
        swipeSensitivity = next;
        swipe = new SwipeTracker(thresholdDp(next) * density);
        pointerId = -1;
        gestureTurned = true;
        disallowParentIntercept(false);
    }

    public void setGridVisible(boolean visible) {
        if (gridVisible != visible) { gridVisible = visible; invalidate(); }
    }

    public boolean isGridVisible() { return gridVisible; }

    public int getSwipeSensitivity() { return swipeSensitivity; }

    static float thresholdDp(int sensitivity) {
        return sensitivity == 0 ? 20 : sensitivity == 2 ? 7 : 12;
    }

    public void update(boolean czech, int best, int countdown, boolean newRecord) {
        this.czech = czech;
        this.best = best;
        this.countdown = countdown;
        this.newRecord = newRecord;
        if (drawnScore != engine.getScore()) {
            drawnScore = engine.getScore();
            scoreText = String.format(Locale.ROOT, "%04d", drawnScore);
        }
        if (drawnBest != best) {
            drawnBest = best;
            bestText = String.format(Locale.ROOT, "%04d", best);
        }
        updateAccessibility();
        invalidate();
    }

    private String tr(String cs, String en) { return czech ? cs : en; }

    private void updateAccessibility() {
        if (accessibilityScore == engine.getScore() && accessibilityCzech == czech) return;
        accessibilityScore = engine.getScore(); accessibilityCzech = czech;
        setContentDescription(tr("Hrací plocha. Skóre ", "Game board. Score ")
                + engine.getScore() + tr(". Směr ovládej tlačítky nebo tahem.",
                ". Use the direction buttons or swipe to steer."));
    }

    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        updateGradient();
    }

    private void updateGradient() {
        screenGradient = new LinearGradient(0, 0, 0, Math.max(1, getHeight()),
                theme.lcdTop, theme.lcdBottom, Shader.TileMode.CLAMP);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        Trace.beginSection("Hadrobyte.draw");
        try { drawBoard(canvas); }
        finally { Trace.endSection(); }
    }

    private void drawBoard(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float unit = Math.min(w / 330f, h / 386f);
        float rim = 10 * unit;

        paint.setShader(null);
        paint.setColor(theme.lcdRim);
        rect.set(0, 0, w, h);
        canvas.drawRoundRect(rect, 24 * unit, 24 * unit, paint);
        paint.setColor(theme.lcdBackground);
        paint.setShader(screenGradient);
        rect.set(rim, rim, w - rim, h - rim);
        canvas.drawRoundRect(rect, 15 * unit, 15 * unit, paint);
        paint.setShader(null);

        float left = rim + 12 * unit;
        float right = w - left;
        float top = rim + 45 * unit;
        float boardSize = Math.min(right - left, h - top - rim - 32 * unit);
        float x0 = (w - boardSize) / 2f;
        float cell = boardSize / engine.getColumns();
        float y0 = top;
        float bottom = y0 + cell * engine.getRows();

        text(canvas, tr("SKÓRE", "SCORE"), left, rim + 14 * unit,
                9 * unit, theme.lcdMuted, Paint.Align.LEFT, true);
        text(canvas, scoreText, left,
                rim + 33 * unit, 21 * unit, theme.lcdInk, Paint.Align.LEFT, true);
        text(canvas, tr("REKORD", "BEST"), right, rim + 14 * unit,
                9 * unit, theme.lcdMuted, Paint.Align.RIGHT, true);
        text(canvas, bestText, right,
                rim + 33 * unit, 21 * unit, theme.lcdInk, Paint.Align.RIGHT, true);
        text(canvas, tr("RYCHLOST", "SPEED"), w / 2f, rim + 14 * unit,
                9 * unit, theme.lcdMuted, Paint.Align.CENTER, true);
        text(canvas, Integer.toString(engine.getLevel()), w / 2f, rim + 33 * unit,
                21 * unit, theme.lcdInk, Paint.Align.CENTER, true);

        if (gridVisible) {
            paint.setColor(theme.lcdGrid);
            paint.setStrokeWidth(Math.max(1f, 0.6f * unit));
            for (int i = 0; i <= engine.getColumns(); i++) {
                canvas.drawLine(x0 + cell * i, y0, x0 + cell * i, bottom, paint);
            }
            for (int j = 0; j <= engine.getRows(); j++) {
                canvas.drawLine(x0, y0 + cell * j, x0 + boardSize, y0 + cell * j, paint);
            }
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(theme.lcdMuted);
        paint.setStrokeWidth(Math.max(1f, unit));
        rect.set(x0 - unit, y0 - unit, x0 + boardSize + unit, bottom + unit);
        canvas.drawRect(rect, paint);
        paint.setStyle(Paint.Style.FILL);

        // Integer-aligned cells preserve the small monochrome display character.
        List<SnakeEngine.Cell> snake = engine.getSnake();
        float gap = Math.min(cell * .24f, Math.max(1, cell * .10f));
        for (int i = snake.size() - 1; i >= 0; i--) {
            SnakeEngine.Cell point = snake.get(i);
            float cx = x0 + point.x * cell;
            float cy = y0 + point.y * cell;
            paint.setColor(theme.lcdInk);
            rect.set(Math.round(cx + gap), Math.round(cy + gap),
                    Math.round(cx + cell - gap), Math.round(cy + cell - gap));
            canvas.drawRect(rect, paint);
            if (i > 0) {
                paint.setColor((theme.lcdBackground & 0x00ffffff) | 0x52000000);
                float d = Math.max(1, cell * .20f);
                canvas.drawRect(cx + cell * .35f, cy + cell * .35f,
                        cx + cell * .35f + d, cy + cell * .35f + d, paint);
            } else {
                drawEyes(canvas, cx, cy, cell);
            }
        }
        SnakeEngine.Cell food = engine.getFood();
        if (food != null) {
            float fx = x0 + food.x * cell, fy = y0 + food.y * cell;
            // The food breathes only when a normal game redraw happens; no extra timer.
            float inset = engine.getState() == SnakeEngine.State.RUNNING && countdown == 0
                    ? .10f + .035f * (float) Math.sin(android.os.SystemClock.uptimeMillis() / 180.0) : .10f;
            paint.setColor(theme.lcdInk);
            canvas.drawRect(fx + cell * .25f, fy + cell * inset,
                    fx + cell * .75f, fy + cell * (1 - inset), paint);
            canvas.drawRect(fx + cell * inset, fy + cell * .25f,
                    fx + cell * (1 - inset), fy + cell * .75f, paint);
            paint.setColor(theme.lcdBackground);
            canvas.drawRect(fx + cell * .3f, fy + cell * .3f,
                    fx + cell * .48f, fy + cell * .48f, paint);
        }

        String mode = engine.getMode() == SnakeEngine.Mode.WRAP
                ? tr("PRŮCHOZÍ OKRAJE", "OPEN EDGES") : tr("PEVNÉ OKRAJE", "SOLID WALLS");
        text(canvas, mode, left, h - rim - 12 * unit,
                9 * unit, theme.lcdMuted, Paint.Align.LEFT, true);
        text(canvas, "24 × 24", right,
                h - rim - 12 * unit, 9 * unit, theme.lcdMuted, Paint.Align.RIGHT, true);

        SnakeEngine.State state = engine.getState();
        if (state != SnakeEngine.State.RUNNING || countdown > 0) {
            float overlayHeight = 126 * unit;
            float midY = y0 + boardSize / 2f;
            paint.setColor(theme.lcdOverlay);
            rect.set(x0 + 5 * unit, midY - overlayHeight / 2,
                    x0 + boardSize - 5 * unit, midY + overlayHeight / 2);
            canvas.drawRect(rect, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(theme.lcdInk);
            paint.setStrokeWidth(Math.max(1f, unit));
            canvas.drawRect(rect, paint);
            paint.setStyle(Paint.Style.FILL);

            if (countdown > 0) {
                text(canvas, Integer.toString(countdown), w / 2, midY + 13 * unit,
                        54 * unit, theme.lcdInk, Paint.Align.CENTER, true);
                text(canvas, tr("PŘIPRAV SE", "GET READY"), w / 2,
                        midY + 43 * unit, 10 * unit, theme.lcdInk, Paint.Align.CENTER, true);
            } else if (state == SnakeEngine.State.READY) {
                drawPixelTitle(canvas, w / 2, midY - 38 * unit, unit);
                text(canvas, tr("Ještě jeden pokus.", "One more try."), w / 2,
                        midY + 17 * unit, 12 * unit, theme.lcdInk, Paint.Align.CENTER, false);
                text(canvas, tr("STISKNI START", "PRESS START"), w / 2,
                        midY + 43 * unit, 10 * unit, theme.lcdInk, Paint.Align.CENTER, true);
            } else if (state == SnakeEngine.State.PAUSED) {
                text(canvas, tr("PAUZA", "PAUSED"), w / 2, midY - 12 * unit,
                        25 * unit, theme.lcdInk, Paint.Align.CENTER, true);
                text(canvas, tr("Had na tebe počká.", "Your snake can wait."), w / 2,
                        midY + 14 * unit, 11 * unit, theme.lcdInk, Paint.Align.CENTER, false);
                text(canvas, tr("STISKNI POKRAČOVAT", "PRESS RESUME"), w / 2,
                        midY + 41 * unit, 9 * unit, theme.lcdInk, Paint.Align.CENTER, true);
            } else {
                text(canvas, state == SnakeEngine.State.WON ? tr("VÝHRA!", "YOU WIN!")
                                : tr("KONEC HRY", "GAME OVER"), w / 2, midY - 16 * unit,
                        23 * unit, theme.lcdInk, Paint.Align.CENTER, true);
                text(canvas, (newRecord ? tr("NOVÝ REKORD · ", "NEW BEST · ")
                        : tr("SKÓRE · ", "SCORE · ")) + engine.getScore(), w / 2,
                        midY + 13 * unit, 12 * unit, theme.lcdInk, Paint.Align.CENTER, true);
                text(canvas, tr("DÁME SI JEŠTĚ JEDNU?", "ONE MORE ROUND?"), w / 2,
                        midY + 40 * unit, 9 * unit, theme.lcdInk, Paint.Align.CENTER, true);
            }
        }
    }

    private void drawEyes(Canvas canvas, float x, float y, float c) {
        paint.setColor(theme.lcdBackground);
        float d = Math.max(1.2f, c * .17f);
        float ax, ay, bx, by;
        switch (engine.getDirection()) {
            case UP: ax = .23f; ay = .22f; bx = .61f; by = .22f; break;
            case DOWN: ax = .23f; ay = .62f; bx = .61f; by = .62f; break;
            case LEFT: ax = .22f; ay = .23f; bx = .22f; by = .61f; break;
            default: ax = .62f; ay = .23f; bx = .62f; by = .61f;
        }
        canvas.drawRect(x + c * ax, y + c * ay, x + c * ax + d, y + c * ay + d, paint);
        canvas.drawRect(x + c * bx, y + c * by, x + c * bx + d, y + c * by + d, paint);
    }

    private void drawPixelTitle(Canvas canvas, float centerX, float y, float scale) {
        String[] glyphs = {
                "10001100011000111111100011000110001", // H
                "01110100011000111111100011000110001", // A
                "11110100011000110001100011000111110", // D
                "11110100011000111110101001001010001", // R
                "01110100011000110001100011000101110", // O
                "11110100011000111110100011000111110", // B
                "10001100010101000100001000010000100", // Y
                "11111001000010000100001000010000100", // T
                "11111100001000011110100001000011111"  // E
        };
        float dot = 3.8f * scale;
        float x = centerX - ((glyphs.length * 6 - 1) * dot) / 2;
        paint.setColor(theme.lcdInk);
        for (int letter = 0; letter < glyphs.length; letter++) {
            for (int row = 0; row < 7; row++) {
                for (int col = 0; col < 5; col++) {
                    if (glyphs[letter].charAt(row * 5 + col) == '1') {
                        float px = x + (letter * 6 + col) * dot;
                        float py = y + row * dot;
                        canvas.drawRect(px, py, px + dot * .88f, py + dot * .88f, paint);
                    }
                }
            }
        }
    }

    private void text(Canvas canvas, String text, float x, float y, float size,
                      int color, Paint.Align align, boolean bold) {
        paint.setColor(color);
        paint.setTextSize(size);
        paint.setTypeface(bold ? MONO_BOLD : MONO);
        paint.setTextAlign(align);
        canvas.drawText(text, x, y, paint);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        Trace.beginSection("Hadrobyte.input");
        try {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pointerId = event.getPointerId(0);
                swipe.begin(event.getX(), event.getY());
                gestureTurned = false;
                disallowParentIntercept(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                int index = event.findPointerIndex(pointerId);
                if (index < 0) return true;
                processSamples(event, index);
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                // Multiple fingers are never interpreted as a tap on START.
                gestureTurned = true;
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                if (event.getPointerId(event.getActionIndex()) == pointerId) {
                    processSamples(event, event.getActionIndex());
                    int replacement = event.getActionIndex() == 0 ? 1 : 0;
                    if (replacement < event.getPointerCount()) {
                        pointerId = event.getPointerId(replacement);
                        // Transfer the gesture to the remaining finger without a coordinate jump.
                        swipe.begin(event.getX(replacement), event.getY(replacement));
                    } else { pointerId = -1; swipe.end(); }
                    gestureTurned = true;
                }
                return true;
            case MotionEvent.ACTION_UP:
                int lastIndex = event.findPointerIndex(pointerId);
                if (lastIndex >= 0) processSamples(event, lastIndex);
                // Quick DOWN->UP strokes can have no MOVE event at all.
                if (!gestureTurned) performClick();
                pointerId = -1;
                swipe.end();
                disallowParentIntercept(false);
                return true;
            case MotionEvent.ACTION_CANCEL:
                pointerId = -1;
                gestureTurned = true;
                swipe.end();
                disallowParentIntercept(false);
                return true;
            default: return true;
        }
        } finally { Trace.endSection(); }
    }

    private void processSamples(MotionEvent event, int index) {
        // Android may batch several corners into one event. Preserve their order.
        for (int h = 0; h < event.getHistorySize(); h++) {
            acceptSample(event.getHistoricalX(index, h), event.getHistoricalY(index, h));
        }
        acceptSample(event.getX(index), event.getY(index));
    }

    private void acceptSample(float x, float y) {
        SnakeEngine.Direction direction = swipe.sample(x, y);
        if (direction != null) {
            gestureTurned = true;
            if (!controls.direction(direction)) swipe.retryLastDirection();
        }
    }

    private void disallowParentIntercept(boolean disallow) {
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(disallow);
    }

    @Override public boolean performClick() {
        super.performClick();
        if (engine.getState() != SnakeEngine.State.RUNNING) controls.primaryAction();
        return true;
    }
}
