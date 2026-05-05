package model;

/**
 * Static configuration values shared across the game.
 *
 * <p>All values are constants — there is no reason to instantiate this class.
 * Tuning play-field size or grid resolution is done here in one place.
 */
public final class GameConfig {

    /** Width of the playfield in pixels. Must be a multiple of {@link #UNIT_SIZE}. */
    public static final int WIDTH = 600;

    /** Height of the playfield in pixels. Must be a multiple of {@link #UNIT_SIZE}. */
    public static final int HEIGHT = 600;

    /** Size of a single grid cell (and snake segment / apple) in pixels. */
    public static final int UNIT_SIZE = 25;

    /** Maximum number of cells on the playfield — used to size snake arrays. */
    public static final int GAME_UNITS = (WIDTH * HEIGHT) / (UNIT_SIZE * UNIT_SIZE);

    /** Countdown seconds shown before each match starts. */
    public static final int COUNTDOWN_SECONDS = 3;

    private GameConfig() {
        // Utility class — not instantiable.
    }
}
