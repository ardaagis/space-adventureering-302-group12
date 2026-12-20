package sa302.domain.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class Enemy extends Character implements AlienBehavior {
    public static final int DETECTION_RANGE = 5;

    public enum AiState { ROAMING, CHASING }
    // 500 ms for now, until we define the movement rate of the Hero.
    static final int MOVE_INTERVAL_MILLIS = 500;

    private final String kind;
    private State alienState;
    private long nextActionAt = MOVE_INTERVAL_MILLIS;

    public Enemy(String kind, int hp, int str, int shield, int energy) {
        super(hp, str, shield, energy);
        this.kind = kind;
    }

    public String getKind() { return kind; }

    @Override
    public State getAlienState() { return alienState; }

    // Used by the current PlayScreen; both getters read the same Alien state.
    public AiState getState() {
        return alienState == State.CHASING ? AiState.CHASING : AiState.ROAMING;
    }

    // CO12: Update the Alien when it is time for its next action.
    public void actIfDue(Level lv, Hero hero, int at) {
        // Check if the Alien can act at this point in time.
        if (!"ALIEN".equalsIgnoreCase(String.valueOf(getKind()))
                || getHp() <= 0 || hero.getHp() <= 0 || at < nextActionAt) {
            return;
        }

        // Find the current positions of the Alien and the Hero.
        Tile current = lv.tileOf(this);
        Tile target = hero.getTile();
        if (current == null || target == null) {
            return;
        }

        nextActionAt = (long) at + MOVE_INTERVAL_MILLIS;
        // Calculate the Euclidean distance between them and round it up.
        int distance = (int) Math.ceil(Math.hypot(
                target.getRow() - current.getRow(), target.getColumn() - current.getColumn()));
        // The Alien can see the Hero from a distance of 5 grid cells or less.
        State nextState = distance <= DETECTION_RANGE ? State.CHASING : State.ROAMING;
        // Print the state only when it changes.
        if (alienState != nextState) {
            alienState = nextState;
            String label = alienState == State.CHASING ? "Chasing" : "Roaming";
            System.out.printf("Alien (%d,%d): %s. Hero (%d,%d), distance %d.%n",
                    current.getRow(), current.getColumn(), label,
                    target.getRow(), target.getColumn(), distance);
        }

        Tile destination = alienState == State.CHASING
                ? stepTowardHero(lv, current, target)
                : randomLegalStep(lv, current);
        // Update the occupied tiles if the Alien can make a move.
        if (destination != null) {
            current.removeOccupant();
            destination.setOccupant(this);
        }
    }

    private Tile randomLegalStep(Level lv, Tile current) {
        // During roaming, pick a random tile from the free neighboring tiles.
        List<Tile> legalSteps = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            Tile neighbor = lv.getNeighbor(current, direction);
            if (neighbor != null && neighbor.isFree()) {
                legalSteps.add(neighbor);
            }
        }
        if (legalSteps.isEmpty()) return null;
        return legalSteps.get(ThreadLocalRandom.current().nextInt(legalSteps.size()));
    }

    // Find a path towards the Hero by checking the closest tiles first (BFS).
    private Tile stepTowardHero(Level lv, Tile start, Tile target) {
        ArrayDeque<Tile> queue = new ArrayDeque<>();
        // Store the first step of each path since the Alien moves one tile at a time.
        Map<Tile, Tile> firstSteps = new HashMap<>();
        queue.add(start);
        firstSteps.put(start, start);

        while (!queue.isEmpty()) {
            Tile current = queue.removeFirst();
            for (Direction direction : Direction.values()) {
                Tile neighbor = lv.getNeighbor(current, direction);
                if (neighbor == target) {
                    // The Alien stops once it is next to the Hero.
                    return current == start ? null : firstSteps.get(current);
                }
                // Skip walls, occupied tiles and tiles that were already checked.
                if (neighbor == null || !neighbor.isFree() || firstSteps.containsKey(neighbor)) {
                    continue;
                }
                firstSteps.put(neighbor, current == start ? neighbor : firstSteps.get(current));
                queue.addLast(neighbor);
            }
        }
        return null;
    }
}
