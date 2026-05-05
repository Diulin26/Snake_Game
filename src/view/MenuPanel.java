package view;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;

/**
 * Main menu background panel.
 *
 * <p>Renders the dark grid background and the "SNAKE KING" pixel-font title
 * with the apple icon. The actual buttons are added by {@link GameView}.
 */
public class MenuPanel extends JPanel {

    private static final Color BG          = new Color(15, 15, 15);
    private static final Color GRID        = new Color(40, 40, 40);
    private static final Color TITLE_COLOR = new Color(57, 255, 20);
    private static final Color SHADOW      = new Color(57, 255, 20, 50);

    public MenuPanel() {
        setLayout(new GridBagLayout());
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Background + grid.
        g2.setColor(BG);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setColor(GRID);
        for (int x = 0; x < getWidth();  x += 40) g2.drawLine(x, 0, x, getHeight());
        for (int y = 0; y < getHeight(); y += 40) g2.drawLine(0, y, getWidth(), y);

        // Title cluster (apple + "SNAKE KING").
        if (ResourceManager.pixelFont == null) return;

        String title = "SNAKE KING";
        g2.setFont(ResourceManager.pixelFont.deriveFont(55f));
        FontMetrics fm = g2.getFontMetrics();

        int titleWidth = fm.stringWidth(title);
        int appleSize  = 50;
        int gap        = 15;
        int totalWidth = appleSize + gap + titleWidth;
        int startX     = (getWidth() - totalWidth) / 2;
        int centerY    = 120;

        if (ResourceManager.appleIcon != null && ResourceManager.appleIcon.getImage() != null) {
            g2.drawImage(ResourceManager.appleIcon.getImage(),
                    startX, centerY - 42, appleSize, appleSize, null);
        }

        int titleX = startX + appleSize + gap;
        g2.setColor(SHADOW);
        g2.drawString(title, titleX + 4, centerY + 4);
        g2.setColor(TITLE_COLOR);
        g2.drawString(title, titleX, centerY);
    }
}
