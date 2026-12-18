package sa302.domain.model;

import java.util.ArrayList;
import java.util.List;

public class Container {
    private boolean isLocked;
    private boolean isOpen;
    private final List<Item> items = new ArrayList<>();

    public void unlock() { isLocked = false; }
    public boolean isLocked() { return isLocked; }
    public boolean isOpen() { return isOpen; }

    /** Puts an item inside the container (Contains association). */
    public void add(Item item) { items.add(item); }

    public List<Item> getItems() { return List.copyOf(items); }
}
