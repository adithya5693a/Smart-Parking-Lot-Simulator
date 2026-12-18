package parking.core;

import parking.api.*;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CountDownLatch;

/** Tests only. Fail before a mutation, just as the atomic store contract requires. */
final class FakeStore implements ParkingStore {
    final Map<String, Visit> visits = new LinkedHashMap<>();
    final Set<String> sessions = new HashSet<>();
    final CountDownLatch inserted = new CountDownLatch(1);
    volatile String fail = "";
    int finishes;

    private void check(String operation) throws StoreException {
        if (operation.equals(fail)) throw new StoreException("Injected " + operation + " failure");
    }

    public void beginSession(String id, Preset preset) throws StoreException {
        check("begin");
        if (!sessions.add(id)) throw new StoreException("Session reused");
    }

    public void insertVisit(Visit visit) throws StoreException {
        check("insert");
        if (!sessions.contains(visit.sessionId())) throw new StoreException("Missing session");
        for (Visit v : visits.values()) {
            if (v.exitMinute() == null && v.sessionId().equals(visit.sessionId())
                    && (v.slotId().equals(visit.slotId()) || v.plate().equals(visit.plate()))) {
                throw new AssertionError("Duplicate live allocation");
            }
        }
        visits.put(visit.id(), visit);
        inserted.countDown();
    }

    public void closeVisit(Visit visit) throws StoreException {
        check("close");
        if (!visits.containsKey(visit.id())) throw new StoreException("Missing visit");
        visits.put(visit.id(), visit);
    }

    public void finishSession(String id) throws StoreException {
        check("finish");
        sessions.remove(id);
        finishes++;
    }

    public void initialize() { throw new AssertionError(); }
    public List<SessionInfo> listSessions() { throw new AssertionError(); }
    public List<Visit> listVisits(String id) { throw new AssertionError(); }
    public List<Preset> listPresets() { throw new AssertionError(); }
    public Preset createPreset(Preset p) { throw new AssertionError(); }
    public void updatePreset(Preset p) { throw new AssertionError(); }
    public void deletePreset(String id) { throw new AssertionError(); }
    public void exportVisits(String id, Path file) { throw new AssertionError(); }
    public List<String> previewExport(Path file) { throw new AssertionError(); }
}
