package parking.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import parking.api.*;
import parking.data.SqliteParkingStore;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static parking.api.VehicleType.*;

class AutomaticTrafficTest {
    private final Preset one = new Preset("", "Cars", 0, 1, 0);
    private final FakeStore store = new FakeStore();

    @Test
    void queuedStayStartsOnAdmissionAndPaymentsPersist(@TempDir Path temp) throws Exception {
        Path db = temp.resolve("auto.db");
        var sqlite = new SqliteParkingStore(db);
        sqlite.initialize();
        var lot = new EngineState(one);
        sqlite.beginSession(lot.session(), one);
        lot.arriveAutomatic(new Car("GA01"), 5, sqlite);
        lot.arriveAutomatic(new Car("GB01"), 4, sqlite);
        assertEquals(1, sqlite.listVisits(lot.session()).size());
        for (int i = 1; i <= 9; i++) {
            lot.tick();
            lot.departDue(sqlite);
            var view = lot.snapshot(SessionState.RUNNING, true, List.of());
            assertEquals(i < 5 ? 0 : i < 9 ? 1000 : 1800, view.revenuePaise());
            assertEquals(i < 5 ? "GA01" : i < 9 ? "GB01" : "", view.slots().get(0).plate());
        }
        sqlite.finishSession(lot.session());
        var reopened = new SqliteParkingStore(db);
        reopened.initialize();
        var visits = reopened.listVisits(lot.session());
        assertEquals(2, visits.size());
        assertEquals(5L, visits.get(1).entryMinute());
        assertEquals(9L, visits.get(1).exitMinute());
        assertEquals(800L, visits.get(1).feePaise());
    }

    @Test
    void failureRetainsScheduleAndRetryChargesOnlyOnce() throws Exception {
        var lot = new EngineState(one);
        store.beginSession(lot.session(), one);
        lot.arriveAutomatic(new Car("GA01"), 4, store);
        for (int i = 0; i < 4; i++) lot.tick();
        store.fail = "close";
        lot.departDue(store);
        var failed = lot.snapshot(SessionState.RUNNING, true, List.of());
        assertEquals(0, failed.revenuePaise());
        assertEquals("GA01", failed.slots().get(0).plate());
        assertTrue(failed.events().get(0).contains("Auto departure failed"));
        store.fail = "";
        lot.tick();
        lot.departDue(store);
        lot.departDue(store);
        assertEquals(1000, lot.snapshot(SessionState.RUNNING, true, List.of()).revenuePaise());
    }

    @Test
    void pausedGatesDoNotChargeAndManualReentryIsNeverScheduled() throws Exception {
        var engine = new ParkingEngine(store, ignored -> List.of());
        engine.start(one);
        engine.setAuto(true);
        var gate = new GateTask(engine, "GA");
        gate.attempt();
        engine.setAuto(false);
        for (int i = 0; i < 20; i++) engine.tick();
        assertEquals(0, engine.snapshot().revenuePaise());
        assertEquals("GA000001", engine.snapshot().slots().get(0).plate());
        engine.setAuto(true);
        engine.tick();
        assertEquals(4200, engine.snapshot().revenuePaise());
        engine.arrive("GA000001", CAR);
        for (int i = 0; i < 20; i++) engine.tick();
        assertEquals("GA000001", engine.snapshot().slots().get(0).plate());
        assertEquals(4200, engine.snapshot().revenuePaise());
        engine.stop();
    }

    @Test
    void longRunRespectsZonesQueueAndRevenue() throws Exception {
        var engine = new ParkingEngine(store, ignored -> List.of());
        engine.start(new Preset("", "EV only", 0, 0, 1));
        engine.setAuto(true);
        var a = new GateTask(engine, "GA");
        var b = new GateTask(engine, "GB");
        for (int minute = 0; minute < 500; minute++) {
            a.attempt();
            b.attempt();
            engine.tick();
            assertTrue(engine.snapshot().waitingPlates().size() <= 2);
        }
        engine.stop();
        long total = 0;
        int completed = 0;
        for (Visit v : store.visits.values()) {
            assertEquals(EV, v.type());
            if (v.exitMinute() == null) continue;
            long stay = v.exitMinute() - v.entryMinute();
            assertTrue(stay >= 4 && stay <= 12);
            assertEquals(300 * stay, v.feePaise());
            completed++;
            total += v.feePaise();
        }
        assertTrue(completed >= 41);
        assertEquals(total, engine.snapshot().revenuePaise());
    }

    @Test
    void manualEarlyExitCancelsItsTimerAndStopDoesNotCollectOpenVisits() throws Exception {
        var engine = new ParkingEngine(store, ignored -> List.of());
        engine.start(one);
        engine.setAuto(true);
        var gate = new GateTask(engine, "GA");
        gate.attempt();
        assertEquals(200, engine.depart("GA000001").feePaise());
        engine.arrive("GA000001", CAR);
        for (int i = 0; i < 14; i++) engine.tick();
        assertEquals("GA000001", engine.snapshot().slots().get(0).plate());
        assertEquals(200, engine.snapshot().revenuePaise());
        engine.depart("GA000001");
        gate.attempt();
        engine.stop();
        assertTrue(store.visits.values().stream().anyMatch(v -> v.plate().equals("GA000002")
                && v.feePaise() == null && v.exitMinute() == null));
    }
}
