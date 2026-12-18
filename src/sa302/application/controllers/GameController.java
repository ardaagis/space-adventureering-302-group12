package sa302.application.controllers;

import sa302.domain.generation.LevelGenerator;
import sa302.domain.model.*;

import java.util.Random;

/** Application layer: receives the Game mode system operations from the UI. */
public class GameController {
    private PlaySession session;
    private final LevelGenerator generator = new LevelGenerator();
    private GameListener listener;
    private final Random random = new Random();

    public void setListener(GameListener listener) { this.listener = listener; }

    /** System operation selectMapSource(source), contract CO1 (RANDOM case). */
    public void selectMapSource(MapSource source) {
        Level lv = generator.generateLevel();
        // Initial stats from Start new game (CO1): HP = 100 + random(0, 30), STR = random(8, 15), SHIELD = 2.
        Hero h = new Hero(100 + random.nextInt(31), 8 + random.nextInt(8), 2, 100);
        h.getInventory().add(new Item(1, "Rusty Knife", ItemKind.WEAPON, 3, 0, 0));
        h.getInventory().add(new Item(2, "Space Armor", ItemKind.ARMOR, 0, 0, 3));
        session = new PlaySession(lv, h);
        lv.placeOnFreeTile(h);
        lv.hideTarget(generator.createTargetItem());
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
