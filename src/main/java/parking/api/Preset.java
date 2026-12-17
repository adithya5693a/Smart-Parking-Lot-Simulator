package parking.api;

import java.util.Objects;

// [U1 | Encapsulation and final fields]
public final class Preset {
    private final String id;
    private final String name;
    private final int bikes;
    private final int cars;
    private final int evs;

    public Preset(String id, String name, int bikes, int cars, int evs) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        this.bikes = bikes;
        this.cars = cars;
        this.evs = evs;
        if (name.isBlank() || name.length() > 40 || !name.equals(name.strip())
                || name.contains("\n") || name.contains("\r")) {
            throw new IllegalArgumentException("Use a trimmed single-line name of 1–40 characters");
        }
        if (bikes < 0 || bikes > 30 || cars < 0 || cars > 30 || evs < 0 || evs > 30
                || bikes + cars + evs < 1 || bikes + cars + evs > 60) {
            throw new IllegalArgumentException("Expected 0–30 per zone and 1–60 total");
        }
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public int bikes() {
        return bikes;
    }

    public int cars() {
        return cars;
    }

    public int evs() {
        return evs;
    }
}
