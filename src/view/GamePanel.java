package view;

import model.Direction;
import model.GameConfig;
import model.GameSettings;
import model.Snake;
import model.SnakeStyle;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Random;

/**
 * Main gameplay surface — owns both snakes, the apple, the timer and all
 * rendering. Single-player and two-player modes are driven by GameSettings.
 *
 * <p>Visuals: bright "arcade green" play-field, soft chequer pattern, glossy
 * snakes with eyes, pulsating apple, 3-2-1-GO! countdown.
 */
public class GamePanel extends JPanel implements ActionListener {

    // -----------------------------------------------------------------
    // Colour palette — bright field so the snake is always visible
    // -----------------------------------------------------------------
    private static final Color FIELD_LIGHT  = new Color(170, 215, 100);
    private static final Color FIELD_DARK   = new Color(155, 200,  90);
    private static final Color FIELD_EDGE_T = new Color(120, 165,  70, 90);
    private static final Color FIELD_EDGE_B = new Color( 90, 130,  55, 130);
    private static final Color GRID_LINE    = new Color(255, 255, 255, 28);
    private static final Color BORDER_OUT   = new Color( 50,  72,  35);
    private static final Color BORDER_IN    = new Color(220, 240, 180);

    private static final Color APPLE_BODY     = new Color(232,  52,  52);
    private static final Color APPLE_BODY_DK  = new Color(170,  25,  25);
    private static final Color APPLE_HIGHLIGHT= new Color(255, 220, 220);
    private static final Color APPLE_LEAF     = new Color( 90, 175,  60);
    private static final Color APPLE_LEAF_DK  = new Color( 60, 120,  40);
    private static final Color APPLE_STEM     = new Color( 95,  65,  40);

    private static final Color DEAD_COLOR  = new Color(110, 110, 110);
    private static final Color DEAD_DARK   = new Color( 70,  70,  70);

    // Snake 1 — emerald
    private static final Color P1_HEAD     = new Color( 36, 110,  60);
    private static final Color P1_BODY     = new Color( 58, 165,  90);
    private static final Color P1_BODY_LT  = new Color(120, 220, 150);
    private static final Color P1_GLOW     = new Color( 80, 240, 140, 110);

    // Snake 2 — sapphire
    private static final Color P2_HEAD     = new Color( 28,  70, 150);
    private static final Color P2_BODY     = new Color( 60, 120, 220);
    private static final Color P2_BODY_LT  = new Color(140, 190, 255);
    private static final Color P2_GLOW     = new Color(110, 180, 255, 110);

    // -----------------------------------------------------------------
    // State
    // -----------------------------------------------------------------
    private final Random            random   = new Random();
    private final Snake             player1  = new Snake(GameConfig.GAME_UNITS, "Player 1", P1_HEAD, P1_BODY);
    private final Snake             player2  = new Snake(GameConfig.GAME_UNITS, "Player 2", P2_HEAD, P2_BODY);
    private final GamePanelListener listener;
    private final Timer             timer;
    private final Timer             countdownTimer;
    private final Timer             animTimer;

    private GameSettings settings;
    private int          appleX;
    private int          appleY;
    private boolean      running;
    private boolean      paused;
    private boolean      hasStarted;

    /** 0 = no countdown active; > 0 render that number; -1 render "GO!". */
    private int          countdownValue;
    private long         countdownChangedAt;
    private final long   animStart = System.currentTimeMillis();

