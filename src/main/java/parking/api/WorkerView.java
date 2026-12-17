package parking.api;

import java.util.Objects;

// [U1 | Encapsulation and final fields]
public final class WorkerView {
    private final String name;
    private final boolean alive;
    private final int priority;

    public WorkerView(String name, boolean alive, int priority) {
        this.name = Objects.requireNonNull(name, "name");
        this.alive = alive;
        this.priority = priority;
    }

    public String name() {
        return name;
    }

    public boolean alive() {
        return alive;
    }

    public int priority() {
        return priority;
    }
}
