package cz.belohoubek.hadrobyte;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.util.Log;

import java.util.ArrayDeque;

/**
 * Small, preloaded original sound effects. SoundPool construction, resource
 * loading, playback and release all run on the audio thread, never the game
 * thread. Events that are not loaded or have become stale are simply skipped.
 */
public final class SoundEffects implements AutoCloseable {
    public enum Cue {
        START(R.raw.hadrobyte_start, .75f, 2),
        EAT(R.raw.hadrobyte_eat, .65f, 2),
        BONUS(R.raw.hadrobyte_bonus, .72f, 2),
        PAUSE(R.raw.hadrobyte_pause, .50f, 2),
        GAME_OVER(R.raw.hadrobyte_game_over, .75f, 3),
        WIN(R.raw.hadrobyte_win, .75f, 3),
        RECORD(R.raw.hadrobyte_record, .70f, 3),
        BRONZE(R.raw.hadrobyte_medal_bronze, .61f, 3),
        SILVER(R.raw.hadrobyte_medal_silver, .61f, 3),
        GOLD(R.raw.hadrobyte_medal_gold, .61f, 3),
        LEGEND(R.raw.hadrobyte_medal_legend, .61f, 3),
        COUNTDOWN(R.raw.hadrobyte_countdown, .35f, 1),
        TURN(R.raw.hadrobyte_turn, .22f, 1);

        final int resource, priority;
        final float gain;
        Cue(int resource, float gain, int priority) {
            this.resource = resource; this.gain = gain; this.priority = priority;
        }
    }

    private final HandlerThread thread = new HandlerThread("hadrobyte-audio");
    private final Handler audio;
    private final int[] samples = new int[Cue.values().length];
    private final boolean[] loaded = new boolean[Cue.values().length];
    private final ArrayDeque<Integer> streams = new ArrayDeque<Integer>(8);
    private volatile boolean foreground, enabled, released;
    private volatile float volume;
    private volatile int loadedCount, failedCount;
    // The following fields belong exclusively to the audio thread.
    private SoundPool pool;
    private long lastTurnAt;

    public SoundEffects(Context context, boolean enabled, float volume) {
        this.enabled = enabled;
        this.volume = clamp(volume);
        Context application = context.getApplicationContext();
        thread.start();
        audio = new Handler(thread.getLooper());
        audio.post(() -> initialize(application));
    }

    private void initialize(Context context) {
        if (released) return;
        try {
            AudioAttributes attributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
            pool = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attributes).build();
            pool.setOnLoadCompleteListener((soundPool, sampleId, status) -> {
                if (released || soundPool != pool) return;
                for (int i = 0; i < samples.length; i++) {
                    if (samples[i] != sampleId) continue;
                    if (status == 0 && !loaded[i]) { loaded[i] = true; loadedCount++; }
                    else if (status != 0) failedCount++;
                    break;
                }
            });
            for (Cue cue : Cue.values()) {
                if (released) break;
                try {
                    samples[cue.ordinal()] = pool.load(context, cue.resource, 1);
                    if (samples[cue.ordinal()] == 0) failedCount++;
                } catch (RuntimeException error) {
                    failedCount++;
                    Log.w("HadrobyteAudio", "Optional sound could not be loaded", error);
                }
            }
        } catch (RuntimeException error) {
            failedCount = samples.length;
            Log.w("HadrobyteAudio", "Optional audio output is unavailable", error);
        }
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled && !released) audio.post(this::stopAll);
    }

    public void setForeground(boolean foreground) {
        this.foreground = foreground;
        if (!foreground && !released) audio.post(this::stopAll);
    }

    public void setVolume(float volume) {
        this.volume = clamp(volume);
        if (this.volume == 0 && !released) audio.post(this::stopAll);
    }

    public void play(Cue cue) {
        if (cue == null || released || !enabled || !foreground || volume == 0) return;
        final long requestedAt = SystemClock.uptimeMillis();
        audio.post(() -> {
            if (released || !foreground || !enabled || pool == null || volume == 0
                    || !loaded[cue.ordinal()] || SystemClock.uptimeMillis() - requestedAt > 200) return;
            long now = SystemClock.uptimeMillis();
            if (cue == Cue.TURN && now - lastTurnAt < 30) return;
            if (cue == Cue.TURN) lastTurnAt = now;
            try {
                if (cue.priority == 3 || cue == Cue.PAUSE) stopAll();
                float gain = volume * cue.gain;
                int stream = pool.play(samples[cue.ordinal()], gain, gain, cue.priority, 0, 1f);
                if (stream != 0) {
                    streams.addLast(stream);
                    // Bound bookkeeping and ensure no forgotten stream can survive mute/pause.
                    if (streams.size() > 8) pool.stop(streams.removeFirst());
                }
            } catch (RuntimeException error) {
                Log.w("HadrobyteAudio", "Optional sound playback failed", error);
            }
        });
    }

    private void stopAll() {
        if (pool == null) return;
        try {
            while (!streams.isEmpty()) pool.stop(streams.removeFirst());
        } catch (RuntimeException ignored) {
            streams.clear();
        }
    }

    public boolean isReady() { return loadedCount == samples.length && !released; }
    public boolean isReleased() { return released; }
    public boolean isForeground() { return foreground; }
    public boolean isEnabled() { return enabled; }
    public int getLoadedSampleCount() { return loadedCount; }
    public int getFailedSampleCount() { return failedCount; }

    @Override public void close() {
        if (released) return;
        released = true;
        foreground = false;
        audio.removeCallbacksAndMessages(null);
        audio.post(() -> {
            stopAll();
            if (pool != null) {
                pool.setOnLoadCompleteListener(null);
                pool.release();
                pool = null;
            }
            thread.quitSafely();
        });
    }

    private static float clamp(float value) {
        return Float.isNaN(value) ? 0f : Math.max(0f, Math.min(1f, value));
    }
}
