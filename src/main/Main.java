package main;

import audio.SoundManager;
import controller.GameController;
import model.GameSettings;
import view.GameView;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Application entry point.
 *
 * <p>Builds the MVC trio on the Event Dispatch Thread and shows the window.
 */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            // Use the system look-and-feel where possible — falls back silently.
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Default L&F is fine.
            }

            GameSettings model = new GameSettings();
            GameView     view  = new GameView(model);
            new GameController(view, model);
            view.setVisible(true);

            // Bật nhạc nền ngay khi vào game (sound đã mặc định bật trong GameSettings).
            if (model.isMusicEnabled()) {
                SoundManager.setMusicEnabled("background_Snake.wav", true);
            }
        });
    }
}
