package parking.core;

import java.util.Objects;

record WaitingRequest(Vehicle vehicle, long minute) {
    WaitingRequest {
        Objects.requireNonNull(vehicle);
        if (minute < 0) throw new IllegalArgumentException("Negative queue time");
    }
}
