package parking.app;

import parking.api.StoreException;
import parking.core.ParkingEngine;
import parking.data.SqliteParkingStore;
import parking.ui.MainFrame;

import javax.swing.*;
import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.PrintStream;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

public final class Main {
    private static final String USAGE = "Usage: parking.app.Main [--db <path> | --help]";

    private Main() {}

    public static void main(String[] args) {
        Path database = parse(args, System.out, System.err);
        if (database == null) return;
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("Smart Parking requires a graphical desktop.");
            return;
        }

        if (launch(database)) {
            // All engine workers have stopped and SQLite has closed the session.
            // macOS can keep the AWT process alive after the last frame is disposed.
            System.exit(0);
        }
    }

    /** Blocking desktop lifecycle for a non-EDT launcher or an embedded test. */
    public static boolean launch(Path database) {
        if (SwingUtilities.isEventDispatchThread()) throw new IllegalStateException("Run from the launcher thread");
        // The launcher thread initializes SQLite before Swing starts accepting commands.
        SqliteParkingStore store = new SqliteParkingStore(database);
        try {
            store.initialize();
        } catch (StoreException failure) {
            String message = "Cannot open " + database.toAbsolutePath()
                    + "\n" + failure.getMessage() + "\nChoose a writable path using --db.";
            System.err.println(message);
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                    message, "Smart Parking", JOptionPane.ERROR_MESSAGE));
            return false;
        }

        ParkingEngine engine = new ParkingEngine(store);
        CountDownLatch closed = new CountDownLatch(1);
        AtomicReference<RuntimeException> startupFailure = new AtomicReference<>();
        SwingUtilities.invokeLater(() -> {
            try {
                MainFrame frame = new MainFrame(engine, store);
                frame.addWindowListener(new WindowAdapter() {
                    @Override public void windowClosed(WindowEvent event) { closed.countDown(); }
                });
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.APP_QUIT_HANDLER)) {
                    Desktop.getDesktop().setQuitHandler((event, response) -> {
                        response.cancelQuit();
                        SwingUtilities.invokeLater(() -> frame.dispatchEvent(
                                new WindowEvent(frame, WindowEvent.WINDOW_CLOSING)));
                    });
                }
                frame.setVisible(true);
            } catch (RuntimeException failure) {
                startupFailure.set(failure);
                closed.countDown();
            }
        });
        // Keep Maven's exec:java class loader alive without blocking the event thread.
        try {
            closed.await();
            if (startupFailure.get() != null) throw startupFailure.get();
            return true;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    // [U1 | Command-line arguments]
    static Path parse(String[] args, PrintStream out, PrintStream err) {
        Path defaultPath = Boolean.getBoolean("parking.macApp")
                ? Path.of(System.getProperty("user.home"), "Library", "Application Support",
                        "Smart Parking", "data", "parking.db")
                : Path.of("data", "parking.db");
        if (args.length == 0) return defaultPath;
        if (args.length == 1 && "--help".equals(args[0])) {
            out.println(USAGE);
            out.println("Default database path is " + defaultPath);
            return null;
        }
        if (args.length == 2 && "--db".equals(args[0])
                && !args[1].isBlank() && !args[1].startsWith("--")) {
            try {
                return Path.of(args[1]);
            } catch (InvalidPathException invalid) {
                err.println("Invalid database path.");
            }
        }
        err.println(USAGE);
        return null;
    }
}
