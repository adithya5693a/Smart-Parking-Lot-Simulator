package parking.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import parking.api.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EngineStateTest {
    private final FakeStore store = new FakeStore();
    private final Preset preset = new Preset("", "Lot", 1, 2, 1);
    private final EngineState state = new EngineState(preset);

    @BeforeEach
    void begin() throws StoreException {
        store.beginSession(state.session(), preset);
    }

    private Snapshot view() {
        return state.snapshot(SessionState.RUNNING, false, List.of());
    }

    @Test
    void ratesAndLowestAvailableSlot() throws Exception {
        assertEquals("C01", state.arrive(new Car("AB01"), store).slotId());
        assertEquals("C02", state.arrive(new Car("AB02"), store).slotId());
        assertEquals("B01", state.arrive(new Bike("AB03"), store).slotId());
        assertEquals("E01", state.arrive(new ElectricCar("AB04"), store).slotId());
        assertEquals(100, state.depart("AB03", store).feePaise());
        state.tick();
        state.tick();
        state.tick();
        assertEquals(600, state.depart("AB01", store).feePaise());
        assertEquals(900, state.depart("AB04", store).feePaise());
        assertEquals(1600, view().revenuePaise());
        assertEquals(new Pair<>(1, 25.0), state.utilization());
        assertEquals("C01", state.arrive(new Car("AB05"), store).slotId());
    }

    @Test
    void firstCompatibleRequestSkipsOtherZonesAndPaysOnlyAfterAdmission() throws Exception {
        state.arrive(new Bike("BIK1"), store);
        state.arrive(new ElectricCar("EV11"), store);
        state.arrive(new ElectricCar("EV12"), store);
        state.arrive(new Bike("BIK2"), store);
        state.arrive(new Bike("BIK3"), store);
        assertEquals(2, store.visits.size());
        state.tick();
        state.tick();
        state.depart("BIK1", store);
        assertEquals(List.of("EV12", "BIK3"), view().waitingPlates());
        assertEquals("BIK2", view().slots().get(0).plate());
        assertEquals(100, state.depart("BIK2", store).feePaise());
        assertEquals("BIK3", view().slots().get(0).plate());
    }

    @Test
    void failedPromotionLeavesCompletedDepartureAndPreservesQueueOrder() throws Exception {
        state.arrive(new Bike("OLD1"), store);
        state.arrive(new Bike("NEXT"), store);
        store.fail = "insert";
        assertEquals(OutcomeKind.DEPARTED, state.depart("OLD1", store).kind());
        assertTrue(view().events().get(0).contains("Promotion failed"));
        assertEquals(100, view().revenuePaise());
        assertEquals("", view().slots().get(0).plate());
        assertEquals(List.of("NEXT"), view().waitingPlates());
        store.fail = "";
        state.arrive(new Bike("LAST"), store);
        assertEquals("NEXT", view().slots().get(0).plate());
        assertEquals(List.of("LAST"), view().waitingPlates());
    }

    @Test
    void auditIsCappedAndReadingItDoesNotConsumeEvents() {
        for (int i = 0; i < 120; i++) state.log("event " + i);
        assertEquals(100, view().events().size());
        assertEquals("[0] event 119", view().events().get(0));
        assertEquals("[0] event 20", view().events().get(99));
    }
}
