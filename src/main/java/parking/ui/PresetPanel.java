package parking.ui;

import parking.api.HistoryAccess;
import parking.api.Preset;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.function.Consumer;

/**
 * Capacity preset CRUD screen and active preset selector.
 */
public class PresetPanel extends JPanel {

    private final HistoryAccess history;
    private final Consumer<Preset> onSelectPreset;
    private final Consumer<String> statusSink;

    private final DefaultListModel<PresetItem> listModel = new DefaultListModel<>();
    private final JList<PresetItem> presetList = new JList<>(listModel);
    private final JTextField nameField = new JTextField(20);
    private final JSpinner bikesSpinner = new JSpinner(new SpinnerNumberModel(3, 0, 30, 1));
    private final JSpinner carsSpinner = new JSpinner(new SpinnerNumberModel(6, 0, 30, 1));
    private final JSpinner evsSpinner = new JSpinner(new SpinnerNumberModel(2, 0, 30, 1));

    public PresetPanel(HistoryAccess history,
                       Consumer<Preset> onSelectPreset,
                       Consumer<String> statusSink) {
        this.history = history;
        this.onSelectPreset = onSelectPreset;
        this.statusSink = statusSink;

        setBackground(UiFormats.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        setLayout(new BorderLayout(12, 0));

        // Left: Presets list card
        UiFormats.RoundedPanel listCard = new UiFormats.RoundedPanel(
                new BorderLayout(0, 8), 12, UiFormats.BG_PANEL, UiFormats.BORDER);
        listCard.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        listCard.add(UiFormats.sectionTitle("Saved Presets"), BorderLayout.NORTH);

        presetList.setBackground(UiFormats.BG_INPUT);
        presetList.setForeground(UiFormats.TEXT_PRIMARY);
        presetList.setSelectionBackground(UiFormats.PRIMARY);
        presetList.setSelectionForeground(Color.WHITE);
        presetList.setFont(UiFormats.FONT_BODY);
        presetList.setFixedCellHeight(34);
        JScrollPane listScroll = new JScrollPane(presetList);
        UiFormats.styleScrollPane(listScroll);
        listCard.add(listScroll, BorderLayout.CENTER);
        add(listCard, BorderLayout.CENTER);

        // Right: Form card
        UiFormats.RoundedPanel formCard = new UiFormats.RoundedPanel(
                new BorderLayout(0, 12), 12, UiFormats.BG_PANEL, UiFormats.BORDER);
        formCard.setPreferredSize(new Dimension(380, 0));
        formCard.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        formCard.add(UiFormats.sectionTitle("Preset Configuration"), BorderLayout.NORTH);

        UiFormats.styleInput(nameField);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        gbc.gridx = 0; gbc.gridy = 0;
        form.add(label("Name (1–40 chars)"), gbc);
        gbc.gridx = 1;
        form.add(nameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        form.add(label("Bikes (0–30)"), gbc);
        gbc.gridx = 1;
        form.add(bikesSpinner, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        form.add(label("Cars (0–30)"), gbc);
        gbc.gridx = 1;
        form.add(carsSpinner, gbc);

        gbc.gridx = 0; gbc.gridy = 3;
        form.add(label("EVs (0–30)"), gbc);
        gbc.gridx = 1;
        form.add(evsSpinner, gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        buttons.setOpaque(false);
        UiFormats.ModernButton useBtn = new UiFormats.ModernButton("Use for Start", UiFormats.FREE_SLOT, Color.WHITE);
        UiFormats.ModernButton createBtn = new UiFormats.ModernButton("Create", UiFormats.PRIMARY, Color.WHITE);
        UiFormats.ModernButton updateBtn = new UiFormats.ModernButton("Update", UiFormats.BG_CARD, UiFormats.TEXT_PRIMARY);
        UiFormats.ModernButton deleteBtn = new UiFormats.ModernButton("Delete", UiFormats.OCCUPIED_SLOT, Color.WHITE);
        buttons.add(useBtn);
        buttons.add(createBtn);
        buttons.add(updateBtn);
        buttons.add(deleteBtn);

        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2;
        form.add(buttons, gbc);

        formCard.add(form, BorderLayout.CENTER);
        add(formCard, BorderLayout.EAST);

        presetList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                PresetItem item = presetList.getSelectedValue();
                if (item != null) {
                    nameField.setText(item.preset.name());
                    bikesSpinner.setValue(item.preset.bikes());
                    carsSpinner.setValue(item.preset.cars());
                    evsSpinner.setValue(item.preset.evs());
                }
            }
        });

        useBtn.addActionListener(e -> {
            PresetItem item = presetList.getSelectedValue();
            if (item != null) {
                onSelectPreset.accept(item.preset);
            }
        });
        createBtn.addActionListener(e -> createPreset());
        updateBtn.addActionListener(e -> updatePreset());
        deleteBtn.addActionListener(e -> deletePreset());
    }

    public void reloadPresetsAsync() {
        new SwingWorker<List<Preset>, Void>() {
            @Override
            protected List<Preset> doInBackground() throws Exception {
                return history.listPresets();
            }

            @Override
            protected void done() {
                try {
                    List<Preset> presets = get();
                    listModel.clear();
                    for (Preset p : presets) {
                        listModel.addElement(new PresetItem(p));
                    }
                    if (!presets.isEmpty() && presetList.getSelectedIndex() < 0) {
                        presetList.setSelectedIndex(0);
                    }
                } catch (Exception ex) {
                    statusSink.accept("Failed to load presets: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void createPreset() {
        Preset draft = new Preset(
                "",
                nameField.getText().trim(),
                (Integer) bikesSpinner.getValue(),
                (Integer) carsSpinner.getValue(),
                (Integer) evsSpinner.getValue()
        );
        new SwingWorker<Preset, Void>() {
            @Override
            protected Preset doInBackground() throws Exception {
                return history.createPreset(draft);
            }

            @Override
            protected void done() {
                try {
                    Preset created = get();
                    statusSink.accept("Created preset: " + created.name());
                    reloadPresetsAsync();
                } catch (Exception ex) {
                    statusSink.accept("Create preset failed: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void updatePreset() {
        PresetItem item = presetList.getSelectedValue();
        if (item == null) {
            statusSink.accept("Select a preset to update.");
            return;
        }
        Preset updated = new Preset(
                item.preset.id(),
                nameField.getText().trim(),
                (Integer) bikesSpinner.getValue(),
                (Integer) carsSpinner.getValue(),
                (Integer) evsSpinner.getValue()
        );
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                history.updatePreset(updated);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    statusSink.accept("Updated preset: " + updated.name());
                    reloadPresetsAsync();
                } catch (Exception ex) {
                    statusSink.accept("Update preset failed: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void deletePreset() {
        PresetItem item = presetList.getSelectedValue();
        if (item == null) {
            statusSink.accept("Select a preset to delete.");
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                history.deletePreset(item.preset.id());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    statusSink.accept("Deleted preset: " + item.preset.name());
                    reloadPresetsAsync();
                } catch (Exception ex) {
                    statusSink.accept("Delete preset failed: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private static JLabel label(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(UiFormats.TEXT_MUTED);
        lbl.setFont(UiFormats.FONT_SMALL);
        return lbl;
    }

    private static final class PresetItem {
        final Preset preset;

        PresetItem(Preset preset) {
            this.preset = preset;
        }

        @Override
        public String toString() {
            return "  " + preset.name() + "   (Bikes: " + preset.bikes() + " · Cars: " + preset.cars() + " · EVs: " + preset.evs() + ")";
        }
    }
}
