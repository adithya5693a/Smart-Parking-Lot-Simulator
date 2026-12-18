package parking.ui;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.swing.JFrame;
import parking.api.*;
import static parking.ui.ScreenData.*;

/** Created on the Swing event dispatch thread by parking.app.Main. */
public final class MainFrame extends JFrame {
    public MainFrame(ParkingApi api, HistoryAccess history) {
        super("Smart Parking Lot Simulator");
        new LiveDesk(api, history).attach(this);
    }

    // [U2 | Abstraction] This is the only production file that depends on parking.api.
    static final class LiveDesk extends ParkingDesk {
        private final ParkingApi api;
        private final HistoryAccess history;

        LiveDesk(ParkingApi api, HistoryAccess history) {
            // [U5 | Enum values and ordinal] Display order only, never stored.
            super(Arrays.stream(VehicleType.values()).sorted(Comparator.comparingInt(VehicleType::ordinal))
                    .map(VehicleType::name).toList(), false);
            this.api = api;
            this.history = history;
        }

        @Override Board fetchBoard() {
            Snapshot s = api.snapshot();
            List<Space> spaces = s.slots().stream()
                    .map(slot -> new Space(slot.id(), slot.type().name(), slot.plate())).toList();
            List<String> workers = s.workers().stream().map(w -> w.name() + "   ·   "
                    + (w.alive() ? "Alive" : "Stopped") + "   ·   Priority " + w.priority()).toList();
            List<String> waiting = s.waitingPlates().stream().map(plate -> {
                VehicleType type = s.waitingTypes().get(plate);
                return type == null ? plate : plate + "  ·  " + UiFormats.label(type.name());
            }).toList();
            return new Board(s.state().name(), s.minute(), s.autoEnabled(), spaces,
                    waiting, UiFormats.money(s.revenuePaise()), workers,
                    s.events().stream().map(UiFormats::event).toList());
        }

        private Preset toPreset(Choice c) {
            return new Preset(c.key(), c.title(), c.bike(), c.car(), c.ev());
        }

        @Override void beginSession(Choice preset) throws ParkingException { api.start(toPreset(preset)); }
        @Override void finishSession() throws ParkingException { api.stop(); }
        @Override void changeAuto(boolean on) throws ParkingException { api.setAuto(on); }

        @Override String submitGate(String plate, String zone, boolean arriving) throws ParkingException {
            Outcome o = arriving ? api.arrive(plate, VehicleType.valueOf(zone)) : api.depart(plate);
            if (o.kind() == OutcomeKind.REJECTED) throw new IllegalArgumentException(o.message());
            String text = UiFormats.label(o.kind().name()) + "   ·   " + plate
                    + (o.slotId().isEmpty() ? "" : "   ·   " + o.slotId());
            if (o.kind() != OutcomeKind.DEPARTED) return text + "   ·   " + o.message();
            // Outcome carries the charged amount but no elapsed time. A history
            // read failure must never make a successful departure look unpaid.
            String duration = "Duration unavailable";
            try {
                duration = history.listVisits(api.snapshot().sessionId()).stream()
                        .filter(v -> v.plate().equals(plate) && v.exitMinute() != null)
                        .max(Comparator.comparingLong((Visit v) -> v.exitMinute())
                                .thenComparingLong(Visit::entryMinute))
                        .map(v -> UiFormats.duration(v.entryMinute(), v.exitMinute()))
                        .orElse(duration);
            } catch (StoreException ex) {
                duration += " (" + ex.getMessage() + ")";
            }
            return text + "   ·   " + UiFormats.money(o.feePaise()) + "   ·   " + duration;
        }

        @Override List<Choice> readChoices() throws StoreException {
            return history.listPresets().stream()
                    .map(p -> new Choice(p.id(), p.name(), p.bikes(), p.cars(), p.evs())).toList();
        }

        @Override String saveChoice(Choice c) throws StoreException {
            if (c.key().isEmpty()) return history.createPreset(toPreset(c)).id();
            history.updatePreset(toPreset(c));
            return c.key();
        }

        @Override void removeChoice(String key) throws StoreException { history.deletePreset(key); }

        @Override List<SessionItem> readSessions() throws StoreException {
            return history.listSessions().stream().map(s -> new SessionItem(s.id(),
                    s.presetName() + "   ·   " + s.startedAt() + "   ·   " + s.status() + "   ·   " + s.id())).toList();
        }

        @Override Visits readRows(String key) throws StoreException {
            List<Visit> visits = history.listVisits(key);
            long paid = visits.stream().filter(v -> v.feePaise() != null).mapToLong(Visit::feePaise).sum();
            List<String[]> rows = visits.stream().map(v -> new String[]{
                    v.plate(), UiFormats.label(v.type().name()), v.slotId(), String.valueOf(v.entryMinute()),
                    v.exitMinute() == null ? "—" : v.exitMinute().toString(),
                    UiFormats.duration(v.entryMinute(), v.exitMinute()),
                    v.feePaise() == null ? "—" : UiFormats.money(v.feePaise())}).toList();
            return new Visits(rows, UiFormats.money(paid));
        }

        @Override void writeCsv(String key, Path file) throws StoreException { history.exportVisits(key, file); }
        @Override List<String> readCsv(Path file) throws StoreException { return history.previewExport(file); }

        @Override Comparison compare() throws ParkingException {
            RaceResult result = api.runRaceDemo();
            return new Comparison(result.unsafeSuccesses(), result.safeSuccesses(), result.log());
        }
    }
}
