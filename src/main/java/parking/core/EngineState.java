package parking.core;

import parking.api.*;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** One session. All calls are serialized by ParkingEngine's state lock. */
final class EngineState {
    private final String session;
    private final ParkingSlot[] slots;
    private final Map<String, ParkingSlot> byId = new TreeMap<>();
    private final Map<VehicleType, TreeSet<ParkingSlot>> available = new EnumMap<>(VehicleType.class);
    private final Map<String, Visit> active = new HashMap<>();
    // Only synthetic plates have a planned stay. A waiting vehicle has no entry time yet.
    private final Map<String, Integer> plannedStays = new HashMap<>();
    private final Queue<WaitingRequest> queue = new LinkedList<>();
    private final Set<String> waiting = new HashSet<>();
    private final EventBuffer<String> events = new EventBuffer<>();
    private long revenue;
    private long minute;

    EngineState() {
        session = "";
        slots = new ParkingSlot[0];
    }

    EngineState(Preset preset) {
        session = UUID.randomUUID().toString();
        addZone(VehicleType.BIKE, "B", preset.bikes());
        addZone(VehicleType.CAR, "C", preset.cars());
        addZone(VehicleType.EV, "E", preset.evs());
        slots = byId.values().toArray(ParkingSlot[]::new);
    }

    private void addZone(VehicleType type, String prefix, int count) {
        TreeSet<ParkingSlot> free = new TreeSet<>();
        for (int i = 1; i <= count; i++) {
            String id = String.format(Locale.ROOT, "%s%02d", prefix, i);
            ParkingSlot slot = new ParkingSlot(id, type);
            byId.put(id, slot);
            free.add(slot);
        }
        available.put(type, free);
    }

    String session() { return session; }
    void tick() { minute++; }
    void log(String message) { events.add("[" + minute + "] " + message); }

    boolean known(String plate) {
        return active.containsKey(plate) || waiting.contains(plate);
    }

    void clearQueue() {
        queue.clear();
        waiting.clear();
        plannedStays.clear();
    }

    // Sample by zone capacity. A zero-capacity zone cannot generate traffic.
    VehicleType randomZone() {
        return slots[ThreadLocalRandom.current().nextInt(slots.length)].type();
    }

    boolean acceptsTraffic(VehicleType type) {
        if (!available.get(type).isEmpty()) return true;
        // Throttle automatic demand when this zone is already backed up.
        int queued = 0;
        for (WaitingRequest request : queue) {
            if (request.vehicle().type() == type && ++queued >= 2) return false;
        }
        return true;
    }

    void arriveAutomatic(Vehicle vehicle, int stayMinutes, ParkingStore store) throws StoreException {
        Outcome outcome = arrive(vehicle, store);
        if (outcome.kind() == OutcomeKind.PARKED || outcome.kind() == OutcomeKind.WAITLISTED) {
            plannedStays.put(vehicle.getPlate(), stayMinutes);
        }
    }

    void departDue(ParkingStore store) {
        // Slot identities are stable even if a departure promotes a queued vehicle.
        for (ParkingSlot slot : slots) {
            Vehicle vehicle = slot.occupant();
            if (vehicle == null) continue;
            String plate = vehicle.getPlate();
            Integer stay = plannedStays.get(plate);
            if (stay == null || minute - active.get(plate).entryMinute() < stay) continue;
            try {
                depart(plate, store, true);
            } catch (StoreException error) {
                // Leave the visit and its schedule intact for a retry at the next tick.
                log("Auto departure failed for " + plate + " — " + error.getMessage());
            }
        }
    }

    static Outcome reject(String message) {
        return new Outcome(OutcomeKind.REJECTED, message, "", 0);
    }

