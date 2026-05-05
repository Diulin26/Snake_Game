package model;

/**
 * User-configurable settings selected on the menu / settings screens.
 *
 * <p>Acts as the "M" in MVC: a plain data holder that the controller
 * populates from the view and the gameplay panel reads when starting a match.
 */
public class GameSettings {

    private String  playerName1   = "Player 1";
    private String  playerName2   = "Player 2";
    /** Logical speed level 1..10 (higher = faster). Translated to a timer delay later. */
    private int     speed         = 5;
    private boolean twoPlayer     = false;
    private boolean soundEnabled  = true;
    private boolean musicEnabled  = true;
    private SnakeStyle style1     = SnakeStyle.CLASSIC;
    private SnakeStyle style2     = SnakeStyle.NEON;

    // -----------------------------------------------------------------
    // Player names
    // -----------------------------------------------------------------
    public String getPlayerName1()                  { return playerName1; }
    public void   setPlayerName1(String name)       { this.playerName1 = name; }

    public String getPlayerName2()                  { return playerName2; }
    public void   setPlayerName2(String name)       { this.playerName2 = name; }

    // -----------------------------------------------------------------
    // Gameplay
    // -----------------------------------------------------------------
    public int  getSpeed()              { return speed; }
    public void setSpeed(int speed)     { this.speed = speed; }

    public boolean isTwoPlayer()                { return twoPlayer; }
    public void    setTwoPlayer(boolean v)      { this.twoPlayer = v; }

    // -----------------------------------------------------------------
    // Audio
    // -----------------------------------------------------------------
    public boolean isSoundEnabled()             { return soundEnabled; }
    public void    setSoundEnabled(boolean v)   { this.soundEnabled = v; }

    public boolean isMusicEnabled()             { return musicEnabled; }
    public void    setMusicEnabled(boolean v)   { this.musicEnabled = v; }

    // -----------------------------------------------------------------
    // Snake styles (per player)
    // -----------------------------------------------------------------
    public SnakeStyle getStyle1()                  { return style1; }
    public void       setStyle1(SnakeStyle s)      { this.style1 = s == null ? SnakeStyle.CLASSIC : s; }

    public SnakeStyle getStyle2()                  { return style2; }
    public void       setStyle2(SnakeStyle s)      { this.style2 = s == null ? SnakeStyle.NEON : s; }

    /**
     * Convert the 1..10 speed level to a Swing Timer delay (ms).
     * Lower delay = faster snake.
     */
    public int toTimerDelay() {
        // Level 1 -> ~190 ms, level 10 -> ~55 ms.
        int level = Math.max(1, Math.min(10, speed));
        return 200 - (level * 15);
    }
}
