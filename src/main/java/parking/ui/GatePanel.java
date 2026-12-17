package parking.ui;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import static parking.ui.Style.*;

final class GatePanel extends JPanel {
    final JTextField plate = field("");
    final JComboBox<String> type = combo();
    final JButton arrive = button("Arrive", TEAL), depart = button("Depart", NAVY);
    final JTextArea queue = output();

    GatePanel(List<String> zones) {
        super(new BorderLayout());
        setOpaque(false);
        zones.forEach(type::addItem);
        type.setSelectedItem("CAR");
        JPanel body = card(new BorderLayout(0, 9));
        JPanel form = box(new GridLayout(5, 1, 0, 5));
        form.add(label("Manual gate", 17, INK));
        form.setPreferredSize(new Dimension(290, 195));
        JPanel labels = box(new GridLayout(1, 2, 6, 0));
        labels.add(label("PLATE NUMBER", 11, MUTED));
        labels.add(label("VEHICLE TYPE", 11, MUTED));
        form.add(labels);
        JPanel input = box(new GridLayout(1, 2, 6, 0));
        input.add(plate);
        input.add(type);
        plate.setToolTipText("4–12 letters and digits, e.g. KA01AB1234");
        plate.getAccessibleContext().setAccessibleName("Plate number");
        type.getAccessibleContext().setAccessibleName("Vehicle type");
        form.add(input);
        JPanel actions = box(new GridLayout(1, 2, 6, 0));
        actions.add(arrive);
        actions.add(depart);
        form.add(actions);
        form.add(label("Waiting list", 15, INK));
        body.add(form, BorderLayout.NORTH);
        body.add(scroll(queue), BorderLayout.CENTER);
        add(body);
        plate.addActionListener(e -> arrive.doClick());
    }

    void enableGate(boolean enabled) {
        for (JComponent field : List.of(plate, type, arrive, depart)) field.setEnabled(enabled);
    }

    String inputPlate() {
        String raw = plate.getText().strip();
        if (!raw.matches("[A-Za-z0-9]{4,12}"))
            throw new IllegalArgumentException("Plate must contain 4–12 letters (A–Z) or digits.");
        return UiFormats.plate(raw);
    }
}
