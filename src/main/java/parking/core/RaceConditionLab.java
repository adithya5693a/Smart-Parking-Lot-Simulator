package parking.core;

import parking.api.ParkingException;
import parking.api.RaceResult;

import java.util.List;
import java.util.concurrent.*;

final class RaceConditionLab {
    private static final class Trial {
        private final CyclicBarrier bothRead = new CyclicBarrier(2);
        private boolean free = true;

        boolean unsafe() throws InterruptedException, BrokenBarrierException, TimeoutException {
            boolean sawFree = free;
            // Neither claimant can write until both have observed the same value.
            bothRead.await(2, TimeUnit.SECONDS);
            if (sawFree) free = false;
            return sawFree;
        }

        // [U4 | Atomic check and claim]
        synchronized boolean safe() {
            if (!free) return false;
            free = false;
            return true;
        }
    }

    static RaceResult run() throws ParkingException {
        int unsafe = compete(false);
        int safe = compete(true);
        return new RaceResult(unsafe, safe, List.of(
                "Unsafe claims = " + unsafe + ". Both gates read free before either wrote.",
                "Synchronized claims = " + safe + ". The second gate saw the occupied slot."));
    }

    private static int compete(boolean safe) throws ParkingException {
        Trial trial = new Trial();
        Callable<Boolean> claim = safe ? trial::safe : trial::unsafe;
        FutureTask<Boolean> first = new FutureTask<>(claim);
        FutureTask<Boolean> second = new FutureTask<>(claim);
        Thread a = new Thread(first, "Race-A");
        Thread b = new Thread(second, "Race-B");
        try {
            a.start();
            b.start();
            a.join(3000);
            b.join(3000);
            if (a.isAlive() || b.isAlive()) throw new ParkingException("Race timed out");
            return (first.get() ? 1 : 0) + (second.get() ? 1 : 0);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new ParkingException("Race interrupted", interrupted);
        } catch (ExecutionException | RuntimeException error) {
            throw new ParkingException("Race failed", error);
        } finally {
            cancelAndJoin(a);
            cancelAndJoin(b);
        }
    }

    private static void cancelAndJoin(Thread thread) {
        if (!thread.isAlive()) return;
        thread.interrupt();
        boolean interrupted = Thread.interrupted();
        try {
            thread.join(1000);
        } catch (InterruptedException signal) {
            interrupted = true;
        } finally {
            if (interrupted) Thread.currentThread().interrupt();
        }
    }
}
