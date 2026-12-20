package sa302.application.controllers;

import sa302.domain.model.*;

import javax.swing.SwingUtilities;

/** Run with java -cp out:src sa302.application.controllers.ObserverCheck after compiling src and test. */
public final class ObserverCheck implements GameListener {
    private GameViewState latest;
    private int updates;

    @Override
    public void onGameStateChanged(GameViewState state) {
        latest = state;
        updates++;
    }

    @Override
    public void onContainerOpened(Container container) {}

    @Override
    public void onSearchResult(Result result) {}

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
        System.out.println("PASS  " + description);
    }

    // Run in one event dispatch so the real Swing timer cannot interleave with manual ticks.
    private void run() {
        GameController controller = new GameController();
        controller.selectMapSource(MapSource.RANDOM);
        try {
            PlaySession session = controller.getSession();
            Level level = session.getLevel();
            Hero hero = session.getHero();
            hero.moveTo(level.getTile(1, 1));
            controller.setListener(this);
            check(updates == 1 && latest.hero().row() == 1, "Initial snapshot on registration");

            GameViewState initial = latest;
            controller.move(Direction.UP);
            check(updates == 1, "Blocked movement does not redraw");
            controller.move(Direction.DOWN);
            check(updates == 2 && latest.hero().row() == 2
                    && latest.hero().energy() == initial.hero().energy() - Hero.MOVE_COST,
                    "Movement and energy arrive together");

            int shield = latest.hero().shield();
            controller.equipFirst(ItemKind.ARMOR);
            check(updates == 3 && latest.hero().shield() > shield, "Equipment updates SHIELD");
            controller.equipFirst(ItemKind.ARMOR);
            check(updates == 3, "Equipping the same armor twice does not redraw");

            PlaySession.TakeSelection selection = controller.selectObject(3, 2);
            check(selection != null && selection.enabled(), "Nearby Charge Cell is available");
            int itemId = selection.item().getItemID();
            Result result = controller.performAction(itemId, ActionName.TAKE);
            check(result == Result.SUCCESS && updates == 4
                    && latest.slots().size() == initial.slots().size() + 1
                    && latest.groundItems().size() == initial.groundItems().size() - 1,
                    "TAKE updates both inventory and map in one notification");
            controller.performAction(itemId, ActionName.TAKE);
            check(updates == 4, "Repeated TAKE does not duplicate the update");

            controller.onTick(100);
            check(updates == 4, "Unchanged displayed time does not redraw");
            level.addEnemy(new Enemy("ALIEN", 25, 4, 1, 50), level.getTile(1, 1));
            controller.onTick(200);
            check(updates == 5 && latest.cells().stream().anyMatch(cell ->
                    cell.row() == 1 && cell.column() == 1 && cell.enemyKind() != null),
                    "An enemy added between ticks appears before the next whole second");
            controller.onTick(1000);
            check(updates == 6 && latest.elapsedSeconds() == 1, "Elapsed time advances without input");

            controller.pause();
            GameViewState paused = latest;
            controller.move(Direction.RIGHT);
            controller.equipFirst(ItemKind.WEAPON);
            controller.onTick(2000);
            check(paused.paused() && updates == 7 && hero.getWeapon() == null
                    && hero.getTile().getColumn() == 1 && session.getElapsedTime() == 1000,
                    "Pause freezes movement, time and equipment");
            controller.resume();
            check(updates == 8 && !latest.paused(), "Resume is visible immediately");
            controller.setListener(null);
            controller.pause();
            check(updates == 8, "Closed screens receive no updates");
        } finally {
            controller.pause();
        }
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(new ObserverCheck()::run);
    }
}
