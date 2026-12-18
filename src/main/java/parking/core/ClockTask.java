package parking.core;

final class ClockTask implements Runnable {
    private final ParkingEngine engine;

    ClockTask(ParkingEngine engine) {
        this.engine = engine;
    }

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                Thread.sleep(1000);
                engine.tick();
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        }
    }
}
