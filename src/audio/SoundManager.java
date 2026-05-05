package audio;

import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.io.InputStream;

/**
 * Helper for sound effects and background music.
 *
 * <p>Files are loaded from {@code /resources/sound/} on the classpath.
 */
public final class SoundManager {

    private static Clip musicClip;
    private static String currentMusic;

    private SoundManager() {
        // Static helpers only.
    }

    /** Play a short sound effect (one-shot). */
    public static void playSound(String fileName, boolean muted) {
        if (muted) return;
        try {
            InputStream raw = SoundManager.class.getResourceAsStream("/resources/sound/" + fileName);
            if (raw == null) {
                System.err.println("[SoundManager] Audio file not found: " + fileName);
                return;
            }
            try (AudioInputStream stream = AudioSystem.getAudioInputStream(new BufferedInputStream(raw))) {
                Clip clip = AudioSystem.getClip();
                clip.open(stream);
                clip.start();
            }
        } catch (Exception ex) {
            System.err.println("[SoundManager] Could not play '" + fileName + "': " + ex.getMessage());
        }
    }

    /**
     * Start looping background music. If the same track is already playing,
     * does nothing. Stops any previously playing music.
     *
     * NOTE: javax.sound.sampled supports WAV/AIFF/AU out of the box.
     * For MP3 playback, the JLayer / mp3spi library is required on the classpath.
     */
    public static synchronized void playMusic(String fileName, boolean muted) {
        if (muted) {
            stopMusic();
            return;
        }
        if (musicClip != null && musicClip.isRunning() && fileName.equals(currentMusic)) {
            return;
        }
        stopMusic();
        try {
            InputStream raw = SoundManager.class.getResourceAsStream("/resources/sound/" + fileName);
            if (raw == null) {
                System.err.println("[SoundManager] Music file not found: " + fileName);
                return;
            }
            AudioInputStream stream = AudioSystem.getAudioInputStream(new BufferedInputStream(raw));
            AudioFormat baseFormat = stream.getFormat();
            // Decode compressed formats (e.g. MP3) to PCM if a decoder is available.
            AudioFormat decodedFormat = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    baseFormat.getSampleRate(),
                    16,
                    baseFormat.getChannels(),
                    baseFormat.getChannels() * 2,
                    baseFormat.getSampleRate(),
                    false);
            AudioInputStream decoded = AudioSystem.getAudioInputStream(decodedFormat, stream);

            musicClip = AudioSystem.getClip();
            musicClip.open(decoded);
            musicClip.loop(Clip.LOOP_CONTINUOUSLY);
            musicClip.start();
            currentMusic = fileName;
        } catch (Exception ex) {
            System.err.println("[SoundManager] Could not play music '" + fileName + "': " + ex.getMessage());
        }
    }

    /** Stop the currently playing background music (if any). */
    public static synchronized void stopMusic() {
        if (musicClip != null) {
            try {
                musicClip.stop();
                musicClip.close();
            } catch (Exception ignored) {}
            musicClip = null;
            currentMusic = null;
        }
    }

    /** Convenience: toggle music based on a boolean flag. */
    public static void setMusicEnabled(String fileName, boolean enabled) {
        if (enabled) playMusic(fileName, false);
        else stopMusic();
    }
}
