package parking.core;

import org.junit.jupiter.api.*;
import parking.api.*;

import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static parking.api.OutcomeKind.*;
import static parking.api.SessionState.*;
import static parking.api.VehicleType.*;

@Timeout(12)
class ParkingEngineTest {
    private final FakeStore store = new FakeStore();
    private final Preset one = new Preset("", "Single", 0, 1, 0);
    private ParkingEngine engine = new ParkingEngine(store, ignored -> List.of());

    @AfterEach
    void shutdown() throws Exception {
        store.fail = "";
        engine.stop();
    }

    @Test
    void idleAndInvalidCommands() throws Exception {
        assertEquals(IDLE, engine.snapshot().state());
        assertTrue(store.sessions.isEmpty());
        assertEquals("", engine.snapshot().sessionId());
        engine.stop();
        assertThrows(ParkingException.class, () -> engine.arrive("CAR1", CAR));
        assertThrows(ParkingException.class, () -> engine.depart("CAR1"));
        assertThrows(ParkingException.class, () -> engine.setAuto(true));
        assertThrows(ParkingException.class, () -> engine.start(null));
        engine.start(one);
        assertThrows(ParkingException.class, () -> engine.start(one));
        assertEquals(REJECTED, engine.arrive("BAD", CAR).kind());
        assertEquals(REJECTED, engine.arrive("TEST", null).kind());
        assertEquals(REJECTED, engine.depart(null).kind());
        assertEquals(REJECTED, engine.depart("TEST").kind());
        assertTrue(store.visits.isEmpty());
    }

    @Test
    void normalizedDuplicatesAcrossZonesAndQueue() throws Exception {
        engine.start(one);
        assertEquals(PARKED, engine.arrive(" ka01 ", CAR).kind());
        assertEquals(REJECTED, engine.arrive("KA01", EV).kind());
        assertEquals(WAITLISTED, engine.arrive("ka02", CAR).kind());
        assertEquals(REJECTED, engine.arrive(" KA02", BIKE).kind());
        assertEquals(REJECTED, engine.depart("KA02").kind());
        assertEquals(1, store.visits.size());
        assertEquals(List.of("KA02"), engine.snapshot().waitingPlates());
        assertEquals(DEPARTED, engine.depart("ka01").kind());
        assertEquals("KA02", occupant());
    }

    @Test
    void openAndCloseFailuresAreAtomic() throws Exception {
        engine.start(one);
        store.fail = "insert";
        var error = assertThrows(ParkingException.class, () -> engine.arrive("CAR1", CAR));
        assertInstanceOf(StoreException.class, error.getCause());
        assertEquals("", occupant());
        assertTrue(store.visits.isEmpty());
        store.fail = "";
        engine.arrive("CAR1", CAR);
        engine.arrive("CAR2", CAR);
        store.fail = "close";
        assertThrows(ParkingException.class, () -> engine.depart("CAR1"));
        assertEquals("CAR1", occupant());
        assertEquals(0, engine.snapshot().revenuePaise());
        assertEquals(List.of("CAR2"), engine.snapshot().waitingPlates());
        assertNull(store.visits.values().iterator().next().exitMinute());
        store.fail = "";
        assertEquals(200, engine.depart("CAR1").feePaise());
        assertEquals("CAR2", occupant());
    }

    @Test
    void snapshotsAndRestart() throws Exception {
        engine.start(one);
        engine.arrive("CAR1", CAR);
        Snapshot before = engine.snapshot();
        for (int i = 0; i < 3; i++) engine.tick();
        assertEquals(600, engine.depart("CAR1").feePaise());
        engine.arrive("CAR2", CAR);
        engine.arrive("CAR3", CAR);
        engine.setAuto(true);
        engine.stop();
        engine.tick();
        engine.stop();
        assertEquals(1, store.finishes);
        Snapshot after = engine.snapshot();
        assertEquals(STOPPED, after.state());
        assertFalse(after.autoEnabled());
        assertEquals(3, after.minute());
        assertEquals(600, after.revenuePaise());
        assertTrue(after.waitingPlates().isEmpty());
        assertEquals("CAR2", occupant());
        assertEquals(1, store.visits.values().stream().filter(v -> v.exitMinute() == null).count());
        assertEquals("CAR1", before.slots().get(0).plate());
        assertThrows(UnsupportedOperationException.class, () -> before.slots().clear());
        engine.start(one);
        assertEquals("", occupant());
        assertEquals(0, engine.snapshot().minute());
        assertEquals(0, engine.snapshot().revenuePaise());
        assertNotEquals(before.sessionId(), engine.snapshot().sessionId());
    }

