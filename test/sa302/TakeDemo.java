package sa302;

import sa302.application.controllers.GameController;
import sa302.domain.model.ActionName;
import sa302.ui.screens.PlayScreen;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** Repeatable demo fixtures using the real controller and PlayScreen, outside production sources. */
public final class TakeDemo {
    public static void main(String[] args) throws Exception {
        String mode = args.length == 0 ? "normal" : args[0];
        if (!mode.equals("normal") && !mode.equals("last-slot") && !mode.equals("full") && !mode.equals("screenshots")) {
            throw new IllegalArgumentException("Use normal, last-slot, full, or screenshots <directory>");
        }
        SwingUtilities.invokeAndWait(() -> {
            if (mode.equals("screenshots")) {
                try {
                    File directory = new File(args[1]);
                    directory.mkdirs();
                    GameController c = TakeCheck.setup(2);
                    snapshot(c, new File(directory, "take-before.png"));
                    c.performAction(TakeCheck.key(c).getItemID(), ActionName.TAKE);
                    snapshot(c, new File(directory, "take-after.png"));
                    snapshot(TakeCheck.setup(16), new File(directory, "take-full.png"));
                } catch (Exception e) { throw new RuntimeException(e); }
                return;
            }
            GameController c = TakeCheck.setup(mode.equals("full") ? 16 : mode.equals("last-slot") ? 15 : 2);
            PlayScreen screen = new PlayScreen(c);
            JFrame frame = new JFrame("CO5 TAKE demo - " + mode);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(screen);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            screen.requestFocusInWindow();
        });
    }

    private static void snapshot(GameController controller, File file) throws Exception {
        PlayScreen screen = new PlayScreen(controller);
        screen.setSize(screen.getPreferredSize());
        screen.doLayout();
        for (var child : screen.getComponents()) {
            if (child instanceof JPanel panel) panel.doLayout();
        }
        BufferedImage image = new BufferedImage(screen.getWidth(), screen.getHeight(), BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        screen.paint(graphics);
        graphics.dispose();
        ImageIO.write(image, "png", file);
    }
}
