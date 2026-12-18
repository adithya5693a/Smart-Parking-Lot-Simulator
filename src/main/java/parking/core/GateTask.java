package parking.core;

import java.util.concurrent.ThreadLocalRandom;

// [U4 | Runnable and interruption]
final class GateTask implements Runnable {
    private final ParkingEngine engine;
    private final String prefix;
    private long sequence;

    GateTask(ParkingEngine engine, String prefix) {
        if (prefix == null || prefix.length() != 2 ||
                !(PlateValidator.hasPrefix(prefix, "GA") || PlateValidator.hasPrefix(prefix, "GB"))) {
            throw new IllegalArgumentException("Expected gate prefix GA or GB");
        }
        this.engine = engine;
        this.prefix = prefix;
    }

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                Thread.sleep(ThreadLocalRandom.current().nextLong(1400, 2601));
                attempt();
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        }
    }

    void attempt() {
        sequence = engine.generate(prefix, sequence);
    }
}
