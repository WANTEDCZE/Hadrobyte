package cz.belohoubek.hadrobyte;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.widget.Button;

/** A button with an optional centered icon, with the full native touch target and accessibility action. */
public class GlyphButton extends Button {
    private Drawable glyph;
    private int iconId;
    private int tint;
    private int iconDp = 24;
    void setIconDp(int value) { iconDp = value; invalidate(); }
    public GlyphButton(Context context) { super(context); }

    public void setGlyph(int resource, int color) {
        if (glyph != null && iconId == resource && tint == color) return;
        iconId = resource; tint = color;
        Drawable drawable = getContext().getDrawable(resource);
        glyph = drawable == null ? null : drawable.mutate();
        if (glyph != null) glyph.setTint(color);
        invalidate();
    }

    public int getGlyphResource() { return iconId; }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (glyph == null) return;
        int target = Math.round(iconDp * getResources().getDisplayMetrics().density);
        int side = Math.max(0, Math.min(target, Math.min(getWidth(), getHeight()) - 8));
        int left = (getWidth() - side) / 2, top = (getHeight() - side) / 2;
        glyph.setBounds(left, top, left + side, top + side);
        glyph.draw(canvas);
    }
}
