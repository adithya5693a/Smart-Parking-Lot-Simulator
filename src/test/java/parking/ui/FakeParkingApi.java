package parking.ui;

import parking.api.Outcome;
import parking.api.OutcomeKind;
import parking.api.ParkingApi;
import parking.api.ParkingException;
import parking.api.Preset;
import parking.api.RaceResult;
import parking.api.SessionState;
import parking.api.SlotView;
import parking.api.Snapshot;
import parking.api.VehicleType;
import parking.api.WorkerView;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Queue;
import java.util.UUID;

/**
 * In-memory fake ParkingApi for Member 1 UI smoke testing.
 */
public class FakeParkingApi implements ParkingApi {

    private String sessionId = "";
    private SessionState state = SessionState.IDLE;
    private long minute = 0;
    private boolean autoEnabled = false;
    private long revenuePaise = 0;
    private final List<SlotView> slots = new ArrayList<>();
    private final Queue<String> waiting = new LinkedList<>();
    private final List<String> events = new ArrayList<>();

    @Override
    public synchronized void start(Preset preset) throws ParkingException {
        if (state != SessionState.IDLE && state != SessionState.STOPPED) {
            throw new ParkingException("Cannot start from state " + state);
        }
        sessionId = UUID.randomUUID().toString();
        state = SessionState.RUNNING;
        minute = 0;
        autoEnabled = false;
        revenuePaise = 0;
        slots.clear();
        waiting.clear();
        for (int i = 1; i <= preset.bikes(); i++) {
            slots.add(new SlotView(String.format("B%02d", i), VehicleType.BIKE, ""));
        }
        for (int i = 1; i <= preset.cars(); i++) {
            slots.add(new SlotView(String.format("C%02d", i), VehicleType.CAR, ""));
        }
        for (int i = 1; i <= preset.evs(); i++) {
            slots.add(new SlotView(String.format("E%02d", i), VehicleType.EV, ""));
        }
        addEvent("Session started with preset: " + preset.name());
    }

    @Override
    public synchronized void stop() {
        if (state == SessionState.IDLE || state == SessionState.STOPPED) {
            return;
        }
        autoEnabled = false;
        waiting.clear();
        state = SessionState.STOPPED;
        addEvent("Session stopped.");
    }

    @Override
    public synchronized void setAuto(boolean enabled) throws ParkingException {
        if (state != SessionState.RUNNING) {
            throw new ParkingException("Session is not running.");
        }
        this.autoEnabled = enabled;
        addEvent("Auto traffic " + (enabled ? "enabled" : "paused"));
    }

    @Override
    public synchronized Outcome arrive(String plate, VehicleType type) throws ParkingException {
        if (state != SessionState.RUNNING) {
            throw new ParkingException("Session is not running.");
        }
        String norm = plate == null ? "" : plate.trim().toUpperCase(Locale.ROOT);
        if (norm.length() < 4 || norm.length() > 12 || !norm.matches("[A-Z0-9]+")) {
            return new Outcome(OutcomeKind.REJECTED, "Invalid plate format", "", 0);
        }
        for (SlotView s : slots) {
            if (norm.equals(s.plate())) {
                return new Outcome(OutcomeKind.REJECTED, "Plate already parked", "", 0);
            }
        }
        if (waiting.contains(norm)) {
            return new Outcome(OutcomeKind.REJECTED, "Plate already waiting", "", 0);
        }
        for (int i = 0; i < slots.size(); i++) {
            SlotView s = slots.get(i);
            if (s.type() == type && s.plate().isEmpty()) {
                slots.set(i, new SlotView(s.id(), s.type(), norm));
                addEvent("PARKED " + norm + " -> " + s.id());
                return new Outcome(OutcomeKind.PARKED, "Parked " + norm, s.id(), 0);
            }
        }
        waiting.add(norm);
        addEvent("WAITLISTED " + norm + " (" + type + ")");
        return new Outcome(OutcomeKind.WAITLISTED, "Zone full; queued " + norm, "", 0);
    }

    @Override
    public synchronized Outcome depart(String plate) throws ParkingException {
        if (state != SessionState.RUNNING) {
            throw new ParkingException("Session is not running.");
        }
        String norm = plate == null ? "" : plate.trim().toUpperCase(Locale.ROOT);
        for (int i = 0; i < slots.size(); i++) {
            SlotView s = slots.get(i);
            if (norm.equals(s.plate())) {
                long rate = switch (s.type()) {
                    case BIKE -> 100;
                    case CAR -> 200;
                    case EV -> 300;
                };
                slots.set(i, new SlotView(s.id(), s.type(), ""));
                revenuePaise += rate;
                addEvent("DEPARTED " + norm + " from " + s.id() + " (fee " + rate + " paise)");
                return new Outcome(OutcomeKind.DEPARTED, "Departed " + norm, s.id(), rate);
            }
        }
        return new Outcome(OutcomeKind.REJECTED, "Plate not found in lot", "", 0);
    }

    @Override
    public synchronized Snapshot snapshot() {
        if (state == SessionState.RUNNING) {
            minute++;
        }
        List<WorkerView> workers = state == SessionState.RUNNING
                ? List.of(
                        new WorkerView("Gate-1", true, Thread.NORM_PRIORITY),
                        new WorkerView("Gate-2", true, Thread.NORM_PRIORITY),
                        new WorkerView("Clock", true, Thread.NORM_PRIORITY)
                  )
                : List.of();
        return new Snapshot(
                sessionId,
                state,
                minute,
                autoEnabled,
                slots,
                new ArrayList<>(waiting),
                revenuePaise,
                workers,
                events
        );
    }

    @Override
    public RaceResult runRaceDemo() {
        return new RaceResult(
                2,
                1,
                List.of(
                        "[UNSAFE] Thread-A read slot=FREE",
                        "[UNSAFE] Thread-B read slot=FREE",
                        "[UNSAFE] Both threads claimed the same slot! (unsafeSuccesses=2)",
                        "[SAFE] Thread-A entered synchronized block and claimed slot.",
                        "[SAFE] Thread-B entered synchronized block, saw OCCUPIED, backed off. (safeSuccesses=1)"
                )
        );
    }

    private void addEvent(String msg) {
        events.add(0, "[min " + minute + "] " + msg);
        if (events.size() > 100) {
            events.remove(events.size() - 1);
        }
    }
}
