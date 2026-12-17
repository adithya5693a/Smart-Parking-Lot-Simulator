package parking.ui;

import parking.api.Outcome;
import parking.api.OutcomeKind;
import parking.api.ParkingApi;
import parking.api.SessionState;
import parking.api.Snapshot;
import parking.api.VehicleType;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.function.Consumer;

/**
 * Manual entry/departure gate controls and live waiting queue card.
 */
public class GatePanel extends UiFormats.RoundedPanel {

    private final ParkingApi api;
    private final Consumer<String> statusSink;
    private final Runnable refreshTrigger;

    private final JTextField plateField = new JTextField(14);
    private final JComboBox<VehicleType> typeCombo = new JComboBox<>(VehicleType.values());
    private final UiFormats.ModernButton arriveBtn = new UiFormats.ModernButton("Arrive", UiFormats.FREE_SLOT, Color.WHITE);
    private final UiFormats.ModernButton departBtn = new UiFormats.ModernButton("Depart", UiFormats.PRIMARY, Color.WHITE);
    private final JLabel feedbackLabel = new JLabel("Enter plate (4–12 chars) and choose type.");
    private final DefaultListModel<String> waitingModel = new DefaultListModel<>();

    public GatePanel(ParkingApi api, Consumer<String> statusSink, Runnable refreshTrigger) {
        super(new BorderLayout(0, 14), 12, UiFormats.BG_PANEL, UiFormats.BORDER);
        this.api = api;
        this.statusSink = statusSink;
        this.refreshTrigger = refreshTrigger;

        setPreferredSize(new Dimension(300, 0));
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        UiFormats.styleInput(plateField);
        typeCombo.setBackground(UiFormats.BG_INPUT);
        typeCombo.setForeground(UiFormats.TEXT_PRIMARY);
        typeCombo.setFont(UiFormats.FONT_BODY);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 0, 5, 0);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel title = new JLabel("Manual Gate");
        title.setForeground(UiFormats.TEXT_PRIMARY);
        title.setFont(UiFormats.FONT_TITLE);
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        form.add(title, gbc);

        gbc.gridy = 1;
        JLabel plateLbl = new JLabel("License Plate");
        plateLbl.setForeground(UiFormats.TEXT_MUTED);
        plateLbl.setFont(UiFormats.FONT_SMALL);
        form.add(plateLbl, gbc);

        gbc.gridy = 2;
        form.add(plateField, gbc);

        gbc.gridy = 3;
        JLabel typeLbl = new JLabel("Vehicle Type");
        typeLbl.setForeground(UiFormats.TEXT_MUTED);
        typeLbl.setFont(UiFormats.FONT_SMALL);
        form.add(typeLbl, gbc);

        gbc.gridy = 4;
        form.add(typeCombo, gbc);

        gbc.gridy = 5; gbc.gridwidth = 1;
        gbc.insets = new Insets(10, 0, 6, 5);
        form.add(arriveBtn, gbc);

        gbc.gridx = 1;
        gbc.insets = new Insets(10, 5, 6, 0);
        form.add(departBtn, gbc);

        gbc.gridx = 0; gbc.gridy = 6; gbc.gridwidth = 2;
        gbc.insets = new Insets(4, 0, 0, 0);
        feedbackLabel.setForeground(UiFormats.TEXT_MUTED);
        feedbackLabel.setFont(UiFormats.FONT_SMALL);
        form.add(feedbackLabel, gbc);

        add(form, BorderLayout.NORTH);

        // Waiting Queue Card
        UiFormats.RoundedPanel waitCard = new UiFormats.RoundedPanel(
                new BorderLayout(0, 6), 10, UiFormats.BG_INPUT, UiFormats.BORDER);
        waitCard.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel waitTitle = new JLabel("Waiting Queue");
        waitTitle.setForeground(UiFormats.TEXT_MUTED);
        waitTitle.setFont(UiFormats.FONT_SMALL);
        waitCard.add(waitTitle, BorderLayout.NORTH);

