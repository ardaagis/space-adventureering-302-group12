package sa302.domain.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class Level {
    private String name;
    private final Tile[][] tiles;
    private final List<Enemy> enemies = new ArrayList<>();
    private final Map<Integer, GroundItem> groundItems = new LinkedHashMap<>();
    private final Random random = new Random();

    /** Each string is one row: '#' = wall, '.' = floor. */
    public Level(String name, String[] layout) {
        this.name = name;
        tiles = new Tile[layout.length][layout[0].length()];
        for (int r = 0; r < layout.length; r++)
            for (int c = 0; c < layout[r].length(); c++)
                tiles[r][c] = new Tile(r, c, layout[r].charAt(c) == '#');
    }

    /** Sequence diagram "move": the neighbouring tile, or null outside the map. */
    public Tile getNeighbor(Tile t, Direction d) {
        int r = t.getRow() + d.dRow, c = t.getColumn() + d.dCol;
        if (r < 0 || c < 0 || r >= tiles.length || c >= tiles[0].length) return null;
        return tiles[r][c];
    }

    /** Sequence diagram "selectMapSource". */
    public void placeOnFreeTile(Hero h) { h.placeOn(randomFreeTile()); }

    public Tile randomFreeTile() {
        while (true) {
            Tile t = tiles[random.nextInt(tiles.length)][random.nextInt(tiles[0].length)];
            if (t.isFree()) return t;
        }
    }

    public void addEnemy(Enemy e, Tile t) { enemies.add(e); t.setOccupant(e); }

    public void placeGroundItem(Item item, Tile... occupiedTiles) {
        List<Tile> footprint = List.of(occupiedTiles);
        if (footprint.isEmpty() || Set.copyOf(footprint).size() != footprint.size()
                || groundItems.containsKey(item.getItemID())) {
            throw new IllegalArgumentException("Ground items need a unique ID and distinct tiles");
        }
        for (Tile tile : footprint) {
            int row = tile.getRow(), column = tile.getColumn();
            if (row < 0 || column < 0 || row >= getRows() || column >= getColumns()
                    || tile != getTile(row, column) || tile.isWall() || getGroundItemAt(tile) != null) {
                throw new IllegalArgumentException("The ground item does not fit on this tile");
            }
        }
        groundItems.put(item.getItemID(), new GroundItem(item, footprint));
    }

    public List<GroundItem> getGroundItems() {
        return List.copyOf(groundItems.values());
    }

    Item getGroundItemAt(Tile tile) {
        for (GroundItem placement : groundItems.values()) {
            if (placement.tiles().contains(tile)) {
                return placement.item();
            }
        }
        return null;
    }

    Item findGroundItemInReach(int itemID, Tile heroTile) {
        GroundItem placement = groundItems.get(itemID);
        if (placement != null && placement.tiles().stream().anyMatch(tile -> tile.isWithinOneTileOf(heroTile))) {
            return placement.item();
        }
        return null;
    }

    int countOccupiedTiles(Item item) {
        GroundItem placement = groundItems.get(item.getItemID());
        return placement != null && placement.item() == item ? placement.tiles().size() : 0;
    }

    void removeGroundItem(Item item) {
        groundItems.remove(item.getItemID());
    }

    public record GroundItem(Item item, List<Tile> tiles) {
        public GroundItem {
            tiles = List.copyOf(tiles);
        }
    }

    // CO12: Give each enemy a chance to act at the current time.
    public void actEnemies(Hero hero, int at) {
        for (Enemy enemy : enemies) {
            enemy.actIfDue(this, hero, at);
        }
    }

    // Find the tile that the enemy is currently occupying.
    Tile findEnemyTile(Enemy enemy) {
        for (Tile[] row : tiles) {
            for (Tile tile : row) {
                if (tile.getOccupant() == enemy) {
                    return tile;
                }
            }
        }
        return null;
    }

    public Tile getTile(int row, int column) { return tiles[row][column]; }
    public int getRows() { return tiles.length; }
    public int getColumns() { return tiles[0].length; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
