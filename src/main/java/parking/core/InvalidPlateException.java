package parking.core;

import parking.api.ParkingException;

// [U3 | Checked exception]
final class InvalidPlateException extends ParkingException {
    private static final long serialVersionUID = 1L;

    InvalidPlateException() {
        super("Enter 4–12 ASCII letters or digits.");
    }
}
