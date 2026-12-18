package sa302.ui.screens;

import sa302.application.controllers.GameController;
import sa302.application.controllers.GameViewState;
import sa302.application.controllers.MapSource;
import sa302.domain.model.AlienBehavior;
import sa302.domain.model.Enemy;
import sa302.domain.model.Level;

import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Changes only the reported behavior, keeping the Alien and displayed second fixed. */
public final class AlienIndicatorCheck {
    private static final class SimulatedAlien extends Enemy implements AlienBehavior {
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
            BufferedImage image = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            printAll(graphics);
            graphics.dispose();
            // Inspect just the first tile so the legend cannot satisfy the check.
            int top = getComponentAt(1, 1).getHeight();
            for (int y = top; y < top + 48; y++) {
                for (int x = 0; x < 48; x++) {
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

    private static void run() {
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

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(AlienIndicatorCheck::run);
    }
}
