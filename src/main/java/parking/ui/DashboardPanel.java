package parking.ui;

import javax.swing.*;
import java.awt.*;
import parking.ui.ScreenData.Choice;
import java.util.List;
import static parking.ui.Style.*;
import static parking.ui.ScreenData.*;

final class DashboardPanel extends JPanel {
    final JComboBox<Choice> layouts = combo();
    private Board lastSnapshot;
    private Choice sessionLayout;
    private final JLabel mapTitle = label("Floor map", 17, INK);
    private final JLabel current = label("Active session", 13, INK);
    private final JPanel switcher = box(new CardLayout());
    final JButton start = button("Start session", TEAL), stop = button("Stop session", RED),
            automatic = button("Resume auto", BLUE);
    final JLabel state = label("Loading…", 15, TEAL);
    final JLabel[] metrics = new JLabel[5];
    final GatePanel gate;
    final LotMapPanel lot;
    final JTextArea events = output(), workers = output();

    DashboardPanel(List<String> zones) {
        super(new BorderLayout(0, 12));
        setOpaque(false);
        lot = new LotMapPanel(zones);
        gate = new GatePanel(zones);
        JPanel north = box(new BorderLayout(0, 12));
        JPanel controls = box(new BorderLayout(12, 0));
        layouts.setPreferredSize(new Dimension(320, 36));
        layouts.getAccessibleContext().setAccessibleName("Session preset");
        switcher.add(layouts, "choose");
        switcher.add(current, "active");
        switcher.setPreferredSize(new Dimension(320, 36));
        controls.add(row(switcher, start, stop), BorderLayout.WEST);
        controls.add(row(state, automatic), BorderLayout.EAST);
        north.add(controls, BorderLayout.NORTH);
        JPanel counts = box(new GridLayout(1, 5, 12, 0));
        int i = 0;
        for (String title : List.of("SIMULATED TIME", "OCCUPIED", "UTILIZATION", "WAITING", "REVENUE")) {
            JPanel tile = card(new BorderLayout(0, 4));
            tile.add(label(title, 11, MUTED), BorderLayout.NORTH);
            metrics[i] = label("—", 23, i == 4 ? TEAL : INK);
            tile.add(metrics[i++]);
            counts.add(tile);
        }
        north.add(counts);
        add(north, BorderLayout.NORTH);

        JPanel floor = card(new BorderLayout(0, 10));
        JPanel heading = box(new BorderLayout());
        heading.add(mapTitle, BorderLayout.WEST);
        heading.add(row(label("○  Free   ", 13, TEAL), label("●  Occupied", 13, BLUE)), BorderLayout.EAST);
        floor.add(heading, BorderLayout.NORTH);
        floor.add(scroll(lot));
        JPanel middle = box(new BorderLayout(12, 0));
        middle.add(floor);
        gate.setPreferredSize(new Dimension(330, 300));
        middle.add(gate, BorderLayout.EAST);
        add(middle);
        JPanel bottom = box(new BorderLayout(12, 0));
        bottom.add(log("Recent events", events));
        JPanel threadPanel = log("Workers", workers);
        threadPanel.setPreferredSize(new Dimension(330, 144));
        bottom.add(threadPanel, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
        layouts.addActionListener(e -> {
            if (lastSnapshot != null && lastSnapshot.canStart()) render(lastSnapshot);
        });
    }

    private JPanel log(String title, JTextArea area) {
        JPanel p = card(new BorderLayout(0, 6));
        p.add(label(title, 15, INK), BorderLayout.NORTH);
        p.add(scroll(area));
        p.setPreferredSize(new Dimension(330, 144));
        return p;
    }

    void rememberLayout() {
        sessionLayout = (Choice) layouts.getSelectedItem();
        if (sessionLayout != null) current.setText(sessionLayout.toString());
    }

    void render(Board b) {
        lastSnapshot = b;
        if (!b.canStart() && layouts.isVisible()) rememberLayout();
        // Polls keep returning the stopped session until start. Preview only in the UI.
        Choice selected = (Choice) layouts.getSelectedItem();
        boolean preview = b.canStart() && selected != null
                && (!b.state().equals("STOPPED") || !selected.equals(sessionLayout));
        mapTitle.setText(preview ? "Floor map · Preview" :
                b.state().equals("STOPPED") ? "Floor map · Last session" : "Floor map");
        if (preview) b = selected.preview();
        ((CardLayout) switcher.getLayout()).show(switcher, b.canStart() ? "choose" : "active");
        state.setText(preview ? "Ready to start" : UiFormats.label(b.state()) + "   ·   Auto " + (b.automatic() ? "on" : "off") + "  ");
        state.setForeground(b.state().equals("FAILED") ? RED : TEAL);
        automatic.setText(b.automatic() ? "Pause auto" : "Resume auto");
        stop.setText(b.state().equals("FAILED") ? "Retry stop" : "Stop session");
        int total = b.spaces().size();
        metrics[0].setText(b.minute() + " min");
        metrics[1].setText(b.used() + " / " + total);
        metrics[2].setText(UiFormats.percent(b.used(), total));
        metrics[3].setText(String.valueOf(b.queue().size()));
        metrics[4].setText(b.revenue());
        lot.showBoard(b);
        lines(gate.queue, b.queue(), "No vehicles waiting");
        lines(events, b.events(), "No events yet");
        lines(workers, b.threads(), "No workers active");
    }
}
