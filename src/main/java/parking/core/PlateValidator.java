package parking.core;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

final class PlateValidator {
    // [U5 | Character boxing and typed sets]
    private static final Set<Character> ALLOWED = alphabet();

    private static Set<Character> alphabet() {
        Set<Character> chars = new HashSet<>();
        for (char c = '0'; c <= '9'; c++) chars.add(c);
        for (char c = 'A'; c <= 'Z'; c++) {
            chars.add(c);
            chars.add(Character.toLowerCase(c));
        }
        return Set.copyOf(chars);
    }

    private PlateValidator() {}

    // [U3 | String validation and normalization]
    static String normalize(String input) throws InvalidPlateException {
        if (input == null) throw new InvalidPlateException();
        String plate = input.strip();
        if (plate.length() < 4 || plate.length() > 12) throw new InvalidPlateException();
        // Check before case conversion so that Unicode expansions cannot become ASCII.
        for (int i = 0; i < plate.length(); i++) {
            char c = plate.charAt(i);
            if (!ALLOWED.contains(c)) {
                throw new InvalidPlateException();
            }
        }
        return plate.toUpperCase(Locale.ROOT);
    }

    static boolean hasPrefix(String plate, String prefix) {
        return plate.length() >= prefix.length()
                && plate.substring(0, prefix.length()).equalsIgnoreCase(prefix);
    }
}
