package parking.app;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class MainTest {
    private final ByteArrayOutputStream output = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errors = new ByteArrayOutputStream();

    private void run(String... args) {
        Main.run(args, new PrintStream(output), new PrintStream(errors));
    }

    @Test
    void helpReturnsBeforeLaunch() {
        run("--help");
        assertTrue(output.toString().startsWith("Usage:"));
        assertFalse(output.toString().contains("Selected database"));
        assertEquals("", errors.toString());
    }

    @Test
    void acceptsDefaultAndExplicitDatabasePaths() {
        run();
        assertTrue(output.toString().contains(Path.of("data", "parking.db").toString()));
        output.reset();
        run("--db", "test lot.db");
        assertTrue(output.toString().contains("test lot.db"));
        assertEquals("", errors.toString());
    }

    @Test
    void rejectsMalformedArguments() {
        for (String[] args : new String[][] {{"--other"}, {"--db"}, {"--db", ""},
                {"--help", "x"}, {"--db", "--help"}, {"--db", "x", "y"}, {"--db", "a\0b"}}) {
            errors.reset();
            run(args);
            assertTrue(errors.toString().startsWith("Usage:"));
            assertEquals("", output.toString());
        }
    }
}
