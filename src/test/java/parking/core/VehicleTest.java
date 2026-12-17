package parking.core;

import org.junit.jupiter.api.Test;
import parking.api.VehicleType;

import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class VehicleTest {
    @Test
    void pricesDispatchThroughBaseReference() throws Exception {
        for (Vehicle v : List.of(new Car("car1"), new ElectricCar("EV01"), new Bike("bike"))) {
            long rate = switch (v.type()) {
                case BIKE -> 100;
                case CAR -> 200;
                case EV -> 300;
            };
            assertEquals(rate, v.fee());
            assertEquals(rate, v.fee(0));
            assertEquals(rate * 30_000_000L, v.fee(30_000_000L));
            assertThrows(IllegalArgumentException.class, () -> v.fee(-1));
        }
    }

    @Test
    void asciiOnly() throws Exception {
        assertEquals("KA01", PlateValidator.normalize(" ka01 "));
        assertEquals("ABCDEFGHIJKL", PlateValidator.normalize("abcdefghijkl"));
        for (String bad : new String[]{null, "", "AB1", "1234567890123", "ß123", "A B1", "KA-1", "KA０1"}) {
            assertThrows(InvalidPlateException.class, () -> PlateValidator.normalize(bad));
        }
    }

    @Test
    void stableSlotIdentityAndTypeChecks() throws Exception {
        var slot = new ParkingSlot("C01", VehicleType.CAR);
        var peer = new ParkingSlot("C01", VehicleType.CAR);
        assertThrows(IllegalStateException.class, slot::release);
        assertThrows(IllegalStateException.class, () -> slot.assign(new ElectricCar("TEST")));
        slot.assign(new Car("TEST"));
        assertEquals(peer, slot);
        assertEquals(peer.hashCode(), slot.hashCode());
        assertEquals(0, slot.compareTo(peer));
        assertThrows(IllegalStateException.class, () -> slot.assign(new Car("NEXT")));
        slot.release();
        assertEquals("", slot.view().plate());
    }
}
