package model;

import java.awt.Color;

/**
 * Mutable model of a single snake on the board.
 *
 * <p>Stores the position of every body segment (head at index 0), the current
 * and pending movement direction, the score, and whether the snake is still
 * alive. Pure data + simple movement helpers — no rendering happens here.
 */
public class Snake {

    // Segment positions. Index 0 is the head.
    private final int[] x;
    private final int[] y;

    private final String name;
    private final Color  headColor;
    private final Color  bodyColor;

    private Direction direction;
    private Direction pendingDirection;
    private int       bodyParts;
    private int       score;
    private boolean   alive;

    public Snake(int maxUnits, String name, Color headColor, Color bodyColor) {
        this.x         = new int[maxUnits];
        this.y         = new int[maxUnits];
        this.name      = name;
        this.headColor = headColor;
        this.bodyColor = bodyColor;
    }

    /**
     * Reset the snake to its starting state: 6 segments, score 0, alive,
     * positioned at {@code (startX, startY)} and facing {@code startDirection}.
     */
    public void reset(int startX, int startY, Direction startDirection) {
        bodyParts        = 6;
        score            = 0;
        alive            = true;
        direction        = startDirection;
        pendingDirection = startDirection;

        // The body trails BEHIND the head, opposite the facing direction.
        int stepX = switch (startDirection) {
            case LEFT  ->  GameConfig.UNIT_SIZE;
            case RIGHT -> -GameConfig.UNIT_SIZE;
            default    -> 0;
        };
        int stepY = switch (startDirection) {
            case UP   ->  GameConfig.UNIT_SIZE;
            case DOWN -> -GameConfig.UNIT_SIZE;
            default   -> 0;
        };

        for (int i = 0; i < bodyParts; i++) {
            x[i] = startX + i * stepX;
            y[i] = startY + i * stepY;
        }
    }

    // -----------------------------------------------------------------
    // Movement helpers
    // -----------------------------------------------------------------

    /** @return the X coordinate the head will occupy on the next tick. */
    public int nextHeadX() {
        return switch (direction) {
            case LEFT  -> x[0] - GameConfig.UNIT_SIZE;
            case RIGHT -> x[0] + GameConfig.UNIT_SIZE;
            default    -> x[0];
        };
    }

    /** @return the Y coordinate the head will occupy on the next tick. */
    public int nextHeadY() {
        return switch (direction) {
            case UP   -> y[0] - GameConfig.UNIT_SIZE;
            case DOWN -> y[0] + GameConfig.UNIT_SIZE;
            default   -> y[0];
        };
    }

    /** Promote the buffered {@link #pendingDirection} to the active one. */
    public void applyPendingDirection() {
        if (alive) {
            direction = pendingDirection;
        }
    }

    /**
     * Move the snake forward by one cell.
     *
     * @param nextHeadX target head X
     * @param nextHeadY target head Y
     * @param grows     true if the snake just ate an apple (don't drop the tail)
     */
    public void advance(int nextHeadX, int nextHeadY, boolean grows) {
        // Shift segments back-to-front so the body follows the head.
        int shiftStart = grows ? bodyParts : bodyParts - 1;
        for (int i = shiftStart; i > 0; i--) {
            x[i] = x[i - 1];
            y[i] = y[i - 1];
        }
        x[0] = nextHeadX;
        y[0] = nextHeadY;
        if (grows) {
            bodyParts++;
        }
    }

    // -----------------------------------------------------------------
    // Collision queries
    // -----------------------------------------------------------------

    /** @return true if any segment of this snake currently sits on (px, py). */
    public boolean occupies(int px, int py, boolean includeTail) {
        int limit = includeTail ? bodyParts : bodyParts - 1;
        for (int i = 0; i < limit; i++) {
            if (x[i] == px && y[i] == py) return true;
        }
        return false;
    }

    /** @return true if moving the head to (nextX, nextY) would hit our own body. */
    public boolean hitsSelf(int nextX, int nextY, boolean grows) {
        // When growing, the tail will NOT be released — include it in the check.
        int limit = grows ? bodyParts : bodyParts - 1;
        for (int i = 1; i < limit; i++) {
            if (x[i] == nextX && y[i] == nextY) return true;
        }
        return false;
    }

    /** @return true if moving the head to (nextX, nextY) would hit the other snake. */
    public boolean hitsOtherSnake(Snake other, int nextX, int nextY, boolean otherGrows) {
        if (!other.alive) return false;
        int limit = otherGrows ? other.bodyParts : other.bodyParts - 1;
        for (int i = 0; i < limit; i++) {
            if (other.x[i] == nextX && other.y[i] == nextY) return true;
        }
        return false;
    }

    // -----------------------------------------------------------------
    // Accessors
    // -----------------------------------------------------------------
    public int[]     getX()                                 { return x; }
    public int[]     getY()                                 { return y; }
    public String    getName()                              { return name; }
    public Color     getHeadColor()                         { return headColor; }
    public Color     getBodyColor()                         { return bodyColor; }
    public Direction getDirection()                         { return direction; }
    public void      setPendingDirection(Direction d)       { this.pendingDirection = d; }
    public int       getBodyParts()                         { return bodyParts; }
    public int       getScore()                             { return score; }
    public void      incrementScore()                       { score++; }
    public boolean   isAlive()                              { return alive; }
    public void      setAlive(boolean alive)                { this.alive = alive; }
}
