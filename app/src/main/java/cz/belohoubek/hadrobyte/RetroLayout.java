package cz.belohoubek.hadrobyte;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.ViewGroup;

/** Fits the board and configurable controls to the usable window and its insets. */
@SuppressLint("ViewConstructor") // Owns existing views; it is never inflated from XML.
public final class RetroLayout extends ViewGroup {
    public final View header, board, menu, action, pad, footer;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private GameTheme theme = GameTheme.CLASSIC;
    private int controlSize = 1;
    private int controlHand;
    private boolean raised;
    private boolean gestureOnly;

    public RetroLayout(Context context, View header, View board, View menu,
                       View action, View pad, View footer) {
        super(context);
        this.header = header; this.board = board; this.menu = menu;
        this.action = action; this.pad = pad; this.footer = footer;
        density = getResources().getDisplayMetrics().density;
        setWillNotDraw(false);
        setClipToPadding(true);
        setBackgroundColor(theme.background);
        addView(header); addView(board); addView(menu); addView(action); addView(pad); addView(footer);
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

    private int dp(float value) { return Math.round(value * density); }
    private int minimumPadSize() { return 3 * (int) Math.ceil(48 * density) + 2 * dp(5); }
    private int preferredPadSize() { return controlSize == 0 ? minimumPadSize() : Math.max(minimumPadSize(), dp(controlSize == 2 ? 218 : 182)); }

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
        int margin = Math.min(dp(w < dp(380) ? 16 : 24), Math.max(0, (w - minimumPadSize()) / 2));
        if (gestureOnly) {
            gestures(left, top, w, h, margin, layout);
        } else if ((w > h * 1.15f || h < dp(430)) && w >= dp(360)) {
            landscape(left, top, w, h, margin, layout);
        } else {
            portrait(left, top, w, h, margin, layout);
        }
    }

    private void gestures(int left, int top, int w, int h, int margin, boolean layout) {
        int headerH = h >= dp(230) ? dp(48) : 0;
        int footerH = h >= dp(430) ? dp(20) : 0;
        header.setVisibility(headerH > 0 ? VISIBLE : GONE);
        footer.setVisibility(footerH > 0 ? VISIBLE : GONE);
        int availableW = Math.max(1, w - 2 * margin);
        int contentW = Math.min(availableW, dp(520));
        int x = left + (w - contentW) / 2;
        int gap = dp(8);
        int actionH = dp(48);
        place(pad, left, top, 0, 0, layout);
        if (w > h * 1.15f && availableW >= dp(300)) {
            int controlsW = Math.min(dp(132), Math.max(dp(96), availableW / 4));
            int boardArea = availableW - controlsW - gap;
            int boardH = Math.max(1, Math.min(h - headerH - gap * 2, Math.round(boardArea * 1.17f)));
            int boardW = Math.max(1, Math.min(boardArea, Math.round(boardH / 1.17f)));
            int areaX = left + margin + (controlHand == 1 ? controlsW + gap : 0);
            int buttonsX = controlHand == 1 ? left + margin : left + margin + boardArea + gap;
            place(header, left + margin, top, availableW, headerH, layout);
            int boardY = top + headerH + Math.max(0, (h - headerH - boardH) / 2);
            place(board, areaX + (boardArea - boardW) / 2, boardY, boardW, boardH, layout);
            int by = top + headerH + Math.max(0, (h - headerH - 2 * actionH - gap) / 2);
            place(menu, buttonsX, by, controlsW, actionH, layout);
            place(action, buttonsX, by + actionH + gap, controlsW, actionH, layout);
            footer.setVisibility(GONE); place(footer, left, top, 0, 0, layout);
        } else {
            int boardRoom = Math.max(1, h - headerH - footerH - actionH - 3 * gap);
            int boardW = Math.max(1, Math.min(contentW, (int) (boardRoom / 1.17f)));
            int boardH = Math.round(boardW * 1.17f);
            int total = headerH + boardH + actionH + footerH + 3 * gap;
            int y = top + Math.max(0, (h - total) / 2);
            place(header, x, y, contentW, headerH, layout);
            y += headerH + gap;
            place(board, left + (w - boardW) / 2, y, boardW, boardH, layout);
            y += boardH + gap;
            int menuW = Math.max(1, (contentW - gap) / 2);
            place(menu, x, y, menuW, actionH, layout);
            place(action, x + menuW + gap, y, contentW - menuW - gap, actionH, layout);
            place(footer, x, y + actionH + gap, contentW, footerH, layout);
        }
    }