    public GamePanel(GamePanelListener listener, GameSettings settings) {
        this.listener = listener;
        this.settings = settings;

        Dimension fieldSize = new Dimension(GameConfig.WIDTH, GameConfig.HEIGHT);
        setPreferredSize(fieldSize);
        setMinimumSize(fieldSize);
        setMaximumSize(fieldSize);
        setSize(fieldSize);
        setBackground(FIELD_DARK);
        setBorder(new CompoundBorder(
                new LineBorder(BORDER_OUT, 3, true),
                new EmptyBorder(0, 0, 0, 0)));
        setFocusable(true);
        setDoubleBuffered(true);

        // Re-acquire keyboard focus if the user clicks the playfield
        // (e.g. after pressing the Pause/Restart sidebar buttons).
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mousePressed(java.awt.event.MouseEvent e) {
                requestFocusInWindow();
            }
        });

        bindKeys();

        timer          = new Timer(settings.toTimerDelay(), this);
        countdownTimer = new Timer(1000, e -> tickCountdown());
        countdownTimer.setRepeats(true);
        animTimer      = new Timer(33, e -> repaint());
        animTimer.start();

        resetGameState();
        listener.updateScores(player1.getScore(), player2.getScore());
        listener.updateStatus("Ready");
    }

    // -----------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------

    public void applySettings(GameSettings settings) {
        this.settings = settings;
        timer.setDelay(settings.toTimerDelay());
        resetGameState();
        repaint();
    }

    private static String displayName(String raw, String fallback) {
        if (raw == null) return fallback;
        String s = raw.trim();
        return s.isEmpty() ? fallback : s;
    }

    private String p1Name() { return displayName(settings.getPlayerName1(), "Player 1"); }
    private String p2Name() { return displayName(settings.getPlayerName2(), "Player 2"); }

    public void startGame() {
        timer.stop();
        countdownTimer.stop();

        resetGameState();
        spawnApple();
        running    = false;
        paused     = false;
        hasStarted = true;

        countdownValue     = GameConfig.COUNTDOWN_SECONDS;
        countdownChangedAt = System.currentTimeMillis();
        listener.resetClock();
        listener.updateScores(player1.getScore(), player2.getScore());
        listener.updateStatus("Get ready...");
        listener.updateButtons(true, false);
        countdownTimer.start();
        repaint();
    }

    public void togglePause() {
        if (!running) return;
        paused = !paused;
        listener.updateStatus(paused ? "Paused" : currentStatusText());
        listener.updateButtons(true, paused);
        repaint();
    }

    public void setDelay(int delay) {
        timer.setDelay(delay);
        requestFocusInWindow();
    }

    // -----------------------------------------------------------------
    // Setup
    // -----------------------------------------------------------------

    private void bindKeys() {
        bindKey("A", () -> changeDirection(player1, Direction.LEFT));
        bindKey("D", () -> changeDirection(player1, Direction.RIGHT));
        bindKey("W", () -> changeDirection(player1, Direction.UP));
        bindKey("S", () -> changeDirection(player1, Direction.DOWN));

        bindKey("LEFT",  () -> changeDirection(player2, Direction.LEFT));
        bindKey("RIGHT", () -> changeDirection(player2, Direction.RIGHT));
        bindKey("UP",    () -> changeDirection(player2, Direction.UP));
        bindKey("DOWN",  () -> changeDirection(player2, Direction.DOWN));

        bindKey("SPACE", this::togglePause);
        bindKey("ENTER", this::startGame);
    }

    private void bindKey(String keyStroke, Runnable action) {
        InputMap  inputMap  = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getActionMap();
        inputMap.put(KeyStroke.getKeyStroke(keyStroke), keyStroke);
        actionMap.put(keyStroke, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { action.run(); }
        });
    }

    private void resetGameState() {
        int midY   = (GameConfig.HEIGHT / GameConfig.UNIT_SIZE / 2) * GameConfig.UNIT_SIZE;
        int leftX  = 6 * GameConfig.UNIT_SIZE;
        int rightX = (GameConfig.WIDTH / GameConfig.UNIT_SIZE - 7) * GameConfig.UNIT_SIZE;

        player1.reset(leftX, midY, Direction.RIGHT);
        if (settings.isTwoPlayer()) {
            player2.reset(rightX, midY, Direction.LEFT);
        } else {
            player2.reset(-100, -100, Direction.LEFT);
            player2.setAlive(false);
        }
        running = false;
        paused  = false;
    }

    // -----------------------------------------------------------------
    // Countdown
    // -----------------------------------------------------------------

    private void tickCountdown() {
        countdownChangedAt = System.currentTimeMillis();
        if (countdownValue > 1) {
            countdownValue--;
        } else if (countdownValue == 1) {
            countdownValue = -1; // "GO!"
        } else {
            countdownTimer.stop();
            countdownValue = 0;
            running = true;
            timer.start();
            listener.updateStatus(currentStatusText());
            listener.updateButtons(true, false);
        }
        repaint();
    }

    // -----------------------------------------------------------------
    // Apple
    // -----------------------------------------------------------------

    private void spawnApple() {
        do {
            appleX = random.nextInt(GameConfig.WIDTH  / GameConfig.UNIT_SIZE) * GameConfig.UNIT_SIZE;
            appleY = random.nextInt(GameConfig.HEIGHT / GameConfig.UNIT_SIZE) * GameConfig.UNIT_SIZE;
        } while (isCellOccupied(appleX, appleY));
    }

    private boolean isCellOccupied(int px, int py) {
        boolean p1 = player1.occupies(px, py, true);
        boolean p2 = settings.isTwoPlayer() && player2.occupies(px, py, true);
        return p1 || p2;
    }

    // -----------------------------------------------------------------
    // Per-tick simulation
    // -----------------------------------------------------------------

    private void moveSnakes() {
        player1.applyPendingDirection();
        if (settings.isTwoPlayer()) player2.applyPendingDirection();

        int nx1 = player1.nextHeadX();
        int ny1 = player1.nextHeadY();
        int nx2 = player2.nextHeadX();
        int ny2 = player2.nextHeadY();

        boolean p1Eats = player1.isAlive() && nx1 == appleX && ny1 == appleY;
        boolean p2Eats = player2.isAlive() && nx2 == appleX && ny2 == appleY;

        boolean p1Dies = player1.isAlive() && hitsWall(nx1, ny1);
        boolean p2Dies = player2.isAlive() && hitsWall(nx2, ny2);

        if (player1.isAlive() && player1.hitsSelf(nx1, ny1, p1Eats)) p1Dies = true;
        if (player2.isAlive() && player2.hitsSelf(nx2, ny2, p2Eats)) p2Dies = true;

        if (settings.isTwoPlayer()) {
            if (player1.isAlive() && player1.hitsOtherSnake(player2, nx1, ny1, p2Eats)) p1Dies = true;
            if (player2.isAlive() && player2.hitsOtherSnake(player1, nx2, ny2, p1Eats)) p2Dies = true;

            if (player1.isAlive() && player2.isAlive()) {
                if (nx1 == nx2 && ny1 == ny2) { p1Dies = true; p2Dies = true; }
                boolean swap = nx1 == player2.getX()[0] && ny1 == player2.getY()[0]
                            && nx2 == player1.getX()[0] && ny2 == player1.getY()[0];
                if (swap) { p1Dies = true; p2Dies = true; }
            }
        }

        if (player1.isAlive()) {
            if (p1Dies) player1.setAlive(false);
            else        player1.advance(nx1, ny1, p1Eats);
        }
        if (player2.isAlive()) {
            if (p2Dies) player2.setAlive(false);
            else        player2.advance(nx2, ny2, p2Eats);
        }

        if (!p1Dies && p1Eats) {
            player1.incrementScore();
            listener.updateScores(player1.getScore(), player2.getScore());
            spawnApple();
        } else if (!p2Dies && p2Eats) {
            player2.incrementScore();
            listener.updateScores(player1.getScore(), player2.getScore());
            spawnApple();
        }

        boolean over = settings.isTwoPlayer()
                ? (!player1.isAlive() && !player2.isAlive())
                :  !player1.isAlive();

        if (over) {
            running = false;
            timer.stop();
            paused = false;
            listener.updateStatus(winnerText());
            listener.updateButtons(false, false);
            listener.onGameOver(player1.getScore(), player2.getScore(),
                                settings.isTwoPlayer());
        } else {
            listener.updateStatus(currentStatusText());
        }
    }

    private boolean hitsWall(int px, int py) {
        return px < 0 || px >= GameConfig.WIDTH || py < 0 || py >= GameConfig.HEIGHT;
    }

    // -----------------------------------------------------------------
    // Status helpers
    // -----------------------------------------------------------------

    private String currentStatusText() {
        if (countdownValue != 0) return "Get ready...";
        if (!settings.isTwoPlayer()) {
            return player1.isAlive() ? "Playing" : winnerText();
        }
        if (player1.isAlive() && player2.isAlive()) return "Both alive";
        if (player1.isAlive())                       return p1Name() + " surviving";
        if (player2.isAlive())                       return p2Name() + " surviving";
        return winnerText();
    }

    private String winnerText() {
        if (!settings.isTwoPlayer()) {
            return "Game over - Score " + player1.getScore();
        }
        if (player1.getScore() > player2.getScore()) return p1Name() + " wins!";
        if (player2.getScore() > player1.getScore()) return p2Name() + " wins!";
        return "Draw!";
    }

    private void changeDirection(Snake snake, Direction newDirection) {
        if (!hasStarted) { startGame(); return; }
        if (countdownValue != 0) return;
        if (paused || !running || !snake.isAlive()) return;
        if (!settings.isTwoPlayer() && snake == player2) return;
        if (!snake.getDirection().isOpposite(newDirection)) {
            snake.setPendingDirection(newDirection);
        }
    }

    // -----------------------------------------------------------------
    // Rendering
    // -----------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        drawField(g2);
        drawApple(g2);
        drawSnake(g2, player1);
        if (settings.isTwoPlayer()) drawSnake(g2, player2);
        drawFieldEdge(g2);
        drawScoreBanner(g2);

        if (countdownValue != 0) {
            drawCountdown(g2);
        } else if (!hasStarted) {
            drawCenterMessage(g2, "READY?",
                    settings.isTwoPlayer()
                            ? p1Name() + ": W A S D    |    " + p2Name() + ": Arrow Keys"
                            : "Move with W A S D");
        } else if (paused) {
            drawCenterMessage(g2, "PAUSED", "Press Space or click Resume");
        } else if (!running) {
            drawGameOver(g2);
        }

        g2.dispose();
    }

    /** Bright chequered grass field — keeps the snake always visible. */
    private void drawField(Graphics2D g2) {
        // Vertical gradient base
        g2.setPaint(new GradientPaint(0, 0, FIELD_LIGHT, 0, GameConfig.HEIGHT, FIELD_DARK));
        g2.fillRect(0, 0, GameConfig.WIDTH, GameConfig.HEIGHT);

        // Soft chequer pattern (subtle alternating tiles)
        int u = GameConfig.UNIT_SIZE;
        g2.setColor(new Color(255, 255, 255, 18));
        for (int row = 0; row < GameConfig.HEIGHT / u; row++) {
            for (int col = (row % 2); col < GameConfig.WIDTH / u; col += 2) {
                g2.fillRect(col * u, row * u, u, u);
            }
        }

        // Faint grid lines
        g2.setColor(GRID_LINE);
        for (int i = 0; i <= GameConfig.WIDTH;  i += u) g2.drawLine(i, 0, i, GameConfig.HEIGHT);
        for (int i = 0; i <= GameConfig.HEIGHT; i += u) g2.drawLine(0, i, GameConfig.WIDTH, i);
    }

    /** Draws a soft inner shadow + light highlight at the field edges. */
    private void drawFieldEdge(Graphics2D g2) {
        int w = GameConfig.WIDTH, h = GameConfig.HEIGHT;
        // Top inner highlight
        g2.setPaint(new GradientPaint(0, 0, FIELD_EDGE_T, 0, 24, new Color(0, 0, 0, 0)));
        g2.fillRect(0, 0, w, 24);
        // Bottom inner shadow
        g2.setPaint(new GradientPaint(0, h - 28, new Color(0, 0, 0, 0), 0, h, FIELD_EDGE_B));
        g2.fillRect(0, h - 28, w, 28);
        // Inner border line
        g2.setColor(BORDER_IN);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawRoundRect(2, 2, w - 4, h - 4, 14, 14);
    }

    private void drawApple(Graphics2D g2) {
        long t = System.currentTimeMillis() - animStart;
        float pulse = 0.5f + 0.5f * (float) Math.sin(t / 350.0);
        int s = GameConfig.UNIT_SIZE;

        // Pulsating glow halo
        int glowSize = (int) (s * (1.7f + pulse * 0.4f));
        int gx = appleX + s / 2 - glowSize / 2;
        int gy = appleY + s / 2 - glowSize / 2;
        Color glow = new Color(255, 100, 100, 70 + (int)(pulse * 40));
        g2.setColor(glow);
        g2.fillOval(gx, gy, glowSize, glowSize);

        // Soft drop shadow
        g2.setColor(new Color(0, 0, 0, 60));
        g2.fillOval(appleX + 3, appleY + s - 5, s - 6, 4);

        // Apple body
        g2.setColor(APPLE_BODY_DK);
        g2.fillOval(appleX + 2, appleY + 5, s - 4, s - 6);
        g2.setColor(APPLE_BODY);
        g2.fillOval(appleX + 2, appleY + 4, s - 5, s - 7);
        // Highlight
        g2.setColor(APPLE_HIGHLIGHT);
        g2.fillOval(appleX + 7, appleY + 7, 6, 4);
        // Stem
        g2.setColor(APPLE_STEM);
        g2.fillRect(appleX + s/2 - 1, appleY + 2, 2, 4);
        // Leaf
        g2.setColor(APPLE_LEAF_DK);
        g2.fillOval(appleX + s/2,     appleY + 1, 8, 5);
        g2.setColor(APPLE_LEAF);
        g2.fillOval(appleX + s/2 + 1, appleY + 1, 6, 4);
    }

    /** Style applied to each player's snake. Falls back to defaults when no settings are loaded yet. */
    private SnakeStyle styleFor(Snake snake) {
        SnakeStyle s = (snake == player1)
                ? (settings != null ? settings.getStyle1() : SnakeStyle.CLASSIC)
                : (settings != null ? settings.getStyle2() : SnakeStyle.NEON);
        return s == null ? SnakeStyle.CLASSIC : s;
    }

    /** Resolved [headColor, bodyColor, bodyLight, glow] for a given style. */
    private Color[] paletteFor(SnakeStyle style) {
        return switch (style) {
            case CLASSIC -> new Color[] {
                    new Color( 36, 110,  60),  // head
                    new Color( 58, 165,  90),  // body
                    new Color(120, 220, 150),  // body light
                    new Color( 80, 240, 140, 110)  // glow
            };
            case NEON -> new Color[] {
                    new Color(255,  40, 200),
                    new Color(180,  20, 230),
                    new Color( 90, 230, 255),
                    new Color(255,  80, 230, 130)
            };
            case ROYAL -> new Color[] {
                    new Color(120,  60, 180),
                    new Color(210, 160,  40),
                    new Color(255, 230, 130),
                    new Color(255, 200,  80, 120)
            };
        };
    }

    private void drawSnake(Graphics2D g2, Snake snake) {
        if (snake.getBodyParts() <= 0) return;

        SnakeStyle style = styleFor(snake);
        Color[]    pal   = paletteFor(style);
        Color      head  = pal[0];
        Color      body  = pal[1];
        Color      bodyLt= snake.isAlive() ? pal[2] : DEAD_COLOR;
        Color      glowColor = pal[3];

        int u = GameConfig.UNIT_SIZE;

        // Glow halo under the head
        if (snake.isAlive()) {
            int hx = snake.getX()[0], hy = snake.getY()[0];
            int gs = u * 2;
            g2.setColor(glowColor);
            g2.fillOval(hx + u/2 - gs/2, hy + u/2 - gs/2, gs, gs);
        }

        // Soft drop-shadows for every segment
        g2.setColor(new Color(0, 0, 0, 55));
        for (int i = snake.getBodyParts() - 1; i >= 0; i--) {
            g2.fillRoundRect(snake.getX()[i] + 3, snake.getY()[i] + 4,
                    u - 4, u - 4, 12, 12);
        }

        // Segments — back to front so head is on top
        for (int i = snake.getBodyParts() - 1; i >= 0; i--) {
            Color c;
            Color cLt;
            if (!snake.isAlive()) {
                c   = DEAD_COLOR;
                cLt = DEAD_DARK;
            } else if (i == 0) {
                c   = head;
                cLt = bodyLt;
            } else {
                c   = shadeBody(body, i);
                cLt = bodyLt;
            }

            int sx = snake.getX()[i] + 2;
            int sy = snake.getY()[i] + 2;
            int sw = u - 4;
            int sh = u - 4;

            g2.setPaint(new GradientPaint(sx, sy, cLt, sx, sy + sh, c));

            switch (style) {
                case CLASSIC -> {
                    // Rounded glossy segments
                    g2.fillRoundRect(sx, sy, sw, sh, 14, 14);
                    g2.setColor(new Color(0, 0, 0, 90));
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.drawRoundRect(sx, sy, sw, sh, 14, 14);
                    if (snake.isAlive() && i > 0) {
                        g2.setColor(new Color(255, 255, 255, 70));
                        g2.fillRoundRect(sx + 3, sy + 3, sw - 6, 4, 6, 6);
                    }
                }
                case NEON -> {
                    // Sharp arcade squares with a bright neon outline
                    g2.fillRect(sx, sy, sw, sh);
                    if (snake.isAlive()) {
                        g2.setColor(new Color(255, 255, 255, 180));
                        g2.setStroke(new BasicStroke(1.4f));
                        g2.drawRect(sx, sy, sw - 1, sh - 1);
                        // Inner scan-line for a CRT feel
                        g2.setColor(new Color(255, 255, 255, 60));
                        g2.drawLine(sx + 2, sy + sh / 2, sx + sw - 3, sy + sh / 2);
                    } else {
                        g2.setColor(new Color(0, 0, 0, 120));
                        g2.setStroke(new BasicStroke(1f));
                        g2.drawRect(sx, sy, sw - 1, sh - 1);
                    }
                }
                case ROYAL -> {
                    // Diamond / rhombus segments with a gilded outline
                    int cx = sx + sw / 2;
                    int cy = sy + sh / 2;
                    int[] xs = { cx, sx + sw, cx, sx };
                    int[] ys = { sy, cy, sy + sh, cy };
                    g2.fillPolygon(xs, ys, 4);
                    g2.setColor(snake.isAlive()
                            ? new Color(80, 40, 10, 180)
                            : new Color(0, 0, 0, 100));
                    g2.setStroke(new BasicStroke(1.4f));
                    g2.drawPolygon(xs, ys, 4);
                    if (snake.isAlive() && i > 0) {
                        g2.setColor(new Color(255, 245, 200, 110));
                        g2.fillOval(cx - 2, cy - 2, 4, 4);
                    }
                }
            }
        }

        if (!snake.isAlive()) return;

        // ----- Head decorations: eyes + tongue -----
        int hx = snake.getX()[0], hy = snake.getY()[0];

        // Tongue
        g2.setColor(new Color(220, 50, 80));
        g2.setStroke(new BasicStroke(2f));
        switch (snake.getDirection()) {
            case RIGHT -> g2.drawLine(hx + u - 2, hy + u/2, hx + u + 6, hy + u/2);
            case LEFT  -> g2.drawLine(hx + 2,     hy + u/2, hx - 6,     hy + u/2);
            case UP    -> g2.drawLine(hx + u/2,   hy + 2,   hx + u/2,   hy - 6);
            case DOWN  -> g2.drawLine(hx + u/2,   hy + u-2, hx + u/2,   hy + u + 6);
        }

        // Eyes — white sclera + dark pupil
        int[][] eyes = switch (snake.getDirection()) {
            case RIGHT -> new int[][] {{hx + u - 9, hy + 5},     {hx + u - 9, hy + u - 11}};
            case LEFT  -> new int[][] {{hx + 3,     hy + 5},     {hx + 3,     hy + u - 11}};
            case UP    -> new int[][] {{hx + 5,     hy + 3},     {hx + u - 11, hy + 3}};
            case DOWN  -> new int[][] {{hx + 5,     hy + u - 9}, {hx + u - 11, hy + u - 9}};
        };
        for (int[] e : eyes) {
            g2.setColor(Color.WHITE);
            g2.fillOval(e[0], e[1], 6, 6);
            g2.setColor(new Color(20, 20, 30));
            int[] off = pupilOffset(snake.getDirection());
            g2.fillOval(e[0] + 1 + off[0], e[1] + 1 + off[1], 4, 4);
        }
    }

    private int[] pupilOffset(Direction d) {
        return switch (d) {
            case LEFT  -> new int[] {-1, 0};
            case RIGHT -> new int[] { 1, 0};
            case UP    -> new int[] { 0, -1};
            case DOWN  -> new int[] { 0,  1};
        };
    }

    private Color shadeBody(Color base, int index) {
        int r = Math.max(60, base.getRed()   - index * 2);
        int g = Math.max(60, base.getGreen() - index * 2);
        int b = Math.max(60, base.getBlue()  - index * 2);
        return new Color(r, g, b);
    }

    // -----------------------------------------------------------------
    // HUD overlays
    // -----------------------------------------------------------------

    private void drawScoreBanner(Graphics2D g2) {
        // Scores are now displayed by the neon score boxes in GameView.
        // Intentionally left blank to avoid duplicating the HUD.
    }

    private void drawCenterMessage(Graphics2D g2, String title, String subtitle) {
        int boxW = 540, boxH = 160;
        int x = (GameConfig.WIDTH - boxW) / 2;
        int y = (GameConfig.HEIGHT - boxH) / 2;

        g2.setColor(new Color(0, 0, 0, 180));
        g2.fillRoundRect(x, y, boxW, boxH, 28, 28);
        g2.setColor(new Color(255, 230, 140, 180));
        g2.drawRoundRect(x, y, boxW, boxH, 28, 28);

        g2.setColor(new Color(255, 230, 140));
        g2.setFont(new Font("SansSerif", Font.BOLD, 40));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(title, (GameConfig.WIDTH - fm.stringWidth(title)) / 2, y + 70);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 17));
        FontMetrics fm2 = g2.getFontMetrics();
        g2.drawString(subtitle, (GameConfig.WIDTH - fm2.stringWidth(subtitle)) / 2, y + 115);
    }

    private void drawCountdown(Graphics2D g2) {
        // Dim
        g2.setColor(new Color(0, 0, 0, 120));
        g2.fillRect(0, 0, GameConfig.WIDTH, GameConfig.HEIGHT);

        String text  = countdownValue > 0 ? String.valueOf(countdownValue) : "GO!";
        Color  color = countdownValue > 0
                ? new Color(255, 220, 90)
                : new Color(140, 255, 170);

        long  elapsed = System.currentTimeMillis() - countdownChangedAt;
        float t       = Math.min(1f, elapsed / 600f);
        float scale   = 0.6f + (1f - (1f - t) * (1f - t)) * 0.6f;

        int  baseSize = countdownValue > 0 ? 200 : 150;
        Font font     = new Font("SansSerif", Font.BOLD, (int) (baseSize * scale));
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(text);
        int tx = (GameConfig.WIDTH - tw) / 2;
        int ty = GameConfig.HEIGHT / 2 + fm.getAscent() / 3;

        // Glow halo
        int haloSize = (int) (280 * scale);
        float[] dist = {0f, 1f};
        Color   c0   = new Color(color.getRed(), color.getGreen(), color.getBlue(), 130);
        Color   c1   = new Color(color.getRed(), color.getGreen(), color.getBlue(),   0);
        RadialGradientPaint halo = new RadialGradientPaint(
                GameConfig.WIDTH / 2f, GameConfig.HEIGHT / 2f,
                haloSize, dist, new Color[]{c0, c1});
        g2.setPaint(halo);
        g2.fillOval(GameConfig.WIDTH/2 - haloSize, GameConfig.HEIGHT/2 - haloSize,
                    haloSize * 2, haloSize * 2);

        if (t > 0.7f) {
            float alpha = Math.max(0f, 1f - (t - 0.7f) / 0.3f);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        }
        // Shadow + main
        g2.setColor(new Color(0, 0, 0, 150));
        g2.drawString(text, tx + 4, ty + 4);
        g2.setColor(color);
        g2.drawString(text, tx, ty);
    }

    private void drawGameOver(Graphics2D g2) {
        int boxW = 560, boxH = 210;
        int x = (GameConfig.WIDTH - boxW) / 2;
        int y = (GameConfig.HEIGHT - boxH) / 2;

        g2.setColor(new Color(0, 0, 0, 195));
        g2.fillRoundRect(x, y, boxW, boxH, 28, 28);
        g2.setColor(new Color(255, 120, 120, 160));
        g2.drawRoundRect(x, y, boxW, boxH, 28, 28);

        String title    = winnerText();
        String scoreTxt = settings.isTwoPlayer()
                ? p1Name() + ": " + player1.getScore() + "    " + p2Name() + ": " + player2.getScore()
                : "Final score: " + player1.getScore();
        String hint     = "Press Restart or Enter to play again";

        g2.setColor(new Color(255, 130, 130));
        g2.setFont(new Font("SansSerif", Font.BOLD, 36));
        FontMetrics fmT = g2.getFontMetrics();
        g2.drawString(title, (GameConfig.WIDTH - fmT.stringWidth(title)) / 2, y + 70);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 22));
        FontMetrics fmS = g2.getFontMetrics();
        g2.drawString(scoreTxt, (GameConfig.WIDTH - fmS.stringWidth(scoreTxt)) / 2, y + 120);

        g2.setColor(new Color(210, 220, 235));
        g2.setFont(new Font("SansSerif", Font.PLAIN, 15));
        FontMetrics fmH = g2.getFontMetrics();
        g2.drawString(hint, (GameConfig.WIDTH - fmH.stringWidth(hint)) / 2, y + 165);
    }

    // -----------------------------------------------------------------
    // Timer tick
    // -----------------------------------------------------------------

    @Override
    public void actionPerformed(ActionEvent e) {
        if (running && !paused) moveSnakes();
    }
}
