package sa302.domain.model;

/** PlaySession.outcome from the Phase I domain model: how the current run stands. */
public enum GameOutcome {
    /** The run is still going. */
    IN_PROGRESS,
    /** The Hero has the target item in the inventory. */
    VICTORY,
    /** The Hero's HP reached zero (contract CO12). */
    DEFEAT
}
