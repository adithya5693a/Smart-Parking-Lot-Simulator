package parking.ui;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Pattern;

final class UiFormats {
    private UiFormats() {}

    private static final Pattern DEPARTURE_FEE = Pattern.compile(" [(]([0-9]{1,18}) paise[)]$");

    static String event(String event) {
        var fee = DEPARTURE_FEE.matcher(event);
        if (!fee.find()) return event;
        return event.substring(0, fee.start()) + " · Collected " + money(Long.parseLong(fee.group(1)));
    }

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
