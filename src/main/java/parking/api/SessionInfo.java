package parking.api;

import java.util.Objects;

// [U1 | Encapsulation and final fields]
public final class SessionInfo {
    private final String id;
    private final String presetName;
    private final String startedAt;
    private final String endedAt;
    private final String status;

    public SessionInfo(String id, String presetName, String startedAt, String endedAt, String status) {
        this.id = Objects.requireNonNull(id, "id");
        this.presetName = Objects.requireNonNull(presetName, "presetName");
        this.startedAt = Objects.requireNonNull(startedAt, "startedAt");
        this.endedAt = Objects.requireNonNull(endedAt, "endedAt");
        this.status = Objects.requireNonNull(status, "status");
        if (!"OPEN".equals(status) && !"CLOSED".equals(status)) {
            throw new IllegalArgumentException("Expected OPEN or CLOSED");
        }
    }

    public String id() {
        return id;
    }

    public String presetName() {
        return presetName;
    }

    public String startedAt() {
        return startedAt;
    }

    public String endedAt() {
        return endedAt;
    }

    public String status() {
        return status;
    }
}
