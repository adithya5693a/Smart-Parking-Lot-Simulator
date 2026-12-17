package parking.api;

import java.util.Objects;

// [U1 | Encapsulation and final fields]
public final class Visit {
    private final String id;
    private final String sessionId;
    private final String plate;
    private final VehicleType type;
    private final String slotId;
    private final long entryMinute;
    private final Long exitMinute;
    private final Long feePaise;

    public Visit(
            String id,
            String sessionId,
            String plate,
            VehicleType type,
            String slotId,
            long entryMinute,
            Long exitMinute,
            Long feePaise) {
        this.id = Objects.requireNonNull(id, "id");
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId");
        this.plate = Objects.requireNonNull(plate, "plate");
        this.type = Objects.requireNonNull(type, "type");
        this.slotId = Objects.requireNonNull(slotId, "slotId");
        this.entryMinute = entryMinute;
        this.exitMinute = exitMinute;
        this.feePaise = feePaise;
        if ((exitMinute == null) != (feePaise == null)) {
            throw new IllegalArgumentException("Exit minute and fee must be supplied together");
        }
    }

    public String id() {
        return id;
    }

    public String sessionId() {
        return sessionId;
    }

    public String plate() {
        return plate;
    }

    public VehicleType type() {
        return type;
    }

    public String slotId() {
        return slotId;
    }

    public long entryMinute() {
        return entryMinute;
    }

    public Long exitMinute() {
        return exitMinute;
    }

    public Long feePaise() {
        return feePaise;
    }
}
