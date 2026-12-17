package parking.ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import parking.core.ParkingEngine;
import parking.data.SqliteParkingStore;

import javax.swing.SwingUtilities;
import java.nio.file.Path;
import java.util.concurrent.FutureTask;

import static org.junit.jupiter.api.Assertions.*;

class IntegratedDeskTest {
    @Test
    void swingAdapterUsesRealPresetsReceiptsHistoryAndRace(@TempDir Path temp) throws Exception {
        var store = new SqliteParkingStore(temp.resolve("lot.db"));
        store.initialize();
        var engine = new ParkingEngine(store);
        var make = new FutureTask<>(() -> new MainFrame.LiveDesk(engine, store));
        SwingUtilities.invokeAndWait(make);
        var desk = make.get();
        String key = desk.saveChoice(ScreenData.Choice.parse("", " Zeta ", "0", "1", "0"));
        var choice = desk.readChoices().stream().filter(c -> c.key().equals(key)).findFirst().orElseThrow();
        assertEquals("Zeta", choice.title());
        desk.beginSession(choice);
        try {
            assertTrue(desk.submitGate("KA01", "CAR", true).contains("C01"));
            assertThrows(IllegalArgumentException.class, () -> desk.submitGate("KA01", "CAR", true));
            assertTrue(desk.submitGate("KA02", "CAR", true).contains("Waitlisted"));
            var result = desk.compare();
            assertEquals(2, result.unsafe());
            assertEquals(1, result.safe());
            String receipt = desk.submitGate("KA01", "CAR", false);
            assertTrue(receipt.contains("min"));
            assertTrue(receipt.contains(desk.fetchBoard().revenue()));
            assertEquals("KA02", desk.fetchBoard().spaces().get(0).plate());
            String session = desk.readSessions().get(0).key();
            var rows = desk.readRows(session);
            assertEquals(2, rows.rows().size());
            assertEquals(rows.total(), desk.fetchBoard().revenue());
            var file = temp.resolve("visits.csv");
            desk.writeCsv(session, file);
            assertEquals(3, desk.readCsv(file).size());
        } finally {
            desk.finishSession();
        }
        assertEquals("STOPPED", desk.fetchBoard().state());
        desk.removeChoice(key);
        assertEquals(1, desk.readChoices().size());
    }
}
