// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2015-2026 FromTheRags

package snake;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HighScoresTest {

    @TempDir
    Path dir;

    @BeforeEach
    void useTempDir() {
        System.setProperty("snake.data.dir", dir.toString());
    }

    @AfterEach
    void clear() {
        System.clearProperty("snake.data.dir");
    }

    @Test
    void emptyRankingIsPadded() throws Exception {
        List<HighScores.Entry> entries = new HighScores("classic.txt").load();
        assertEquals(HighScores.SIZE, entries.size());
        assertEquals(0, entries.get(0).score());
    }

    @Test
    void insertKeepsOrderAndSize() throws Exception {
        HighScores scores = new HighScores("classic.txt");
        scores.insert(scores.rankFor(100), "Alice", 100);
        scores.insert(scores.rankFor(300), "Bob", 300);
        scores.insert(scores.rankFor(200), "Chloé", 200);

        List<HighScores.Entry> entries = scores.load();
        assertEquals(HighScores.SIZE, entries.size());
        assertEquals(new HighScores.Entry("Bob", 300), entries.get(0));
        assertEquals(new HighScores.Entry("Chloé", 200), entries.get(1));
        assertEquals(new HighScores.Entry("Alice", 100), entries.get(2));
        assertEquals(-1, scores.rankFor(0));
    }

    @Test
    void lastEntryDropsOutWhenFull() throws Exception {
        HighScores scores = new HighScores("classic.txt");
        for (int i = 1; i <= HighScores.SIZE; i++) {
            scores.insert(scores.rankFor(i * 10), "p" + i, i * 10);
        }
        assertEquals(-1, scores.rankFor(10));
        scores.insert(scores.rankFor(15), "new", 15);
        List<HighScores.Entry> entries = scores.load();
        assertEquals(HighScores.SIZE, entries.size());
        assertEquals(15, entries.get(HighScores.SIZE - 1).score());
    }

    @Test
    void namesAreSanitized() throws Exception {
        HighScores scores = new HighScores("classic.txt");
        scores.insert(0, "  a\tb\nc  ", 50);
        assertEquals("a b c", scores.load().get(0).name());
        assertEquals(40, HighScores.sanitize("x".repeat(100)).length());
    }

    @Test
    void invalidLinesAreIgnored() throws Exception {
        Files.writeString(dir.resolve("classic.txt"), "abc\n42\tZoé\nnot-a-number\tX\n", StandardCharsets.UTF_8);
        List<HighScores.Entry> entries = new HighScores("classic.txt").load();
        assertEquals(new HighScores.Entry("Zoé", 42), entries.get(0));
        assertEquals(0, entries.get(1).score());
    }

    @Test
    void invalidRankIsRejected() {
        HighScores scores = new HighScores("classic.txt");
        assertThrows(IllegalArgumentException.class, () -> scores.insert(HighScores.SIZE, "x", 1));
    }
}
