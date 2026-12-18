package sa302.application.controllers;

import sa302.domain.model.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Immutable data for one frame. No mutable game objects escape into the renderer. */
public record GameViewState(int rows, int columns, List<Cell> cells, List<GroundItem> groundItems,
                            HeroStats hero, int capacity, Map<Integer, ItemView> slots,
                            int elapsedSeconds, boolean paused) {
    public GameViewState {
        cells = List.copyOf(cells);
        groundItems = List.copyOf(groundItems);
        slots = Map.copyOf(slots);
    }

    public record Cell(int row, int column, boolean wall, boolean inReach, String enemyKind,
                       AlienBehavior.State alienState) {}
    public record HeroStats(int row, int column, int hp, int str, int shield, int energy,
                            String weapon, String armor) {}
    public record ItemView(int id, String name, ItemKind kind, int charge) {
        static ItemView from(Item item) {
            return new ItemView(item.getItemID(), item.getName(), item.getKind(), item.getCharge());
        }
    }
    public record GroundItem(ItemView item, int row, int column, int width) {}

    static GameViewState from(PlaySession session) {
        Hero hero = session.getHero();
        Tile position = hero.getTile();
        Level level = session.getLevel();
        List<Cell> cells = new ArrayList<>();
        for (int row = 0; row < level.getRows(); row++) {
            for (int col = 0; col < level.getColumns(); col++) {
                Tile tile = level.getTile(row, col);
                String enemyKind = null;
                AlienBehavior.State alienState = null;
                if (tile.getOccupant() instanceof Enemy enemy && enemy.getHp() > 0) {
                    enemyKind = enemy.getKind().toString();
                    if ("ALIEN".equalsIgnoreCase(enemyKind) && enemy instanceof AlienBehavior alien) {
                        alienState = alien.getAlienState();
                    }
                }
                cells.add(new Cell(row, col, tile.isWall(), tile.isWithinOneTileOf(position),
                        enemyKind, alienState));
            }
        }

        List<GroundItem> ground = new ArrayList<>();
        for (Level.GroundItem placement : level.getGroundItems()) {
            Tile first = placement.tiles().get(0);
            int column = first.getColumn();
            int width = 1;
            if (placement.tiles().size() == 2) {
                Tile second = placement.tiles().get(1);
                if (first.getRow() == second.getRow() && Math.abs(column - second.getColumn()) == 1) {
                    column = Math.min(column, second.getColumn());
                    width = 2;
                }
            }
            ground.add(new GroundItem(ItemView.from(placement.item()), first.getRow(), column, width));
        }

        Inventory inventory = hero.getInventory();
        Map<Integer, ItemView> slots = new HashMap<>();
        for (int index = 0; index < inventory.getCapacity(); index++) {
            Item item = inventory.getItemAtSlot(index);
            if (item != null) {
                slots.put(index, ItemView.from(item));
            }
        }
        HeroStats stats = new HeroStats(position.getRow(), position.getColumn(), hero.getHp(),
                hero.getStr(), hero.getShield(), hero.getEnergy(),
                hero.getWeapon() == null ? "-" : hero.getWeapon().getName(),
                hero.getArmor() == null ? "-" : hero.getArmor().getName());
        return new GameViewState(level.getRows(), level.getColumns(), cells, ground, stats,
                inventory.getCapacity(), slots, session.getElapsedTime() / 1000, session.isPaused());
    }
}