        JList<String> waitingList = new JList<>(waitingModel);
        waitingList.setBackground(UiFormats.BG_INPUT);
        waitingList.setForeground(UiFormats.TEXT_PRIMARY);
        waitingList.setFont(UiFormats.FONT_MONO);
        JScrollPane waitScroll = new JScrollPane(waitingList);
        waitScroll.setBorder(BorderFactory.createEmptyBorder());
        waitScroll.getViewport().setBackground(UiFormats.BG_INPUT);
        waitCard.add(waitScroll, BorderLayout.CENTER);
        add(waitCard, BorderLayout.CENTER);

        arriveBtn.addActionListener(e -> handleArrive());
        departBtn.addActionListener(e -> handleDepart());
    }

    public void updateSnapshot(Snapshot snap) {
        boolean running = snap.state() == SessionState.RUNNING;
        arriveBtn.setEnabled(running);
        departBtn.setEnabled(running);

        waitingModel.clear();
        for (String plate : snap.waitingPlates()) {
            waitingModel.addElement(plate);
        }
    }

    private void handleArrive() {
        String plate = UiFormats.normalizePlateForDisplay(plateField.getText());
        VehicleType type = (VehicleType) typeCombo.getSelectedItem();
        arriveBtn.setEnabled(false);
        departBtn.setEnabled(false);

        new SwingWorker<Outcome, Void>() {
            @Override
            protected Outcome doInBackground() throws Exception {
                return api.arrive(plate, type);
            }

            @Override
            protected void done() {
                try {
                    Outcome out = get();
                    String msg = out.kind() + ": " + out.message();
                    if (!out.slotId().isEmpty()) {
                        msg += " [" + out.slotId() + "]";
                    }
                    feedbackLabel.setText("<html>" + msg + "</html>");
                    feedbackLabel.setForeground(out.kind() == OutcomeKind.REJECTED ? UiFormats.WARN_COLOR : UiFormats.FREE_SLOT);
                    statusSink.accept(msg);
                    if (out.kind() != OutcomeKind.REJECTED) {
                        plateField.setText("");
                    }
                } catch (Exception ex) {
                    feedbackLabel.setText("Error: " + ex.getMessage());
                    feedbackLabel.setForeground(UiFormats.OCCUPIED_SLOT);
                    statusSink.accept("Arrive error: " + ex.getMessage());
                } finally {
                    refreshTrigger.run();
                }
            }
        }.execute();
    }

    private void handleDepart() {
        String plate = UiFormats.normalizePlateForDisplay(plateField.getText());
        arriveBtn.setEnabled(false);
        departBtn.setEnabled(false);

        new SwingWorker<Outcome, Void>() {
            @Override
            protected Outcome doInBackground() throws Exception {
                return api.depart(plate);
            }

            @Override
            protected void done() {
                try {
                    Outcome out = get();
                    String msg = out.kind() + ": " + out.message();
                    if (out.kind() == OutcomeKind.DEPARTED) {
                        msg += " | Fee: " + UiFormats.formatInr(out.feePaise());
                    }
                    feedbackLabel.setText("<html>" + msg + "</html>");
                    feedbackLabel.setForeground(out.kind() == OutcomeKind.REJECTED ? UiFormats.WARN_COLOR : UiFormats.ACCENT);
                    statusSink.accept(msg);
                    if (out.kind() != OutcomeKind.REJECTED) {
                        plateField.setText("");
                    }
                } catch (Exception ex) {
                    feedbackLabel.setText("Error: " + ex.getMessage());
                    feedbackLabel.setForeground(UiFormats.OCCUPIED_SLOT);
                    statusSink.accept("Depart error: " + ex.getMessage());
                } finally {
                    refreshTrigger.run();
                }
            }
        }.execute();
    }
}
