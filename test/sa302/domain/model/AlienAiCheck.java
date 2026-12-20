package sa302.domain.model;

// Check the Alien state changes using game time in milliseconds.
public final class AlienAiCheck {
    private static final int STEP = Enemy.MOVE_INTERVAL_MILLIS;

    public static void main(String[] args) {
        checkTransitions();
        checkStraightBoundary();
        checkBlockedTiles();
        checkDetour();
        checkAdjacentAndDead();
        checkSessionClockIntegration();
        System.out.println("ALL ALIEN AI CHECKS PASSED");
    }

    private static void checkTransitions() {
        Level level = new Level("Detection", new String[] {
                "............", "............", "............", "............",
                "............", "............", "............", "............",
                "............", "............", "............", "............"
        });
        Enemy alien = alien();
        level.addEnemy(alien, level.getTile(3, 3));
        Hero hero = hero();
        hero.placeOn(level.getTile(7, 7)); // ceil(sqrt(4*4 + 4*4)) = 6

        // The Alien should wait until its first action is due.
        level.actEnemies(hero, STEP - 1);
        check(alien.getAlienState() == null && level.tileOf(alien) == level.getTile(3, 3),
                "No action before the first due time");

        Tile start = level.tileOf(alien);
        level.actEnemies(hero, STEP);
        Tile roamed = level.tileOf(alien);
        check(alien.getAlienState() == AlienBehavior.State.ROAMING && oneStep(start, roamed),
                "Diagonal (4,4) rounds to 6: Roaming takes one step");
        level.actEnemies(hero, STEP);
        level.actEnemies(hero, STEP + 100);
        check(level.tileOf(alien) == roamed, "Duplicate and early ticks do not move the Alien");

        // Place the Hero exactly 5 cells away from the new Alien position.
        hero.moveTo(level.getTile(roamed.getRow() + 3, roamed.getColumn() + 4));
        Tile target = hero.getTile(); // ceil(sqrt(3*3 + 4*4)) = 5
        level.actEnemies(hero, 2 * STEP);
        Tile chased = level.tileOf(alien);
        check(alien.getAlienState() == AlienBehavior.State.CHASING && oneStep(roamed, chased)
                        && distance(chased, target) < distance(roamed, target),
                "Diagonal (3,4) is exactly 5: Roaming changes to Chasing");

        // Move the Hero out of detection range again.
        hero.moveTo(level.getTile(chased.getRow() + 4, chased.getColumn() + 4));
        level.actEnemies(hero, 3 * STEP);
        check(alien.getAlienState() == AlienBehavior.State.ROAMING
                        && oneStep(chased, level.tileOf(alien)),
                "Moving beyond 5 changes Chasing back to Roaming");
    }

    private static void checkStraightBoundary() {
        Level level = new Level("Boundary", new String[] {"........."});
        Enemy alien = alien();
        level.addEnemy(alien, level.getTile(0, 1));
        Hero hero = hero();
        hero.placeOn(level.getTile(0, 6));
        level.actEnemies(hero, STEP);
        check(alien.getAlienState() == AlienBehavior.State.CHASING
                        && level.tileOf(alien) == level.getTile(0, 2),
                "Straight-line distance 5 is Chasing");

        hero.moveTo(level.getTile(0, 8));
        level.actEnemies(hero, 2 * STEP);
        Tile position = level.tileOf(alien);
        check(alien.getAlienState() == AlienBehavior.State.ROAMING
                        && oneStep(level.getTile(0, 2), position),
                "Straight-line distance 6 is Roaming");
    }

