package parking.core;

import parking.api.VehicleType;

// [U2 | Abstraction and multiple interfaces]
abstract class Vehicle implements Chargeable, Describable {
    private final String plate;
    private final String label;

    protected Vehicle(String plate) throws InvalidPlateException {
        this(plate, "");
    }

    protected Vehicle(String plate, String label) throws InvalidPlateException {
        this.plate = PlateValidator.normalize(plate);
        this.label = label;
    }

    static Vehicle create(String plate, VehicleType type) throws InvalidPlateException {
        return switch (type) {
            case BIKE -> new Bike(plate);
            case CAR -> new Car(plate);
            case EV -> new ElectricCar(plate);
        };
    }

    public final String getPlate() {
        return plate;
    }

    abstract VehicleType type();

    @Override
    public String description() {
        return (label.isEmpty() ? type().name() : label) + " " + plate;
    }
}
