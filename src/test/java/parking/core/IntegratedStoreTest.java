package parking.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import parking.api.*;
import parking.data.SqliteParkingStore;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static parking.api.VehicleType.*;

class IntegratedStoreTest {
    @TempDir Path temp;

    @Test
    void parkingAndQueueSurviveARealStorageRoundTrip() throws Exception {
        Path db = temp.resolve("nested/parking lot.db");
        var store = new SqliteParkingStore(db);
        store.initialize();
        var engine = new ParkingEngine(store, ignored -> List.of());
        Preset preset = store.createPreset(new Preset("", "Practice", 1, 1, 1));
        engine.start(preset);
        String id = engine.snapshot().sessionId();
        assertEquals("C01", engine.arrive("ka01", CAR).slotId());
        assertEquals("B01", engine.arrive("bike", BIKE).slotId());
        assertEquals("E01", engine.arrive("ev01", EV).slotId());
        assertEquals(OutcomeKind.WAITLISTED, engine.arrive("ka02", CAR).kind());
        assertEquals(3, store.listVisits(id).size());
        for (int i = 0; i < 3; i++) engine.tick();
        assertEquals(600, engine.depart("ka01").feePaise());
        assertTrue(engine.snapshot().waitingPlates().isEmpty());
        assertEquals("KA02", engine.snapshot().slots().get(1).plate());
        engine.stop();
        store.deletePreset(preset.id());

        var reopened = new SqliteParkingStore(db);
        reopened.initialize();
        var session = reopened.listSessions().get(0);
        assertEquals("CLOSED", session.status());
        assertEquals("Practice", session.presetName());
        List<Visit> visits = reopened.listVisits(id);
        assertEquals(4, visits.size());
        assertEquals(3, visits.stream().filter(v -> v.exitMinute() == null).count());
        assertEquals(600, visits.stream().filter(v -> v.feePaise() != null).mapToLong(Visit::feePaise).sum());
        assertEquals(3, visits.get(3).entryMinute());
        Path csv = temp.resolve("exports/visits.csv");
        reopened.exportVisits(id, csv);
        var lines = reopened.previewExport(csv);
        assertEquals(5, lines.size());
        assertTrue(lines.get(4).endsWith(",3,,"));
        assertTrue(lines.stream().anyMatch(line -> line.endsWith(",0,3,600")));
    }

    @Test
    void sqliteRejectingAWriteCannotCreatePhantomOccupancyOrRevenue() throws Exception {
        Path db = temp.resolve("test.db");
        var store = new SqliteParkingStore(db);
        store.initialize();
        var engine = new ParkingEngine(store, ignored -> List.of());
        engine.start(store.listPresets().get(0));
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + db);
             var sql = connection.createStatement()) {
            sql.execute("CREATE TRIGGER reject_open BEFORE INSERT ON visits BEGIN SELECT RAISE(ABORT,'test'); END");
            assertThrows(ParkingException.class, () -> engine.arrive("KA01", CAR));
            assertTrue(engine.snapshot().slots().stream().allMatch(s -> s.plate().isEmpty()));
            sql.execute("DROP TRIGGER reject_open");
            assertEquals("C01", engine.arrive("KA01", CAR).slotId());
            sql.execute("CREATE TRIGGER reject_close BEFORE UPDATE ON visits BEGIN SELECT RAISE(ABORT,'test'); END");
            assertThrows(ParkingException.class, () -> engine.depart("KA01"));
            assertEquals(0, engine.snapshot().revenuePaise());
            assertNull(store.listVisits(engine.snapshot().sessionId()).get(0).feePaise());
            sql.execute("DROP TRIGGER reject_close");
            assertEquals(200, engine.depart("KA01").feePaise());
        } finally {
            engine.stop();
        }
    }
}
