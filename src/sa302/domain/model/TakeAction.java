package sa302.domain.model;

import java.util.List;

/** Moves one ground item to the hero's inventory (CO5). */
public final class TakeAction implements Action {
    private final Level level;

    public TakeAction(Level level) {
        this.level = level;
    }

    @Override
    public Result execute(Object target, Hero hero) {
        if (!(target instanceof Item item)) {
            return Result.ACTION_UNAVAILABLE;
        }
        int needed = level.countOccupiedTiles(item);
        if (needed == 0) {
            return Result.ACTION_UNAVAILABLE;
        }

        Inventory inventory = hero.getInventory();
        List<InventorySlot> freeSlots = inventory.findFreeSlots(needed);
        if (freeSlots.size() < needed) {
            return Result.INVENTORY_FULL;
        }

        level.removeGroundItem(item);
        inventory.storeItem(item, freeSlots);
        return Result.SUCCESS;
    }
}
