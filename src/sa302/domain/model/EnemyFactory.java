package sa302.domain.model;

//creates enemies by kind.
public final class EnemyFactory {
    private EnemyFactory() {
    }

    public static Enemy createAlien() {
        return new Enemy("Alien", 25, 5, 1, 100); 
    }

    public static Enemy createAndroid() {
        return new Enemy("Android", 15, 3, 2, 100); 
    }
}