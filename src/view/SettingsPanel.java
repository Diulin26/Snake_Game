package view;

import model.GameSettings;
import model.HighScoreManager;
import model.HighScoreManager.Mode;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionListener;

/**
 * Settings / profile screen shown after the user picks 1P or 2P from the menu.
 *
 * <p>Three-column layout:
 * <ul>
 *   <li>LEFT — player options (name, snake style); P2 box hidden in 1P mode</li>
 *   <li>CENTER — gameplay (speed slider) and audio (sound / music toggles)</li>
 *   <li>RIGHT — scoreboard and stats</li>
 * </ul>
 * Bottom row holds the BACK and PLAY GAME buttons.
 *
 * <p>The panel is purely a view: it exposes getters for the entered values
 * and {@code add*Listener} methods so the controller can wire actions.
 */
public class SettingsPanel extends JPanel {

    // ----- Theme -----
    private static final Color TITLE_GREEN = new Color(57, 255, 20);
    private static final Color BORDER_BLUE = new Color(30, 50, 70);
    private static final Color LABEL_YEL   = new Color(255, 255, 150);
    private static final Color BG_BLACK    = Color.BLACK;
    private static final Color GRID_DARK   = new Color(20, 20, 20);

    // ----- State / inputs (read by the controller) -----
    private final JTextField  txtPlayer1 = new JTextField(15);
    private final JTextField  txtPlayer2 = new JTextField(15);
    private JComboBox<String> cmbStyle1;
    private JComboBox<String> cmbStyle2;
    private final JSlider     sliderSpeed = new JSlider(1, 10, 5);
    private final JCheckBox   chkSound    = createToggle("SOUND");
    private final JCheckBox   chkMusic    = createToggle("MUSIC");
    private final JButton     btnPlay     = createNeonButton("PLAY GAME", false);
    private final JButton     btnBack     = createNeonButton("BACK",     true);

    private JPanel  player2Box;     // hidden in single-player mode
    private JTable  scoreTable;     // populated by setScoreboardData
    private JPanel  yourBestGroup;  // updated by refreshScoreboard
    private JPanel  yourBestList;   // inner rows of the YOUR BEST card
    private Mode    currentMode = Mode.ONE_PLAYER;

    public SettingsPanel() {
        setLayout(new BorderLayout());
        add(buildContent(), BorderLayout.CENTER);
        // Load real saved scores for the default (1-player) mode.
        refreshScoreboard(Mode.ONE_PLAYER);
    }

    // -----------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------

    public String  getPlayer1Name() { return txtPlayer1.getText(); }
    public String  getPlayer2Name() { return txtPlayer2.getText(); }
    public model.SnakeStyle getPlayer1Style() {
        return model.SnakeStyle.fromLabel(cmbStyle1 == null ? null : (String) cmbStyle1.getSelectedItem());
    }
    public model.SnakeStyle getPlayer2Style() {
        return model.SnakeStyle.fromLabel(cmbStyle2 == null ? null : (String) cmbStyle2.getSelectedItem());
    }
    public int     getSpeed()       { return sliderSpeed.getValue(); }
    public boolean isSoundOn()      { return chkSound.isSelected(); }
    public boolean isMusicOn()      { return chkMusic.isSelected(); }

    public void addPlayListener(ActionListener l) { btnPlay.addActionListener(l); }
    public void addBackListener(ActionListener l) { btnBack.addActionListener(l); }
    public void addSoundToggleListener(java.awt.event.ActionListener l) { chkSound.addActionListener(l); }
    public void addMusicToggleListener(java.awt.event.ActionListener l) { chkMusic.addActionListener(l); }

    /** Show or hide the Player 2 input box and update name field defaults. */
    public void setTwoPlayerMode(boolean twoPlayer) {
        if (player2Box != null) {
            player2Box.setVisible(twoPlayer);
            player2Box.getParent().revalidate();
            player2Box.getParent().repaint();
        }
        // Whenever the user opens the settings screen for a given mode,
        // load the matching high-score file.
        refreshScoreboard(twoPlayer ? Mode.TWO_PLAYER : Mode.ONE_PLAYER);
    }

