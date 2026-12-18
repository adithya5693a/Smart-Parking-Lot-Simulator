package parking.core;

import parking.api.*;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ThreadLocalRandom;

import static parking.api.SessionState.*;

/** Thread-safe simulation. Only start and stop take lifecycle, always before lock. */
public final class ParkingEngine implements ParkingApi {
    @FunctionalInterface
    interface Workers {
        List<Thread> create(ParkingEngine engine);
    }

    private final Object lifecycle = new Object();
    private final Object lock = new Object();
    private final ParkingStore store;
    private final Workers factory;
    private EngineState lot = new EngineState();
    private SessionState status = IDLE;
    private List<Thread> workers = List.of();
    private boolean automatic;

    public ParkingEngine(ParkingStore store) {
        this(store, ParkingEngine::newWorkers);
    }

    ParkingEngine(ParkingStore store, Workers factory) {
        this.store = Objects.requireNonNull(store);
        this.factory = Objects.requireNonNull(factory);
    }

    private static List<Thread> newWorkers(ParkingEngine engine) {
        Thread clock = new Thread(new ClockTask(engine), "Clock");
        clock.setPriority(Thread.NORM_PRIORITY + 1);
        return List.of(new GateWorker("Gate-A", new GateTask(engine, "GA")),
                new GateWorker("Gate-B", new GateTask(engine, "GB")), clock);
    }

    @Override
    public void start(Preset preset) throws ParkingException {
        synchronized (lifecycle) {
            synchronized (lock) {
                if (status != IDLE && status != STOPPED) throw new ParkingException("Session already active");
            }
            // Preset is final and its constructor enforces name and capacity limits.
            if (preset == null) throw new ParkingException("Choose a preset");
            EngineState fresh = new EngineState(preset);
            List<Thread> created;
            try {
                created = List.copyOf(factory.create(this));
                for (Thread worker : created) {
                    worker.setUncaughtExceptionHandler((thread, error) -> {
                        synchronized (lock) {
                            lot.log(thread.getName() + " failed — " + error);
                        }
                    });
                }
                store.beginSession(fresh.session(), preset);
            } catch (StoreException | RuntimeException error) {
                throw new ParkingException("Cannot start session", error);
            }
            ParkingException failure;
            synchronized (lock) {
                lot = fresh;
                workers = created;
                automatic = false;
                try {
                    for (Thread worker : workers) worker.start();
                    status = RUNNING;
                    lot.log("Started " + preset.name());
                    return;
                } catch (RuntimeException error) {
                    status = STOPPING;
                    failure = new ParkingException("Cannot start workers", error);
                }
            }
            try {
                finish();
            } catch (ParkingException cleanup) {
                failure.addSuppressed(cleanup);
            }
            throw failure;
        }
    }

    @Override
    public void stop() throws ParkingException {
        synchronized (lifecycle) {
            synchronized (lock) {
                if (status == IDLE || status == STOPPED) return;
                status = STOPPING;
                automatic = false;
                lot.clearQueue();
            }
            finish();
        }
    }

    // [U4 | Bounded join outside the state lock]
    private void finish() throws ParkingException {
        for (Thread worker : workers) worker.interrupt();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        boolean interrupted = false;
        try {
            for (Thread worker : workers) {
                while (worker.isAlive()) {
                    long remaining = deadline - System.nanoTime();
                    if (remaining <= 0) {
                        synchronized (lock) {
                            status = FAILED;
                            String message = "Timed out stopping " + worker.getName();
                            lot.log(message);
                            throw new ParkingException(message);
                        }
                    }
                    try {
                        TimeUnit.NANOSECONDS.timedJoin(worker, remaining);
                    } catch (InterruptedException signal) {
                        interrupted = true;
                    }
                }
            }
            store.finishSession(lot.session());
            synchronized (lock) {
                status = STOPPED;
                var use = lot.utilization();
                lot.log(String.format(Locale.ROOT, "Stopped with %d occupied (%.1f%%)", use.key(), use.value()));
            }
        } catch (StoreException error) {
            synchronized (lock) {
                status = FAILED;
                throw failure("Session close failed", error);
            }
        } finally {
            if (interrupted) Thread.currentThread().interrupt();
        }
    }

    private ParkingException failure(String action, StoreException cause) {
        String message = action + " — " + cause.getMessage();
        lot.log(message);
        return new ParkingException(message, cause);
    }

    private void requireRunning() throws ParkingException {
        if (status != RUNNING) throw new ParkingException("Start a session first");
    }

    @Override
    public void setAuto(boolean enabled) throws ParkingException {
        synchronized (lock) {
            requireRunning();
            automatic = enabled;
            lot.log(enabled ? "Automatic traffic enabled" : "Automatic traffic paused");
        }
    }

    @Override
    public Outcome arrive(String plate, VehicleType type) throws ParkingException {
        synchronized (lock) {
            requireRunning();
            if (type == null) return EngineState.reject("Select a vehicle type.");
            try {
                return lot.arrive(Vehicle.create(plate, type), store);
            } catch (InvalidPlateException invalid) {
                return EngineState.reject(invalid.getMessage());
            } catch (StoreException error) {
                throw failure("Arrival failed", error);
            }
        }
    }

    @Override
    public Outcome depart(String plate) throws ParkingException {
        synchronized (lock) {
            requireRunning();
            try {
                return lot.depart(PlateValidator.normalize(plate), store);
            } catch (InvalidPlateException invalid) {
                return EngineState.reject(invalid.getMessage());
            } catch (StoreException error) {
                throw failure("Departure failed", error);
            }
        }
    }

    void tick() {
        synchronized (lock) {
            if (status != RUNNING) return;
            lot.tick();
            if (automatic) lot.departDue(store);
        }
    }

    // [U4 | Synchronization] Pause and synthetic admission have one ordering.
    long generate(String prefix, long sequence) {
        synchronized (lock) {
            if (status != RUNNING || !automatic) return sequence;
            VehicleType type = lot.randomZone();
            if (!lot.acceptsTraffic(type)) return sequence;
            String plate;
            do {
                plate = prefix + String.format(Locale.ROOT, "%06d", ++sequence);
            } while (lot.known(plate));
            try {
                int stay = ThreadLocalRandom.current().nextInt(4, 13);
                lot.arriveAutomatic(Vehicle.create(plate, type), stay, store);
            } catch (StoreException | InvalidPlateException error) {
                lot.log(prefix + " arrival failed — " + error.getMessage());
            }
            return sequence;
        }
    }

    @Override
    public Snapshot snapshot() {
        synchronized (lock) {
            var traffic = trafficStatus();
            return lot.snapshot(status, traffic.key(), traffic.value());
        }
    }

    // [U5 | Boolean boxing and unboxing at the snapshot boundary]
    private Pair<Boolean, List<WorkerView>> trafficStatus() {
        List<WorkerView> views = workers.stream()
                .map(w -> new WorkerView(w.getName(), w.isAlive(), w.getPriority())).toList();
        return new Pair<>(automatic, views);
    }

    @Override
    public RaceResult runRaceDemo() throws ParkingException {
        return RaceConditionLab.run();
    }
}
