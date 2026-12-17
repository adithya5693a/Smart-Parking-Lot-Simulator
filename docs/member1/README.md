# Smart Parking Lot Simulator — Member 1

## Open the preview

On Windows with JDK 17 or later, extract the project and double-click `docs/member1/Preview.cmd`. It compiles only the independent Swing screens and the sample launcher in a temporary folder. If your download includes the preview JAR, run `java -jar SmartParking-Preview.jar` from its folder instead. The project is a Java desktop application. It does not listen on a network port.

The **Sample data** header identifies the test version. It starts on a populated floor. Pause automatic traffic, submit a test plate, compare the two saved histories, edit presets or run the example race. To select a different layout, stop the current session first. Changes are temporary. Plate actions log requests on a fixed map. The clock, visits, fees and race results are illustrations. File operations report a missing storage module.

## Integration and handoff

The UI is on [feature/member-1-ui](https://github.com/adithya5693a/Smart-Parking-Lot-Simulator/tree/feature/member-1-ui). The starting commit on main contained no source files. Member 1 supplies the Swing screens and test fixtures. Member 3 owns the shared API, application entry point and Maven build.

1. Member 3 publishes the Java 17 Maven bootstrap with the exact classes on contract pages 4–5 and UTF-8 source encoding. Review and merge it into main first.
2. In a clean working copy, switch to the UI branch and bring in the approved setup. If there is a conflict outside the Member 1 directories, coordinate with the owner.

   ```powershell
   git clone --branch feature/member-1-ui https://github.com/adithya5693a/Smart-Parking-Lot-Simulator.git
   Set-Location Smart-Parking-Lot-Simulator
   git fetch origin
   git merge origin/main
   mvn clean test
   ```

3. Record the test results in the UI pull request. Wait for review before merging the UI.
4. Member 2 provides the initialized SQLite store and the CSV operations. Member 3 constructs the engine and calls `new MainFrame(api, history).setVisible(true)` on the Swing event dispatch thread. Run `mvn clean test` and `mvn exec:java` after integration.
5. Verify the checklist and replace the sample captures with actual integrated results before presenting them as simulation evidence.

## Desktop smoke run

In the project root, compile with JDK 17 or newer in PowerShell. A graphical desktop is required. Let the automated confirmation dialogs finish without interacting with them.

```powershell
$out = Join-Path $env:TEMP "parking-ui-smoke"
New-Item -ItemType Directory -Force $out | Out-Null
$ui = Get-ChildItem src/main/java/parking/ui/*.java | Where-Object Name -ne 'MainFrame.java'
javac --release 17 -encoding UTF-8 -d $out $ui.FullName src/test/java/parking/ui/Preview.java src/test/java/parking/ui/PreviewSmoke.java
java -cp $out parking.ui.PreviewSmoke
```

To update the sample screenshots, supply an existing destination folder as the last argument to PreviewSmoke. Existing PNG files of the same name will be replaced.

See [evidence.md](evidence.md) for viva notes and [checklist.md](checklist.md) for test coverage.
