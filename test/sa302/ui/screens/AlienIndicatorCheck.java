package sa302.ui.screens;

import sa302.application.controllers.GameController;
import sa302.application.controllers.GameViewState;
import sa302.application.controllers.MapSource;
import sa302.domain.model.ActionName;
import sa302.domain.model.AlienBehavior;
import sa302.domain.model.Item;
import sa302.domain.model.ItemKind;
import sa302.domain.model.Result;
import sa302.domain.model.TakeAction;
import sa302.domain.model.Direction;
import sa302.domain.model.Enemy;
import sa302.domain.model.Level;
import sa302.domain.model.PlaySession;
import sa302.domain.model.Tile;

import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Checks both isolated marker changes and the live session-to-screen path. */
public final class AlienIndicatorCheck {
    private static final class SimulatedAlien extends Enemy {
        private State state;

        SimulatedAlien() {
            super("ALIEN", 25, 4, 1, 50);
        }

        @Override
        public State getAlienState() { return state; }
    }

    private static final class Screen extends PlayScreen {
        private int updates;

        Screen(GameController controller) {
            super(controller);
            setSize(getPreferredSize());
            doLayout();
        }

        @Override
        public void onGameStateChanged(GameViewState state) {
            updates++;
            super.onGameStateChanged(state);
        }

        boolean hasMarker(int rgb) {
            return hasMarker(0, 0, rgb);
        }

        boolean hasMarker(int row, int column, int rgb) {
            return hasColor(column * 48, row * 48, 48, rgb);
        }

        boolean hasColor(int left, int yOffset, int size, int rgb) {
            BufferedImage image = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            printAll(graphics);
            graphics.dispose();
            // Inspect only the requested area so the legend cannot satisfy the check.
            int top = getComponentAt(1, 1).getHeight() + yOffset;
            for (int y = top; y < top + size; y++) {
                for (int x = left; x < left + size; x++) {
                    if ((image.getRGB(x, y) & 0xffffff) == rgb) return true;
                }
            }
            return false;
        }
    }

    private static void check(boolean ok, String description) {
        if (!ok) throw new AssertionError(description);
        System.out.println("PASS  " + description);
    }

    private static void checkIsolatedMarkers() {
        GameController controller = new GameController();
        controller.selectMapSource(MapSource.RANDOM);
        try {
            Level level = controller.getSession().getLevel();
            SimulatedAlien alien = new SimulatedAlien();
            level.addEnemy(alien, level.getTile(0, 0));
            Screen screen = new Screen(controller);
            int red = 0xff6969;
            int yellow = 0xffd559;
            check(!screen.hasMarker(red) && !screen.hasMarker(yellow), "No state before the first decision");

            alien.state = AlienBehavior.State.ROAMING;
            controller.onTick(100);
            check(screen.hasMarker(yellow), "Roaming appears at the top edge");
            int previous = screen.updates;
            alien.state = AlienBehavior.State.CHASING;
            controller.onTick(200);
            check(screen.updates == previous + 1 && screen.hasMarker(red) && !screen.hasMarker(yellow),
                    "A state change alone updates the marker");
            controller.onTick(300);
            check(screen.updates == previous + 1, "Repeated state does not redraw");
            alien.state = AlienBehavior.State.ROAMING;
            controller.onTick(400);
            check(screen.hasMarker(yellow) && !screen.hasMarker(red), "Roaming replaces Chasing");
            alien.receiveDamage(100);
            controller.onTick(500);
            check(!screen.hasMarker(yellow), "The marker disappears when the Alien dies");
        } finally {
            controller.pause();
        }
    }

    private static void checkLiveAlien() {
        GameController controller = new GameController();
        controller.selectMapSource(MapSource.RANDOM);
        try {
            PlaySession session = controller.getSession();
            Level level = session.getLevel();
            session.getHero().moveTo(level.getTile(5, 5));
            Enemy alien = (Enemy) level.getTile(5, 7).getOccupant();
            Screen screen = new Screen(controller);
            controller.onTick(500);
            check(level.getTile(5, 6).getOccupant() == alien && screen.hasMarker(5, 6, 0xff6969),
                    "The first decision moves the Alien and shows Chasing without input");

            session.getHero().moveTo(level.getTile(1, 1));
            controller.pause();
            controller.onTick(2500);
            controller.resume();
            controller.onTick(2999);
            check(session.getElapsedTime() == 999 && level.getTile(5, 6).getOccupant() == alien
                    && screen.hasMarker(5, 6, 0xff6969), "Paused time cannot trigger another decision");

            controller.onTick(3000);
            Tile previous = level.getTile(5, 6);
            boolean markerFollowed = false;
            for (Direction direction : Direction.values()) {
                Tile next = level.getNeighbor(previous, direction);
                if (next != null && next.getOccupant() == alien) {
                    markerFollowed = screen.hasMarker(next.getRow(), next.getColumn(), 0xffd559);
                }
            }
            check(previous.isFree() && markerFollowed,
                    "At one active second the Alien roams and the yellow marker follows it");
        } finally {
            controller.pause();
        }
    }

    private static void checkMixedBoard() {
        GameController controller = new GameController();
        controller.selectMapSource(MapSource.RANDOM);
        try {
            PlaySession session = controller.getSession();
            Level level = session.getLevel();
            session.getHero().moveTo(level.getTile(1, 1));
            Screen screen = new Screen(controller);
            Item key = new Item(42, "Key", ItemKind.KEY, 0, 0, 0);
            key.offerAction(ActionName.TAKE, new TakeAction(level));
            level.placeGroundItem(key, level.getTile(1, 2));
            for (int col = 4; col <= 8; col++) {
                String kind = col % 2 == 0 ? "ANDROID" : "ALIEN";
                level.addEnemy(new Enemy(kind, 15, 0, 2, 50), level.getTile(1, col));
            }
            controller.onTick(100);
            check(screen.hasMarker(1, 2, 0xffc545), "Ground key is visible");
            check(screen.hasMarker(5, 7, 0x447733), "Starting Alien stays visible");
            for (int col = 4; col <= 8; col++) {
                int color = col % 2 == 0 ? 0xa47d5b : 0x447733;
                check(screen.hasMarker(1, col, color), "Correct enemy sprite at column " + col);
            }
            check(controller.performAction(42, ActionName.TAKE) == Result.SUCCESS
                    && !screen.hasMarker(1, 2, 0xffc545)
                    && screen.hasColor(level.getColumns() * 48 + 16, 114, 117, 0xffc545),
                    "TAKE moves the key icon from the board to the inventory");
        } finally {
            controller.pause();
        }
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(AlienIndicatorCheck::checkIsolatedMarkers);
        SwingUtilities.invokeAndWait(AlienIndicatorCheck::checkLiveAlien);
        SwingUtilities.invokeAndWait(AlienIndicatorCheck::checkMixedBoard);
    }
}
