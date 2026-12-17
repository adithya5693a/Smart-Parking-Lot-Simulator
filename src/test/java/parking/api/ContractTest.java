package parking.api;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ContractTest {
    @Test
    void snapshotAndRaceLogAreIndependentOfTheirSource() {
        var events = new ArrayList<>(List.of("start"));
        var view = new Snapshot("", SessionState.IDLE, 0, false,
                List.of(), List.of(), 0, List.of(), events);
        var race = new RaceResult(2, 1, events);
        events.clear();
        assertEquals(List.of("start"), view.events());
        assertEquals(List.of("start"), race.log());
        assertThrows(UnsupportedOperationException.class, () -> view.events().clear());
        assertThrows(UnsupportedOperationException.class, () -> race.log().clear());
    }

    @Test
    void presetLimitsApplyPerZoneAndAcrossLot() {
        assertEquals(6, new Preset("", "Demo Lot", 3, 6, 2).cars());
        assertDoesNotThrow(() -> new Preset("", "Full", 30, 30, 0));
        assertThrows(IllegalArgumentException.class, () -> new Preset("", "A", 31, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Preset("", "B", 30, 30, 1));
        assertThrows(IllegalArgumentException.class, () -> new Preset("", "C", 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Preset("", "D\nE", 1, 1, 1));
    }

    @Test
    void openVisitHasNeitherExitNorFee() {
        var visit = new Visit("v", "s", "TEST1", VehicleType.CAR, "C01", 0, null, null);
        assertNull(visit.exitMinute());
        assertNull(visit.feePaise());
        assertThrows(IllegalArgumentException.class, () ->
                new Visit("v", "s", "TEST1", VehicleType.CAR, "C01", 0, 3L, null));
    }

    @Test
    void onlyDeparturesCarryFees() {
        assertEquals(600, new Outcome(OutcomeKind.DEPARTED, "Left", "C01", 600).feePaise());
        assertThrows(IllegalArgumentException.class, () ->
                new Outcome(OutcomeKind.WAITLISTED, "Waiting", "", 200));
    }

    @Test
    void exceptionsPreserveUnderlyingCause() {
        var cause = new IllegalStateException();
        var store = new StoreException("Write failed", cause);
        assertSame(cause, new ParkingException("Arrival failed", store).getCause().getCause());
    }
}
