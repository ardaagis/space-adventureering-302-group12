package sa302.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class PlaySessionReachTest {
    private static final int SIZE = 7;
    private static final int CENTER = 3;

    private Level level;
    private Hero hero;
    private PlaySession session;
    private int nextItemId = 1;


    private Hero createHero() {
        return new Hero(100, 10, 5, 100);
    }

    /** An item that has the TAKE action attached, with the given unique ID. */
    private Item createTakeableItem(int id) {
        Item item = new Item(id, "Test Item", ItemKind.POWER_CELL, 0, 10, 0);
        item.offerAction(ActionName.TAKE, new TakeAction(level));
    return item;
    }


    @BeforeEach
    void setUp() {
        String[] rows = new String[SIZE];
        Arrays.fill(rows, ".".repeat(SIZE));
        level = new Level("test", rows, new Random(1));
        hero = createHero();
        hero.placeOn(level.getTile(CENTER, CENTER));
        session = new PlaySession(level, hero);
    }

    private Item place(int row, int column) {
        Item item = createTakeableItem(nextItemId++);
        level.placeGroundItem(item, level.getTile(row, column));
        return item;
    }


    // checks if the hero can select objects on all nine nearby tiles.
    @Test
    void selectsAnItemOnEachOfTheNineTilesAroundTheHero() {
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                Item item = place(CENTER + dr, CENTER + dc);
                assertNotNull(session.selectObject(CENTER + dr, CENTER + dc),
                        "tile offset " + dr + "," + dc);
                level.removeGroundItem(item);
            }
        }
    }


    // checks if objects two tiles away cannot be selected.
    @Test
    void rejectsItemsExactlyTwoTilesAway() {
        for (int r = CENTER - 2; r <= CENTER + 2; r++) {
            for (int c = CENTER - 2; c <= CENTER + 2; c++) {
                if (Math.max(Math.abs(r - CENTER), Math.abs(c - CENTER)) != 2) {
                    continue;
                }
                Item item = place(r, c);
                assertNull(session.selectObject(r, c), "tile " + r + "," + c);
                level.removeGroundItem(item);
            }
        }
    }

    // checks if clicking outside the map doesn't cause errors or selections.
    @Test
    void rejectsOutOfBoundsClicks() {
        assertNull(session.selectObject(-1, 0));
        assertNull(session.selectObject(0, -1));
        assertNull(session.selectObject(SIZE, 0));
        assertNull(session.selectObject(0, SIZE));
    }


    //checks if interaction works correctly when the hero is in a corner.
    @Test
    void heroInCornerUsesOnlyTheTilesInsideTheMap() {
        hero.moveTo(level.getTile(0, 0));
        place(1, 1);
        place(2, 2);
        assertNotNull(session.selectObject(1, 1));
        assertNull(session.selectObject(2, 2));
        assertNull(session.selectObject(-1, -1));
    }


    //checks if empty tiles cannot be selected.
    @Test
    void emptyTileGivesNoSelection() {
        assertNull(session.selectObject(CENTER, CENTER + 1));
    }


    //checks if the player cannot select objects while paused.
    @Test
    void pausedSessionIgnoresClicks() {
        place(CENTER, CENTER + 1);
        session.pause();
        assertNull(session.selectObject(CENTER, CENTER + 1));
    }



    //checks if the hero can take an accessible item.
    @Test
    void takeSucceedsForAnItemInReach() {
        Item item = place(CENTER, CENTER + 1);
        assertEquals(Result.SUCCESS, session.performAction(item.getItemID(), ActionName.TAKE));
        assertNull(level.getGroundItemAt(level.getTile(CENTER, CENTER + 1)));
    }


    //checks if moving away before taking makes the action unavailable.
    @Test
    void takeFailsIfTheHeroMovedAwayAfterSelecting() {
        Item item = place(CENTER, CENTER + 1);
        assertNotNull(session.selectObject(CENTER, CENTER + 1));

        hero.moveTo(level.getTile(CENTER, 0));   // now 3 columns away

        assertEquals(Result.ACTION_UNAVAILABLE,
                session.performAction(item.getItemID(), ActionName.TAKE));
        assertSame(item, level.getGroundItemAt(level.getTile(CENTER, CENTER + 1)));
    }



    //checks if an invalid item ID cannot be used.
    @Test
    void takeWithUnknownIdIsUnavailable() {
        assertEquals(Result.ACTION_UNAVAILABLE, session.performAction(999, ActionName.TAKE));
    }


    //checks if actions cannot be performed while paused.
    @Test
    void pausedSessionRejectsActions() {
        Item item = place(CENTER, CENTER + 1);
        session.pause();
        assertEquals(Result.ACTION_UNAVAILABLE,
                session.performAction(item.getItemID(), ActionName.TAKE));
        assertSame(item, level.getGroundItemAt(level.getTile(CENTER, CENTER + 1)));
    }

}