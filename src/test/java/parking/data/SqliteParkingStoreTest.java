package parking.data;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import parking.api.Preset;
import parking.api.SessionInfo;
import parking.api.StoreException;
import parking.api.VehicleType;
import parking.api.Visit;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqliteParkingStoreTest {
    @TempDir
    Path tempDir;

    private Path databaseFile;
    private SqliteParkingStore store;

    @BeforeEach
    void initializeStore() throws StoreException {
        databaseFile = tempDir.resolve("parking.db");
        store = new SqliteParkingStore(databaseFile);
        store.initialize();
    }

    @Test
    void initializationIsIdempotentAndSeedsOnlyNewDatabase() throws StoreException {
        store.initialize();
        store.initialize();
        assertEquals(1, store.listPresets().stream().filter(p -> p.id().equals("default")).count());

        store.deletePreset("default");
        new SqliteParkingStore(databaseFile).initialize();
        assertFalse(store.listPresets().stream().anyMatch(p -> p.id().equals("default")));
    }

    @Test
    void presetCrudGeneratesIdAndUsesStableSort() throws StoreException {
        Preset zeta = store.createPreset(new Preset("", "Zeta", 1, 2, 0));
        Preset alpha = store.createPreset(new Preset("", "Alpha", 0, 3, 1));

        assertNotNull(zeta.id());
        assertFalse(zeta.id().isBlank());
        assertEquals("Zeta", zeta.name());
        assertEquals(List.of("Alpha", "Demo Lot", "Zeta"),
                store.listPresets().stream().map(Preset::name).toList());

        store.updatePreset(new Preset(alpha.id(), "Beta", 2, 2, 0));
        assertEquals("Beta", store.listPresets().stream()
                .filter(preset -> preset.id().equals(alpha.id())).findFirst().orElseThrow().name());
        store.deletePreset(zeta.id());
        assertFalse(store.listPresets().stream().anyMatch(preset -> preset.id().equals(zeta.id())));
        assertThrows(StoreException.class, () -> store.deletePreset(zeta.id()));
    }

    @Test
    void visitInsertCloseFinishAndIdentityRollbackWork() throws StoreException {
        begin("session-one");
        Visit open = openVisit("visit-one", "session-one", "KA01AB1234", "C01", 0);
        store.insertVisit(open);
        Visit loadedOpen = store.listVisits("session-one").get(0);
        assertNull(loadedOpen.exitMinute());
        assertNull(loadedOpen.feePaise());

        Visit wrongIdentity = new Visit(open.id(), open.sessionId(), open.plate(), open.type(),
                "C99", open.entryMinute(), 3L, 600L);
        assertThrows(StoreException.class, () -> store.closeVisit(wrongIdentity));
        assertNull(store.listVisits("session-one").get(0).exitMinute());

        store.closeVisit(new Visit(open.id(), open.sessionId(), open.plate(), open.type(),
                open.slotId(), open.entryMinute(), 3L, 600L));
        store.finishSession("session-one");
        store.finishSession("session-one"); // A matching closed session is an allowed retry.

        Visit closed = store.listVisits("session-one").get(0);
        assertEquals(3L, closed.exitMinute().longValue());
        assertEquals(600L, closed.feePaise().longValue());
        SessionInfo session = store.listSessions().get(0);
        assertEquals("CLOSED", session.status());
        assertFalse(session.endedAt().isBlank());
    }

    @Test
    void uniqueIndexesRejectDuplicateOpenSlotAndPlate() throws StoreException {
        begin("session-unique");
        store.insertVisit(openVisit("visit-one", "session-unique", "KA01AB1234", "C01", 0));

        assertThrows(StoreException.class, () -> store.insertVisit(
                openVisit("visit-two", "session-unique", "KA02CD5678", "C01", 0)));
        assertThrows(StoreException.class, () -> store.insertVisit(
                openVisit("visit-three", "session-unique", "KA01AB1234", "C02", 0)));
        assertEquals(1, store.listVisits("session-unique").size());
    }

    @Test
    void dataPersistsAfterReopenAndDeletedPresetsDoNotChangeHistory() throws StoreException {
        Preset custom = store.createPreset(new Preset("", "Custom", 2, 2, 1));
        store.beginSession("session-persisted", custom);
        store.insertVisit(openVisit("visit-persisted", "session-persisted", "KA03EF7890", "C01", 4));
        store.deletePreset(custom.id());

        SqliteParkingStore reopened = new SqliteParkingStore(databaseFile);
        reopened.initialize();
        assertFalse(reopened.listPresets().stream().anyMatch(p -> p.id().equals(custom.id())));
        assertEquals("Custom", reopened.listSessions().get(0).presetName());
        assertEquals("KA03EF7890", reopened.listVisits("session-persisted").get(0).plate());
    }

    @Test
    void csvExportRoundTripsAllVisitFieldsAndNeverOverwrites() throws StoreException, IOException {
        begin("session-csv");
        Visit openVisit = openVisit("visit,\"one\"", "session-csv", "KA04GH1234", "C01", 12);
        Visit closedVisit = openVisit("visit-two", "session-csv", "KA05IJ5678", "C02", 15);
        store.insertVisit(openVisit);
        store.insertVisit(closedVisit);
        store.closeVisit(new Visit(closedVisit.id(), closedVisit.sessionId(), closedVisit.plate(),
                closedVisit.type(), closedVisit.slotId(), closedVisit.entryMinute(), 18L, 600L));
        Path csv = tempDir.resolve("exports").resolve("history.csv");

        store.exportVisits("session-csv", csv);
        List<String> lines = store.previewExport(csv);
        assertEquals("id,session_id,plate,vehicle_type,slot_id,entry_minute,exit_minute,fee_paise", lines.get(0));
        assertEquals("\"visit,\"\"one\"\"\",\"session-csv\",\"KA04GH1234\",\"CAR\",\"C01\",12,,", lines.get(1));
        assertEquals("\"visit-two\",\"session-csv\",\"KA05IJ5678\",\"CAR\",\"C02\",15,18,600", lines.get(2));
        assertThrows(StoreException.class, () -> store.exportVisits("session-csv", csv));
        assertTrue(Files.exists(csv));
    }

    @Test
    void closedAndDuplicateSessionsAndInvalidPresetsAreRejected() throws StoreException {
        begin("session-closed");
        Visit open = openVisit("visit-open", "session-closed", "KA06KL1111", "C01", 1);
        store.insertVisit(open);
        store.finishSession("session-closed");

        assertThrows(StoreException.class, () -> begin("session-closed"));
        assertThrows(StoreException.class, () -> store.insertVisit(
                openVisit("visit-late", "session-closed", "KA07MN2222", "C02", 2)));
        assertThrows(StoreException.class, () -> store.closeVisit(new Visit(
                open.id(), open.sessionId(), open.plate(), open.type(), open.slotId(), open.entryMinute(), 5L, 800L)));
        assertThrows(StoreException.class, () -> store.finishSession("missing-session"));
        assertThrows(StoreException.class, () -> store.createPreset(null));
        assertThrows(StoreException.class, () -> store.updatePreset(new Preset("", "Draft", 1, 0, 0)));
    }

    @Test
    void malformedDraftsFailBeforeTheyReachStorage() throws StoreException {
        assertThrows(IllegalArgumentException.class, () -> new Preset("", "Bad\nName", 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Preset("", "EmptyLot", 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Preset("", "TooBig", 30, 30, 1));
        assertEquals(1, store.listPresets().size());
    }

    @Test
    void previewRejectsInvalidUtf8AndFilesOverOneMiB() throws IOException {
        Path invalidUtf8 = tempDir.resolve("invalid.csv");
        Files.write(invalidUtf8, new byte[]{(byte) 0xC3, 0x28});
        assertThrows(StoreException.class, () -> store.previewExport(invalidUtf8));

        Path tooLarge = tempDir.resolve("too-large.csv");
        Files.write(tooLarge, new byte[1024 * 1024 + 1]);
        assertThrows(StoreException.class, () -> store.previewExport(tooLarge));
    }

    @Test
    void listVisitsRejectsUnknownSession() {
        assertThrows(StoreException.class, () -> store.listVisits("missing-session"));
    }

    private void begin(String sessionId) throws StoreException {
        store.beginSession(sessionId, new Preset("default", "Demo Lot", 3, 6, 2));
    }

    private static Visit openVisit(String id, String sessionId, String plate, String slotId, long minute) {
        return new Visit(id, sessionId, plate, VehicleType.CAR, slotId, minute, null, null);
    }
}
