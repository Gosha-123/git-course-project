package edu.chronicle;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JournalLimitTest {
    @TempDir Path directory;
    private final Clock clock = Clock.fixed(Instant.parse("2026-01-02T03:04:05Z"), ZoneOffset.UTC);

    @Test void returnsLastNEntriesInFileOrder() throws Exception {
        Path file = directory.resolve("journal.txt");
        List<String> lines = List.of("Первая", "Вторая", "Третья");
        Files.write(file, lines, StandardCharsets.UTF_8);
        byte[] before = Files.readAllBytes(file);

        Journal journal = new Journal(file, clock);

        assertEquals(List.of("Вторая", "Третья"), journal.list(2));
        assertEquals(List.of("Третья"), journal.list(1));
        assertEquals(lines, journal.list(3));
        assertArrayEquals(before, Files.readAllBytes(file));
    }

    @Test void limitLargerThanJournalReturnsAllEntries() throws Exception {
        Path file = directory.resolve("journal.txt");
        List<String> lines = List.of("Первая", "Вторая", "Третья");
        Files.write(file, lines, StandardCharsets.UTF_8);

        assertEquals(lines, new Journal(file, clock).list(5));
    }

    @Test void emptyOrMissingJournalReturnsEmptyList() throws Exception {
        Path missing = directory.resolve("missing.txt");
        assertTrue(new Journal(missing, clock).list(5).isEmpty());
        assertFalse(Files.exists(missing));

        Path empty = directory.resolve("empty.txt");
        Files.write(empty, new byte[0]);
        assertTrue(new Journal(empty, clock).list(5).isEmpty());
    }

    @Test void limitReadsOnlyActiveJournal() throws Exception {
        Path file = directory.resolve("journal.txt");
        Files.write(file, List.of("archive"), StandardCharsets.UTF_8);
        Path archive = directory.resolve("journal.txt.1");
        Files.move(file, archive);
        Files.write(file, List.of("Первая", "Вторая"), StandardCharsets.UTF_8);

        Journal journal = new Journal(file, clock);

        assertEquals(List.of("Первая", "Вторая"), journal.list(5));
        assertEquals(List.of("archive"), Files.readAllLines(archive, StandardCharsets.UTF_8));
    }

    @Test void nonPositiveLimitIsRejectedWithoutChangingFile() throws Exception {
        Path file = directory.resolve("journal.txt");
        Files.write(file, List.of("Первая"), StandardCharsets.UTF_8);
        byte[] before = Files.readAllBytes(file);
        Journal journal = new Journal(file, clock);

        assertThrows(IllegalArgumentException.class, () -> journal.list(0));
        assertThrows(IllegalArgumentException.class, () -> journal.list(-3));
        assertArrayEquals(before, Files.readAllBytes(file));
    }
}
