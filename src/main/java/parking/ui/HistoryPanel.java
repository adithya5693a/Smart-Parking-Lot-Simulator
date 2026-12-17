package parking.ui;

import parking.api.HistoryAccess;
import parking.api.SessionInfo;
import parking.api.Visit;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/**
 * Session history viewer, visit table, CSV export, and file preview panel.
 */
public class HistoryPanel extends JPanel {

    private final HistoryAccess history;
    private final Consumer<String> statusSink;

    private final JComboBox<SessionItem> sessionCombo = new JComboBox<>();
    private final DefaultTableModel visitModel = new DefaultTableModel(
            new Object[]{"Plate", "Type", "Slot", "Entry Min", "Exit Min", "Fee (INR)", "Status"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTextArea previewArea = new JTextArea();

    public HistoryPanel(HistoryAccess history, Consumer<String> statusSink) {
        this.history = history;
        this.statusSink = statusSink;

        setBackground(UiFormats.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        setLayout(new BorderLayout(0, 12));

        UiFormats.RoundedPanel top = new UiFormats.RoundedPanel(
                new FlowLayout(FlowLayout.LEFT, 10, 6), 12, UiFormats.BG_PANEL, UiFormats.BORDER);
        top.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        JLabel lbl = new JLabel("Session");
        lbl.setForeground(UiFormats.TEXT_MUTED);
        lbl.setFont(UiFormats.FONT_SMALL);

        sessionCombo.setBackground(UiFormats.BG_INPUT);
        sessionCombo.setForeground(UiFormats.TEXT_PRIMARY);
        sessionCombo.setFont(UiFormats.FONT_BODY);

        UiFormats.ModernButton refreshBtn = new UiFormats.ModernButton("Refresh", UiFormats.BG_CARD, UiFormats.TEXT_PRIMARY);
        UiFormats.ModernButton exportBtn = new UiFormats.ModernButton("Export CSV", UiFormats.PRIMARY, Color.WHITE);
        UiFormats.ModernButton previewBtn = new UiFormats.ModernButton("Preview File", UiFormats.BG_CARD, UiFormats.TEXT_PRIMARY);

        top.add(lbl);
        top.add(sessionCombo);
        top.add(refreshBtn);
        top.add(exportBtn);
        top.add(previewBtn);
        add(top, BorderLayout.NORTH);

        UiFormats.RoundedPanel tableCard = new UiFormats.RoundedPanel(
                new BorderLayout(0, 8), 12, UiFormats.BG_PANEL, UiFormats.BORDER);
        tableCard.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        tableCard.add(UiFormats.sectionTitle("Session Visits"), BorderLayout.NORTH);

        JTable visitTable = new JTable(visitModel);
        visitTable.setFillsViewportHeight(true);
        UiFormats.styleTable(visitTable);
        JScrollPane tableScroll = new JScrollPane(visitTable);
        UiFormats.styleScrollPane(tableScroll);
        tableCard.add(tableScroll, BorderLayout.CENTER);

        UiFormats.RoundedPanel previewCard = new UiFormats.RoundedPanel(
                new BorderLayout(0, 8), 12, UiFormats.BG_PANEL, UiFormats.BORDER);
        previewCard.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        previewCard.add(UiFormats.sectionTitle("Exported CSV Preview"), BorderLayout.NORTH);

        previewArea.setEditable(false);
        previewArea.setBackground(UiFormats.BG_INPUT);
        previewArea.setForeground(UiFormats.TEXT_PRIMARY);
        previewArea.setFont(UiFormats.FONT_MONO);
        previewArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        previewArea.setText("Export a session or choose a CSV file to preview its contents.");
        JScrollPane previewScroll = new JScrollPane(previewArea);
        UiFormats.styleScrollPane(previewScroll);
        previewCard.add(previewScroll, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableCard, previewCard);
        split.setResizeWeight(0.65);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setBackground(UiFormats.BG_APP);
        split.setDividerSize(8);
        add(split, BorderLayout.CENTER);

        refreshBtn.addActionListener(e -> reloadSessionsAsync());
        sessionCombo.addActionListener(e -> {
            SessionItem item = (SessionItem) sessionCombo.getSelectedItem();
            if (item != null) {
                loadVisitsAsync(item.info.id());
            }
        });
        exportBtn.addActionListener(e -> exportSelectedSession());
        previewBtn.addActionListener(e -> previewSelectedFile());
    }

    public void reloadSessionsAsync() {
        new SwingWorker<List<SessionInfo>, Void>() {
            @Override
            protected List<SessionInfo> doInBackground() throws Exception {
                return history.listSessions();
            }

            @Override
            protected void done() {
                try {
                    List<SessionInfo> sessions = get();
                    sessionCombo.removeAllItems();
                    for (SessionInfo s : sessions) {
                        sessionCombo.addItem(new SessionItem(s));
                    }
                    if (!sessions.isEmpty()) {
                        loadVisitsAsync(sessions.get(0).id());
                    } else {
                        visitModel.setRowCount(0);
                    }
                } catch (Exception ex) {
                    statusSink.accept("Failed to load sessions: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void loadVisitsAsync(String sessionId) {
        new SwingWorker<List<Visit>, Void>() {
            @Override
            protected List<Visit> doInBackground() throws Exception {
                return history.listVisits(sessionId);
            }

            @Override
            protected void done() {
                try {
                    List<Visit> visits = get();
                    visitModel.setRowCount(0);
                    for (Visit v : visits) {
                        boolean open = v.exitMinute() == null;
                        visitModel.addRow(new Object[]{
                                v.plate(),
                                UiFormats.vehicleLabel(v.type()),
                                v.slotId(),
                                v.entryMinute(),
                                open ? "-" : v.exitMinute(),
                                open ? "-" : UiFormats.formatInr(v.feePaise()),
                                open ? "OPEN" : "CLOSED"
                        });
                    }
                } catch (Exception ex) {
                    statusSink.accept("Failed to load visits: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void exportSelectedSession() {
        SessionItem item = (SessionItem) sessionCombo.getSelectedItem();
        if (item == null) {
            statusSink.accept("No session selected to export.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Session Visits to CSV");
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        if (Files.exists(target)) {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "File already exists. Overwrite " + target.getFileName() + "?",
                    "Confirm Overwrite",
                    JOptionPane.YES_NO_OPTION
            );
            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }
        }
        new SwingWorker<List<String>, Void>() {
            @Override
            protected List<String> doInBackground() throws Exception {
                history.exportVisits(item.info.id(), target);
                return history.previewExport(target);
            }

            @Override
            protected void done() {
                try {
                    List<String> lines = get();
                    previewArea.setText(String.join("\n", lines));
                    statusSink.accept("Exported to " + target);
                } catch (Exception ex) {
                    statusSink.accept("Export failed: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void previewSelectedFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Preview Exported CSV File");
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path file = chooser.getSelectedFile().toPath();
        new SwingWorker<List<String>, Void>() {
            @Override
            protected List<String> doInBackground() throws Exception {
                return history.previewExport(file);
            }

            @Override
            protected void done() {
                try {
                    List<String> lines = get();
                    previewArea.setText(String.join("\n", lines));
                    statusSink.accept("Previewed " + file.getFileName());
                } catch (Exception ex) {
                    statusSink.accept("Preview failed: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private static final class SessionItem {
        final SessionInfo info;

        SessionItem(SessionInfo info) {
            this.info = info;
        }

        @Override
        public String toString() {
            return info.presetName() + " [" + info.status() + "] - " + info.startedAt();
        }
    }
}
