package cz.belohoubek.hadrobyte.game;

/** Android-independent recognition of successive cardinal strokes of one swipe. */
public final class SwipeTracker {
    private final float threshold;
    private float anchorX, anchorY;
    private boolean active;
    private SnakeEngine.Direction lastDirection;

    public SwipeTracker(float threshold) {
        if (!(threshold > 0) || Float.isInfinite(threshold)) throw new IllegalArgumentException("Positive finite threshold required.");
        this.threshold = threshold;
    }

    /** Also used when the active pointer changes: never interpret its jump as a turn. */
    public void begin(float x, float y) {
        anchorX = x; anchorY = y;
        active = true;
        lastDirection = null;
    }

    /** Feed historical samples, the current MOVE, and the final UP sample in order. */
    public SnakeEngine.Direction sample(float x, float y) {
        if (!active || Float.isNaN(x) || Float.isNaN(y)
                || Float.isInfinite(x) || Float.isInfinite(y)) return null;
        float dx = x - anchorX, dy = y - anchorY;
        if (Math.max(Math.abs(dx), Math.abs(dy)) < threshold) return null;
        // When an ongoing stroke brushes a diagonal, keep its axis until
        // the other component is dominant. A short perpendicular flick still turns.
        float ax = Math.abs(dx), ay = Math.abs(dy);
        if (lastDirection != null && ((lastDirection.dx * dx > 0 && ay < ax * 1.16f)
                || (lastDirection.dy * dy > 0 && ax < ay * 1.16f))) {
            anchorX = x; anchorY = y;
            return null;
        }
        SnakeEngine.Direction direction = ax >= ay
                ? (dx > 0 ? SnakeEngine.Direction.RIGHT : SnakeEngine.Direction.LEFT)
                : (dy > 0 ? SnakeEngine.Direction.DOWN : SnakeEngine.Direction.UP);
        anchorX = x; anchorY = y;
        // Continuing straight must not flood the turn queue, haptics, or audio.
        if (direction == lastDirection) return null;
        lastDirection = direction;
        return direction;
    }

    public void end() { active = false; lastDirection = null; }

    /** A full/rejecting game queue must not swallow a direction for the whole gesture. */
    public void retryLastDirection() { lastDirection = null; }
}
