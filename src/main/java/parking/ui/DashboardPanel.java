package parking.ui;

import parking.api.ParkingApi;
import parking.api.Preset;
import parking.api.SessionState;
import parking.api.Snapshot;
import parking.api.WorkerView;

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
import java.awt.GridLayout;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Top dashboard bar showing session controls, KPI cards, clock, worker status, and recent events.
 */
public class DashboardPanel extends JPanel {

    private final ParkingApi api;
    private final Supplier<Preset> presetSupplier;
    private final Consumer<String> statusSink;
    private final Runnable refreshTrigger;

    private final JLabel stateValue = createMetricValue("IDLE");
    private final JLabel minuteValue = createMetricValue("0 min");
    private final JLabel occupancyValue = createMetricValue("0 / 0");
    private final JLabel queueValue = createMetricValue("0");
    private final JLabel revenueValue = createMetricValue("₹0.00");
    private final JLabel presetLabel = new JLabel("Preset: Demo Lot");

    private final UiFormats.ModernButton startBtn = new UiFormats.ModernButton("Start Session", UiFormats.FREE_SLOT, Color.WHITE);
    private final UiFormats.ModernButton stopBtn = new UiFormats.ModernButton("Stop Session", UiFormats.OCCUPIED_SLOT, Color.WHITE);
    private final UiFormats.ModernToggle autoToggle = new UiFormats.ModernToggle("Auto Traffic: OFF", UiFormats.PRIMARY, UiFormats.BG_CARD);
    private final JLabel workersLabel = new JLabel("Workers: idle");
    private final JTextArea eventsArea = new JTextArea(3, 40);

    public DashboardPanel(ParkingApi api,
                          Supplier<Preset> presetSupplier,
                          Consumer<String> statusSink,
                          Runnable refreshTrigger) {
        this.api = api;
        this.presetSupplier = presetSupplier;
        this.statusSink = statusSink;
        this.refreshTrigger = refreshTrigger;

        setOpaque(false);
        setLayout(new BorderLayout(0, 10));

        // KPI Metric cards row
        JPanel metrics = new JPanel(new GridLayout(1, 5, 12, 0));
        metrics.setOpaque(false);
        metrics.add(wrapMetric("Session State", stateValue));
        metrics.add(wrapMetric("Simulated Clock", minuteValue));
        metrics.add(wrapMetric("Active Occupancy", occupancyValue));
        metrics.add(wrapMetric("Waiting Queue", queueValue));
        metrics.add(wrapMetric("Completed Revenue", revenueValue));
        add(metrics, BorderLayout.NORTH);

        // Action toolbar card
        UiFormats.RoundedPanel controlCard = new UiFormats.RoundedPanel(
                new BorderLayout(12, 0), 12, UiFormats.BG_PANEL, UiFormats.BORDER);
        controlCard.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftActions.setOpaque(false);
        presetLabel.setForeground(UiFormats.ACCENT);
        presetLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        leftActions.add(presetLabel);
        leftActions.add(startBtn);
        leftActions.add(stopBtn);
        leftActions.add(autoToggle);

        workersLabel.setForeground(UiFormats.TEXT_MUTED);
        workersLabel.setFont(UiFormats.FONT_SMALL);

        controlCard.add(leftActions, BorderLayout.WEST);
        controlCard.add(workersLabel, BorderLayout.EAST);
        add(controlCard, BorderLayout.CENTER);

        // Compact Recent Events card
        UiFormats.RoundedPanel eventsCard = new UiFormats.RoundedPanel(
                new BorderLayout(6, 4), 12, UiFormats.BG_PANEL, UiFormats.BORDER);
        eventsCard.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JLabel evTitle = new JLabel("Activity Log");
        evTitle.setForeground(UiFormats.TEXT_MUTED);
        evTitle.setFont(UiFormats.FONT_SMALL);
        eventsCard.add(evTitle, BorderLayout.NORTH);

        eventsArea.setEditable(false);
        eventsArea.setBackground(UiFormats.BG_INPUT);
        eventsArea.setForeground(UiFormats.TEXT_PRIMARY);
        eventsArea.setFont(UiFormats.FONT_MONO);
        eventsArea.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        JScrollPane scroll = new JScrollPane(eventsArea);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiFormats.BG_INPUT);
        eventsCard.add(scroll, BorderLayout.CENTER);
        add(eventsCard, BorderLayout.SOUTH);

