package sa302.domain.model;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class Inventory {
    private final int capacity = 16;
    private final List<InventorySlot> slots = new ArrayList<>();

    public Inventory() {
        for (int i = 0; i < capacity; i++) slots.add(new InventorySlot(i / 4, i % 4));
    }

    public Item findItem(int itemID) {
        for (InventorySlot s : slots)
            if (!s.isEmpty() && s.getItem().getItemID() == itemID) return s.getItem();
        return null;
    }

    public boolean hasFreeSlot() { return !findFreeSlots(1).isEmpty(); }

    List<InventorySlot> findFreeSlots(int needed) {
        List<InventorySlot> freeSlots = new ArrayList<>(needed);
        for (InventorySlot slot : slots) {
            if (freeSlots.size() == needed) {
                break;
            }
            if (slot.isEmpty()) {
                freeSlots.add(slot);
            }
        }
        return freeSlots;
    }

    void storeItem(Item item, List<InventorySlot> freeSlots) {
        for (InventorySlot slot : freeSlots) {
            slot.setItem(item);
        }
    }

    public boolean add(Item item) {
        List<InventorySlot> freeSlots = findFreeSlots(1);
        if (freeSlots.isEmpty()) {
            return false;
        }
        storeItem(item, freeSlots);
        return true;
    }

    public List<Item> getItems() {
        Set<Item> items = new LinkedHashSet<>();
        for (InventorySlot s : slots) if (!s.isEmpty()) items.add(s.getItem());
        return new ArrayList<>(items);
    }

    public int getCapacity() {
        return capacity;
    }

    public int getUsedSlotCount() {
        int occupied = 0;
        for (InventorySlot slot : slots) {
            if (!slot.isEmpty()) {
                occupied++;
            }
        }
        return occupied;
    }

    public Item getItemAtSlot(int index) {
        return slots.get(index).getItem();
    }
}
