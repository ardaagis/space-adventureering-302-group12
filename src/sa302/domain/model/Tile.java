package sa302.domain.model;

public class Tile {
    private final int row;
    private final int column;
    private final boolean wall;
    private Character occupant;

    public Tile(int row, int column, boolean wall) {
        this.row = row; this.column = column; this.wall = wall;
    }

    public boolean isFree() { return !wall && occupant == null; }

    public boolean isWithinOneTileOf(Tile center) {
        return center != null && Math.abs(row - center.row) <= 1
                && Math.abs(column - center.column) <= 1;
    }

    public void setOccupant(Character c) { occupant = c; }
    public void removeOccupant() { occupant = null; }

    public int getRow() { return row; }
    public int getColumn() { return column; }
    public boolean isWall() { return wall; }
    public Character getOccupant() { return occupant; }
}
