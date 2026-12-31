package sa302.ui.screens;

import sa302.application.controllers.GameController;
import sa302.application.controllers.GameListener;
import sa302.application.controllers.GameViewState;
import sa302.application.controllers.GameViewState.ItemView;
import sa302.domain.model.ActionName;
import sa302.domain.model.AlienBehavior;
import sa302.domain.model.Container;
import sa302.domain.model.Direction;
import sa302.domain.model.GameOutcome;
import sa302.domain.model.ItemKind;
import sa302.domain.model.PlaySession;
import sa302.domain.model.Result;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.HashSet;
import java.util.Set;

/** UI layer: draws the game and forwards key presses to GameController. No game rules here. */
public class PlayScreen extends JPanel implements GameListener {
    private static final int CELL = 48;
    private static final int SLOT_SIZE = 27;
    private static final int SLOT_STEP = 30;
    private static final Color CHASING = new Color(255, 105, 105);
    private static final Color ROAMING = new Color(255, 213, 89);
    private static final Color MARKER_INK = new Color(19, 21, 31);
    private final GameController controller;
    private GameViewState state;
    private final JLabel message = new JLabel(" ");
    private final JPanel status = new JPanel();
    private final JLabel health = statLabel(new Color(255, 152, 151));
    private final JLabel energy = statLabel(new Color(243, 208, 118));
    private final JLabel shield = statLabel(new Color(144, 204, 255));
    private final JLabel strength = statLabel(Color.WHITE);
    private final JLabel elapsed = new JLabel("00:00");
    private final JButton pause = new JButton("Pause");

    private final Image floor = sprite("walls.png", 5, 4);
    private final Image wall = sprite("walls.png", 1, 8);
    private final Image heroImg = sprite("enemies.png", 1, 2);
    private final Image alienImg = sprite("enemies.png", 8, 2);
    private final Image androidImg = sprite("enemies.png", 5, 4);
    private final Image rifleImg = image("take-rifle.png");
    private final Image powerCellImg = image("take-cell.png");

