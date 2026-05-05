package model;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Reads and writes high scores to plain-text files, one file per mode:
 *
 * <ul>
 *   <li>{@code scores_1p.txt} — single-player records</li>
 *   <li>{@code scores_2p.txt} — two-player records (one row per player)</li>
 * </ul>
 *
 * <p>File format: one entry per line, pipe-separated:
 * <pre>score|name|yyyy-MM-dd</pre>
 * If the player did not enter a name, {@code name} is stored as {@code "-"}.
 */
public final class HighScoreManager {

    public enum Mode {
        ONE_PLAYER("scores_1p.txt"),
        TWO_PLAYER("scores_2p.txt");

        private final String fileName;
        Mode(String fileName) { this.fileName = fileName; }
        public String fileName() { return fileName; }
    }

    /** Single record. */
    public static final class Entry {
        public final String name;
        public final int    score;
        /** Snake style label chosen by the player (e.g. CLASSIC / NEON / ROYAL). */
        public final String style;

        public Entry(String name, int score, String style) {
            this.name  = name;
            this.score = score;
            this.style = style;
        }
    }

    private HighScoreManager() {}

    /** Append a new record. Blank / null names are stored as "-". */
    public static synchronized void addEntry(Mode mode, String name, int score, String style) {
        String safeName = (name == null) ? "" : name.trim();
        if (safeName.isEmpty()) safeName = "-";
        // Strip pipes so they don't break our delimiter.
        safeName = safeName.replace("|", "/");

        String safeStyle = (style == null || style.trim().isEmpty()) ? "CLASSIC" : style.trim().toUpperCase();
        safeStyle = safeStyle.replace("|", "/");

        String line = score + "|" + safeName + "|" + safeStyle;
        try (BufferedWriter w = new BufferedWriter(new FileWriter(file(mode), true))) {
            w.write(line);
            w.newLine();
        } catch (IOException ex) {
            System.err.println("HighScoreManager: failed to save score: " + ex.getMessage());
        }
    }

    /** Return the top N entries (highest score first). Never returns null. */
    public static synchronized List<Entry> loadTop(Mode mode, int n) {
        List<Entry> all = loadAll(mode);
        all.sort(Comparator.comparingInt((Entry e) -> e.score).reversed());
        if (all.size() > n) return new ArrayList<>(all.subList(0, n));
        return all;
    }

    private static List<Entry> loadAll(Mode mode) {
        List<Entry> out = new ArrayList<>();
        File f = file(mode);
        if (!f.exists()) return out;
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split("\\|", -1);
                if (parts.length < 3) continue;
                int score;
                try { score = Integer.parseInt(parts[0].trim()); }
                catch (NumberFormatException ex) { continue; }
                String styleField = parts[2].trim();
                // Migrate legacy entries that stored a date (yyyy-MM-dd) in this column.
                if (styleField.matches("\\d{4}-\\d{2}-\\d{2}")) {
                    styleField = "—";
                }
                out.add(new Entry(parts[1].trim(), score, styleField));
            }
        } catch (IOException ex) {
            System.err.println("HighScoreManager: failed to read scores: " + ex.getMessage());
        }
        return out;
    }

    private static File file(Mode mode) {
        return new File(mode.fileName());
    }

    /** Convert top entries to the row format used by the settings table. */
    public static String[][] toRows(List<Entry> entries) {
        String[][] rows = new String[entries.size()][4];
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            rows[i][0] = String.valueOf(i + 1);
            rows[i][1] = e.name;
            rows[i][2] = String.valueOf(e.score);
            rows[i][3] = e.style;
        }
        return rows;
    }

    @SuppressWarnings("unused")
    private static void _keepImport() { Collections.emptyList(); }
}
