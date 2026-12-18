package sa302.ui.screens;

import sa302.application.controllers.GameController;
import sa302.application.controllers.MapSource;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class MainMenuScreen extends JFrame {

    public MainMenuScreen() {
        super("Space Adventureering 302");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(30, 60, 30, 60));
        JLabel title = new JLabel("Space Adventureering 302", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        panel.add(title);

        JButton newGame = new JButton("New Game");
        JButton buildMode = new JButton("Build Mode");
        JButton exit = new JButton("Exit");
        panel.add(newGame);
        panel.add(buildMode);
        panel.add(exit);

        newGame.addActionListener(e -> startGame());
        buildMode.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "Build Mode will be added in the next phase.", "Build Mode", JOptionPane.INFORMATION_MESSAGE));
        exit.addActionListener(e -> System.exit(0));

        setContentPane(panel);
        pack();
        setLocationRelativeTo(null);
    }

    private void startGame() {
        GameController controller = new GameController();
        controller.selectMapSource(MapSource.RANDOM);
        PlayScreen screen = new PlayScreen(controller);
        JFrame game = new JFrame("Space Adventureering 302 - Game");
        game.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        game.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                controller.setListener(null);
                controller.pause();
            }
        });
        game.setContentPane(screen);
        game.pack();
        game.setLocationRelativeTo(null);
        game.setVisible(true);
        screen.requestFocusInWindow();
    }
}
