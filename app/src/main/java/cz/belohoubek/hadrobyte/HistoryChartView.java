package cz.belohoubek.hadrobyte;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import java.util.List;
import cz.belohoubek.hadrobyte.game.GameHistory;

/** Filtered scores, oldest on the left. The list below remains the accessible data source. */
@SuppressLint("ViewConstructor")
final class HistoryChartView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final GameTheme theme;
    private int[] scores = new int[0];
    private int maximum = 1;
    HistoryChartView(Context context, GameTheme theme) {
        super(context); this.theme = theme;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void setEntries(List<GameHistory.Entry> entries) {
        scores = new int[entries.size()]; maximum = 1;
        for (int i = 0; i < scores.length; i++) {
            scores[i] = entries.get(scores.length - i - 1).score;
            maximum = Math.max(maximum, scores[i]);
        }
        setVisibility(scores.length == 0 ? GONE : VISIBLE);
        invalidate();
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (scores.length == 0) return;
        float dp = getResources().getDisplayMetrics().density;
        float left = 10 * dp, right = getWidth() - left;
        float top = 8 * dp, bottom = getHeight() - 12 * dp;
        if (right <= left || bottom <= top) return;
        paint.setColor(theme.buttonStroke); paint.setStrokeWidth(dp);
        canvas.drawLine(left, bottom, right, bottom, paint);
        canvas.drawLine(left, top, right, top, paint);
        float step = (right - left) / scores.length;
        for (int i = 0; i < scores.length; i++) {
            float height = Math.max(dp, (bottom - top) * scores[i] / maximum);
            paint.setColor(i == scores.length - 1 ? theme.accent : theme.muted);
            canvas.drawRoundRect(left + step * (i + .16f), bottom - height,
                    left + step * (i + .84f), bottom, dp * 2, dp * 2, paint);
        }
    }
}
