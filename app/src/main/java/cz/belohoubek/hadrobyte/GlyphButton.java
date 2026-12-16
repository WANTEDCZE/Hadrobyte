package cz.belohoubek.hadrobyte;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.widget.Button;

/** An icon-only button, with the full native touch target and accessibility action. */
public final class GlyphButton extends Button {
    private Drawable glyph;
    private int iconId;
    private int tint;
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
        int target = Math.round(24 * getResources().getDisplayMetrics().density);
        int side = Math.max(0, Math.min(target, Math.min(getWidth(), getHeight()) - 8));
        int left = (getWidth() - side) / 2, top = (getHeight() - side) / 2;
        glyph.setBounds(left, top, left + side, top + side);
        glyph.draw(canvas);
    }
}
