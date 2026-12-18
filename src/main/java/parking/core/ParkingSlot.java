package parking.core;

import parking.api.SlotView;
import parking.api.VehicleType;

import java.util.Objects;

// [U5 | Stable ordering in a TreeSet]
final class ParkingSlot implements Comparable<ParkingSlot> {
    private final String id;
    private final VehicleType type;
    private Vehicle occupant;

    ParkingSlot(String id, VehicleType type) {
        this.id = Objects.requireNonNull(id);
        this.type = Objects.requireNonNull(type);
    }

    String id() { return id; }
    VehicleType type() { return type; }
    Vehicle occupant() { return occupant; }

    void assign(Vehicle vehicle) {
        if (occupant != null || vehicle.type() != type) {
            throw new IllegalStateException("Cannot assign " + id);
        }
        occupant = vehicle;
    }

    void release() {
        if (occupant == null) throw new IllegalStateException("Empty slot " + id);
        occupant = null;
    }

    SlotView view() {
        return new SlotView(id, type, occupant == null ? "" : occupant.getPlate());
    }

    @Override public int compareTo(ParkingSlot other) { return id.compareTo(other.id); }
    @Override public int hashCode() { return id.hashCode(); }
    @Override public boolean equals(Object other) {
        return other instanceof ParkingSlot slot && id.equals(slot.id);
    }
}
