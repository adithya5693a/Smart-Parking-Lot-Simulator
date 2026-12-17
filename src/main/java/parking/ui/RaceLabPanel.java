package parking.ui;

import parking.api.ParkingApi;
import parking.api.RaceResult;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.function.Consumer;

/**
 * Isolated two-thread race condition demonstration panel.
 */
public class RaceLabPanel extends JPanel {

    private final ParkingApi api;
    private final Consumer<String> statusSink;

    private final UiFormats.ModernButton runBtn = new UiFormats.ModernButton("Run Race Demo (Unsafe vs Synchronized)", UiFormats.PRIMARY, Color.WHITE);
    private final JLabel unsafeBadge = new JLabel("Unsafe: —");
    private final JLabel safeBadge = new JLabel("Synchronized: —");
    private final JTextArea logArea = new JTextArea();

    public RaceLabPanel(ParkingApi api, Consumer<String> statusSink) {
        this.api = api;
        this.statusSink = statusSink;

        setBackground(UiFormats.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        setLayout(new BorderLayout(0, 12));

        UiFormats.RoundedPanel top = new UiFormats.RoundedPanel(
                new FlowLayout(FlowLayout.LEFT, 14, 8), 12, UiFormats.BG_PANEL, UiFormats.BORDER);
        top.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        unsafeBadge.setForeground(UiFormats.OCCUPIED_SLOT);
        unsafeBadge.setFont(new Font("Segoe UI", Font.BOLD, 13));
        safeBadge.setForeground(UiFormats.FREE_SLOT);
        safeBadge.setFont(new Font("Segoe UI", Font.BOLD, 13));

        top.add(runBtn);
        top.add(unsafeBadge);
        top.add(safeBadge);
        add(top, BorderLayout.NORTH);

        UiFormats.RoundedPanel logCard = new UiFormats.RoundedPanel(
                new BorderLayout(0, 8), 12, UiFormats.BG_PANEL, UiFormats.BORDER);
        logCard.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        logCard.add(UiFormats.sectionTitle("Race Execution Log"), BorderLayout.NORTH);

        logArea.setEditable(false);
        logArea.setBackground(UiFormats.BG_INPUT);
        logArea.setForeground(UiFormats.TEXT_PRIMARY);
        logArea.setFont(UiFormats.FONT_MONO);
        logArea.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        logArea.setText("Click 'Run Race Demo' to run two isolated threads competing for the same slot.");
        JScrollPane scroll = new JScrollPane(logArea);
        UiFormats.styleScrollPane(scroll);
        logCard.add(scroll, BorderLayout.CENTER);
        add(logCard, BorderLayout.CENTER);

        runBtn.addActionListener(e -> runDemo());
    }

    private void runDemo() {
        runBtn.setEnabled(false);
        statusSink.accept("Running isolated race demo...");
        new SwingWorker<RaceResult, Void>() {
            @Override
            protected RaceResult doInBackground() throws Exception {
                return api.runRaceDemo();
            }

            @Override
            protected void done() {
                try {
                    RaceResult res = get();
                    unsafeBadge.setText("Unsafe successes: " + res.unsafeSuccesses());
                    safeBadge.setText("Synchronized successes: " + res.safeSuccesses());
                    logArea.setText(String.join("\n", res.log()));
                    statusSink.accept("Race demo completed.");
                } catch (Exception ex) {
                    statusSink.accept("Race demo failed: " + ex.getMessage());
                } finally {
                    runBtn.setEnabled(true);
                }
            }
        }.execute();
    }
}
