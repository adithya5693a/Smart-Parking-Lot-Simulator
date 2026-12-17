package parking.api;

import java.util.Objects;

// [U1 | Encapsulation and final fields]
public final class Outcome {
    private final OutcomeKind kind;
    private final String message;
    private final String slotId;
    private final long feePaise;

    public Outcome(OutcomeKind kind, String message, String slotId, long feePaise) {
        this.kind = Objects.requireNonNull(kind, "kind");
        this.message = Objects.requireNonNull(message, "message");
        this.slotId = Objects.requireNonNull(slotId, "slotId");
        this.feePaise = feePaise;
        if (kind != OutcomeKind.DEPARTED && feePaise != 0) {
            throw new IllegalArgumentException("Only a departure can carry a fee");
        }
    }

    public OutcomeKind kind() {
        return kind;
    }

    public String message() {
        return message;
    }

    public String slotId() {
        return slotId;
    }

    public long feePaise() {
        return feePaise;
    }
}
