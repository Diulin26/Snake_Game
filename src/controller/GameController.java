package controller;

import audio.SoundManager;
import model.GameSettings;
import view.GameView;

/**
 * Wires the view's user actions to changes on the {@link GameSettings} model
 * and to navigation between menu / settings / play screens.
 *
 * <p>This is the only place that knows about both the model and the view —
 * model and view classes never reference each other directly.
 */
public class GameController {

    private final GameView     view;
    private final GameSettings model;

    public GameController(GameView view, GameSettings model) {
        this.view  = view;
        this.model = model;
        wire();
    }

    private void wire() {
        // ----- Main menu -----
        view.addSinglePlayerListener(e -> {
            click();
            model.setTwoPlayer(false);
            view.getSettingsPanel().setTwoPlayerMode(false);
            view.getSettingsPanel().prefillFromSettings(model);
            view.showSettings();
        });

        view.addTwoPlayersListener(e -> {
            click();
            model.setTwoPlayer(true);
            view.getSettingsPanel().setTwoPlayerMode(true);
            view.getSettingsPanel().prefillFromSettings(model);
            view.showSettings();
        });

        // ----- Settings screen -----
        view.getSettingsPanel().addBackListener(e -> {
            click();
            view.showMenu();
        });

        // Live-sync audio toggles so SOUND/MUSIC mute applies immediately
        // (otherwise the settings only reach the model on PLAY, and clicking
        // BACK after muting would still produce a click sound).
        view.getSettingsPanel().addSoundToggleListener(e ->
                model.setSoundEnabled(view.getSettingsPanel().isSoundOn()));
        view.getSettingsPanel().addMusicToggleListener(e -> {
            boolean on = view.getSettingsPanel().isMusicOn();
            model.setMusicEnabled(on);
            SoundManager.setMusicEnabled("background_Snake.wav", on);
        });

        view.getSettingsPanel().addPlayListener(e -> {
            click();
            // Push settings into the model.
            model.setPlayerName1(view.getSettingsPanel().getPlayer1Name());
            model.setPlayerName2(view.getSettingsPanel().getPlayer2Name());
            model.setSpeed      (view.getSettingsPanel().getSpeed());
            model.setSoundEnabled(view.getSettingsPanel().isSoundOn());
            model.setMusicEnabled(view.getSettingsPanel().isMusicOn());
            SoundManager.setMusicEnabled("background_Snake.wav", model.isMusicEnabled());
            model.setStyle1     (view.getSettingsPanel().getPlayer1Style());
            model.setStyle2     (view.getSettingsPanel().getPlayer2Style());

            // Sync the in-game speed slider to the settings value.
            view.getSpeedSlider().setValue(model.getSpeed());

            // Apply settings to the gameplay panel and switch view.
            view.getGamePanel().applySettings(model);
            view.showPlay();
            view.getGamePanel().startGame();
        });

        // ----- Gameplay screen -----
        view.addStartButtonListener(e -> {
            click();
            view.getGamePanel().startGame();
            view.getGamePanel().requestFocusInWindow();
        });

        view.addPauseButtonListener(e -> {
            click();
            view.getGamePanel().togglePause();
            view.getGamePanel().requestFocusInWindow();
        });

        view.addRestartButtonListener(e -> {
            click();
            view.resetClock();
            view.getGamePanel().startGame();
            view.getGamePanel().requestFocusInWindow();
        });

        view.addBackToMenuListener(e -> {
            click();
            view.showMenu();
        });

        // Live speed adjustment from the in-game side panel.
        view.getSpeedSlider().addChangeListener(e -> {
            model.setSpeed(view.getSpeedSlider().getValue());
            view.getGamePanel().setDelay(model.toTimerDelay());
        });
    }

    /** Convenience: play a click sound respecting the user's mute toggle. */
    private void click() {
        SoundManager.playSound("click.wav", !model.isSoundEnabled());
    }
}
