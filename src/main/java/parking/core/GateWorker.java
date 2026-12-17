package parking.core;

// [U4 | Creating a named Thread]
final class GateWorker extends Thread {
    GateWorker(String name, GateTask task) {
        super(task, name);
        setPriority(Thread.NORM_PRIORITY);
    }
}
