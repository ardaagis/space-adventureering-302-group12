package sa302.application.controllers;

import sa302.domain.generation.LevelGenerator;
import sa302.domain.model.*;
import sa302.foundation.timing.GameClock;
import sa302.foundation.timing.TickListener;

import java.util.Random;

/** Application layer: receives the Game mode system operations from the UI. */
public class GameController implements TickListener {
    private PlaySession session;
    private GameClock clock;
    private final LevelGenerator generator = new LevelGenerator();
    private GameListener listener;
    private final Random random = new Random();

    private GameViewState lastPublished;

    public void setListener(GameListener listener) {
        this.listener = listener;
        lastPublished = null;
        publishState();
    }

    // The clock ticks more often than the visible seconds change. Also compare the board
    // so a spawn or movement within the same second is visible immediately.
    private void publishState() {
        if (session == null) return;
        // Winning or losing ends the run: stop play time so the final state stays on screen.
        if (session.isOver() && clock != null) {
            clock.stop();
        }
        if (listener == null) return;
        GameViewState state = GameViewState.from(session);
        if (!state.equals(lastPublished)) {
            lastPublished = state;
            listener.onGameStateChanged(state);
        }
    }

    /** System operation selectMapSource(source), contract CO1 (RANDOM case). */
    public void selectMapSource(MapSource source) {
        if (clock != null) {
            clock.stop();
        }
        Level lv = generator.generateLevel();
        // Initial stats from Start new game (CO1): HP = 100 + random(0, 30), STR = random(8, 15), SHIELD = 2.
        Hero h = new Hero(100 + random.nextInt(31), 8 + random.nextInt(8), 2, 100);
        h.getInventory().add(new Item(1, "Rusty Knife", ItemKind.WEAPON, 3, 0, 0));
        h.getInventory().add(new Item(2, "Space Armor", ItemKind.ARMOR, 0, 0, 3));
        session = new PlaySession(lv, h);
        lv.placeOnFreeTile(h);
        lv.hideTarget(generator.createTargetItem());
        clock = new GameClock(this);
        clock.start();
        publishState();
    }

    /** Called by the GameClock on every tick (Observer, Design 1 Figure A). */
    @Override
    public void onTick(int playTime) { manageEnemies(playTime); }

    /** System operation manageEnemies(playTime), contract CO12. */
    public void manageEnemies(int playTime) {
        if (session != null) {
            session.manageEnemies(playTime);
            publishState();
        }
    }

    /** Pauses the game and stops the clock so that play time does not advance. */
    public void pause() {
        if (session == null || session.isOver()) {
            return;
        }
        session.pause();
        clock.stop();
        publishState();
    }

    /** Resumes a paused game; the clock continues from the play time it had reached. */
    public void resume() {
        if (session == null || session.isOver()) {
            return;
        }
        session.resume();
        clock.start();
        publishState();
    }

    /** System operation move(direction), contract CO3. */
    public void move(Direction direction) {
        session.move(direction);
        publishState();
    }

    /** System operation equip(itemID), contract CO10. */
    public void equip(int itemID) {
        session.equip(itemID);
        publishState();
    }

    public void equipFirst(ItemKind kind) {
        for (Item item : session.getHero().getInventory().getItems()) {
            if (item.getKind() == kind) {
                equip(item.getItemID());
                return;
            }
        }
    }

    public PlaySession.TakeSelection selectObject(int row, int column) {
        return session == null ? null : session.selectObject(row, column);
    }

    public Result performAction(int objectID, ActionName action) {
        if (session == null) return Result.ACTION_UNAVAILABLE;
        Result result = session.performAction(objectID, action);
        if (result == Result.SUCCESS) publishState();
        return result;
    }

    public PlaySession getSession() { return session; }
}
