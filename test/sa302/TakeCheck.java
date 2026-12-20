package sa302;

import sa302.application.controllers.*;
import sa302.domain.model.*;

/** CO5 regression checks; no test libraries required. Run with java -cp out:src sa302.TakeCheck. */
public final class TakeCheck {
    private static int checks;

    static GameController setup(int usedSlots) {
        GameController controller = new GameController();
        controller.selectMapSource(MapSource.RANDOM);
        // Keep fixtures deterministic and let the test process exit after the checks.
        controller.pause();
        controller.getSession().resume();
        Hero hero = controller.getSession().getHero();
        hero.moveTo(controller.getSession().getLevel().getTile(5, 2));
        while (hero.getInventory().getUsedSlotCount() < usedSlots) {
            int id = 1000 + hero.getInventory().getUsedSlotCount();
            hero.getInventory().add(new Item(id, "Demo Cell", ItemKind.POWER_CELL, 0, 1, 0));
        }
        return controller;
    }

    static Item key(GameController controller) {
        return controller.getSession().getLevel().getGroundItems().stream()
                .map(Level.GroundItem::item).filter(i -> i.getName().equals("Key"))
                .findFirst().orElseThrow();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }

    private static boolean onGround(GameController c, Item item) {
        return c.getSession().getLevel().getGroundItems().stream().anyMatch(p -> p.item() == item);
    }

    private static void successfulTake(int initialSlots) {
        GameController c = setup(initialSlots);
        Inventory inventory = c.getSession().getHero().getInventory();
        Item key = key(c);
        PlaySession.TakeSelection selected = c.selectObject(5, 3);
        check(selected != null && selected.item() == key && selected.enabled(), "Key offers TAKE");
        check(selected.requiredSlots() == 1, "Key needs exactly one slot");
        check(c.performAction(key.getItemID(), ActionName.TAKE) == Result.SUCCESS, "TAKE succeeds");
        check(inventory.getUsedSlotCount() == initialSlots + 1, "Exactly one new slot");
        check(inventory.getItemAtSlot(initialSlots) == key, "Next empty slot contains the same key");
        check(!onGround(c, key), "Key removed from map");
        check(c.selectObject(5, 3) == null, "Ground tile has no selectable item");
        for (int repeat = 0; repeat < 3; repeat++) {
            check(c.performAction(key.getItemID(), ActionName.TAKE) == Result.ACTION_UNAVAILABLE,
                    "Repeated TAKE rejected");
            check(inventory.getUsedSlotCount() == initialSlots + 1, "Repeated TAKE creates no duplicate");
        }
    }

    public static void main(String[] args) {
        Inventory empty = new Inventory();
        check(empty.getCapacity() == 16 && empty.getUsedSlotCount() == 0, "4x4 inventory starts empty");
        for (int i = 0; i < 16; i++) {
            check(empty.getItemAtSlot(i) == null, "All sixteen slots accessible and empty");
            check(empty.add(new Item(i, "Filler", ItemKind.KEY, 0, 0, 0)), "Each slot accepts an item");
        }
        check(!empty.hasFreeSlot(), "No space after sixteen items");
        check(!empty.add(new Item(100, "Overflow", ItemKind.KEY, 0, 0, 0)), "Seventeenth item rejected");
        check(empty.getUsedSlotCount() == 16, "Capacity remains sixteen");
        successfulTake(2);
        successfulTake(15);

        GameController full = setup(16);
        Item key = key(full);
        Inventory inventory = full.getSession().getHero().getInventory();
        Item[] before = new Item[16];
        for (int i = 0; i < 16; i++) before[i] = inventory.getItemAtSlot(i);
        check(!full.selectObject(5, 3).enabled(), "TAKE disabled when full");
        for (int repeat = 0; repeat < 3; repeat++) {
            check(full.performAction(key.getItemID(), ActionName.TAKE) == Result.INVENTORY_FULL,
                    "Full inventory rejects every TAKE request");
            check(onGround(full, key), "Full inventory leaves key on map");
            check(full.selectObject(5, 3).item() == key, "Same key remains selectable");
            check(inventory.findItem(key.getItemID()) == null, "Key not stored when full");
            for (int i = 0; i < 16; i++) check(before[i] == inventory.getItemAtSlot(i), "Existing slots unchanged");
        }

        GameController outOfReach = setup(2);
        Item distantKey = key(outOfReach);
        outOfReach.getSession().getHero().moveTo(outOfReach.getSession().getLevel().getTile(1, 1));
        check(outOfReach.selectObject(5, 3) == null, "Distant key cannot be selected");
        check(outOfReach.performAction(distantKey.getItemID(), ActionName.TAKE) == Result.ACTION_UNAVAILABLE,
                "Direct request cannot bypass interaction range");
        check(onGround(outOfReach, distantKey), "Distant key stays on map");
        GameController paused = setup(2);
        Item pausedKey = key(paused);
        paused.getSession().pause();
        check(paused.performAction(pausedKey.getItemID(), ActionName.TAKE) == Result.ACTION_UNAVAILABLE,
                "Paused session rejects TAKE");
        check(onGround(paused, pausedKey), "Paused key stays on map");
        System.out.println("PASS: " + checks + " CO5 checks (capacity, key pickup, repeated TAKE, full inventory, range, pause)");
    }
}
