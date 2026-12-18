# Integrated acceptance results

The team build was tested on Apple Silicon macOS using JDK 17, Maven 3.10.2 and SQLite JDBC 3.45.3.0. The original feature branches remain separate in Git history. Main initializes storage on the launcher thread and opens MainFrame on the Swing event dispatch thread.

## Automated suite

Run `mvn clean package`. The integrated run passed **58 tests** with zero errors, failures or skips. Maven writes its detailed results under `target/surefire-reports`.

| Area | Passed | Checks |
| --- | ---: | --- |
| Shared API and command line | 8 | Immutable snapshots, outcomes, exception causes, validation, help, paths |
| Engine and vehicle rules | 20 | Allocation, minimum fees, queue fairness, thread shutdown, lifecycle, repeated races |
| SQLite and CSV | 10 | Initialization, CRUD, unique constraints, rollback, reopen, UTF-8 and file size limits |
| Swing mapping and controls | 11 | Preset preview,  Formatting, gate requests, validation and dashboard responses |
| Integrated modules | 4 | Mixed queue,  Real engine, SQLite writes and rollback, Swing adapter, receipts, stored visits and CSV |
| Automatic traffic | 5 | Queued stays, retry, pause, early departure, 500-minute EV-only simulation |
| **Total** | **58** | **All passed** |

The two original preset test failures arose before the store was called. ScreenData.Choice.parse trims the input. Preset rejects malformed names or capacities at construction. Store operations reject missing drafts and updates without an ID. IntegratedDeskTest verifies that a padded name entered in the form survives a save and reload in trimmed form.

IntegratedStoreTest verifies a three-minute car visit costs 600 paise and advances the queue. It also installs temporary rejecting SQLite triggers in a test database to confirm failed writes cannot change occupancy or revenue. ParkingEngineTest submits 80 requests for 40 plates to one slot. One parks, 39 wait and 40 duplicates are rejected.

## Automatic payment verification

Version 1.1 was exercised in a fresh desktop session with no manual arrivals. EV GA000002 occupied E01 from minute 3 to minute 8. The [event log and dashboard](screens/automatic.png) showed ₹15.00. The closed SQLite visit contained 1,500 paise. The desktop test checks for automatic payment and positive revenue independently of the randomized plate, rate and duration.

## Desktop acceptance

Run on a graphical desktop after packaging. The optional final directory receives screenshots.

```sh
java -cp "target/SmartParking.jar:target/test-classes" parking.ui.DesktopSmoke target/screens
```

On Windows use a semicolon between the JAR and test classes on the classpath. The run opens and closes its own Swing windows and uses a temporary database.

The desktop run passed manual arrivals, EV queue promotion, departure, both automatic gates, pause, the race lab, stop, preset creation and editing, reopening saved history, deleting a preset, restarting and closing an active session. It checks for remaining displayable windows or engine workers. The expected history count excludes automatic arrivals still waiting. Screenshots in [screens](screens/) came from this integrated run.

CSV export and preview were exercised through the live adapter and SQLite tests. The platform file chooser was not automated. Native app startup, loading Demo Lot and quitting were verified separately on macOS. Other operating systems were not tested.
