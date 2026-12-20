package sa302.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.Test;
import sa302.domain.model.Level.SpawnOutcome;


class LevelSpawnTest {
    private static final int SIZE = 7;
    private static final int INTERVAL = Level.SPAWN_INTERVAL;

    private static Level openLevel() {
        String[] rows = new String[SIZE];
        Arrays.fill(rows, ".".repeat(SIZE));
        return new Level("test", rows, new Random(1));
    }



    //Checks the exact probability boundaries.
    @Test
    void rollBoundariesMapTo60_30_10() {
        assertEquals(SpawnOutcome.ALIEN, Level.classify(0.0));
        assertEquals(SpawnOutcome.ALIEN, Level.classify(0.5999));
        assertEquals(SpawnOutcome.ANDROID, Level.classify(0.6));
        assertEquals(SpawnOutcome.ANDROID, Level.classify(0.8999));
        assertEquals(SpawnOutcome.NO_SPAWN_ROLL, Level.classify(0.9));
        assertEquals(SpawnOutcome.NO_SPAWN_ROLL, Level.classify(0.9999));
    }


    //Runs 10000 random trials to check if the distribution is approximately 60/30/10.
    @Test
    void distributionIsRoughly60_30_10() {
        Random random = new Random(42);   
        int alien = 0;
        int android = 0;
        int none = 0;
        int n = 10_000;
        for (int i = 0; i < n; i++) {
            switch (Level.classify(random.nextDouble())) {
                case ALIEN -> alien++;
                case ANDROID -> android++;
                default -> none++;
            }
        }
        assertEquals(0.60, alien / (double) n, 0.02);
        assertEquals(0.30, android / (double) n, 0.02);
        assertEquals(0.10, none / (double) n, 0.02);
    }


    //Checks if the correct enemy type is created for each probability range.
    @Test
    void rollsCreateTheCorrectKind() {
        Level level = openLevel();
        assertEquals(SpawnOutcome.ALIEN, level.spawnEnemy(null, INTERVAL, 0.1));
        assertEquals(SpawnOutcome.ANDROID, level.spawnEnemy(null, 2 * INTERVAL, 0.7));
        assertEquals("Alien", level.getEnemies().get(0).getKind());
        assertEquals("Android", level.getEnemies().get(1).getKind());
    }

    
    //checks if the first spawning happens at 9 seconds, not earlier.
    @Test
    void firstSpawnIsDueAtNineSeconds() {
        Level level = openLevel();
        assertEquals(INTERVAL, level.nextEventTime());
        assertEquals(SpawnOutcome.NOT_DUE, level.spawnEnemy(null, INTERVAL - 1, 0.0));
        assertEquals(0, level.getEnemyCount());
    }


    //checks if the spawning happens once per 9-second interval.
    @Test
    void spawnOnlyWhenDue() {
        Level level = openLevel();
        assertEquals(SpawnOutcome.NOT_DUE, level.spawnEnemy(null, 8, 0.0));
        assertEquals(SpawnOutcome.ALIEN, level.spawnEnemy(null, 9, 0.0));
        assertEquals(SpawnOutcome.NOT_DUE, level.spawnEnemy(null, 10, 0.0)); // slot already used
        assertEquals(SpawnOutcome.ALIEN, level.spawnEnemy(null, 18, 0.0));
        assertEquals(2, level.getEnemyCount());
        assertEquals(27, level.nextEventTime());
    }

    
    //Checks what happens when the random roll falls into the 10% no-spawn probability.
    @Test
    void skippedRollAddsNothingAndUsesTheSlot() {
        Level level = openLevel();
        assertEquals(SpawnOutcome.NO_SPAWN_ROLL, level.spawnEnemy(null, INTERVAL, 0.95));
        assertEquals(0, level.getEnemyCount());
        assertEquals(SpawnOutcome.NOT_DUE, level.spawnEnemy(null, INTERVAL, 0.0)); // slot is gone
        assertEquals(SpawnOutcome.ALIEN, level.spawnEnemy(null, 2 * INTERVAL, 0.0));
    }


    //checks if the six enemy cap is applied.
    @Test
    void capStopsAtSixAndResumesAfterRemoval() {
        Level level = openLevel();
        for (int i = 1; i <= Level.MAX_ENEMIES; i++) {
            assertEquals(SpawnOutcome.ALIEN, level.spawnEnemy(null, i * INTERVAL, 0.0));
        }
        assertEquals(Level.MAX_ENEMIES, level.getEnemyCount());

        int at = (Level.MAX_ENEMIES + 1) * INTERVAL;
        assertEquals(SpawnOutcome.CAP_REACHED, level.spawnEnemy(null, at, 0.0));
        assertEquals(Level.MAX_ENEMIES, level.getEnemyCount());

        level.removeEnemy(level.getEnemies().get(0));
        assertEquals(Level.MAX_ENEMIES - 1, level.getEnemyCount());
        assertEquals(SpawnOutcome.ALIEN, level.spawnEnemy(null, at + INTERVAL, 0.0));
        assertEquals(Level.MAX_ENEMIES, level.getEnemyCount());
    }


    //checks if the enemies spawn on the map's edge tiles.
    @Test
    void enemiesSpawnOnEdgeTilesOnly() {
        Level level = openLevel();
        for (int i = 1; i <= Level.MAX_ENEMIES; i++) {
            level.spawnEnemy(null, i * INTERVAL, 0.0);
        }
        for (Enemy enemy : level.getEnemies()) {
            Tile tile = level.tileOf(enemy);
            assertNotNull(tile);
            assertTrue(tile.getRow() == 0 || tile.getRow() == SIZE - 1
                    || tile.getColumn() == 0 || tile.getColumn() == SIZE - 1);
        }
    }


    //checks if the case of no free edge tiles is handled safely.
    @Test
    void noFreeEdgeTileIsHandledSafely() {
        Level level = new Level("walled",
                new String[] {"#####", "#...#", "#...#", "#...#", "#####"}, new Random(1));
        assertEquals(SpawnOutcome.NO_FREE_EDGE, level.spawnEnemy(null, INTERVAL, 0.0));
        assertEquals(0, level.getEnemyCount());
    }


    //checks if removing an enemy frees its tile.
    @Test
    void removingAnEnemyFreesItsTile() {
        Level level = openLevel();
        level.spawnEnemy(null, INTERVAL, 0.0);
        Enemy enemy = level.getEnemies().get(0);
        Tile tile = level.tileOf(enemy);
        level.removeEnemy(enemy);
        assertNull(tile.getOccupant());
        assertTrue(tile.isFree());
    }
}