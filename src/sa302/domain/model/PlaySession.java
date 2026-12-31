package sa302.domain.model;

/** Receives the system operations from GameController and coordinates the domain objects. */
public class PlaySession {
    private int elapsedTime;
    private int lastPlayTime;
    private boolean isPaused;
    private GameOutcome outcome = GameOutcome.IN_PROGRESS;
    private final Hero hero;
    private final Level level;
    private static final int MILLIS_PER_SECOND = 1000;

    public PlaySession(Level level, Hero hero) {
        this.level = level;
        this.hero = hero;
    }

    /** System operation move(direction), contract CO3. */
    public void move(Direction direction) {
        if (!isActive()) return;
        Tile old = hero.getTile();
        Tile next = level.getNeighbor(old, direction);
        boolean free = next != null && next.isFree();
        if (free) {
            hero.moveTo(next);
        }
    }

    /** System operation equip(itemID), contract CO10. */
    public void equip(int itemID) {
        if (!isActive()) return;
        hero.equip(itemID);
    }

    public TakeSelection selectObject(int row, int column) {
        if (!isActive() || row < 0 || column < 0 || row >= level.getRows() || column >= level.getColumns()) {
            return null;
        }
        Tile tile = level.getTile(row, column);
        if (!tile.isWithinOneTileOf(hero.getTile())) {
            return null;
        }
        Item item = level.getGroundItemAt(tile);
        if (item == null || item.getAction(ActionName.TAKE) == null) {
            return null;
        }
        int needed = level.countOccupiedTiles(item);
        return new TakeSelection(item, needed, hero.getInventory().findFreeSlots(needed).size() == needed);
    }

    /** Executes an action offered by an item in the hero's interaction area. */
    public Result performAction(int objectID, ActionName name) {
        if (!isActive()) {
            return Result.ACTION_UNAVAILABLE;
        }
        Item item = level.findGroundItemInReach(objectID, hero.getTile());
        Action action = item == null ? null : item.getAction(name);
        Result result = action == null ? Result.ACTION_UNAVAILABLE : action.execute(item, hero);
        updateOutcome();
        return result;
    }

    public record TakeSelection(Item item, int requiredSlots, boolean enabled) {}

    /**
     * System operation manageEnemies(playTime), contract CO12.
     *
     * <p>The elapsed time only grows while the session is not paused, so it stays correct however
     * the pause was started. Nothing else is processed while paused or after the run has ended
     * (extension 1a). Every 9 seconds there is one spawn opportunity (Level.spawnEnemy), then
     * enemies check for due actions in milliseconds. If the Hero reaches zero HP, the outcome
     * becomes DEFEAT (extension 6a).
     */
    public void manageEnemies(int playTime) {
        int sinceLastTick = playTime - lastPlayTime;
        lastPlayTime = playTime;
        if (!isActive()) {
            return;
        }
        elapsedTime += sinceLastTick;
        int seconds = elapsedTime / MILLIS_PER_SECOND;
        if (hero.getHp() > 0) {
            Level.SpawnOutcome outcome = level.spawnEnemy(hero, seconds);
            if (outcome != Level.SpawnOutcome.NOT_DUE) {
                System.out.printf("[%3ds] Spawn: %s, enemies %d/%d%n", seconds, outcome,
                        level.getEnemyCount(), Level.MAX_ENEMIES);
            }
        }
        level.actEnemies(hero, elapsedTime);
        updateOutcome();
    }

    /**
     * Ends the run when a winning or losing condition holds: DEFEAT when the Hero's HP is zero,
     * VICTORY when the target item is in the Hero's inventory. Once the run has ended the outcome
     * does not change again. It runs on every clock tick and after performAction. An operation
     * that gives the Hero an item while the game is paused, such as taking from a container
     * window, may call it too so the result shows at once instead of after resuming.
     */
    public GameOutcome updateOutcome() {
        if (outcome != GameOutcome.IN_PROGRESS) {
            return outcome;
        }
        if (hero.getHp() <= 0) {
            outcome = GameOutcome.DEFEAT;
        } else if (hasTarget()) {
            outcome = GameOutcome.VICTORY;
        }
        return outcome;
    }

    private boolean hasTarget() {
        for (Item item : hero.getInventory().getItems()) {
            if (item.isTarget()) {
                return true;
            }
        }
        return false;
    }

    /** True while the Player can act and time advances: not paused and not ended. */
    private boolean isActive() {
        return !isPaused && outcome == GameOutcome.IN_PROGRESS;
    }

    public void pause() { isPaused = true; }

    /** Ends a pause; used by GameController and later by the container window (CO9). */
    public void resume() { isPaused = false; }

    public Hero getHero() { return hero; }
    public Level getLevel() { return level; }
    public boolean isPaused() { return isPaused; }
    public GameOutcome getOutcome() { return outcome; }
    public boolean isOver() { return outcome != GameOutcome.IN_PROGRESS; }
    public int getElapsedTime() { return elapsedTime; }
}