    // The wall and the Android leave the Alien with no legal step.
    private static void checkBlockedTiles() {
        Level level = new Level("Blocked", new String[] {"#####", "#...#", "#####"});
        Enemy alien = alien();
        Enemy android = new Enemy("ANDROID", 15, 0, 2, 50);
        Tile start = level.getTile(1, 1);
        level.addEnemy(alien, start);
        level.addEnemy(android, level.getTile(1, 2));
        Hero hero = hero();
        hero.placeOn(level.getTile(1, 3));
        level.actEnemies(hero, STEP);
        check(alien.getAlienState() == AlienBehavior.State.CHASING && level.tileOf(alien) == start,
                "Walls and an occupied tile stop movement");
        check(android.getAlienState() == null && level.tileOf(android) == level.getTile(1, 2),
                "Android does not run Alien AI");
    }

    // Check that the Alien can go around a wall while chasing the Hero.
    private static void checkDetour() {
        Level level = new Level("Detour", new String[] {".....", ".#...", "....."});
        Enemy alien = alien();
        Tile start = level.getTile(1, 0);
        level.addEnemy(alien, start);
        Hero hero = hero();
        hero.placeOn(level.getTile(1, 3));
        level.actEnemies(hero, STEP);
        Tile next = level.tileOf(alien);
        check(oneStep(start, next) && !next.isWall() && start.getOccupant() == null
                        && next.getOccupant() == alien && hero.getTile().getOccupant() == hero,
                "Chasing can take a legal detour around a wall");
    }

    private static void checkAdjacentAndDead() {
        Level level = new Level("Adjacent", new String[] {"..."});
        Enemy alien = alien();
        Tile start = level.getTile(0, 0);
        level.addEnemy(alien, start);
        Hero hero = hero();
        hero.placeOn(level.getTile(0, 1));
        level.actEnemies(hero, STEP);
        check(alien.getAlienState() == AlienBehavior.State.CHASING && level.tileOf(alien) == start
                        && hero.getTile().getOccupant() == hero,
                "Adjacent Alien stays on its own tile");
        alien.receiveDamage(100);
        hero.moveTo(level.getTile(0, 2));
        level.actEnemies(hero, 2 * STEP);
        check(level.tileOf(alien) == start, "Dead Alien does not move");
    }

    // Check that PlaySession forwards milliseconds to the Alien and excludes paused time.
    private static void checkSessionClockIntegration() {
        Level level = new Level("Clock integration", new String[] {"........."});
        Enemy alien = alien();
        level.addEnemy(alien, level.getTile(0, 1));
        Hero hero = hero();
        hero.placeOn(level.getTile(0, 6));
        PlaySession session = new PlaySession(level, hero);

        session.manageEnemies(STEP - 1);
        check(alien.getAlienState() == null && level.tileOf(alien) == level.getTile(0, 1),
                "Session clock does not move the Alien before 500 ms");
        session.manageEnemies(STEP);
        check(alien.getAlienState() == AlienBehavior.State.CHASING
                        && alien.getState() == Enemy.AiState.CHASING
                        && level.tileOf(alien) == level.getTile(0, 2),
                "Session clock passes milliseconds and the UI sees the Chasing state");

        session.pause();
        session.manageEnemies(3 * STEP);
        session.resume();
        session.manageEnemies(4 * STEP - 1);
        check(level.tileOf(alien) == level.getTile(0, 2),
                "Paused time does not advance Alien movement");
        session.manageEnemies(4 * STEP);
        check(session.getElapsedTime() == 2 * STEP && level.tileOf(alien) == level.getTile(0, 3),
                "Alien takes the next step after another 500 active milliseconds");
    }

    private static Enemy alien() { return new Enemy("ALIEN", 25, 4, 1, 50); }
    private static Hero hero() { return new Hero(100, 10, 2, 100); }

    private static boolean oneStep(Tile from, Tile to) {
        return to != null && Math.abs(from.getRow() - to.getRow())
                + Math.abs(from.getColumn() - to.getColumn()) == 1;
    }

    private static double distance(Tile a, Tile b) {
        return Math.hypot(a.getRow() - b.getRow(), a.getColumn() - b.getColumn());
    }

    private static void check(boolean ok, String description) {
        if (!ok) throw new AssertionError(description);
        System.out.println("PASS  " + description);
    }
}
