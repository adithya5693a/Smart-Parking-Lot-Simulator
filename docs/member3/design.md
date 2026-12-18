# Simulation design

The engine links a single parking session to a storage interface. It accepts commands and produces immutable snapshots that can be rendered on another thread.

```mermaid
flowchart TD
    UI["M1 · Swing dashboard"] --> API["ParkingApi"]
    API --> E["ParkingEngine"]
    A["Gate A"] --> E
    B["Gate B"] --> E
    C["Clock"] --> E
    E --> S["EngineState"]
    S --> Slots["ParkingSlot array and free slots per type"]
    S --> Q["FIFO waiting requests and plate index"]
    S --> V["Open visits by plate"]
    E --> P["ParkingStore"]
    S --> P
    P --> F["FakeStore in tests"]
    P --> DB["M2 · SQLite adapter"]
    E --> R["RaceConditionLab · isolated local trials"]
```

## Session and locking

- The constructor only saves dependencies. A successful start creates a fresh UUID, persists the session and starts two gates and a clock. Each gate attempts arrivals at random intervals of 1.4 to 2.6 seconds while enabled. The clock advances one simulated minute each second. Gate prefixes GA and GB separate the sequences.
- Only start and stop take the lifecycle lock. If both locks are needed, lifecycle comes first. Workers use only the state lock. It covers clock changes, admission, departure, snapshots and corresponding visit writes. Snapshot readers may wait for a store operation, so Swing callers must use a background task.
- Stop enters STOPPING, turns off arrivals and discards the queue. It interrupts all workers and spends at most five seconds joining them outside the state lock. A failed close enters FAILED. Calling stop again retries cleanup. A stopped snapshot keeps the final map and revenue. Open visits have no exit time or fee.
- Each new session gets new thread objects. Tests can supply a package-private worker factory and advance the clock explicitly. Real worker tests also exercise the production constructor.

## Automatic traffic

Generated requests receive a planned stay of 4–12 minutes. The clock checks each occupied slot against the stored entry minute under the same lock as manual commands. A scheduled departure uses the normal close, fee and queue logic. A failed close keeps the visit and its schedule for the next tick. An early manual departure cancels the schedule. The engine never infers a vehicle’s origin from its plate. Pausing automatic traffic keeps the clock running and defers due departures until the first tick after resume.

## One arrival and departure

1. PlateValidator trims input and checks 4–12 ASCII letters or digits before uppercasing it. This prevents a non-ASCII letter expanding into allowed characters. Vehicle creates a Bike, Car or ElectricCar.
2. EngineState checks both the active map and waiting set. A TreeSet per type yields the lowest free ID. ParkingSlot compares only the stable ID, so assigning an occupant cannot break ordering.
3. A full zone queues a WaitingRequest without writing a visit. The queue preserves arrival order across types. Admission stores an open visit before changing occupancy.
4. On departure, the vehicle computes a long fee in paise. The store closes the visit first. Only then does the slot become available and the fee count as revenue.
5. An iterator selects the earliest compatible request. It removes the request only after admission succeeds. If the insert fails, the departure stays successful and the failed request stays queued. The next compatible arrival retries older requests before taking any free space. No background retry runs.

## Race lab

Each trial owns a new single-slot flag. The unsafe barrier forces both workers to finish reading before either writes. The safe method synchronizes the read and write together. Both trials use bounded waits, return a log and discard their flags. The lab has no reference to session state or storage.

## Integration handoff

Member 1 receives ParkingApi and HistoryAccess. Member 2 implements ParkingStore, including HistoryAccess. Main initializes SqliteParkingStore off the event dispatch thread, constructs ParkingEngine with that store and creates MainFrame on the event dispatch thread.