    public PlayScreen(GameController controller) {
        this.controller = controller;
        setLayout(new BorderLayout());
        message.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        message.setForeground(new Color(180, 180, 200));
        add(message, BorderLayout.SOUTH);
        status.setLayout(new BoxLayout(status, BoxLayout.X_AXIS));
        status.setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 12));
        status.setBackground(new Color(31, 33, 46));
        for (JLabel stat : new JLabel[] {health, energy, shield, strength}) {
            status.add(stat);
            status.add(Box.createHorizontalStrut(24));
        }
        status.add(Box.createHorizontalGlue());
        elapsed.setForeground(Color.WHITE);
        elapsed.setFont(new Font(Font.MONOSPACED, Font.BOLD, 16));
        pause.setFocusable(false);
        pause.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        pause.setForeground(new Color(167, 234, 212));
        pause.setContentAreaFilled(false);
        pause.setBorder(BorderFactory.createLineBorder(new Color(75, 140, 130)));
        pause.setPreferredSize(new Dimension(92, 30));
        pause.setMaximumSize(pause.getPreferredSize());
        pause.addActionListener(event -> {
            if (state.paused()) {
                controller.resume();
            } else {
                controller.pause();
            }
            requestFocusInWindow();
        });
        status.add(elapsed);
        status.add(Box.createHorizontalStrut(16));
        status.add(pause);
        add(status, BorderLayout.NORTH);
        setBackground(new Color(25, 25, 35));
        setFocusable(true);
        controller.setListener(this);
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_UP -> controller.move(Direction.UP);
                    case KeyEvent.VK_DOWN -> controller.move(Direction.DOWN);
                    case KeyEvent.VK_LEFT -> controller.move(Direction.LEFT);
                    case KeyEvent.VK_RIGHT -> controller.move(Direction.RIGHT);
                    case KeyEvent.VK_1 -> controller.equipFirst(ItemKind.WEAPON);
                    case KeyEvent.VK_2 -> controller.equipFirst(ItemKind.ARMOR);
                    default -> { return; }
                }
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event)) {
                    showItemActions(event);
                }
            }
        });
    }

    private static JLabel statLabel(Color color) {
        JLabel label = new JLabel();
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        label.setForeground(color);
        return label;
    }

    private void showItemActions(MouseEvent event) {
        int boardY = event.getY() - status.getHeight();
        if (boardY < 0) return;
        PlaySession.TakeSelection selection = controller.selectObject(boardY / CELL, event.getX() / CELL);
        if (selection == null) {
            return;
        }
        String name = selection.item().getName();
        int itemId = selection.item().getItemID();
        JPopupMenu menu = new JPopupMenu();
        int needed = selection.requiredSlots();
        JLabel title = new JLabel(name + " (" + needed + (needed == 1 ? " slot)" : " slots)"));
        title.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
        menu.add(title);
        JMenuItem take = new JMenuItem("Take " + name);
        take.setEnabled(selection.enabled());
        if (!selection.enabled()) {
            JLabel reason = new JLabel("Not enough free inventory slots");
            reason.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
            menu.add(reason);
        }
        take.addActionListener(e -> {
            Result result = controller.performAction(itemId, ActionName.TAKE);
            message.setText(switch (result) {
                case SUCCESS -> name + " added to inventory";
                case INVENTORY_FULL -> "Not enough free inventory slots";
                default -> "This item is no longer available";
            });
            requestFocusInWindow();
        });
        menu.add(take);
        menu.show(this, event.getX(), event.getY());
    }

    @Override
    public void onGameStateChanged(GameViewState next) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> onGameStateChanged(next));
            return;
        }
        GameViewState.HeroStats hero = next.hero();
        health.setText("HP  " + hero.hp());
        energy.setText("Energy  " + hero.energy());
        shield.setText("SHIELD  " + hero.shield());
        strength.setText("STR  " + hero.str());
        int seconds = next.elapsedSeconds();
        elapsed.setText(String.format("%02d:%02d", seconds / 60, seconds % 60));
        pause.setText(next.paused() ? "Resume" : "Pause");
        boolean over = next.outcome() != GameOutcome.IN_PROGRESS;
        pause.setEnabled(!over);
        if (over && (state == null || state.outcome() != next.outcome())) {
            message.setText(next.outcome() == GameOutcome.VICTORY
                    ? "You retrieved the target item. You win!"
                    : "Your health reached zero. Game over.");
        }
        status.invalidate();
        if (state == null || state.rows() != next.rows() || state.columns() != next.columns()) {
            int height = Math.max(next.rows() * CELL, 384)
                    + status.getPreferredSize().height + message.getPreferredSize().height;
            setPreferredSize(new Dimension(next.columns() * CELL + 232, height));
            revalidate();
        }
        state = next;
        repaint();
    }

    @Override
    public void onContainerOpened(Container c) { message.setText("Container opened"); }

    @Override
    public void onSearchResult(Result result) { message.setText("Search: " + result); }

    private static BufferedImage image(String file) {
        URL resource = PlayScreen.class.getResource("/sa302/ui/assets/" + file);
        if (resource == null) {
            return null;
        }
        try {
            return ImageIO.read(resource);
        } catch (IOException e) {
            return null;
        }
    }

    private static Image sprite(String file, int col, int row) {
        BufferedImage sheet = image(file);
        if (sheet == null || (col + 1) * 16 > sheet.getWidth() || (row + 1) * 16 > sheet.getHeight()) {
            return null;
        }
        return sheet.getSubimage(col * 16, row * 16, 16, 16);
    }

    private void draw(Graphics g, Image img, Color fallback, int x, int y, boolean round) {
        if (img != null) { g.drawImage(img, x, y, CELL, CELL, null); return; }
        g.setColor(fallback);
        if (round) g.fillOval(x + 8, y + 8, CELL - 16, CELL - 16); else g.fillRect(x, y, CELL - 1, CELL - 1);
    }

    private void drawItem(Graphics g, ItemView item, int x, int y, int width, int height) {
        if (item.kind() == ItemKind.KEY) {
            int unit = Math.max(1, Math.min(width, height) / 13);
            int left = x + (width - 11 * unit) / 2;
            int top = y + (height - 5 * unit) / 2;
            g.setColor(new Color(255, 197, 69));
            g.fillRect(left + unit, top, 3 * unit, unit);
            g.fillRect(left + unit, top + 4 * unit, 3 * unit, unit);
            g.fillRect(left, top + unit, unit, 3 * unit);
            g.fillRect(left + 4 * unit, top + unit, unit, 3 * unit);
            g.fillRect(left + 5 * unit, top + 2 * unit, 6 * unit, unit);
            g.fillRect(left + 8 * unit, top + 3 * unit, unit, unit);
            g.fillRect(left + 10 * unit, top + 3 * unit, unit, 2 * unit);
            return;
        }
        Image icon = item.kind() == ItemKind.POWER_CELL ? powerCellImg : null;
        if (item.kind() == ItemKind.WEAPON && item.charge() > 0) {
            icon = rifleImg;
        }
        if (icon == null) {
            g.setColor(Color.WHITE);
            g.drawString(item.name().substring(0, 1), x + width / 2 - 4, y + height / 2 + 5);
            return;
        }
        int iw = icon.getWidth(null), ih = icon.getHeight(null);
        double scale = Math.min((width - 8.0) / iw, (height - 8.0) / ih);
        int drawWidth = (int) (iw * scale), drawHeight = (int) (ih * scale);
        g.drawImage(icon, x + (width - drawWidth) / 2, y + (height - drawHeight) / 2,
                drawWidth, drawHeight, null);
    }

    private void drawGroundItems(Graphics g) {
        for (GameViewState.GroundItem placement : state.groundItems()) {
            int x = placement.column() * CELL;
            int y = placement.row() * CELL;
            int width = placement.width() * CELL;
            g.setColor(new Color(42, 61, 69));
            g.fillRect(x + 2, y + 2, width - 4, CELL - 4);
            drawItem(g, placement.item(), x, y, width, CELL);
        }
    }

    private void drawInventory(Graphics g, int x, int y) {
        g.drawString("Inventory " + state.slots().size() + "/" + state.capacity(), x, y);
        int gridY = y + 10;
        for (int index = 0; index < state.capacity(); index++) {
            int slotX = x + (index % 4) * SLOT_STEP;
            int slotY = gridY + (index / 4) * SLOT_STEP;
            ItemView item = state.slots().get(index);
            g.setColor(item == null ? new Color(38, 41, 53) : new Color(57, 76, 85));
            g.fillRect(slotX, slotY, SLOT_SIZE, SLOT_SIZE);
        }
        Set<Integer> drawn = new HashSet<>();
        for (int index = 0; index < state.capacity(); index++) {
            ItemView item = state.slots().get(index);
            if (item == null || !drawn.add(item.id())) {
                continue;
            }
            int column = index % 4;
            int width = SLOT_SIZE;
            for (int next = index + 1; next < index + 4 - column && next < state.capacity()
                    && item.equals(state.slots().get(next)); next++) {
                width += SLOT_STEP;
            }
            drawItem(g, item, x + column * SLOT_STEP, gridY + (index / 4) * SLOT_STEP, width, SLOT_SIZE);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (state == null) return;
        Graphics2D board = (Graphics2D) g.create();
        board.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        board.translate(0, status.getHeight());
        drawBoard(board);
        board.dispose();
    }

    private void drawAlienMarker(Graphics2D g, int x, int y, AlienBehavior.State behavior) {
        boolean chasing = behavior == AlienBehavior.State.CHASING;
        String symbol = chasing ? "!" : "?";
        g.setColor(MARKER_INK);
        g.fillRoundRect(x, y, 18, 18, 6, 6);
        g.setColor(chasing ? CHASING : ROAMING);
        g.fillRoundRect(x + 1, y + 1, 16, 16, 5, 5);
        g.setColor(MARKER_INK);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        g.drawString(symbol, x + (18 - g.getFontMetrics().stringWidth(symbol)) / 2, y + 14);
    }

    private void drawBoard(Graphics2D g) {
        GameViewState.HeroStats h = state.hero();
        for (GameViewState.Cell cell : state.cells()) {
            int x = cell.column() * CELL;
            int y = cell.row() * CELL;
            if (cell.wall()) draw(g, wall, new Color(60, 60, 75), x, y, false);
            else draw(g, floor, new Color(170, 160, 140), x, y, false);
            if (!cell.wall() && cell.inReach()) {
                g.setColor(new Color(75, 196, 164, 78));
                g.fillRect(x, y, CELL, CELL);
            }
        }
        drawGroundItems(g);
        int enemyCount = 0;
        boolean showLegend = false;
        for (GameViewState.Cell cell : state.cells()) {
            if (cell.enemyKind() != null) {
                enemyCount++;
                int x = cell.column() * CELL;
                int y = cell.row() * CELL;
                boolean android = "ANDROID".equalsIgnoreCase(cell.enemyKind());
                draw(g, android ? androidImg : alienImg, android ? Color.ORANGE : Color.RED, x, y, true);
                if (cell.alienState() != null) {
                    // Stay inside the tile even on the top edge or next to another Alien.
                    drawAlienMarker(g, x + CELL - 18, y, cell.alienState());
                    showLegend = true;
                }
            }
        }
        draw(g, heroImg, new Color(40, 110, 230), h.column() * CELL, h.row() * CELL, true);
        String banner = switch (state.outcome()) {
            case VICTORY -> "Victory";
            case DEFEAT -> "Defeat";
            case IN_PROGRESS -> state.paused() ? "Paused" : null;
        };
        if (banner != null) {
            int width = state.columns() * CELL;
            int height = state.rows() * CELL;
            g.setColor(new Color(8, 10, 20, 175));
            g.fillRect(0, 0, width, height);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
            g.setColor(state.outcome() == GameOutcome.VICTORY ? new Color(167, 234, 212)
                    : state.outcome() == GameOutcome.DEFEAT ? new Color(255, 152, 151) : Color.WHITE);
            g.drawString(banner, (width - g.getFontMetrics().stringWidth(banner)) / 2, height / 2 + 9);
        }
        int x = state.columns() * CELL + 16;
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 15));
        g.drawString("Equipment", x, 27);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        g.drawString("Weapon: " + h.weapon(), x, 51);
        g.drawString("Armor: " + h.armor(), x, 72);
        drawInventory(g, x, 104);
        g.setColor(new Color(111, 128, 151));
        g.drawLine(x, 249, x + 192, 249);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        g.drawString("Enemies  " + enemyCount, x, 274);
        if (showLegend) {
            drawAlienMarker(g, x, 282, AlienBehavior.State.CHASING);
            drawAlienMarker(g, x + 98, 282, AlienBehavior.State.ROAMING);
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            g.drawString("Chasing", x + 23, 296);
            g.drawString("Roaming", x + 121, 296);
        }
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        g.setColor(new Color(180, 180, 200));
        g.drawString("Arrow keys to move", x, 318);
        g.drawString("1 / 2 to equip gear", x, 340);
        g.drawString("Click a nearby item to take it", x, 362);
    }
}
