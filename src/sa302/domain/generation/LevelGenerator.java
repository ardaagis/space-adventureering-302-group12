package sa302.domain.generation;

import sa302.domain.model.*;

/**
 * Builds a level for a new game (Start new game, contract CO1). Demo 1: fixed layout.
 * The outer ring has a few open floor tiles, so enemies can spawn on an empty edge tile (CO12).
 */
public class LevelGenerator {

    public Level generateLevel() {
        Level lv = new Level("Demo", new String[] {
                "#####..#####",
                "#..........#",
                "#..####.....",
                "......#....#",
                "#.....#..#.#",
                "#........#.#",
                "#..........#",
                "###..#######"
        });
        lv.addEnemy(new Enemy("ALIEN", 25, 4, 1, 50), lv.getTile(5, 7));
        TakeAction take = new TakeAction(lv);
        Item rifle = new Item(3, "Pulse Rifle", ItemKind.WEAPON, 6, 10, 0);
        rifle.offerAction(ActionName.TAKE, take);
        lv.placeGroundItem(rifle, lv.getTile(1, 4), lv.getTile(1, 5));

        Item cell = new Item(4, "Charge Cell", ItemKind.POWER_CELL, 0, 10, 0);
        cell.offerAction(ActionName.TAKE, take);
        lv.placeGroundItem(cell, lv.getTile(3, 2));

        // A key lies on the floor. Items do not block movement, so the hero can walk over it (CO3).
        Item key = new Item(5, "Key", ItemKind.KEY, 0, 0, 0);
        key.offerAction(ActionName.TAKE, take);
        lv.placeGroundItem(key, lv.getTile(5, 3));

        // A container that will hold the hidden target item (CO1).
        lv.addContainer(new Container());
        return lv;
    }

    public Item createTargetItem() {
        Item target = new Item(99, "Golden Chip", ItemKind.KEY, 0, 0, 0);
        target.setTarget(true);
        return target;
    }
}