    /**
     * Reload the top-3 records from the file for the given mode and update
     * both the scoreboard table and the "YOUR BEST" stat box.
     */
    public void refreshScoreboard(Mode mode) {
        currentMode = mode;
        java.util.List<HighScoreManager.Entry> top =
                HighScoreManager.loadTop(mode, 3);
        setScoreboardData(HighScoreManager.toRows(top));
        HighScoreManager.Entry best = top.isEmpty() ? null : top.get(0);
        int bestScore = best == null ? 0 : best.score;
        if (yourBestGroup != null) {
            yourBestGroup.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createTitledBorder(
                            BorderFactory.createLineBorder(BORDER_BLUE, 2, true),
                            "YOUR BEST: " + bestScore,
                            TitledBorder.CENTER, TitledBorder.TOP,
                            ResourceManager.pixelFont.deriveFont(14f),
                            LABEL_YEL),
                    BorderFactory.createEmptyBorder(5, 5, 5, 5)));
            yourBestGroup.repaint();
        }
        updateYourBestList(best);
    }

    /** Rebuild the YOUR BEST info rows from the current top-1 entry. */
    private void updateYourBestList(HighScoreManager.Entry best) {
        if (yourBestList == null) return;
        yourBestList.removeAll();
        if (best == null) {
            JLabel empty = new JLabel("NO RECORD YET", SwingConstants.CENTER);
            empty.setForeground(new Color(180, 200, 220));
            empty.setFont(ResourceManager.pixelFont.deriveFont(11f));
            empty.setAlignmentX(Component.CENTER_ALIGNMENT);
            yourBestList.add(Box.createVerticalStrut(20));
            yourBestList.add(empty);
        } else {
            String[][] info = {
                { "RANK:",       "#1" },
                { "PLAYER:",     best.name == null || best.name.isEmpty() ? "-" : best.name },
                { "BEST SCORE:", String.valueOf(best.score) },
                { "STYLE:",      best.style == null || best.style.isEmpty() ? "-" : best.style }
            };
            for (String[] s : info) {
                JPanel row = new JPanel(new BorderLayout());
                row.setOpaque(false);
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

                JLabel name  = new JLabel(s[0]);
                name.setForeground(new Color(180, 200, 220));
                name.setFont(ResourceManager.pixelFont.deriveFont(11f));

                JLabel value = new JLabel(s[1]);
                value.setForeground(Color.WHITE);
                value.setFont(ResourceManager.pixelFont.deriveFont(11f));

                row.add(name,  BorderLayout.WEST);
                row.add(value, BorderLayout.EAST);
                yourBestList.add(row);
                yourBestList.add(Box.createVerticalStrut(10));
            }
        }
        yourBestList.revalidate();
        yourBestList.repaint();
    }

    /** Pre-fill the input fields from the model. */
    public void prefillFromSettings(GameSettings s) {
        txtPlayer1.setText(s.getPlayerName1());
        txtPlayer2.setText(s.getPlayerName2());
        sliderSpeed.setValue(s.getSpeed());
        chkSound.setSelected(s.isSoundEnabled());
        chkMusic.setSelected(s.isMusicEnabled());
    }

    /** Replace the scoreboard rows. Useful when wiring to a real DB later. */
    public void setScoreboardData(String[][] rows) {
        DefaultTableModel m = new DefaultTableModel(
                new String[] { "RANK", "PLAYER", "SCORE", "STYLE" }, 0);
        for (String[] r : rows) m.addRow(r);
        scoreTable.setModel(m);
        styleScoreTable();
        scoreTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        scoreTable.getColumnModel().getColumn(1).setPreferredWidth(120);
        scoreTable.getColumnModel().getColumn(2).setPreferredWidth(80);
        scoreTable.getColumnModel().getColumn(3).setPreferredWidth(100);
    }

    // -----------------------------------------------------------------
    // Layout — keeps the original 3-column visual identity
    // -----------------------------------------------------------------

    private JPanel buildContent() {
        // Modern dark gradient background with a subtle grid + soft glow.
        JPanel content = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                    RenderingHints.VALUE_ANTIALIAS_ON);
                // Vertical gradient: deep navy -> near black.
                g2.setPaint(new GradientPaint(
                        0, 0,             new Color(18, 24, 40),
                        0, getHeight(),   new Color(6,  8,  14)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                // Soft horizon glow near the title.
                g2.setPaint(new java.awt.RadialGradientPaint(
                        getWidth() / 2f, 60f, Math.max(getWidth(), 600) / 2f,
                        new float[] { 0f, 1f },
                        new Color[] { new Color(57, 255, 120, 60),
                                      new Color(0,  0,   0,   0) }));
                g2.fillRect(0, 0, getWidth(), 220);
                // Subtle grid.
                g2.setColor(new Color(255, 255, 255, 14));
                for (int i = 0; i < getWidth();  i += 30) g2.drawLine(i, 0, i, getHeight());
                for (int i = 0; i < getHeight(); i += 30) g2.drawLine(0, i, getWidth(), i);
                g2.dispose();
            }
        };
        content.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill   = GridBagConstraints.BOTH;
        gbc.insets = new Insets(10, 10, 10, 10);

        // Row 0 — title spans 3 columns.
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 3; gbc.weighty = 0.05;
        JLabel title = new JLabel("\u25C6  SNAKE  KING  \u25C6", SwingConstants.CENTER);
        title.setFont(ResourceManager.pixelFont.deriveFont(36f));
        title.setForeground(TITLE_GREEN);
        content.add(title, gbc);

        // Row 1 — three columns.
        gbc.gridwidth = 1; gbc.gridy = 1; gbc.weighty = 0.85;

        gbc.gridx = 0; gbc.weightx = 0.3; content.add(buildPlayerOptions(),  gbc);
        gbc.gridx = 1; gbc.weightx = 0.4; content.add(buildGameplayPanel(),  gbc);
        gbc.gridx = 2; gbc.weightx = 0.3; content.add(buildRightPanel(),     gbc);

        // Row 2 — navigation buttons.
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 3; gbc.weighty = 0.1;
        gbc.fill   = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(20, 0, 10, 0);
        content.add(buildNavRow(), gbc);

        return content;
    }

    private JPanel buildPlayerOptions() {
        JPanel panel = newGroup("PLAYER OPTIONS");
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JPanel p1 = createPlayerBox("PLAYER 1", Color.CYAN,              txtPlayer1, 1);
        player2Box = createPlayerBox("PLAYER 2", new Color(255, 150, 0), txtPlayer2, 2);
        player2Box.setVisible(false);

        panel.add(Box.createVerticalStrut(10));
        panel.add(p1);
        panel.add(Box.createVerticalStrut(20));
        panel.add(player2Box);
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JPanel buildGameplayPanel() {
        JPanel panel = newGroup("GAMEPLAY & AUDIO");
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel lblSpeed = new JLabel("GAME SPEED");
        lblSpeed.setForeground(Color.WHITE);
        lblSpeed.setFont(ResourceManager.pixel(14f));
        lblSpeed.setAlignmentX(Component.CENTER_ALIGNMENT);

        sliderSpeed.setMinimum(1);
        sliderSpeed.setMaximum(5);
        sliderSpeed.setValue(Math.min(5, Math.max(1, sliderSpeed.getValue())));
        sliderSpeed.setMajorTickSpacing(1);
        sliderSpeed.setSnapToTicks(true);
        sliderSpeed.setPaintTicks(false);
        sliderSpeed.setPaintLabels(false);
        sliderSpeed.setUI(new RetroSliderUI(sliderSpeed));
        sliderSpeed.setMaximumSize(new Dimension(360, 50));
        sliderSpeed.setPreferredSize(new Dimension(360, 50));
        sliderSpeed.setOpaque(false);
        sliderSpeed.setAlignmentX(Component.CENTER_ALIGNMENT);

        // SLOW / LOW / MED / HIGH / MAX label row.
        JPanel speedLabelRow = new JPanel(new java.awt.GridLayout(1, 5));
        speedLabelRow.setOpaque(false);
        for (String s : new String[] { "SLOW", "LOW", "MED", "HIGH", "MAX" }) {
            JLabel lab = new JLabel(s, SwingConstants.CENTER);
            lab.setForeground(new Color(140, 190, 210));
            lab.setFont(ResourceManager.pixel(9f));
            speedLabelRow.add(lab);
        }
        speedLabelRow.setMaximumSize(new Dimension(360, 18));
        speedLabelRow.setPreferredSize(new Dimension(360, 18));
        speedLabelRow.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel audioRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 30, 0));
        audioRow.setOpaque(false);
        audioRow.add(chkSound);
        audioRow.add(chkMusic);

        panel.add(Box.createVerticalStrut(15));
        panel.add(lblSpeed);
        panel.add(Box.createVerticalStrut(10));
        panel.add(sliderSpeed);
        panel.add(Box.createVerticalStrut(4));
        panel.add(speedLabelRow);
        panel.add(Box.createVerticalStrut(22));
        panel.add(audioRow);
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JPanel buildRightPanel() {
        JPanel right = new JPanel(new GridBagLayout());
        right.setOpaque(false);

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH; g.gridx = 0; g.weightx = 1.0;

        g.gridy = 0; g.weighty = 0.6;
        right.add(buildScoreboardPanel(), g);

        g.gridy = 1; g.weighty = 0.4;
        g.insets = new Insets(10, 0, 0, 0);
        right.add(buildStatsPanel(), g);

        return right;
    }

    private JPanel buildScoreboardPanel() {
        JPanel panel = newGroup("SCOREBOARD");
        panel.setLayout(new BorderLayout());
        panel.setPreferredSize(new Dimension(300, 220));

        scoreTable = new JTable();
        styleScoreTable();

        JScrollPane scroll = new JScrollPane(scoreTable);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildStatsPanel() {
        JPanel panel = newGroup("YOUR BEST: 0");
        yourBestGroup = panel;
        panel.setLayout(new BorderLayout());

        yourBestList = new JPanel();
        yourBestList.setLayout(new BoxLayout(yourBestList, BoxLayout.Y_AXIS));
        yourBestList.setOpaque(false);
        yourBestList.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        panel.add(yourBestList, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildNavRow() {
        JPanel nav = new JPanel(new FlowLayout(FlowLayout.CENTER, 60, 0));
        nav.setOpaque(false);
        btnBack.setPreferredSize(new Dimension(180, 50));
        btnPlay.setPreferredSize(new Dimension(250, 50));
        nav.add(btnBack);
        nav.add(btnPlay);
        return nav;
    }

    // -----------------------------------------------------------------
    // Reusable widget builders
    // -----------------------------------------------------------------

    private JPanel newGroup(String title) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);

        Border line = BorderFactory.createLineBorder(BORDER_BLUE, 2, true);
        TitledBorder tb = BorderFactory.createTitledBorder(
                line, title,
                TitledBorder.CENTER, TitledBorder.TOP,
                ResourceManager.pixelFont.deriveFont(14f),
                LABEL_YEL);
        panel.setBorder(BorderFactory.createCompoundBorder(
                tb, BorderFactory.createEmptyBorder(5, 5, 5, 5)));
        return panel;
    }

    private JPanel createPlayerBox(String label, Color theme, JTextField input, int playerIndex) {
        JPanel box = new JPanel(new BorderLayout(15, 0));
        box.setOpaque(false);
        box.setMaximumSize(new Dimension(380, 170));
        box.setPreferredSize(new Dimension(380, 170));

        // ---- LEFT: title + framed avatar ----
        JPanel avatar = new JPanel(new BorderLayout(0, 6));
        avatar.setOpaque(false);

        JLabel lbl = new JLabel(label);
        lbl.setForeground(Color.WHITE);
        lbl.setFont(ResourceManager.pixel(16f));

        final ImageIcon avatarIcon = (theme.equals(Color.CYAN))
                ? ResourceManager.snakeBlueIcon
                : ResourceManager.snakeOrangeIcon;

        JPanel avatarImg = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                    RenderingHints.VALUE_ANTIALIAS_ON);

                // Rounded dark frame.
                g2.setColor(new Color(25, 35, 50));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                g2.setColor(theme);
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 15, 15);

                if (avatarIcon != null && avatarIcon.getImage() != null) {
                    int size = Math.min(getWidth(), getHeight()) - 16;
                    int x = (getWidth() - size) / 2;
                    int y = (getHeight() - size) / 2;
                    g2.drawImage(avatarIcon.getImage(), x, y, size, size, null);
                } else {
                    g2.setColor(new Color(200, 200, 200));
                    g2.setFont(ResourceManager.pixel(10f));
                    g2.drawString("NO ICON", (getWidth() - 50) / 2, 55);
                }
                g2.dispose();
            }
        };
        avatarImg.setPreferredSize(new Dimension(120, 130));
        avatarImg.setOpaque(false);

        avatar.add(lbl,       BorderLayout.NORTH);
        avatar.add(avatarImg, BorderLayout.CENTER);
        box.add(avatar, BorderLayout.WEST);

        // ---- RIGHT: name input + style combo ----
        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);
        info.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 10));

        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));
        input.setBackground(new Color(30, 40, 55));
        input.setForeground(Color.WHITE);
        input.setFont(ResourceManager.pixel(16f));
        input.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(70, 130, 180), 1),
                BorderFactory.createEmptyBorder(0, 8, 0, 0)));
        input.setCaretColor(Color.WHITE);

        JLabel lblStyle = new JLabel("SNAKE STYLE");
        lblStyle.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblStyle.setForeground(new Color(180, 180, 180));
        lblStyle.setFont(ResourceManager.pixel(11f));

        JComboBox<String> style = new JComboBox<>(new String[] { "CLASSIC", "NEON", "ROYAL" });
        style.setUI(new ArcadeComboBoxUI());
        style.setAlignmentX(Component.LEFT_ALIGNMENT);
        style.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        style.setFocusable(false);
        style.setBackground(new Color(20, 40, 60));
        style.setForeground(Color.CYAN);
        style.setFont(ResourceManager.pixel(13f));

        // Default to a different style per player so the picker actually
        // produces visibly different snakes on the board.
        if (playerIndex == 1) {
            style.setSelectedItem("CLASSIC");
            cmbStyle1 = style;
        } else {
            style.setSelectedItem("NEON");
            cmbStyle2 = style;
        }

        info.add(input);
        info.add(Box.createVerticalStrut(25));
        info.add(lblStyle);
        info.add(Box.createVerticalStrut(8));
        info.add(style);

        box.add(info, BorderLayout.CENTER);
        return box;
    }

    private void styleScoreTable() {
        scoreTable.setBackground(Color.BLACK);
        scoreTable.setForeground(Color.WHITE);
        scoreTable.setFont(ResourceManager.pixelFont.deriveFont(12f));
        scoreTable.setRowHeight(30);
        scoreTable.setGridColor(TITLE_GREEN);
        scoreTable.setEnabled(false);

        scoreTable.getTableHeader().setBackground(Color.BLACK);
        scoreTable.getTableHeader().setForeground(Color.CYAN);
        scoreTable.getTableHeader().setReorderingAllowed(false);
        scoreTable.getTableHeader().setFont(ResourceManager.pixelFont.deriveFont(12f));
        scoreTable.getTableHeader().setBorder(BorderFactory.createLineBorder(TITLE_GREEN, 2));

        scoreTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                if (row == 0) {
                    c.setBackground(new Color(0, 150, 255, 80));
                    c.setForeground(Color.WHITE);
                } else {
                    c.setBackground(Color.BLACK);
                    c.setForeground(Color.WHITE);
                }
                ((JLabel) c).setHorizontalAlignment(JLabel.CENTER);
                return c;
            }
        });
    }

    private JCheckBox createToggle(String labelText) {
        JCheckBox chk = new JCheckBox(labelText, true);
        chk.setOpaque(false);
        chk.setFont(ResourceManager.pixelFont.deriveFont(12f));
        chk.setForeground(Color.WHITE);
        chk.setFocusPainted(false);
        chk.setHorizontalTextPosition(SwingConstants.LEFT);

        // OFF icon
        chk.setIcon(new ImageIcon() {
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.DARK_GRAY);
                g2.fillRoundRect(x, y, 40, 20, 10, 10);
                g2.setColor(Color.WHITE);
                g2.drawString("OFF", x + 12, y + 15);
                g2.dispose();
            }
            @Override public int getIconWidth()  { return 50; }
            @Override public int getIconHeight() { return 25; }
        });

        // ON icon
        chk.setSelectedIcon(new ImageIcon() {
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(TITLE_GREEN);
                g2.fillRoundRect(x, y, 40, 20, 10, 10);
                g2.setColor(Color.BLACK);
                g2.drawString("ON", x + 8, y + 15);
                g2.dispose();
            }
            @Override public int getIconWidth()  { return 50; }
            @Override public int getIconHeight() { return 25; }
        });
        return chk;
    }

    /** Reusable rounded neon button. Red border for "BACK", green otherwise. */
    static JButton createNeonButton(String text, boolean danger) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? new Color(40, 40, 40) : new Color(10, 15, 20));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
            @Override
            protected void paintBorder(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(danger ? new Color(255, 50, 50) : TITLE_GREEN);
                g2.setStroke(new BasicStroke(getModel().isRollover() ? 4f : 2f));
                g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, getHeight(), getHeight());
                g2.dispose();
            }
        };
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setFont(ResourceManager.pixelFont.deriveFont(18f));
        btn.setForeground(danger ? new Color(255, 100, 100) : TITLE_GREEN);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    /** Helper for the menu screen — same neon style with optional icon. */
    static JButton createMenuButton(String text, ImageIcon icon) {
        JButton btn = createNeonButton(text, false);
        if (icon != null && icon.getImage() != null) {
            Image img = icon.getImage().getScaledInstance(30, 30, Image.SCALE_SMOOTH);
            btn.setIcon(new ImageIcon(img));
        }
        return btn;
    }
}
