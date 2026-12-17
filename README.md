# Smart Parking Lot Simulator

A Java desktop project for simulating two entry gates, separate bike, car and EV zones, waiting lists and timed parking fees.

**Current milestone** — Shared Java API, Maven build and contract tests. The entry point prints a status message. The simulation, Swing dashboard and SQLite adapter come after team review.

## Check the build

Use JDK 17 and Maven 3.9+. On Apple Silicon with Homebrew, select Java 17 for this terminal if needed.

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
```

```sh
git clone https://github.com/adithya5693a/Smart-Parking-Lot-Simulator.git
cd Smart-Parking-Lot-Simulator
# During review only, switch to the proposed foundation
git switch codex/member-3-bootstrap
mvn -version
mvn clean test
mvn exec:java
```

After the foundation merges, skip the review branch command. Start each feature from an updated main.

| Member | Branch | First task |
| --- | --- | --- |
| 1 | `feature/member-1-ui` | Build MainFrame against test doubles for ParkingApi and HistoryAccess |
| 2 | `feature/member-2-data` | Implement ParkingStore with SQLite and test on temporary databases |
| 3 | `feature/member-3-core` | Test ParkingEngine against a fake ParkingStore before enabling traffic |

Read the [team contract](docs/contract.md) before coding. Open pull requests with test results and changed paths. Keep private information, database files and exports out of Git.
