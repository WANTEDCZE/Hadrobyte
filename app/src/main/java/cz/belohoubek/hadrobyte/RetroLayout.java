package cz.belohoubek.hadrobyte;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** Fits the board and configurable controls to the usable window and its insets. */
@SuppressLint("ViewConstructor") // Owns existing views; it is never inflated from XML.
public final class RetroLayout extends ViewGroup {
    public final View header, board, pad;
    private final float density;
    private GameTheme theme = GameTheme.CLASSIC;
    private int controlSize = 1;
    private int controlHand;
    private boolean raised;
    private boolean gestureOnly;
    private boolean fullScreen;

    public RetroLayout(Context context, View header, View board, View pad) {
        super(context);
        this.header = header; this.board = board; this.pad = pad;
        density = getResources().getDisplayMetrics().density;
        setClipToPadding(true);
        setBackgroundColor(theme.background);
        addView(header); addView(board); addView(pad);
    }

    /** Values: size small/normal/large, hand center/left/right. */
    public void configure(GameTheme theme, int size, int hand, boolean raised) {
        GameTheme nextTheme = theme == null ? GameTheme.CLASSIC : theme;
        int nextSize = Math.max(0, Math.min(2, size));
        int nextHand = Math.max(0, Math.min(2, hand));
        boolean geometryChanged = nextSize != controlSize || nextHand != controlHand || this.raised != raised;
        this.theme = nextTheme;
        this.controlSize = nextSize;
        this.controlHand = nextHand;
        this.raised = raised;
        setBackgroundColor(nextTheme.background);
        if (geometryChanged) requestLayout();
        invalidate();
    }

    public void setGestureOnly(boolean enabled) {
        if (gestureOnly == enabled) return;
        gestureOnly = enabled;
        pad.setVisibility(enabled ? GONE : VISIBLE);
        requestLayout();
    }

    public void setFullScreen(boolean enabled) {
        if (fullScreen == enabled) return;
        fullScreen = enabled;
        requestLayout();
        requestApplyInsets();
    }

    private int dp(float value) { return Math.round(value * density); }
    private int minimumPadSize() { return 3 * (int) Math.ceil(48 * density) + dp(4); }
    private int preferredPadSize() { return controlSize == 0 ? minimumPadSize() : Math.max(minimumPadSize(), dp(controlSize == 2 ? 224 : 194)); }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec), height = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(width, height);
        arrange(width, height, false);
    }

    @Override protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        arrange(right - left, bottom - top, true);
    }

    private void place(View child, int x, int y, int w, int h, boolean layout) {
        w = Math.max(0, w); h = Math.max(0, h);
        if (layout) child.layout(x, y, x + w, y + h);
        else child.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
    }

    private void arrange(int width, int height, boolean layout) {
        int left = getPaddingLeft(), top = getPaddingTop();
        int w = Math.max(1, width - left - getPaddingRight());
        int h = Math.max(1, height - top - getPaddingBottom());
        // The entire toolbar is kept out of the playing surface. Neither the countdown
        // nor the action icon participates in measurement.
        int edge = Math.min(dp(fullScreen ? 4 : 8), h / 20);
        top += edge; h -= 2 * edge;
        int margin = Math.min(dp(fullScreen ? 6 : 12), w / 16);
        int inner = w - 2*margin;
        int bar = dp(48);
        int gap = dp(fullScreen ? 5 : 8);
        if (w > h * 1.12f && inner >= dp(330)) {
            // Reserve a toolbar separated from the pad by at least 20dp, even in landscape.
            int separator = dp(12);
            int idealBoard = (int)(h / 1.17f);
            int minColumn = Math.min(inner - dp(100), dp(gestureOnly ? 194 : 240));
            int column = Math.max(minColumn, Math.min(dp(348), inner - separator - idealBoard));
            int boardRoom = inner - column - separator;
            int panelW = Math.max(1, Math.min(idealBoard, boardRoom));
            int panelH = Math.round(panelW * 1.17f);
            int controlsX = controlHand == 1 ? left + margin : left + margin + boardRoom + separator;
            int panelX = controlHand == 1 ? controlsX + column + separator : left + margin;
            place(board, panelX+(boardRoom-panelW)/2, top+(h-panelH)/2, panelW, panelH, layout);
            int space = Math.min(dp(20), Math.max(0, h - bar - minimumPadSize()));
            int side = gestureOnly ? 0 : Math.max(0, Math.min(Math.min(preferredPadSize(),column),h-bar-space));
            int slack = Math.max(0, h - side - bar - space);
            int offset = gestureOnly ? 0 : Math.min(dp(32), slack/4);
            place(header, controlsX, top+offset, column, bar, layout);
            int padY = top + bar + space + offset + Math.max(0, (slack-offset)/2 - (raised?dp(30):0));
            place(pad, aligned(controlsX, column, side), padY, side, side, layout);
            return;
        }

        int content = fullScreen ? inner : Math.min(inner, dp(520));
        int gapBelow = gestureOnly ? 0 : dp(fullScreen ? 9 : 14);
        int available = Math.max(1, h - bar - gap - gapBelow);
        int preferredBoardH = Math.round(content * 1.17f);
        int minPad = minimumPadSize();
        int compact = minPad + dp(controlSize == 2 ? 26 : controlSize == 1 ? 10 : 0);
        int side = gestureOnly ? 0 : Math.min(Math.min(preferredPadSize(),content),
                Math.min(Math.max(minPad,available-dp(130)),Math.max(compact,available-preferredBoardH)));
        // Raising the pad must work on short screens too, even without spare height.
        int reserved = !gestureOnly && raised ? Math.min(dp(24), Math.max(0, available-side-dp(130))) : 0;
        int panelW = Math.max(1, Math.min(content, (int) ((available-side-reserved) / 1.17f)));
        int panelH = Math.round(panelW * 1.17f);
        int slack = Math.max(0, available-side-reserved-panelH);
        int headerW = Math.min(w-dp(8),dp(520));
        int start = top + (gestureOnly ? slack/2 : slack/4);
        place(header, left+(w-headerW)/2, start, headerW, bar, layout);
        int panelY = start + bar + gap;
        place(board, left+(w-panelW)/2, panelY, panelW, panelH, layout);
        int afterBoard = Math.max(0, top+h - (panelY+panelH+gapBelow+side));
        int lift = raised ? dp(32) : 0;
        int padY = panelY+panelH+gapBelow + Math.max(0,afterBoard/2-lift);
        place(pad,aligned(left+(w-content)/2,content,side),padY,side,side,layout);
    }

    private int aligned(int start, int area, int size) {
        return start + (controlHand == 1 ? 0 : controlHand == 2 ? area-size : (area-size)/2);
    }
}
