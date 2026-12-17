package parking.ui;

import javax.swing.*;
import java.awt.*;
import static parking.ui.Style.*;

final class RaceLabPanel extends JPanel {
    final JButton run = button("Run trial", TEAL);
    final JLabel unsafe = label("—", 32, RED), safe = label("—", 32, TEAL);
    final JTextArea log = output();

    RaceLabPanel() {
        super(new BorderLayout(0, 14));
        setOpaque(false);
        JPanel top = box(new BorderLayout(0, 16));
        JPanel header = box(new BorderLayout());
        header.add(label("Two gates, one space", 22, INK));
        header.add(run, BorderLayout.EAST);
        top.add(header, BorderLayout.NORTH);
        JPanel results = box(new GridLayout(1, 2, 14, 0));
        results.add(result("Unsafe", unsafe, "Both threads can read “free” before either claims the space."));
        results.add(result("Synchronized", safe, "One thread checks and claims the space at a time."));
        top.add(results);
        add(top, BorderLayout.NORTH);
        JPanel notes = card(new BorderLayout(0, 12));
        notes.add(label("Trial log", 17, INK), BorderLayout.NORTH);
        log.setText("Run a trial to see the sequence of events.");
        notes.add(scroll(log));
        notes.add(label("This experiment is isolated from the parking session.", 13, MUTED), BorderLayout.SOUTH);
        add(notes);
    }

    private JPanel result(String title, JLabel value, String help) {
        JPanel p = card(new BorderLayout(0, 12));
        p.add(label(title, 16, INK), BorderLayout.NORTH);
        p.add(value);
        p.add(label(help, 13, MUTED), BorderLayout.SOUTH);
        return p;
    }

    void render(ScreenData.Comparison result) {
        unsafe.setText(result.unsafe() + " / 2 claims");
        safe.setText(result.safe() + " / 2 claims");
        lines(log, result.lines(), "No trial events");
    }
}
