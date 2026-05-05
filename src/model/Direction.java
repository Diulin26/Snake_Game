package model;

/**
 * The four cardinal movement directions used by the snakes.
 *
 * <p>Provides a convenience method to detect when two directions are direct
 * opposites — used to prevent a snake from instantly reversing into itself.
 */
public enum Direction {
    UP,
    DOWN,
    LEFT,
    RIGHT;

    /**
     * @return true if {@code other} is the exact opposite of this direction.
     */
    public boolean isOpposite(Direction other) {
        return (this == LEFT  && other == RIGHT)
            || (this == RIGHT && other == LEFT)
            || (this == UP    && other == DOWN)
            || (this == DOWN  && other == UP);
    }
}
