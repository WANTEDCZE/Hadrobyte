package cz.belohoubek.hadrobyte.game;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Timing metadata for one saved game, independent of Android and wall clocks.
 * Start only after the countdown; pause for menus, background, or a finished
 * game. Restoring always leaves the timer stopped, so time outside the game is
 * never counted. Supply monotonic milliseconds such as uptimeMillis().
 */
public final class SessionStats {
    private static final String VERSION = "SESSIONSTATS1";
    private static final int MAX_SAVE_LENGTH = 256;
    private static final int MAX_ENGINE_LENGTH = 524288;
    private final long sessionId;
    private final int priorBest;
    private final boolean durationKnown;
    private long accumulatedMillis;
    private long runningSince = -1;
    private String engineFingerprint = "-";

    /** Use durationKnown=false when resuming an un-timed game from version 1.1. */
    public SessionStats(long sessionId, int priorBest, boolean durationKnown) {
        if (sessionId <= 0 || priorBest < 0) throw new IllegalArgumentException("Invalid session metadata.");
        this.sessionId = sessionId;
        this.priorBest = priorBest;
        this.durationKnown = durationKnown;
    }

    public long getSessionId() { return sessionId; }
    public int getPriorBest() { return priorBest; }
    public boolean isDurationKnown() { return durationKnown; }
    public boolean isRunning() { return runningSince >= 0; }

    /** Idempotent: a duplicate lifecycle callback cannot restart the interval. */
    public void start(long nowMillis) {
        requireTime(nowMillis);
        if (runningSince < 0) runningSince = nowMillis;
    }

    /** Idempotent: paused, countdown, and background time are excluded. */
    public void pause(long nowMillis) {
        requireTime(nowMillis);
        if (runningSince >= 0) {
            accumulatedMillis = elapsedMillis(nowMillis);
            runningSince = -1;
        }
    }

    public long elapsedMillis(long nowMillis) {
        requireTime(nowMillis);
        if (runningSince < 0 || nowMillis <= runningSince) return accumulatedMillis;
        long delta = nowMillis - runningSince;
        return accumulatedMillis > Long.MAX_VALUE - delta ? Long.MAX_VALUE : accumulatedMillis + delta;
    }

    /**
     * Bind to the exact engine save written in the same preferences transaction.
     * On load, compare against the original saved string before engine.restore()
     * changes a running game to paused. This is consistency checking, not an
     * anti-cheat or authentication mechanism.
     */
    public void bindTo(String engineSave) {
        if (engineSave == null || engineSave.isEmpty() || engineSave.length() > MAX_ENGINE_LENGTH) {
            throw new IllegalArgumentException("Invalid engine snapshot.");
        }
        engineFingerprint = fingerprint(engineSave);
    }

    public boolean matches(String engineSave) {
        return !"-".equals(engineFingerprint) && engineSave != null && !engineSave.isEmpty()
                && engineSave.length() <= MAX_ENGINE_LENGTH && engineFingerprint.equals(fingerprint(engineSave));
    }

    /** Snapshot elapsed time without stopping or double-counting a running game. */
    public String serialize(long nowMillis) {
        return VERSION + "|" + sessionId + "|" + priorBest + "|" + (durationKnown ? 1 : 0)
                + "|" + elapsedMillis(nowMillis) + "|" + engineFingerprint;
    }

    /** Unknown or malformed formats return null; no running timer is restored. */
    public static SessionStats restore(String saved) {
        if (saved == null || saved.isEmpty() || saved.length() > MAX_SAVE_LENGTH) return null;
        String[] parts = saved.split("\\|", -1);
        if (parts.length != 6 || !VERSION.equals(parts[0])) return null;
        try {
            boolean known;
            if ("1".equals(parts[3])) known = true;
            else if ("0".equals(parts[3])) known = false;
            else return null;
            long elapsed = Long.parseLong(parts[4]);
            if (elapsed < 0 || !validFingerprint(parts[5])) return null;
            SessionStats restored = new SessionStats(Long.parseLong(parts[1]), Integer.parseInt(parts[2]), known);
            restored.accumulatedMillis = elapsed;
            restored.engineFingerprint = parts[5];
            return restored;
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    private static boolean validFingerprint(String value) {
        if ("-".equals(value)) return true;
        if (value.length() != 64) return false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if ((c < '0' || c > '9') && (c < 'a' || c > 'f')) return false;
        }
        return true;
    }

    private static String fingerprint(String engineSave) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(engineSave.getBytes(StandardCharsets.UTF_8));
            char[] hex = new char[digest.length * 2];
            final char[] alphabet = "0123456789abcdef".toCharArray();
            for (int i = 0; i < digest.length; i++) {
                int value = digest[i] & 255;
                hex[2 * i] = alphabet[value >>> 4];
                hex[2 * i + 1] = alphabet[value & 15];
            }
            return new String(hex);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is required by the Java runtime.", impossible);
        }
    }

    private static void requireTime(long nowMillis) {
        if (nowMillis < 0) throw new IllegalArgumentException("Monotonic time must be nonnegative.");
    }
}
