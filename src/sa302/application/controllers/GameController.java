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

    public void setListener(GameListener listener) { this.listener = listener; }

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
    }

    /** Called by the GameClock on every tick (Observer, Design 1 Figure A). */
    @Override
    public void onTick(int playTime) { manageEnemies(playTime); }

    /** System operation manageEnemies(playTime), contract CO12. */
    public void manageEnemies(int playTime) {
        if (session != null) {
            session.manageEnemies(playTime);
            if (listener != null) {
                listener.onGameStateChanged();
            }
        }
    }

    /** Pauses the game and stops the clock so that play time does not advance. */
    public void pause() {
        if (session == null) {
            return;
        }
        session.pause();
        clock.stop();
    }

    /** Resumes a paused game; the clock continues from the play time it had reached. */
    public void resume() {
        if (session == null) {
            return;
        }
        session.resume();
        clock.start();
    }

    /** System operation move(direction), contract CO3. */
    public void move(Direction direction) { session.move(direction); }

    /** System operation equip(itemID), contract CO10. */
    public void equip(int itemID) { session.equip(itemID); }

    public PlaySession.TakeSelection selectObject(int row, int column) {
        return session == null ? null : session.selectObject(row, column);
    }

    public Result performAction(int objectID, ActionName action) {
        return session == null ? Result.ACTION_UNAVAILABLE : session.performAction(objectID, action);
    }

    public PlaySession getSession() { return session; }
}
