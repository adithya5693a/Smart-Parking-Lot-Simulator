package parking.ui;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.nio.file.Path;
import java.util.concurrent.FutureTask;
import java.util.function.BooleanSupplier;

/** Run on a desktop. Optional argument is a directory for actual window captures. */
public final class PreviewSmoke {
    private static Preview.SampleDesk desk;
    private static JFrame frame;
    private static Robot robot;

    private static void await(BooleanSupplier condition) throws Exception {
        for (int i = 0; i < 120; i++) {
            FutureTask<Boolean> check = new FutureTask<>(condition::getAsBoolean);
            SwingUtilities.invokeAndWait(check);
            if (check.get()) return;
            Thread.sleep(50);
        }
        throw new AssertionError("Timed out waiting for Swing");
    }

    private static void capture(String[] args, String name) throws Exception {
        if (args.length == 0) return;
        robot.waitForIdle();
        Thread.sleep(150);
        FutureTask<Rectangle> area = new FutureTask<>(() -> new Rectangle(desk.getLocationOnScreen(), desk.getSize()));
        SwingUtilities.invokeAndWait(area);
        ImageIO.write(robot.createScreenCapture(area.get()), "png", Path.of(args[0], name + ".png").toFile());
    }

    private static void click(JButton button) throws Exception {
        System.out.println("Click " + button.getText());
        await(button::isEnabled);
        SwingUtilities.invokeAndWait(() -> button.doClick(0));
    }

    public static void main(String[] args) throws Exception {
        robot = new Robot();
        robot.mouseMove(1, 1);
        SwingUtilities.invokeAndWait(() -> {
            frame = new JFrame("Member 1 smoke");
            desk = new Preview.SampleDesk();
            desk.attach(frame);
            frame.setVisible(true);
        });
        try {
            DashboardPanel d = desk.dash;
            await(() -> d.automatic.isEnabled() && d.layouts.getItemCount() == 2);
            capture(args, "dashboard");
            click(d.automatic);
            await(() -> d.automatic.getText().equals("Resume auto"));
            SwingUtilities.invokeAndWait(() -> d.gate.plate.setText("bad"));
            click(d.gate.arrive);
            await(() -> desk.status.getText().contains("4–12"));
            SwingUtilities.invokeAndWait(() -> d.gate.plate.setText("ka1234"));
            click(d.gate.arrive);
            await(() -> d.events.getText().contains("KA1234"));
            click(d.gate.depart);
            await(() -> d.events.getText().contains("departure"));
            click(desk.tabs[1]);
            await(() -> desk.history.visits.getRowCount() == 5);
            capture(args, "history");
            SwingUtilities.invokeAndWait(() -> desk.history.sessions.setSelectedIndex(1));
            await(() -> desk.history.visits.getRowCount() == 1);
            click(desk.tabs[2]);
            capture(args, "presets");
            SwingUtilities.invokeAndWait(() -> desk.presets.name.setText("Smoke"));
            click(desk.presets.create);
            await(() -> desk.presets.table.getRowCount() == 3);
            SwingUtilities.invokeAndWait(() -> desk.presets.name.setText("Edited"));
            click(desk.presets.update);
            await(() -> desk.presets.selected().title().equals("Edited"));
            confirm(desk.presets.delete);
            await(() -> desk.presets.table.getRowCount() == 2);
            click(desk.tabs[3]);
            click(desk.lab.run);
            await(() -> desk.lab.safe.getText().equals("1 / 2 claims"));
            capture(args, "race-lab");
            click(desk.tabs[0]);
            confirm(d.stop);
            await(d.start::isEnabled);
            SwingUtilities.invokeAndWait(() -> d.layouts.setSelectedIndex(1));
            click(d.start);
            await(() -> d.metrics[1].getText().endsWith("/ 60"));
            System.out.println("Desktop smoke passed");
        } finally {
            SwingUtilities.invokeAndWait(frame::dispose);
        }
    }

    private static void confirm(JButton button) throws Exception {
        System.out.println("Click " + button.getText());
        await(button::isEnabled);
        SwingUtilities.invokeLater(() -> button.doClick(0));
        await(() -> java.util.Arrays.stream(Window.getWindows()).anyMatch(w -> w instanceof JDialog && w.isShowing()));
        robot.delay(200);
        robot.keyPress(KeyEvent.VK_ENTER);
        robot.keyRelease(KeyEvent.VK_ENTER);
    }
}
