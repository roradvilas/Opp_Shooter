package game;

import bridge.ArmorType;
import bridge.PlayerType;
import facade.BulletView;
import facade.ClientFacade;
import facade.GameState;
import facade.PlayerInput;
import facade.PlayerView;
import observer.PlayerEvent;
import state.PlayerStateType;
import strategy.WeaponType;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.*;

public class Game extends JPanel implements Runnable, ClientFacade.Listener {
    public static final int SCREEN_WIDTH = 960, SCREEN_HEIGHT = 640;
    // Change this when connecting to a server on another machine.
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 8080;

    private final Input input = new Input();
    private volatile World world = new WorldGenerator().generate();
    private volatile String notification = "";
    private volatile long notificationUntil;
    private volatile Map<Integer, PlayerView> players = Map.of();
    private volatile java.util.List<BulletView> bullets = java.util.List.of();
    private volatile java.util.List<Loot> loot = java.util.List.of();
    private final JPanel spawnScreen = new JPanel(null) {
        @Override protected void paintComponent(Graphics g) {
            g.setColor(new Color(0, 0, 0, 210));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    };
    private final JLabel spawnTitle = new JLabel("READY TO PLAY", SwingConstants.CENTER);
    private final JComboBox<PlayerType> classSelection = new JComboBox<>(PlayerType.values());
    private final JComboBox<WeaponType> weaponSelection = new JComboBox<>(WeaponType.values());
    private final JComboBox<ArmorType> armorSelection = new JComboBox<>(ArmorType.values());
    private final JButton spawnButton = new JButton("Spawn");
    private volatile boolean alive;
    private volatile boolean spawnPending;

    private volatile ClientFacade server;
    private volatile int myId = -1;
    private volatile String connectionStatus = "Connecting...";
    private Thread gameThread;
    private volatile int cameraX, cameraY;

    public Game() {
        setPreferredSize(new Dimension(SCREEN_WIDTH, SCREEN_HEIGHT));
        setLayout(null);
        setFocusable(true);
        addKeyListener(input);
        addMouseListener(input);
        addMouseMotionListener(input);
        addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) { input.reset(); }
        });
        spawnScreen.setOpaque(false);
        spawnScreen.setBounds(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);
        spawnTitle.setForeground(Color.WHITE);
        spawnTitle.setFont(new Font("Arial", Font.BOLD, 48));
        spawnTitle.setBounds(160, 90, 640, 70);
        spawnScreen.add(spawnTitle);
        addSelectionLabel("Player class", 175);
        classSelection.setBounds(280, 205, 400, 35);
        classSelection.setSelectedItem(PlayerType.NORMAL);
        spawnScreen.add(classSelection);
        addSelectionLabel("Weapon", 255);
        weaponSelection.setBounds(280, 285, 400, 35);
        spawnScreen.add(weaponSelection);
        addSelectionLabel("Armor", 335);
        armorSelection.setBounds(280, 365, 400, 35);
        armorSelection.setSelectedItem(ArmorType.KEVLAR);
        spawnScreen.add(armorSelection);
        JLabel rates = new JLabel("Rifle: 100% rate | Pistol: 40% | Shotgun: 20%, 3 pellets", SwingConstants.CENTER);
        rates.setForeground(Color.LIGHT_GRAY);
        rates.setBounds(180, 410, 600, 30);
        spawnScreen.add(rates);
        spawnButton.setBounds(380, 465, 200, 45);
        spawnButton.setEnabled(false);
        spawnButton.addActionListener(e -> requestSpawn());
        spawnScreen.add(spawnButton);
        add(spawnScreen);
    }

    private void addSelectionLabel(String text, int y) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setForeground(Color.WHITE);
        label.setBounds(280, y, 400, 25);
        spawnScreen.add(label);
    }

    private void requestSpawn() {
        if (server == null || myId < 0 || alive || spawnPending) return;
        spawnPending = true;
        spawnButton.setEnabled(false);
        input.reset();
        try {
            PlayerType type = (PlayerType)classSelection.getSelectedItem();
            WeaponType weapon = (WeaponType)weaponSelection.getSelectedItem();
            ArmorType armor = (ArmorType)armorSelection.getSelectedItem();
            server.spawn(type, weapon, armor);
        } catch (Exception e) {
            spawnPending = false;
            connectionStatus = "Spawn failed: " + e.getMessage();
            spawnButton.setEnabled(true);
        }
    }

    public void start() {
        requestFocusInWindow();
        gameThread = new Thread(this, "render-loop");
        gameThread.start();
    }

    @Override public void run() {
        try {
            server = new ClientFacade(SERVER_HOST, SERVER_PORT, this);
            server.connect();
        } catch (Exception e) {
            connectionStatus = "Connection failed: " + e.getMessage();
            if (server != null) server.close();
        }
        long next = System.currentTimeMillis();
        while (true) {
            long now = System.currentTimeMillis();
            if (now >= next) {
                sendInput();
                next += 16;
                if (now - next > 1000) next = now;
            }
            repaint();
            try { Thread.sleep(2); } catch (InterruptedException ignored) {}
        }
    }

    private void sendInput() {
        if (server == null || myId < 0 || !alive) return;
        boolean w = input.isKeyDown(KeyEvent.VK_W);
        boolean s = input.isKeyDown(KeyEvent.VK_S);
        boolean a = input.isKeyDown(KeyEvent.VK_A);
        boolean d = input.isKeyDown(KeyEvent.VK_D);

        PlayerView me = players.get(myId);
        if (me == null) return;

        double mouseWorldX = input.getMouseX() + cameraX;
        double mouseWorldY = input.getMouseY() + cameraY;

        try {
            server.sendInput(new PlayerInput(w, s, a, d, input.isMouseDown(),
                    mouseWorldX, mouseWorldY, input.movementType()));
        } catch (Exception ignored) {}
    }

    @Override public void onWelcome(int playerId, long worldSeed) {
        myId = playerId;
        world = new WorldGenerator().seed(worldSeed).generate();
        connectionStatus = "Connected";
        SwingUtilities.invokeLater(() -> spawnButton.setEnabled(true));
    }

    @Override public void onSpawned() {
        notification = "";
        alive = true;
        spawnPending = false;
        SwingUtilities.invokeLater(() -> {
            spawnScreen.setVisible(false);
            input.reset();
            requestFocusInWindow();
        });
    }

    @Override public void onDied() {
        alive = false;
        spawnPending = false;
        Map<Integer, PlayerView> remaining = new HashMap<>(players);
        remaining.remove(myId);
        players = Map.copyOf(remaining);
        SwingUtilities.invokeLater(() -> {
            input.reset();
            spawnTitle.setText("YOU DIED");
            spawnTitle.setForeground(Color.RED);
            spawnButton.setText("Respawn");
            spawnButton.setEnabled(true);
            spawnScreen.setVisible(true);
        });
    }

    @Override public void onEvent(PlayerEvent event) { showNotification(event.message()); }

    @Override public void onMessage(String text) { showNotification(text); }

    private void showNotification(String text) {
        notification = text;
        notificationUntil = System.currentTimeMillis() + 3000;
    }

    @Override public void onState(GameState state) {
        players = state.players();
        bullets = state.bullets();
        loot = state.loot();
    }

    @Override public void onDisconnected() {
        connectionStatus = "Disconnected";
        alive = false;
        SwingUtilities.invokeLater(() -> {
            spawnTitle.setText("DISCONNECTED");
            spawnButton.setEnabled(false);
            spawnScreen.setVisible(true);
        });
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        PlayerView me = players.get(myId);
        if (me != null) {
            cameraX = (int)me.x() - SCREEN_WIDTH / 2;
            cameraY = (int)me.y() - SCREEN_HEIGHT / 2;
            cameraX = Math.max(0, Math.min(cameraX, world.getWidth() - SCREEN_WIDTH));
            cameraY = Math.max(0, Math.min(cameraY, world.getHeight() - SCREEN_HEIGHT));
        }

        world.draw(g, cameraX, cameraY, SCREEN_WIDTH, SCREEN_HEIGHT);

        for (Loot p : loot) {
            int sx = p.x() - cameraX, sy = p.y() - cameraY;
            if (p.type() == LootType.AMMO) {
                g.setColor(new Color(240, 190, 60));
                g.fillRect(sx - 7, sy - 7, 14, 14);
            } else if (p.type() == LootType.HEALTH) {
                g.setColor(new Color(65, 200, 100));
                g.fillRect(sx - 8, sy - 8, 16, 16);
                g.setColor(Color.WHITE);
                g.fillRect(sx - 2, sy - 6, 4, 12);
                g.fillRect(sx - 6, sy - 2, 12, 4);
            } else if (p.type() == LootType.SHIELD) {
                g.setColor(new Color(60, 220, 230));
                g.fillRect(sx - 8, sy - 8, 16, 16);
                g.setColor(new Color(20, 70, 80));
                g.drawOval(sx - 5, sy - 5, 10, 10);
            } else {
                g.setColor(p.type() == LootType.RAPID_FIRE ? new Color(70, 140, 235) : new Color(220, 60, 60));
                g.fillRect(sx - 8, sy - 8, 16, 16);
            }
        }

        g.setColor(Color.YELLOW);
        for (BulletView b : bullets)
            g.fillOval(b.x() - cameraX - 3, b.y() - cameraY - 3, 6, 6);

        for (PlayerView p : players.values()) drawPlayer(g, p);
        drawUI(g, me);

        g.dispose();
    }

    private void drawPlayer(Graphics2D g, PlayerView p) {
        int sx = (int)p.x() - cameraX, sy = (int)p.y() - cameraY;
        if (p.state() == PlayerStateType.DEAD) {
            drawBody(g, p, sx, sy);
            return;
        }
        boolean blink = System.currentTimeMillis() / 150 % 2 == 0;
        g.setColor(p.id() == myId ? new Color(55,140,220) : new Color(220,75,180));
        g.fillOval(sx - 16, sy - 16, 32, 32);
        Stroke stroke = g.getStroke();
        g.setStroke(new BasicStroke(2));
        if (p.state() == PlayerStateType.SPAWN_PROTECTED && blink) {
            g.setColor(Color.WHITE);
            g.drawOval(sx - 21, sy - 21, 42, 42);
        }
        if (p.shield() > 0) {
            g.setColor(new Color(60, 220, 230));
            g.drawOval(sx - 19, sy - 19, 38, 38);
        }
        if (p.state() == PlayerStateType.WOUNDED && blink) {
            g.setColor(new Color(255, 40, 40));
            g.drawOval(sx - 17, sy - 17, 34, 34);
        }
        g.setStroke(stroke);

        double angle = p.angle();
        if (p.id() == myId) angle = Math.atan2(input.getMouseY() - sy, input.getMouseX() - sx);
        Graphics2D weaponGraphics = (Graphics2D)g.create();
        weaponGraphics.translate(sx, sy);
        weaponGraphics.rotate(angle);
        weaponGraphics.setColor(Color.DARK_GRAY);
        weaponGraphics.fillRect(8, -3, 20, 6);
        weaponGraphics.dispose();

        if (p.shield() > 0) {
            g.setColor(new Color(60, 220, 230));
            g.fillRect(sx - 20, sy - 34, 40 * p.shield() / LootType.SHIELD.amount(), 4);
        }
        g.setColor(Color.RED);
        g.fillRect(sx - 20, sy - 28, 40, 5);
        g.setColor(Color.GREEN);
        g.fillRect(sx - 20, sy - 28, 40 * Math.max(0, p.hp()) / p.maxHealth(), 5);

        if (p.armorMax() > 0) drawDurabilityBar(g, sx - 20, sy - 22, 40, 4, p);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 12));
        String label = "P" + p.id() + " " + switch (p.type()) {
            case HEAVY -> "Heavy";
            case NORMAL -> "Normal";
            case LIGHT -> "Light";
        };
        g.drawString(label, sx - g.getFontMetrics().stringWidth(label) / 2, sy + 34);
    }

    /** A dead player's body: grey, crossed out, for the few seconds before the server removes it. */
    private void drawBody(Graphics2D g, PlayerView p, int sx, int sy) {
        g.setColor(new Color(90, 90, 95));
        g.fillOval(sx - 16, sy - 16, 32, 32);
        Stroke stroke = g.getStroke();
        g.setStroke(new BasicStroke(3));
        g.setColor(new Color(160, 40, 40));
        g.drawLine(sx - 8, sy - 8, sx + 8, sy + 8);
        g.drawLine(sx + 8, sy - 8, sx - 8, sy + 8);
        g.setStroke(stroke);
        g.setColor(Color.LIGHT_GRAY);
        g.setFont(new Font("Arial", Font.BOLD, 12));
        String label = "P" + p.id() + " DEAD";
        g.drawString(label, sx - g.getFontMetrics().stringWidth(label) / 2, sy + 34);
    }

    private static String stateLabel(PlayerStateType state) {
        return switch (state) {
            case SPAWN_PROTECTED -> "Spawn protected";
            case NORMAL -> "Normal";
            case WOUNDED -> "Wounded (slowed)";
            case DEAD -> "Dead";
        };
    }

    private void drawUI(Graphics2D g, PlayerView me) {
        g.setColor(new Color(0,0,0,175));
        g.fillRect(15, 15, 300, 187);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 16));

        if (me != null) {
            g.drawString("HP: " + Math.max(0, me.hp()) + "/" + me.maxHealth(), 30, 40);
            g.drawString("Ammo: " + me.ammo(), 30, 65);
            g.drawString("Loot: " + me.loot(), 30, 90);
            g.drawString("Players: " + players.size(), 30, 115);
            g.drawString("Weapon: " + me.weapon(), 30, 140);
            drawArmorHud(g, me);
            g.drawString(stateLabel(me.state()) + (me.shield() > 0 ? " | Shield " + me.shield() : ""), 30, 195);
        }
        g.setFont(new Font("Arial", Font.PLAIN, 13));
        g.drawString(connectionStatus, 700, 30);
        g.drawString("WASD move | Mouse shoot", 700, 48);
        g.drawString("Ctrl sneak | Shift sprint | Space dash", 650, 84);
        g.drawString("Blue = rapid fire, red = damage boost", 680, 102);
        g.drawString("Cyan = shield (absorbs " + LootType.SHIELD.amount() + " damage)", 680, 120);
        g.drawString("Loot every 5s: gold = ammo, cross = health", 700, 66);
        if (System.currentTimeMillis() < notificationUntil) {
            g.setColor(new Color(240, 190, 60));
            g.setFont(new Font("Arial", Font.BOLD, 16));
            g.drawString(notification, 30, 225);
        }

    }

    /** Armor name and durability for the local player: text plus a bar, or BROKEN once it is used up. */
    private void drawArmorHud(Graphics2D g, PlayerView me) {
        String name = me.armor().name().charAt(0) + me.armor().name().substring(1).toLowerCase();
        if (me.armorMax() == 0) {
            g.drawString("Armor: None", 30, 165);
            return;
        }
        boolean broken = me.armorDurability() == 0;
        g.drawString("Armor: " + name + (broken ? " (BROKEN)" : " " + me.armorDurability() + "/" + me.armorMax()), 30, 165);
        drawDurabilityBar(g, 30, 170, 270, 4, me);
        g.setColor(Color.WHITE);
    }

    private void drawDurabilityBar(Graphics2D g, int x, int y, int width, int height, PlayerView p) {
        double fraction = (double)p.armorDurability() / p.armorMax();
        g.setColor(new Color(40, 40, 50));
        g.fillRect(x, y, width, height);
        g.setColor(fraction > 0.5 ? new Color(90, 170, 255) : fraction > 0.25 ? new Color(240, 190, 60) : new Color(230, 90, 60));
        g.fillRect(x, y, (int)Math.round(width * fraction), height);
    }
}
