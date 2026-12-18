package parking.api;

import java.util.List;
import java.util.Objects;

// [U1 | Encapsulation and final fields]
public final class RaceResult {
    private final int unsafeSuccesses;
    private final int safeSuccesses;
    private final List<String> log;

    public RaceResult(int unsafeSuccesses, int safeSuccesses, List<String> log) {
        this.unsafeSuccesses = unsafeSuccesses;
        this.safeSuccesses = safeSuccesses;
        this.log = List.copyOf(log);
    }

    public int unsafeSuccesses() {
        return unsafeSuccesses;
    }

    public int safeSuccesses() {
        return safeSuccesses;
    }

    public List<String> log() {
        return log;
    }
}
