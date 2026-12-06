package sa302.domain.model;

import java.util.EnumMap;
import java.util.Map;

public class Item {
    private final int itemID;
    private final String name;
    private final ItemKind kind;
    private final int atk;
    private final int charge;
    private final int shieldBonus;
    private final Map<ActionName, Action> actions = new EnumMap<>(ActionName.class);
    private boolean isTarget;

    public Item(int itemID, String name, ItemKind kind, int atk, int charge, int shieldBonus) {
        this.itemID = itemID; this.name = name; this.kind = kind;
        this.atk = atk; this.charge = charge; this.shieldBonus = shieldBonus;
    }

    public int getItemID() { return itemID; }
    public String getName() { return name; }
    public ItemKind getKind() { return kind; }
    public int getAtk() { return atk; }
    public int getCharge() { return charge; }
    public int getShieldBonus() { return shieldBonus; }
    public boolean isTarget() { return isTarget; }
    public void setTarget(boolean target) { isTarget = target; }

    public void offerAction(ActionName name, Action action) {
        actions.put(name, action);
    }

    Action getAction(ActionName name) {
        return actions.get(name);
    }
}
