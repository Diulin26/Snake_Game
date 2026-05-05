package view;

import javax.swing.JSlider;
import javax.swing.plaf.basic.BasicSliderUI;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Retro neon arcade slider UI: dark track, cyan selected segment,
 * 5 vertical notch markers and a tall cyan thumb with outer glow.
 */
public class RetroSliderUI extends BasicSliderUI {

    public RetroSliderUI(JSlider b) { super(b); }

    @Override
    protected Dimension getThumbSize() {
        return new Dimension(14, 26);
    }

    @Override
    public void paintTrack(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int y  = trackRect.y + trackRect.height / 2;
        int x1 = trackRect.x;

        // Dark base track.
        g2.setColor(new Color(35, 55, 70));
        g2.fillRoundRect(x1, y - 3, trackRect.width, 6, 6, 6);

        // Selected portion in cyan.
        int min = slider.getMinimum();
        int max = slider.getMaximum();
        int value = slider.getValue();
        float percent = (float) (value - min) / (float) (max - min);
        int selectedWidth = (int) (trackRect.width * percent);
        g2.setColor(new Color(0, 255, 255, 160));
        g2.fillRoundRect(x1, y - 3, selectedWidth, 6, 6, 6);

        // 5 vertical notch markers.
        g2.setColor(new Color(180, 230, 255));
        for (int i = 0; i < 5; i++) {
            int x = x1 + Math.round((trackRect.width * i) / 4f);
            g2.fillRoundRect(x - 2, y - 9, 4, 18, 3, 3);
        }
        g2.dispose();
    }

    @Override
    public void paintThumb(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Soft outer glow.
        g2.setColor(new Color(0, 255, 255, 90));
        g2.fillRoundRect(thumbRect.x - 4, thumbRect.y - 3,
                thumbRect.width + 8, thumbRect.height + 6, 8, 8);

        // Solid cyan core.
        g2.setColor(new Color(0, 255, 255));
        g2.fillRoundRect(thumbRect.x, thumbRect.y, thumbRect.width, thumbRect.height, 5, 5);
        g2.dispose();
    }
}
