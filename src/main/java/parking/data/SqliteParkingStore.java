package parking.data;

import parking.api.HistoryAccess;
import parking.api.ParkingStore;
import parking.api.Preset;
import parking.api.SessionInfo;
import parking.api.StoreException;
import parking.api.Visit;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

// [U2 | Interface adapter implementing ParkingStore and HistoryAccess]
/** SQLite implementation of the frozen ParkingStore and HistoryAccess contracts. */
public final class SqliteParkingStore implements ParkingStore, HistoryAccess {
    private static final Preset DEFAULT_PRESET = new Preset("default", "Demo Lot", 3, 6, 2);

    private final Path databaseFile;
    private final Object writeLock = new Object();

    /** Stores the database path only. Database creation is deferred until initialize(). */
    public SqliteParkingStore(Path databaseFile) {
        this.databaseFile = Objects.requireNonNull(databaseFile, "databaseFile").toAbsolutePath().normalize();
    }

    @Override
    public void initialize() throws StoreException {
        String schema = loadSchema();
        transaction("initialize database", connection -> {
            boolean newDatabase = hasNoApplicationTables(connection);
            executeSchema(connection, schema);
            if (newDatabase) {
                new PresetDao().insert(connection, DEFAULT_PRESET);
            }
            return null;
        });
    }

    @Override
    public void beginSession(String id, Preset preset) throws StoreException {
        DataValidator.sessionId(id);
        Preset validatedPreset = DataValidator.preset(preset, false);
        transaction("begin session", connection -> {
            new SessionDao().insert(connection, id, validatedPreset);
            return null;
        });
    }

    @Override
    public void insertVisit(Visit openVisit) throws StoreException {
        DataValidator.visit(openVisit, true);
        transaction("insert visit", connection -> {
            new VisitDao().insertOpen(connection, openVisit);
            return null;
        });
    }

    @Override
    public void closeVisit(Visit closedVisit) throws StoreException {
        DataValidator.visit(closedVisit, false);
        transaction("close visit", connection -> {
            new VisitDao().close(connection, closedVisit);
            return null;
        });
    }

    @Override
    public void finishSession(String id) throws StoreException {
        DataValidator.sessionId(id);
        transaction("finish session", connection -> {
            new SessionDao().finish(connection, id);
            return null;
        });
    }

    @Override
    public List<SessionInfo> listSessions() throws StoreException {
        return read("list sessions", connection -> new SessionDao().findAll(connection));
    }

    @Override
    public List<Visit> listVisits(String sessionId) throws StoreException {
        DataValidator.sessionId(sessionId);
        try (Connection connection = ConnectionFactory.open(databaseFile)) {
            if (!new SessionDao().exists(connection, sessionId)) {
                throw new StoreException("Unknown session id: " + sessionId);
            }
            return new VisitDao().findBySession(connection, sessionId);
        } catch (StoreException error) {
            throw error;
        } catch (IOException | SQLException error) {
            throw new StoreException("Could not list visits for session " + sessionId, error);
        }
    }

    @Override
    public List<Preset> listPresets() throws StoreException {
        return read("list presets", connection -> new PresetDao().findAll(connection));
    }

    @Override
    public Preset createPreset(Preset draft) throws StoreException {
        Preset validated = DataValidator.preset(draft, false);
        Preset saved = new Preset(UUID.randomUUID().toString(), validated.name(), validated.bikes(),
                validated.cars(), validated.evs());
        return transaction("create preset", connection -> new PresetDao().insert(connection, saved));
    }

    @Override
    public void updatePreset(Preset preset) throws StoreException {
        Preset validated = DataValidator.preset(preset, true);
        transaction("update preset", connection -> {
            if (!new PresetDao().update(connection, validated)) {
                throw new SQLException("Preset does not exist: " + validated.id());
            }
            return null;
        });
    }

    @Override
    public void deletePreset(String id) throws StoreException {
        if (id == null || id.isBlank()) {
            throw new StoreException("Preset id is required");
        }
        transaction("delete preset", connection -> {
            if (!new PresetDao().deleteById(connection, id)) {
                throw new SQLException("Preset does not exist: " + id);
            }
            return null;
        });
    }

    @Override
    public void exportVisits(String sessionId, Path file) throws StoreException {
        DataValidator.sessionId(sessionId);
        DataValidator.file(file);
        HistoryFileService.exportVisits(listVisits(sessionId), file);
    }

    @Override
    public List<String> previewExport(Path file) throws StoreException {
        return HistoryFileService.preview(file);
    }

    private <T> T read(String operation, SqlWork<T> work) throws StoreException {
        try (Connection connection = ConnectionFactory.open(databaseFile)) {
            return work.apply(connection);
        } catch (IOException | SQLException error) {
            throw new StoreException("Could not " + operation, error);
        }
    }

    // [U3 | Nested try/catch and finally rollback cleanup]
    private <T> T transaction(String operation, SqlWork<T> work) throws StoreException {
        synchronized (writeLock) {
            try (Connection connection = ConnectionFactory.open(databaseFile)) {
                connection.setAutoCommit(false);
                boolean committed = false;
                SQLException operationFailure = null;
                try {
                    T result = work.apply(connection);
                    connection.commit();
                    committed = true;
                    return result;
                } catch (SQLException error) {
                    operationFailure = error;
                    throw new StoreException("Could not " + operation, error);
                } finally {
                    if (!committed) {
                        try {
                            connection.rollback();
                        } catch (SQLException rollbackError) {
                            if (operationFailure != null) {
                                operationFailure.addSuppressed(rollbackError);
                            } else {
                                throw new StoreException("Could not roll back " + operation, rollbackError);
                            }
                        }
                    }
                }
            } catch (IOException | SQLException error) {
                throw new StoreException("Could not " + operation, error);
            }
        }
    }

    private static boolean hasNoApplicationTables(Connection connection) throws SQLException {
        String sql = "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            return rows.next() && rows.getInt(1) == 0;
        }
    }

    private static void executeSchema(Connection connection, String schema) throws SQLException {
        for (String sql : schema.split(";")) {
            if (!sql.isBlank()) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute(sql);
                }
            }
        }
    }

    private static String loadSchema() throws StoreException {
        try (InputStream input = SqliteParkingStore.class.getResourceAsStream("/db/schema.sql")) {
            if (input == null) {
                throw new StoreException("Database schema resource /db/schema.sql is missing");
            }
            // [U3 | UTF-8 String constructor from schema bytes]
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException error) {
            throw new StoreException("Could not read database schema", error);
        }
    }

    @FunctionalInterface
    private interface SqlWork<T> {
        T apply(Connection connection) throws SQLException;
    }
}
