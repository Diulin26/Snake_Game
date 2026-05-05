package model;

/**
 * Visual style applied to a snake when it is drawn on the board.
 *
 * <p>Each style has a distinct colour palette and segment shape so the
 * three options selectable on the settings screen actually look different
 * once the match starts.</p>
 */
public enum SnakeStyle {
    /** Classic emerald snake — rounded segments, green palette. */
    CLASSIC,
    /** Neon arcade snake — magenta/cyan glow, sharper square segments. */
    NEON,
    /** Royal snake — gold/purple gradient, diamond-shaped segments. */
    ROYAL;

    /** Tolerant lookup used by the settings combo box. */
    public static SnakeStyle fromLabel(String s) {
        if (s == null) return CLASSIC;
        String u = s.trim().toUpperCase();
        return switch (u) {
            case "NEON"   -> NEON;
            case "ROYAL"  -> ROYAL;
            default       -> CLASSIC;
        };
    }
}