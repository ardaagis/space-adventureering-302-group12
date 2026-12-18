package sa302.foundation.timing;

import javax.swing.Timer;

/**
 * Foundation layer: a low-level game timer (Design 1, Section 1). It counts active play time and
 * notifies one {@link TickListener} on every tick.
 *
 * <p>Ticks are delivered on the Swing event thread, the same thread that handles key presses, so
 * the game state is only ever changed from one thread. Time that passes while the clock is
 * stopped is not counted, so pausing the game does not advance play time.
 */
public final class GameClock {
    /** Time between two ticks in milliseconds. */
    public static final int TICK_MILLIS = 100;

    private final TickListener listener;
    private final Timer timer;
    private long playNanos;
    private long lastTickNanos;

    public GameClock(TickListener listener) {
        this.listener = listener;
        this.timer = new Timer(TICK_MILLIS, event -> tick());
    }

    /** Starts or resumes the clock. Does nothing if it is already running. */
    public void start() {
        if (timer.isRunning()) {
            return;
        }
        lastTickNanos = System.nanoTime();
        timer.start();
    }

    /** Stops the clock. The play time reached so far is kept. */
    public void stop() {
        timer.stop();
    }

    public boolean isRunning() {
        return timer.isRunning();
    }

    /** Elapsed active play time in milliseconds. */
    public int getPlayTime() {
        return (int) (playNanos / 1_000_000L);
    }

    private void tick() {
        if (!timer.isRunning()) {
            return;
        }
        long now = System.nanoTime();
        playNanos += now - lastTickNanos;
        lastTickNanos = now;
        listener.onTick(getPlayTime());
    }
}
