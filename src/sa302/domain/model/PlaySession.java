package sa302.domain.model;

/** Receives the system operations from GameController and coordinates the domain objects. */
public class PlaySession {
    private int elapsedTime;
    private boolean isPaused;
    private final Hero hero;
    private final Level level;

    public PlaySession(Level level, Hero hero) {
        this.level = level;
        this.hero = hero;
    }

    /** System operation move(direction), contract CO3. */
    public void move(Direction direction) {
        if (isPaused) return;
        Tile old = hero.getTile();
        Tile next = level.getNeighbor(old, direction);
        boolean free = next != null && next.isFree();
        if (free) {
            hero.moveTo(next);
        }
    }

    /** System operation equip(itemID), contract CO10. */
    public void equip(int itemID) {
        hero.equip(itemID);
    }

    public TakeSelection selectObject(int row, int column) {
        if (isPaused || row < 0 || column < 0 || row >= level.getRows() || column >= level.getColumns()) {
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
        if (isPaused) {
            return Result.ACTION_UNAVAILABLE;
        }
        Item item = level.findGroundItemInReach(objectID, hero.getTile());
        Action action = item == null ? null : item.getAction(name);
        return action == null ? Result.ACTION_UNAVAILABLE : action.execute(item, hero);
    }

    public record TakeSelection(Item item, int requiredSlots, boolean enabled) {}

    public void pause() { isPaused = true; }

    public Hero getHero() { return hero; }
    public Level getLevel() { return level; }
    public boolean isPaused() { return isPaused; }
    public int getElapsedTime() { return elapsedTime; }
}
