package parking.ui;

import java.math.BigDecimal;
import java.util.Locale;

final class UiFormats {
    private UiFormats() {}

    static String money(long paise) {
        return "₹" + BigDecimal.valueOf(paise, 2).toPlainString();
    }

    // [U3 | String normalization] The engine still validates every submitted plate.
    static String plate(String raw) {
        return raw.strip().toUpperCase(Locale.ROOT);
    }

    static String label(String value) {
        return value.equals("EV") ? value
                : value.substring(0, 1) + value.substring(1).toLowerCase(Locale.ROOT);
    }

    static String duration(long start, Long end) {
        return end == null ? "Unfinished" : (end - start) + " min";
    }

    static String percent(int used, int total) {
        return total == 0 ? "—" : Math.round(100.0 * used / total) + "%";
    }

    // [U3 | Parsing and exceptions]
    static int capacity(String text) {
        try {
            int n = Integer.parseInt(text.strip());
            if (n >= 0 && n <= 30) return n;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Enter whole numbers for all three zones.", ex);
        }
        throw new IllegalArgumentException("Each zone must have 0 to 30 spaces.");
    }
}
