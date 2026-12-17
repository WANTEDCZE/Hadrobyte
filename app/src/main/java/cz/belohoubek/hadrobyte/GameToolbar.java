package cz.belohoubek.hadrobyte;

import android.annotation.SuppressLint;
import android.content.Context;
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
        // Menu, map picker and play take priority. Preserve room for both lines
        // of the brand before adding shortcuts also available through the menu.
        int brand = Math.round(58 * density);
        findViewById(R.id.records_button).setVisibility(width >= key * 6 + brand ? VISIBLE : GONE);
        findViewById(R.id.settings_button).setVisibility(width >= key * 5 + brand ? VISIBLE : GONE);
        findViewById(R.id.sound_button).setVisibility(width >= key * 4 + brand ? VISIBLE : GONE);
        findViewById(R.id.choose_game).setVisibility(width >= key * 3 ? VISIBLE : GONE);
        // Retain the weighted spacer in very small split-screen windows.
        findViewById(R.id.game_brand).setVisibility(width >= key * 3 + Math.round(48 * density) ? VISIBLE : INVISIBLE);
        super.onMeasure(ws, hs);
    }
}
