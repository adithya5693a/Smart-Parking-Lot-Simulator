package parking.ui;

import org.junit.jupiter.api.Test;
import parking.api.*;
import java.nio.file.Path;
import java.util.List;
import javax.swing.SwingUtilities;
import static org.junit.jupiter.api.Assertions.*;

/** Requires the team's parking.api bootstrap. Fakes supply fixed API responses only. */
class MainFrameTest {
    private static final class FakeServices implements ParkingApi, HistoryAccess {
        boolean failHistory;
        VehicleType requestedType;
        Path exported;

        public Snapshot snapshot() {
            return new Snapshot("s", SessionState.RUNNING, 3, false,
                    List.of(new SlotView("C01", VehicleType.CAR, "KA01")),
                    List.of("KA03"), 600L, List.of(new WorkerView("Gate A", true, 5)), List.of("Ready"));
        }
        public void start(Preset p) {}
        public void stop() {}
        public void setAuto(boolean enabled) {}
        public Outcome arrive(String plate, VehicleType type) {
            requestedType = type;
            return new Outcome(OutcomeKind.WAITLISTED, "Full", "", 0L);
        }
        public Outcome depart(String plate) {
            return new Outcome(OutcomeKind.DEPARTED, "OK", "C01", 600L);
        }
        public RaceResult runRaceDemo() {
            return new RaceResult(2, 1, List.of("Example"));
        }
        public List<SessionInfo> listSessions() {
            return List.of(new SessionInfo("s", "Demo", "2026-01-01T00:00:00Z", "", "OPEN"));
        }
        public List<Visit> listVisits(String id) throws StoreException {
            if (failHistory) throw new StoreException("History unavailable");
            return List.of(new Visit("v1", id, "KA01", VehicleType.CAR, "C01", 0L, 3L, 600L),
                    new Visit("v2", id, "KA02", VehicleType.EV, "E01", 1L, null, null));
        }
        public List<Preset> listPresets() { return List.of(new Preset("default", "Demo", 3, 6, 2)); }
        public Preset createPreset(Preset p) { return new Preset("new", p.name(), p.bikes(), p.cars(), p.evs()); }
        public void updatePreset(Preset p) {}
        public void deletePreset(String id) {}
        public void exportVisits(String id, Path file) { exported = file; }
        public List<String> previewExport(Path file) { return List.of("plate", "KA01"); }
    }

    @Test void displaysContractResponses() throws Exception {
        FakeServices fake = new FakeServices();
        MainFrame.LiveDesk[] holder = new MainFrame.LiveDesk[1];
        SwingUtilities.invokeAndWait(() -> holder[0] = new MainFrame.LiveDesk(fake, fake));
        MainFrame.LiveDesk ui = holder[0];
        assertEquals("₹6.00", ui.fetchBoard().revenue());
        assertEquals(1, ui.fetchBoard().used());
        assertEquals("Demo", ui.readChoices().get(0).title());
        assertEquals("s", ui.readSessions().get(0).key());
        assertEquals("₹6.00", ui.readRows("s").total());
        assertEquals("Unfinished", ui.readRows("s").rows().get(1)[5]);
        assertTrue(ui.submitGate("KA03", "EV", true).contains("Waitlisted"));
        assertEquals(VehicleType.EV, fake.requestedType);
        assertTrue(ui.submitGate("KA01", "CAR", false).contains("3 min"));
        assertEquals(1, ui.compare().safe());
        Path csv = Path.of("exports", "sample.csv");
        ui.writeCsv("s", csv);
        assertEquals(csv, fake.exported);
        assertEquals("KA01", ui.readCsv(csv).get(1));
        fake.failHistory = true;
        String receipt = ui.submitGate("KA01", "CAR", false);
        assertTrue(receipt.contains("₹6.00"));
        assertTrue(receipt.contains("Duration unavailable"));
    }
}
