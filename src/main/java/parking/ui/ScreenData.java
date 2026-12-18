package parking.ui;

import java.util.List;

// Display values only. No session, visit or pricing state is maintained by the UI.
final class ScreenData {
    private ScreenData() {}

    record Space(String number, String zone, String plate) {
        boolean occupied() { return !plate.isEmpty(); }
    }

    record Board(String state, long minute, boolean automatic, List<Space> spaces,
                 List<String> queue, String revenue, List<String> threads, List<String> events) {
        int used() { return (int) spaces.stream().filter(Space::occupied).count(); }
        boolean running() { return state.equals("RUNNING"); }
        boolean canStart() { return state.equals("IDLE") || state.equals("STOPPED"); }
    }

    record Choice(String key, String title, int bike, int car, int ev) {
        @Override public String toString() {
            return title + "   ·   " + bike + " bike / " + car + " car / " + ev + " EV";
        }
        Board preview() {
            var spaces = new java.util.ArrayList<Space>();
            addSpaces(spaces, "BIKE", bike);
            addSpaces(spaces, "CAR", car);
            addSpaces(spaces, "EV", ev);
            return new Board("IDLE", 0, false, List.copyOf(spaces), List.of(),
                    UiFormats.money(0), List.of(), List.of());
        }

        private static void addSpaces(List<Space> spaces, String zone, int capacity) {
            for (int n = 1; n <= capacity; n++) {
                String id = zone.substring(0, 1) + (n < 10 ? "0" : "") + n;
                spaces.add(new Space(id, zone, ""));
            }
        }

        static Choice parse(String key, String name, String bikes, String cars, String evs) {
            String title = name.strip();
            if (title.isEmpty() || title.length() > 40 || name.contains("\n") || name.contains("\r"))
                throw new IllegalArgumentException("Use a single-line name of 1 to 40 characters.");
            int b = UiFormats.capacity(bikes), c = UiFormats.capacity(cars), e = UiFormats.capacity(evs);
            if (b + c + e < 1 || b + c + e > 60)
                throw new IllegalArgumentException("The lot must have 1 to 60 spaces in total.");
            return new Choice(key, title, b, c, e);
        }
    }

    record SessionItem(String key, String caption) {
        @Override public String toString() { return caption; }
    }

    record Visits(List<String[]> rows, String total) {}
    record Comparison(int unsafe, int safe, List<String> lines) {}
}
