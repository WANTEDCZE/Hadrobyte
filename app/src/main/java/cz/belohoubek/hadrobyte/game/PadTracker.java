package cz.belohoubek.hadrobyte.game;

import cz.belohoubek.hadrobyte.game.SnakeEngine.Direction;

/**
 * Four sectors, one owner. Center-relative positions are measured in pad radii.
 * A new thumb takes control. Lifting it never replays the older stationary thumb.
 */
public final class PadTracker {
    private int owner = -1;
    private Direction held;

    public Direction held() { return held; }
    public boolean owns(int id) { return id >= 0 && id == owner; }

    public Direction begin(int id, float x, float y) {
        owner = id;
        held = null;
        return sample(id, x, y);
    }

    /** Returns only new entries. The circular center and diagonal seams have hysteresis. */
    public Direction sample(int id, float x, float y) {
        if (!owns(id) || !Float.isFinite(x) || !Float.isFinite(y)) return null;
        float radius2 = x * x + y * y;
        if (radius2 < .15f * .15f || radius2 > 1.15f * 1.15f) {
            held = null;
            return null;
        }
        if (held == null && radius2 < .21f * .21f) return null;
        float ax = Math.abs(x), ay = Math.abs(y);
        if (held != null) {
            if (held.dx != 0 && x * held.dx > 0 && ay < ax * 1.24f) return null;
            if (held.dy != 0 && y * held.dy > 0 && ax < ay * 1.24f) return null;
        } else if (Math.abs(ax - ay) < .035f) {
            // Let the first deliberate move disambiguate a touch exactly on a seam.
            return null;
        }
        Direction next = ax > ay ? (x > 0 ? Direction.RIGHT : Direction.LEFT)
                : (y > 0 ? Direction.DOWN : Direction.UP);
        if (next == held) return null;
        held = next;
        return next;
    }

    public void end(int id) { if (owns(id)) cancel(); }
    public void cancel() { owner = -1; held = null; }
}
