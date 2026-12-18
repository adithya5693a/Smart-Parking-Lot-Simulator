# Team contract v1.0

All three members review the [API](../src/main/java/parking/api) and ownership before merging the foundation. After approval, propose signature changes in an issue with rationale, affected methods, migration and tests. Obtain all three approvals before Member 3 revises the API and increments the version.

## Ownership

Java package ownership applies to both src/main/java and src/test/java. Each member owns their numbered docs/memberN directory. Put test doubles only in owned test packages.

| Member | Java under parking | Other files |
| --- | --- | --- |
| 1 | ui | src/main/resources/ui/ |
| 2 | data | src/main/resources/db/schema.sql |
| 3 | api, core, app/Main.java and app tests | pom.xml, .gitignore, README.md, docs/contract.md |

Only Main creates concrete modules. Initialize SqliteParkingStore(Path) off the Swing event thread. Pass it to ParkingEngine(ParkingStore) and then launch MainFrame(ParkingApi, HistoryAccess) on the event thread. Constructors for engine and storage perform no I/O and start no workers. Run commands and refreshes in background tasks.

## Shared behavior

- Demo Lot has 3 bike, 6 car and 2 EV spaces. Allocate the lowest matching ID, starting at B01, C01 or E01. Normalize trimmed plates to uppercase ASCII letters and digits, length 4–12. Reject duplicates across parked and waiting vehicles.
- Queue once when full. Save the visit before occupying a slot. Close the visit before release and revenue updates. Promote the earliest compatible request after departure. A failed promotion stays queued.
- Charge bikes, cars and EVs 100, 200 and 300 paise per minute respectively, minimum one minute. Use long arithmetic. Only completed visits contribute revenue.
- Start a new session at minute zero with automatic traffic off. Two gates and one clock run until stop. Advance one minute per second even during traffic pauses. Stop joins workers outside the state lock, discards waiting requests and preserves unfinished visits without charging.
- Keep the race experiment isolated. Expect two unsafe successes and one synchronized success. Never weaken live allocation.
- Use UUID strings for generated IDs and UTC ISO-8601 timestamps. Use empty strings for absent IDs, free plates and open session end times. Only open visits have null exit and fee. Return immutable snapshot lists and at most 100 newest-first events.
- Order sessions newest first, visits by entry minute then ID and presets by name then ID. Return empty lists for empty results. Unknown session lookups raise StoreException. Translate storage failures to ParkingException at the engine boundary.

## Integration

Each member runs tests and requests a teammate review. Coordinate conflicts with the file owner. Integrate data, core and UI, then review final Main wiring separately. Run Maven tests and the desktop demo from a clean clone. Verify promotion, a three-minute car fee of 600 paise, thread shutdown, persisted history, preset CRUD, export preview and storage failure handling.

## Waiting list extension for review (v1.2)

Snapshot.waitingPlates() preserves queue order and plate values. The new waitingTypes() map supplies the vehicle type for each queued plate from the same locked snapshot. The original constructor remains available for plate-only callers.
