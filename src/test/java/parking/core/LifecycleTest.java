package parking.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import parking.api.*;

import java.util.List;
import java.util.concurrent.*;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.*;
import static parking.api.SessionState.*;

@Timeout(12)
class LifecycleTest {
    private final Preset preset = new Preset("", "Single", 0, 1, 0);

    @Test
    void closingSessionIsReadableAndNewStartWaitsForShutdown() throws Exception {
        FakeStore store = new FakeStore();
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch stopping = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        ParkingEngine engine = new ParkingEngine(store, ignored -> List.of(new Thread(() -> {
            started.countDown();
            try {
                release.await();
            } catch (InterruptedException stop) {
                stopping.countDown();
                try {
                    release.await(4, SECONDS);
                } catch (InterruptedException again) {
                    Thread.currentThread().interrupt();
                }
            }
        })));
        ExecutorService calls = Executors.newFixedThreadPool(2);
        try {
            engine.start(preset);
            assertTrue(started.await(2, SECONDS));
            String firstId = engine.snapshot().sessionId();
            engine.setAuto(true);
            Future<Boolean> stop = calls.submit(() -> {
                Thread.currentThread().interrupt();
                engine.stop();
                return Thread.currentThread().isInterrupted();
            });
            assertTrue(stopping.await(2, SECONDS));
            Snapshot closing = calls.submit(engine::snapshot).get(2, SECONDS);
            assertEquals(STOPPING, closing.state());
            assertFalse(closing.autoEnabled());
            assertThrows(ParkingException.class, () -> engine.arrive("TEST", VehicleType.CAR));
            CountDownLatch requested = new CountDownLatch(1);
            Future<?> restart = calls.submit(() -> {
                requested.countDown();
                engine.start(preset);
                return null;
            });
            assertTrue(requested.await(2, SECONDS));
            assertFalse(restart.isDone());
            release.countDown();
            assertTrue(stop.get(2, SECONDS), "Stop should restore the caller's interrupt flag");
            restart.get(2, SECONDS);
            assertEquals(RUNNING, engine.snapshot().state());
            assertNotEquals(firstId, engine.snapshot().sessionId());
            assertEquals(1, store.finishes);
        } finally {
            release.countDown();
            calls.shutdownNow();
            calls.awaitTermination(2, SECONDS);
            engine.stop();
        }
    }

    @Test
    void demoPresetHasElevenSlotsAndIndependentGatePrefixes() throws Exception {
        ParkingEngine engine = new ParkingEngine(new FakeStore(), ignored -> List.of());
        engine.start(new Preset("default", "Demo Lot", 3, 6, 2));
        try {
            assertEquals(List.of("B01", "B02", "B03", "C01", "C02", "C03", "C04", "C05", "C06", "E01", "E02"),
                    engine.snapshot().slots().stream().map(SlotView::id).toList());
            engine.setAuto(true);
            new GateTask(engine, "GA").attempt(VehicleType.CAR);
            new GateTask(engine, "GB").attempt(VehicleType.CAR);
            assertEquals(List.of("GA000001", "GB000001"), engine.snapshot().slots().stream()
                    .map(SlotView::plate).filter(p -> !p.isEmpty()).toList());
        } finally {
            engine.stop();
        }
    }
}
