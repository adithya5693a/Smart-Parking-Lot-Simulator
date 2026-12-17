# Member 1 — test record

## Verified on OpenJDK 17

Nine JUnit Jupiter 5.10.2 tests passed using the JUnit Platform console. UiFormatsTest covers monetary formatting, plates, labels, duration, utilization and capacity validation. ViewMappingTest covers occupancy, session state, dashboard values, plate errors and read-only visit rows.

The automated PreviewSmoke run passed on a virtual desktop. It opened the Swing window, toggled automatic traffic, rejected a short plate, submitted both gate actions, changed history sessions, created, updated and deleted a sample preset, displayed the race example, confirmed stop and started a 60-space layout.

These are captures from the running sample UI.

[Dashboard](dashboard.png) · [History](history.png) · [Presets](presets.png) · [Race lab](race-lab.png)

## Manual preview checklist

- [ ] Open at 1200 × 760. Resize and check that every action stays reachable.
- [ ] Confirm 7 of 11 spaces occupied, 64% use, 2 waiting and three visible worker rows.
- [ ] Pause and resume auto. Enter AB-1 to see validation, then ka01ab1234 to see an uppercase sample request.
- [ ] Select both history rows in turn. Check that unfinished visits show no fee.
- [ ] Try a blank preset name, a non-integer capacity and 61 spaces. Verify errors without losing the form.
- [ ] Cancel preset deletion. Stop the sample session, choose Campus East and start. Scroll to the final EV space.
- [ ] Run the sample race twice. Confirm the log identifies it as a sample. Cancel closing once, then confirm.

## Pending integration checks

MainFrame.java and MainFrameTest.java require Member 3's shared API. Neither was compiled or run against that API in the empty repository. No integrated Maven run, database operation or actual race is claimed.

- [ ] Run mvn clean test including MainFrameTest with its local ParkingApi and HistoryAccess fakes. Start the integrated application with mvn exec:java.
- [ ] Start from idle, check all three zones and lowest-ID allocation. Reject duplicate active and waiting plates. Fill a zone, queue two and verify the first compatible plate advances after a departure.
- [ ] Verify a car parked from minute 0 to 3 displays ₹6.00, and an immediate departure shows 0 elapsed minutes with a one-minute minimum charge.
- [ ] Confirm pausing traffic leaves the clock and manual actions working. Ensure the lab reports two unsafe and one synchronized success without changing live occupancy.
- [ ] Delay the store and verify responsive resizing and disabled conflicting controls. Simulate failure, check status and unchanged occupancy. Fail stop, confirm the window stays open, then retry.
- [ ] Stop, restart and reopen. Confirm unfinished records remain distinguishable and excluded from revenue. Verify preset CRUD persists across restarts.
- [ ] Export CSV, cancel an overwrite and confirm the original survives. Preview UTF-8 output. Check invalid and oversized files produce friendly errors.
- [ ] Confirm close stops workers, then save fresh integrated screenshots and record PR review.
