package parking.ui;

import parking.app.Main;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.FutureTask;
import java.util.function.BooleanSupplier;

/** Standalone desktop acceptance run using an isolated database and the real launcher. */
public final class DesktopSmoke {
    private static MainFrame frame;
    private static ParkingDesk desk;
    private static Path output;

    private static void await(String step, BooleanSupplier ready) throws Exception {
        for (int i = 0; i < 400; i++) {
            FutureTask<Boolean> check = new FutureTask<>(ready::getAsBoolean);
            SwingUtilities.invokeAndWait(check);
            if (check.get()) return;
            Thread.sleep(50);
        }
        throw new AssertionError("Timed out at " + step + (desk == null ? "" : " / " + desk.status.getText()));
    }

    private static void click(JButton button) throws Exception {
        await("button enabled", button::isEnabled);
        SwingUtilities.invokeAndWait(() -> button.doClick(0));
    }

    private static void confirm(Runnable action) throws Exception {
        SwingUtilities.invokeLater(action);
        await("confirmation", () -> {
            for (Window w : frame.getOwnedWindows()) {
                if (w instanceof JDialog dialog && dialog.isShowing()
                        && dialog.getContentPane().getComponent(0) instanceof JOptionPane pane) {
                    pane.setValue(JOptionPane.YES_OPTION);
                    return true;
                }
            }
            return false;
        });
    }

    private static void capture(String name) throws Exception {
        if (output == null) return;
        FutureTask<BufferedImage> render = new FutureTask<>(() -> {
            frame.validate();
            BufferedImage image = new BufferedImage(desk.getWidth(), desk.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            desk.printAll(graphics);
            graphics.dispose();
            return image;
        });
        SwingUtilities.invokeAndWait(render);
        ImageIO.write(render.get(), "png", output.resolve(name + ".png").toFile());
    }

    private static Thread launch(Path db) throws Exception {
        Thread app = new Thread(() -> Main.launch(db), "Acceptance");
        app.start();
        await("startup", () -> {
            for (Frame window : Frame.getFrames()) {
                if (window instanceof MainFrame main && main.isShowing()) {
                    frame = main;
                    desk = (ParkingDesk) frame.getContentPane();
                    return desk.dash.start.isEnabled();
                }
            }
            return false;
        });
        return app;
    }

    private static void close(Thread app) throws Exception {
        SwingUtilities.invokeLater(() -> frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_CLOSING)));
        app.join(6000);
        if (app.isAlive()) throw new AssertionError("Window did not close");
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 0) output = Files.createDirectories(Path.of(args[0]));
        Path db = Files.createTempDirectory("parking-demo-").resolve("test.db");
        try {
            Thread app = launch(db);
            var d = desk.dash;
            click(d.start);
            await("running", d.automatic::isEnabled);
            for (String[] entry : new String[][] {{"CAR","KA01AB1234"},{"CAR","KA05MH2011"},
                    {"BIKE","KA02AJ9999"},{"EV","KA41EV1010"},{"EV","KA20EV2020"},{"EV","KA03EV3210"}}) {
                SwingUtilities.invokeAndWait(() -> {
                    d.gate.type.setSelectedItem(entry[0]);
                    d.gate.plate.setText(entry[1]);
                });
                click(d.gate.arrive);
                await("admission", () -> d.gate.arrive.isEnabled() && d.events.getText().contains(entry[1]));
            }
            await("queue", () -> d.gate.queue.getText().contains("KA03EV3210  ·  EV"));
            SwingUtilities.invokeAndWait(() -> d.gate.plate.setText("KA41EV1010"));
            capture("dashboard");
            click(d.gate.depart);
            await("promotion", () -> d.gate.queue.getText().contains("No vehicles") && desk.status.getText().contains("₹"));
            click(d.automatic);
            await("auto traffic", () -> d.events.getText().contains("GA000001") && d.events.getText().contains("GB000001"));
            click(d.automatic);
            await("pause", () -> d.automatic.getText().equals("Resume auto"));
            // A synthetic EV might join the queue. Only admitted vehicles have visits.
            var stored = new FutureTask<>(() -> 1 + Integer.parseInt(d.metrics[1].getText().split(" / ")[0]));
            SwingUtilities.invokeAndWait(stored);
            int expectedVisits = stored.get();
            click(desk.tabs[3]);
            click(desk.lab.run);
            await("race", () -> desk.lab.safe.getText().startsWith("1 /") && desk.lab.unsafe.getText().startsWith("2 /"));
            capture("race");
            click(desk.tabs[0]);
            confirm(() -> d.stop.doClick(0));
            await("stop", d.start::isEnabled);
            click(desk.tabs[2]);
            SwingUtilities.invokeAndWait(() -> desk.presets.name.setText("Campus East"));
            click(desk.presets.create);
            await("create", () -> desk.presets.table.getRowCount() == 2);
            SwingUtilities.invokeAndWait(() -> desk.presets.cars.setText("12"));
            click(desk.presets.update);
            await("update", () -> desk.presets.selected() != null && desk.presets.selected().car() == 12);
            capture("presets");
            close(app);
            app = launch(db);
            click(desk.tabs[1]);
            await("history after reopen", () -> desk.history.visits.getRowCount() == expectedVisits);
            capture("history");
            click(desk.tabs[2]);
            SwingUtilities.invokeAndWait(() -> desk.presets.table.setRowSelectionInterval(0, 0));
            confirm(() -> desk.presets.delete.doClick(0));
            await("delete", () -> desk.presets.table.getRowCount() == 1);
            click(desk.tabs[0]);
            click(desk.dash.start);
            await("restart", desk.dash.stop::isEnabled);
            // This second session has only generated vehicles, so any revenue must be automatic.
            var live = desk.dash;
            click(live.automatic);
            await("automatic payment", () -> live.events.getText().contains("Auto · ")
                    && live.events.getText().contains("Collected ₹")
                    && !live.metrics[4].getText().equals("₹0.00"));
            click(live.automatic);
            await("paused after payment", () -> live.automatic.getText().equals("Resume auto"));
            capture("automatic");
            System.out.println("Auto mode collected a fee without a manual departure.");
            confirm(() -> frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_CLOSING)));
            app.join(6000);
            if (app.isAlive()) throw new AssertionError("Active close failed");
            SwingUtilities.invokeAndWait(() -> {
                for (Window window : Window.getWindows()) {
                    if (window.isDisplayable()) throw new AssertionError("Window remains " + window);
                }
            });
            for (Thread thread : Thread.getAllStackTraces().keySet()) {
                if (thread.getName().matches("Clock|Gate-[AB]|Race-[AB]")) {
                    throw new AssertionError("Worker remains " + thread.getName());
                }
            }
            System.out.println("Desktop acceptance passed with real Swing, parking engine and SQLite.");
            System.exit(0);
        } catch (Throwable failure) {
            failure.printStackTrace();
            System.exit(1);
        }
    }
}
