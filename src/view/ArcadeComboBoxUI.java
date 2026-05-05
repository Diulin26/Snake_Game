package view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Neon-style ComboBox UI used in the settings player boxes.
 */
public class ArcadeComboBoxUI extends BasicComboBoxUI {

    private static final Color BG          = new Color(10, 30, 45);
    private static final Color BORDER      = new Color(50, 150, 200, 100);
    private static final Color ARROW_COLOR = new Color(50, 100, 150);
    private static final Color POPUP_BG    = new Color(10, 20, 30);
    private static final Color POPUP_FG    = Color.CYAN;

    @Override
    protected JButton createArrowButton() {
        JButton btn = new JButton() {
            @Override
            public void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(ARROW_COLOR);
                g2.fillPolygon(
                        new int[] { getWidth() / 2, 3, getWidth() - 3 },
                        new int[] { getHeight() - 5, 5, 5 },
                        3);
                g2.dispose();
            }
        };
        btn.setBorder(null);
        btn.setContentAreaFilled(false);
        btn.setPreferredSize(new Dimension(15, 0));
        return btn;
    }

    @Override
    public void paint(Graphics g, javax.swing.JComponent c) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(BG);
        g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 5, 5);
        g2.setColor(BORDER);
        g2.drawRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 5, 5);
        g2.dispose();
        super.paint(g, c);
    }

    @Override
    protected ComboPopup createPopup() {
        return new BasicComboPopup(comboBox) {
            @Override
            protected void configurePopup() {
                super.configurePopup();
                setBorder(BorderFactory.createLineBorder(new Color(50, 150, 200), 1));
                setBackground(POPUP_BG);
                getList().setForeground(POPUP_FG);
                if (ResourceManager.pixelFont != null) {
                    getList().setFont(ResourceManager.pixelFont.deriveFont(12f));
                }
            }
        };
    }
}
