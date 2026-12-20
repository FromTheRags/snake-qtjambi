// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2015-2026 FromTheRags

package snake;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Classement local (20 meilleurs scores) enregistré dans le dossier utilisateur.
 *
 * <p>Format : une ligne par joueur, {@code score<TAB>nom}, encodée en UTF-8.</p>
 */
final class HighScores {

    static final int SIZE = 20;
    private static final String EMPTY_NAME = "---";

    /** Une entrée du classement. */
    record Entry(String name, int score) {
    }

    private final Path file;

    HighScores(String fileName) {
        this.file = dataDirectory().resolve(fileName);
    }

    /**
     * Dossier des données : {@code -Dsnake.data.dir=...} s'il est défini,
     * sinon {@code ~/.snake-qtjambi}.
     */
    static Path dataDirectory() {
        String custom = System.getProperty("snake.data.dir");
        if (custom != null && !custom.isBlank()) {
            return Paths.get(custom);
        }
        return Paths.get(System.getProperty("user.home"), ".snake-qtjambi");
    }

    /** Lit le classement ; complète avec des entrées vides si le fichier est absent ou incomplet. */
    List<Entry> load() throws IOException {
        List<Entry> entries = new ArrayList<>();
        if (Files.exists(file)) {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                int tab = line.indexOf('\t');
                if (tab <= 0) {
                    continue;
                }
                try {
                    int score = Integer.parseInt(line.substring(0, tab).trim());
                    entries.add(new Entry(line.substring(tab + 1), score));
                } catch (NumberFormatException ignored) {
                    // ligne invalide : ignorée
                }
                if (entries.size() == SIZE) {
                    break;
                }
            }
        }
        while (entries.size() < SIZE) {
            entries.add(new Entry(EMPTY_NAME, 0));
        }
        return entries;
    }

    /** Rang (0 = premier) qu'obtiendrait ce score, ou -1 s'il n'entre pas dans le classement. */
    int rankFor(int score) throws IOException {
        List<Entry> entries = load();
        for (int i = 0; i < entries.size(); i++) {
            if (score > entries.get(i).score()) {
                return i;
            }
        }
        return -1;
    }

    /** Insère un score au rang donné (les suivants sont décalés, le dernier sort du classement). */
    void insert(int rank, String name, int score) throws IOException {
        if (rank < 0 || rank >= SIZE) {
            throw new IllegalArgumentException("rang invalide : " + rank);
        }
        List<Entry> entries = load();
        entries.add(rank, new Entry(sanitize(name), score));
        List<String> lines = new ArrayList<>();
        for (Entry e : entries.subList(0, SIZE)) {
            lines.add(e.score() + "\t" + e.name());
        }
        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(tmp, lines, StandardCharsets.UTF_8);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    static String sanitize(String name) {
        String clean = name.replaceAll("[\\t\\r\\n]", " ").strip();
        return clean.length() > 40 ? clean.substring(0, 40) : clean;
    }
}
