package cz.belohoubek.hadrobyte;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

/** Keep 48dp touch targets. On narrow windows duplicate shortcuts live in the menu. */
@SuppressLint("ViewConstructor")
final class GameToolbar extends LinearLayout {
    GameToolbar(Context context) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(android.view.Gravity.CENTER_VERTICAL);
    }

    @Override protected void onMeasure(int ws, int hs) {
        int width = MeasureSpec.getSize(ws);
        float density = getResources().getDisplayMetrics().density;
        int key = Math.round(48 * density);
        // Full title and all shortcuts on standard phones. Always keep menu and play.
        findViewById(R.id.records_button).setVisibility(width >= key*5 + Math.round(96*density) ? VISIBLE : GONE);
        findViewById(R.id.settings_button).setVisibility(width >= key*4 + Math.round(92*density) ? VISIBLE : GONE);
        findViewById(R.id.sound_button).setVisibility(width >= key*3 + Math.round(48*density) ? VISIBLE : GONE);
        View title = findViewById(R.id.choose_game);
        title.setVisibility(width >= key*3 ? VISIBLE : GONE);
        super.onMeasure(ws,hs);
    }
}
