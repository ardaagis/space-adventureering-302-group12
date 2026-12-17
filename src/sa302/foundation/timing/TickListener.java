package sa302.foundation.timing;

/** Observer interface: implemented by the Application layer and called by {@link GameClock}. */
public interface TickListener {

    /**
     * Called on every clock tick.
     *
     * @param playTime elapsed active play time in milliseconds, paused time excluded
     */
    void onTick(int playTime);
}
