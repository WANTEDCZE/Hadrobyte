package cz.belohoubek.hadrobyte;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;

/** Fits the board and controls to the usable window, including landscape/multi-window. */
@SuppressLint("ViewConstructor") // This layout owns existing views; it is never inflated from XML.
public final class RetroLayout extends ViewGroup {
    public final View header, board, menu, action, pad, footer;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF panel = new RectF();
    private final float density;

    public RetroLayout(Context context, View header, View board, View menu,
                       View action, View pad, View footer) {
        super(context);
        this.header = header; this.board = board; this.menu = menu;
        this.action = action; this.pad = pad; this.footer = footer;
        density = getResources().getDisplayMetrics().density;
        setWillNotDraw(false);
        setClipToPadding(true);
        setBackgroundColor(Color.rgb(16, 25, 35));
        addView(header); addView(board); addView(menu); addView(action); addView(pad); addView(footer);
    }

    private int dp(float value) { return Math.round(value * density); }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec), height = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(width, height);
        arrange(width, height, false);
    }

    @Override protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        arrange(right - left, bottom - top, true);
    }

    private void place(View child, int x, int y, int w, int h, boolean layout) {
        w = Math.max(1, w); h = Math.max(1, h);
        if (layout) child.layout(x, y, x + w, y + h);
        else child.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
    }

    private void arrange(int width, int height, boolean layout) {
        int left = getPaddingLeft(), top = getPaddingTop();
        int w = Math.max(1, width - left - getPaddingRight());
        int h = Math.max(1, height - top - getPaddingBottom());
        int margin = dp(w < dp(380) ? 16 : 24);
        if ((w > h * 1.15f || h < dp(430)) && w >= dp(360)) {
            footer.setVisibility(VISIBLE);
            int headerH = h < dp(300) ? 0 : dp(48);
            header.setVisibility(headerH == 0 ? GONE : VISIBLE);
            place(header, left + margin, top, w - 2 * margin, headerH, layout);
            int contentTop = top + headerH + dp(5);
            int contentH = h - headerH - dp(14);
            int boardW = Math.min((int) (w * .51f), (int) (contentH / 1.17f));
            int boardH = Math.round(boardW * 1.17f);
            int bx = left + margin + Math.max(0, (int) (w * .48f) - boardW) / 2;
            place(board, bx, contentTop + (contentH - boardH) / 2, boardW, boardH, layout);
            int controlX = left + w / 2 + dp(10), controlW = w - (controlX - left) - margin;
            int buttonH = dp(48), gap = dp(10);
            place(menu, controlX, contentTop, (controlW - gap) / 2, buttonH, layout);
            place(action, controlX + (controlW + gap) / 2, contentTop,
                    (controlW - gap) / 2, buttonH, layout);
            int padSize = Math.min(dp(182), Math.min(controlW, contentH - buttonH - dp(24)));
            place(pad, controlX + (controlW - padSize) / 2, contentTop + buttonH + dp(8),
                    padSize, padSize, layout);
            place(footer, controlX, contentTop + buttonH + dp(8) + padSize,
                    controlW, Math.max(dp(16), contentH - buttonH - padSize - dp(8)), layout);
            panel.set(bx - dp(5), contentTop - dp(5), left + w - margin + dp(5), top + h);
        } else {
            boolean compact = h < dp(650);
            boolean shortWindow = h < dp(430);
            int headerH = shortWindow ? 0 : dp(compact ? 48 : 62);
            header.setVisibility(headerH == 0 ? GONE : VISIBLE);
            int buttonH = dp(48);
            int padSize = dp(shortWindow ? 154 : compact ? 164 : 182);
            padSize = Math.min(padSize, w - 2 * margin);
            int footerH = shortWindow ? 0 : dp(compact ? 22 : 34);
            footer.setVisibility(footerH == 0 ? GONE : VISIBLE);
            int gaps = dp(compact ? 24 : 38);
            int boardMaxH = h - headerH - buttonH - padSize - footerH - gaps;
            int boardW = Math.min(Math.min(w - 2 * margin, dp(420)),
                    (int) (Math.max(1, boardMaxH) / 1.17f));
            int boardH = Math.round(boardW * 1.17f);
            int total = headerH + boardH + buttonH + padSize + footerH + gaps;
            int y = top + Math.max(0, (h - total) / 2);
            int contentW = Math.min(w - 2 * margin, dp(420));
            int x = left + (w - contentW) / 2;
            place(header, x, y, contentW, headerH, layout);
            y += headerH + dp(compact ? 4 : 8);
            place(board, left + (w - boardW) / 2, y, boardW, boardH, layout);
            y += boardH + dp(compact ? 8 : 12);
            int gap = dp(12);
            place(menu, x, y, (contentW - gap) / 2, buttonH, layout);
            place(action, x + (contentW + gap) / 2, y, (contentW - gap) / 2, buttonH, layout);
            y += buttonH + dp(compact ? 8 : 12);
            place(pad, left + (w - padSize) / 2, y, padSize, padSize, layout);
            y += padSize + dp(compact ? 4 : 6);
            place(footer, x, y, contentW, footerH, layout);
            panel.set(x - dp(9), top, x + contentW + dp(9), top + h);
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        // Quiet engraved horizontal lines evoke the handset speaker, without a logo.
        paint.setColor(Color.rgb(33, 45, 55));
        float cx = getWidth() / 2f;
        for (int i = -2; i <= 2; i++) {
            canvas.drawRoundRect(cx - dp(18), getPaddingTop() + dp(2 + (i + 2) * 2),
                    cx + dp(18), getPaddingTop() + dp(3 + (i + 2) * 2), dp(1), dp(1), paint);
        }
    }
}
