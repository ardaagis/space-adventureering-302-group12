package sa302.application.controllers;

import sa302.domain.model.*;

import javax.swing.SwingUtilities;

/**
 * Checks winning and losing. Run with java -cp out sa302.application.controllers.GameOverCheck
 * after compiling src and test.
 *
 * <p>OPEN, SEARCH and attacks are not finished yet, so the target is placed on the ground for
 * TAKE, put straight into the inventory as a container would, and damage is applied directly.
 */
public final class GameOverCheck implements GameListener {
    private GameViewState latest;

    @Override
    public void onGameStateChanged(GameViewState state) { latest = state; }

    @Override
    public void onContainerOpened(Container container) {}

    @Override
    public void onSearchResult(Result result) {}

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
        System.out.println("PASS  " + description);
    }

    private GameController startGame() {
        GameController controller = new GameController();
        controller.selectMapSource(MapSource.RANDOM);
        controller.setListener(this);
        return controller;
    }

    /** A free floor tile next to the Hero that has no item on it. */
    private static Tile freeNeighbour(PlaySession session) {
        Level level = session.getLevel();
        for (Direction direction : Direction.values()) {
            Tile tile = level.getNeighbor(session.getHero().getTile(), direction);
            boolean hasItem = tile != null && level.getGroundItems().stream()
                    .anyMatch(placement -> placement.tiles().contains(tile));
            if (tile != null && tile.isFree() && !hasItem) {
                return tile;
            }
        }
        throw new AssertionError("The Hero has no free neighbouring tile");
    }

    private void victoryByTake() {
        GameController controller = startGame();
        PlaySession session = controller.getSession();
        Level level = session.getLevel();
        check(latest.outcome() == GameOutcome.IN_PROGRESS, "A new game is in progress");

        Item target = new Item(98, "Golden Chip", ItemKind.KEY, 0, 0, 0);
        target.setTarget(true);
        target.offerAction(ActionName.TAKE, new TakeAction(level));
        level.placeGroundItem(target, freeNeighbour(session));
        Item knife = session.getHero().getInventory().getItems().get(0);
        controller.equip(knife.getItemID());
        check(session.getOutcome() == GameOutcome.IN_PROGRESS, "Equipping gear does not end the game");

        controller.performAction(98, ActionName.TAKE);
        check(session.getOutcome() == GameOutcome.VICTORY && latest.outcome() == GameOutcome.VICTORY,
                "Taking the target item wins and the screen is told");

        Tile before = session.getHero().getTile();
        int time = session.getElapsedTime();
        for (Direction direction : Direction.values()) controller.move(direction);
        controller.onTick(time + 20_000);
        check(session.getHero().getTile() == before && session.getElapsedTime() == time,
                "After winning the Hero cannot move and time stops");
        controller.pause();
        check(!session.isPaused() && !latest.paused(), "Pause is ignored after the game ends");

        session.getHero().receiveDamage(10_000);
        check(session.updateOutcome() == GameOutcome.VICTORY, "A finished game keeps its outcome");
    }

    private void victoryFromContainer() {
        GameController controller = startGame();
        PlaySession session = controller.getSession();
        Item target = new Item(98, "Golden Chip", ItemKind.KEY, 0, 0, 0);
        target.setTarget(true);
        session.getHero().getInventory().add(target);
        check(session.updateOutcome() == GameOutcome.VICTORY,
                "A target moved into the inventory by another operation (OPEN, SEARCH) wins");
        controller.onTick(100);
        check(latest.outcome() == GameOutcome.VICTORY, "The next update shows the victory");

        Item ordinary = new Item(97, "Key", ItemKind.KEY, 0, 0, 0);
        GameController other = startGame();
        other.getSession().getHero().getInventory().add(ordinary);
        check(other.getSession().updateOutcome() == GameOutcome.IN_PROGRESS,
                "An ordinary item does not win");
    }

    private void defeat() {
        GameController controller = startGame();
        PlaySession session = controller.getSession();
        Hero hero = session.getHero();
        hero.receiveDamage(hero.getHp() - 1 + hero.getShield());
        controller.onTick(100);
        check(hero.getHp() == 1 && session.getOutcome() == GameOutcome.IN_PROGRESS,
                "The game goes on with 1 HP left");

        hero.receiveDamage(10_000);
        controller.onTick(200);
        check(hero.getHp() == 0 && session.getOutcome() == GameOutcome.DEFEAT
                && latest.outcome() == GameOutcome.DEFEAT, "Zero HP loses and the screen is told");

        int enemies = session.getLevel().getEnemyCount();
        controller.onTick(60_000);
        check(session.getElapsedTime() == 200 && session.getLevel().getEnemyCount() == enemies,
                "After losing no time passes and no enemies spawn");
        check(controller.selectObject(hero.getTile().getRow(), hero.getTile().getColumn()) == null,
                "After losing no item can be selected");
        controller.resume();
        check(!latest.paused() && session.getOutcome() == GameOutcome.DEFEAT,
                "Resume does not restart a lost game");
    }

    private void run() {
        victoryByTake();
        victoryFromContainer();
        defeat();
        System.out.println("ALL GAME OVER CHECKS PASSED");
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(new GameOverCheck()::run);
        System.exit(0);
    }
}
