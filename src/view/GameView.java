package view;

import model.GameConfig;
import model.GameSettings;
import model.HighScoreManager;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.ActionListener;

/**
 * Top-level window. Hosts three "cards":
 *   1. {@link MenuPanel}      — main menu (1P / 2P)
 *   2. {@link SettingsPanel}  — pre-game settings &amp; profile
 *   3. "Play" panel           — {@link GamePanel} + neon arcade sidebar
 *
 * The play screen is restyled to a neon arcade aesthetic: dark navy backdrop
 * with cyan/green neon outlines, big glowing score boxes, a centered GAME TIME
 * pill, and a vertical neon control rack (Pause / Stop / Back to Main).
 */
public class GameView extends JFrame implements GamePanelListener {

    private static final String CARD_MENU     = "MENU";
    private static final String CARD_SETTINGS = "SETTINGS";
    private static final String CARD_PLAY     = "PLAY";

    // ---- Neon palette ------------------------------------------------------
    private static final Color BG_TOP      = new Color(11, 16, 30);
    private static final Color BG_BOT      = new Color(4,  6,  14);
    private static final Color GRID_LINE   = new Color(60,  90, 130, 55);
    private static final Color CARD_FILL   = new Color(10, 18, 30, 220);
    private static final Color CARD_FILL_2 = new Color(16, 24, 40, 230);

    private static final Color NEON_GREEN  = new Color(120, 255, 170);
    private static final Color NEON_CYAN   = new Color( 90, 220, 255);
    private static final Color NEON_PINK   = new Color(255, 110, 200);
    private static final Color NEON_RED    = new Color(255,  90, 110);
    private static final Color NEON_YELLOW = new Color(255, 220,  90);

    private final CardLayout cards = new CardLayout();
    private final JPanel     root  = new JPanel(cards);

    private final MenuPanel     menuPanel     = new MenuPanel();
    private final SettingsPanel settingsPanel = new SettingsPanel();

    private final JButton btnSinglePlayer = SettingsPanel.createMenuButton("SINGLE PLAYER", ResourceManager.snakeIcon);
    private final JButton btnTwoPlayers   = SettingsPanel.createMenuButton("TWO PLAYERS",   null);
    private final JButton btnHowToPlay    = SettingsPanel.createMenuButton("INTRUCTIONS",  null);

    // In-game widgets (neon).
    private final JLabel  player1ScoreValue = new JLabel("0", SwingConstants.CENTER);
    private final JLabel  player2ScoreValue = new JLabel("0", SwingConstants.CENTER);
    private JLabel        player1ScoreTitle;
    private JLabel        player2ScoreTitle;
    private JLabel        controlsHint;
    private final JLabel  statusValue       = new JLabel("READY", SwingConstants.CENTER);
    private final JLabel  gameTimeValue     = new JLabel("00:00", SwingConstants.CENTER);

    private final JButton pauseButton   = makeNeonButton("PAUSE",       "GAME",  NEON_YELLOW);
    private final JButton restartButton = makeNeonButton("STOP",        "GAME",  NEON_CYAN);
    private final JButton menuButton    = makeNeonButton("BACK TO",     "MAIN",  NEON_PINK);

    // Hidden — kept so controller code that pokes the slider still compiles.
    private final javax.swing.JSlider speedSlider = new javax.swing.JSlider(1, 10, 5);

    private final GamePanel    gamePanel;
    private final GameSettings settings;

    // Elapsed game time tracking
    private long  matchStartMs = 0L;
    private long  pausedAccum  = 0L;
    private long  pauseStartMs = 0L;
    private boolean clockRunning = false;
    private final Timer clockTimer;

    public GameView(GameSettings settings) {
        super("Snake King - Classic Arcade");
        this.settings = settings;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1080, 780);
        setMinimumSize(new Dimension(980, 720));
        setLocationRelativeTo(null);

        gamePanel = new GamePanel(this, settings);

