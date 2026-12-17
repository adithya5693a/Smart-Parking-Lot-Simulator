# Smart Parking Lot Simulator

A Java desktop project for simulating two entry gates, separate bike, car and EV zones, waiting lists and timed parking fees.

**Core milestone** — The engine and race lab run against an in-memory test store. The main entry point validates arguments and reports the selected path. Swing and SQLite integration are pending.

## Check the build

Use JDK 17 and Maven 3.9+. On Apple Silicon with Homebrew, select Java 17 for this terminal if needed.

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
```

```sh
# Run from the repository root on the core branch
mvn -version
mvn clean test
mvn exec:java
```

## Rehearse the core

From this branch after the tests compile, run the demo on macOS or Linux.

```sh
java -cp target/classes:target/test-classes parking.core.CoreDemo
```

On Windows use `java -cp "target/classes;target/test-classes" parking.core.CoreDemo`. The test store keeps all data in memory.

See [design and module boundaries](docs/member3/design.md), [tests](docs/member3/tests.md), [demo and viva](docs/member3/demo.md) and [syllabus evidence](docs/member3/evidence.md).

## Team workflow

Start each feature from an updated main after foundation approval.

| Member | Branch | First task |
| --- | --- | --- |
| 1 | `feature/member-1-ui` | Build MainFrame against test doubles for ParkingApi and HistoryAccess |
| 2 | `feature/member-2-data` | Implement ParkingStore with SQLite and test on temporary databases |
| 3 | `feature/member-3-core` | Test ParkingEngine against a fake ParkingStore before enabling traffic |

Read the [team contract](docs/contract.md) before coding. Open pull requests with test results and changed paths. Keep private information, database files and exports out of Git.
