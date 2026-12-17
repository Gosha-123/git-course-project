package edu.chronicle;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class ChronicleCliTest {
    @TempDir Path directory;
    private String previousFile;

    @BeforeEach void useTemporaryJournal() {
        previousFile = System.getProperty("chronicle.file");
        System.setProperty("chronicle.file", directory.resolve("journal.txt").toString());
    }

    @AfterEach void restoreProperty() {
        if (previousFile == null) {
            System.clearProperty("chronicle.file");
        } else {
            System.setProperty("chronicle.file", previousFile);
        }
    }

    private List<String> outputLines(String... args) throws IOException {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
            ChronicleCli.run(args);
        } finally {
            System.setOut(original);
        }
        String output = buffer.toString(StandardCharsets.UTF_8);
        return Arrays.stream(output.split("\\R")).filter(line -> !line.isEmpty())
                .collect(Collectors.toList());
    }

    @Test void listLimitPrintsOnlyLastEntriesAndPlainListPrintsAll() throws Exception {
        Path file = directory.resolve("journal.txt");
        Files.write(file, List.of("Первая", "Вторая", "Третья"), StandardCharsets.UTF_8);

        assertEquals(List.of("Вторая", "Третья"), outputLines("list", "--limit", "2"));
        assertEquals(List.of("Первая", "Вторая", "Третья"),
                outputLines("list", "--limit", "10"));
        assertEquals(List.of("Первая", "Вторая", "Третья"), outputLines("list"));
    }

    @Test void listLimitOnMissingJournalIsEmptyAndDoesNotCreateFile() throws Exception {
        Path file = directory.resolve("journal.txt");

        assertTrue(outputLines("list", "--limit", "5").isEmpty());
        assertFalse(Files.exists(file));
    }

    @Test void invalidLimitValuesAreRejected() {
        List<String[]> invalid = List.of(
                new String[]{"list", "--limit"},
                new String[]{"list", "--limit", "0"},
                new String[]{"list", "--limit", "-2"},
                new String[]{"list", "--limit", "abc"},
                new String[]{"list", "--limit", "1.5"},
                new String[]{"list", "--limit", "2", "extra"},
                new String[]{"list", "extra"});
        for (String[] args : invalid) {
            assertThrows(IllegalArgumentException.class, () -> ChronicleCli.run(args),
                    () -> "args: " + Arrays.toString(args));
        }
    }
}
