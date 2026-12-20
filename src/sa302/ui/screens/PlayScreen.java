package sa302.ui.screens;

import sa302.application.controllers.GameController;
import sa302.application.controllers.GameListener;
import sa302.domain.model.*;
import sa302.domain.model.Character;
import sa302.domain.model.Container;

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
    private final GameController controller;
    private String message = " ";

    private final Image floor = sprite("walls.png", 5, 4);
    private final Image wall = sprite("walls.png", 1, 8);
    private final Image heroImg = sprite("enemies.png", 1, 2);
    private final Image enemyImg = sprite("enemies.png", 8, 2);
    private final Image androidImg = sprite("enemies.png", 5, 2);
    private final Image rifleImg = image("take-rifle.png");
    private final Image powerCellImg = image("take-cell.png");

    public PlayScreen(GameController controller) {
        this.controller = controller;
        controller.setListener(this);
        Level lv = controller.getSession().getLevel();
        setPreferredSize(new Dimension(lv.getColumns() * CELL + 232, Math.max(lv.getRows() * CELL + 30, 412)));
        setBackground(new Color(25, 25, 35));
        setFocusable(true);
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_UP -> controller.move(Direction.UP);
                    case KeyEvent.VK_DOWN -> controller.move(Direction.DOWN);
                    case KeyEvent.VK_LEFT -> controller.move(Direction.LEFT);
                    case KeyEvent.VK_RIGHT -> controller.move(Direction.RIGHT);
                    case KeyEvent.VK_1 -> controller.equip(1);
                    case KeyEvent.VK_2 -> controller.equip(2);
                    default -> { return; }
                }
                repaint();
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

    private void showItemActions(MouseEvent event) {
        PlaySession.TakeSelection selection = controller.selectObject(event.getY() / CELL, event.getX() / CELL);
        if (selection == null) {
            return;
        }
        Item item = selection.item();
        JPopupMenu menu = new JPopupMenu();
        int needed = selection.requiredSlots();
        JLabel title = new JLabel(item.getName() + " (" + needed + (needed == 1 ? " slot)" : " slots)"));
        title.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
        menu.add(title);
        JMenuItem take = new JMenuItem("Take " + item.getName());
        take.setEnabled(selection.enabled());
        if (!selection.enabled()) {
            JLabel reason = new JLabel("Not enough free inventory slots");
            reason.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
            menu.add(reason);
        }
        take.addActionListener(e -> {
            Result result = controller.performAction(item.getItemID(), ActionName.TAKE);
            message = switch (result) {
                case SUCCESS -> item.getName() + " added to inventory";
                case INVENTORY_FULL -> "Not enough free inventory slots";
                default -> "This item is no longer available";
            };
            requestFocusInWindow();
            repaint();
        });
        menu.add(take);
        menu.show(this, event.getX(), event.getY());
    }

    @Override
    public void onContainerOpened(Container c) { message = "Container opened"; repaint(); }

    @Override
    public void onSearchResult(Result result) { message = "Search: " + result; repaint(); }

    @Override
    public void onGameStateChanged() { repaint(); }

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

    private void drawItem(Graphics g, Item item, int x, int y, int width, int height) {
        Image icon = item.getKind() == ItemKind.POWER_CELL ? powerCellImg : null;
        if (item.getKind() == ItemKind.WEAPON && item.getCharge() > 0) {
            icon = rifleImg;
        }
        if (icon == null) {
            g.setColor(Color.WHITE);
            g.drawString(item.getName().substring(0, 1), x + width / 2 - 4, y + height / 2 + 5);
            return;
        }
        int iw = icon.getWidth(null), ih = icon.getHeight(null);
        double scale = Math.min((width - 8.0) / iw, (height - 8.0) / ih);
        int drawWidth = (int) (iw * scale), drawHeight = (int) (ih * scale);
        g.drawImage(icon, x + (width - drawWidth) / 2, y + (height - drawHeight) / 2,
                drawWidth, drawHeight, null);
    }

    private void drawGroundItems(Graphics g, Level level) {
        for (Level.GroundItem placement : level.getGroundItems()) {
            Tile first = placement.tiles().get(0);
            int x = first.getColumn() * CELL;
            int y = first.getRow() * CELL;
            int width = CELL;
            if (placement.tiles().size() == 2) {
                Tile second = placement.tiles().get(1);
                if (second.getRow() == first.getRow() && Math.abs(second.getColumn() - first.getColumn()) == 1) {
                    x = Math.min(first.getColumn(), second.getColumn()) * CELL;
                    width = 2 * CELL;
                }
            }
            g.setColor(new Color(42, 61, 69));
            g.fillRect(x + 2, y + 2, width - 4, CELL - 4);
            drawItem(g, placement.item(), x, y, width, CELL);
        }
    }

    private void drawInventory(Graphics g, Inventory inventory, int x, int y) {
        g.drawString("Inventory " + inventory.getUsedSlotCount() + "/" + inventory.getCapacity(), x, y);
        int gridY = y + 10;
        for (int index = 0; index < inventory.getCapacity(); index++) {
            int slotX = x + (index % 4) * SLOT_STEP;
            int slotY = gridY + (index / 4) * SLOT_STEP;
            Item item = inventory.getItemAtSlot(index);
            g.setColor(item == null ? new Color(38, 41, 53) : new Color(57, 76, 85));
            g.fillRect(slotX, slotY, SLOT_SIZE, SLOT_SIZE);
        }
        Set<Item> drawn = new HashSet<>();
        for (int index = 0; index < inventory.getCapacity(); index++) {
            Item item = inventory.getItemAtSlot(index);
            if (item == null || !drawn.add(item)) {
                continue;
            }
            int column = index % 4;
            int width = SLOT_SIZE;
            for (int next = index + 1; next < index + 4 - column && next < inventory.getCapacity()
                    && inventory.getItemAtSlot(next) == item; next++) {
                width += SLOT_STEP;
            }
            drawItem(g, item, x + column * SLOT_STEP, gridY + (index / 4) * SLOT_STEP, width, SLOT_SIZE);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        PlaySession session = controller.getSession();
        Level lv = session.getLevel();
        Hero h = session.getHero();
        for (int r = 0; r < lv.getRows(); r++) {
            for (int c = 0; c < lv.getColumns(); c++) {
                Tile t = lv.getTile(r, c);
                int x = c * CELL, y = r * CELL;
                if (t.isWall()) draw(g, wall, new Color(60, 60, 75), x, y, false);
                else draw(g, floor, new Color(170, 160, 140), x, y, false);
                if (!t.isWall() && t.isWithinOneTileOf(h.getTile())) {
                    g.setColor(new Color(75, 196, 164, 78));
                    g.fillRect(x, y, CELL, CELL);
                }
            }
        }
        drawGroundItems(g, lv);
        for (int r = 0; r < lv.getRows(); r++) {
            for (int c = 0; c < lv.getColumns(); c++) {
                Tile t = lv.getTile(r, c);
                int x = c * CELL;
                int y = r * CELL;
                Character o = t.getOccupant();
                if (o instanceof Hero) draw(g, heroImg, new Color(40, 110, 230), x, y, true);
                else if (o instanceof Enemy e) {
                    boolean android = "ANDROID".equalsIgnoreCase(e.getKind());
                    draw(g, android ? androidImg : enemyImg, new Color(210, 50, 50), x, y, true);
                    if (!android) {
                        String label = e.getState() == Enemy.AiState.CHASING ? "Chasing" : "Roaming";
                        g.setFont(new Font("SansSerif", Font.BOLD, 10));
                        g.setColor(new Color(0, 0, 0, 170));
                        g.fillRect(x + 1, y + 1, CELL - 2, 13);
                        g.setColor(e.getState() == Enemy.AiState.CHASING ? new Color(255, 120, 110) : new Color(150, 220, 160));
                        g.drawString(label, x + 4, y + 11);
                    }
                }
            }
        }
        int x = lv.getColumns() * CELL + 16;
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 15));
        g.drawString("Hero", x, 30);
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.drawString("HP: " + h.getHp(), x, 55);
        g.drawString("STR: " + h.getStr(), x, 75);
        g.drawString("SHIELD: " + h.getShield(), x, 95);
        g.drawString("Energy: " + h.getEnergy(), x, 115);
        g.drawString("Weapon: " + (h.getWeapon() == null ? "-" : h.getWeapon().getName()), x, 145);
        g.drawString("Armor: " + (h.getArmor() == null ? "-" : h.getArmor().getName()), x, 165);
        drawInventory(g, h.getInventory(), x, 193);
        g.setColor(new Color(180, 180, 200));
        g.drawString("Arrow keys to move", x, 342);
        g.drawString("1 / 2 to equip gear", x, 362);
        g.drawString("Click a nearby item to take it", x, 382);
        g.drawString(message, 12, lv.getRows() * CELL + 21);
        g.drawString(String.format("Time %ds   Enemies %d/%d", session.getElapsedTime() / 1000,
                lv.getEnemies().size(), Level.MAX_ENEMIES), lv.getColumns() * CELL - 190, lv.getRows() * CELL + 21);
    }
}
