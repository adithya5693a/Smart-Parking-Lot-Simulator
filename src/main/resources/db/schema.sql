CREATE TABLE IF NOT EXISTS presets (
    id TEXT PRIMARY KEY NOT NULL,
    name TEXT NOT NULL,
    bikes INTEGER NOT NULL CHECK (bikes BETWEEN 0 AND 30),
    cars INTEGER NOT NULL CHECK (cars BETWEEN 0 AND 30),
    evs INTEGER NOT NULL CHECK (evs BETWEEN 0 AND 30),
    CHECK (bikes + cars + evs BETWEEN 1 AND 60)
);

CREATE TABLE IF NOT EXISTS sessions (
    id TEXT PRIMARY KEY NOT NULL,
    preset_name TEXT NOT NULL,
    bikes INTEGER NOT NULL,
    cars INTEGER NOT NULL,
    evs INTEGER NOT NULL,
    started_at TEXT NOT NULL,
    ended_at TEXT,
    status TEXT NOT NULL CHECK (status IN ('OPEN', 'CLOSED'))
);

CREATE TABLE IF NOT EXISTS visits (
    id TEXT PRIMARY KEY NOT NULL,
    session_id TEXT NOT NULL REFERENCES sessions(id),
    plate TEXT NOT NULL,
    vehicle_type TEXT NOT NULL CHECK (vehicle_type IN ('BIKE', 'CAR', 'EV')),
    slot_id TEXT NOT NULL,
    entry_minute INTEGER NOT NULL CHECK (entry_minute >= 0),
    exit_minute INTEGER,
    fee_paise INTEGER,
    CHECK (
        (exit_minute IS NULL AND fee_paise IS NULL)
        OR (exit_minute IS NOT NULL AND fee_paise IS NOT NULL
            AND exit_minute >= entry_minute AND fee_paise >= 0)
    )
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_open_slot
    ON visits(session_id, slot_id) WHERE exit_minute IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_open_plate
    ON visits(session_id, plate) WHERE exit_minute IS NULL;
