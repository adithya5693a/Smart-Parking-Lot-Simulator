# Member 2: schema and query examples

The SQLite schema is in `member2/src/main/resources/db/schema.sql`. `SqliteParkingStore.initialize()` applies it idempotently and seeds `Demo Lot` only when the database has no application tables.

## Tables

- `presets` stores editable capacity presets. Capacity checks enforce 0–30 per vehicle category and 1–60 overall.
- `sessions` stores the selected preset name and capacities by value, plus ISO-8601 UTC start/end timestamps and `OPEN`/`CLOSED` status. Presets are deliberately not foreign-keyed so deleting a preset preserves history.
- `visits` stores a parked vehicle. Open visits have both `exit_minute` and `fee_paise` set to `NULL`; completed visits have both values set.

The partial unique indexes `uq_open_slot` and `uq_open_plate` prevent two open visits from claiming the same slot or plate inside one session.

## Query examples

```sql
-- Presets in the order required by HistoryAccess
SELECT id, name, bikes, cars, evs
FROM presets
ORDER BY name ASC, id ASC;

-- Newest sessions first
SELECT id, preset_name, started_at, ended_at, status
FROM sessions
ORDER BY started_at DESC, id DESC;

-- Visit history in stable display order
SELECT id, session_id, plate, vehicle_type, slot_id,
       entry_minute, exit_minute, fee_paise
FROM visits
WHERE session_id = ?
ORDER BY entry_minute ASC, id ASC;

-- A visit can close only when every identity field still matches
UPDATE visits
SET exit_minute = ?, fee_paise = ?
WHERE id = ? AND session_id = ? AND plate = ? AND vehicle_type = ?
  AND slot_id = ? AND entry_minute = ?
  AND exit_minute IS NULL AND fee_paise IS NULL;
```

Every value in application queries is supplied with a `PreparedStatement`. Store mutations run in transactions; a failed mutation rolls back and becomes a `StoreException` with the original cause attached.
