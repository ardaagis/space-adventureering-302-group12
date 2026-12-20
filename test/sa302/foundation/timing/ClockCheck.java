package sa302.foundation.timing;

import sa302.application.controllers.GameController;
import sa302.application.controllers.MapSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Real-time check of GameClock and its wiring to GameController (issue #2). It takes about 40
 * seconds because it has to wait for the 9 and 18 second ticks.
 *
 * <p>Run from the project folder (Windows; on other systems use ':' instead of ';'):
 * <pre>
 * javac -d out (all files under src)
 * javac -cp out -d out test/sa302/foundation/timing/ClockCheck.java
 * java -cp "out;src" sa302.foundation.timing.ClockCheck
 * </pre>
 * The program ends with exit code 0 when every check passes.
 */
public final class ClockCheck {
    private static final int TICKS_PER_SECOND = 1000 / GameClock.TICK_MILLIS;
    private static int failures;

    private ClockCheck() { }

    /** Remembers the wall-clock time and play time of every tick. */
    private static final class Recorder implements TickListener {
        private final long startNanos = System.nanoTime();
        private final List<long[]> ticks = Collections.synchronizedList(new ArrayList<>());

        @Override
        public void onTick(int playTime) {
            ticks.add(new long[] {(System.nanoTime() - startNanos) / 1_000_000L, playTime});
        }

        int count() {
            return ticks.size();
        }
    }

    private static void check(String name, boolean ok, String detail) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name + "  (" + detail + ")");
        if (!ok) {
            failures++;
        }
    }

    /** True if the tick count is within a small margin of the expected rate. */
    private static boolean nearRate(int ticks, double seconds) {
        double expected = seconds * TICKS_PER_SECOND;
        return ticks >= expected * 0.85 && ticks <= expected * 1.1;
    }

    private static void checkNineAndEighteenSeconds() throws InterruptedException {
        System.out.println("== Ticks at 9 s and 18 s (takes about 19 s)");
        Recorder recorder = new Recorder();
        GameClock clock = new GameClock(recorder);
        clock.start();
        Thread.sleep(18_800);
        clock.stop();

        long wallAt9 = -1;
        long wallAt18 = -1;
        long previous = -1;
        boolean monotonic = true;
        synchronized (recorder.ticks) {
            for (long[] tick : recorder.ticks) {
                if (wallAt9 < 0 && tick[1] >= 9000) {
                    wallAt9 = tick[0];
                }
                if (wallAt18 < 0 && tick[1] >= 18000) {
                    wallAt18 = tick[0];
                }
                monotonic &= tick[1] >= previous;
                previous = tick[1];
            }
        }
        check("playTime reaches 9000 near 9 s", Math.abs(wallAt9 - 9000) <= 300, "wall=" + wallAt9 + " ms");
        check("playTime reaches 18000 near 18 s", Math.abs(wallAt18 - 18000) <= 300, "wall=" + wallAt18 + " ms");
        check("play time never goes backwards", monotonic, recorder.count() + " ticks");
        check("about 10 ticks per second", nearRate(recorder.count(), 18.8), recorder.count() + " ticks in 18.8 s");
    }

    private static void checkNoDuplicateTimers() throws InterruptedException {
        System.out.println("== No duplicate timers in GameClock");
        Recorder recorder = new Recorder();
        GameClock clock = new GameClock(recorder);
        clock.start();
        clock.start();
        clock.start();
        Thread.sleep(2_000);
        check("start() called 3 times ticks once per interval", nearRate(recorder.count(), 2), recorder.count() + " ticks in 2 s");

        clock.stop();
        int atStop = recorder.count();
        int playTimeAtStop = clock.getPlayTime();
        Thread.sleep(2_000);
        check("no ticks after stop()", recorder.count() == atStop, "ticks=" + atStop);
        check("play time frozen while stopped", clock.getPlayTime() == playTimeAtStop, "playTime=" + playTimeAtStop);

        int beforeRestart = recorder.count();
        clock.start();
        Thread.sleep(1_000);
        check("restart keeps one timer", nearRate(recorder.count() - beforeRestart, 1), (recorder.count() - beforeRestart) + " ticks in 1 s");
        check("stopped time is not counted", Math.abs(clock.getPlayTime() - 3000) <= 300, "playTime=" + clock.getPlayTime() + " ms (expect about 3000)");

        clock.stop();
        for (int i = 0; i < 30; i++) {
            clock.start();
            clock.stop();
        }
        clock.start();
        int beforeCycles = recorder.count();
        Thread.sleep(2_000);
        check("30 quick stop/start cycles leave one timer", nearRate(recorder.count() - beforeCycles, 2), (recorder.count() - beforeCycles) + " ticks in 2 s");
        clock.stop();
    }

    private static void checkControllerWiring() throws InterruptedException {
        System.out.println("== GameController wiring");
        AtomicInteger ticks = new AtomicInteger();
        GameController controller = new GameController() {
            @Override
            public void onTick(int playTime) {
                ticks.incrementAndGet();
                super.onTick(playTime);
            }
        };
        controller.selectMapSource(MapSource.RANDOM);
        Thread.sleep(300);
        controller.selectMapSource(MapSource.RANDOM);
        Thread.sleep(100);
        int start = ticks.get();
        Thread.sleep(2_000);
        check("a second new game does not leave the first clock running", nearRate(ticks.get() - start, 2), (ticks.get() - start) + " ticks in 2 s");
        int elapsed = controller.getSession().getElapsedTime();
        check("elapsedTime follows the clock", elapsed >= 2000 && elapsed <= 2600, "elapsed=" + elapsed + " ms");

        controller.pause();
        int pausedTicks = ticks.get();
        int pausedElapsed = controller.getSession().getElapsedTime();
        Thread.sleep(1_500);
        check("no ticks reach the controller while paused", ticks.get() == pausedTicks, "ticks=" + pausedTicks);
        check("elapsedTime frozen while paused", controller.getSession().getElapsedTime() == pausedElapsed, "elapsed=" + pausedElapsed);

        controller.resume();
        controller.resume();
        int beforeResume = ticks.get();
        Thread.sleep(2_000);
        check("resume() called twice keeps one timer", nearRate(ticks.get() - beforeResume, 2), (ticks.get() - beforeResume) + " ticks in 2 s");
        int afterResume = controller.getSession().getElapsedTime();
        check("paused time excluded from elapsedTime", Math.abs(afterResume - (pausedElapsed + 2000)) <= 300, "elapsed=" + afterResume + " (expect about " + (pausedElapsed + 2000) + ")");
        controller.pause();
    }

    /** The session is paused from the domain side, as the container window will do (CO7, CO9). */
    private static void checkPauseFromDomain() throws InterruptedException {
        System.out.println("== Pause started inside the domain, clock keeps running");
        GameController controller = new GameController();
        controller.selectMapSource(MapSource.RANDOM);
        Thread.sleep(1_000);
        controller.getSession().pause();
        int pausedElapsed = controller.getSession().getElapsedTime();
        Thread.sleep(2_000);
        check("elapsedTime frozen although the clock ran", controller.getSession().getElapsedTime() == pausedElapsed, "elapsed=" + pausedElapsed);
        controller.getSession().resume();
        Thread.sleep(1_000);
        int elapsed = controller.getSession().getElapsedTime();
        check("paused time is not added after the domain resume", Math.abs(elapsed - (pausedElapsed + 1000)) <= 300, "elapsed=" + elapsed + " (expect about " + (pausedElapsed + 1000) + ")");
        controller.pause();
    }

    public static void main(String[] args) throws InterruptedException {
        checkNineAndEighteenSeconds();
        checkNoDuplicateTimers();
        checkControllerWiring();
        checkPauseFromDomain();
        System.out.println(failures == 0 ? "\nALL CHECKS PASSED" : "\n" + failures + " CHECK(S) FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
