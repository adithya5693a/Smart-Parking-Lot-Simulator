package parking.ui;

import javax.swing.SwingUtilities;

/**
 * Launches Member 1's MainFrame against in-memory fakes for visual inspection.
 */
public class UiSmokeLauncher {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame(new FakeParkingApi(), new FakeHistoryAccess());
            frame.setVisible(true);
        });
    }
}