    Outcome arrive(Vehicle vehicle, ParkingStore store) throws StoreException {
        if (known(vehicle.getPlate())) return reject("Plate is already parked or waiting.");
        var free = available.get(vehicle.type());
        // A previous promotion may have failed. Preserve that driver's place.
        boolean caughtUp = promote(vehicle.type(), store, free.size());
        if (!caughtUp || free.isEmpty()) {
            queue.add(new WaitingRequest(vehicle, minute));
            waiting.add(vehicle.getPlate());
            String message = vehicle.description() + " joined the queue.";
            log(message);
            return new Outcome(OutcomeKind.WAITLISTED, message, "", 0);
        }
        return park(vehicle, free.first(), store);
    }

    private Outcome park(Vehicle vehicle, ParkingSlot slot, ParkingStore store) throws StoreException {
        String plate = vehicle.getPlate();
        Visit visit = new Visit(UUID.randomUUID().toString(), session, plate, vehicle.type(),
                slot.id(), minute, null, null);
        store.insertVisit(visit);
        slot.assign(vehicle);
        available.get(vehicle.type()).remove(slot);
        active.put(plate, visit);
        String message = vehicle.description() + " parked in " + slot.id();
        log(message);
        return new Outcome(OutcomeKind.PARKED, message, slot.id(), 0);
    }

    Outcome depart(String plate, ParkingStore store) throws StoreException {
        return depart(plate, store, false);
    }

    private Outcome depart(String plate, ParkingStore store, boolean automatic) throws StoreException {
        Visit open = active.get(plate);
        if (open == null) return reject("No parked vehicle with that plate.");
        ParkingSlot slot = byId.get(open.slotId());
        Vehicle vehicle = slot.occupant();
        long duration = minute - open.entryMinute();
        // [U2 | Dynamic method dispatch] [U1 | Method overloading]
        long fee = duration == 0 ? vehicle.fee() : vehicle.fee(duration);
        long total = Math.addExact(revenue, fee);
        Visit closed = new Visit(open.id(), session, plate, open.type(), slot.id(),
                open.entryMinute(), minute, fee);
        store.closeVisit(closed);
        slot.release();
        active.remove(plate);
        plannedStays.remove(plate);
        available.get(slot.type()).add(slot);
        revenue = total;
        String message = plate + " departed after " + duration + " min from " + slot.id();
        log((automatic ? "Auto · " : "") + message + " (" + fee + " paise)");
        promote(slot.type(), store, 1);
        return new Outcome(OutcomeKind.DEPARTED, message, slot.id(), fee);
    }

    /** False means a store failure blocked the oldest compatible request. */
    // [U5 | Iterator removal from a typed queue]
    private boolean promote(VehicleType type, ParkingStore store, int limit) {
        Iterator<WaitingRequest> iterator = queue.iterator();
        while (limit > 0 && iterator.hasNext()) {
            WaitingRequest request = iterator.next();
            Vehicle next = request.vehicle();
            if (next.type() != type) continue;
            try {
                park(next, available.get(type).first(), store);
                iterator.remove();
                waiting.remove(next.getPlate());
                log(next.getPlate() + " admitted after " + (minute - request.minute()) + " min waiting");
            } catch (StoreException error) {
                log("Promotion failed for " + next.getPlate() + " — " + error.getMessage());
                return false;
            }
            limit--;
        }
        return true;
    }

    // [U1 | Primitive conversion] [U5 | Boxing and generics]
    Pair<Integer, Double> utilization() {
        Integer occupied = active.size();
        double percent = slots.length == 0 ? 0 : (double) occupied * 100 / slots.length;
        return new Pair<>(occupied, percent);
    }

    Snapshot snapshot(SessionState status, boolean auto, List<WorkerView> workers) {
        List<SlotView> map = new ArrayList<>(slots.length);
        for (ParkingSlot slot : slots) map.add(slot.view());
        List<String> plates = new ArrayList<>();
        Map<String, VehicleType> types = new HashMap<>();
        for (WaitingRequest request : queue) {
            Vehicle vehicle = request.vehicle();
            plates.add(vehicle.getPlate());
            types.put(vehicle.getPlate(), vehicle.type());
        }
        return new Snapshot(session, status, minute, auto, map, plates, revenue, workers,
                events.newestFirst(), types);
    }
}
