package parking.core;

import parking.api.VehicleType;

// [U2 | Inheritance and overriding]
final class ElectricCar extends Car {
    private static final long RATE = 300L;

    ElectricCar(String plate) throws InvalidPlateException {
        super(plate, "EV");
    }

    @Override
    VehicleType type() {
        return VehicleType.EV;
    }

    @Override
    public long fee(long minutes) {
        return Chargeable.charge(minutes, RATE);
    }
}
