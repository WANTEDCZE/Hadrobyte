package cz.belohoubek.hadrobyte;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** A single round summary. The available window, not the physical device orientation,
 * determines whether the summary and controls fit side by side. */
@SuppressLint("ViewConstructor")
final class ResultPanel extends ViewGroup {
    private final View title, close, score, mode, comparison, awards, replay;
    private final View[] stats, shortcuts;
    private final float density;

    ResultPanel(Context context, View title, View close, View score, View mode, View comparison,
                View awards, View[] stats, View replay, View... shortcuts) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        this.title = title; this.close = close; this.score = score;
        this.mode = mode; this.comparison = comparison; this.awards = awards;
        this.stats = stats; this.replay = replay; this.shortcuts = shortcuts;
        addView(title); addView(close); addView(score); addView(mode); addView(comparison);
        if (awards != null) addView(awards);
        for (View stat : stats) addView(stat);
        addView(replay);
        for (View action : shortcuts) addView(action);
    }

    private int dp(int value) { return Math.round(density * value); }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        int height = resolveSize(dp(width >= dp(400) ? 310 : 464), heightSpec);
        setMeasuredDimension(width, height);
        arrange(width, height, false);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        arrange(r - l, b - t, true);
    }

    private void place(View child, int x, int y, int width, int height, boolean layout) {
        if (layout) child.layout(x, y, x + width, y + height);
        else child.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
    }

    private void arrange(int w, int h, boolean layout) {
        boolean wide = w >= dp(400);
        boolean tight = h < dp(wide ? 285 : 430);
        int edge = dp(tight ? 8 : 14), gap = dp(tight ? 4 : 7);
        int target = dp(48), inner = w - edge * 2;
        int top = target + dp(tight ? 1 : 5);
        place(title, edge, 0, inner - target, top, layout);
        place(close, w - edge - target, 0, target, top, layout);

        // Reserve all four actions before distributing space to the score and stats.
        int actionsW = wide ? (inner - gap) * 53 / 100 : inner;
        int actionsX = w - edge - actionsW;
        int scoreW = wide ? actionsX - edge - gap : inner;
        int shortcutH = dp(tight ? 48 : 58);
        int replayH = dp(tight ? 48 : 52);
        int shortcutsY = h - edge - shortcutH;
        int replayY = shortcutsY - gap - replayH;
        int slot = (actionsW + gap) / 3;
        for (int i = 0; i < shortcuts.length; i++) {
            place(shortcuts[i], actionsX + i * slot, shortcutsY,
                    i == 2 ? actionsW - 2 * slot : slot - gap, shortcutH, layout);
        }
        place(replay, actionsX, replayY, actionsW, replayH, layout);

        int statsBottom = replayY - gap;
        int room = Math.max(0, statsBottom - top);
        // For short windows use one horizontal row of four cells instead of
        // pushing the actions below the bottom of the window.
        boolean singleRow = wide ? room < dp(82) : room < dp(208);
        int columns = singleRow ? 4 : 2;
        int rows = 4 / columns;
        int statsH = wide ? room : Math.min(dp(singleRow ? 56 : 125), Math.max(0, room - dp(125)));
        int statsY = statsBottom - statsH;
        int cellW = (actionsW + gap) / columns;
        int cellH = (statsH + gap) / rows;
        for (int i = 0; i < stats.length; i++) {
            int col = i % columns, row = i / columns;
            place(stats[i], actionsX + col * cellW, statsY + row * cellH,
                    col == columns - 1 ? actionsW - col * cellW : cellW - gap,
                    Math.max(0, row == rows - 1 ? statsH - row * cellH : cellH - gap), layout);
        }
        int end = wide ? h - edge : statsY - gap;
        int area = Math.max(0, end - top);
        int badgeHeight = awards == null ? 0 : target + gap;
        int textArea = Math.max(0, area - badgeHeight);
        int line = Math.min(dp(24), textArea / 4);
        int number = Math.min(dp(82), textArea - 2 * line);
        int y = top + (textArea - number - 2 * line) / 2;
        place(score, edge, y, scoreW, number, layout);
        y += number;
        place(mode, edge, y, scoreW, line, layout);
        place(comparison, edge, y + line, scoreW, line, layout);
        if (awards != null) place(awards, edge, end - target, scoreW, target, layout);
    }
}
