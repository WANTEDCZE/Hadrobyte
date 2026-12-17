package cz.belohoubek.hadrobyte.game;

/**
 * One-step clock driven by monotonic milliseconds (Android uses uptimeMillis).
 * Deadlines normally advance from the previous deadline, not from the end of
 * rendering. A late frame is never repaid with a loop of extra snake moves.
 */
public final class StepClock {
    public static final int MIN_STEP_MILLIS = 50;
    private boolean running;
    private long nextStep;
    private long lastStep;

    public void start(long now, int interval) {
        requireInterval(interval);
        running = true;
        lastStep = now;
        nextStep = now + interval;
    }

    /** Keep the last actual step for the 50 ms safety gap, discard the stale deadline.
     * With no input the player gets one full interval. A turn after a normal
     * pause can be scheduled right away without waiting for a synthetic step.
     */
    public void resume(long now, int interval) {
        requireInterval(interval);
        running = true;
        nextStep = now + interval;
    }

    public void stop() { running = false; }
    public boolean isRunning() { return running; }
    public boolean isDue(long now) { return running && now >= nextStep; }
    public long nextStepAt() { return nextStep; }

    /** Call exactly once for the single move just executed at this time. */
    public void stepCompleted(long now, int interval) {
        requireInterval(interval);
        if (!isDue(now)) throw new IllegalStateException("No step is due.");
        long following = nextStep + interval;
        lastStep = now;
        // A missed beat is discarded; never squeeze the next move into <50 ms.
        nextStep = following >= now + MIN_STEP_MILLIS ? following : now + interval;
    }

    /**
     * Optional responsive steering. A queued legal turn may advance the next
     * move, but two moves must remain at least 50 ms apart. This never postpones
     * a due move and does not itself mutate the game or consume another turn.
     */
    public boolean requestEarlyStep(long now) {
        if (!running) return false;
        long earliest = Math.max(now, lastStep + MIN_STEP_MILLIS);
        if (earliest >= nextStep) return false;
        nextStep = earliest;
        return true;
    }

    private static void requireInterval(int interval) {
        if (interval < MIN_STEP_MILLIS) throw new IllegalArgumentException("Interval must be at least 50 ms.");
    }
}
