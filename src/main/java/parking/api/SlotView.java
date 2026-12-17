package parking.api;

import java.util.Objects;

// [U1 | Encapsulation and final fields]
public final class SlotView {
    private final String id;
    private final VehicleType type;
    private final String plate;

    public SlotView(String id, VehicleType type, String plate) {
        this.id = Objects.requireNonNull(id, "id");
        this.type = Objects.requireNonNull(type, "type");
        this.plate = Objects.requireNonNull(plate, "plate");
    }

    public String id() {
        return id;
    }

    public VehicleType type() {
        return type;
    }

    public String plate() {
        return plate;
    }
}
