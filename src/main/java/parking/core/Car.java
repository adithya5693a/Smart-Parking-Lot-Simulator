package parking.core;

import parking.api.VehicleType;

// [U2 | Inheritance and overriding]
class Car extends Vehicle {
    private static final long RATE = 200L;

    Car(String plate) throws InvalidPlateException {
        this(plate, "Car");
    }

    protected Car(String plate, String label) throws InvalidPlateException {
        super(plate, label);
    }

    @Override
    VehicleType type() {
        return VehicleType.CAR;
    }

    @Override
    public long fee(long minutes) {
        return Chargeable.charge(minutes, RATE);
    }
}
