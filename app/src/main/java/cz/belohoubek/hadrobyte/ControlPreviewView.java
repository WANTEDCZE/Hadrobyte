package cz.belohoubek.hadrobyte;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Trace;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import java.util.List;
import java.util.Random;

import cz.belohoubek.hadrobyte.game.SnakeEngine;
import cz.belohoubek.hadrobyte.game.SwipeTracker;

/** A separate, untimed practice board. It never reads or writes the real game's state. */
public final class ControlPreviewView extends View {
    private static final Typeface MONO = Typeface.create("monospace", Typeface.NORMAL);
    private static final Typeface BOLD = Typeface.create("monospace", Typeface.BOLD);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final SnakeEngine engine = new SnakeEngine(12, 8, new Random(1200));
    private final float density;
    private GameTheme theme = GameTheme.CLASSIC;
    private SwipeTracker swipe;
    private int sensitivity = 1;
    private int pointerId = -1;
    private boolean gestureTurned;
    private boolean czech = true;
    private boolean tried;
    private boolean rejected;
    private String title;
    private String hint;

    public ControlPreviewView(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        swipe = new SwipeTracker(GameBoardView.thresholdDp(sensitivity) * density);
        setFocusable(true);
        setClickable(true);
        setSoundEffectsEnabled(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setMinimumHeight(dp(190));
        reset();
    }

    public void setTheme(GameTheme theme) {
        this.theme = theme == null ? GameTheme.CLASSIC : theme;
        invalidate();
    }

    public void setCzech(boolean czech) {
        this.czech = czech;
        updateLabels();
        invalidate();
    }

    public void setSwipeSensitivity(int sensitivity) {
        int next = Math.max(0, Math.min(2, sensitivity));
        if (this.sensitivity == next) return;
        this.sensitivity = next;
        swipe = new SwipeTracker(GameBoardView.thresholdDp(next) * density);
        pointerId = -1;
        gestureTurned = true;
        disallowParentIntercept(false);
    }

    /** Start a fresh demo without changing any record, preference or saved session. */
    public void reset() {
        engine.reset(SnakeEngine.Mode.WRAP, 1);
        engine.start();
        tried = false;
        rejected = false;
        updateLabels();
        invalidate();
    }

    /** Each accepted input moves the demo one cell; there is no background timer. */
    public boolean turn(SnakeEngine.Direction direction) {
        if (direction == null) return false;
        boolean accepted = engine.queueDirection(direction);
        if (!accepted && direction != engine.getDirection()) {
            rejected = true;
            updateLabels();
            invalidate();
            return false;
        }
        SnakeEngine.StepResult result = engine.step();
        tried = true;
        rejected = false;
        if (result == SnakeEngine.StepResult.CRASHED || result == SnakeEngine.StepResult.WON) {
            engine.reset(SnakeEngine.Mode.WRAP, 1);
            engine.start();
        }
        updateLabels();
        invalidate();
        return true;
    }

    private int dp(float value) { return Math.round(value * density); }
    private String tr(String cs, String en) { return czech ? cs : en; }

    private void updateLabels() {
        title = tr("ZKOUŠKA OVLÁDÁNÍ", "CONTROL PRACTICE");
        if (rejected) {
            hint = tr("Přímo zpět se had neotáčí.", "The snake cannot turn straight back.");
        } else if (tried) {
            String direction;
            switch (engine.getDirection()) {
                case UP: direction = tr("nahoru", "up"); break;
                case DOWN: direction = tr("dolů", "down"); break;
                case LEFT: direction = tr("doleva", "left"); break;
                default: direction = tr("doprava", "right");
            }
            hint = tr("Směr: ", "Direction: ") + direction + tr(" · Zkus další tah", " · Try another swipe");
        } else {
            hint = tr("Táhni prstem nebo použij tlačítka.", "Swipe or use the direction buttons.");
        }
        setContentDescription(title + ". " + hint);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        Trace.beginSection("Hadrobyte.previewDraw");
        try { drawPreview(canvas); }
        finally { Trace.endSection(); }
    }

    private int skin, pattern;
    private boolean gridVisible=true;
    public void setLook(int skin, int pattern, boolean gridVisible) {
        this.skin=skin; this.pattern=pattern; this.gridVisible=gridVisible;
        invalidate();
    }

    private void drawPreview(Canvas canvas) {
        float width = getWidth(), height = getHeight();
        if (width <= 0 || height <= 0) return;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(theme.lcdRim);
        rect.set(0, 0, width, height);
        canvas.drawRoundRect(rect, dp(14), dp(14), paint);
        paint.setColor(theme.lcdBackground);
        rect.inset(dp(3), dp(3));
        canvas.drawRoundRect(rect, dp(11), dp(11), paint);
        float padding = dp(15), top = dp(30), bottomPadding = dp(31);
        fittedText(canvas, title, width / 2f, dp(20), dp(10), width - 2 * padding,
                theme.lcdMuted, true);
        float cell = Math.max(1, Math.min((width - 2 * padding) / engine.getColumns(),
                (height - top - bottomPadding) / engine.getRows()));
        float boardWidth = cell * engine.getColumns();
        float boardHeight = cell * engine.getRows();
        float left = (width - boardWidth) / 2;
        float boardTop = top + Math.max(0, (height - top - bottomPadding - boardHeight) / 2);
        paint.setColor(theme.lcdGrid);
        paint.setStrokeWidth(Math.max(1, density * .5f));
        if (pattern != 0) {
            for (int i=0;i<engine.getColumns();i++) for(int j=0;j<engine.getRows();j++) {
                float x=left+i*cell, y=boardTop+j*cell;
                if (pattern==1) canvas.drawCircle(x+cell/2,y+cell/2,cell*.095f,paint);
                else if ((i+j)%2==0) canvas.drawRect(x,y,x+cell,y+cell,paint);
            }
        }
        if (gridVisible) for (int x = 0; x <= engine.getColumns(); x++) {
            canvas.drawLine(left + cell * x, boardTop, left + cell * x, boardTop + boardHeight, paint);
        }
        if (gridVisible) for (int y = 0; y <= engine.getRows(); y++) {
            canvas.drawLine(left, boardTop + cell * y, left + boardWidth, boardTop + cell * y, paint);
        }
        List<SnakeEngine.Cell> body = engine.getSnake();
        float gap = Math.max(1, cell * .12f);
        paint.setColor(theme.lcdInk);
        for (SnakeEngine.Cell point : body) {
            rect.set(left + point.x * cell + gap, boardTop + point.y * cell + gap,
                    left + (point.x + 1) * cell - gap, boardTop + (point.y + 1) * cell - gap);
            if (skin == 1) canvas.drawRoundRect(rect,cell*.4f,cell*.4f,paint);
            else canvas.drawRect(rect,paint);
            if (skin==2 && point!=body.get(0)) {
                paint.setColor(theme.lcdBackground);
                rect.inset(cell*.19f,cell*.19f);
                canvas.drawRect(rect,paint);
                paint.setColor(theme.lcdInk);
            }
        }
        SnakeEngine.Cell head = body.get(0);
        drawEyes(canvas, left + head.x * cell, boardTop + head.y * cell, cell);
        SnakeEngine.Cell food = engine.getFood();
        if (food != null) {
            float x = left + food.x * cell, y = boardTop + food.y * cell;
            paint.setColor(theme.lcdInk);
            canvas.drawRect(x + cell * .27f, y + cell * .12f, x + cell * .73f, y + cell * .88f, paint);
            canvas.drawRect(x + cell * .12f, y + cell * .27f, x + cell * .88f, y + cell * .73f, paint);
        }
        fittedText(canvas, hint, width / 2f, height - dp(13), dp(10), width - 2 * padding,
                theme.lcdMuted, false);
    }

    private void drawEyes(Canvas canvas, float x, float y, float c) {
        paint.setColor(theme.lcdBackground);
        float aX, aY, bX, bY;
        switch (engine.getDirection()) {
            case UP: aX = .23f; aY = .22f; bX = .61f; bY = .22f; break;
            case DOWN: aX = .23f; aY = .62f; bX = .61f; bY = .62f; break;
            case LEFT: aX = .22f; aY = .23f; bX = .22f; bY = .61f; break;
            default: aX = .62f; aY = .23f; bX = .62f; bY = .61f;
        }
        float d = Math.max(1, c * .17f);
        canvas.drawRect(x + c * aX, y + c * aY, x + c * aX + d, y + c * aY + d, paint);
        canvas.drawRect(x + c * bX, y + c * bY, x + c * bX + d, y + c * bY + d, paint);
    }

    private void fittedText(Canvas canvas, String text, float x, float y, float size,
                            float maxWidth, int color, boolean bold) {
        paint.setColor(color);
        paint.setTypeface(bold ? BOLD : MONO);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(size);
        float width = paint.measureText(text);
        if (width > maxWidth && width > 0) paint.setTextSize(size * Math.max(1, maxWidth) / width);
        canvas.drawText(text, x, y, paint);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pointerId = event.getPointerId(0);
                swipe.begin(event.getX(), event.getY());
                gestureTurned = false;
                disallowParentIntercept(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                int index = event.findPointerIndex(pointerId);
                if (index >= 0) samples(event, index);
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                gestureTurned = true;
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                if (event.getPointerId(event.getActionIndex()) == pointerId) {
                    samples(event, event.getActionIndex());
                    int replacement = event.getActionIndex() == 0 ? 1 : 0;
                    if (replacement < event.getPointerCount()) {
                        pointerId = event.getPointerId(replacement);
                        swipe.begin(event.getX(replacement), event.getY(replacement));
                    } else { pointerId = -1; swipe.end(); }
                    gestureTurned = true;
                }
                return true;
            case MotionEvent.ACTION_UP:
                int lastIndex = event.findPointerIndex(pointerId);
                if (lastIndex >= 0) samples(event, lastIndex);
                if (!gestureTurned) performClick();
                endGesture();
                return true;
            case MotionEvent.ACTION_CANCEL:
                endGesture();
                return true;
            default: return true;
        }
    }

    private void samples(MotionEvent event, int index) {
        for (int h = 0; h < event.getHistorySize(); h++) {
            sample(event.getHistoricalX(index, h), event.getHistoricalY(index, h));
        }
        sample(event.getX(index), event.getY(index));
    }

    private void sample(float x, float y) {
        SnakeEngine.Direction direction = swipe.sample(x, y);
        if (direction != null) {
            gestureTurned = true;
            if (!turn(direction)) swipe.retryLastDirection();
        }
    }

    private void endGesture() {
        pointerId = -1;
        gestureTurned = true;
        swipe.end();
        disallowParentIntercept(false);
    }

    private void disallowParentIntercept(boolean disallow) {
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(disallow);
    }

    @Override public boolean performClick() {
        super.performClick();
        turn(engine.getDirection());
        return true;
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP: case KeyEvent.KEYCODE_W: case KeyEvent.KEYCODE_2:
                turn(SnakeEngine.Direction.UP); return true;
            case KeyEvent.KEYCODE_DPAD_DOWN: case KeyEvent.KEYCODE_S: case KeyEvent.KEYCODE_8:
                turn(SnakeEngine.Direction.DOWN); return true;
            case KeyEvent.KEYCODE_DPAD_LEFT: case KeyEvent.KEYCODE_A: case KeyEvent.KEYCODE_4:
                turn(SnakeEngine.Direction.LEFT); return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT: case KeyEvent.KEYCODE_D: case KeyEvent.KEYCODE_6:
                turn(SnakeEngine.Direction.RIGHT); return true;
            default: return super.onKeyDown(keyCode, event);
        }
    }
}
