package parking.ui;

import javax.swing.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import static parking.ui.ScreenData.*;

/** Scripted examples for UI review. Does not implement allocation, billing, threads or file storage. */
public final class Preview {
    private Preview() {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Smart Parking   |   Member 1 preview");
            new SampleDesk().attach(frame);
            frame.setVisible(true);
        });
    }

    static class SampleDesk extends ParkingDesk {
        private final List<Choice> layouts = new ArrayList<>(List.of(
                new Choice("default", "Demo Lot", 3, 6, 2),
                new Choice("two", "Campus East", 20, 30, 10)));
        private boolean live = true, auto = true;
        private int nextId = 3;
        private Choice chosen = layouts.get(0);
        private String event = "C04  ·  KA03MR8421 arrived through Gate 2";

        SampleDesk() { super(List.of("BIKE", "CAR", "EV"), true); }

        @Override Board fetchBoard() {
            String[] examples = {"KA02LK2025", "", "KA05AM4221", "KA01AB1234", "",
                    "", "KA03MR8421", "KA53K3110", "", "KA04EV2731", "KA01EV9008"};
            List<Space> spaces = new ArrayList<>();
            int i = 0;
            for (String zone : List.of("BIKE", "CAR", "EV")) {
                int count = switch (zone) {
                    case "CAR" -> chosen.car();
                    case "BIKE" -> chosen.bike();
                    default -> chosen.ev();
                };
                for (int n = 1; n <= count; n++, i++) {
                    spaces.add(new Space(zone.charAt(0) + (n < 10 ? "0" : "") + n, zone,
                            i < examples.length ? examples[i] : ""));
                }
            }
            String thread = live ? "Alive" : "Stopped";
            return new Board(live ? "RUNNING" : "STOPPED", 18, auto, spaces,
                    live && chosen.key().equals("default") ? List.of("KA09EV1080  ·  EV", "KA50EV7511  ·  EV") : List.of(),
                    "₹64.00", List.of("Gate 1   ·   " + thread + "   ·   Priority 5",
                    "Gate 2   ·   " + thread + "   ·   Priority 5", "Clock   ·   " + thread + "   ·   Priority 6"),
                    List.of(event, "E02  ·  KA01EV9008 arrived through Gate 1", "C06  ·  KA19CX4108 departed   ·   ₹12.00"));
        }

        @Override void beginSession(Choice preset) { chosen = preset; live = true; auto = false; }
        @Override void finishSession() { live = false; auto = false; }
        @Override void changeAuto(boolean on) { auto = on; }

        @Override String submitGate(String plate, String zone, boolean arriving) {
            event = "Sample " + (arriving ? zone + " arrival" : "departure") + " request   ·   " + plate;
            return event + "   ·   The sample map stays fixed.";
        }

        @Override List<Choice> readChoices() { return List.copyOf(layouts); }

        @Override String saveChoice(Choice c) {
            if (c.key().isEmpty()) {
                c = new Choice("sample" + nextId++, c.title(), c.bike(), c.car(), c.ev());
            } else removeChoice(c.key());
            layouts.add(c);
            return c.key();
        }

        @Override void removeChoice(String key) { layouts.removeIf(c -> c.key().equals(key)); }

        @Override List<SessionItem> readSessions() {
            return List.of(new SessionItem("a", "Demo Lot   ·   Sample session 02   ·   OPEN"),
                    new SessionItem("b", "Campus East   ·   Sample session 01   ·   CLOSED"));
        }

        @Override Visits readRows(String key) {
            if (key.equals("b")) return new Visits(List.<String[]>of(
                    new String[]{"KA02BC2548", "Bike", "B02", "2", "10", "8 min", "₹8.00"}), "₹8.00");
            return new Visits(List.of(
                    new String[]{"KA05AM4221", "Bike", "B03", "0", "—", "Unfinished", "—"},
                    new String[]{"KA09EV5431", "EV", "E02", "0", "14", "14 min", "₹42.00"},
                    new String[]{"KA01AB1234", "Car", "C01", "1", "—", "Unfinished", "—"},
                    new String[]{"KA08GA1420", "Bike", "B01", "2", "12", "10 min", "₹10.00"},
                    new String[]{"KA19CX4108", "Car", "C06", "9", "15", "6 min", "₹12.00"}), "₹64.00");
        }

        @Override void writeCsv(String key, Path file) {
            throw new UnsupportedOperationException("CSV export requires Member 2's storage module.");
        }
        @Override List<String> readCsv(Path file) {
            throw new UnsupportedOperationException("File preview requires Member 2's storage module.");
        }

        @Override Comparison compare() {
            return new Comparison(2, 1, List.of("Sample log only. No threads were started.", "",
                    "Unsafe    /    Gate 1 and Gate 2 both read a free space.",
                    "Unsafe    /    Both gates report success.", "",
                    "Synchronized    /    Gate 1 claims the space inside the lock.",
                    "Synchronized    /    Gate 2 observes an occupied space."));
        }
    }
}
