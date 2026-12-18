# Smart Parking Lot Simulator

Run a parking facility with two gates, a live floor map, a waiting queue with zone matching and a simulated clock. The Java desktop application uses Swing and a local SQLite file. No database server or browser is needed.

![A running session with five occupied spaces and one waiting EV](docs/screens/dashboard.png)

## Open the application

With the packaged JAR and Java 17 or later, run `java -jar SmartParking.jar` from a writable folder. For a source checkout, use a JDK 17 installation and Maven 3.9 or later.

```sh
mvn -version
mvn clean package
java -jar target/SmartParking.jar
```

If Maven reports Java 8 on an Apple Silicon Mac with Homebrew JDK 17, select Java 17 in the terminal first.

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
```

You can also run `mvn compile exec:java`. The first build downloads dependencies. The packaged JAR contains the JDBC driver and schema.

## Try it in two minutes

1. Select **Demo Lot** and **Start session**. One second advances one simulated minute.
2. Choose EV, enter `KA01EV1001`, and click **Arrive**. Repeat with `KA01EV1002` and `KA01EV1003`. The third vehicle waits because both EV spaces are occupied. The waiting list shows each full plate followed by its vehicle type.
3. Enter `KA01EV1001` and click **Depart**. The receipt shows elapsed time and fee. The waiting EV takes E01.
4. Select **Resume auto**. Both gates generate traffic. After 4–12 simulated minutes parked, generated vehicles leave, pay the simulated fee and free their space. **Pause auto** suspends automatic arrivals and departures while the clock keeps running. Overdue vehicles pay for the full parked time when traffic resumes. Manually entered vehicles stay until you select **Depart**.
5. Open **Race lab** and select **Run trial**. Two unsafe claims and one synchronized claim appear. The experiment cannot alter the parking lot.
6. Stop the session and open **History**. Unfinished visits have no fee. Export to a new CSV filename and select **Preview file**. Existing files are protected. Previews accept UTF-8 files up to 1 MiB.
7. Under **Presets**, create or edit a capacity plan for the next session. Deleting a preset preserves earlier history.

Rates are illustrative. Bikes cost ₹1, cars ₹2 and EVs ₹3 per simulated minute with a one-minute minimum. Waiting time is free.

## Automatic traffic in version 1.1

Gate timing varies independently. Larger zones attract more vehicles, and disabled zones receive none. When a full zone has two waiting vehicles, the simulator holds off on additional automatic requests for that zone. Drivers who are waiting start their stay only on admission. The dashboard records each automatic payment in Recent events. History keeps each closed visit and its fee.

[View the automatic payment example](docs/screens/automatic.png)

## Storage

The JAR and Maven launcher use `data/parking.db` relative to the working directory. Choose another database with `java -jar target/SmartParking.jar --db data/demo.db`. The standalone macOS app uses `~/Library/Application Support/Smart Parking/data/parking.db`. Keep the same database path to see the same history. On a new database Demo Lot is seeded once. Each start opens a new session. Waiting requests are in memory.

## Verification and presentation

- [Test results and desktop acceptance procedure](docs/verification.md)
- [Design diagram](docs/member3/design.md) and [database schema notes](docs/member2/schema-and-queries.md)
- [Team demo and viva guide](docs/member3/demo.md)
- Syllabus evidence for [Swing](docs/member1/evidence.md), [storage](docs/member2/evidence.md) and [core](docs/member3/evidence.md)
- Integrated screens for [history](docs/screens/history.png), [presets](docs/screens/presets.png) and [race lab](docs/screens/race.png)

The fixtures under src/test are for verification. Launch the main JAR to use the real database and workers.
