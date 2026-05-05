package view;

/**
 * Callback contract used by {@link GamePanel} to push UI updates back to the
 * main {@link GameView} (scores, status text, button enable/disable state).
 *
 * <p>Keeps gameplay code decoupled from any specific Swing widget tree.
 */
public interface GamePanelListener {

    /** Update the score labels on the side panel. */
    void updateScores(int player1Score, int player2Score);

    /** Update the status text (e.g. "Paused", "Player 1 wins"). */
    void updateStatus(String text);

    /**
     * Refresh the enabled/disabled state of the Start / Pause / Restart buttons.
     *
     * @param running true while a match is in progress (live or paused)
     * @param paused  true if the running match is currently paused
     */
    void updateButtons(boolean running, boolean paused);

    /**
     * Fired once when a match ends so the host (the main view) can persist
     * the final scores to the high-score file and refresh the scoreboard UI.
     */
    /** Reset the GAME TIME pill back to 00:00 (called on (re)start). */
    void resetClock();

        void onGameOver(int player1Score, int player2Score, boolean twoPlayer);
}
