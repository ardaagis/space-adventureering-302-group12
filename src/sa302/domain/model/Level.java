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
    private final List<Container> containers = new ArrayList<>();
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

    public Tile getTile(int row, int column) { return tiles[row][column]; }
    public int getRows() { return tiles.length; }
    public int getColumns() { return tiles[0].length; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    // ---- Demo 1 (Can): edge tiles for spawning, containers and the hidden target ----

    /** A tile on the outer ring of the grid (row 0, last row, column 0 or last column). */
    public boolean isEdgeTile(Tile t) {
        return t.getRow() == 0 || t.getColumn() == 0
                || t.getRow() == getRows() - 1 || t.getColumn() == getColumns() - 1;
    }

    /** All edge tiles that are free (no wall, no character) and have no ground item. */
    public List<Tile> findEmptyEdgeTiles() {
        List<Tile> result = new ArrayList<>();
        for (int r = 0; r < getRows(); r++) {
            for (int c = 0; c < getColumns(); c++) {
                Tile t = tiles[r][c];
                if (isEdgeTile(t) && t.isFree() && getGroundItemAt(t) == null) {
                    result.add(t);
                }
            }
        }
        return result;
    }

    /** Random empty edge tile for spawning an enemy (CO12), or null when none is free. */
    public Tile randomEmptyEdgeTile() {
        List<Tile> empty = findEmptyEdgeTiles();
        return empty.isEmpty() ? null : empty.get(random.nextInt(empty.size()));
    }

    public void addContainer(Container c) { containers.add(c); }

    /** Sequence diagram "selectMapSource": hides the target item in a random container (CO1). */
    public void hideTarget(Item target) {
        if (!containers.isEmpty()) {
            containers.get(random.nextInt(containers.size())).add(target);
        }
    }

    public List<Container> getContainers() { return List.copyOf(containers); }

    // ---- Demo 1: enemy spawning and Alien detection (CO12) ----

    public static final int MAX_ENEMIES = 6;

    /**
     * One spawn opportunity: 60% Alien, 30% Android, 10% nothing, at most six living enemies,
     * on a random empty edge tile. Returns the new enemy, or null when nothing was spawned.
     */
    public Enemy spawnEnemy(Hero hero, int at) {
        if (enemies.size() >= MAX_ENEMIES) {
            System.out.printf("[%5.1fs] Spawn skipped: %d enemies already%n", at / 1000.0, enemies.size());
            return null;
        }
        Tile tile = randomEmptyEdgeTile();
        if (tile == null) {
            System.out.printf("[%5.1fs] Spawn skipped: no empty edge tile%n", at / 1000.0);
            return null;
        }
        int roll = random.nextInt(100);
        Enemy enemy;
        if (roll < 60) {
            enemy = new Enemy("ALIEN", 25, 4, 1, 50);
        } else if (roll < 90) {
            enemy = new Enemy("ANDROID", 15, 4, 2, 50);
        } else {
            System.out.printf("[%5.1fs] Spawn roll: no enemy this time%n", at / 1000.0);
            return null;
        }
        addEnemy(enemy, tile);
        System.out.printf("[%5.1fs] %s spawned at (%d,%d), enemies: %d/%d%n", at / 1000.0,
                enemy.getKind(), tile.getRow(), tile.getColumn(), enemies.size(), MAX_ENEMIES);
        return enemy;
    }

    /** Lets every enemy act; in Demo 1 an Alien only updates its Chasing/Roaming state. */
    public void actEnemies(Hero hero, int at) {
        for (Enemy e : enemies) {
            e.actIfDue(findTileOf(e), hero, at);
        }
    }

    private Tile findTileOf(Character c) {
        for (Tile[] row : tiles) {
            for (Tile t : row) {
                if (t.getOccupant() == c) return t;
            }
        }
        return null;
    }

    public List<Enemy> getEnemies() { return List.copyOf(enemies); }
}
