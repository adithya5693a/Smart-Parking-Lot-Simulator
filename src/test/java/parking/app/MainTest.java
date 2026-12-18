package parking.app;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class MainTest {
    private final ByteArrayOutputStream output = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errors = new ByteArrayOutputStream();

    private Path run(String... args) {
        return Main.parse(args, new PrintStream(output), new PrintStream(errors));
    }

    @Test
    void helpReturnsBeforeLaunch() {
        assertNull(run("--help"));
        assertTrue(output.toString().startsWith("Usage:"));
        assertFalse(output.toString().contains("Selected database"));
        assertEquals("", errors.toString());
    }

    @Test
    void acceptsDefaultAndExplicitDatabasePaths() {
        assertEquals(Path.of("data", "parking.db"), run());
        assertEquals(Path.of("test lot.db"), run("--db", "test lot.db"));
        assertEquals("", errors.toString());
    }

    @Test
    void rejectsMalformedArguments() {
        for (String[] args : new String[][] {{"--other"}, {"--db"}, {"--db", ""},
                {"--help", "x"}, {"--db", "--help"}, {"--db", "x", "y"}, {"--db", "a\0b"}}) {
            errors.reset();
            assertNull(run(args));
            assertTrue(errors.toString().contains("Usage:"));
            assertEquals("", output.toString());
        }
    }
}
