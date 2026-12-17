package cz.belohoubek.hadrobyte;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.ViewGroup;
import android.widget.Button;
import cz.belohoubek.hadrobyte.game.PadTracker;
import cz.belohoubek.hadrobyte.game.SnakeEngine.Direction;

/** A single touch surface with four separate native buttons for accessibility. */
@SuppressLint("ViewConstructor")
final class DirectionPad extends ViewGroup {
    private static final Direction[] CLOCKWISE = {Direction.UP, Direction.RIGHT, Direction.DOWN, Direction.LEFT};
    private final PadTracker tracker = new PadTracker();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path sector = new Path(), chevron = new Path();
    private final float density;
    private final GameTheme theme;
    private final int[] ids = {R.id.up_button, R.id.right_button, R.id.down_button, R.id.left_button};
    private LinearGradient surface, highlight;
    private float radius;

    DirectionPad(Context context, GameTheme theme, GameBoardView.Controls controls, String[] directions) {
        super(context);
        this.theme = theme;
        density = getResources().getDisplayMetrics().density;
        setWillNotDraw(false);
        setMotionEventSplittingEnabled(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        for (int i = 0; i < CLOCKWISE.length; i++) {
            final Direction d = CLOCKWISE[i];
            Button target = new Button(context);
            target.setId(ids[i]);
            target.setContentDescription(directions[i]);
            target.setBackground(null);
            target.setMinWidth(0); target.setMinHeight(0);
            target.setSoundEffectsEnabled(false);
            target.setStateListAnimator(null);
            target.setOnFocusChangeListener((v, focused) -> invalidate());
            target.setOnClickListener(v -> controls.direction(d));
            addView(target);
        }
    }

    @Override protected void onMeasure(int ws, int hs) {
        int w = MeasureSpec.getSize(ws), h = MeasureSpec.getSize(hs);
        setMeasuredDimension(w, h);
        int spec = MeasureSpec.makeMeasureSpec(Math.min(w, h) / 3, MeasureSpec.EXACTLY);
        for (int i = 0; i < 4; i++) getChildAt(i).measure(spec, spec);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        if (changed) cancelTouch();
        int s = getChildAt(0).getMeasuredWidth();
        for (int i = 0; i < 4; i++) {
            int x = (getWidth() - s) / 2 + CLOCKWISE[i].dx * s;
            int y = (getHeight() - s) / 2 + CLOCKWISE[i].dy * s;
            getChildAt(i).layout(x, y, x + s, y + s);
        }
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        radius = Math.min(w, h) * .5f;
        float r = radius;
        // A rounded quadrant. Inset the four inner tips to leave a tactile thumb rest.
        sector.reset();
        RectF outer = new RectF(-.935f*r, -.935f*r, .935f*r, .935f*r);
        RectF inner = new RectF(-.257f*r, -.257f*r, .257f*r, .257f*r);
        sector.arcTo(outer, -131f, 82f, true);
        sector.quadTo(.66f*r, -.66f*r, .602f*r, -.619f*r);
        sector.lineTo(.181f*r, -.2f*r);
        sector.quadTo(.157f*r, -.174f*r, .14f*r, -.216f*r);
        sector.arcTo(inner, -57f, -66f);
        sector.quadTo(-.157f*r, -.174f*r, -.181f*r, -.2f*r);
        sector.lineTo(-.602f*r, -.619f*r);
        sector.quadTo(-.66f*r, -.66f*r, -.6134f*r, -.7056f*r);
        sector.close();
        chevron.reset();
        float k = Math.min(10*density, .12f*r);
        chevron.moveTo(-k, .46f*k); chevron.lineTo(0, -.5f*k); chevron.lineTo(k, .46f*k);
        surface = new LinearGradient(0, -r, 0, -.18f*r, theme.buttonTop, theme.buttonBottom, Shader.TileMode.CLAMP);
        highlight = new LinearGradient(0, -r, 0, -.18f*r, theme.primaryTop, theme.primaryBottom, Shader.TileMode.CLAMP);
    }

    @Override protected void onDraw(Canvas c) {
        float r = radius, dp = density;
        if (r <= 0) return;
        c.save();
        c.translate(getWidth() / 2f, getHeight() / 2f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(theme.lcdRim);
        c.drawCircle(0, 0, r, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(theme.buttonStroke); paint.setAlpha(145);
        paint.setStrokeWidth(dp);
        c.drawCircle(0, 0, r - dp, paint);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < 4; i++) {
            boolean active = tracker.held() == CLOCKWISE[i];
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(theme.paper);
            paint.setShader(active ? highlight : surface);
            c.drawPath(sector, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(active || getChildAt(i).hasFocus() ? theme.accent : theme.buttonStroke);
            paint.setStrokeWidth(getChildAt(i).hasFocus() ? 2*dp : dp);
            c.drawPath(sector, paint);
            c.save();
            c.translate(0, -.618f*r);
            paint.setStrokeWidth(3.2f*dp);
            paint.setColor(active ? theme.primaryText : theme.paper);
            c.drawPath(chevron, paint);
            c.restore();
            c.rotate(90);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(theme.background);
        c.drawCircle(0, 0, .211f*r, paint);
        paint.setColor(theme.buttonStroke);
        for (int a=-1; a<=1; a++) for (int b=-1; b<=1; b++)
            c.drawCircle(a*r*.066f,b*r*.066f,1.15f*dp,paint);
        c.restore();
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent event) { return true; }

    void cancelTouch() {
        tracker.cancel();
        invalidate();
    }

    @Override protected void onDetachedFromWindow() {
        cancelTouch();
        super.onDetachedFromWindow();
    }

    private void sample(int id, float px, float py, boolean down) {
        if (radius <= 0) return;
        float x = (px - getWidth()*.5f)/radius, y = (py - getHeight()*.5f)/radius;
        Direction before = tracker.held();
        Direction d = down ? tracker.begin(id,x,y) : tracker.sample(id,x,y);
        if (before != tracker.held()) invalidate();
        if (d != null) getChildAt(d.ordinal()).performClick();
    }

    // Each event belongs to the whole pad. Dispatch to the same accessible action as a click.
    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked(), i = e.getActionIndex();
        if ((a == MotionEvent.ACTION_CANCEL || a == MotionEvent.ACTION_UP) && getParent() != null)
            getParent().requestDisallowInterceptTouchEvent(false);
        if (a == MotionEvent.ACTION_CANCEL) { cancelTouch(); return true; }
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
            if (a == MotionEvent.ACTION_DOWN) {
                requestUnbufferedDispatch(e);
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            }
            sample(e.getPointerId(i), e.getX(i), e.getY(i), true);
            return true;
        }
        if (a == MotionEvent.ACTION_MOVE) {
            for (int j = 0; j < e.getPointerCount(); j++) {
                int id = e.getPointerId(j);
                if (!tracker.owns(id)) continue;
                for (int n=0; n<e.getHistorySize(); n++)
                    sample(id, e.getHistoricalX(j,n), e.getHistoricalY(j,n), false);
                sample(id,e.getX(j),e.getY(j),false);
            }
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_POINTER_UP) {
            int id = e.getPointerId(i);
            if (tracker.owns(id)) {
                if ((e.getFlags() & MotionEvent.FLAG_CANCELED) == 0) sample(id,e.getX(i),e.getY(i),false);
                cancelTouch();
            }
        }
        return true;
    }
}
