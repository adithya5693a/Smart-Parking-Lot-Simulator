package parking.ui;

import org.junit.jupiter.api.Test;
import javax.swing.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static parking.ui.ScreenData.*;

class ViewMappingTest {
    @Test void mapsSlotsAndLifecycle() {
        Board b = new Board("RUNNING", 3, false, List.of(new Space("B01","BIKE",""),
                new Space("E01","EV","ABCD")), List.of(), "₹0.00", List.of(), List.of());
        assertEquals(1, b.used());
        assertTrue(b.running());
        assertFalse(b.canStart());
        for (String s : List.of("IDLE", "STOPPED", "STOPPING", "FAILED")) {
            Board other = new Board(s,0,false,List.of(),List.of(),"₹0.00",List.of(),List.of());
            assertEquals(s.equals("IDLE") || s.equals("STOPPED"), other.canStart());
        }
    }

    @Test void rendersBoardAndValidatesGate() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Preview.SampleDesk desk = new Preview.SampleDesk();
            DashboardPanel d = desk.dash;
            d.render(desk.fetchBoard());
            assertEquals("7 / 11", d.metrics[1].getText());
            assertEquals("64%", d.metrics[2].getText());
            assertEquals("2", d.metrics[3].getText());
            assertEquals("Pause auto", d.automatic.getText());
            d.gate.plate.setText(" ka01a ");
            assertEquals("KA01A", d.gate.inputPlate());
            for (String invalid : List.of("12", "AB-12", "ßAAA", "ABCDEFGHIJKLM")) {
                d.gate.plate.setText(invalid);
                assertThrows(IllegalArgumentException.class, d.gate::inputPlate);
            }
        });
    }

    @Test void makesUnfinishedVisitsReadableAndReadOnly() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Preview.SampleDesk desk = new Preview.SampleDesk();
            desk.history.showRows(desk.readRows("a"));
            assertEquals("Unfinished", desk.history.visits.getValueAt(0, 5));
            assertFalse(desk.history.visits.isCellEditable(0, 0));
            assertTrue(desk.history.summary.getText().contains("₹64.00"));
            desk.history.showRows(new Visits(List.of(), "₹0.00"));
            assertEquals(0, desk.history.visits.getRowCount());
        });
    }
}