    private void portrait(int left, int top, int w, int h, int margin, boolean layout) {
        boolean compact = h < dp(650);
        boolean shortWindow = h < dp(430);
        int headerH = shortWindow ? 0 : dp(compact ? 48 : 56);
        int footerH = shortWindow ? 0 : dp(compact ? 22 : 34);
        header.setVisibility(headerH == 0 ? GONE : VISIBLE);
        footer.setVisibility(footerH == 0 ? GONE : VISIBLE);
        int contentW = Math.max(1, Math.min(w - 2 * margin, dp(420)));
        int x = left + (w - contentW) / 2;
        int buttonH = dp(48);
        int headerGap = headerH == 0 ? 0 : dp(compact ? 4 : 8);
        int boardGap = dp(compact ? 8 : 12);
        int padGap = dp(compact ? 8 : 12);
        int footerGap = footerH == 0 ? 0 : dp(compact ? 4 : 6);
        int gaps = headerGap + boardGap + padGap + footerGap;
        // 154 dp yields 48 dp keys with the DirectionPad's two 5 dp gaps.
        int smallestPad = Math.min(minimumPadSize(), contentW);
        int roomForPad = h - headerH - buttonH - footerH - gaps - dp(140);
        int padSize = Math.min(Math.min(preferredPadSize(), contentW), Math.max(smallestPad, roomForPad));
        int boardRoom = Math.max(1, h - headerH - buttonH - padSize - footerH - gaps);
        int raise = raised ? Math.min(dp(32), Math.max(0, boardRoom - dp(140))) : 0;
        int boardW = Math.max(1, Math.min(contentW, (int) ((boardRoom - raise) / 1.17f)));
        int boardH = Math.round(boardW * 1.17f);
        int total = headerH + boardH + buttonH + padSize + footerH + gaps;
        int y = top + Math.max(0, (h - total) / 2 - raise);
        place(header, x, y, contentW, headerH, layout);
        y += headerH + headerGap;
        place(board, left + (w - boardW) / 2, y, boardW, boardH, layout);
        y += boardH + boardGap;
        int actionGap = dp(12);
        int actionWidth = Math.max(1, (contentW - actionGap) / 2);
        place(menu, x, y, actionWidth, buttonH, layout);
        place(action, x + actionWidth + actionGap, y, contentW - actionWidth - actionGap, buttonH, layout);
        y += buttonH + padGap;
        int padX = x + (controlHand == 1 ? 0 : controlHand == 2 ? contentW - padSize : (contentW - padSize) / 2);
        place(pad, padX, y, padSize, padSize, layout);
        y += padSize + footerGap;
        place(footer, x, y, contentW, footerH, layout);
    }

    private void landscape(int left, int top, int w, int h, int margin, boolean layout) {
        int headerH = h < dp(300) ? 0 : dp(48);
        header.setVisibility(headerH == 0 ? GONE : VISIBLE);
        int innerW = Math.max(1, w - 2 * margin);
        place(header, left + margin, top, innerW, headerH, layout);
        int contentTop = top + headerH + dp(5);
        int contentH = Math.max(1, h - headerH - dp(13));
        int columnGap = dp(20);
        boolean shortControls = contentH < dp(230) && innerW >= dp(460);
        int desiredControlW = shortControls ? preferredPadSize() + dp(112)
                : Math.max(minimumPadSize(), Math.min(dp(280), Math.round(innerW * .43f)));
        int controlW = Math.max(1, Math.min(desiredControlW, innerW - columnGap - dp(80)));
        int boardAreaW = Math.max(1, innerW - columnGap - controlW);
        int controlX = controlHand == 1 ? left + margin : left + margin + boardAreaW + columnGap;
        int boardAreaX = controlHand == 1 ? controlX + controlW + columnGap : left + margin;
        int boardW = Math.max(1, Math.min(boardAreaW, (int) (contentH / 1.17f)));
        int boardH = Math.round(boardW * 1.17f);
        place(board, boardAreaX + (boardAreaW - boardW) / 2,
                contentTop + (contentH - boardH) / 2, boardW, boardH, layout);

        if (shortControls) {
            // In a short split-screen window, keep the keys beside the action buttons.
            footer.setVisibility(GONE);
            place(footer, controlX, contentTop, 0, 0, layout);
            int gap = dp(8);
            int padSize = Math.max(1, Math.min(preferredPadSize(), Math.min(contentH, controlW - dp(112))));
            int buttonW = Math.max(1, controlW - padSize - gap);
            int padX = controlHand == 1 ? controlX + buttonW + gap : controlX;
            int buttonX = controlHand == 1 ? controlX : controlX + padSize + gap;
            int padY = contentTop + Math.max(0, (contentH - padSize) / 2 - (raised ? dp(32) : 0));
            int buttonsY = contentTop + Math.max(0, (contentH - dp(104)) / 2 - (raised ? dp(32) : 0));
            place(pad, padX, padY, padSize, padSize, layout);
            place(menu, buttonX, buttonsY, buttonW, dp(48), layout);
            place(action, buttonX, buttonsY + dp(56), buttonW, dp(48), layout);
            return;
        }

        int buttonH = dp(48), actionGap = dp(10), padGap = dp(8);
        int footerH = contentH >= dp(226) ? dp(16) : 0;
        footer.setVisibility(footerH == 0 ? GONE : VISIBLE);
        int padSize = Math.max(1, Math.min(preferredPadSize(), Math.min(controlW, contentH - buttonH - padGap - footerH)));
        int groupH = buttonH + padGap + padSize + footerH;
        int y = contentTop + Math.max(0, (contentH - groupH) / 2 - (raised ? dp(32) : 0));
        int actionWidth = Math.max(1, (controlW - actionGap) / 2);
        place(menu, controlX, y, actionWidth, buttonH, layout);
        place(action, controlX + actionWidth + actionGap, y, controlW - actionWidth - actionGap, buttonH, layout);
        y += buttonH + padGap;
        int padX = controlX + (controlHand == 1 ? 0 : controlHand == 2 ? controlW - padSize : (controlW - padSize) / 2);
        place(pad, padX, y, padSize, padSize, layout);
        place(footer, controlX, y + padSize, controlW, footerH, layout);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        paint.setColor(theme.buttonBottom);
        float cx = getWidth() / 2f;
        for (int i = 0; i < 5; i++) {
            canvas.drawRoundRect(cx - dp(18), getPaddingTop() + dp(2 + i * 2),
                    cx + dp(18), getPaddingTop() + dp(3 + i * 2), dp(1), dp(1), paint);
        }
    }
}
