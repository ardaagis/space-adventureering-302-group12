package sa302.domain.generation;

import sa302.domain.model.*;

/** Builds a level for a new game (Start new game, contract CO1). Phase I demo: fixed layout. */
public class LevelGenerator {

    public Level generateLevel() {
        Level lv = new Level("Demo", new String[] {
            "############",
            "#..........#",
            "#..####....#",
            "#.....#....#",
            "#.....#..#.#",
            "#........#.#",
            "#..........#",
            "############"
        });
        lv.addEnemy(new Enemy("ALIEN", 25, 4, 1, 50), lv.getTile(5, 7));
        TakeAction take = new TakeAction(lv);
        Item rifle = new Item(3, "Pulse Rifle", ItemKind.WEAPON, 6, 10, 0);
        rifle.offerAction(ActionName.TAKE, take);
        lv.placeGroundItem(rifle, lv.getTile(1, 4), lv.getTile(1, 5));

        Item cell = new Item(4, "Charge Cell", ItemKind.POWER_CELL, 0, 10, 0);
        cell.offerAction(ActionName.TAKE, take);
        lv.placeGroundItem(cell, lv.getTile(3, 2));
        return lv;
    }

    public Item createTargetItem() {
        Item target = new Item(99, "Golden Chip", ItemKind.KEY, 0, 0, 0);
        target.setTarget(true);
        return target;
    }
}