    @Test
    void retryFailedBeginAndFinish() throws Exception {
        engine = new ParkingEngine(store);
        store.fail = "begin";
        assertThrows(ParkingException.class, () -> engine.start(one));
        assertEquals(IDLE, engine.snapshot().state());
        assertTrue(engine.snapshot().workers().isEmpty());
        store.fail = "";
        engine.start(one);
        store.fail = "finish";
        assertThrows(ParkingException.class, engine::stop);
        assertEquals(FAILED, engine.snapshot().state());
        assertTrue(engine.snapshot().workers().stream().noneMatch(WorkerView::alive));
        assertThrows(ParkingException.class, () -> engine.start(one));
        store.fail = "";
        engine.stop();
        assertEquals(STOPPED, engine.snapshot().state());
        assertEquals(1, store.finishes);
    }

    @Test
    void partialStartFailureCleansUpEarlierThread() {
        Thread broken = new Thread() {
            @Override public void start() { throw new IllegalThreadStateException(); }
        };
        engine = new ParkingEngine(store, e -> List.of(new Thread(new ClockTask(e)), broken));
        assertThrows(ParkingException.class, () -> engine.start(one));
        assertTrue(engine.snapshot().workers().stream().noneMatch(WorkerView::alive));
        assertTrue(store.sessions.isEmpty());
    }

    @Test
    void pauseKeepsClockAndManualGateAvailable() throws Exception {
        GateTask gate = new GateTask(engine, "GA");
        engine.start(one);
        gate.attempt(CAR);
        assertEquals("", occupant());
        engine.arrive("GA000001", CAR);
        engine.depart("GA000001");
        engine.arrive("GA000001", CAR);
        engine.setAuto(true);
        gate.attempt(CAR);
        engine.setAuto(false);
        engine.tick();
        gate.attempt(CAR);
        assertEquals(1, engine.snapshot().minute());
        assertEquals(List.of("GA000002"), engine.snapshot().waitingPlates());
        engine.depart("GA000001");
        assertEquals("GA000002", occupant());
        engine.setAuto(true);
        gate.attempt(CAR);
        assertEquals(List.of("GA000003"), engine.snapshot().waitingPlates());
    }

    @Test
    void gateFailureIsLoggedAndNextAttemptWorks() throws Exception {
        engine.start(one);
        engine.setAuto(true);
        var gate = new GateTask(engine, "GB");
        store.fail = "insert";
        gate.attempt(CAR);
        assertTrue(engine.snapshot().events().get(0).contains("Injected insert"));
        assertEquals("", occupant());
        store.fail = "";
        gate.attempt(CAR);
        assertEquals("GB000002", occupant());
    }

    @Test
    void liveWorkersTickGenerateStopAndRestart() throws Exception {
        engine = new ParkingEngine(store);
        engine.start(new Preset("", "Demo Lot", 3, 6, 2));
        var workers = engine.snapshot().workers();
        assertEquals(List.of("Gate-A", "Gate-B", "Clock"), workers.stream().map(WorkerView::name).toList());
        assertTrue(workers.stream().allMatch(WorkerView::alive));
        assertFalse(engine.snapshot().autoEnabled());
        engine.setAuto(true);
        assertTrue(store.inserted.await(6, TimeUnit.SECONDS));
        engine.stop();
        assertTrue(engine.snapshot().minute() >= 1);
        assertTrue(engine.snapshot().workers().stream().noneMatch(WorkerView::alive));
        engine.start(one);
        assertTrue(engine.snapshot().workers().stream().allMatch(WorkerView::alive));
    }

    @Test
    void concurrentArrivalsHaveOneWinner() throws Exception {
        engine.start(one);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            CountDownLatch go = new CountDownLatch(1);
            List<Future<Outcome>> calls = new ArrayList<>();
            for (int i = 0; i < 80; i++) {
                String plate = "CAR" + (i % 40);
                calls.add(pool.submit(() -> {
                    go.await();
                    return engine.arrive(plate, CAR);
                }));
            }
            go.countDown();
            Map<OutcomeKind, Integer> counts = new EnumMap<>(OutcomeKind.class);
            for (Future<Outcome> call : calls) {
                counts.merge(call.get(3, TimeUnit.SECONDS).kind(), 1, Integer::sum);
            }
            assertEquals(Map.of(PARKED, 1, WAITLISTED, 39, REJECTED, 40), counts);
            assertEquals(1, store.visits.size());
            assertEquals(39, new HashSet<>(engine.snapshot().waitingPlates()).size());
            assertFalse(engine.snapshot().waitingPlates().contains(occupant()));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void repeatedRaceIsIsolated() throws Exception {
        engine.start(one);
        engine.arrive("CAR1", CAR);
        var before = engine.snapshot();
        for (int i = 0; i < 30; i++) {
            RaceResult result = engine.runRaceDemo();
            assertEquals(2, result.unsafeSuccesses());
            assertEquals(1, result.safeSuccesses());
            assertEquals(2, result.log().size());
        }
        assertEquals(before.events(), engine.snapshot().events());
        assertEquals("CAR1", occupant());
        assertEquals(1, store.visits.size());
    }

    private String occupant() { return engine.snapshot().slots().get(0).plate(); }
}
