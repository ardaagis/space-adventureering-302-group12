package sa302.domain.model;

public class Enemy extends Character {
    /** An Alien detects the hero within this many tiles (rounded-up Euclidean distance, CO12). */
    public static final int DETECTION_RANGE = 5;

    public enum AiState { ROAMING, CHASING }

    private final String kind;
    private AiState state;   // null until the first check, so the first state is printed too

    public Enemy(String kind, int hp, int str, int shield, int energy) {
        super(hp, str, shield, energy);
        this.kind = kind;
    }

    /**
     * Sequence diagram "manageEnemies": an Alien checks whether it can detect the hero.
     * Demo 1 only updates and prints the state; movement and attacks come later.
     */
    public void actIfDue(Tile ownTile, Hero hero, int at) {
        if (!"ALIEN".equals(kind) || ownTile == null || hero.getTile() == null) {
            return;
        }
        int dr = ownTile.getRow() - hero.getTile().getRow();
        int dc = ownTile.getColumn() - hero.getTile().getColumn();
        int distance = (int) Math.ceil(Math.sqrt(dr * dr + dc * dc));
        AiState next = distance <= DETECTION_RANGE ? AiState.CHASING : AiState.ROAMING;
        if (next != state) {
            state = next;
            System.out.printf("[%5.1fs] Alien at (%d,%d): %s (distance %d)%n",
                    at / 1000.0, ownTile.getRow(), ownTile.getColumn(),
                    state == AiState.CHASING ? "Chasing" : "Roaming", distance);
        }
    }

    public String getKind() { return kind; }
    public AiState getState() { return state == null ? AiState.ROAMING : state; }
}
