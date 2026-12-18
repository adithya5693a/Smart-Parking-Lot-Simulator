package parking.core;

// [U2 | Interface methods]
interface Chargeable {
    long fee(long minutes);

    default long fee() {
        return fee(1);
    }

    static long charge(long minutes, long rate) {
        return Math.multiplyExact(billableMinutes(minutes), rate);
    }

    private static long billableMinutes(long minutes) {
        if (minutes < 0) throw new IllegalArgumentException("Negative duration");
        return Math.max(1, minutes);
    }
}
