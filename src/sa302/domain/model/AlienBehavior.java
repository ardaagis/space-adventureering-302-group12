package sa302.domain.model;

/** Read-only state reported by an Alien once its AI has made a decision. */
public interface AlienBehavior {
    enum State { CHASING, ROAMING }

    /** Returns null until the first decision. */
    State getAlienState();
}
