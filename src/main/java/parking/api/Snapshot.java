package parking.api;

import java.util.List;
import java.util.Objects;

// [U1 | Encapsulation and final fields]
public final class Snapshot {
    private final String sessionId;
    private final SessionState state;
    private final long minute;
    private final boolean autoEnabled;
    private final List<SlotView> slots;
    private final List<String> waitingPlates;
    private final long revenuePaise;
    private final List<WorkerView> workers;
    private final List<String> events;

    public Snapshot(
            String sessionId,
            SessionState state,
            long minute,
            boolean autoEnabled,
            List<SlotView> slots,
            List<String> waitingPlates,
            long revenuePaise,
            List<WorkerView> workers,
            List<String> events) {
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId");
        this.state = Objects.requireNonNull(state, "state");
        this.minute = minute;
        this.autoEnabled = autoEnabled;
        this.slots = List.copyOf(slots);
        this.waitingPlates = List.copyOf(waitingPlates);
        this.revenuePaise = revenuePaise;
        this.workers = List.copyOf(workers);
        this.events = List.copyOf(events);
        if (events.size() > 100) {
            throw new IllegalArgumentException("At most 100 recent events");
        }
    }

    public String sessionId() {
        return sessionId;
    }

    public SessionState state() {
        return state;
    }

    public long minute() {
        return minute;
    }

    public boolean autoEnabled() {
        return autoEnabled;
    }

    public List<SlotView> slots() {
        return slots;
    }

    public List<String> waitingPlates() {
        return waitingPlates;
    }

    public long revenuePaise() {
        return revenuePaise;
    }

    public List<WorkerView> workers() {
        return workers;
    }

    public List<String> events() {
        return events;
    }
}
