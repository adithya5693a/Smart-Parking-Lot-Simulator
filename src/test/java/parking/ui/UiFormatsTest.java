package parking.ui;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static parking.ui.UiFormats.*;
import static parking.ui.ScreenData.Choice;

class UiFormatsTest {
    @Test void formatsPaiseExactly() {
        assertEquals("₹0.00", money(0));
        assertEquals("₹0.07", money(7));
        assertEquals("₹6.00", money(600));
        assertEquals("₹92233720368547758.07", money(Long.MAX_VALUE));
    }

    @Test void labelsAndPlates() {
        assertEquals("KA01A333", plate(" ka01a333 "));
        assertEquals("EV", label("EV"));
        assertEquals("Bike", label("BIKE"));
    }

    @Test void distinguishesUnfinishedAndImmediateVisits() {
        assertEquals("Unfinished", duration(0, null));
        assertEquals("0 min", duration(1, 1L));
        assertEquals("3 min", duration(0, 3L));
    }

    @Test void utilizationHandlesEmptyLots() {
        assertEquals("—", percent(0, 0));
        assertEquals("64%", percent(7, 11));
    }

    @Test void rejectsInvalidCapacities() {
        for (String s : new String[]{"", "2.5", "-1", "31", "a", "2147483648"})
            assertThrows(IllegalArgumentException.class, () -> capacity(s));
        assertEquals(30, capacity(" 30 "));
    }

    @Test void validatesNameAndTotals() {
        assertEquals("Demo", Choice.parse("", " Demo ", "30", "0", "30").title());
        assertThrows(IllegalArgumentException.class, () -> Choice.parse("", "A", "0", "0", "0"));
        assertThrows(IllegalArgumentException.class, () -> Choice.parse("", "A", "30", "30", "1"));
        for (String s : new String[]{"  ", "bad\nname", "a".repeat(41)})
            assertThrows(IllegalArgumentException.class, () -> Choice.parse("", s, "1", "1", "1"));
    }
}
