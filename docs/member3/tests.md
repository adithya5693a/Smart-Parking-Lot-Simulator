# Core verification before integration

See [integrated results](../verification.md) for the completed application.

Local clean run with OpenJDK 17 and Maven 3.10.2 on macOS. The command `mvn -o -B -ntp clean test` used cached dependencies. Use `mvn clean test` on a new machine.

| JUnit class | Passed | Evidence |
| --- | ---: | --- |
| ContractTest | 5 | Immutable lists, preset limits, open visits, outcome fees and exception causes |
| VehicleTest | 3 | Pricing, long durations, invalid plates and stable slot identity |
| EngineStateTest | 4 | Lowest matching ID, queue fairness, recovery after failed promotion and bounded audit |
| ParkingEngineTest | 11 | Lifecycle, storage failures, snapshots, gate behavior, concurrency and isolated races |
| LifecycleTest | 2 | Interrupted stop with overlapping restart, demo layout and distinct gate prefixes |
| MainTest | 3 | Help, default and alternate paths, invalid arguments |
| **Total** | **28** | **0 failed, 0 errors, 0 skipped** |

## Checks to reproduce

- `ParkingEngineTest.concurrentArrivalsHaveOneWinner` releases 80 tasks on eight pool threads for 40 distinct plates and a single car slot. The observed counts are 1 parked, 39 waiting, 40 duplicates rejected. The fake store sees one insert.
- `ParkingEngineTest.repeatedRaceIsIsolated` performs 30 pairs of trials and checks two unsafe claims and one synchronized claim every time. It checks that the active visit and events remain unchanged.
- `LifecycleTest.closingSessionIsReadableAndNewStartWaitsForShutdown` pauses a test worker during shutdown. A snapshot can read STOPPING while a new start waits. The caller's interrupted status is restored.
- `EngineStateTest.failedPromotionLeavesCompletedDepartureAndPreservesQueueOrder` injects a failed queue admission, verifies the recorded fee and then admits the retained driver ahead of a newcomer.

## Boundaries

The automated core tests exercise both real worker threads and a deterministic worker factory. FakeStore simulates atomic writes and explicit failures. These tests do not verify JDBC transactions, persistence across launches, Swing responsiveness or export. The integrated checks are recorded separately.
