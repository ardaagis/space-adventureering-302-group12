package sa302.domain.model;

public class Enemy extends Character implements AlienBehavior {
    private static final int DETECTION_RANGE = 5;
    // 500 ms for now, until we define the movement rate of the Hero.
    static final int MOVE_INTERVAL_MILLIS = 500;

    private final String kind;
    private State alienState;
    private long nextActionAt = MOVE_INTERVAL_MILLIS;

    public Enemy(String kind, int hp, int str, int shield, int energy) {
        super(hp, str, shield, energy);
        this.kind = kind;
    }

    public String getKind() { return kind; }

    @Override
    public State getAlienState() { return alienState; }

    // CO12: Update the Alien when it is time for its next action.
    public void actIfDue(Level lv, Hero hero, int at) {
        // Check if the Alien can act at this point in time.
        if (!"ALIEN".equalsIgnoreCase(String.valueOf(getKind()))
                || getHp() <= 0 || hero.getHp() <= 0 || at < nextActionAt) {
            return;
        }

        // Find the current positions of the Alien and the Hero.
        Tile current = lv.findEnemyTile(this);
        Tile target = hero.getTile();
        if (current == null || target == null) {
            return;
        }

        nextActionAt = (long) at + MOVE_INTERVAL_MILLIS;
        // Calculate the Euclidean distance between them and round it up.
        int distance = (int) Math.ceil(Math.hypot(
                target.getRow() - current.getRow(), target.getColumn() - current.getColumn()));
        // The Alien can see the Hero from a distance of 5 grid cells or less.
        State nextState = distance <= DETECTION_RANGE ? State.CHASING : State.ROAMING;
        // Print the state only when it changes.
        if (alienState != nextState) {
            alienState = nextState;
            String label = alienState == State.CHASING ? "Chasing" : "Roaming";
            System.out.printf("Alien (%d,%d): %s. Hero (%d,%d), distance %d.%n",
                    current.getRow(), current.getColumn(), label,
                    target.getRow(), target.getColumn(), distance);
        }
    }
}
