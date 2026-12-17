package parking.app;

import java.io.PrintStream;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

public final class Main {
    private static final String USAGE = "Usage: parking.app.Main [--db <path> | --help]";

    private Main() {}

    // [U1 | Command-line arguments]
    public static void main(String[] args) {
        run(args, System.out, System.err);
    }

    static void run(String[] args, PrintStream out, PrintStream err) {
        if (args.length == 1 && "--help".equals(args[0])) {
            out.println(USAGE);
            out.println("Default database path is data/parking.db");
            return;
        }

        Path database = Path.of("data", "parking.db");
        if (args.length != 0) {
            if (args.length != 2 || !"--db".equals(args[0])
                    || args[1].isBlank() || args[1].startsWith("--")) {
                err.println(USAGE);
                return;
            }
            try {
                database = Path.of(args[1]);
            } catch (InvalidPathException invalid) {
                err.println(USAGE);
                return;
            }
        }
        // Final wiring follows review of the UI and SQLite modules.
        out.println("Selected database path: " + database);
        out.println("Desktop integration pending. No database opened.");
    }
}