        startBtn.addActionListener(e -> runStart());
        stopBtn.addActionListener(e -> runStop());
        autoToggle.addActionListener(e -> runToggleAuto());
    }

    public void setSelectedPresetLabel(Preset preset) {
        if (preset != null) {
            presetLabel.setText(preset.name()
                    + "  (B:" + preset.bikes() + " · C:" + preset.cars() + " · E:" + preset.evs() + ")");
        }
    }

    public void updateSnapshot(Snapshot snap) {
        SessionState st = snap.state();
        stateValue.setText(UiFormats.stateLabel(st));
        stateValue.setForeground(st == SessionState.RUNNING ? UiFormats.FREE_SLOT
                : (st == SessionState.FAILED ? UiFormats.OCCUPIED_SLOT : UiFormats.TEXT_PRIMARY));
        minuteValue.setText(UiFormats.formatMinutes(snap.minute()));

        long occupied = snap.slots().stream().filter(s -> !s.plate().isEmpty()).count();
        occupancyValue.setText(occupied + " / " + snap.slots().size());
        queueValue.setText(String.valueOf(snap.waitingPlates().size()));
        revenueValue.setText(UiFormats.formatInr(snap.revenuePaise()));

        boolean canStart = (st == SessionState.IDLE || st == SessionState.STOPPED);
        boolean isRunning = (st == SessionState.RUNNING);
        boolean canStop = (st == SessionState.RUNNING || st == SessionState.FAILED);

        startBtn.setEnabled(canStart);
        stopBtn.setEnabled(canStop);
        autoToggle.setEnabled(isRunning);
        autoToggle.setSelected(snap.autoEnabled());
        autoToggle.setText(snap.autoEnabled() ? "Auto Traffic: ON" : "Auto Traffic: OFF");

        if (snap.workers().isEmpty()) {
            workersLabel.setText("Workers: idle");
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < snap.workers().size(); i++) {
                WorkerView w = snap.workers().get(i);
                if (i > 0) sb.append("   •   ");
                sb.append(w.name()).append(w.alive() ? " (active)" : " (stopped)");
            }
            workersLabel.setText(sb.toString());
        }

        if (snap.events().isEmpty()) {
            eventsArea.setText("No events yet. Press Start Session to begin.");
            eventsArea.setForeground(UiFormats.TEXT_MUTED);
        } else {
            eventsArea.setForeground(UiFormats.TEXT_PRIMARY);
            eventsArea.setText(String.join("\n", snap.events()));
            eventsArea.setCaretPosition(0);
        }
    }

    private void runStart() {
        Preset preset = presetSupplier.get();
        startBtn.setEnabled(false);
        statusSink.accept("Starting session with preset: " + preset.name() + "...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                api.start(preset);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    statusSink.accept("Session started.");
                } catch (Exception ex) {
                    statusSink.accept("Start failed: " + ex.getMessage());
                } finally {
                    refreshTrigger.run();
                }
            }
        }.execute();
    }

    private void runStop() {
        stopBtn.setEnabled(false);
        statusSink.accept("Stopping session...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                api.stop();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    statusSink.accept("Session stopped.");
                } catch (Exception ex) {
                    statusSink.accept("Stop failed: " + ex.getMessage());
                } finally {
                    refreshTrigger.run();
                }
            }
        }.execute();
    }

    private void runToggleAuto() {
        boolean target = autoToggle.isSelected();
        autoToggle.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                api.setAuto(target);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    statusSink.accept("Auto traffic " + (target ? "enabled" : "paused") + ".");
                } catch (Exception ex) {
                    statusSink.accept("Auto toggle failed: " + ex.getMessage());
                } finally {
                    refreshTrigger.run();
                }
            }
        }.execute();
    }

    private static JLabel createMetricValue(String initial) {
        JLabel lbl = new JLabel(initial);
        lbl.setForeground(UiFormats.TEXT_PRIMARY);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 18));
        return lbl;
    }

    private static JPanel wrapMetric(String title, JLabel valueLabel) {
        UiFormats.RoundedPanel card = new UiFormats.RoundedPanel(
                new BorderLayout(0, 4), 12, UiFormats.BG_PANEL, UiFormats.BORDER);
        card.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        JLabel titleLbl = new JLabel(title);
        titleLbl.setForeground(UiFormats.TEXT_MUTED);
        titleLbl.setFont(UiFormats.FONT_SMALL);
        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }
}