        buildMenuCard();
        root.add(settingsPanel, CARD_SETTINGS);

        JPanel playCard = buildPlayCard();
        root.add(playCard, CARD_PLAY);

        getContentPane().setBackground(BG_BOT);
        add(root);
        cards.show(root, CARD_MENU);

        clockTimer = new Timer(500, e -> refreshClock());
        clockTimer.start();
    }

    // -----------------------------------------------------------------
    // Public API used by the controller
    // -----------------------------------------------------------------

    public void showMenu()     { cards.show(root, CARD_MENU);     }
    public void showSettings() { cards.show(root, CARD_SETTINGS); }
    public void showPlay()     {
        cards.show(root, CARD_PLAY);
        refreshPlayerLabels();
        gamePanel.requestFocusInWindow();
        // Reset clock when entering play screen
        matchStartMs = System.currentTimeMillis();
        pausedAccum  = 0L;
        pauseStartMs = 0L;
        clockRunning = true;
        gameTimeValue.setText("00:00");
    }

    /** Refresh score-box titles and the keyboard hint with the latest names. */
    private void refreshPlayerLabels() {
        String n1 = (settings.getPlayerName1() == null || settings.getPlayerName1().trim().isEmpty())
                ? "PLAYER 1" : settings.getPlayerName1().trim().toUpperCase();
        String n2 = (settings.getPlayerName2() == null || settings.getPlayerName2().trim().isEmpty())
                ? "PLAYER 2" : settings.getPlayerName2().trim().toUpperCase();
        if (player1ScoreTitle != null) player1ScoreTitle.setText(n1 + " SCORE");
        if (player2ScoreTitle != null) player2ScoreTitle.setText(n2 + " SCORE");
        if (controlsHint != null) {
            controlsHint.setText(settings.isTwoPlayer()
                    ? n1 + " \u25B8 W A S D    \u2756    " + n2 + " \u25B8 \u2190 \u2191 \u2193 \u2192    \u2756    SPACE pause"
                    : "MOVE \u25B8 W A S D    \u2756    SPACE pause    \u2756    ENTER restart");
        }
    }

    /** Reset the GAME TIME clock back to 00:00 (used by Restart/ENTER). */
    public void resetClock() {
        matchStartMs = System.currentTimeMillis();
        pausedAccum  = 0L;
        pauseStartMs = 0L;
        clockRunning = true;
        gameTimeValue.setText("00:00");
    }

    public SettingsPanel getSettingsPanel() { return settingsPanel; }
    public GamePanel     getGamePanel()     { return gamePanel; }

    public void addSinglePlayerListener(ActionListener l) { btnSinglePlayer.addActionListener(l); }
    public void addTwoPlayersListener  (ActionListener l) { btnTwoPlayers.addActionListener(l);   }
    public void addHowToPlayListener   (ActionListener l) { btnHowToPlay.addActionListener(l);    }
    public void addPauseButtonListener (ActionListener l) { pauseButton.addActionListener(l);     }
    public void addRestartButtonListener(ActionListener l){ restartButton.addActionListener(l);   }
    public void addBackToMenuListener  (ActionListener l) { menuButton.addActionListener(l);      }
    public void addStartButtonListener (ActionListener l) { /* no-op (auto-start) */ }

    public javax.swing.JSlider getSpeedSlider() { return speedSlider; }
    public int getSpeedSliderValue()            { return speedSlider.getValue(); }

    // -----------------------------------------------------------------
    // Card 1 — Main menu
    // -----------------------------------------------------------------

    private void buildMenuCard() {
        menuPanel.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.gridx  = 0;

        btnSinglePlayer.setPreferredSize(new Dimension(360, 64));
        btnTwoPlayers  .setPreferredSize(new Dimension(360, 64));

        gbc.gridy = 1; menuPanel.add(btnSinglePlayer, gbc);
        gbc.gridy = 2; menuPanel.add(btnTwoPlayers,   gbc);

        btnHowToPlay.setPreferredSize(new Dimension(360, 64));
        gbc.gridy = 3; menuPanel.add(btnHowToPlay, gbc);
        btnHowToPlay.addActionListener(e -> showHowToPlayDialog());

        root.add(menuPanel, CARD_MENU);
    }

    /** Pop-up dialog showing how to play (controls, rules, tips). */
    private void showHowToPlayDialog() {
        final javax.swing.JDialog dialog = new javax.swing.JDialog(this, "INTRUCTIONS", true);
        dialog.setSize(640, 520);
        dialog.setLocationRelativeTo(this);

        JPanel content = new JPanel(new BorderLayout(0, 12)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                g2.setPaint(new GradientPaint(0, 0, BG_TOP, 0, h, BG_BOT));
                g2.fillRect(0, 0, w, h);
                g2.setColor(GRID_LINE);
                for (int x = 0; x < w; x += 28) g2.drawLine(x, 0, x, h);
                for (int y = 0; y < h; y += 28) g2.drawLine(0, y, w, y);
                g2.dispose();
            }
        };
        content.setBorder(new javax.swing.border.EmptyBorder(20, 25, 20, 25));

        JLabel title = new JLabel("INTRUCTIONS", SwingConstants.CENTER);
        title.setForeground(NEON_GREEN);
        title.setFont(ResourceManager.pixelFont.deriveFont(28f));
        content.add(title, BorderLayout.NORTH);

        StringBuilder sb = new StringBuilder();
        sb.append("MỤC TIÊU\n");
        sb.append("  Điều khiển con rắn ăn táo để lớn lên càng dài càng tốt.\n");
        sb.append("  Tránh đâm vào tường hoặc vào chính thân mình.\n\n");
        sb.append("ĐIỀU KHIỂN\n");
        sb.append("  NGƯỜI CHƠI 1 :  W  A  S  D   (Lên / Trái / Xuống / Phải)\n");
        sb.append("  NGƯỜI CHƠI 2 :  Phím mũi tên (Lên / Trái / Xuống / Phải)\n");
        sb.append("  SPACE        :  Tạm dừng / Tiếp tục\n");
        sb.append("  ENTER        :  Chơi lại ván hiện tại\n\n");
        sb.append("LUẬT CHƠI\n");
        sb.append("  - Mỗi quả táo ăn được sẽ tăng điểm và độ dài của rắn.\n");
        sb.append("  - Trò chơi kết thúc khi rắn đâm vào tường hoặc thân mình.\n");
        sb.append("  - Ở chế độ 2 NGƯỜI CHƠI, người còn sống cuối cùng sẽ thắng.\n\n");
        sb.append("MẸO CHƠI\n");
        sb.append("  - Hãy tính trước hướng đi, đừng chỉ chạy theo táo.\n");
        sb.append("  - Ở chế độ 2 người, tận dụng mép bản đồ để bẫy đối thủ.\n");
        sb.append("  - Điều chỉnh TỐC ĐỘ trong phần Cài đặt cho phù hợp.\n\n");
        sb.append("CHÚC BẠN CHƠI VUI VẺ!");

        javax.swing.JTextArea guide = new javax.swing.JTextArea(sb.toString());
        guide.setEditable(false);
        guide.setOpaque(false);
        guide.setForeground(Color.WHITE);
        guide.setFont(new Font("Monospaced", Font.PLAIN, 13));
        guide.setLineWrap(true);
        guide.setWrapStyleWord(true);
        guide.setBorder(new javax.swing.border.EmptyBorder(12, 14, 12, 14));

        javax.swing.JScrollPane sp = new javax.swing.JScrollPane(guide);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setBorder(javax.swing.BorderFactory.createLineBorder(NEON_GREEN, 2));
        content.add(sp, BorderLayout.CENTER);

        JButton close = SettingsPanel.createNeonButton("BACK", true);
        close.setPreferredSize(new Dimension(220, 56));
        close.addActionListener(e -> dialog.dispose());
        JPanel south = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER));
        south.setOpaque(false);
        south.add(close);
        content.add(south, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.setVisible(true);
    }

    // -----------------------------------------------------------------
    // Card 3 — Play screen (neon arcade)
    // -----------------------------------------------------------------

    private JPanel buildPlayCard() {
        JPanel play = new JPanel(new BorderLayout(18, 14)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                // Deep navy gradient
                g2.setPaint(new GradientPaint(0, 0, BG_TOP, 0, h, BG_BOT));
                g2.fillRect(0, 0, w, h);
                // Subtle dot/grid background
                g2.setColor(GRID_LINE);
                for (int x = 0; x < w; x += 28) g2.drawLine(x, 0, x, h);
                for (int y = 0; y < h; y += 28) g2.drawLine(0, y, w, y);
                // Soft cyan glow at center
                RadialGradientPaint rg = new RadialGradientPaint(
                        w / 2f, h / 2f, Math.max(w, h) * 0.55f,
                        new float[]{0f, 1f},
                        new Color[]{new Color(40, 120, 200, 60), new Color(0, 0, 0, 0)});
                g2.setPaint(rg);
                g2.fillRect(0, 0, w, h);
                g2.dispose();
            }
        };
        play.setBorder(new EmptyBorder(14, 22, 14, 22));

        play.add(buildHeader(), BorderLayout.NORTH);
        play.add(buildArenaArea(), BorderLayout.CENTER);
        play.add(buildControlColumn(), BorderLayout.EAST);
        return play;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(6, 4, 6, 4));

        JLabel title = new JLabel("SNAKE KING  ◆  CLASSIC ARCADE");
        title.setForeground(NEON_GREEN);
        title.setFont(new Font("Monospaced", Font.BOLD, 24));

        String hn1 = (settings.getPlayerName1() == null || settings.getPlayerName1().trim().isEmpty())
                ? "P1" : settings.getPlayerName1().trim().toUpperCase();
        String hn2 = (settings.getPlayerName2() == null || settings.getPlayerName2().trim().isEmpty())
                ? "P2" : settings.getPlayerName2().trim().toUpperCase();
        controlsHint = new JLabel(settings.isTwoPlayer()
                ? hn1 + " \u25B8 W A S D    \u2756    " + hn2 + " \u25B8 \u2190 \u2191 \u2193 \u2192    \u2756    SPACE pause"
                : "MOVE \u25B8 W A S D    \u2756    SPACE pause    \u2756    ENTER restart");
        controlsHint.setForeground(new Color(140, 200, 230));
        controlsHint.setFont(new Font("Monospaced", Font.PLAIN, 12));
        controlsHint.setHorizontalAlignment(SwingConstants.RIGHT);

        header.add(title, BorderLayout.WEST);
        header.add(controlsHint, BorderLayout.EAST);
        return header;
    }

    /** Center area: top neon score row + the playfield framed by a neon card. */
    private JPanel buildArenaArea() {
        JPanel arena = new JPanel(new BorderLayout(0, 12));
        arena.setOpaque(false);

        // ---- Top: P1 SCORE | (GAME TIME pill) | P2 SCORE -------------------
        JPanel scoreRow = new JPanel(new GridBagLayout());
        scoreRow.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weighty = 0;

        String n1 = (settings.getPlayerName1() == null || settings.getPlayerName1().trim().isEmpty())
                ? "PLAYER 1" : settings.getPlayerName1().trim().toUpperCase();
        String n2 = (settings.getPlayerName2() == null || settings.getPlayerName2().trim().isEmpty())
                ? "PLAYER 2" : settings.getPlayerName2().trim().toUpperCase();
        player1ScoreTitle = new JLabel(n1 + " SCORE");
        player2ScoreTitle = new JLabel(n2 + " SCORE");
        JPanel p1Box = neonScoreBox(player1ScoreTitle, player1ScoreValue, NEON_GREEN);
        JPanel p2Box = neonScoreBox(player2ScoreTitle, player2ScoreValue, NEON_CYAN);
        JPanel timePill = neonTimePill(gameTimeValue);

        c.gridy = 0;
        c.gridx = 0; c.weightx = 1; c.insets = new Insets(0, 0, 0, 8);
        scoreRow.add(p1Box, c);

        c.gridx = 1; c.weightx = 0; c.insets = new Insets(0, 8, 0, 8);
        scoreRow.add(timePill, c);

        c.gridx = 2; c.weightx = 1; c.insets = new Insets(0, 8, 0, 0);
        // Always show P2 SCORE on the right (mirrors P1 SCORE), no STATUS box.
        scoreRow.add(p2Box, c);

        arena.add(scoreRow, BorderLayout.NORTH);

        // ---- Playfield framed by neon card --------------------------------
        JPanel field = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                // Dark inner card
                g2.setPaint(new GradientPaint(0, 0, CARD_FILL, 0, h, CARD_FILL_2));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 24, 24);
                // Outer neon glow
                for (int i = 4; i >= 1; i--) {
                    g2.setColor(new Color(120, 255, 170, 18 * (5 - i)));
                    g2.drawRoundRect(i, i, w - 1 - i * 2, h - 1 - i * 2, 22, 22);
                }
                // Crisp neon outline
                g2.setColor(NEON_GREEN);
                g2.drawRoundRect(0, 0, w - 1, h - 1, 24, 24);
                g2.dispose();
            }
        };
        field.setOpaque(false);
        field.setBorder(new EmptyBorder(14, 14, 14, 14));
        field.add(gamePanel);

        arena.add(field, BorderLayout.CENTER);

        // ---- Bottom: control hint badges ----------------------------------
        JPanel hints = new JPanel(new GridBagLayout());
        hints.setOpaque(false);
        hints.setBorder(new EmptyBorder(4, 0, 0, 0));
        GridBagConstraints hc = new GridBagConstraints();
        hc.insets = new Insets(0, 6, 0, 6);
        hc.gridy = 0;

        hc.gridx = 0; hints.add(keyBadge("W"), hc);
        hc.gridx = 1; hints.add(keyBadge("A"), hc);
        hc.gridx = 2; hints.add(keyBadge("S"), hc);
        hc.gridx = 3; hints.add(keyBadge("D"), hc);
        hc.gridx = 4; hc.insets = new Insets(0, 22, 0, 6);
        hints.add(new JLabel(" "), hc);
        if (settings.isTwoPlayer()) {
            hc.insets = new Insets(0, 6, 0, 6);
            hc.gridx = 5; hints.add(keyBadge("\u2190"), hc);
            hc.gridx = 6; hints.add(keyBadge("\u2191"), hc);
            hc.gridx = 7; hints.add(keyBadge("\u2193"), hc);
            hc.gridx = 8; hints.add(keyBadge("\u2192"), hc);
        }
        arena.add(hints, BorderLayout.SOUTH);

        return arena;
    }

    private JPanel neonScoreBox(JLabel t, JLabel value, Color neon) {
        JPanel p = new JPanel(new BorderLayout(0, 2)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                g2.setColor(new Color(8, 14, 24, 235));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 18, 18);
                // Glow
                for (int i = 3; i >= 1; i--) {
                    g2.setColor(new Color(neon.getRed(), neon.getGreen(), neon.getBlue(), 22 * (4 - i)));
                    g2.drawRoundRect(i, i, w - 1 - i * 2, h - 1 - i * 2, 16, 16);
                }
                g2.setColor(neon);
                g2.drawRoundRect(0, 0, w - 1, h - 1, 18, 18);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 18, 10, 18));
        p.setPreferredSize(new Dimension(240, 76));

        t.setForeground(new Color(neon.getRed(), neon.getGreen(), neon.getBlue(), 220));
        t.setFont(new Font("Monospaced", Font.BOLD, 13));

        value.setForeground(neon);
        value.setFont(new Font("Monospaced", Font.BOLD, 30));
        value.setHorizontalAlignment(SwingConstants.LEFT);

        p.add(t,     BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    private JPanel neonTimePill(JLabel value) {
        JPanel p = new JPanel(new BorderLayout(0, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                g2.setColor(new Color(8, 14, 24, 235));
                g2.fillRoundRect(0, 0, w - 1, h - 1, h, h);
                for (int i = 3; i >= 1; i--) {
                    g2.setColor(new Color(200, 220, 255, 22 * (4 - i)));
                    g2.drawRoundRect(i, i, w - 1 - i * 2, h - 1 - i * 2, h - i * 2, h - i * 2);
                }
                g2.setColor(new Color(200, 220, 255));
                g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(8, 22, 8, 22));
        p.setPreferredSize(new Dimension(220, 56));

        JLabel head = new JLabel("GAME TIME", SwingConstants.CENTER);
        head.setForeground(new Color(180, 210, 240));
        head.setFont(new Font("Monospaced", Font.BOLD, 11));
        value.setForeground(Color.WHITE);
        value.setFont(new Font("Monospaced", Font.BOLD, 20));

        p.add(head,  BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    private JLabel keyBadge(String key) {
        JLabel l = new JLabel(key, SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                g2.setColor(new Color(10, 18, 30, 230));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
                g2.setColor(new Color(120, 255, 170, 180));
                g2.drawRoundRect(0, 0, w - 1, h - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        l.setOpaque(false);
        l.setForeground(NEON_GREEN);
        l.setFont(new Font("Monospaced", Font.BOLD, 14));
        l.setPreferredSize(new Dimension(34, 30));
        return l;
    }

    // -----------------------------------------------------------------
    // Right column — neon control rack (Pause / Stop / Back to Main)
    // -----------------------------------------------------------------

    private JPanel buildControlColumn() {
        JPanel control = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                g2.setPaint(new GradientPaint(0, 0, CARD_FILL, 0, h, CARD_FILL_2));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 22, 22);
                // Neon outline
                for (int i = 3; i >= 1; i--) {
                    g2.setColor(new Color(120, 255, 170, 22 * (4 - i)));
                    g2.drawRoundRect(i, i, w - 1 - i * 2, h - 1 - i * 2, 20, 20);
                }
                g2.setColor(NEON_GREEN);
                g2.drawRoundRect(0, 0, w - 1, h - 1, 22, 22);
                g2.dispose();
            }
        };
        control.setOpaque(false);
        control.setLayout(new BoxLayout(control, BoxLayout.Y_AXIS));
        control.setBorder(new EmptyBorder(20, 18, 20, 18));
        control.setPreferredSize(new Dimension(190, GameConfig.HEIGHT));

        JLabel header = new JLabel("GAME", SwingConstants.CENTER);
        header.setForeground(NEON_GREEN);
        header.setFont(new Font("Monospaced", Font.BOLD, 16));
        header.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel header2 = new JLabel("CONTROLS", SwingConstants.CENTER);
        header2.setForeground(NEON_GREEN);
        header2.setFont(new Font("Monospaced", Font.BOLD, 16));
        header2.setAlignmentX(Component.CENTER_ALIGNMENT);
        control.add(header);
        control.add(header2);
        control.add(Box.createVerticalStrut(18));

        pauseButton.setEnabled(false);
        restartButton.setEnabled(false);
        for (JButton b : new JButton[]{pauseButton, restartButton, menuButton}) {
            b.setAlignmentX(Component.CENTER_ALIGNMENT);
            control.add(b);
            control.add(Box.createVerticalStrut(14));
        }

        control.add(Box.createVerticalGlue());
        JLabel footer = new JLabel("◆ SK ARCADE ◆", SwingConstants.CENTER);
        footer.setForeground(new Color(120, 200, 220, 180));
        footer.setFont(new Font("Monospaced", Font.PLAIN, 11));
        footer.setAlignmentX(Component.CENTER_ALIGNMENT);
        control.add(footer);
        return control;
    }

    /** Stacked-text neon button: top word + bottom word, with glow. */
    private static JButton makeNeonButton(String top, String bottom, Color neon) {
        JButton b = new JButton("<html><div style='text-align:center;line-height:1.05;'>"
                + top + "<br>" + bottom + "</div></html>") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                boolean hover = getModel().isRollover() && isEnabled();
                int alpha = hover ? 250 : 220;
                g2.setColor(new Color(8, 14, 24, alpha));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 16, 16);
                int rings = hover ? 5 : 4;
                for (int i = rings; i >= 1; i--) {
                    int a = isEnabled() ? 26 * (rings + 1 - i) : 8 * (rings + 1 - i);
                    g2.setColor(new Color(neon.getRed(), neon.getGreen(), neon.getBlue(), a));
                    g2.drawRoundRect(i, i, w - 1 - i * 2, h - 1 - i * 2, 14, 14);
                }
                g2.setColor(isEnabled() ? neon : new Color(neon.getRed(), neon.getGreen(), neon.getBlue(), 90));
                g2.drawRoundRect(0, 0, w - 1, h - 1, 16, 16);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setForeground(neon);
        b.setFont(new Font("Monospaced", Font.BOLD, 14));
        b.setMaximumSize(new Dimension(150, 78));
        b.setPreferredSize(new Dimension(150, 78));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    // -----------------------------------------------------------------
    // Clock
    // -----------------------------------------------------------------

    private void refreshClock() {
        if (matchStartMs == 0) return;
        long now = System.currentTimeMillis();
        long elapsed;
        if (clockRunning) {
            elapsed = now - matchStartMs - pausedAccum;
        } else {
            elapsed = pauseStartMs - matchStartMs - pausedAccum;
        }
        if (elapsed < 0) elapsed = 0;
        long s = elapsed / 1000;
        gameTimeValue.setText(String.format("%02d:%02d", s / 60, s % 60));
    }

    // -----------------------------------------------------------------
    // GamePanelListener
    // -----------------------------------------------------------------

    @Override
    public void updateScores(int p1, int p2) {
        player1ScoreValue.setText(String.valueOf(p1));
        player2ScoreValue.setText(String.valueOf(p2));
    }

    @Override
    public void updateStatus(String text) {
        statusValue.setText("<html><div style='text-align:center;'>"
                + text.toUpperCase() + "</div></html>");
    }

    @Override
    public void updateButtons(boolean running, boolean paused) {
        pauseButton.setEnabled(running);
        restartButton.setEnabled(true);
        pauseButton.setText("<html><div style='text-align:center;line-height:1.05;'>"
                + (paused ? "RESUME" : "PAUSE") + "<br>GAME</div></html>");

        // Track pause time so the GAME TIME pill freezes during pause.
        if (paused && clockRunning) {
            clockRunning  = false;
            pauseStartMs  = System.currentTimeMillis();
        } else if (!paused && !clockRunning && matchStartMs > 0) {
            pausedAccum  += System.currentTimeMillis() - pauseStartMs;
            clockRunning  = true;
        }
    }

    @Override
    public void onGameOver(int p1, int p2, boolean twoPlayer) {
        clockRunning = false;
        if (pauseStartMs == 0) pauseStartMs = System.currentTimeMillis();

        HighScoreManager.Mode mode = twoPlayer
                ? HighScoreManager.Mode.TWO_PLAYER
                : HighScoreManager.Mode.ONE_PLAYER;
        HighScoreManager.addEntry(mode, settings.getPlayerName1(), p1,
                settings.getStyle1() == null ? "CLASSIC" : settings.getStyle1().name());
        if (twoPlayer) {
            HighScoreManager.addEntry(mode, settings.getPlayerName2(), p2,
                    settings.getStyle2() == null ? "NEON" : settings.getStyle2().name());
        }
        settingsPanel.refreshScoreboard(mode);
    }
}
