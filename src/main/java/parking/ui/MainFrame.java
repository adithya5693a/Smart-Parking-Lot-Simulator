package parking.ui;

import parking.api.HistoryAccess;
import parking.api.ParkingApi;
import parking.api.Preset;
import parking.api.SessionState;
import parking.api.Snapshot;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Objects;

/**
 * Main application window for the Smart Parking Lot Simulator.
 * Uses only ParkingApi and HistoryAccess interfaces.
 */
public class MainFrame extends JFrame {

    private final ParkingApi api;
    private final HistoryAccess history;

    private final DashboardPanel dashboardPanel;
    private final LotMapPanel lotMapPanel;
    private final GatePanel gatePanel;
    private final HistoryPanel historyPanel;
    private final PresetPanel presetPanel;
    private final RaceLabPanel raceLabPanel;

    private final JLabel statusLabel;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentDeck = new JPanel(cardLayout);
    private final Timer refreshTimer;
    private volatile boolean refreshInFlight = false;
    private volatile Preset selectedPreset = new Preset("default", "Demo Lot", 3, 6, 2);

    public MainFrame(ParkingApi api, HistoryAccess history) {
        super("Smart Parking Lot Simulator");
        UiFormats.applyGlobalLookAndFeel();

        this.api = Objects.requireNonNull(api, "api");
        this.history = Objects.requireNonNull(history, "history");

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setSize(1200, 760);
        setMinimumSize(new Dimension(980, 640));
        setLocationRelativeTo(null);
        getContentPane().setBackground(UiFormats.BG_APP);
        setLayout(new BorderLayout(0, 0));

        this.lotMapPanel = new LotMapPanel();
        this.dashboardPanel = new DashboardPanel(api, this::getSelectedPreset, this::setStatus, this::triggerRefreshNow);
        this.gatePanel = new GatePanel(api, this::setStatus, this::triggerRefreshNow);
        this.historyPanel = new HistoryPanel(history, this::setStatus);
        this.presetPanel = new PresetPanel(history, preset -> {
            this.selectedPreset = preset;
            dashboardPanel.setSelectedPresetLabel(preset);
            setStatus("Selected preset: " + preset.name());
        }, this::setStatus);
        this.raceLabPanel = new RaceLabPanel(api, this::setStatus);

        // Top modern header + pill navigation
        JPanel headerBar = new JPanel(new BorderLayout(16, 0));
        headerBar.setBackground(UiFormats.BG_PANEL);
        headerBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiFormats.BORDER),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));

        JPanel brandBox = new JPanel(new BorderLayout(2, 0));
        brandBox.setOpaque(false);
        JLabel appTitle = new JLabel("Smart Parking Lot");
        appTitle.setForeground(UiFormats.TEXT_PRIMARY);
        appTitle.setFont(new Font("Segoe UI", Font.BOLD, 17));
        JLabel appSub = new JLabel("Live Simulation & Gate Control");
        appSub.setForeground(UiFormats.TEXT_MUTED);
        appSub.setFont(UiFormats.FONT_SMALL);
        brandBox.add(appTitle, BorderLayout.NORTH);
        brandBox.add(appSub, BorderLayout.SOUTH);
        headerBar.add(brandBox, BorderLayout.WEST);

        JPanel navPills = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        navPills.setOpaque(false);
        ButtonGroup navGroup = new ButtonGroup();
        navPills.add(createNavPill("Live Lot", "live", true, navGroup));
        navPills.add(createNavPill("History & Export", "history", false, navGroup));
        navPills.add(createNavPill("Presets", "presets", false, navGroup));
        navPills.add(createNavPill("Concurrency Lab", "racelab", false, navGroup));
        headerBar.add(navPills, BorderLayout.EAST);
        add(headerBar, BorderLayout.NORTH);

        // Live tab layout
        JPanel liveTab = new JPanel(new BorderLayout(12, 12));
        liveTab.setBackground(UiFormats.BG_APP);
        liveTab.setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        liveTab.add(dashboardPanel, BorderLayout.NORTH);
        liveTab.add(lotMapPanel, BorderLayout.CENTER);
        liveTab.add(gatePanel, BorderLayout.EAST);

        contentDeck.setBackground(UiFormats.BG_APP);
        contentDeck.add(liveTab, "live");
        contentDeck.add(historyPanel, "history");
        contentDeck.add(presetPanel, "presets");
        contentDeck.add(raceLabPanel, "racelab");
        add(contentDeck, BorderLayout.CENTER);

        // Minimal status footer
        JPanel statusBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 7));
        statusBar.setBackground(UiFormats.BG_PANEL);
        statusBar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UiFormats.BORDER));
        statusLabel = new JLabel("Ready. Select a preset or press Start Session.");
        statusLabel.setForeground(UiFormats.TEXT_MUTED);
        statusLabel.setFont(UiFormats.FONT_SMALL);
        statusBar.add(statusLabel);
        add(statusBar, BorderLayout.SOUTH);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                handleWindowClose();
            }
        });

        refreshTimer = new Timer(500, e -> triggerRefreshNow());
        refreshTimer.setRepeats(true);
        refreshTimer.start();

        dashboardPanel.setSelectedPresetLabel(selectedPreset);
        triggerRefreshNow();
        presetPanel.reloadPresetsAsync();
        historyPanel.reloadSessionsAsync();
    }

    private UiFormats.ModernToggle createNavPill(String label, String cardKey, boolean selected, ButtonGroup group) {
        UiFormats.ModernToggle btn = new UiFormats.ModernToggle(label, UiFormats.PRIMARY, UiFormats.BG_CARD);
        btn.setSelected(selected);
        group.add(btn);
        btn.addActionListener(e -> cardLayout.show(contentDeck, cardKey));
        return btn;
    }

    private Preset getSelectedPreset() {
        return selectedPreset;
    }

    public void setStatus(String message) {
        if (SwingUtilities.isEventDispatchThread()) {
            statusLabel.setText(message);
        } else {
            SwingUtilities.invokeLater(() -> statusLabel.setText(message));
        }
    }

    public void triggerRefreshNow() {
        if (refreshInFlight) {
            return;
        }
        refreshInFlight = true;
        new SwingWorker<Snapshot, Void>() {
            @Override
            protected Snapshot doInBackground() {
                return api.snapshot();
            }

            @Override
            protected void done() {
                try {
                    Snapshot snap = get();
                    if (snap != null) {
                        dashboardPanel.updateSnapshot(snap);
                        lotMapPanel.updateSnapshot(snap);
                        gatePanel.updateSnapshot(snap);
                    }
                } catch (Exception ex) {
                    setStatus("Refresh error: " + ex.getMessage());
                } finally {
                    refreshInFlight = false;
                }
            }
        }.execute();
    }

    private void handleWindowClose() {
        Snapshot snap = api.snapshot();
        boolean active = snap != null && (snap.state() == SessionState.RUNNING || snap.state() == SessionState.STOPPING);
        if (active) {
            int choice = JOptionPane.showConfirmDialog(
                    this,
                    "A parking session is currently running. Stop the session and exit?",
                    "Confirm Exit",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
            setStatus("Stopping active session before exit...");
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
                        refreshTimer.stop();
                        dispose();
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(
                                MainFrame.this,
                                "Failed to stop session cleanly: " + ex.getMessage(),
                                "Stop Error",
                                JOptionPane.ERROR_MESSAGE
                        );
                    }
                }
            }.execute();
        } else {
            refreshTimer.stop();
            dispose();
        }
    }
}
