# Member 1 — Java viva notes

## How a click reaches the simulator

An arrival button listener reads the plate and type on the Swing event dispatch thread (EDT). ParkingDesk disables conflicting controls, then a SwingWorker calls the injected ParkingApi through MainFrame.LiveDesk. When the worker finishes, Swing invokes done on the EDT. The UI displays the outcome and requests a fresh snapshot. The engine decides whether the vehicle parks, waits or is rejected.

The application only needs the two contracts passed to MainFrame. The panels display data without knowing how the engine chooses a slot or where SQLite stores a visit. The preview uses the same panels with fixed example responses.

| Unit | Class and method | What to explain | Verification |
| --- | --- | --- | --- |
| U2 | MainFrame.java, LiveDesk constructor and fetchBoard | Interface references isolate the Swing layer from concrete engine and storage classes. LiveDesk and SampleDesk override the same display hooks. | MainFrameTest after bootstrap, PreviewSmoke for the sample implementation |
| U3 | UiFormats.java, capacity and GatePanel.java, inputPlate | A malformed integer raises NumberFormatException. The UI translates it to a useful validation message. The plate check screens out non-ASCII input before conversion to upper case. | UiFormatsTest and ViewMappingTest |
| U3 | ScreenData.java, Choice.parse and Space.occupied | Trim and check the name, validate zone totals, and use the empty string to identify a free space. | UiFormatsTest and ViewMappingTest |
| U4 | ParkingDesk.java, poll, runTask and worker | A 500 ms timer skips pending work. The background job runs outside the EDT. The done callback renders results and restores controls, including after errors. | PreviewSmoke, then the slow-store checklist |
| U5 | MainFrame.java, LiveDesk constructor and submitGate | VehicleType.values supplies the dropdown, ordinal gives display order and valueOf resolves the selected name. Ordinals never enter storage. | MainFrameTest after bootstrap |
| U5 | ParkingDesk.java, worker | The same generic method accepts a Callable and a matching Consumer, preserving result types without casts to a common result object. | PreviewSmoke exercises different result types |

## Map and screen responsibilities

- MainFrame connects the two team interfaces to the GUI. ParkingDesk handles navigation, shutdown, background tasks and status messages.
- DashboardPanel renders snapshot totals, worker status and recent events. LotMapPanel paints six spaces per row and scrolls large layouts. Slot IDs, plate labels and free labels reinforce the colors.
- GatePanel collects manual requests and shows queue order. The engine retains authority over duplicate plates and allocation.
- HistoryPanel displays non-editable visits and file previews. Unfinished visits have no charge. A departure receipt uses the returned fee and the latest matching completed visit for duration. If history fails, the receipt still shows the charge.
- PresetPanel edits capacities by ID so duplicate names remain distinct. RaceLabPanel shows both trial results and the supplied log.
- UiFormats converts integer paise to decimal rupees without floating-point rounding. ScreenData holds presentation values. Style centralizes fonts, colors and common Swing components.

## Demonstration

Start the demo preset and park a car. Show the plate and occupied count, then pause automatic arrivals and explain why time continues. Open the race lab, explain the two outcomes and return to the unchanged live lot. Depart the car and show its fee. In history, compare completed and unfinished visits. Finish by exporting and previewing the CSV and demonstrating preset CRUD. Use the integrated application for real results.
