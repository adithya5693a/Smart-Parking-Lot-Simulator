package parking.ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import static parking.ui.Style.*;
import static parking.ui.ScreenData.*;

final class HistoryPanel extends JPanel {
    final JComboBox<SessionItem> sessions = combo();
    final JButton refresh = button("Refresh", NAVY), export = button("Export CSV", TEAL),
            preview = button("Preview file", BLUE);
    final JTable visits = table("Plate", "Type", "Space", "Entry (min)", "Exit (min)", "Duration", "Fee");
    final JLabel summary = label("Select a session", 15, MUTED);

    HistoryPanel() {
        super(new BorderLayout());
        setOpaque(false);
        JPanel body = card(new BorderLayout(12, 16));
        JPanel toolbar = box(new BorderLayout(10, 0));
        sessions.getAccessibleContext().setAccessibleName("Saved sessions");
        toolbar.add(sessions);
        toolbar.add(row(refresh, export, preview), BorderLayout.EAST);
        JPanel top = box(new BorderLayout(0, 14));
        top.add(label("Session history", 21, INK), BorderLayout.NORTH);
        top.add(toolbar);
        body.add(top, BorderLayout.NORTH);
        body.add(scroll(visits));
        body.add(summary, BorderLayout.SOUTH);
        add(body);
    }

    void showRows(Visits data) {
        DefaultTableModel model = (DefaultTableModel) visits.getModel();
        model.setRowCount(0);
        data.rows().forEach(model::addRow);
        summary.setText(data.rows().isEmpty() ? "No visits recorded" :
                data.rows().size() + " visits    ·    Completed revenue   " + data.total());
    }

    void clear(String message) {
        ((DefaultTableModel) visits.getModel()).setRowCount(0);
        summary.setText(message);
    }

    void showPreview(List<String> lines) {
        JTextArea text = output();
        text.setLineWrap(false);
        text.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        Style.lines(text, lines, "Empty file");
        JScrollPane pane = scroll(text);
        pane.setPreferredSize(new Dimension(790, 360));
        JOptionPane.showMessageDialog(this, pane, "CSV preview", JOptionPane.PLAIN_MESSAGE);
    }
}
