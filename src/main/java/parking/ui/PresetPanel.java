package parking.ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import parking.ui.ScreenData.Choice;
import static parking.ui.Style.*;

final class PresetPanel extends JPanel {
    final JTable table = table("Preset", "Bike", "Car", "EV", "Total");
    final JTextField name = field(""), bikes = field("3"), cars = field("6"), evs = field("2");
    final JButton create = button("Create new", TEAL), update = button("Update", BLUE),
            delete = button("Delete", RED), use = button("Use on dashboard", NAVY),
            reload = button("Reload", NAVY);
    private List<Choice> entries = List.of();

    PresetPanel() {
        super(new BorderLayout(14, 0));
        setOpaque(false);
        JPanel left = card(new BorderLayout(0, 14));
        JPanel heading = box(new BorderLayout());
        heading.add(label("Capacity presets", 21, INK));
        heading.add(reload, BorderLayout.EAST);
        left.add(heading, BorderLayout.NORTH);
        table.getColumnModel().getColumn(0).setPreferredWidth(240);
        left.add(scroll(table));
        left.add(label("Select a row to edit it or use it for the next session.", 13, MUTED), BorderLayout.SOUTH);
        add(left);
        JPanel editor = card(new BorderLayout());
        editor.setPreferredSize(new Dimension(360, 480));
        JPanel form = box(new GridLayout(0, 1, 0, 4));
        form.add(label("Preset details", 17, INK));
        addField(form, "Name", name);
        addField(form, "Bike spaces", bikes);
        addField(form, "Car spaces", cars);
        addField(form, "EV spaces", evs);
        form.add(label("0–30 per zone   ·   1–60 total", 13, MUTED));
        JPanel actions = box(new GridLayout(1, 3, 6, 0));
        actions.add(create);
        actions.add(update);
        actions.add(delete);
        form.add(actions);
        form.add(use);
        editor.add(form, BorderLayout.NORTH);
        add(editor, BorderLayout.EAST);
        table.getSelectionModel().addListSelectionListener(e -> {
            Choice c = selected();
            if (e.getValueIsAdjusting() || c == null) return;
            name.setText(c.title());
            bikes.setText(String.valueOf(c.bike()));
            cars.setText(String.valueOf(c.car()));
            evs.setText(String.valueOf(c.ev()));
        });
    }

    private void addField(JPanel form, String title, JTextField field) {
        JLabel l = label(title, 13, MUTED);
        l.setLabelFor(field);
        form.add(l);
        form.add(field);
    }

    Choice selected() {
        int row = table.getSelectedRow();
        return row < 0 || row >= entries.size() ? null : entries.get(row);
    }

    Choice draft(boolean editing) {
        return Choice.parse(editing ? selected().key() : "", name.getText(),
                bikes.getText(), cars.getText(), evs.getText());
    }

    void fill(List<Choice> choices, String preferred) {
        table.clearSelection();
        entries = choices;
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        model.setRowCount(0);
        int selected = 0;
        for (Choice c : choices) {
            if (c.key().equals(preferred)) selected = model.getRowCount();
            model.addRow(new Object[]{c.title(), c.bike(), c.car(), c.ev(), c.bike()+c.car()+c.ev()});
        }
        if (!choices.isEmpty()) table.setRowSelectionInterval(selected, selected);
        else name.setText("");
    }
}
