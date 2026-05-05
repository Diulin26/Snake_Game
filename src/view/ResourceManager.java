package view;

import javax.swing.ImageIcon;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;
import java.net.URL;

/**
 * Centralised loader for fonts and image assets.
 *
 * <p>Resources are loaded from the classpath under {@code /resources/...} so
 * the game keeps working both when run from an IDE and when packaged into
 * an executable JAR.
 *
 * <p>If a resource is missing the loader falls back to safe defaults instead
 * of throwing — the game must always remain playable.
 */
public final class ResourceManager {

    /** Pixel-style title font — derived to specific sizes via {@link Font#deriveFont(float)}. */
    public static final Font      pixelFont;
    public static final ImageIcon appleIcon;
    public static final ImageIcon snakeIcon;
    public static final ImageIcon snakeBlueIcon;
    public static final ImageIcon snakeOrangeIcon;

    static {
        pixelFont       = loadFont("/resources/font/PressStart2P-Regular.ttf");
        appleIcon       = loadIcon("/resources/image/apple.png");
        snakeIcon       = loadIcon("/resources/image/snake.png");
        snakeBlueIcon   = loadIcon("/resources/image/avatar1.png");
        snakeOrangeIcon = loadIcon("/resources/image/avatar2.png");
    }

    private ResourceManager() {
        // Static-only.
    }

    /** Convenience: derive the pixel font at a specific size, with a SansSerif fallback. */
    public static Font pixel(float size) {
        if (pixelFont == null) return new Font("SansSerif", Font.BOLD, (int) size);
        return pixelFont.deriveFont(size);
    }

    // -----------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------

    private static Font loadFont(String classpath) {
        try (InputStream is = ResourceManager.class.getResourceAsStream(classpath)) {
            if (is == null) {
                System.err.println("[ResourceManager] Font not found: " + classpath
                        + " — falling back to SansSerif");
                return new Font("SansSerif", Font.BOLD, 14);
            }
            Font font = Font.createFont(Font.TRUETYPE_FONT, is);
            // Register with the GE so it can be used by name as well.
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
            // Provide a small default size; callers use deriveFont(size).
            return font.deriveFont(14f);
        } catch (Exception ex) {
            System.err.println("[ResourceManager] Failed to load font '" + classpath
                    + "': " + ex.getMessage());
            return new Font("SansSerif", Font.BOLD, 14);
        }
    }

    private static ImageIcon loadIcon(String classpath) {
        URL url = ResourceManager.class.getResource(classpath);
        if (url == null) {
            System.err.println("[ResourceManager] Image not found: " + classpath);
            return new ImageIcon(); // empty icon — drawImage(null) is a no-op-safe pattern
        }
        return new ImageIcon(url);
    }
}
