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

## Integrated application

See [final verification](../verification.md) and the [integrated dashboard](../screens/dashboard.png). The sample preview above remains available as a separate fixture.
