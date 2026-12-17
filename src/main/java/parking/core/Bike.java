package parking.core;

import parking.api.VehicleType;

// [U2 | Inheritance and overriding]
final class Bike extends Vehicle {
    private static final long RATE = 100L;

    Bike(String plate) throws InvalidPlateException {
        super(plate);
    }

    @Override
    VehicleType type() {
        return VehicleType.BIKE;
    }

    @Override
    public long fee(long minutes) {
        return Chargeable.charge(minutes, RATE);
    }
}
